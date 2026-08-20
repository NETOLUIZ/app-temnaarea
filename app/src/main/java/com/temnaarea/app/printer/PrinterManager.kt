package com.temnaarea.app.printer

import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.SharedPreferences
import com.temnaarea.app.config.AppConfig
import com.temnaarea.app.printer.bluetooth.BluetoothPrinterConnection
import com.temnaarea.app.printer.bluetooth.BluetoothScanner
import com.temnaarea.app.printer.escpos.ReceiptBuilder
import com.temnaarea.app.printer.model.CashClosingPayload
import com.temnaarea.app.printer.model.KitchenPrintPayload
import com.temnaarea.app.printer.model.OrderPrintPayload
import com.temnaarea.app.printer.model.PrinterDevice
import com.temnaarea.app.printer.model.PrinterStatus
import com.temnaarea.app.printer.model.PrinterType
import com.temnaarea.app.printer.queue.PrintJob
import com.temnaarea.app.printer.queue.PrintJobStatus
import com.temnaarea.app.printer.queue.PrintQueue
import com.temnaarea.app.printer.wifi.WifiPrinterConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class PrinterManager(private val context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(AppConfig.PREFS_NAME, Context.MODE_PRIVATE)
    private val bluetoothAdapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()

    val bluetoothScanner = BluetoothScanner(context, bluetoothAdapter)
    val printQueue = PrintQueue(context)

    private val printScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val printMutex = Mutex()

    private var activeConnection: PrinterConnection? = null

    init {
        // Auto-initialize connection to default printer if configured
        val defaultAddress = getDefaultPrinterAddress()
        val defaultType = getDefaultPrinterType()
        if (!defaultAddress.isNullOrBlank()) {
            setupConnection(defaultAddress, getDefaultPrinterName() ?: "Impressora Padrão", defaultType)
        }
    }

    private fun setupConnection(address: String, name: String, type: PrinterType): PrinterConnection {
        activeConnection?.disconnect()
        val conn = when (type) {
            PrinterType.BLUETOOTH -> BluetoothPrinterConnection(bluetoothAdapter, address, name)
            PrinterType.WIFI -> {
                val parts = address.split(":")
                val host = parts[0]
                val port = if (parts.size > 1) parts[1].toIntOrNull() ?: 9100 else 9100
                WifiPrinterConnection(host, port, name)
            }
            PrinterType.USB -> BluetoothPrinterConnection(bluetoothAdapter, address, name) // Fallback
        }
        activeConnection = conn
        return conn
    }

    // --- Preferences / Configuration ---

    fun getDefaultPrinterAddress(): String? = prefs.getString(AppConfig.KEY_DEFAULT_PRINTER_ADDRESS, null)
    fun getDefaultPrinterName(): String? = prefs.getString(AppConfig.KEY_DEFAULT_PRINTER_NAME, null)
    fun getDefaultPrinterType(): PrinterType {
        val typeStr = prefs.getString(AppConfig.KEY_DEFAULT_PRINTER_TYPE, PrinterType.BLUETOOTH.name)
        return try {
            PrinterType.valueOf(typeStr ?: PrinterType.BLUETOOTH.name)
        } catch (_: Exception) {
            PrinterType.BLUETOOTH
        }
    }

    fun getPaperWidthMm(): Int = prefs.getInt(AppConfig.KEY_DEFAULT_PAPER_WIDTH, AppConfig.DEFAULT_PAPER_WIDTH_MM)

    fun setDefaultPrinter(device: PrinterDevice) {
        prefs.edit()
            .putString(AppConfig.KEY_DEFAULT_PRINTER_ADDRESS, device.address)
            .putString(AppConfig.KEY_DEFAULT_PRINTER_NAME, device.name)
            .putString(AppConfig.KEY_DEFAULT_PRINTER_TYPE, device.type.name)
            .putInt(AppConfig.KEY_DEFAULT_PAPER_WIDTH, device.paperWidth)
            .apply()

        setupConnection(device.address, device.name, device.type)
    }

    fun setPaperWidthMm(width: Int) {
        prefs.edit().putInt(AppConfig.KEY_DEFAULT_PAPER_WIDTH, width).apply()
    }

    // --- Status & Diagnostics ---

    fun getStatus(): PrinterStatus {
        val defaultAddress = getDefaultPrinterAddress()
        val defaultName = getDefaultPrinterName()
        val isConnected = activeConnection?.isConnected() == true
        val pendingCount = printQueue.getPendingJobsCount()

        return PrinterStatus(
            isAvailable = true,
            isConnected = isConnected,
            deviceName = defaultName,
            deviceAddress = defaultAddress,
            connectionType = getDefaultPrinterType(),
            paperWidth = getPaperWidthMm(),
            pendingJobsCount = pendingCount,
            statusMessage = when {
                defaultAddress.isNullOrBlank() -> "Nenhuma impressora padrão configurada"
                isConnected -> "Impressora conectada e pronta"
                else -> "Impressora configurada (conectará ao imprimir)"
            }
        )
    }

    suspend fun connect(): Result<Unit> = withContext(Dispatchers.IO) {
        val address = getDefaultPrinterAddress()
            ?: return@withContext Result.failure(IllegalStateException("Nenhuma impressora configurada como padrão."))

        val name = getDefaultPrinterName() ?: "Impressora Padrão"
        val type = getDefaultPrinterType()

        val conn = activeConnection ?: setupConnection(address, name, type)
        conn.connect()
    }

    fun disconnect() {
        activeConnection?.disconnect()
    }

    // --- Printing Pipeline ---

    /**
     * Prints a raw ESC/POS byte array with queue handling, mutex lock, and idempotency protection
     */
    suspend fun printRawBytes(
        bytes: ByteArray,
        printJobId: String,
        tenantId: String? = null,
        orderId: String? = null,
        printType: String = "PRINT_RAW"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        // Idempotency check: if this specific job was already printed, do not duplicate!
        if (printQueue.isJobAlreadyPrinted(printJobId)) {
            return@withContext Result.success(Unit)
        }

        val job = PrintJob(
            printJobId = printJobId,
            tenantId = tenantId,
            orderId = orderId,
            printType = printType,
            status = PrintJobStatus.PENDING
        )
        printQueue.enqueue(job)

        printMutex.withLock {
            printQueue.markPrinting(printJobId)

            val address = getDefaultPrinterAddress()
            if (address.isNullOrBlank()) {
                val err = "Nenhuma impressora configurada. Acesse Configurações de Impressora no app."
                printQueue.markFailed(printJobId, err)
                return@withContext Result.failure(IllegalStateException(err))
            }

            val conn = activeConnection ?: setupConnection(
                address,
                getDefaultPrinterName() ?: "Impressora",
                getDefaultPrinterType()
            )

            val sendResult = conn.sendData(bytes)
            if (sendResult.isSuccess) {
                printQueue.markPrinted(printJobId)
                Result.success(Unit)
            } else {
                val ex = sendResult.exceptionOrNull() ?: Exception("Falha na comunicação com a impressora")
                printQueue.markFailed(printJobId, ex.message ?: "Erro desconhecido")
                Result.failure(ex)
            }
        }
    }

    suspend fun printTest(): Result<Unit> {
        val paperWidth = getPaperWidthMm()
        val bytes = ReceiptBuilder.buildTestReceipt(paperWidth)
        val testJobId = "test_${System.currentTimeMillis()}"
        return printRawBytes(bytes, testJobId, printType = "PRINT_TEST")
    }

    suspend fun printOrder(order: OrderPrintPayload): Result<Unit> {
        val paperWidth = order.paperWidth ?: getPaperWidthMm()
        val bytes = ReceiptBuilder.buildOrderReceipt(order, paperWidth)
        val jobId = order.printJobId ?: "order_${order.orderNumber}_${System.currentTimeMillis()}"
        return printRawBytes(bytes, jobId, orderId = order.orderNumber, printType = "PRINT_ORDER")
    }

    suspend fun printKitchenOrder(kitchen: KitchenPrintPayload): Result<Unit> {
        val paperWidth = kitchen.paperWidth ?: getPaperWidthMm()
        val bytes = ReceiptBuilder.buildKitchenReceipt(kitchen, paperWidth)
        val jobId = kitchen.printJobId ?: "kitchen_${kitchen.orderNumber}_${System.currentTimeMillis()}"
        return printRawBytes(bytes, jobId, orderId = kitchen.orderNumber, printType = "PRINT_KITCHEN")
    }

    suspend fun printCashClosing(cash: CashClosingPayload): Result<Unit> {
        val paperWidth = getPaperWidthMm()
        val bytes = ReceiptBuilder.buildCashClosingReceipt(cash, paperWidth)
        val jobId = cash.printJobId ?: "cash_${System.currentTimeMillis()}"
        return printRawBytes(bytes, jobId, printType = "PRINT_CASH_CLOSING")
    }
}

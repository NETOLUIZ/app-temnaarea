package com.temnaarea.app.bridge

import android.content.Context
import android.content.Intent
import android.util.Base64
import android.webkit.JavascriptInterface
import com.google.gson.Gson
import com.temnaarea.app.App
import com.temnaarea.app.printer.model.CashClosingPayload
import com.temnaarea.app.printer.model.KitchenPrintPayload
import com.temnaarea.app.printer.model.OrderPrintPayload
import com.temnaarea.app.printer.model.PrintResult
import com.temnaarea.app.printer.model.PrinterDevice
import com.temnaarea.app.printer.model.PrinterType
import com.temnaarea.app.ui.PrinterSettingsActivity
import kotlinx.coroutines.runBlocking

class TemNaAreaPrinterBridge(private val context: Context) {

    private val gson = Gson()
    private val printerManager get() = App.instance.printerManager

    private fun successResponse(data: Any? = null, message: String? = null): String {
        val map = mutableMapOf<String, Any?>("success" to true)
        if (data != null) map["data"] = data
        if (message != null) map["message"] = message
        return gson.toJson(map)
    }

    private fun errorResponse(error: String, code: String = "PRINTER_ERROR"): String {
        return gson.toJson(
            mapOf(
                "success" to false,
                "error" to error,
                "errorCode" to code
            )
        )
    }

    /**
     * Identifies whether the native Android printing engine is available.
     * JavaScript calls: window.TemNaAreaPrinter.isAvailable()
     */
    @JavascriptInterface
    fun isAvailable(): String {
        return successResponse(
            mapOf(
                "available" to true,
                "version" to "1.0.0",
                "engine" to "TemNaArea-Native-ESC/POS",
                "platform" to "Android"
            )
        )
    }

    /**
     * Returns full diagnostic status of the printer and queue
     */
    @JavascriptInterface
    fun getStatus(): String {
        return try {
            val status = printerManager.getStatus()
            successResponse(status)
        } catch (e: Exception) {
            errorResponse(e.message ?: "Erro ao obter status da impressora")
        }
    }

    /**
     * Lists paired Bluetooth devices
     */
    @JavascriptInterface
    fun listPrinters(): String {
        return try {
            val list = printerManager.bluetoothScanner.getPairedDevices()
            successResponse(list)
        } catch (e: Exception) {
            errorResponse(e.message ?: "Erro ao listar impressoras")
        }
    }

    /**
     * Connects to the currently configured printer or specified address
     */
    @JavascriptInterface
    fun connectPrinter(jsonArgs: String?): String {
        return try {
            if (!jsonArgs.isNullOrBlank()) {
                val device = gson.fromJson(jsonArgs, PrinterDevice::class.java)
                printerManager.setDefaultPrinter(device)
            }
            val result = runBlocking { printerManager.connect() }
            if (result.isSuccess) {
                successResponse(message = "Impressora conectada com sucesso.")
            } else {
                errorResponse(result.exceptionOrNull()?.message ?: "Falha ao conectar à impressora.")
            }
        } catch (e: Exception) {
            errorResponse(e.message ?: "Erro na requisição de conexão")
        }
    }

    /**
     * Disconnects current active printer
     */
    @JavascriptInterface
    fun disconnectPrinter(): String {
        return try {
            printerManager.disconnect()
            successResponse(message = "Impressora desconectada.")
        } catch (e: Exception) {
            errorResponse(e.message ?: "Erro ao desconectar")
        }
    }

    /**
     * Sets default printer
     */
    @JavascriptInterface
    fun setDefaultPrinter(jsonArgs: String): String {
        return try {
            val device = gson.fromJson(jsonArgs, PrinterDevice::class.java)
            printerManager.setDefaultPrinter(device)
            successResponse(message = "Impressora padrão configurada: ${device.name}")
        } catch (e: Exception) {
            errorResponse(e.message ?: "Formato de dispositivo inválido")
        }
    }

    /**
     * Gets configured default printer
     */
    @JavascriptInterface
    fun getDefaultPrinter(): String {
        return try {
            val address = printerManager.getDefaultPrinterAddress()
            if (address.isNullOrBlank()) {
                successResponse(null)
            } else {
                val device = PrinterDevice(
                    name = printerManager.getDefaultPrinterName() ?: "Impressora Padrão",
                    address = address,
                    type = printerManager.getDefaultPrinterType(),
                    paperWidth = printerManager.getPaperWidthMm(),
                    isConnected = printerManager.getStatus().isConnected
                )
                successResponse(device)
            }
        } catch (e: Exception) {
            errorResponse(e.message ?: "Erro ao obter impressora padrão")
        }
    }

    /**
     * Prints test ticket
     */
    @JavascriptInterface
    fun testPrint(jsonArgs: String?): String {
        return try {
            val result = runBlocking { printerManager.printTest() }
            if (result.isSuccess) {
                successResponse(message = "Impressão de teste enviada!")
            } else {
                errorResponse(result.exceptionOrNull()?.message ?: "Falha na impressão de teste")
            }
        } catch (e: Exception) {
            errorResponse(e.message ?: "Erro ao executar teste")
        }
    }

    /**
     * Prints standard customer / order receipt
     */
    @JavascriptInterface
    fun printOrder(jsonArgs: String): String {
        android.util.Log.d("TEM_NA_AREA_AUDIT", ">>> RAW PAYLOAD RECEBIDO: $jsonArgs")
        return try {
            val payload = gson.fromJson(jsonArgs, OrderPrintPayload::class.java)
            android.util.Log.d("TEM_NA_AREA_AUDIT", ">>> PAYLOAD DESSERIALIZADO: Estab=${payload.establishmentName}, Pedido=${payload.orderNumber}, Itens=${payload.items.size}")
            
            val result = runBlocking { printerManager.printOrder(payload) }
            if (result.isSuccess) {
                val printResult = PrintResult(
                    success = true,
                    printJobId = payload.printJobId,
                    message = "Pedido impresso com sucesso"
                )
                successResponse(printResult)
            } else {
                errorResponse(result.exceptionOrNull()?.message ?: "Falha ao imprimir pedido")
            }
        } catch (e: Exception) {
            errorResponse(e.message ?: "JSON de pedido inválido")
        }
    }

    /**
     * Prints kitchen / sector ticket
     */
    @JavascriptInterface
    fun printKitchenOrder(jsonArgs: String): String {
        return try {
            val payload = gson.fromJson(jsonArgs, KitchenPrintPayload::class.java)
            val result = runBlocking { printerManager.printKitchenOrder(payload) }
            if (result.isSuccess) {
                val printResult = PrintResult(
                    success = true,
                    printJobId = payload.printJobId,
                    message = "Comanda de cozinha impressa com sucesso"
                )
                successResponse(printResult)
            } else {
                errorResponse(result.exceptionOrNull()?.message ?: "Falha ao imprimir comanda")
            }
        } catch (e: Exception) {
            errorResponse(e.message ?: "JSON de cozinha inválido")
        }
    }

    /**
     * Alias for printOrder
     */
    @JavascriptInterface
    fun printReceipt(jsonArgs: String): String {
        return printOrder(jsonArgs)
    }

    /**
     * Prints cash closing report
     */
    @JavascriptInterface
    fun printCashClosing(jsonArgs: String): String {
        return try {
            val payload = gson.fromJson(jsonArgs, CashClosingPayload::class.java)
            val result = runBlocking { printerManager.printCashClosing(payload) }
            if (result.isSuccess) {
                val printResult = PrintResult(
                    success = true,
                    printJobId = payload.printJobId,
                    message = "Fechamento de caixa impresso com sucesso"
                )
                successResponse(printResult)
            } else {
                errorResponse(result.exceptionOrNull()?.message ?: "Falha ao imprimir fechamento de caixa")
            }
        } catch (e: Exception) {
            errorResponse(e.message ?: "JSON de fechamento inválido")
        }
    }

    /**
     * Prints raw base64 encoded ESC/POS byte array
     */
    @JavascriptInterface
    fun printRaw(base64Data: String): String {
        return try {
            val bytes = Base64.decode(base64Data, Base64.DEFAULT)
            val jobId = "raw_${System.currentTimeMillis()}"
            val result = runBlocking { printerManager.printRawBytes(bytes, jobId) }
            if (result.isSuccess) {
                successResponse(message = "Bytes ESC/POS enviados com sucesso.")
            } else {
                errorResponse(result.exceptionOrNull()?.message ?: "Falha ao enviar bytes ESC/POS")
            }
        } catch (e: Exception) {
            errorResponse(e.message ?: "Dados Base64 inválidos")
        }
    }

    /**
     * Opens native printer settings screen from JavaScript
     */
    @JavascriptInterface
    fun openNativeSettings() {
        val intent = Intent(context, PrinterSettingsActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }
}

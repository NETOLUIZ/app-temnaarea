package com.temnaarea.app.printer.usb

import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import com.temnaarea.app.printer.PrinterConnection
import com.temnaarea.app.printer.model.PrinterType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

class UsbPrinterConnection(
    private val usbManager: UsbManager,
    private val usbDevice: UsbDevice
) : PrinterConnection {

    override val connectionType: PrinterType = PrinterType.USB
    override val deviceAddress: String = usbDevice.deviceName
    override val deviceName: String = usbDevice.productName ?: "Impressora USB POS"

    private var connection: UsbDeviceConnection? = null
    private var usbInterface: UsbInterface? = null
    private var endpointOut: UsbEndpoint? = null

    override suspend fun connect(): Result<Unit> = withContext(Dispatchers.IO) {
        disconnect()
        try {
            if (!usbManager.hasPermission(usbDevice)) {
                return@withContext Result.failure(SecurityException("Sem permissão para acessar a impressora USB."))
            }

            val conn = usbManager.openDevice(usbDevice) 
                ?: return@withContext Result.failure(IOException("Falha ao abrir conexão com dispositivo USB"))

            // Find USB printer interface (Class 7 = Printers) or first interface
            var targetInterface: UsbInterface? = null
            for (i in 0 until usbDevice.interfaceCount) {
                val iface = usbDevice.getInterface(i)
                if (iface.interfaceClass == 7 || targetInterface == null) {
                    targetInterface = iface
                }
            }

            val iface = targetInterface 
                ?: return@withContext Result.failure(IOException("Interface de impressora não encontrada no dispositivo USB."))

            conn.claimInterface(iface, true)

            // Find Bulk OUT endpoint
            var targetEndpoint: UsbEndpoint? = null
            for (i in 0 until iface.endpointCount) {
                val ep = iface.getEndpoint(i)
                if (ep.direction == 0) { // USB_DIR_OUT
                    targetEndpoint = ep
                    break
                }
            }

            val ep = targetEndpoint 
                ?: return@withContext Result.failure(IOException("Endpoint USB OUT não encontrado."))

            connection = conn
            usbInterface = iface
            endpointOut = ep

            Result.success(Unit)
        } catch (e: Exception) {
            disconnect()
            Result.failure(e)
        }
    }

    override fun disconnect() {
        try {
            if (usbInterface != null && connection != null) {
                connection?.releaseInterface(usbInterface)
            }
            connection?.close()
        } catch (_: Exception) {}
        connection = null
        usbInterface = null
        endpointOut = null
    }

    override fun isConnected(): Boolean {
        return connection != null && endpointOut != null
    }

    override suspend fun sendData(bytes: ByteArray): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!isConnected()) {
                val connRes = connect()
                if (connRes.isFailure) return@withContext connRes
            }

            val conn = connection ?: return@withContext Result.failure(IOException("Conexão USB nula"))
            val ep = endpointOut ?: return@withContext Result.failure(IOException("Endpoint USB nulo"))

            val transferred = conn.bulkTransfer(ep, bytes, bytes.size, 5000)
            if (transferred < 0) {
                Result.failure(IOException("Falha na transmissão de dados para a impressora USB."))
            } else {
                Result.success(Unit)
            }
        } catch (e: Exception) {
            disconnect()
            Result.failure(e)
        }
    }
}

package com.temnaarea.app.printer.wifi

import com.temnaarea.app.printer.PrinterConnection
import com.temnaarea.app.printer.model.PrinterType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket

class WifiPrinterConnection(
    val ipAddress: String,
    val port: Int = 9100, // Standard RAW network printing port
    override val deviceName: String = "Impressora de Rede Wi-Fi"
) : PrinterConnection {

    override val connectionType: PrinterType = PrinterType.WIFI
    override val deviceAddress: String = "$ipAddress:$port"

    private var socket: Socket? = null
    private var outputStream: OutputStream? = null

    override suspend fun connect(): Result<Unit> = withContext(Dispatchers.IO) {
        disconnect()
        try {
            val s = Socket()
            s.connect(InetSocketAddress(ipAddress, port), 4000) // 4 sec connection timeout
            s.soTimeout = 4000
            socket = s
            outputStream = s.getOutputStream()
            Result.success(Unit)
        } catch (e: Exception) {
            disconnect()
            Result.failure(e)
        }
    }

    override fun disconnect() {
        try {
            outputStream?.flush()
            outputStream?.close()
        } catch (_: Exception) {}
        try {
            socket?.close()
        } catch (_: Exception) {}
        outputStream = null
        socket = null
    }

    override fun isConnected(): Boolean {
        return socket != null && socket?.isConnected == true && socket?.isClosed == false
    }

    override suspend fun sendData(bytes: ByteArray): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!isConnected()) {
                val connRes = connect()
                if (connRes.isFailure) return@withContext connRes
            }
            val out = outputStream ?: return@withContext Result.failure(IOException("Socket output fechado"))
            out.write(bytes)
            out.flush()
            Result.success(Unit)
        } catch (e: Exception) {
            disconnect()
            Result.failure(e)
        }
    }
}

package com.temnaarea.app.printer.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import com.temnaarea.app.printer.PrinterConnection
import com.temnaarea.app.printer.model.PrinterType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream
import java.util.UUID

class BluetoothPrinterConnection(
    private val bluetoothAdapter: BluetoothAdapter?,
    override val deviceAddress: String,
    override val deviceName: String = "Impressora Bluetooth"
) : PrinterConnection {

    override val connectionType: PrinterType = PrinterType.BLUETOOTH

    private var socket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null

    companion object {
        // Standard Serial Port Profile (SPP) UUID for Bluetooth Thermal Printers
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    @SuppressLint("MissingPermission")
    override suspend fun connect(): Result<Unit> = withContext(Dispatchers.IO) {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("Bluetooth desativado ou não disponível no dispositivo."))
        }

        if (isConnected()) {
            return@withContext Result.success(Unit)
        }

        disconnect()

        try {
            // Cancel discovery before connecting as it drastically slows down connection
            bluetoothAdapter.cancelDiscovery()

            val device: BluetoothDevice = bluetoothAdapter.getRemoteDevice(deviceAddress)

            // 1. Try standard SPP RFCOMM Socket
            var connectedSocket: BluetoothSocket? = null
            try {
                val s = device.createRfcommSocketToServiceRecord(SPP_UUID)
                s.connect()
                connectedSocket = s
            } catch (e: Exception) {
                // 2. Fallback: Many generic/Chinese 58mm thermal printers require direct channel 1 reflection
                try {
                    val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                    val s = method.invoke(device, 1) as BluetoothSocket
                    s.connect()
                    connectedSocket = s
                } catch (fallbackEx: Exception) {
                    throw IOException("Não foi possível conectar à impressora: ${e.message}")
                }
            }

            socket = connectedSocket
            outputStream = connectedSocket?.outputStream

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
        return socket != null && socket?.isConnected == true && outputStream != null
    }

    override suspend fun sendData(bytes: ByteArray): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!isConnected()) {
                val connectResult = connect()
                if (connectResult.isFailure) {
                    return@withContext Result.failure(
                        connectResult.exceptionOrNull() ?: IOException("Impressora não conectada")
                    )
                }
            }

            val out = outputStream ?: return@withContext Result.failure(IOException("Canal de saída fechado"))
            out.write(bytes)
            out.flush()

            Result.success(Unit)
        } catch (e: Exception) {
            disconnect()
            Result.failure(e)
        }
    }
}

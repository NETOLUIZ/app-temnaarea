package com.temnaarea.app.printer

import com.temnaarea.app.printer.model.PrinterType

interface PrinterConnection {
    val connectionType: PrinterType
    val deviceAddress: String
    val deviceName: String

    suspend fun connect(): Result<Unit>
    fun disconnect()
    fun isConnected(): Boolean
    suspend fun sendData(bytes: ByteArray): Result<Unit>
}

package com.temnaarea.app.printer.model

import com.google.gson.annotations.SerializedName

enum class PrinterType {
    @SerializedName("BLUETOOTH")
    BLUETOOTH,

    @SerializedName("USB")
    USB,

    @SerializedName("WIFI")
    WIFI
}

data class PrinterDevice(
    @SerializedName("name")
    val name: String,

    @SerializedName("address")
    val address: String,

    @SerializedName("type")
    val type: PrinterType = PrinterType.BLUETOOTH,

    @SerializedName("isBonded")
    val isBonded: Boolean = true,

    @SerializedName("isConnected")
    val isConnected: Boolean = false,

    @SerializedName("paperWidth")
    val paperWidth: Int = 58
)

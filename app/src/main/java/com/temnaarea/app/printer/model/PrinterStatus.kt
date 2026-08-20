package com.temnaarea.app.printer.model

import com.google.gson.annotations.SerializedName

data class PrinterStatus(
    @SerializedName("isAvailable")
    val isAvailable: Boolean = true,

    @SerializedName("isConnected")
    val isConnected: Boolean = false,

    @SerializedName("deviceName")
    val deviceName: String? = null,

    @SerializedName("deviceAddress")
    val deviceAddress: String? = null,

    @SerializedName("connectionType")
    val connectionType: PrinterType? = null,

    @SerializedName("paperWidth")
    val paperWidth: Int = 58,

    @SerializedName("pendingJobsCount")
    val pendingJobsCount: Int = 0,

    @SerializedName("statusMessage")
    val statusMessage: String = "Pronto"
)

data class PrintResult(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("printJobId")
    val printJobId: String? = null,

    @SerializedName("message")
    val message: String? = null,

    @SerializedName("errorCode")
    val errorCode: String? = null
)

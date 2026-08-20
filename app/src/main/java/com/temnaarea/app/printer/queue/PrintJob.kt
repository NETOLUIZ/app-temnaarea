package com.temnaarea.app.printer.queue

import com.google.gson.annotations.SerializedName

enum class PrintJobStatus {
    @SerializedName("PENDING")
    PENDING,

    @SerializedName("PRINTING")
    PRINTING,

    @SerializedName("PRINTED")
    PRINTED,

    @SerializedName("FAILED")
    FAILED
}

data class PrintJob(
    @SerializedName("printJobId")
    val printJobId: String,

    @SerializedName("tenantId")
    val tenantId: String? = null,

    @SerializedName("orderId")
    val orderId: String? = null,

    @SerializedName("printType")
    val printType: String, // PRINT_ORDER, PRINT_KITCHEN, PRINT_RECEIPT, PRINT_CASH_CLOSING, PRINT_TEST

    @SerializedName("rawBytesBase64")
    val rawBytesBase64: String? = null,

    @SerializedName("status")
    var status: PrintJobStatus = PrintJobStatus.PENDING,

    @SerializedName("attempts")
    var attempts: Int = 0,

    @SerializedName("maxAttempts")
    val maxAttempts: Int = 3,

    @SerializedName("createdAt")
    val createdAt: Long = System.currentTimeMillis(),

    @SerializedName("printedAt")
    var printedAt: Long? = null,

    @SerializedName("errorMessage")
    var errorMessage: String? = null
)

package com.temnaarea.app.printer.model

import com.google.gson.annotations.SerializedName

/**
 * Common Print Request envelope from frontend JS Bridge
 */
data class BasePrintRequest(
    @SerializedName("type")
    val type: String? = null,

    @SerializedName("printJobId")
    val printJobId: String? = null,

    @SerializedName("tenantId")
    val tenantId: String? = null,

    @SerializedName("paperWidth")
    val paperWidth: Int? = null,

    @SerializedName("cutPaper")
    val cutPaper: Boolean = true,

    @SerializedName("openDrawer")
    val openDrawer: Boolean = false
)

// --- Order Print Payload ---
data class OrderPrintPayload(
    @SerializedName("printJobId")
    val printJobId: String? = null,

    @SerializedName("paperWidth")
    val paperWidth: Int? = null,

    @SerializedName("establishmentName")
    val establishmentName: String? = null,

    @SerializedName("establishmentPhone")
    val establishmentPhone: String? = null,

    @SerializedName("establishmentAddress")
    val establishmentAddress: String? = null,

    @SerializedName("orderNumber")
    val orderNumber: String,

    @SerializedName("orderType")
    val orderType: String? = null, // Balcão, Mesa, Delivery

    @SerializedName("tableNumber")
    val tableNumber: String? = null,

    @SerializedName("customerName")
    val customerName: String? = null,

    @SerializedName("customerPhone")
    val customerPhone: String? = null,

    @SerializedName("deliveryAddress")
    val deliveryAddress: String? = null,

    @SerializedName("items")
    val items: List<OrderItem> = emptyList(),

    @SerializedName("subtotal")
    val subtotal: String? = null,

    @SerializedName("deliveryFee")
    val deliveryFee: String? = null,

    @SerializedName("discount")
    val discount: String? = null,

    @SerializedName("total")
    val total: String,

    @SerializedName("paymentMethod")
    val paymentMethod: String? = null,

    @SerializedName("changeFor")
    val changeFor: String? = null,

    @SerializedName("notes")
    val notes: String? = null,

    @SerializedName("dateTime")
    val dateTime: String? = null,

    @SerializedName("qrCodeData")
    val qrCodeData: String? = null
)

data class OrderItem(
    @SerializedName("name")
    val name: String,

    @SerializedName("quantity")
    val quantity: Int = 1,

    @SerializedName(value = "unitPrice", alternate = ["price", "preco", "unit_price", "valor"])
    val unitPrice: String? = null,

    @SerializedName(value = "totalPrice", alternate = ["total", "total_item", "preco_total"])
    val totalPrice: String,

    @SerializedName("notes")
    val notes: String? = null,

    @SerializedName("complements")
    val complements: List<String>? = null
)

// --- Kitchen Print Payload ---
data class KitchenPrintPayload(
    @SerializedName("printJobId")
    val printJobId: String? = null,

    @SerializedName("paperWidth")
    val paperWidth: Int? = null,

    @SerializedName("sector")
    val sector: String? = "COZINHA", // COZINHA, BAR, FORNO

    @SerializedName("orderNumber")
    val orderNumber: String,

    @SerializedName("tableNumber")
    val tableNumber: String? = null,

    @SerializedName("customerName")
    val customerName: String? = null,

    @SerializedName("waiterName")
    val waiterName: String? = null,

    @SerializedName("dateTime")
    val dateTime: String? = null,

    @SerializedName("items")
    val items: List<KitchenItem> = emptyList(),

    @SerializedName("generalNotes")
    val generalNotes: String? = null
)

data class KitchenItem(
    @SerializedName("name")
    val name: String,

    @SerializedName("quantity")
    val quantity: Int = 1,

    @SerializedName("notes")
    val notes: String? = null,

    @SerializedName("complements")
    val complements: List<String>? = null
)

// --- Cash Closing Payload ---
data class CashClosingPayload(
    @SerializedName("printJobId")
    val printJobId: String? = null,

    @SerializedName("establishmentName")
    val establishmentName: String? = null,

    @SerializedName("operatorName")
    val operatorName: String? = null,

    @SerializedName("openingDate")
    val openingDate: String? = null,

    @SerializedName("closingDate")
    val closingDate: String? = null,

    @SerializedName("initialCash")
    val initialCash: String,

    @SerializedName("totalSales")
    val totalSales: String,

    @SerializedName("breakdownByMethod")
    val breakdownByMethod: Map<String, String> = emptyMap(),

    @SerializedName("supplies")
    val supplies: String? = null, // Suprimentos / Entradas

    @SerializedName("withdrawals")
    val withdrawals: String? = null, // Sangrias / Saídas

    @SerializedName("expectedInCash")
    val expectedInCash: String? = null,

    @SerializedName("countedInCash")
    val countedInCash: String? = null,

    @SerializedName("difference")
    val difference: String? = null
)

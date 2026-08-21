package com.temnaarea.app.printer.escpos

import com.temnaarea.app.printer.model.CashClosingPayload
import com.temnaarea.app.printer.model.KitchenPrintPayload
import com.temnaarea.app.printer.model.OrderPrintPayload
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReceiptBuilder {

    private fun getCurrentTimestamp(): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale("pt", "BR"))
        return sdf.format(Date())
    }

    private fun parseCurrency(value: String?): Double {
        if (value.isNullOrBlank()) return 0.0
        return try {
            val cleanValue = value.replace("R$", "")
                .replace(".", "")
                .replace(",", ".")
                .trim()
            cleanValue.toDouble()
        } catch (_: Exception) {
            0.0
        }
    }

    private fun formatCurrency(value: Double): String {
        return "%.2f".format(Locale("pt", "BR"), value).replace(".", ",")
    }

    /**
     * Builds Diagnostic Test Print Receipt
     */
    fun buildTestReceipt(paperWidth: Int = 58): ByteArray {
        val builder = EscPosBuilder(paperWidth)

        builder.alignCenter()
            .bold(true)
            .textSizeDoubleHeight()
            .textLine("TEM NA AREA")
            .textSizeNormal()
            .textLine("TESTE DE IMPRESSAO NATIVA")
            .textLine("Sistema Integrado Android")
            .doubleHr()

        builder.alignLeft()
            .textLine("Data: ${getCurrentTimestamp()}")
            .textLine("Largura configurada: ${paperWidth}mm")
            .textLine("Modo: ESC/POS Direto")
            .textLine("Acentos: á, é, í, ó, ú, ç, ã, õ")
            .hr()

        builder.twoColumns("ITEM DE TESTE", "VALOR")
        builder.twoColumns("1x Cafe Expresso", "R$ 6,00")
        builder.twoColumns("1x Pao de Queijo", "R$ 8,50")
        builder.hr()
        builder.bold(true)
        builder.twoColumns("TOTAL TESTE:", "R$ 14,50")
        builder.bold(false)
        builder.hr()

        builder.alignCenter()
            .textLine("Impressora funcionando 100%!")
            .textLine("www.temnaarea.site")
            .feed(1)
            .qrCode("https://temnaarea.site")
            .cut()

        return builder.build()
    }

    /**
     * Builds Order / Customer / Delivery Receipt
     */
    fun buildOrderReceipt(order: OrderPrintPayload, paperWidth: Int = 58): ByteArray {
        val builder = EscPosBuilder(paperWidth)

        // Header
        builder.alignCenter()
            .bold(true)
            .textSizeDoubleHeight()
            .textLine(order.establishmentName ?: "TEM NA AREA")
            .textSizeNormal()
            .bold(false)

        if (!order.establishmentPhone.isNullOrBlank()) {
            builder.textLine("Tel: ${order.establishmentPhone}")
        }
        if (!order.establishmentAddress.isNullOrBlank()) {
            builder.textLine(order.establishmentAddress)
        }

        builder.doubleHr()

        // Order Info
        builder.alignCenter()
            .bold(true)
            .textSizeDoubleWidth()
            .textLine("PEDIDO #${order.orderNumber}")
            .textSizeNormal()
            .bold(false)

        if (!order.orderType.isNullOrBlank()) {
            builder.textLine("Tipo: ${order.orderType.uppercase()}")
        }
        if (!order.tableNumber.isNullOrBlank()) {
            builder.bold(true).textLine("MESA: ${order.tableNumber}").bold(false)
        }

        builder.textLine("Data: ${order.dateTime ?: getCurrentTimestamp()}")
        builder.hr()

        // Customer Info
        if (!order.customerName.isNullOrBlank()) {
            builder.alignLeft()
            builder.textLine("Cliente: ${order.customerName}")
            if (!order.customerPhone.isNullOrBlank()) {
                builder.textLine("Telefone: ${order.customerPhone}")
            }
            if (!order.deliveryAddress.isNullOrBlank()) {
                builder.bold(true).textLine("Endereco de Entrega:").bold(false)
                builder.wrappedText(order.deliveryAddress, "  ")
            }
            builder.hr()
        }

        // Items Header
        builder.alignLeft()
        builder.bold(true)
        builder.twoColumns("QTD ITEM", "TOTAL")
        builder.bold(false)
        builder.hr('-')

        // Items
        for (item in order.items) {
            val itemQtyName = "${item.quantity}x ${item.name}"
            
            // Audit Log for each item
            android.util.Log.d("TEM_NA_AREA_AUDIT", "PROCESSANDO ITEM: ${item.name} | Qtd: ${item.quantity} | Total: ${item.totalPrice} | Unit: ${item.unitPrice}")

            // Fix for zero values: calculate if total is zero but unit exists
            var displayPrice = item.totalPrice
            if ((displayPrice == "0.00" || displayPrice == "0,00" || displayPrice.isBlank())) {
                val unitVal = parseCurrency(item.unitPrice)
                if (unitVal > 0) {
                    displayPrice = formatCurrency(unitVal * item.quantity)
                    android.util.Log.i("TEM_NA_AREA_AUDIT", "  -> CORRECAO: Preço recalculado para R$ $displayPrice")
                }
            }
            
            builder.twoColumns(itemQtyName, "R$ $displayPrice")

            if (!item.complements.isNullOrEmpty()) {
                for (complement in item.complements) {
                    builder.wrappedText("+ $complement", "  ")
                }
            }

            if (!item.notes.isNullOrBlank()) {
                builder.bold(true)
                builder.wrappedText("OBS: ${item.notes}", "  ")
                builder.bold(false)
            }
        }

        builder.hr()

        // Financials (Decimal strings)
        if (!order.subtotal.isNullOrBlank()) {
            builder.twoColumns("Subtotal:", "R$ ${order.subtotal}")
        }
        if (!order.deliveryFee.isNullOrBlank() && order.deliveryFee != "0.00" && order.deliveryFee != "0,00") {
            builder.twoColumns("Taxa de Entrega:", "R$ ${order.deliveryFee}")
        }
        if (!order.discount.isNullOrBlank() && order.discount != "0.00" && order.discount != "0,00") {
            builder.twoColumns("Desconto:", "- R$ ${order.discount}")
        }

        builder.bold(true).textSizeDoubleHeight()
        builder.twoColumns("TOTAL:", "R$ ${order.total}")
        builder.textSizeNormal().bold(false)

        builder.hr()

        // Payment Info
        if (!order.paymentMethod.isNullOrBlank()) {
            builder.twoColumns("Forma de Pagamento:", order.paymentMethod)
        }
        if (!order.changeFor.isNullOrBlank()) {
            builder.twoColumns("Troco para:", "R$ ${order.changeFor}")
            
            // Calculate and show the change amount
            val totalVal = parseCurrency(order.total)
            val changeForVal = parseCurrency(order.changeFor)
            if (changeForVal > totalVal) {
                val changeAmount = changeForVal - totalVal
                builder.bold(true).twoColumns("TROCO:", "R$ ${formatCurrency(changeAmount)}").bold(false)
            }
        }

        if (!order.notes.isNullOrBlank()) {
            builder.hr()
            builder.bold(true).textLine("OBSERVACOES GERAIS:").bold(false)
            builder.wrappedText(order.notes)
        }

        // QR Code if PIX or Tracker
        if (!order.qrCodeData.isNullOrBlank()) {
            builder.feed(1)
            builder.alignCenter().textLine("Acesse ou Pague via QR Code:")
            builder.qrCode(order.qrCodeData)
        }

        // Footer
        builder.doubleHr()
        builder.alignCenter()
            .textLine("Obrigado pela preferencia!")
            .textLine("Sistema Tem na Area")
            .textLine("Desenvolvido por KorenTech")
            .cut()

        return builder.build()
    }

    /**
     * Builds Kitchen / Sector Preparation Ticket (COZINHA, BAR, FORNO)
     */
    fun buildKitchenReceipt(kitchen: KitchenPrintPayload, paperWidth: Int = 58): ByteArray {
        val builder = EscPosBuilder(paperWidth)

        builder.alignCenter()
            .doubleHr()
            .bold(true)
            .textSizeLargeTitle()
            .textLine(kitchen.sector?.uppercase() ?: "COZINHA")
            .textSizeNormal()
            .doubleHr()

        builder.textSizeDoubleWidth().bold(true)
        builder.textLine("PEDIDO #${kitchen.orderNumber}")
        builder.textSizeNormal().bold(false)

        if (!kitchen.tableNumber.isNullOrBlank()) {
            builder.textSizeDoubleHeight().bold(true)
            builder.textLine("MESA: ${kitchen.tableNumber}")
            builder.textSizeNormal().bold(false)
        }

        if (!kitchen.customerName.isNullOrBlank()) {
            builder.textLine("Cliente: ${kitchen.customerName}")
        }
        if (!kitchen.waiterName.isNullOrBlank()) {
            builder.textLine("Garcom: ${kitchen.waiterName}")
        }

        builder.textLine("Hora: ${kitchen.dateTime ?: getCurrentTimestamp()}")
        builder.doubleHr()

        // Items for kitchen
        builder.alignLeft()
        for (item in kitchen.items) {
            builder.bold(true).textSizeDoubleHeight()
            builder.textLine("${item.quantity}x ${item.name.uppercase()}")
            builder.textSizeNormal().bold(false)

            if (!item.complements.isNullOrEmpty()) {
                for (complement in item.complements) {
                    builder.wrappedText("+ $complement", "   ")
                }
            }

            if (!item.notes.isNullOrBlank()) {
                builder.bold(true)
                builder.wrappedText(">>> OBS: ${item.notes.uppercase()}", "   ")
                builder.bold(false)
            }
            builder.feed(1)
        }

        if (!kitchen.generalNotes.isNullOrBlank()) {
            builder.hr()
            builder.bold(true).textLine("OBSERVACOES DO PEDIDO:")
            builder.wrappedText(kitchen.generalNotes)
            builder.bold(false)
        }

        builder.doubleHr()
        builder.cut()

        return builder.build()
    }

    /**
     * Builds Cash Closing / Fechamento de Caixa Report
     */
    fun buildCashClosingReceipt(cash: CashClosingPayload, paperWidth: Int = 58): ByteArray {
        val builder = EscPosBuilder(paperWidth)

        builder.alignCenter()
            .bold(true)
            .textSizeDoubleHeight()
            .textLine(cash.establishmentName ?: "TEM NA AREA")
            .textSizeNormal()
            .textLine("FECHAMENTO DE CAIXA")
            .doubleHr()

        builder.alignLeft()
        if (!cash.operatorName.isNullOrBlank()) {
            builder.textLine("Operador: ${cash.operatorName}")
        }
        if (!cash.openingDate.isNullOrBlank()) {
            builder.textLine("Abertura: ${cash.openingDate}")
        }
        builder.textLine("Fechamento: ${cash.closingDate ?: getCurrentTimestamp()}")
        builder.hr()

        builder.twoColumns("Fundo de Caixa:", "R$ ${cash.initialCash}")
        builder.twoColumns("Total de Vendas:", "R$ ${cash.totalSales}")

        if (cash.breakdownByMethod.isNotEmpty()) {
            builder.hr('-')
            builder.bold(true).textLine("VENDAS POR FORMA DE PAGTO:").bold(false)
            for ((method, amount) in cash.breakdownByMethod) {
                builder.twoColumns(method, "R$ $amount")
            }
        }

        if (!cash.supplies.isNullOrBlank()) {
            builder.twoColumns("Suprimentos (+):", "R$ ${cash.supplies}")
        }
        if (!cash.withdrawals.isNullOrBlank()) {
            builder.twoColumns("Sangrias (-):", "R$ ${cash.withdrawals}")
        }

        builder.hr()
        if (!cash.expectedInCash.isNullOrBlank()) {
            builder.twoColumns("Dinheiro Esperado:", "R$ ${cash.expectedInCash}")
        }
        if (!cash.countedInCash.isNullOrBlank()) {
            builder.twoColumns("Dinheiro Informado:", "R$ ${cash.countedInCash}")
        }
        if (!cash.difference.isNullOrBlank()) {
            builder.bold(true)
            builder.twoColumns("Diferenca:", "R$ ${cash.difference}")
            builder.bold(false)
        }

        builder.doubleHr()
        builder.alignCenter()
            .feed(2)
            .textLine("_______________________________")
            .textLine("Assinatura do Responsavel")
            .feed(1)
            .cut()

        return builder.build()
    }
}

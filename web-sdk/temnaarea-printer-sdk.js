/**
 * Tem na Área - Universal Printing SDK (Web & App)
 * 
 * Supports:
 * 1. Native Android App Printing (via window.TemNaAreaPrinter ESC/POS bridge)
 * 2. Standard Web Browser Printing (via window.print() / HTML thermal receipt template)
 * 3. Automatic Mode: auto-detects Native App. If present, uses native; otherwise falls back to Web Print.
 */
(function (root, factory) {
    if (typeof define === 'function' && define.amd) {
        define([], factory);
    } else if (typeof module === 'object' && module.exports) {
        module.exports = factory();
    } else {
        root.TemNaAreaPrinterClient = factory();
    }
}(typeof self !== 'undefined' ? self : this, function () {

    const PrintMode = {
        AUTO: 'AUTO',       // Uses Native if inside App, otherwise Web
        NATIVE: 'NATIVE',   // Forces Native App ESC/POS bridge
        WEB: 'WEB'          // Forces standard Web print dialog
    };

    class TemNaAreaPrinterSDK {
        constructor() {
            this.currentMode = PrintMode.AUTO;
        }

        /**
         * Sets active printing mode: AUTO, NATIVE, or WEB
         */
        setMode(mode) {
            if (PrintMode[mode]) {
                this.currentMode = mode;
            }
        }

        /**
         * Checks if the Native Android ESC/POS bridge is available
         */
        isNativeAvailable() {
            try {
                if (typeof window !== 'undefined' && window.TemNaAreaPrinter && typeof window.TemNaAreaPrinter.isAvailable === 'function') {
                    const raw = window.TemNaAreaPrinter.isAvailable();
                    const parsed = typeof raw === 'string' ? JSON.parse(raw) : raw;
                    return parsed && parsed.success === true;
                }
            } catch (e) {
                console.warn('[TemNaAreaPrinter] Error checking native bridge:', e);
            }
            return false;
        }

        /**
         * Returns printer connection and queue status from Native App
         */
        async getStatus() {
            if (!this.isNativeAvailable()) {
                return {
                    success: true,
                    data: {
                        isAvailable: false,
                        isConnected: false,
                        statusMessage: 'Ambiente Web - Impressão via Navegador'
                    }
                };
            }
            try {
                const res = window.TemNaAreaPrinter.getStatus();
                return JSON.parse(res);
            } catch (e) {
                return { success: false, error: e.message };
            }
        }

        /**
         * Lists paired Bluetooth printers (Native only)
         */
        async listPrinters() {
            if (!this.isNativeAvailable()) {
                return { success: false, error: 'Recurso disponível apenas no aplicativo Android.' };
            }
            try {
                const res = window.TemNaAreaPrinter.listPrinters();
                return JSON.parse(res);
            } catch (e) {
                return { success: false, error: e.message };
            }
        }

        /**
         * Sets default printer (Native only)
         */
        async setDefaultPrinter(device) {
            if (!this.isNativeAvailable()) {
                return { success: false, error: 'Recurso disponível apenas no aplicativo Android.' };
            }
            try {
                const res = window.TemNaAreaPrinter.setDefaultPrinter(JSON.stringify(device));
                return JSON.parse(res);
            } catch (e) {
                return { success: false, error: e.message };
            }
        }

        /**
         * Opens Native Printer Settings screen
         */
        openNativeSettings() {
            if (this.isNativeAvailable() && typeof window.TemNaAreaPrinter.openNativeSettings === 'function') {
                window.TemNaAreaPrinter.openNativeSettings();
            } else {
                console.info('[TemNaAreaPrinter] Native settings only available inside Android App');
            }
        }

        /**
         * Sends a Test Print
         */
        async printTest() {
            if (this.shouldUseNative()) {
                try {
                    const res = window.TemNaAreaPrinter.testPrint(JSON.stringify({}));
                    return JSON.parse(res);
                } catch (e) {
                    console.error('[TemNaAreaPrinter] Native test print error, falling back to Web:', e);
                }
            }
            return this.fallbackWebPrint({ orderNumber: 'TESTE', total: '0.00' });
        }

        /**
         * Prints Customer / Order Receipt
         * @param {Object} orderData 
         */
        async printOrder(orderData) {
            // Ensure unique printJobId for idempotency
            if (!orderData.printJobId) {
                orderData.printJobId = `order_${orderData.orderNumber || Date.now()}_${Date.now()}`;
            }

            if (this.shouldUseNative()) {
                try {
                    const jsonPayload = JSON.stringify(orderData);
                    const rawResult = window.TemNaAreaPrinter.printOrder(jsonPayload);
                    const parsed = JSON.parse(rawResult);

                    if (parsed.success) {
                        return parsed;
                    }
                    console.warn('[TemNaAreaPrinter] Native print failed with message:', parsed.error);
                    // If in AUTO mode, optionally fallback or report status
                    if (this.currentMode === PrintMode.AUTO) {
                        console.info('[TemNaAreaPrinter] Fallback to Web Print dialog...');
                        return this.fallbackWebPrint(orderData);
                    }
                    return parsed;
                } catch (e) {
                    console.error('[TemNaAreaPrinter] Exception calling native bridge:', e);
                    if (this.currentMode === PrintMode.AUTO) {
                        return this.fallbackWebPrint(orderData);
                    }
                    return { success: false, error: e.message };
                }
            } else {
                return this.fallbackWebPrint(orderData);
            }
        }

        /**
         * Prints Kitchen Order
         * @param {Object} kitchenData 
         */
        async printKitchenOrder(kitchenData) {
            if (!kitchenData.printJobId) {
                kitchenData.printJobId = `kitchen_${kitchenData.orderNumber || Date.now()}_${Date.now()}`;
            }

            if (this.shouldUseNative()) {
                try {
                    const rawResult = window.TemNaAreaPrinter.printKitchenOrder(JSON.stringify(kitchenData));
                    return JSON.parse(rawResult);
                } catch (e) {
                    console.error('[TemNaAreaPrinter] Native kitchen print error:', e);
                    return this.fallbackWebKitchenPrint(kitchenData);
                }
            } else {
                return this.fallbackWebKitchenPrint(kitchenData);
            }
        }

        /**
         * Prints Cash Closing report
         * @param {Object} cashData 
         */
        async printCashClosing(cashData) {
            if (!cashData.printJobId) {
                cashData.printJobId = `cash_${Date.now()}`;
            }

            if (this.shouldUseNative()) {
                try {
                    const rawResult = window.TemNaAreaPrinter.printCashClosing(JSON.stringify(cashData));
                    return JSON.parse(rawResult);
                } catch (e) {
                    console.error('[TemNaAreaPrinter] Native cash closing error:', e);
                    return this.fallbackWebPrint(cashData);
                }
            } else {
                return this.fallbackWebPrint(cashData);
            }
        }

        // --- Internal Helpers ---

        shouldUseNative() {
            if (this.currentMode === PrintMode.WEB) return false;
            if (this.currentMode === PrintMode.NATIVE) return true;
            return this.isNativeAvailable(); // AUTO mode
        }

        /**
         * Preserved Web Printing mechanism (standard browser window.print with 58mm/80mm thermal CSS)
         */
        fallbackWebPrint(order) {
            const printWindow = window.open('', '_blank', 'width=380,height=600');
            if (!printWindow) {
                // If pop-up is blocked, trigger window.print directly
                window.print();
                return { success: true, mode: 'WEB_DIRECT' };
            }

            const itemsHtml = (order.items || []).map(item => `
                <div style="display:flex; justify-content:space-between; margin: 4px 0;">
                    <span>${item.quantity}x ${item.name}</span>
                    <span>R$ ${item.totalPrice || item.unitPrice || '0.00'}</span>
                </div>
                ${item.notes ? `<div style="font-size: 10px; color: #555; margin-left: 8px;">OBS: ${item.notes}</div>` : ''}
            `).join('');

            const receiptHtml = `
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="utf-8">
                    <title>Pedido #${order.orderNumber || ''}</title>
                    <style>
                        @page { margin: 0; size: 58mm auto; }
                        body {
                            font-family: 'Courier New', Courier, monospace;
                            width: 58mm;
                            margin: 0 auto;
                            padding: 8px;
                            font-size: 12px;
                            color: #000;
                        }
                        .text-center { text-align: center; }
                        .text-right { text-align: right; }
                        .bold { font-weight: bold; }
                        .hr { border-bottom: 1px dashed #000; margin: 6px 0; }
                        .title { font-size: 15px; font-weight: bold; }
                    </style>
                </head>
                <body>
                    <div class="text-center">
                        <div class="title">${order.establishmentName || 'TEM NA ÁREA'}</div>
                        <div>${order.establishmentPhone || ''}</div>
                        <div class="hr"></div>
                        <div class="bold">PEDIDO #${order.orderNumber || '0000'}</div>
                        <div>${order.orderType ? 'Tipo: ' + order.orderType : ''} ${order.tableNumber ? '| MESA: ' + order.tableNumber : ''}</div>
                        <div style="font-size: 10px;">${order.dateTime || new Date().toLocaleString('pt-BR')}</div>
                    </div>
                    <div class="hr"></div>
                    ${order.customerName ? `<div>Cliente: ${order.customerName}</div><div class="hr"></div>` : ''}
                    <div class="bold" style="display:flex; justify-content:space-between;">
                        <span>ITEM</span>
                        <span>TOTAL</span>
                    </div>
                    <div class="hr"></div>
                    ${itemsHtml}
                    <div class="hr"></div>
                    <div style="display:flex; justify-content:space-between;" class="bold">
                        <span>TOTAL:</span>
                        <span>R$ ${order.total || '0.00'}</span>
                    </div>
                    ${order.paymentMethod ? `<div style="display:flex; justify-content:space-between;"><span>Forma Pgto:</span><span>${order.paymentMethod}</span></div>` : ''}
                    <div class="hr"></div>
                    <div class="text-center" style="font-size: 10px; margin-top: 8px;">
                        Obrigado pela preferência!<br>
                        www.temnaarea.site
                    </div>
                    <script>
                        window.onload = function() {
                            window.print();
                            setTimeout(function() { window.close(); }, 500);
                        };
                    </script>
                </body>
                </html>
            `;

            printWindow.document.open();
            printWindow.document.write(receiptHtml);
            printWindow.document.close();
            return { success: true, mode: 'WEB_POPUP' };
        }

        fallbackWebKitchenPrint(kitchen) {
            const printWindow = window.open('', '_blank', 'width=380,height=600');
            if (!printWindow) {
                window.print();
                return { success: true, mode: 'WEB_DIRECT' };
            }

            const itemsHtml = (kitchen.items || []).map(item => `
                <div style="margin: 8px 0; font-size: 14px; font-weight: bold;">
                    ${item.quantity}x ${item.name}
                    ${item.notes ? `<div style="font-size: 11px; font-weight: normal; margin-left: 10px;">>>> OBS: ${item.notes}</div>` : ''}
                </div>
            `).join('');

            const html = `
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="utf-8">
                    <title>Cozinha #${kitchen.orderNumber || ''}</title>
                    <style>
                        @page { margin: 0; size: 58mm auto; }
                        body { font-family: monospace; width: 58mm; padding: 6px; font-size: 12px; }
                        .text-center { text-align: center; }
                        .hr { border-bottom: 2px solid #000; margin: 6px 0; }
                    </style>
                </head>
                <body>
                    <div class="text-center">
                        <h2 style="margin: 4px 0;">${kitchen.sector || 'COZINHA'}</h2>
                        <div class="hr"></div>
                        <div style="font-size: 16px; font-weight: bold;">PEDIDO #${kitchen.orderNumber}</div>
                        ${kitchen.tableNumber ? `<div style="font-size: 14px; font-weight: bold;">MESA: ${kitchen.tableNumber}</div>` : ''}
                        <div>${kitchen.dateTime || new Date().toLocaleTimeString('pt-BR')}</div>
                    </div>
                    <div class="hr"></div>
                    ${itemsHtml}
                    <div class="hr"></div>
                    <script>
                        window.onload = function() { window.print(); setTimeout(function() { window.close(); }, 500); };
                    </script>
                </body>
                </html>
            `;
            printWindow.document.open();
            printWindow.document.write(html);
            printWindow.document.close();
            return { success: true, mode: 'WEB_KITCHEN_POPUP' };
        }
    }

    return new TemNaAreaPrinterSDK();
}));

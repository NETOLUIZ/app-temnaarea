export interface PrinterDevice {
    name: string;
    address: string;
    type?: 'BLUETOOTH' | 'USB' | 'WIFI';
    isBonded?: boolean;
    isConnected?: boolean;
    paperWidth?: number;
}

export interface PrinterStatus {
    isAvailable: boolean;
    isConnected: boolean;
    deviceName?: string;
    deviceAddress?: string;
    paperWidth?: number;
    pendingJobsCount?: number;
    statusMessage?: string;
}

export interface OrderItem {
    name: string;
    quantity: number;
    unitPrice?: string;
    totalPrice: string;
    notes?: string;
    complements?: string[];
}

export interface OrderPrintPayload {
    printJobId?: string;
    paperWidth?: number;
    establishmentName?: string;
    establishmentPhone?: string;
    establishmentAddress?: string;
    orderNumber: string;
    orderType?: string;
    tableNumber?: string;
    customerName?: string;
    customerPhone?: string;
    deliveryAddress?: string;
    items: OrderItem[];
    subtotal?: string;
    deliveryFee?: string;
    discount?: string;
    total: string;
    paymentMethod?: string;
    changeFor?: string;
    notes?: string;
    dateTime?: string;
    qrCodeData?: string;
}

export interface KitchenItem {
    name: string;
    quantity: number;
    notes?: string;
    complements?: string[];
}

export interface KitchenPrintPayload {
    printJobId?: string;
    paperWidth?: number;
    sector?: string;
    orderNumber: string;
    tableNumber?: string;
    customerName?: string;
    waiterName?: string;
    dateTime?: string;
    items: KitchenItem[];
    generalNotes?: string;
}

export interface CashClosingPayload {
    printJobId?: string;
    establishmentName?: string;
    operatorName?: string;
    openingDate?: string;
    closingDate?: string;
    initialCash: string;
    totalSales: string;
    breakdownByMethod?: Record<string, string>;
    supplies?: string;
    withdrawals?: string;
    expectedInCash?: string;
    countedInCash?: string;
    difference?: string;
}

export interface PrintResponse {
    success: boolean;
    data?: any;
    message?: string;
    error?: string;
    errorCode?: string;
    mode?: string;
}

export interface TemNaAreaPrinterSDK {
    setMode(mode: 'AUTO' | 'NATIVE' | 'WEB'): void;
    isNativeAvailable(): boolean;
    getStatus(): Promise<PrintResponse>;
    listPrinters(): Promise<PrintResponse>;
    setDefaultPrinter(device: PrinterDevice): Promise<PrintResponse>;
    openNativeSettings(): void;
    printTest(): Promise<PrintResponse>;
    printOrder(orderData: OrderPrintPayload): Promise<PrintResponse>;
    printKitchenOrder(kitchenData: KitchenPrintPayload): Promise<PrintResponse>;
    printCashClosing(cashData: CashClosingPayload): Promise<PrintResponse>;
}

declare const TemNaAreaPrinterClient: TemNaAreaPrinterSDK;
export default TemNaAreaPrinterClient;

package com.temnaarea.app.config

object AppConfig {
    // Default production URL for the Tem na Área SaaS
    const val DEFAULT_PRODUCTION_URL = "https://temnaarea.site"
    const val SUPER_ADMIN_URL = "https://super.temnaarea.site"
    const val DEFAULT_STAGING_URL = "https://staging.temnaarea.site"
    const val DEFAULT_DEV_URL = "http://10.0.2.2:3000" // Android emulator localhost

    // Whitelisted host suffixes allowed to load within the native WebView and access the Bridge
    val ALLOWED_DOMAINS = listOf(
        "temnaarea.site",
        "temnaarea.com.br",
        "temnaarea.com",
        "localhost",
        "10.0.2.2"
    )

    // JS Bridge Object Name injected into the DOM
    const val JAVASCRIPT_BRIDGE_NAME = "TemNaAreaPrinter"

    // SharedPreferences Keys
    const val PREFS_NAME = "temnaarea_app_prefs"
    const val KEY_SAVED_TENANT = "saved_tenant_slug"
    const val KEY_DEFAULT_PRINTER_ADDRESS = "default_printer_address"
    const val KEY_DEFAULT_PRINTER_NAME = "default_printer_name"
    const val KEY_DEFAULT_PRINTER_TYPE = "default_printer_type"
    const val KEY_DEFAULT_PAPER_WIDTH = "default_paper_width"
    const val KEY_CUSTOM_URL = "custom_saas_url"

    // Default Printer Settings
    const val DEFAULT_PAPER_WIDTH_MM = 58 // 58mm (32 chars) by default for POS
    const val LARGE_PAPER_WIDTH_MM = 80   // 80mm (48 chars)
}

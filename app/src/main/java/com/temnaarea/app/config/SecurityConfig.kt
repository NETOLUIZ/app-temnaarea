package com.temnaarea.app.config

import android.net.Uri

object SecurityConfig {

    /**
     * Validates whether a given URL is authorized to be loaded within the app WebView
     * and communicate with the Native JavaScript Printer Bridge.
     */
    fun isAuthorizedUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = try {
            Uri.parse(url)
        } catch (e: Exception) {
            return false
        }

        val host = uri.host ?: return false

        // Always require HTTPS in production unless on local debug IP
        val isLocal = host == "localhost" || host == "10.0.2.2" || host == "127.0.0.1"
        if (!isLocal && uri.scheme != "https") {
            return false
        }

        // Match against allowed domain list
        return AppConfig.ALLOWED_DOMAINS.any { allowedDomain ->
            host == allowedDomain || host.endsWith(".$allowedDomain")
        }
    }
}

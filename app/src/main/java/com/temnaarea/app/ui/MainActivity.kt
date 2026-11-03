package com.temnaarea.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.net.http.SslError
import android.os.Bundle
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.temnaarea.app.bridge.TemNaAreaPrinterBridge
import com.temnaarea.app.config.AppConfig
import com.temnaarea.app.config.SecurityConfig
import com.temnaarea.app.databinding.ActivityMainBinding
import com.temnaarea.app.util.NetworkUtils
import com.temnaarea.app.util.PermissionHelper

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val prefs by lazy { getSharedPreferences(AppConfig.PREFS_NAME, Context.MODE_PRIVATE) }

    private var currentLoadedUrl: String? = null

    private val bluetoothPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Permissions handled gracefully */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Clean background canvas
        window.decorView.setBackgroundColor(Color.WHITE)

        setupBackNavigation()
        setupSwipeRefresh()
        setupWebView()
        setupTenantSelector()
        checkInitialPermissions()

        checkSavedEstablishmentAndLoad()
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.swipeRefresh.visibility == View.VISIBLE) {
                    if (binding.webView.canGoBack()) {
                        binding.webView.goBack()
                    } else {
                        // Return to store selection screen
                        showTenantSelector()
                    }
                } else {
                    finish()
                }
            }
        })
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setColorSchemeResources(
            com.temnaarea.app.R.color.accent_magenta,
            com.temnaarea.app.R.color.accent_yellow
        )
        binding.swipeRefresh.setOnRefreshListener {
            if (NetworkUtils.isOnline(this)) {
                binding.webView.reload()
            } else {
                binding.swipeRefresh.isRefreshing = false
                showErrorScreen()
            }
        }

        binding.btnRetry.setOnClickListener {
            currentLoadedUrl?.let { loadUrl(it) } ?: showTenantSelector()
        }

    }

    private fun setupTenantSelector() {
        binding.btnEnterAdmin.setOnClickListener {
            val slug = getSanitizedSlug() ?: return@setOnClickListener
            // Save slug for future convenience
            prefs.edit().putString(AppConfig.KEY_SAVED_TENANT, slug).apply()
            hideKeyboard()
            // Opens Admin Panel / PDV Login Screen
            loadUrl("https://$slug.temnaarea.site/admin")
        }

        binding.btnEnterCustomer.setOnClickListener {
            val slug = getSanitizedSlug() ?: return@setOnClickListener
            prefs.edit().putString(AppConfig.KEY_SAVED_TENANT, slug).apply()
            hideKeyboard()
            // Opens Customer Ordering Catalog Screen
            loadUrl("https://$slug.temnaarea.site")
        }

        binding.btnEnterKitchen.setOnClickListener {
            val slug = getSanitizedSlug() ?: return@setOnClickListener
            prefs.edit().putString(AppConfig.KEY_SAVED_TENANT, slug).apply()
            hideKeyboard()
            // Opens Kitchen KDS Display Screen
            loadUrl("https://$slug.temnaarea.site/cozinha")
        }

        binding.btnEnterWaiter.setOnClickListener {
            val slug = getSanitizedSlug() ?: return@setOnClickListener
            prefs.edit().putString(AppConfig.KEY_SAVED_TENANT, slug).apply()
            hideKeyboard()
            // Opens Waiter Ordering Screen
            loadUrl("https://$slug.temnaarea.site/garcom")
        }

        binding.btnEnterDelivery.setOnClickListener {
            val slug = getSanitizedSlug() ?: return@setOnClickListener
            prefs.edit().putString(AppConfig.KEY_SAVED_TENANT, slug).apply()
            hideKeyboard()
            // Opens Delivery Driver Screen
            loadUrl("https://$slug.temnaarea.site/entregador")
        }

        binding.btnOpenPrinterSettings.setOnClickListener {
            openPrinterSettings()
        }
    }

    private fun getSanitizedSlug(): String? {
        val rawInput = binding.etTenantSlug.text?.toString()?.trim() ?: ""
        if (rawInput.isEmpty()) {
            binding.tvInputError.text = "Digite o identificador da loja"
            binding.tvInputError.visibility = View.VISIBLE
            return null
        }
        binding.tvInputError.visibility = View.GONE

        return rawInput
            .replace("https://", "")
            .replace("http://", "")
            .replace(".temnaarea.site", "")
            .replace(".temnaarea.com.br", "")
            .replace("/admin", "")
            .replace("/cozinha", "")
            .replace("/garcom", "")
            .replace("/entregador", "")
            .replace("/", "")
            .trim()
            .lowercase()
    }

    private fun checkSavedEstablishmentAndLoad() {
        val savedTenant = prefs.getString(AppConfig.KEY_SAVED_TENANT, null)
        if (!savedTenant.isNullOrBlank()) {
            binding.etTenantSlug.setText(savedTenant)
        }
        // Always present clean options screen on launch
        showTenantSelector()
    }

    private fun showTenantSelector() {
        binding.swipeRefresh.visibility = View.GONE
        binding.layoutError.visibility = View.GONE
        binding.layoutTenantSelector.visibility = View.VISIBLE
        binding.progressBar.visibility = View.GONE
    }

    private fun openPrinterSettings() {
        val intent = Intent(this, PrinterSettingsActivity::class.java)
        startActivity(intent)
    }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(binding.root.windowToken, 0)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        binding.webView.setBackgroundColor(Color.WHITE)
        binding.webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)

        val settings = binding.webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.textZoom = 100
        settings.allowFileAccess = true
        settings.allowContentAccess = true
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.mediaPlaybackRequiresUserGesture = false

        // Custom user agent
        val defaultUserAgent = settings.userAgentString
        settings.userAgentString = "$defaultUserAgent TemNaAreaApp/1.0.0 (Android Native App)"

        // Attach JavaScript Bridge
        binding.webView.addJavascriptInterface(
            TemNaAreaPrinterBridge(this),
            AppConfig.JAVASCRIPT_BRIDGE_NAME
        )

        binding.webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (newProgress < 100) {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.progressBar.progress = newProgress
                } else {
                    binding.progressBar.visibility = View.GONE
                    binding.swipeRefresh.isRefreshing = false
                }
            }
        }

        binding.webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                binding.layoutError.visibility = View.GONE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                binding.swipeRefresh.isRefreshing = false
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    showErrorScreen()
                }
            }

            @SuppressLint("WebViewClientOnReceivedSslError")
            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?
            ) {
                val failingUrl = error?.url
                if (SecurityConfig.isAuthorizedUrl(failingUrl)) {
                    handler?.proceed()
                } else {
                    handler?.cancel()
                }
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url?.toString() ?: return false

                // 1. External URI Schemes (WhatsApp, Phone Call, Maps, etc.)
                if (url.startsWith("tel:") || url.startsWith("mailto:") || 
                    url.startsWith("whatsapp:") || url.startsWith("intent:")) {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        startActivity(intent)
                    } catch (_: Exception) {}
                    return true
                }

                // 2. SaaS Whitelist Check
                if (SecurityConfig.isAuthorizedUrl(url)) {
                    return false
                }

                // 3. External link: Open in system browser
                return try {
                    val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    startActivity(browserIntent)
                    true
                } catch (e: Exception) {
                    false
                }
            }
        }
    }

    private fun loadUrl(targetUrl: String) {
        if (!NetworkUtils.isOnline(this)) {
            showErrorScreen()
            return
        }

        currentLoadedUrl = targetUrl

        binding.layoutTenantSelector.visibility = View.GONE
        binding.layoutError.visibility = View.GONE
        binding.swipeRefresh.visibility = View.VISIBLE

        binding.webView.loadUrl(targetUrl)
    }

    private fun showErrorScreen() {
        binding.swipeRefresh.visibility = View.GONE
        binding.layoutTenantSelector.visibility = View.GONE
        binding.layoutError.visibility = View.VISIBLE
        binding.swipeRefresh.isRefreshing = false
        binding.progressBar.visibility = View.GONE
    }

    private fun checkInitialPermissions() {
        if (!PermissionHelper.hasBluetoothPermissions(this)) {
            bluetoothPermissionLauncher.launch(PermissionHelper.getRequiredBluetoothPermissions())
        }
    }

    override fun onDestroy() {
        binding.webView.removeJavascriptInterface(AppConfig.JAVASCRIPT_BRIDGE_NAME)
        binding.webView.destroy()
        super.onDestroy()
    }
}


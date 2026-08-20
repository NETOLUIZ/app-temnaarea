package com.temnaarea.app.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.net.http.SslError
import android.os.Bundle
import android.view.View
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.temnaarea.app.bridge.TemNaAreaPrinterBridge
import com.temnaarea.app.config.AppConfig
import com.temnaarea.app.config.SecurityConfig
import com.temnaarea.app.databinding.ActivityMainBinding
import com.temnaarea.app.util.NetworkUtils
import com.temnaarea.app.util.PermissionHelper

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val bluetoothPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Permissions handled gracefully */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Set clean white background to prevent any black screen flicker during startup
        window.decorView.setBackgroundColor(Color.WHITE)

        setupBackNavigation()
        setupSwipeRefresh()
        setupWebView()
        checkInitialPermissions()

        loadSaaS()
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.webView.canGoBack()) {
                    binding.webView.goBack()
                } else {
                    finish()
                }
            }
        })
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setColorSchemeResources(
            com.temnaarea.app.R.color.primary,
            com.temnaarea.app.R.color.secondary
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
            loadSaaS()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        // Force Hardware Acceleration & White Canvas
        binding.webView.setBackgroundColor(Color.WHITE)
        binding.webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)

        val settings = binding.webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true
        settings.setSupportZoom(true)
        settings.builtInZoomControls = false
        settings.displayZoomControls = false
        settings.allowFileAccess = true
        settings.allowContentAccess = true
        settings.cacheMode = WebSettings.LOAD_DEFAULT

        // Performance & Media playback flags
        settings.mediaPlaybackRequiresUserGesture = false

        // Append custom user agent identifier for SaaS frontend detection
        val defaultUserAgent = settings.userAgentString
        settings.userAgentString = "$defaultUserAgent TemNaAreaApp/1.0.0 (Android Native App)"

        // Attach Native JavaScript Printer Bridge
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
                    // Allow valid subdomains of temnaarea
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
                    return false // Let WebView load authorized Tem na Área pages
                }

                // 3. Any external link: Open in system browser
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

    private fun loadSaaS() {
        if (!NetworkUtils.isOnline(this)) {
            showErrorScreen()
            return
        }

        binding.layoutError.visibility = View.GONE
        binding.webView.visibility = View.VISIBLE

        val targetUrl = AppConfig.DEFAULT_PRODUCTION_URL
        binding.webView.loadUrl(targetUrl)
    }

    private fun showErrorScreen() {
        binding.webView.visibility = View.GONE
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

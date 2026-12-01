package com.tosspayments.paymentsdk.activity

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.tosspayments.paymentsdk.R
import com.tosspayments.paymentsdk.TossPayments
import com.tosspayments.paymentsdk.extension.isWebLink
import com.tosspayments.paymentsdk.extension.openWebLink
import com.tosspayments.paymentsdk.interfaces.BridgeObject
import com.tosspayments.paymentsdk.interfaces.textBridgeMethod
import com.tosspayments.paymentsdk.model.Constants
import com.tosspayments.paymentsdk.navigation.PaymentNavigationPolicy
import com.tosspayments.paymentsdk.navigation.PaymentNavigator
import com.tosspayments.paymentsdk.view.PaymentWebView
import com.tosspayments.paymentsdk.view.PaymentWidgetContainer

internal class TossPaymentsWebActivity : AppCompatActivity() {
    companion object {
        fun getIntent(
            context: Context,
            domain: String?,
            data: String,
            redirectUrl: String? = null
        ): Intent {
            return Intent(context, TossPaymentsWebActivity::class.java)
                .putExtra(Constants.EXTRA_KEY_DOMAIN, domain)
                .putExtra(TossPayments.EXTRA_REDIRECT_URL, redirectUrl)
                .putExtra(Constants.EXTRA_KEY_DATA, data)
                .let { LaunchOrigin.mark(context, it) }
        }
    }

    private lateinit var webView: PaymentWebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!LaunchOrigin.admits(this, intent)) {
            finish()
            return
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.view_tosspayment)

        val rootView = findViewById<View>(R.id.payment_webview_container)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { v, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val imeBars = insets.getInsets(WindowInsetsCompat.Type.ime())
            val bottomInset = maxOf(sysBars.bottom, imeBars.bottom)

            v.setPadding(sysBars.left, sysBars.top, sysBars.right, bottomInset)
            insets
        }

        initViews()
        handleIntent(intent)
    }

    private fun initViews() {
        webView = findViewById<PaymentWebView>(R.id.webview_payment).apply {
            val methods = mapOf(textBridgeMethod("success") { handleSuccessResponse(it) })

            bridgeObjects = listOf(
                BridgeObject(PaymentWidgetContainer.INTERFACE_NAME_WIDGET, methods),
                BridgeObject(PaymentWebView.INTERFACE_NAME_PAYMENT, methods)
            )
        }
    }

    private fun handleSuccessResponse(response: String) {
        setResult(RESULT_OK, Intent().putExtra(Constants.EXTRA_KEY_DATA, response))
        finish()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)

        if (LaunchOrigin.admits(this, intent)) {
            handleIntent(intent)
        }
    }

    private fun handleIntent(intent: Intent?) {
        val html = intent?.getStringExtra(Constants.EXTRA_KEY_DATA).orEmpty()
        val domain = intent?.getStringExtra(Constants.EXTRA_KEY_DOMAIN).orEmpty()
        val redirectUrl = intent?.getStringExtra(TossPayments.EXTRA_REDIRECT_URL)
        webView.webViewClient = navigationClient(redirectUrl)
        webView.loadDocument(html, domain)
    }

    private fun navigationClient(redirectUrl: String?): WebViewClient {
        val navigator = PaymentNavigator(PaymentNavigationPolicy(null, redirectUrl))

        return object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                return navigator.overrides(
                    this@TossPaymentsWebActivity,
                    request?.url,
                    request?.isForMainFrame == true
                ) || leavesWebView(request)
            }
        }
    }

    private fun leavesWebView(request: WebResourceRequest?): Boolean {
        val uri = request?.url
        if (uri == null || !uri.isWebLink()) {
            return false
        }
        val redirected = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && request.isRedirect
        if (request.hasGesture() || redirected) {
            openWebLink(uri)
        }
        return true
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return if (keyCode == KeyEvent.KEYCODE_BACK && webView.canGoBack()) {
            webView.goBack()
            true
        } else {
            super.onKeyDown(keyCode, event)
        }
    }
}
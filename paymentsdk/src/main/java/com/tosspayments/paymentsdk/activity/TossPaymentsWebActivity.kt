package com.tosspayments.paymentsdk.activity

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.tosspayments.paymentsdk.R
import com.tosspayments.paymentsdk.interfaces.BridgeObject
import com.tosspayments.paymentsdk.interfaces.textBridgeMethod
import com.tosspayments.paymentsdk.model.Constants
import com.tosspayments.paymentsdk.view.PaymentWebView
import com.tosspayments.paymentsdk.view.PaymentWidgetContainer

internal class TossPaymentsWebActivity : AppCompatActivity() {
    companion object {
        fun getIntent(context: Context, domain: String?, data: String): Intent {
            return Intent(context, TossPaymentsWebActivity::class.java)
                .putExtra(Constants.EXTRA_KEY_DOMAIN, domain)
                .putExtra(Constants.EXTRA_KEY_DATA, data)
                .let(LaunchTickets::attach)
        }
    }

    private lateinit var webView: PaymentWebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!LaunchTickets.admits(intent, restored = savedInstanceState != null)) {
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

        if (LaunchTickets.admits(intent, restored = false)) {
            handleIntent(intent)
        }
    }

    private fun handleIntent(intent: Intent?) {
        val html = intent?.getStringExtra(Constants.EXTRA_KEY_DATA).orEmpty()
        val domain = intent?.getStringExtra(Constants.EXTRA_KEY_DOMAIN).orEmpty()
        webView.loadDocument(html, domain)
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
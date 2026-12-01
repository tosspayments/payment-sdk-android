package com.tosspayments.paymentsdk.view

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.ViewGroup
import android.webkit.ValueCallback
import android.widget.FrameLayout
import com.tosspayments.paymentsdk.R
import com.tosspayments.paymentsdk.extension.openWebLink
import com.tosspayments.paymentsdk.interfaces.BridgeObject
import com.tosspayments.paymentsdk.interfaces.PaymentWidgetJavascriptInterface
import com.tosspayments.paymentsdk.model.PaymentWidgetStatusListener
import com.tosspayments.paymentsdk.model.TossPaymentResult
import com.tosspayments.paymentsdk.navigation.PaymentNavigationPolicy
import com.tosspayments.paymentsdk.navigation.PaymentNavigator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

sealed class PaymentWidgetContainer(context: Context, attrs: AttributeSet? = null) :
    FrameLayout(context, attrs) {
    private val paymentWebView: PaymentWebView
    private var statusListener: PaymentWidgetStatusListener? = null

    protected open val widgetName: String
        get() = ""

    protected var methodRenderCalled = false

    companion object {
        internal const val INTERFACE_NAME_WIDGET = "PaymentWidgetAndroidSDK"

        internal const val EVENT_NAME = "name"
        internal const val EVENT_PARAMS = "params"

        internal const val EVENT_NAME_UPDATE_HEIGHT = "updateHeight"
        internal const val EVENT_NAME_WIDGET_STATUS = "widgetStatus"

        internal const val EVENT_PARAM_PAYMENT_METHOD_KEY = "paymentMethodKey"
        internal const val EVENT_PARAM_HEIGHT = "height"
        internal const val EVENT_PARAM_WIDGET = "widget"
        internal const val EVENT_PARAM_STATUS = "status"
    }

    init {
        LayoutInflater.from(context).inflate(R.layout.view_payment_widget, this, true).run {
            paymentWebView = findViewById<PaymentWebView>(R.id.webview_payment).apply {
                this@apply.layoutParams = this@apply.layoutParams.apply {
                    this.height = ViewGroup.LayoutParams.WRAP_CONTENT
                }

                isVerticalScrollBarEnabled = false
            }
        }
    }


    protected fun renderWidget(
        clientKey: String,
        customerKey: String,
        domain: String? = null,
        redirectUrl: String? = null,
        appendWidgetRenderScript: StringBuilder.() -> StringBuilder
    ) {
        val navigator = PaymentNavigator(PaymentNavigationPolicy(null, redirectUrl))
        val renderMethodScript = StringBuilder()
            .appendLine(PaymentScripts.paymentWidget(clientKey, customerKey, redirectUrl))
            .appendWidgetRenderScript()
            .toString()

        paymentWebView.loadHtml(
            domain,
            "tosspayment_widget.html",
            {
                evaluateScript(renderMethodScript)
                methodRenderCalled = true
            },
            { uri, toMainFrame ->
                navigator.overrides(context, uri, toMainFrame) || context.openWebLink(uri)
            }
        )
    }

    @Deprecated("This function is not intended for use outside the SDK.")
    fun evaluateJavascript(script: String, resultCallback: ValueCallback<String>? = null) {
        evaluateScript(script, resultCallback)
    }

    internal fun evaluateScript(script: String, resultCallback: ValueCallback<String>? = null) {
        paymentWebView.evaluateJavascript("javascript:$script", resultCallback)
    }

    @Deprecated("This function is not intended for use outside the SDK.")
    fun addJavascriptInterface(javascriptInterface: PaymentWidgetJavascriptInterface) {
        paymentWebView.addJavascriptInterface(
            javascriptInterface,
            INTERFACE_NAME_WIDGET
        )
    }

    internal fun setBridgeMethods(methods: Map<String, (List<String?>) -> Unit>) {
        paymentWebView.bridgeObjects = listOf(BridgeObject(INTERFACE_NAME_WIDGET, methods))
    }

    internal fun addPaymentWidgetStatusListener(statusListener: PaymentWidgetStatusListener?) {
        this.statusListener = statusListener
    }

    internal fun updateWidgetStatus(widget: String, status: String) {
        if (widget == widgetName) {
            CoroutineScope(Dispatchers.Main).launch {
                statusListener?.let {
                    when (status) {
                        "load" -> it.onLoad()
                    }
                }
            }
        }
    }

    internal fun onFail(fail: TossPaymentResult.Fail) {
        CoroutineScope(Dispatchers.Main).launch {
            statusListener?.onFail(fail)
        }
    }

    internal fun updateHeight(heightPx: Float?) {
        paymentWebView.setHeight(heightPx)
    }
}
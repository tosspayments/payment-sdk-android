package com.tosspayments.paymentsdk.view

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.webkit.*
import android.widget.FrameLayout
import com.tosspayments.paymentsdk.R
import com.tosspayments.paymentsdk.extension.openLink
import com.tosspayments.paymentsdk.interfaces.BridgeObject
import com.tosspayments.paymentsdk.interfaces.TossPaymentCallback
import com.tosspayments.paymentsdk.interfaces.errorBridgeMethod
import com.tosspayments.paymentsdk.model.TossPaymentResult
import com.tosspayments.paymentsdk.model.paymentinfo.TossPaymentInfo
import com.tosspayments.paymentsdk.model.paymentinfo.TossPaymentMethod
import org.json.JSONObject

@SuppressLint("SetJavaScriptEnabled")
class TossPaymentView(context: Context, attrs: AttributeSet? = null) :
    FrameLayout(context, attrs) {
    private val successUri = TossPaymentInfo.successUri
    private val failUri = TossPaymentInfo.failUri

    private val paymentWebView: PaymentWebView

    var callback: TossPaymentCallback? = null

    companion object {
        const val CONST_PAYMENT_KEY = "paymentKey"
        const val CONST_ORDER_ID = "orderId"
        const val CONST_AMOUNT = "amount"
        const val CONST_CODE = "code"
        const val CONST_MESSAGE = "message"
    }

    private fun getPaymentWebViewClient(onPageFinished: (WebView.() -> Unit)? = null): WebViewClient {
        return object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                showLoading(false)

                if (onPageFinished != null) {
                    view?.onPageFinished()
                }
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                return handleOverrideUrl(request?.url)
            }
        }
    }

    private fun handleOverrideUrl(requestedUri: Uri?): Boolean {
        return requestedUri?.let { uri ->
            val isSuccess =
                successUri.scheme.equals(uri.scheme) && successUri.host.equals(uri.host) && successUri.path.equals(
                    uri.path
                )

            val isCanceled = try {
                "PAY_PROCESS_CANCELED".equals(uri.getQueryParameter("code"), true)
            } catch (e: Exception) {
                false
            }

            val isFailed =
                failUri.scheme.equals(uri.scheme) && failUri.host.equals(uri.host) && failUri.path.equals(
                    uri.path
                )

            if (isSuccess) {
                callback?.run {
                    val additionalParameters = uri.queryParameterNames.filter { key ->
                        key !in arrayOf(CONST_PAYMENT_KEY, CONST_ORDER_ID, CONST_AMOUNT)
                    }.associateWith { key -> uri.getQueryParameter(key).orEmpty() }

                    val result = successResult(
                        paymentKey = uri.getQueryParameter(CONST_PAYMENT_KEY).orEmpty(),
                        orderId = uri.getQueryParameter(CONST_ORDER_ID).orEmpty(),
                        amount = uri.getQueryParameter(CONST_AMOUNT),
                        additionalParameters = additionalParameters
                    )

                    when (result) {
                        is TossPaymentResult.Success -> onSuccess(result)
                        is TossPaymentResult.Fail -> onFailed(result)
                    }
                    true
                } ?: false
            } else if (isFailed || isCanceled) {
                callback?.run {
                    onFailed(
                        TossPaymentResult.Fail(
                            errorCode = uri.getQueryParameter(CONST_CODE).orEmpty(),
                            errorMessage = uri.getQueryParameter(CONST_MESSAGE).orEmpty(),
                            orderId = uri.getQueryParameter(CONST_ORDER_ID).orEmpty()
                        )
                    )
                    true
                } ?: false
            } else {
                context.openLink(uri, webLinksLeaveApp = false)
            }
        } ?: false
    }

    init {
        LayoutInflater.from(context).inflate(R.layout.view_tosspayment, this, true).run {
            paymentWebView = findViewById<PaymentWebView>(R.id.webview_payment).apply {
                bridgeObjects = listOf(
                    BridgeObject(
                        PaymentWebView.INTERFACE_NAME_PAYMENT,
                        mapOf(errorBridgeMethod { callback?.onFailed(it) })
                    )
                )

                loadAsset("tosspayment.html")
            }
        }
    }

    fun requestPayment(clientKey: String, method: TossPaymentMethod, paymentInfo: TossPaymentInfo) {
        requestPayment(clientKey, method.displayName, paymentInfo.getPayload())
    }

    internal fun requestPayment(clientKey: String, methodName: String, payload: JSONObject) {
        requestPayment(PaymentScripts.requestPayment(clientKey, methodName, payload))
    }

    internal fun requestPaymentHtml(html: String, domain: String? = null) {
        showLoading(true)

        paymentWebView.run {
            webViewClient = getPaymentWebViewClient()

            loadDocument(html, domain)
        }
    }

    private fun requestPayment(paymentInfoPayload: String) {
        showLoading(true)

        paymentWebView.webViewClient = getPaymentWebViewClient {
            evaluateJavascript("javascript:$paymentInfoPayload", null)
        }
    }

    private fun showLoading(isShown: Boolean) {
        paymentWebView.visibility = if (isShown) View.GONE else View.VISIBLE
    }
}

internal fun successResult(
    paymentKey: String,
    orderId: String,
    amount: String?,
    additionalParameters: Map<String, String>
): TossPaymentResult {
    val paidAmount: Number = when (amount) {
        null -> 0
        else -> amount.toBigDecimalOrNull()?.toDouble()?.takeIf { it.isFinite() }
            ?: return TossPaymentResult.Fail(
                errorCode = "INVALID_AMOUNT",
                errorMessage = "결제 금액을 확인할 수 없습니다.",
                orderId = orderId
            )
    }

    return TossPaymentResult.Success(paymentKey, orderId, paidAmount, additionalParameters)
}

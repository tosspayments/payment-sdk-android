package com.tosspayments.paymentsdk.navigation

import android.net.Uri
import com.tosspayments.paymentsdk.interfaces.BridgeOrigin
import com.tosspayments.paymentsdk.model.paymentinfo.TossPaymentInfo

internal sealed class NavigationDecision {
    object Allow : NavigationDecision()
    object Cancel : NavigationDecision()
    data class Success(val uri: Uri) : NavigationDecision()
    data class Fail(val uri: Uri) : NavigationDecision()
    data class OpenExternally(val uri: Uri) : NavigationDecision()
}

internal class PaymentNavigationPolicy(private val resultOrderId: String?, redirectUrl: String?) {
    private val plainHttpOrigin = redirectUrl?.let { plainHttpOrigin(Uri.parse(it)) }

    fun decision(uri: Uri?, toMainFrame: Boolean): NavigationDecision {
        val scheme = uri?.scheme?.lowercase()
        return when {
            uri == null || scheme.isNullOrEmpty() -> NavigationDecision.Allow
            scheme != RESULT_SCHEME && reportsCancel(uri) -> NavigationDecision.Fail(uri)
            scheme == "https" -> httpsDecision(uri)
            scheme == "about" -> NavigationDecision.Allow
            scheme == "http" -> httpDecision(uri)
            scheme == RESULT_SCHEME -> resultDecision(uri, toMainFrame)
            scheme in UNOPENED_SCHEMES -> NavigationDecision.Cancel
            else -> NavigationDecision.OpenExternally(uri)
        }
    }

    private fun reportsCancel(uri: Uri): Boolean {
        return resultOrderId != null && uri.isHierarchical &&
            CANCEL_CODE.equals(uri.getQueryParameter(QUERY_CODE), ignoreCase = true)
    }

    private fun httpsDecision(uri: Uri): NavigationDecision {
        return if (uri.host.orEmpty().lowercase() in STORE_HOSTS) {
            NavigationDecision.OpenExternally(uri)
        } else {
            NavigationDecision.Allow
        }
    }

    private fun httpDecision(uri: Uri): NavigationDecision {
        return if (plainHttpOrigin?.allowsMessageFrom(originOf(uri)) == true) {
            NavigationDecision.Allow
        } else {
            NavigationDecision.Cancel
        }
    }

    private fun resultDecision(uri: Uri, toMainFrame: Boolean): NavigationDecision {
        val orderId = resultOrderId
        if (orderId == null || !toMainFrame || uri.host?.lowercase() != RESULT_HOST) {
            return NavigationDecision.Cancel
        }
        return when (uri.path) {
            SUCCESS_PATH -> successDecision(uri, orderId)
            FAIL_PATH -> NavigationDecision.Fail(uri)
            else -> NavigationDecision.Cancel
        }
    }

    private fun successDecision(uri: Uri, orderId: String): NavigationDecision {
        val values = uri.getQueryParameters(QUERY_ORDER_ID)
        if (values.all { it.isEmpty() }) {
            return NavigationDecision.Fail(missingOrderIdFailUri(orderId))
        }
        val value = values.singleOrNull() ?: return NavigationDecision.Cancel
        return if (value == orderId || value == Uri.decode(orderId)) {
            NavigationDecision.Success(uri)
        } else {
            NavigationDecision.Cancel
        }
    }

    companion object {
        const val QUERY_CODE = "code"
        const val QUERY_MESSAGE = "message"
        const val QUERY_ORDER_ID = "orderId"

        private val RESULT_SCHEME = TossPaymentInfo.successUri.scheme
        private val RESULT_HOST = TossPaymentInfo.successUri.host
        private val SUCCESS_PATH = TossPaymentInfo.successUri.path
        private val FAIL_PATH = TossPaymentInfo.failUri.path

        private const val CANCEL_CODE = "PAY_PROCESS_CANCELED"

        private val UNOPENED_SCHEMES = setOf("javascript", "file", "content", "data")

        /*
         * 삼성카드 백신 앱 onestore 링크 대응
         */
        private val STORE_HOSTS = setOf("m.onestore.co.kr", "m.onestore.net", "onesto.re")

        fun hasResultScheme(uri: Uri?): Boolean {
            return uri?.scheme.equals(RESULT_SCHEME, ignoreCase = true)
        }

        private fun plainHttpOrigin(redirectUri: Uri): BridgeOrigin? {
            return if (redirectUri.scheme.equals("http", ignoreCase = true)) originOf(redirectUri) else null
        }

        private fun originOf(uri: Uri): BridgeOrigin {
            return BridgeOrigin(uri.scheme, uri.host, uri.port)
        }

        private fun missingOrderIdFailUri(orderId: String): Uri {
            return TossPaymentInfo.failUri.buildUpon()
                .appendQueryParameter(QUERY_CODE, "INVALID_PAYMENT_RESULT")
                .appendQueryParameter(QUERY_MESSAGE, "결제 결과에 주문번호가 없습니다")
                .appendQueryParameter(QUERY_ORDER_ID, orderId)
                .build()
        }
    }
}

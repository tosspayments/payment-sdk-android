package com.tosspayments.paymentsdk.navigation

import android.content.Context
import android.net.Uri
import com.tosspayments.paymentsdk.extension.openExternally
import java.util.concurrent.atomic.AtomicBoolean

internal class PaymentNavigator(private val policy: PaymentNavigationPolicy) {
    private val resultDelivered = AtomicBoolean(false)

    fun overrides(
        context: Context,
        uri: Uri?,
        toMainFrame: Boolean,
        onSuccess: (Uri) -> Unit = {},
        onFail: (Uri) -> Unit = {}
    ): Boolean {
        when (val decision = policy.decision(uri, toMainFrame)) {
            NavigationDecision.Allow -> return false
            NavigationDecision.Cancel -> {}
            is NavigationDecision.Success -> deliverOnce { onSuccess(decision.uri) }
            is NavigationDecision.Fail -> deliverOnce { onFail(decision.uri) }
            is NavigationDecision.OpenExternally -> context.openExternally(decision.uri)
        }
        return true
    }

    fun deliverFailedResultLoad(
        uri: Uri?,
        toMainFrame: Boolean,
        onSuccess: (Uri) -> Unit,
        onFail: (Uri) -> Unit
    ) {
        if (!PaymentNavigationPolicy.hasResultScheme(uri)) {
            return
        }
        when (val decision = policy.decision(uri, toMainFrame)) {
            is NavigationDecision.Success -> deliverOnce { onSuccess(decision.uri) }
            is NavigationDecision.Fail -> deliverOnce { onFail(decision.uri) }
            else -> {}
        }
    }

    fun deliverOnce(deliver: () -> Unit) {
        if (resultDelivered.compareAndSet(false, true)) {
            deliver()
        }
    }
}

package com.tosspayments.paymentsdk.navigation

import android.net.Uri
import android.webkit.WebResourceRequest

internal fun webRequest(
    url: String,
    forMainFrame: Boolean = true,
    gesture: Boolean = false,
    redirect: Boolean = false
): WebResourceRequest {
    return object : WebResourceRequest {
        override fun getUrl(): Uri = Uri.parse(url)
        override fun isForMainFrame(): Boolean = forMainFrame
        override fun isRedirect(): Boolean = redirect
        override fun hasGesture(): Boolean = gesture
        override fun getMethod(): String = "GET"
        override fun getRequestHeaders(): Map<String, String> = emptyMap()
    }
}

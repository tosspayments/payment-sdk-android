package com.tosspayments.paymentsdk.extension

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URISyntaxException

internal enum class LinkAction { LOAD_IN_WEBVIEW, CANCEL, START_APP_INTENT, VIEW }

internal fun Context.openLink(uri: Uri, webLinksLeaveApp: Boolean): Boolean {
    return when (linkAction(uri.scheme, uri.host, webLinksLeaveApp)) {
        LinkAction.LOAD_IN_WEBVIEW -> false
        LinkAction.CANCEL -> true
        LinkAction.START_APP_INTENT -> startAppIntent(uri.toString())
        LinkAction.VIEW -> startView(uri)
    }
}

internal fun linkAction(scheme: String?, host: String?, webLinksLeaveApp: Boolean): LinkAction {
    return when (scheme.orEmpty().lowercase()) {
        "", "javascript" -> LinkAction.LOAD_IN_WEBVIEW
        "http" -> if (webLinksLeaveApp) LinkAction.VIEW else LinkAction.LOAD_IN_WEBVIEW
        "https" -> {
            if (webLinksLeaveApp || host.orEmpty().lowercase() in STORE_HOSTS) {
                LinkAction.VIEW
            } else {
                LinkAction.LOAD_IN_WEBVIEW
            }
        }
        "file", "content", "data" -> LinkAction.CANCEL
        "intent" -> LinkAction.START_APP_INTENT
        else -> LinkAction.VIEW
    }
}

internal fun Context.startAppIntent(url: String): Boolean {
    val appIntent = appIntent(url) ?: return false

    try {
        startActivity(appIntent)
        return true
    } catch (e: ActivityNotFoundException) {
        val packageName = appIntent.getPackage()

        if (!packageName.isNullOrBlank()) {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=$packageName")
                )
            )
            return true
        }
    }
    return false
}

internal fun appIntent(url: String): Intent? {
    return try {
        Intent.parseUri(url, Intent.URI_INTENT_SCHEME).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            component = null
            selector = null
        }
    } catch (e: URISyntaxException) {
        null
    }
}

private fun Context.startView(uri: Uri): Boolean {
    return try {
        startActivity(Intent(Intent.ACTION_VIEW, uri))
        true
    } catch (e: Exception) {
        false
    }
}

/*
 * 삼성카드 백신 앱 onestore 링크 대응
 */
private val STORE_HOSTS = setOf("m.onestore.co.kr", "m.onestore.net", "onesto.re")

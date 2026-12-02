package com.tosspayments.paymentsdk.extension

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URISyntaxException

internal fun Context.openExternally(uri: Uri): Boolean {
    return if (uri.scheme.equals("intent", ignoreCase = true)) {
        startAppIntent(uri.toString())
    } else {
        startView(uri)
    }
}

internal fun Context.openWebLink(uri: Uri?): Boolean {
    if (uri == null || !uri.isWebLink()) {
        return false
    }
    startView(uri)
    return true
}

internal fun Uri.isWebLink(): Boolean {
    return scheme.equals("http", ignoreCase = true) || scheme.equals("https", ignoreCase = true)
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

package com.tosspayments.paymentsdk.extension

import android.content.Context

@Deprecated("This function is not intended for use outside the SDK.")
fun Context.startSchemeIntent(url: String): Boolean {
    return startAppIntent(url)
}

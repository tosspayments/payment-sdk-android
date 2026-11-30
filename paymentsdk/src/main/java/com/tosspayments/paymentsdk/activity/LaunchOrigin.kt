package com.tosspayments.paymentsdk.activity

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Parcelable

internal object LaunchOrigin {
    private const val EXTRA_ORIGIN = "extraTossPaymentsLaunchOrigin"
    private const val ACTION_ORIGIN = "com.tosspayments.paymentsdk.action.LAUNCH_ORIGIN"

    fun mark(context: Context, intent: Intent): Intent {
        return intent.putExtra(EXTRA_ORIGIN, token(context, lookupFlags = 0))
    }

    fun admits(context: Context, intent: Intent?): Boolean {
        @Suppress("DEPRECATION")
        val presented = intent?.getParcelableExtra<Parcelable>(EXTRA_ORIGIN)
        return presented is PendingIntent && presented == token(context, PendingIntent.FLAG_NO_CREATE)
    }

    private fun token(context: Context, lookupFlags: Int): PendingIntent? {
        val application = context.applicationContext
        val immutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        return PendingIntent.getBroadcast(
            application,
            0,
            Intent(ACTION_ORIGIN).setPackage(application.packageName),
            immutable or lookupFlags
        )
    }
}

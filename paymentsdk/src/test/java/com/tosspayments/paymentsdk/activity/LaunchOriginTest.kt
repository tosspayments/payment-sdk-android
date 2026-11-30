package com.tosspayments.paymentsdk.activity

import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import android.os.Parcel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class LaunchOriginTest {
    private val application: Application = RuntimeEnvironment.getApplication()

    @Test
    fun `intent the SDK prepared is admitted`() {
        assertTrue(LaunchOrigin.admits(application, LaunchOrigin.mark(application, Intent())))
    }

    @Test
    fun `intent the SDK prepared is admitted after it is parceled to another process`() {
        val received = parceled(LaunchOrigin.mark(application, Intent()))

        assertTrue(LaunchOrigin.admits(application, received))
    }

    @Test
    fun `intent the SDK prepared is admitted each time it is delivered`() {
        val intent = LaunchOrigin.mark(application, Intent())

        assertTrue(LaunchOrigin.admits(application, intent))
        assertTrue(LaunchOrigin.admits(application, Intent(intent)))
    }

    @Test
    fun `intent without the SDK mark is not admitted`() {
        assertFalse(LaunchOrigin.admits(application, Intent()))
        assertFalse(LaunchOrigin.admits(application, null))
    }

    @Test
    fun `intent marked with another pending intent of the app is not admitted`() {
        val other = PendingIntent.getBroadcast(
            application,
            0,
            Intent("com.example.action.OTHER").setPackage(application.packageName),
            PendingIntent.FLAG_IMMUTABLE
        )

        assertFalse(LaunchOrigin.admits(application, Intent().putExtra(EXTRA_ORIGIN, other)))
    }

    @Test
    fun `intent marked with a plain value is not admitted`() {
        assertFalse(LaunchOrigin.admits(application, Intent().putExtra(EXTRA_ORIGIN, "sdk")))
    }

    private fun parceled(intent: Intent): Intent {
        val parcel = Parcel.obtain()
        intent.writeToParcel(parcel, 0)
        parcel.setDataPosition(0)
        return Intent.CREATOR.createFromParcel(parcel).also { parcel.recycle() }
    }

    private companion object {
        const val EXTRA_ORIGIN = "extraTossPaymentsLaunchOrigin"
    }
}

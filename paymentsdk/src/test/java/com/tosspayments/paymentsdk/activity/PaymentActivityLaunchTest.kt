package com.tosspayments.paymentsdk.activity

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.webkit.WebView
import com.tosspayments.paymentsdk.R
import com.tosspayments.paymentsdk.TossPayments
import com.tosspayments.paymentsdk.model.Constants
import com.tosspayments.paymentsdk.model.TossPaymentResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PaymentActivityLaunchTest {
    private val application: Application = RuntimeEnvironment.getApplication()

    @Test
    fun `payment window renders the document the SDK launched it with`() {
        val activity = paymentWindow(paymentWindowIntent("<p>first</p>")).create().get()

        assertFalse(activity.isFinishing)
        assertTrue(loadedDocument(activity).contains("<p>first</p>"))
        assertEquals("https://shop.example.com", loadedBaseUrl(activity))
    }

    @Test
    fun `payment window started without the SDK closes without rendering`() {
        val intent = Intent(application, TossPaymentActivity::class.java)
            .putExtra("extraPaymentDom", "<p>other</p>")
            .putExtra("extraOrderId", "order-1")
            .putExtra(Constants.EXTRA_KEY_DOMAIN, "shop.example.com")

        val activity = paymentWindow(intent).create().get()

        assertTrue(activity.isFinishing)
        assertNull(activity.findViewById<WebView>(R.id.webview_payment))
    }

    @Test
    fun `payment window started without the SDK reports a failed payment`() {
        val intent = Intent(application, TossPaymentActivity::class.java)
            .putExtra("extraPaymentDom", "<p>other</p>")
            .putExtra("extraOrderId", "order-1")

        val activity = paymentWindow(intent).create().get()

        @Suppress("DEPRECATION")
        val fail = shadowOf(activity).resultIntent
            .getParcelableExtra<TossPaymentResult.Fail>(TossPayments.EXTRA_PAYMENT_RESULT_FAILED)
        assertEquals(TossPayments.RESULT_PAYMENT_FAILED, shadowOf(activity).resultCode)
        assertEquals("INVALID_REQUEST", fail?.errorCode)
    }

    @Test
    fun `payment window started again with the same SDK request renders it`() {
        val intent = paymentWindowIntent("<p>first</p>")
        paymentWindow(intent).create()

        val activity = paymentWindow(Intent(intent)).create().get()

        assertFalse(activity.isFinishing)
        assertTrue(loadedDocument(activity).contains("<p>first</p>"))
    }

    @Test
    fun `restored payment window renders its original document`() {
        val intent = paymentWindowIntent("<p>first</p>")
        paymentWindow(intent).create()

        val activity = paymentWindow(intent).create(android.os.Bundle()).get()

        assertFalse(activity.isFinishing)
        assertTrue(loadedDocument(activity).contains("<p>first</p>"))
    }

    @Test
    fun `open payment window renders a new request from the SDK`() {
        val controller = paymentWindow(paymentWindowIntent("<p>first</p>")).create()

        controller.newIntent(paymentWindowIntent("<p>second</p>"))

        assertTrue(loadedDocument(controller.get()).contains("<p>second</p>"))
    }

    @Test
    fun `open payment window keeps its document when another intent arrives`() {
        val controller = paymentWindow(paymentWindowIntent("<p>first</p>")).create()
        val other = Intent(application, TossPaymentActivity::class.java)
            .putExtra("extraPaymentDom", "<p>other</p>")
            .putExtra("extraOrderId", "order-1")

        controller.newIntent(other)

        assertFalse(controller.get().isFinishing)
        assertTrue(loadedDocument(controller.get()).contains("<p>first</p>"))
    }

    @Test
    fun `web window renders the document the SDK launched it with`() {
        val intent = TossPaymentsWebActivity.getIntent(application, "shop.example.com", "<p>first</p>")

        val activity = webWindow(intent).create().get()

        assertFalse(activity.isFinishing)
        assertTrue(loadedDocument(activity).contains("<p>first</p>"))
        assertEquals("https://shop.example.com", loadedBaseUrl(activity))
    }

    @Test
    fun `web window started without the SDK closes without rendering`() {
        val intent = Intent(application, TossPaymentsWebActivity::class.java)
            .putExtra(Constants.EXTRA_KEY_DATA, "<p>other</p>")
            .putExtra(Constants.EXTRA_KEY_DOMAIN, "shop.example.com")

        val activity = webWindow(intent).create().get()

        assertTrue(activity.isFinishing)
        assertNull(activity.findViewById<WebView>(R.id.webview_payment))
    }

    @Test
    fun `web window started without the SDK closes with no result`() {
        val intent = Intent(application, TossPaymentsWebActivity::class.java)
            .putExtra(Constants.EXTRA_KEY_DATA, "<p>other</p>")

        val activity = webWindow(intent).create().get()

        assertEquals(Activity.RESULT_CANCELED, shadowOf(activity).resultCode)
        assertNull(shadowOf(activity).resultIntent)
    }

    @Test
    fun `restored web window renders its original document`() {
        val intent = TossPaymentsWebActivity.getIntent(application, null, "<p>first</p>")
        webWindow(intent).create()

        val activity = webWindow(intent).create(android.os.Bundle()).get()

        assertFalse(activity.isFinishing)
        assertTrue(loadedDocument(activity).contains("<p>first</p>"))
    }

    @Test
    fun `open web window renders a new request from the SDK`() {
        val controller = webWindow(
            TossPaymentsWebActivity.getIntent(application, null, "<p>first</p>")
        ).create()

        controller.newIntent(TossPaymentsWebActivity.getIntent(application, null, "<p>second</p>"))

        assertTrue(loadedDocument(controller.get()).contains("<p>second</p>"))
    }

    @Test
    fun `open web window keeps its document when another intent arrives`() {
        val controller = webWindow(
            TossPaymentsWebActivity.getIntent(application, null, "<p>first</p>")
        ).create()
        val other = Intent(application, TossPaymentsWebActivity::class.java)
            .putExtra(Constants.EXTRA_KEY_DATA, "<p>other</p>")

        controller.newIntent(other)

        assertFalse(controller.get().isFinishing)
        assertTrue(loadedDocument(controller.get()).contains("<p>first</p>"))
    }

    private fun paymentWindowIntent(document: String): Intent {
        return TossPaymentActivity.getIntent(application, document, "order-1", "shop.example.com")
    }

    private fun paymentWindow(intent: Intent): ActivityController<TossPaymentActivity> {
        return themed(Robolectric.buildActivity(TossPaymentActivity::class.java, intent))
    }

    private fun webWindow(intent: Intent): ActivityController<TossPaymentsWebActivity> {
        return themed(Robolectric.buildActivity(TossPaymentsWebActivity::class.java, intent))
    }

    private fun <T : Activity> themed(controller: ActivityController<T>): ActivityController<T> {
        controller.get().setTheme(androidx.appcompat.R.style.Theme_AppCompat)
        return controller
    }

    private fun loadedDocument(activity: Activity): String {
        return shadowOf(webView(activity)).lastLoadDataWithBaseURL.data
    }

    private fun loadedBaseUrl(activity: Activity): String? {
        return shadowOf(webView(activity)).lastLoadDataWithBaseURL.baseUrl
    }

    private fun webView(activity: Activity): WebView {
        return activity.findViewById(R.id.webview_payment)
    }
}

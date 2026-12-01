package com.tosspayments.paymentsdk.view

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import com.tosspayments.paymentsdk.R
import com.tosspayments.paymentsdk.navigation.webRequest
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PaymentWidgetLinkTest {
    private val application: Application = RuntimeEnvironment.getApplication()
    private val activity: Activity = Robolectric.buildActivity(Activity::class.java).setup().get()

    @Test
    fun `https link opens outside the app`() {
        val widget = paymentMethod(null)

        assertTrue(navigate(widget, "https://docs.tosspayments.com/terms"))

        val started = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals(Uri.parse("https://docs.tosspayments.com/terms"), started.data)
    }

    @Test
    fun `http link is not opened`() {
        val widget = paymentMethod("https://shop.example.com/callback")

        assertTrue(navigate(widget, "http://example.com/terms"))
        assertTrue(navigate(widget, "http://shop.example.com/callback"))

        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test
    fun `http link to the origin of an http redirect url opens outside the app`() {
        val widget = paymentMethod("http://localhost:3000/callback")

        assertTrue(navigate(widget, "http://localhost:3001/callback"))
        assertNull(shadowOf(activity).nextStartedActivity)

        assertTrue(navigate(widget, "http://localhost:3000/callback?code=1"))
        assertEquals(Uri.parse("http://localhost:3000/callback?code=1"), shadowOf(activity).nextStartedActivity.data)
    }

    @Test
    fun `result url and unopened schemes start nothing`() {
        val widget = paymentMethod(null)

        listOf(
            "tosspayments://payment/success?orderId=order-1&paymentKey=key&amount=1000",
            "tosspayments://payment/fail?code=A",
            "javascript:void(0)",
            "file:///tmp/a.html",
            "content://com.example/file",
            "data:text/plain,a"
        ).forEach {
            assertTrue(it, navigate(widget, it))
        }

        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test
    fun `app scheme link opens the app`() {
        val widget = paymentMethod(null)

        assertTrue(navigate(widget, "supertoss://pay?token=1"))

        assertEquals(Uri.parse("supertoss://pay?token=1"), shadowOf(activity).nextStartedActivity.data)
    }

    @Test
    fun `about page loads in the widget`() {
        assertFalse(navigate(paymentMethod(null), "about:blank"))
        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test
    fun `agreement widget follows the same links`() {
        val agreement = Agreement(activity).apply { renderAgreement("test_ck_1", "customer-1") }

        assertTrue(navigate(agreement, "http://example.com/terms"))
        assertTrue(navigate(agreement, "tosspayments://payment/fail?code=A"))
        assertNull(shadowOf(activity).nextStartedActivity)

        assertTrue(navigate(agreement, "https://docs.tosspayments.com/terms"))
        assertEquals(Uri.parse("https://docs.tosspayments.com/terms"), shadowOf(activity).nextStartedActivity.data)
    }

    private fun paymentMethod(redirectUrl: String?): PaymentMethod {
        return PaymentMethod(activity).apply {
            renderPaymentMethods(
                "test_ck_1",
                "customer-1",
                PaymentMethod.Rendering.Amount(1000),
                null,
                redirectUrl?.let { Uri.parse(it).host },
                redirectUrl
            )
        }
    }

    private fun navigate(widget: PaymentWidgetContainer, url: String): Boolean {
        val webView = widget.findViewById<WebView>(R.id.webview_payment)

        return shadowOf(webView).webViewClient.shouldOverrideUrlLoading(webView, webRequest(url))
    }
}

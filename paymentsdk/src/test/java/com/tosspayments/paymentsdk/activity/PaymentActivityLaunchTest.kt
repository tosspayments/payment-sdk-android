package com.tosspayments.paymentsdk.activity

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import com.tosspayments.paymentsdk.R
import com.tosspayments.paymentsdk.TossPayments
import com.tosspayments.paymentsdk.model.Constants
import com.tosspayments.paymentsdk.model.TossPaymentResult
import com.tosspayments.paymentsdk.model.paymentinfo.TossPaymentInfo
import com.tosspayments.paymentsdk.model.paymentinfo.TossPaymentMethod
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

    @Test
    fun `payment window closes with the success of its own order`() {
        val activity = paymentWindow(paymentWindowIntent("<p>first</p>")).create().get()

        navigate(activity, "tosspayments://payment/success?orderId=order-1&paymentKey=key-1&amount=1000")

        @Suppress("DEPRECATION")
        val success = shadowOf(activity).resultIntent
            .getParcelableExtra<TossPaymentResult.Success>(TossPayments.EXTRA_PAYMENT_RESULT_SUCCESS)
        assertTrue(activity.isFinishing)
        assertEquals(TossPayments.RESULT_PAYMENT_SUCCESS, shadowOf(activity).resultCode)
        assertEquals("key-1", success?.paymentKey)
        assertEquals("order-1", success?.orderId)
        assertEquals(1000.0, success?.amount)
    }

    @Test
    fun `payment window closes with a failure when the success url has no order id`() {
        val activity = paymentWindow(paymentWindowIntent("<p>first</p>")).create().get()

        navigate(activity, "tosspayments://payment/success?paymentType=NORMAL")

        assertTrue(activity.isFinishing)
        assertEquals(TossPayments.RESULT_PAYMENT_FAILED, shadowOf(activity).resultCode)
        assertEquals("INVALID_PAYMENT_RESULT", failedResult(activity)?.errorCode)
        assertEquals("결제 결과에 주문번호가 없습니다", failedResult(activity)?.errorMessage)
        assertEquals("order-1", failedResult(activity)?.orderId)
    }

    @Test
    fun `payment window stays open on a success url for another order`() {
        val activity = paymentWindow(paymentWindowIntent("<p>first</p>")).create().get()

        navigate(activity, "tosspayments://payment/success?orderId=order-9&paymentKey=key-9&amount=1000")

        assertFalse(activity.isFinishing)
        assertEquals(TossPayments.RESULT_PAYMENT_FAILED, shadowOf(activity).resultCode)
        assertEquals("PAY_PROCESS_CANCELED", failedResult(activity)?.errorCode)
    }

    @Test
    fun `payment window started with a method checks the order id of its payment info`() {
        val info = TossPaymentInfo("order-7", "item", 1000)
        val intent = TossPaymentActivity.getIntent(application, "test_ck_1", TossPaymentMethod.Card, info)
        val activity = paymentWindow(intent).create().get()

        navigate(activity, "tosspayments://payment/success?orderId=order-1&paymentKey=key-1&amount=1000")
        assertFalse(activity.isFinishing)

        navigate(activity, "tosspayments://payment/success?orderId=order-7&paymentKey=key-7&amount=1000")
        assertTrue(activity.isFinishing)
        assertEquals(TossPayments.RESULT_PAYMENT_SUCCESS, shadowOf(activity).resultCode)
    }

    @Test
    fun `payment window loads http pages only from the origin of an http redirect url`() {
        val intent = TossPaymentActivity.getIntent(
            application, "<p>first</p>", "order-1", "localhost", "http://localhost:3000/callback"
        )
        val activity = paymentWindow(intent).create().get()

        assertFalse(navigate(activity, "http://localhost:3000/callback?code=1"))
        assertTrue(navigate(activity, "http://pay.example.com/banner"))
        assertFalse(activity.isFinishing)
    }

    @Test
    fun `web window sends an https link the user opened to another app`() {
        val intent = TossPaymentsWebActivity.getIntent(application, "shop.example.com", "<p>first</p>")
        val activity = webWindow(intent).create().get()

        assertTrue(navigate(activity, webRequest("https://pay.example.com/auth", gesture = true)))
        assertEquals(Uri.parse("https://pay.example.com/auth"), shadowOf(activity).nextStartedActivity.data)

        assertTrue(navigate(activity, webRequest("https://pay.example.com/next", redirect = true)))
        assertEquals(Uri.parse("https://pay.example.com/next"), shadowOf(activity).nextStartedActivity.data)
    }

    @Test
    fun `web window drops an https move the page made by itself`() {
        val intent = TossPaymentsWebActivity.getIntent(application, "shop.example.com", "<p>first</p>")
        val activity = webWindow(intent).create().get()

        assertTrue(navigate(activity, "https://pay.example.com/auth"))
        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test
    fun `web window opens no http link`() {
        val intent = TossPaymentsWebActivity.getIntent(application, "shop.example.com", "<p>first</p>")
        val activity = webWindow(intent).create().get()

        assertTrue(navigate(activity, webRequest("http://pay.example.com/banner", gesture = true)))
        assertTrue(navigate(activity, webRequest("http://shop.example.com/callback", redirect = true)))
        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test
    fun `web window loads about pages`() {
        val intent = TossPaymentsWebActivity.getIntent(application, null, "<p>first</p>")
        val activity = webWindow(intent).create().get()

        assertFalse(navigate(activity, "about:blank"))
    }

    @Test
    fun `web window opens http links only to the origin of an http redirect url`() {
        val intent = TossPaymentsWebActivity.getIntent(
            application, "localhost", "<p>first</p>", "http://localhost:3000/callback"
        )
        val activity = webWindow(intent).create().get()

        assertTrue(navigate(activity, webRequest("http://localhost:3001/callback?code=1", gesture = true)))
        assertNull(shadowOf(activity).nextStartedActivity)

        assertTrue(navigate(activity, webRequest("http://localhost:3000/callback?code=1", gesture = true)))
        assertEquals(Uri.parse("http://localhost:3000/callback?code=1"), shadowOf(activity).nextStartedActivity.data)
    }

    @Test
    fun `web window takes no payment result url`() {
        val intent = TossPaymentsWebActivity.getIntent(application, null, "<p>first</p>")
        val activity = webWindow(intent).create().get()

        assertTrue(navigate(activity, "tosspayments://payment/success?orderId=order-1&paymentKey=key&amount=1000"))
        assertTrue(navigate(activity, "tosspayments://payment/fail?code=A"))

        assertFalse(activity.isFinishing)
        assertNull(shadowOf(activity).resultIntent)
        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test
    fun `web window opens app scheme links outside and starts nothing for unopened schemes`() {
        val intent = TossPaymentsWebActivity.getIntent(application, null, "<p>first</p>")
        val activity = webWindow(intent).create().get()

        assertTrue(navigate(activity, "file:///tmp/a.html"))
        assertTrue(navigate(activity, "data:text/plain,a"))
        assertNull(shadowOf(activity).nextStartedActivity)

        assertTrue(navigate(activity, "supertoss://pay?token=1"))
        assertEquals(Uri.parse("supertoss://pay?token=1"), shadowOf(activity).nextStartedActivity.data)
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

    private fun navigate(activity: Activity, url: String): Boolean {
        return navigate(activity, webRequest(url))
    }

    private fun navigate(activity: Activity, request: WebResourceRequest): Boolean {
        val webView = webView(activity)

        return shadowOf(webView).webViewClient.shouldOverrideUrlLoading(webView, request)
    }

    private fun failedResult(activity: Activity): TossPaymentResult.Fail? {
        @Suppress("DEPRECATION")
        return shadowOf(activity).resultIntent
            .getParcelableExtra(TossPayments.EXTRA_PAYMENT_RESULT_FAILED)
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

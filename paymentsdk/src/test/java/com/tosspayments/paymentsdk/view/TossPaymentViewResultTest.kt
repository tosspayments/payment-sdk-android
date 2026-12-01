package com.tosspayments.paymentsdk.view

import android.app.Activity
import android.webkit.UnsupportedSchemeError
import android.webkit.WebView
import com.tosspayments.paymentsdk.R
import com.tosspayments.paymentsdk.interfaces.TossPaymentCallback
import com.tosspayments.paymentsdk.model.TossPaymentResult
import com.tosspayments.paymentsdk.navigation.webRequest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class TossPaymentViewResultTest {
    private val activity: Activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    private val successes = mutableListOf<TossPaymentResult.Success>()
    private val failures = mutableListOf<TossPaymentResult.Fail>()
    private val view = TossPaymentView(activity).apply {
        callback = object : TossPaymentCallback {
            override fun onSuccess(success: TossPaymentResult.Success) {
                successes += success
            }

            @Deprecated("This function is never called.")
            override fun onSuccess(html: String) {
            }

            override fun onFailed(fail: TossPaymentResult.Fail) {
                failures += fail
            }
        }
    }

    @Test
    fun `widget payment succeeds with the key, order id and amount of the success url`() {
        view.requestPaymentHtml("<p>pay</p>", "order-1")

        assertTrue(navigate("tosspayments://payment/success?paymentType=NORMAL&orderId=order-1&paymentKey=key-1&amount=1000"))

        val success = successes.single()
        assertEquals("key-1", success.paymentKey)
        assertEquals("order-1", success.orderId)
        assertEquals(1000.0, success.amount)
        assertEquals(mapOf("paymentType" to "NORMAL"), success.additionalParameters)
        assertTrue(failures.isEmpty())
    }

    @Test
    fun `payment window succeeds when the success url carries the order id of its payload`() {
        view.requestPayment("test_ck_1", "카드", JSONObject().put("orderId", "order-2").put("amount", 1000))

        assertTrue(navigate("tosspayments://payment/success?orderId=order-2&paymentKey=key-2&amount=1000"))

        assertEquals("order-2", successes.single().orderId)
        assertEquals("key-2", successes.single().paymentKey)
    }

    @Test
    fun `success url without an order id fails once with the requested order id`() {
        view.requestPaymentHtml("<p>pay</p>", "order-1")

        assertTrue(navigate("tosspayments://payment/success?paymentType=NORMAL"))
        assertTrue(navigate("tosspayments://payment/success?paymentType=NORMAL"))

        val fail = failures.single()
        assertEquals("INVALID_PAYMENT_RESULT", fail.errorCode)
        assertEquals("결제 결과에 주문번호가 없습니다", fail.errorMessage)
        assertEquals("order-1", fail.orderId)
        assertTrue(successes.isEmpty())
    }

    @Test
    fun `payment window fails when the success url carries no order id`() {
        view.requestPayment("test_ck_1", "카드", JSONObject().put("orderId", "order-2").put("amount", 1000))

        navigate("tosspayments://payment/success?paymentKey=&amount=1000")

        assertEquals("INVALID_PAYMENT_RESULT", failures.single().errorCode)
        assertEquals("order-2", failures.single().orderId)
        assertTrue(successes.isEmpty())
    }

    @Test
    fun `success url for another order gives no result`() {
        view.requestPaymentHtml("<p>pay</p>", "order-1")

        assertTrue(navigate("tosspayments://payment/success?orderId=order-9&paymentKey=key-9&amount=1000"))
        assertTrue(navigate("tosspayments://payment/success?orderId=order-1&orderId=order-1&paymentKey=key-9"))

        assertTrue(successes.isEmpty())
        assertTrue(failures.isEmpty())
    }

    @Test
    fun `fail url fails with its code, message and order id`() {
        view.requestPaymentHtml("<p>pay</p>", "order-1")

        assertTrue(navigate("tosspayments://payment/fail?code=PAY_PROCESS_CANCELED&message=canceled&orderId=order-1"))

        val fail = failures.single()
        assertEquals("PAY_PROCESS_CANCELED", fail.errorCode)
        assertEquals("canceled", fail.errorMessage)
        assertEquals("order-1", fail.orderId)
    }

    @Test
    fun `result url outside the main frame gives no result`() {
        view.requestPaymentHtml("<p>pay</p>", "order-1")

        assertTrue(navigate("tosspayments://payment/success?orderId=order-1&paymentKey=key-1&amount=1000", false))
        assertTrue(navigate("tosspayments://payment/success?paymentType=NORMAL", false))
        assertTrue(navigate("tosspayments://payment/fail?code=A", false))

        assertTrue(successes.isEmpty())
        assertTrue(failures.isEmpty())
    }

    @Test
    fun `second result url is ignored`() {
        view.requestPaymentHtml("<p>pay</p>", "order-1")

        navigate("tosspayments://payment/success?orderId=order-1&paymentKey=key-1&amount=1000")
        navigate("tosspayments://payment/success?orderId=order-1&paymentKey=key-2&amount=1000")
        navigate("tosspayments://payment/fail?code=A")

        assertEquals("key-1", successes.single().paymentKey)
        assertTrue(failures.isEmpty())
    }

    @Test
    fun `new request on the same view delivers its own result`() {
        view.requestPaymentHtml("<p>pay</p>", "order-1")
        navigate("tosspayments://payment/fail?code=A&orderId=order-1")

        view.requestPaymentHtml("<p>pay</p>", "order-2")
        navigate("tosspayments://payment/success?orderId=order-1&paymentKey=key-1&amount=1000")
        navigate("tosspayments://payment/success?orderId=order-2&paymentKey=key-2&amount=1000")

        assertEquals(1, failures.size)
        assertEquals("order-2", successes.single().orderId)
    }

    @Test
    fun `web page that carries the cancel code fails once with its values`() {
        view.requestPaymentHtml("<p>pay</p>", "order-1")

        assertTrue(navigate("https://pay.example.com/done?code=PAY_PROCESS_CANCELED&message=canceled&orderId=order-1"))
        assertTrue(navigate("https://pay.example.com/done?code=PAY_PROCESS_CANCELED&message=canceled&orderId=order-1"))

        val fail = failures.single()
        assertEquals("PAY_PROCESS_CANCELED", fail.errorCode)
        assertEquals("canceled", fail.errorMessage)
        assertEquals("order-1", fail.orderId)
    }

    @Test
    fun `web page that carries the cancel code after a result gives no second result`() {
        view.requestPaymentHtml("<p>pay</p>", "order-1")
        navigate("tosspayments://payment/success?orderId=order-1&paymentKey=key-1&amount=1000")

        navigate("https://pay.example.com/done?code=PAY_PROCESS_CANCELED")

        assertEquals(1, successes.size)
        assertTrue(failures.isEmpty())
    }

    @Test
    fun `success url without an order id that the web view failed to load fails once`() {
        view.requestPaymentHtml("<p>pay</p>", "order-1")

        failLoad("tosspayments://payment/success?paymentType=NORMAL")
        failLoad("tosspayments://payment/success?paymentType=NORMAL")

        assertEquals("INVALID_PAYMENT_RESULT", failures.single().errorCode)
        assertEquals("order-1", failures.single().orderId)
        assertTrue(successes.isEmpty())
    }

    @Test
    fun `success url of the requested order that the web view failed to load succeeds`() {
        view.requestPaymentHtml("<p>pay</p>", "order-1")

        failLoad("tosspayments://payment/success?orderId=order-9&paymentKey=key-9&amount=1000")
        failLoad("tosspayments://payment/success?orderId=order-1&paymentKey=key-1&amount=1000")

        assertEquals("key-1", successes.single().paymentKey)
        assertTrue(failures.isEmpty())
    }

    @Test
    fun `web page that failed to load gives no result`() {
        view.requestPaymentHtml("<p>pay</p>", "order-1")

        failLoad("https://pay.example.com/done?code=PAY_PROCESS_CANCELED")
        failLoad("tosspayments://payment/fail?code=A", false)

        assertTrue(successes.isEmpty())
        assertTrue(failures.isEmpty())
    }

    @Test
    fun `http page is not loaded and gives no result`() {
        view.requestPaymentHtml("<p>pay</p>", "order-1", "shop.example.com", "https://shop.example.com/callback")

        assertTrue(navigate("http://pay.example.com/banner"))
        assertTrue(navigate("http://shop.example.com/callback"))
        assertFalse(navigate("https://pay.example.com/auth"))

        assertNull(shadowOf(activity).nextStartedActivity)
        assertTrue(failures.isEmpty())
    }

    @Test
    fun `http redirect url lets its own origin load`() {
        view.requestPaymentHtml("<p>pay</p>", "order-1", "localhost", "http://localhost:3000/callback")

        assertFalse(navigate("http://localhost:3000/callback?code=1"))
        assertTrue(navigate("http://localhost:3001/callback?code=1"))
        assertTrue(navigate("http://pay.example.com/banner"))
    }

    @Test
    fun `payment window loads no http page`() {
        view.requestPayment("test_ck_1", "카드", JSONObject().put("orderId", "order-2"))

        assertTrue(navigate("http://pay.example.com/banner"))
        assertFalse(navigate("https://pay.example.com/auth"))
    }

    @Test
    fun `view that has no request gives no result`() {
        assertNull(shadowOf(webView()).webViewClient)

        view.requestPaymentHtml("<p>pay</p>", "")
        navigate("tosspayments://payment/success?orderId=order-1&paymentKey=key-1&amount=1000")

        assertTrue(successes.isEmpty())
        assertTrue(failures.isEmpty())
    }

    private fun navigate(url: String, forMainFrame: Boolean = true): Boolean {
        val webView = webView()

        return shadowOf(webView).webViewClient.shouldOverrideUrlLoading(webView, webRequest(url, forMainFrame))
    }

    private fun failLoad(url: String, forMainFrame: Boolean = true) {
        val webView = webView()

        shadowOf(webView).webViewClient.onReceivedError(webView, webRequest(url, forMainFrame), UnsupportedSchemeError())
    }

    private fun webView(): WebView {
        return view.findViewById(R.id.webview_payment)
    }
}

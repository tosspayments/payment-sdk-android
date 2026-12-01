package com.tosspayments.paymentsdk.navigation

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PaymentNavigationPolicyTest {
    private val orderId = "order-20261201"
    private val policy = PaymentNavigationPolicy(orderId, "https://shop.example.com/callback")
    private val withoutResult = PaymentNavigationPolicy(null, null)

    @Test
    fun `success url with the requested order id is a success`() {
        val url = "tosspayments://payment/success?paymentType=NORMAL&orderId=order-20261201&paymentKey=key&amount=1000"

        assertEquals(NavigationDecision.Success(Uri.parse(url)), decide(url))
    }

    @Test
    fun `fail url is a failure`() {
        val url = "tosspayments://payment/fail?code=PAY_PROCESS_CANCELED&message=canceled&orderId=order-20261201"

        assertEquals(NavigationDecision.Fail(Uri.parse(url)), decide(url))
    }

    @Test
    fun `fail url is a failure whatever its order id`() {
        listOf(
            "tosspayments://payment/fail?code=A&message=B",
            "tosspayments://payment/fail?orderId=other",
            "tosspayments://payment/fail"
        ).forEach {
            assertEquals(it, NavigationDecision.Fail(Uri.parse(it)), decide(it))
        }
    }

    @Test
    fun `success url with another order id is cancelled`() {
        listOf("other", "order-20261201x", "ORDER-20261201", "order-2026120").forEach {
            val url = "tosspayments://payment/success?orderId=$it&paymentKey=key&amount=1000"

            assertEquals(url, NavigationDecision.Cancel, decide(url))
        }
    }

    @Test
    fun `success url without an order id is a failure for the requested order`() {
        listOf(
            "tosspayments://payment/success",
            "tosspayments://payment/success?paymentType=NORMAL",
            "tosspayments://payment/success?paymentKey=key&amount=1000",
            "tosspayments://payment/success?orderId=&paymentKey=key",
            "tosspayments://payment/success?orderId",
            "tosspayments://payment/success?orderId=&orderId="
        ).forEach {
            val fail = failUri(policy, it)

            assertEquals(it, "tosspayments", fail.scheme)
            assertEquals(it, "payment", fail.host)
            assertEquals(it, "/fail", fail.path)
            assertEquals(it, "INVALID_PAYMENT_RESULT", fail.getQueryParameter("code"))
            assertEquals(it, "결제 결과에 주문번호가 없습니다", fail.getQueryParameter("message"))
            assertEquals(it, orderId, fail.getQueryParameter("orderId"))
        }
    }

    @Test
    fun `failure for a success url without an order id carries the requested order id as it is`() {
        listOf("a=b&c d", "주문-1", "a%3Db", "A_b-1=", "a+b").forEach {
            val fail = failUri(
                PaymentNavigationPolicy(it, null),
                "tosspayments://payment/success?paymentType=NORMAL"
            )

            assertEquals(it, fail.getQueryParameter("orderId"))
        }
    }

    @Test
    fun `success url with an empty and a filled order id is cancelled`() {
        assertEquals(NavigationDecision.Cancel, decide("tosspayments://payment/success?orderId=&orderId=other"))
        assertEquals(
            NavigationDecision.Cancel,
            decide("tosspayments://payment/success?orderId=&orderId=order-20261201")
        )
    }

    @Test
    fun `success url with several order ids is cancelled`() {
        listOf(
            "orderId=order-20261201&orderId=other",
            "orderId=other&orderId=order-20261201",
            "orderId=order-20261201&orderId=order-20261201"
        ).forEach {
            assertEquals(it, NavigationDecision.Cancel, decide("tosspayments://payment/success?$it"))
        }
    }

    @Test
    fun `every character allowed in an order id compares as it is`() {
        listOf(
            "abcdefghijklmnopqrstuvwxyz", "ABCDEFGHIJKLMNOPQRSTUVWXYZ", "0123456789", "a-b_c=d", "==a==",
            "-_=-_=", "F59C831D-CA54-495A-8E88-69C6594E89EF", "aB3-_=", "a1-_=".repeat(12) + "abcd"
        ).forEach {
            val url = "tosspayments://payment/success?paymentType=NORMAL&orderId=$it&paymentKey=key&amount=1000"

            assertEquals(
                it,
                NavigationDecision.Success(Uri.parse(url)),
                PaymentNavigationPolicy(it, null).decision(Uri.parse(url), true)
            )
        }
    }

    @Test
    fun `percent encoded order id that decodes to the requested one is a success`() {
        listOf(
            "a-b_c=d" to "a-b_c%3Dd",
            "a-b_c=d" to "a%2Db%5Fc%3Dd",
            "a=b@c.d" to "a%3Db%40c.d",
            "주문=1" to "%EC%A3%BC%EB%AC%B8%3D1",
            "order 1" to "order%201"
        ).forEach { (requested, encoded) ->
            val url = "tosspayments://payment/success?orderId=$encoded&amount=1"

            assertEquals(
                encoded,
                NavigationDecision.Success(Uri.parse(url)),
                PaymentNavigationPolicy(requested, null).decision(Uri.parse(url), true)
            )
        }
    }

    @Test
    fun `requested order id that is percent encoded matches the same order`() {
        val policy = PaymentNavigationPolicy("a%3Db", null)
        val decoded = Uri.parse("tosspayments://payment/success?orderId=a%3Db")
        val literal = Uri.parse("tosspayments://payment/success?orderId=a%253Db")

        assertEquals(NavigationDecision.Success(decoded), policy.decision(decoded, true))
        assertEquals(NavigationDecision.Success(literal), policy.decision(literal, true))
    }

    @Test
    fun `success url is a success whatever the order of its query`() {
        listOf(
            "tosspayments://payment/success?orderId=order-20261201&paymentKey=key&amount=1000",
            "tosspayments://payment/success?amount=1000&paymentKey=key&orderId=order-20261201",
            "tosspayments://payment/success?paymentKey=key&orderId=order-20261201&amount=1000&paymentType=BRANDPAY",
            "tosspayments://payment/success?orderId=order-20261201#fragment"
        ).forEach {
            assertEquals(it, NavigationDecision.Success(Uri.parse(it)), decide(it))
        }
    }

    @Test
    fun `url whose host or path only starts like a result is cancelled`() {
        listOf(
            "tosspayments://payment/successful?orderId=order-20261201",
            "tosspayments://payment/success/extra?orderId=order-20261201",
            "tosspayments://payment/success/?orderId=order-20261201",
            "tosspayments://payment/Success?orderId=order-20261201",
            "tosspayments://payments/success?orderId=order-20261201",
            "tosspayments://payment.example.com/success?orderId=order-20261201",
            "tosspayments://success?orderId=order-20261201",
            "tosspayments://payment/failure",
            "tosspayments://payment/fail/extra",
            "tosspayments://fail?code=A",
            "tosspayments://payment",
            "tosspayments://payment/other"
        ).forEach {
            assertEquals(it, NavigationDecision.Cancel, decide(it))
        }
    }

    @Test
    fun `url whose scheme only starts like the result scheme opens outside`() {
        val url = "tosspaymentsx://payment/success?orderId=order-20261201"

        assertEquals(NavigationDecision.OpenExternally(Uri.parse(url)), decide(url))
    }

    @Test
    fun `result scheme and host compare without case`() {
        val success = "TOSSPAYMENTS://PAYMENT/success?orderId=order-20261201"
        val fail = "TossPayments://Payment/fail"

        assertEquals(NavigationDecision.Success(Uri.parse(success)), decide(success))
        assertEquals(NavigationDecision.Fail(Uri.parse(fail)), decide(fail))
    }

    @Test
    fun `result scheme url without a host is cancelled`() {
        listOf(
            "tosspayments:payment/success?orderId=order-20261201",
            "tosspayments:///payment/success?orderId=order-20261201",
            "tosspayments:///success?orderId=order-20261201",
            "tosspayments://",
            "tosspayments:"
        ).forEach {
            assertEquals(it, NavigationDecision.Cancel, decide(it))
        }
    }

    @Test
    fun `result url outside the main frame is cancelled`() {
        listOf(
            "tosspayments://payment/success?orderId=order-20261201",
            "tosspayments://payment/success?paymentType=NORMAL",
            "tosspayments://payment/fail?code=A"
        ).forEach {
            assertEquals(it, NavigationDecision.Cancel, policy.decision(Uri.parse(it), false))
        }
    }

    @Test
    fun `screen that takes no result cancels result urls`() {
        listOf(
            "tosspayments://payment/success?orderId=order-20261201",
            "tosspayments://payment/success?paymentType=NORMAL",
            "tosspayments://payment/fail?code=A"
        ).forEach {
            assertEquals(it, NavigationDecision.Cancel, withoutResult.decision(Uri.parse(it), true))
        }
    }

    @Test
    fun `empty requested order id never gives a success`() {
        val policy = PaymentNavigationPolicy("", null)
        val fail = Uri.parse("tosspayments://payment/fail?code=A&message=B")

        listOf("tosspayments://payment/success?orderId=", "tosspayments://payment/success").forEach {
            val missing = failUri(policy, it)

            assertEquals(it, "INVALID_PAYMENT_RESULT", missing.getQueryParameter("code"))
            assertEquals(it, "", missing.getQueryParameter("orderId"))
        }
        assertEquals(
            NavigationDecision.Cancel,
            policy.decision(Uri.parse("tosspayments://payment/success?orderId=other"), true)
        )
        assertEquals(NavigationDecision.Fail(fail), policy.decision(fail, true))
    }

    @Test
    fun `https and about load in any frame`() {
        listOf(
            "https://payment-gateway.tosspayments.com/mobile",
            "HTTPS://card.example.com/auth",
            "about:blank",
            "about:srcdoc"
        ).forEach {
            assertEquals(it, NavigationDecision.Allow, decide(it))
            assertEquals(it, NavigationDecision.Allow, policy.decision(Uri.parse(it), false))
            assertEquals(it, NavigationDecision.Allow, withoutResult.decision(Uri.parse(it), true))
        }
    }

    @Test
    fun `address that carries the cancel code is a failure on a screen that takes a result`() {
        listOf(
            "https://pay.example.com/done?code=PAY_PROCESS_CANCELED&message=canceled&orderId=order-20261201",
            "https://pay.example.com/done?code=pay_process_canceled",
            "http://pay.example.com/done?code=PAY_PROCESS_CANCELED",
            "cardapp://back?code=PAY_PROCESS_CANCELED"
        ).forEach {
            assertEquals(it, NavigationDecision.Fail(Uri.parse(it)), decide(it))
            assertEquals(it, NavigationDecision.Fail(Uri.parse(it)), policy.decision(Uri.parse(it), false))
        }
    }

    @Test
    fun `cancel code does not change the decision for a result scheme url`() {
        listOf(
            "tosspayments://payment/success?orderId=other&code=PAY_PROCESS_CANCELED",
            "tosspayments://payment/other?code=PAY_PROCESS_CANCELED",
            "tosspayments://other?code=PAY_PROCESS_CANCELED"
        ).forEach {
            assertEquals(it, NavigationDecision.Cancel, decide(it))
        }
    }

    @Test
    fun `cancel code is not read on a screen that takes no result or from another code`() {
        val url = "https://pay.example.com/done?code=PAY_PROCESS_CANCELED"

        assertEquals(NavigationDecision.Allow, withoutResult.decision(Uri.parse(url), true))
        assertEquals(NavigationDecision.Allow, decide("https://pay.example.com/done?code=PAY_PROCESS_CANCELED_X"))
        assertEquals(NavigationDecision.Allow, decide("https://pay.example.com/done?message=PAY_PROCESS_CANCELED"))
        assertEquals(NavigationDecision.Cancel, decide("data:text/plain,code=PAY_PROCESS_CANCELED"))
    }

    @Test
    fun `missing url or scheme loads`() {
        assertEquals(NavigationDecision.Allow, policy.decision(null, true))
        assertEquals(NavigationDecision.Allow, decide(""))
        assertEquals(NavigationDecision.Allow, decide("/relative/path"))
    }

    @Test
    fun `store links open outside`() {
        listOf("https://m.onestore.co.kr/a", "https://m.onestore.net/a", "https://onesto.re/a", "HTTPS://ONESTO.RE/a")
            .forEach {
                assertEquals(it, NavigationDecision.OpenExternally(Uri.parse(it)), decide(it))
                assertEquals(
                    it,
                    NavigationDecision.OpenExternally(Uri.parse(it)),
                    withoutResult.decision(Uri.parse(it), true)
                )
            }
    }

    @Test
    fun `host that only starts like a store host loads`() {
        listOf(
            "https://m.onestore.co.kr.example.com/a",
            "https://onesto.re.example.com/a",
            "https://m.onestore.example.com/a",
            "https://m.onestorex.com/a",
            "https://onesto.renew.com/a"
        ).forEach {
            assertEquals(it, NavigationDecision.Allow, decide(it))
        }
    }

    @Test
    fun `http is cancelled`() {
        listOf(
            "http://tosspayments.com/",
            "HTTP://card.example.com/banner",
            "http://shop.example.com/callback",
            "http://m.onestore.co.kr/a",
            "http://example.com/tosspayments://payment/success?orderId=order-20261201"
        ).forEach {
            assertEquals(it, NavigationDecision.Cancel, decide(it))
            assertEquals(it, NavigationDecision.Cancel, policy.decision(Uri.parse(it), false))
            assertEquals(it, NavigationDecision.Cancel, withoutResult.decision(Uri.parse(it), true))
        }
    }

    @Test
    fun `http redirect url lets only its own origin load over http`() {
        val policy = PaymentNavigationPolicy(orderId, "http://localhost:3000/callback")
        fun decide(url: String) = policy.decision(Uri.parse(url), true)

        assertEquals(NavigationDecision.Allow, decide("http://localhost:3000/callback?code=1"))
        assertEquals(NavigationDecision.Allow, decide("http://LOCALHOST:3000/other"))
        assertEquals(NavigationDecision.Cancel, decide("http://localhost/callback"))
        assertEquals(NavigationDecision.Cancel, decide("http://localhost:3001/callback"))
        assertEquals(NavigationDecision.Cancel, decide("http://localhost.example.com:3000/callback"))
        assertEquals(NavigationDecision.Cancel, decide("http://example.com/"))
        assertEquals(NavigationDecision.Allow, decide("https://localhost:3000/callback"))
    }

    @Test
    fun `http redirect url on the default port matches with or without the port`() {
        val policy = PaymentNavigationPolicy(orderId, "HTTP://shop.example.com/callback")

        assertEquals(NavigationDecision.Allow, policy.decision(Uri.parse("http://shop.example.com:80/a"), true))
        assertEquals(NavigationDecision.Allow, policy.decision(Uri.parse("http://shop.example.com/a"), true))
        assertEquals(NavigationDecision.Cancel, policy.decision(Uri.parse("http://shop.example.com:8080/a"), true))
    }

    @Test
    fun `redirect url that is empty or has no host lets no http load`() {
        listOf("", "http://", "http:///callback", "localhost:3000", "callback").forEach {
            val policy = PaymentNavigationPolicy(orderId, it)

            assertEquals(it, NavigationDecision.Cancel, policy.decision(Uri.parse("http://localhost:3000/"), true))
            assertEquals(it, NavigationDecision.Cancel, policy.decision(Uri.parse("http:///callback"), true))
        }
    }

    @Test
    fun `javascript, file, content and data are cancelled`() {
        listOf(
            "javascript:void(0)", "JAVASCRIPT:void(0)", "file:///tmp/a.html", "File:///tmp/a.html",
            "content://com.example/file", "Content://com.example/file", "data:text/plain,a", "DATA:text/plain,a"
        ).forEach {
            assertEquals(it, NavigationDecision.Cancel, decide(it))
            assertEquals(it, NavigationDecision.Cancel, withoutResult.decision(Uri.parse(it), false))
        }
    }

    @Test
    fun `intent and app scheme links open outside in any frame`() {
        listOf(
            "intent://pay?TID=1#Intent;scheme=ispmobile;package=kvp.jjy.MispAndroid320;end",
            "Intent://pay#Intent;scheme=ispmobile;end",
            "ispmobile://TID=1", "kakaotalk://kakaopay/pg?url=1", "supertoss://pay", "market://details?id=a",
            "onestore://common/product/1", "newbankapp://pay", "tel:15447772", "mailto:support@example.com",
            "sms:1234", "httpx://example.com"
        ).forEach {
            val opened = NavigationDecision.OpenExternally(Uri.parse(it))

            assertEquals(it, opened, decide(it))
            assertEquals(it, opened, policy.decision(Uri.parse(it), false))
            assertEquals(it, opened, withoutResult.decision(Uri.parse(it), true))
        }
    }

    private fun decide(url: String): NavigationDecision {
        return policy.decision(Uri.parse(url), true)
    }

    private fun failUri(policy: PaymentNavigationPolicy, url: String): Uri {
        val decision = policy.decision(Uri.parse(url), true)

        assertTrue(url, decision is NavigationDecision.Fail)
        return (decision as NavigationDecision.Fail).uri
    }
}

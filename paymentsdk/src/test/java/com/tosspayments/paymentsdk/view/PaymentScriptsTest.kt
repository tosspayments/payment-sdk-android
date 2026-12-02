package com.tosspayments.paymentsdk.view

import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.mozilla.javascript.Context
import org.mozilla.javascript.ScriptableObject
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PaymentScriptsTest {
    private val page = Page()

    private val trickyValues = listOf(
        "it's",
        "say \"hi\"",
        "back\\slash",
        "line\nbreak\r\ttab",
        "</script><script>marker = 'changed'</script>",
        "');marker = 'changed';//",
        "\");marker = 'changed';//",
        "\\');marker = 'changed';//",
        "\${marker = 'changed'}`"
    )

    @After
    fun tearDown() {
        Context.exit()
    }

    @Test
    fun `payment request passes plain values as they are`() {
        val payload = JSONObject().put("orderId", "order-1").put("orderName", "티셔츠 외 2건")

        page.run(PaymentScripts.requestPayment("test_ck_1234", "카드", payload))

        assertEquals(listOf("TossPayments", "test_ck_1234"), page.calls()[0])
        assertEquals("requestPayment", page.calls()[1][0])
        assertEquals("카드", page.calls()[1][1])
        assertEquals(payload.toString(), JSONObject(page.calls()[1][2] as String).toString())
    }

    @Test
    fun `payment request passes quotes, backslashes and line breaks as text`() {
        trickyValues.forEach { value ->
            val page = Page()
            val payload = JSONObject().put("orderId", value).put("orderName", value)

            page.run(PaymentScripts.requestPayment(value, value, payload))

            assertEquals(listOf("TossPayments", value), page.calls()[0])
            assertEquals(value, page.calls()[1][1])
            assertEquals(value, JSONObject(page.calls()[1][2] as String).getString("orderName"))
            assertEquals(listOf("error", "CODE", "message", value), page.calls()[2])
            assertEquals("untouched", page.marker())
        }
    }

    @Test
    fun `payment request reports a failure with the order id of the payload`() {
        val payload = JSONObject().put("orderId", "order-1")

        page.run(PaymentScripts.requestPayment("test_ck_1234", "카드", payload))

        assertEquals(listOf("error", "CODE", "message", "order-1"), page.calls()[2])
    }

    @Test
    fun `payment request without an order id reports a failure with an empty one`() {
        page.run(PaymentScripts.requestPayment("test_ck_1234", "카드", JSONObject()))

        assertEquals(listOf("error", "CODE", "message", ""), page.calls()[2])
    }

    @Test
    fun `widget passes plain values as they are`() {
        page.run(
            PaymentScripts.paymentWidget("test_ck_1234", "customer-1", "https://shop.example.com/callback")
        )

        assertEquals(
            listOf(
                "PaymentWidget",
                "test_ck_1234",
                "customer-1",
                "https://shop.example.com/callback",
                "payment-widget-android"
            ),
            page.calls().single()
        )
    }

    @Test
    fun `widget passes quotes, backslashes and line breaks as text`() {
        trickyValues.forEach { value ->
            val page = Page()

            page.run(PaymentScripts.paymentWidget(value, value, value))

            assertEquals(
                listOf("PaymentWidget", value, value, value, "payment-widget-android"),
                page.calls().single()
            )
            assertEquals("untouched", page.marker())
        }
    }

    @Test
    fun `widget without a redirect URL passes an empty one`() {
        page.run(PaymentScripts.paymentWidget("test_ck_1234", "", null))

        assertEquals(
            listOf("PaymentWidget", "test_ck_1234", "", "", "payment-widget-android"),
            page.calls().single()
        )
    }

    @Test
    fun `widget payment request passes payload values as text`() {
        trickyValues.forEach { value ->
            val page = Page()
            val payload = JSONObject().put("orderId", value).put("orderName", value)

            page.run(PaymentScripts.paymentWidget("test_ck_1234", "customer-1", null))
            page.run(PaymentScripts.requestWidgetPayment(payload))

            val requested = JSONObject(page.calls()[1][1] as String)
            assertEquals(value, requested.getString("orderId"))
            assertEquals(value, requested.getString("orderName"))
            assertEquals("untouched", page.marker())
        }
    }

    @Test
    fun `amount update passes the amount and a plain description`() {
        page.run(PaymentScripts.updateAmount(15000, "쿠폰"))
        page.run(PaymentScripts.updateAmount(99.5, ""))

        assertEquals(listOf("updateAmount", 15000, "쿠폰"), page.calls()[0])
        assertEquals(listOf("updateAmount", 99.5, ""), page.calls()[1])
    }

    @Test
    fun `amount update passes quotes, backslashes and line breaks as text`() {
        trickyValues.forEach { value ->
            val page = Page()

            page.run(PaymentScripts.updateAmount(15000, value))

            assertEquals(listOf("updateAmount", 15000, value), page.calls().single())
            assertEquals("untouched", page.marker())
        }
    }

    @Test
    fun `line and paragraph separators are written as escapes`() {
        val value = "a\u2028b\u2029c"
        val payload = JSONObject().put("orderId", value).put("orderName", value)
        val scripts = listOf(
            PaymentScripts.requestPayment(value, value, payload),
            PaymentScripts.paymentWidget(value, value, value),
            PaymentScripts.requestWidgetPayment(payload),
            PaymentScripts.updateAmount(1, value)
        )

        scripts.forEach {
            assertFalse(it.contains('\u2028'))
            assertFalse(it.contains('\u2029'))
        }

        page.run(scripts[0])
        assertEquals(listOf("TossPayments", value), page.calls()[0])
        assertEquals(value, page.calls()[1][1])
        assertEquals(value, JSONObject(page.calls()[1][2] as String).getString("orderName"))
        assertEquals(listOf("error", "CODE", "message", value), page.calls()[2])

        page.run(scripts[3])
        assertEquals(listOf("updateAmount", 1, value), page.calls()[3])
    }

    @Test
    fun `long values pass whole`() {
        val value = "가'\"\\".repeat(25_000)
        val payload = JSONObject().put("orderId", value)

        page.run(PaymentScripts.requestPayment(value, value, payload))
        page.run(PaymentScripts.updateAmount(1, value))

        assertEquals(listOf("TossPayments", value), page.calls()[0])
        assertEquals(value, page.calls()[1][1])
        assertEquals(listOf("error", "CODE", "message", value), page.calls()[2])
        assertEquals(listOf("updateAmount", 1, value), page.calls()[3])
    }

    private class Page {
        private val context = Context.enter().apply {
            optimizationLevel = -1
            languageVersion = Context.VERSION_ES6
        }
        private val scope: ScriptableObject = context.initStandardObjects()

        init {
            run(
                """
                var marker = 'untouched';
                var calls = [];
                function TossPayments(clientKey) {
                    calls.push(['TossPayments', clientKey]);
                    return {
                        requestPayment: function (method, payload) {
                            calls.push(['requestPayment', method, JSON.stringify(payload)]);
                            return {
                                'catch': function (handler) {
                                    handler({ code: 'CODE', message: 'message' });
                                }
                            };
                        }
                    };
                }
                var TossPayment = {
                    error: function (code, message, orderId) {
                        calls.push(['error', code, message, orderId]);
                    }
                };
                function PaymentWidget(clientKey, customerKey, options) {
                    calls.push([
                        'PaymentWidget', clientKey, customerKey, options.brandpay.redirectUrl, options.service
                    ]);
                    return {
                        requestPaymentForNativeSDK: function (payload) {
                            calls.push(['requestWidgetPayment', JSON.stringify(payload)]);
                        }
                    };
                }
                var paymentMethods = {
                    updateAmount: function (amount, description) {
                        calls.push(['updateAmount', amount, description]);
                    }
                };
                """.trimIndent()
            )
        }

        fun run(script: String): Any? {
            return context.evaluateString(scope, script, "page", 1, null)
        }

        fun calls(): List<List<Any?>> {
            val calls = JSONArray(run("JSON.stringify(calls)") as String)

            return (0 until calls.length()).map { index ->
                val call = calls.getJSONArray(index)
                (0 until call.length()).map { call.get(it) }
            }
        }

        fun marker(): Any? {
            return run("marker")
        }
    }
}

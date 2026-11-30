package com.tosspayments.paymentsdk.view

import com.tosspayments.paymentsdk.model.TossPaymentResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SuccessResultTest {
    @Test
    fun `numeric amount gives a success with that amount`() {
        assertEquals(1000.0, success("1000").amount)
        assertEquals(1000.5, success("1000.5").amount)
    }

    @Test
    fun `success carries the payment key, order id and other parameters`() {
        val result = success("1000")

        assertEquals("payment-key", result.paymentKey)
        assertEquals("order-1", result.orderId)
        assertEquals(mapOf("paymentType" to "NORMAL"), result.additionalParameters)
    }

    @Test
    fun `missing amount gives a success with zero`() {
        assertEquals(0, success(null).amount)
    }

    @Test
    fun `amount that is not a number gives a failure with the order id`() {
        listOf("abc", "", "NaN", "Infinity", "1,000", " 1000", "1000 ", "0x10", "1000d", "1e400").forEach {
            val result = result(it)

            assertTrue("amount '$it'", result is TossPaymentResult.Fail)
            result as TossPaymentResult.Fail
            assertEquals("INVALID_AMOUNT", result.errorCode)
            assertEquals("order-1", result.orderId)
        }
    }

    @Test
    fun `zero and negative amounts pass through`() {
        assertEquals(0.0, success("0").amount)
        assertEquals(-500.0, success("-500").amount)
    }

    private fun success(amount: String?): TossPaymentResult.Success {
        return result(amount) as TossPaymentResult.Success
    }

    private fun result(amount: String?): TossPaymentResult {
        return successResult("payment-key", "order-1", amount, mapOf("paymentType" to "NORMAL"))
    }
}

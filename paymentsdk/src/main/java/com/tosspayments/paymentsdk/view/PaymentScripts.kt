package com.tosspayments.paymentsdk.view

import org.json.JSONObject

internal object PaymentScripts {
    fun requestPayment(clientKey: String, methodName: String, payload: JSONObject): String {
        val orderId = payload.optString("orderId")

        return StringBuilder()
            .append("var tossPayments = TossPayments(${literal(clientKey)});")
            .append("tossPayments.requestPayment(")
            .append("${literal(methodName)}, ${literal(payload)})")
            .append(".catch(function (error) {")
            .append("TossPayment.error(error.code, error.message,${literal(orderId)});")
            .append("})")
            .toString()
    }

    fun paymentWidget(clientKey: String, customerKey: String, redirectUrl: String?): String {
        val options = JSONObject()
            .put("brandpay", JSONObject().put("redirectUrl", redirectUrl.orEmpty()))
            .put("service", "payment-widget-android")

        return "var paymentWidget = PaymentWidget(${literal(clientKey)}, ${literal(customerKey)}, ${literal(options)});"
    }

    fun requestWidgetPayment(payload: JSONObject): String {
        return "paymentWidget.requestPaymentForNativeSDK(${literal(payload)})"
    }

    fun updateAmount(amount: Number, description: String): String {
        return "paymentMethods.updateAmount(${amount}, ${literal(description)});"
    }

    private fun literal(value: String): String {
        return escapeLineSeparators(JSONObject.quote(value))
    }

    private fun literal(value: JSONObject): String {
        return escapeLineSeparators(value.toString())
    }

    private fun escapeLineSeparators(json: String): String {
        return json.replace("\u2028", "\\u2028").replace("\u2029", "\\u2029")
    }
}

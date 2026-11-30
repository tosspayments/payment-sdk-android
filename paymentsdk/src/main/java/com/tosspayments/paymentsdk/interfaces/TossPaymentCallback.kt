package com.tosspayments.paymentsdk.interfaces

import com.tosspayments.paymentsdk.model.TossPaymentResult

interface TossPaymentCallback {
    fun onSuccess(success: TossPaymentResult.Success)
    fun onFailed(fail: TossPaymentResult.Fail)
    @Deprecated("This function is never called.")
    fun onSuccess(html : String)
}
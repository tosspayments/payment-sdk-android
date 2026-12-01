package com.tosspayments.paymentsdk.activity

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.tosspayments.paymentsdk.R
import com.tosspayments.paymentsdk.TossPayments
import com.tosspayments.paymentsdk.interfaces.TossPaymentCallback
import com.tosspayments.paymentsdk.model.Constants
import com.tosspayments.paymentsdk.model.TossPaymentResult
import com.tosspayments.paymentsdk.model.paymentinfo.TossPaymentInfo
import com.tosspayments.paymentsdk.model.paymentinfo.TossPaymentMethod
import com.tosspayments.paymentsdk.view.TossPaymentView
import org.json.JSONObject

internal class TossPaymentActivity : AppCompatActivity() {
    companion object {
        fun getIntent(
            context: Context,
            clientKey: String,
            method: TossPaymentMethod,
            tossPaymentInfo: TossPaymentInfo,
            domain: String? = null
        ): Intent {
            return Intent(context, TossPaymentActivity::class.java).apply {
                putExtra(TossPayments.EXTRA_CLIENT_KEY, clientKey)
                putExtra(TossPayments.EXTRA_METHOD, method.displayName)
                putExtra(TossPayments.EXTRA_PAYMENT_INFO, tossPaymentInfo.getPayload().toString())
                putExtra(Constants.EXTRA_KEY_DOMAIN, domain)
            }.let { LaunchOrigin.mark(context, it) }
        }

        internal fun getIntent(
            context: Context,
            dom: String,
            orderId: String,
            domain: String? = null,
            redirectUrl: String? = null
        ): Intent {
            return Intent(context, TossPaymentActivity::class.java)
                .putExtra(TossPayments.EXTRA_PAYMENT_DOM, dom)
                .putExtra(TossPayments.EXTRA_ORDER_ID, orderId)
                .putExtra(Constants.EXTRA_KEY_DOMAIN, domain)
                .putExtra(TossPayments.EXTRA_REDIRECT_URL, redirectUrl)
                .let { LaunchOrigin.mark(context, it) }
        }
    }

    private var viewPayment: TossPaymentView? = null

    private val paymentCallback: TossPaymentCallback
        get() = object : TossPaymentCallback {
            override fun onSuccess(success: TossPaymentResult.Success) {
                setResult(
                    TossPayments.RESULT_PAYMENT_SUCCESS, Intent()
                        .putExtra(TossPayments.EXTRA_PAYMENT_RESULT_SUCCESS, success)
                )

                finish()
            }

            @Deprecated("This function is never called.")
            override fun onSuccess(html: String) {
                setResult(RESULT_OK, Intent().putExtra(Constants.EXTRA_KEY_DATA, html))
                finish()
            }

            override fun onFailed(fail: TossPaymentResult.Fail) {
                setResult(
                    TossPayments.RESULT_PAYMENT_FAILED, Intent()
                        .putExtra(TossPayments.EXTRA_PAYMENT_RESULT_FAILED, fail)
                )

                finish()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!LaunchOrigin.admits(this, intent)) {
            setResult(
                TossPayments.RESULT_PAYMENT_FAILED, Intent()
                    .putExtra(
                        TossPayments.EXTRA_PAYMENT_RESULT_FAILED,
                        TossPaymentResult.Fail(
                            errorCode = "INVALID_REQUEST",
                            errorMessage = "Payment request is not recognized",
                            orderId = ""
                        )
                    )
            )
            finish()
            return
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_tosspayment)

        val rootView = findViewById<View>(R.id.payment_view)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { v, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val imeBars = insets.getInsets(WindowInsetsCompat.Type.ime())
            val bottomInset = maxOf(sysBars.bottom, imeBars.bottom)

            v.setPadding(sysBars.left, sysBars.top, sysBars.right, bottomInset)
            insets
        }

        initViews()
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)

        if (LaunchOrigin.admits(this, intent)) {
            handleIntent(intent)
        }
    }

    private fun initViews() {
        viewPayment = findViewById<TossPaymentView>(R.id.payment_view).apply {
            callback = paymentCallback
        }
    }

    private fun handleIntent(intent: Intent?) {
        var orderId = intent?.getStringExtra(TossPayments.EXTRA_ORDER_ID).orEmpty()
        val clientKey = intent?.getStringExtra(TossPayments.EXTRA_CLIENT_KEY)
        val methodName = intent?.getStringExtra(TossPayments.EXTRA_METHOD)
        val paymentPayload = intent?.getStringExtra(TossPayments.EXTRA_PAYMENT_INFO)?.let {
            kotlin.runCatching { JSONObject(it) }.getOrNull()
        }?.also {
            if (orderId.isBlank()) {
                orderId = it.optString("orderId")
            }
        }
        val paymentDom = intent?.getStringExtra(TossPayments.EXTRA_PAYMENT_DOM)
        val paymentCanceledMessage = "사용자에 의해 결제가 취소되었습니다."
        val domain = intent?.getStringExtra(Constants.EXTRA_KEY_DOMAIN)
        val redirectUrl = intent?.getStringExtra(TossPayments.EXTRA_REDIRECT_URL)

        val errorMessage = when {
            !paymentDom.isNullOrBlank() -> paymentCanceledMessage
            methodName.isNullOrBlank() -> "Method is empty"
            clientKey.isNullOrBlank() -> "ClientKey is empty"
            paymentPayload == null -> "PaymentInfo is empty"
            else -> paymentCanceledMessage
        }

        setResult(
            TossPayments.RESULT_PAYMENT_FAILED, Intent()
                .putExtra(
                    TossPayments.EXTRA_PAYMENT_RESULT_FAILED,
                    TossPaymentResult.Fail(
                        errorCode = "PAY_PROCESS_CANCELED",
                        errorMessage = errorMessage,
                        orderId = orderId
                    )
                )
        )

        when {
            !paymentDom.isNullOrBlank() -> {
                viewPayment?.requestPaymentHtml(paymentDom, orderId, domain, redirectUrl)
                    ?: kotlin.run { finish() }
            }
            !methodName.isNullOrBlank() && !clientKey.isNullOrBlank() && paymentPayload != null -> {
                viewPayment?.requestPayment(clientKey, methodName, paymentPayload)
                    ?: kotlin.run { finish() }
            }
            else -> {
                finish()
            }
        }
    }
}
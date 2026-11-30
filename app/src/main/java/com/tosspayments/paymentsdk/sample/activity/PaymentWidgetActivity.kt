package com.tosspayments.paymentsdk.sample.activity

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.tosspayments.paymentsdk.PaymentWidget
import com.tosspayments.paymentsdk.model.*
import com.tosspayments.paymentsdk.model.paymentinfo.SubOrder
import com.tosspayments.paymentsdk.sample.R
import com.tosspayments.paymentsdk.sample.databinding.ActivityPaymentWidgetBinding
import com.tosspayments.paymentsdk.sample.extension.toast
import com.tosspayments.paymentsdk.view.PaymentMethod

class PaymentWidgetActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPaymentWidgetBinding

    private val paymentEventListener
        get() = object : PaymentMethodEventListener() {
            override fun onCustomRequested(paymentMethodKey: String) {
                val message = "onCustomRequested : $paymentMethodKey"
                Log.d(TAG, message)

                toast(message)
            }

            override fun onCustomPaymentMethodSelected(paymentMethodKey: String) {
                val message = "onCustomPaymentMethodSelected : $paymentMethodKey"
                Log.d(TAG, message)

                toast(message)
            }

            override fun onCustomPaymentMethodUnselected(paymentMethodKey: String) {
                val message = "onCustomPaymentMethodUnselected : $paymentMethodKey"
                Log.d(TAG, message)

                toast(message)
            }
        }

    private val agreementStatusListener
        get() = object : AgreementStatusListener {
            override fun onAgreementStatusChanged(agreementStatus: AgreementStatus) {
                Log.d(TAG, "onAgreementStatusChanged : ${agreementStatus.agreedRequiredTerms}")

                runOnUiThread {
                    binding.requestPaymentCta.isEnabled = agreementStatus.agreedRequiredTerms
                }
            }
        }

    private val paymentMethodWidgetStatusListener = object : PaymentWidgetStatusListener {
        override fun onLoad() {
            val message = "PaymentMethods loaded"

            Log.d(TAG, message)
            binding.paymentMethodWidgetStatus.text = message
        }

        override fun onFail(fail: TossPaymentResult.Fail) {
            Log.d(TAG, fail.errorMessage)
            startActivity(
                PaymentResultActivity.getIntent(
                    this@PaymentWidgetActivity,
                    false,
                    arrayListOf(
                        "ErrorCode|${fail.errorCode}",
                        "ErrorMessage|${fail.errorMessage}",
                        "OrderId|${fail.orderId}"
                    )
                )
            )
        }
    }

    private val agreementWidgetStatusListener = object : PaymentWidgetStatusListener {
        override fun onLoad() {
            val message = "Agreements loaded"

            Log.d(TAG, message)
            binding.agreementWidgetStatus.text = message
        }

        override fun onFail(fail: TossPaymentResult.Fail) {
            Log.d(TAG, fail.errorMessage)
            startActivity(
                PaymentResultActivity.getIntent(
                    this@PaymentWidgetActivity,
                    false,
                    arrayListOf(
                        "ErrorCode|${fail.errorCode}",
                        "ErrorMessage|${fail.errorMessage}",
                        "OrderId|${fail.orderId}"
                    )
                )
            )
        }
    }

    companion object {
        private const val TAG = "PaymentWidgetActivity"

        private const val EXTRA_KEY_AMOUNT = "extraKeyAmount"
        private const val EXTRA_KEY_CLIENT_KEY = "extraKeyClientKey"
        private const val EXTRA_KEY_CUSTOMER_KEY = "extraKeyCustomerKey"
        private const val EXTRA_KEY_ORDER_ID = "extraKeyOrderId"
        private const val EXTRA_KEY_ORDER_NAME = "extraKeyOrderName"
        private const val EXTRA_KEY_CURRENCY = "extraKeyCurrency"
        private const val EXTRA_KEY_COUNTRY_CODE = "extraKeyCountryCode"
        private const val EXTRA_KEY_VARIANT_KEY = "extraKeyVariantKey"
        private const val EXTRA_KEY_REDIRECT_URL = "extraKeyRedirectUrl"
        private const val EXTRA_KEY_METADATA = "extraKeyMetadata"
        private const val EXTRA_KEY_SUB_ORDERS = "extraKeySubOrders"

        fun getIntent(
            context: Context,
            amount: Number,
            clientKey: String,
            customerKey: String,
            orderId: String,
            orderName: String,
            currency: PaymentMethod.Rendering.Currency,
            countryCode: String,
            variantKey: String? = null,
            redirectUrl: String? = null,
            metadata: HashMap<String, String>? = null,
            subOrders: ArrayList<SubOrder>? = null
        ): Intent {
            return Intent(context, PaymentWidgetActivity::class.java)
                .putExtra(EXTRA_KEY_AMOUNT, amount)
                .putExtra(EXTRA_KEY_CLIENT_KEY, clientKey)
                .putExtra(EXTRA_KEY_CUSTOMER_KEY, customerKey)
                .putExtra(EXTRA_KEY_ORDER_ID, orderId)
                .putExtra(EXTRA_KEY_ORDER_NAME, orderName)
                .putExtra(EXTRA_KEY_CURRENCY, currency)
                .putExtra(EXTRA_KEY_COUNTRY_CODE, countryCode)
                .putExtra(EXTRA_KEY_VARIANT_KEY, variantKey)
                .putExtra(EXTRA_KEY_REDIRECT_URL, redirectUrl)
                .apply {
                    metadata?.let { putExtra(EXTRA_KEY_METADATA, it) }
                    subOrders?.let { putParcelableArrayListExtra(EXTRA_KEY_SUB_ORDERS, it) }
                }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentWidgetBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val imeBars = insets.getInsets(WindowInsetsCompat.Type.ime())
            val bottomInset = maxOf(sysBars.bottom, imeBars.bottom)
            v.setPadding(sysBars.left, sysBars.top, sysBars.right, bottomInset)
            insets
        }

        intent?.run {
            initPaymentWidget(
                amount = getDoubleExtra(EXTRA_KEY_AMOUNT, 0.0),
                clientKey = getStringExtra(EXTRA_KEY_CLIENT_KEY).orEmpty(),
                customerKey = getStringExtra(EXTRA_KEY_CUSTOMER_KEY).orEmpty(),
                orderId = getStringExtra(EXTRA_KEY_ORDER_ID).orEmpty(),
                orderName = getStringExtra(EXTRA_KEY_ORDER_NAME).orEmpty(),
                currency = getSerializableExtra(EXTRA_KEY_CURRENCY) as? PaymentMethod.Rendering.Currency
                    ?: PaymentMethod.Rendering.Currency.KRW,
                countryCode = getStringExtra(EXTRA_KEY_COUNTRY_CODE)?.takeIf { it.length == 2 }
                    ?: "KR",
                variantKey = getStringExtra(EXTRA_KEY_VARIANT_KEY),
                redirectUrl = getStringExtra(EXTRA_KEY_REDIRECT_URL),
                metadata = (getSerializableExtra(EXTRA_KEY_METADATA) as? HashMap<String, String>),
                subOrders = getParcelableArrayListExtra(EXTRA_KEY_SUB_ORDERS)
            )
        }
    }

    private fun initPaymentWidget(
        amount: Number,
        clientKey: String,
        customerKey: String,
        orderId: String,
        orderName: String,
        currency: PaymentMethod.Rendering.Currency,
        countryCode: String,
        variantKey: String?,
        redirectUrl: String?,
        metadata: Map<String, String>?,
        subOrders: List<SubOrder>?
    ) {
        val paymentWidget = PaymentWidget(
            activity = this@PaymentWidgetActivity,
            clientKey = clientKey,
            customerKey = customerKey,
            redirectUrl?.let {
                PaymentWidgetOptions.Builder()
                    .brandPayOption(redirectUrl = it)
                    .build()
            }
        )

        val renderingAmount = PaymentMethod.Rendering.Amount(amount, currency, countryCode)

        val renderingOptions = variantKey?.takeIf { it.isNotBlank() }?.let {
            PaymentMethod.Rendering.Options(variantKey = it)
        }

        paymentWidget.run {
            renderPaymentMethods(
                binding.paymentMethodWidget,
                renderingAmount,
                renderingOptions,
                paymentMethodWidgetStatusListener
            )

            renderAgreement(binding.agreementWidget, agreementWidgetStatusListener)

            addPaymentMethodEventListener(paymentEventListener)
            addAgreementStatusListener(agreementStatusListener)
        }

        binding.requestPaymentCta.setOnClickListener {
            paymentWidget.requestPayment(
                paymentInfo = PaymentMethod.PaymentInfo(orderId = orderId, orderName = orderName).apply {
                    val sanitized = metadata?.filter { it.key.isNotBlank() } ?: emptyMap()
                    this.metadata = if (sanitized.isEmpty()) null else sanitized
                    this.subOrders = subOrders?.takeIf { it.isNotEmpty() }
                },
                paymentCallback = object : PaymentCallback {
                    override fun onPaymentSuccess(success: TossPaymentResult.Success) {
                        handlePaymentSuccessResult(success)
                    }

                    override fun onPaymentFailed(fail: TossPaymentResult.Fail) {
                        handlePaymentFailResult(fail)
                    }
                }
            )
            Log.d("selectedPaymentMethod", paymentWidget.getSelectedPaymentMethod().toString())
        }

        binding.changeAmountCta.setOnClickListener {
            showUpdateAmountDialog { inputAmount ->
                paymentWidget.updateAmount(inputAmount)
            }
        }
    }

    private fun handlePaymentSuccessResult(success: TossPaymentResult.Success) {
        // 성공 콜백은 결제가 확정됐다는 뜻이 아닙니다.
        // 가맹점 서버에서 주문 금액과 success.amount 가 같은지 확인한 뒤 결제 승인 API 를 호출해야 결제가 완료됩니다.
        val paymentType: String? = success.additionalParameters["paymentType"]
        if ("BRANDPAY".equals(paymentType, true)) {
            // TODO: 브랜드페이 승인
        } else {
            // TODO: 일반결제 승인 -> 추후 일반결제/브랜드페이 승인으로 Migration 예정되어있음
        }

        startActivity(
            PaymentResultActivity.getIntent(
                this@PaymentWidgetActivity,
                true,
                arrayListOf(
                    "PaymentKey|${success.paymentKey}",
                    "OrderId|${success.orderId}",
                    "Amount|${success.amount}",
                    "AdditionalParams|${success.additionalParameters}"
                )
            )
        )
    }

    private fun handlePaymentFailResult(fail: TossPaymentResult.Fail) {
        startActivity(
            PaymentResultActivity.getIntent(
                this@PaymentWidgetActivity,
                false,
                arrayListOf(
                    "ErrorCode|${fail.errorCode}",
                    "ErrorMessage|${fail.errorMessage}",
                    "OrderId|${fail.orderId}"
                )
            )
        )
    }

    private fun showUpdateAmountDialog(amountCallback: (Long) -> Unit) {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_input_amount, null)
        val inputAmount = view.findViewById<EditText>(R.id.input_amount)

        AlertDialog.Builder(this)
            .setView(view)
            .setPositiveButton("확인") { dialog, _ ->
                try {
                    amountCallback.invoke(inputAmount.text.toString().toLong())
                } catch (ignore: Exception) {
                }

                dialog.dismiss()
            }
            .setNegativeButton("취소") { dialog, _ ->
                dialog.dismiss()
            }.show()
    }
}

# 0.1.24 (2026.12.02)
## Changed
### 결제 성공 URL 에 orderId 가 없으면 onFailed(INVALID_PAYMENT_RESULT)로 전달
### 결제 성공 URL 의 orderId 가 요청 값과 다르면 결과로 전달하지 않음
### 결제 흐름에서 http 페이지로 이동하지 않음
### 결제 성공 URL 의 amount 가 숫자가 아니면 onFailed(INVALID_AMOUNT)로 전달
### SDK 가 띄우지 않은 요청으로 결제 화면이 열리면 INVALID_REQUEST 실패를 전달하고 닫음
### intent 링크는 BROWSABLE 카테고리를 붙이고 component, selector 없이 실행
### file, content, data 링크는 열지 않음
### onestore 링크는 호스트가 같을 때만 외부 앱으로 엶
### 결제창 WebView 의 파일, content 접근을 끔
## Deprecated
### SDK 안에서만 쓰는 공개 함수: paymentHtml 을 받는 TossPayments.requestPayment, PaymentWebView.loadHtml, PaymentWidgetContainer.evaluateJavascript, PaymentWidgetContainer.addJavascriptInterface, Context.startSchemeIntent
### 호출되지 않는 TossPaymentCallback.onSuccess(html)

# 0.1.23 (2026.11.26)
## Changed
### WebView 메시지 핸들러 등록 방식 정리

# 0.1.22 (2026.05.15)
## Added
### subOrders 필드 지원

# 0.1.21 (2025.10.10)
## Added
### metadata 필드 지원

# 0.1.20 (2025.09.30)
## Fixed
### 스크롤뷰에서 결제위젯 사용 시 특정 상황에서 결제위젯 UI가 스크롤되어 가려지는 버그 수정

# 0.1.19 (2025.09.05)
## Fixed
### 코틀린 버전 2.2 미만에서 발생하는 의존성 충돌 해결

# 0.1.18 (2025.07.18)
## Fixed
### Android 35 edge-to-edge 대응

# 0.1.17 (2024.12.19)
## Added
### Payment SDK 다통화승인(외화결제) 지원

# 0.1.16 (2024.07.03)
## Fixed
### 결제 취소 에러 문구 한글로 변경

# 0.1.15 (2024.03.06)
## Fixed
### 삼성카드 일반결제 백신 앱 (vguard) 이슈 대응

# 0.1.14 (2024.01.03)
## Added
### requestPayment의 PaymentInfo에 useInternationalCardOnly 파라미터 추가

# 0.1.13 (2023.12.13)
## Fixed
### 카드사 결제 페이지에서 취소 시 에러 화면으로 이동하는 이슈 수정

# 0.1.12 (2023.10.06)
## Added
### 고객이 선택한 결제수단 반환
com.tosspayments.paymentsdk.PaymentWidget.getSelectedPaymentMethod(): SelectedPaymentMethod

### 위젯 렌더링 status listener에 onFail 메서드 추가
com.tosspayments.paymentsdk.model.PaymentWidgetStatusListener.onFail(fail: TossPaymentResult.Fail)

| Parameter | Description |
|-----------|-------------|
| fail      | 에러 정보       |

# 0.1.11 (2023.07.26)
## Fixed
### 결제 위젯에서 발생하는 Error Event 수신이 안되는 이슈 수정

# 0.1.10 (2023.07.11)
## Changed
### 결제 카드사 추가

# 0.1.9 (2023.07.04)
## Added
### 해외결제 지원 및 멀티위젯 옵션 추가
com.tosspayments.paymentsdk.PaymentWidget.renderPaymentMethods(com.tosspayments.paymentsdk.view.PaymentMethod, com.tosspayments.paymentsdk.view.PaymentMethod.Rendering.Amount, com.tosspayments.paymentsdk.view.PaymentMethod.Rendering.Options, com.tosspayments.paymentsdk.model.PaymentWidgetStatusListener)


# 0.1.8 (2023.06.26)

## Added
### 위젯 렌더링 status listener 추가
com.tosspayments.paymentsdk.model.PaymentWidgetStatusListener

## Changed
### renderPaymentMethods, renderAgreement 메서드 paymentWidgetStatusListener parameter 추가


# 0.1.4 (2023.05.30)

## Added
### 결제 수단 초기화 메서드
com.tosspayments.paymentsdk.PaymentWidget.renderPaymentMethods(method: PaymentMethod,amount: Number)

| Parameter | Description |
|-----------|-------------|
| method    | 결제 수단 위젯    |
| amount    | 결제 결제금액     |

### 결제 요청
com. tosspayments.paymentsdk.PaymentWidget.requestPayment(paymentInfo: PaymentMethod.PaymentInfo, paymentCallback: PaymentCallback)

| Parameter       | Description       |
|-----------------|-------------------|
| paymentInfo     | 결제 정보             |
| paymentCallback | 결제 결과 수신 Callback |

### 결제 금액 갱신
com. tosspayments.paymentsdk.PaymentWidget.updateAmount(amount: Number, description: String?)

| Parameter   | Description                                                  |
|-------------|--------------------------------------------------------------|
| amount      | 결제 금액                                                        |
| description | 결제 금액이 변경된 사유. 결제 전환율 개선을 위한 리포트 및 A/B 테스트 분석에 사용. 쿠폰와 같은 형식 |

### 커스텀 결제수단 또는 간편결제 직연동 이벤트 리스너
com.tosspayments.paymentsdk.PaymentWidget.addPaymentMethodEventListener(listener: PaymentMethodEventListener)

| Parameter | Description                                                                      |
|-----------|----------------------------------------------------------------------------------|
| listener  | customRequest, customPaymentMethodSelect, customPaymentMethodUnselect 이벤트 수신 리스너 |

### 이용약관 위젯 렌더링
com.tosspayments.paymentsdk.PaymentWidget.renderAgreement(agreement: Agreement)

| Parameter | Description |
|-----------|-------------|
| agreement | 이용약관 위젯     |

### 이용약관 상태 변경 수신 리스너
com.tosspayments.paymentsdk.PaymentWidget.addAgreementStatusListener(listener: AgreementStatusListener)

| Parameter | Description       |
|-----------|-------------------|
| listener  | 이용약관 상태 변경 수신 리스너 |



## Changed

### 결제 수단 클래스명

- PaymentMethodWidget -> PaymentMethod

### 결제 결과 수신 방법

- onActivityResult, ActivityResultLauncher를 통한 Callback -> PaymentCallback으로부터 수신
```
  PAYMENT_WIDGET.requestPayment(
      paymentInfo = PaymentMethod.PaymentInfo(orderId = ORDER_ID, orderName = ORDER_NAME),
      paymentCallback = object : PaymentCallback {
          override fun onPaymentSuccess(success: TossPaymentResult.Success) {
              handlePaymentSuccessResult(success)
          }

          override fun onPaymentFailed(fail: TossPaymentResult.Fail) {
              handlePaymentFailResult(fail)
          }
      }
  )
```

## Deprecated

- com.tosspayments.paymentsdk.PaymentWidget.setMethodWidget
- com.tosspayments.paymentsdk.PaymentWidget.renderPaymentMethodWidget
- com.tosspayments.paymentsdk.PaymentWidget.requestPayment(
  androidx.activity.result.ActivityResultLauncher<android.content.Intent>, java.lang.String,
  java.lang.String, java.lang.String, java.lang.String)

# 0.1.2 (2023.03.15)

## 변경사항

### PaymentWidget 객체 생성 시점 및 arguments 변경

- 생성 시점 : onStart 호출 이전
- arguments : activity(필수), options(옵션, BrandPay 위젯 렌더링시 사용) 추가.

```
    private lateinit var paymentWidget: PaymentWidget
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ...
        paymentWidget = PaymentWidget(
            activity = APPCOMPAT_ACTIVITY,
            clientKey = CLIENT_KEY,
            customerKey = CUSTOMER_KEY,
            options = PaymentWidgetOptions.Builder()
                .brandPayOption(redirectUrl = REDIRECT_URL)
                .build()
        )
    }
```

### PaymentWidgetOptions

#### Nested Class

| class | PaymentWidgetOptions.Builder | PaymentWidgetOptions 객체를 생성하기 위한 Builder 클래스 |
|-------|------------------------------|----------------------------------------------|

### PaymentWidgetOptions.Builder

#### public methods

| PaymentWidgetOptions.Builder | PaymentWidgetOptions.Builder()      | 생성자                        |
|------------------------------|-------------------------------------|----------------------------|
| PaymentWidgetOptions.Builder | brandPayOption(redirectUrl: String) | 브랜드 페이 위젯 렌더링 및 결제를 위한 url |
| PaymentWidgetOptions         | build()                             | PaymentWidgetOptions 객체 생성 |

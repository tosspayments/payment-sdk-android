package com.tosspayments.paymentsdk.navigation

import android.app.Activity
import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PaymentNavigatorTest {
    private val application: Application = RuntimeEnvironment.getApplication()
    private val activity: Activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    private val navigator = PaymentNavigator(PaymentNavigationPolicy("order-1", null))
    private val successes = mutableListOf<Uri>()
    private val failures = mutableListOf<Uri>()

    @Before
    fun setUp() {
        shadowOf(application).checkActivities(true)
    }

    @Test
    fun `loading link is left to the web view`() {
        assertFalse(navigate("https://pay.example.com/auth"))
        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test
    fun `cancelled link is taken and starts nothing`() {
        listOf("http://example.com/", "file:///tmp/a.html", "tosspayments://payment/other").forEach {
            assertTrue(it, navigate(it))
        }
        assertNull(shadowOf(activity).nextStartedActivity)
        assertTrue(successes.isEmpty())
        assertTrue(failures.isEmpty())
    }

    @Test
    fun `success url reaches the success receiver once`() {
        val url = "tosspayments://payment/success?orderId=order-1&paymentKey=key&amount=1000"

        assertTrue(navigate(url))
        assertTrue(navigate(url))

        assertEquals(listOf(Uri.parse(url)), successes)
        assertTrue(failures.isEmpty())
    }

    @Test
    fun `fail url after a success is ignored`() {
        navigate("tosspayments://payment/success?orderId=order-1&paymentKey=key&amount=1000")

        assertTrue(navigate("tosspayments://payment/fail?code=A"))

        assertEquals(1, successes.size)
        assertTrue(failures.isEmpty())
    }

    @Test
    fun `success url after a failure is ignored`() {
        navigate("tosspayments://payment/fail?code=A")

        assertTrue(navigate("tosspayments://payment/success?orderId=order-1&paymentKey=key&amount=1000"))

        assertEquals(listOf(Uri.parse("tosspayments://payment/fail?code=A")), failures)
        assertTrue(successes.isEmpty())
    }

    @Test
    fun `success url without an order id reaches the fail receiver once`() {
        navigate("tosspayments://payment/success?paymentType=NORMAL")
        navigate("tosspayments://payment/success?paymentType=NORMAL")

        assertEquals(1, failures.size)
        assertEquals("INVALID_PAYMENT_RESULT", failures.single().getQueryParameter("code"))
        assertTrue(successes.isEmpty())
    }

    @Test
    fun `cancelled success url leaves the next result deliverable`() {
        navigate("tosspayments://payment/success?orderId=other&paymentKey=key&amount=1000")
        navigate("tosspayments://payment/success?orderId=order-1&paymentKey=key&amount=1000")

        assertEquals(1, successes.size)
    }

    @Test
    fun `result delivered another way makes later result urls ignored`() {
        var delivered = 0
        navigator.deliverOnce { delivered++ }
        navigator.deliverOnce { delivered++ }

        navigate("tosspayments://payment/success?orderId=order-1&paymentKey=key&amount=1000")

        assertEquals(1, delivered)
        assertTrue(successes.isEmpty())
    }

    @Test
    fun `result url delivered first makes a later delivery ignored`() {
        var delivered = 0
        navigate("tosspayments://payment/fail?code=A")

        navigator.deliverOnce { delivered++ }

        assertEquals(0, delivered)
    }

    @Test
    fun `result url that failed to load is delivered once`() {
        failedLoad("tosspayments://payment/success?paymentType=NORMAL")
        failedLoad("tosspayments://payment/success?paymentType=NORMAL")
        navigate("tosspayments://payment/success?orderId=order-1&paymentKey=key&amount=1000")

        assertEquals("INVALID_PAYMENT_RESULT", failures.single().getQueryParameter("code"))
        assertTrue(successes.isEmpty())
    }

    @Test
    fun `success url that failed to load is a success only for the requested order`() {
        failedLoad("tosspayments://payment/success?orderId=other&paymentKey=key&amount=1000")
        assertTrue(successes.isEmpty())

        failedLoad("tosspayments://payment/success?orderId=order-1&paymentKey=key&amount=1000")
        assertEquals(1, successes.size)
        assertTrue(failures.isEmpty())
    }

    @Test
    fun `failed load gives no result outside the main frame or for another address`() {
        failedLoad("tosspayments://payment/success?paymentType=NORMAL", toMainFrame = false)
        failedLoad("tosspayments://payment/fail?code=A", toMainFrame = false)
        failedLoad("https://pay.example.com/done?code=PAY_PROCESS_CANCELED")
        failedLoad("ispmobile://pay?TID=1")
        failedLoad("tosspayments://payment/other")

        assertTrue(successes.isEmpty())
        assertTrue(failures.isEmpty())
        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test
    fun `app scheme link starts a view intent`() {
        install("kvp.jjy.MispAndroid320", "ispmobile")

        assertTrue(navigate("ispmobile://pay?TID=1"))

        val started = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals(Uri.parse("ispmobile://pay?TID=1"), started.data)
    }

    @Test
    fun `intent link starts the cleaned app intent`() {
        install("kvp.jjy.MispAndroid320", "ispmobile")

        assertTrue(
            navigate(
                "intent://pay#Intent;scheme=ispmobile;package=kvp.jjy.MispAndroid320;" +
                    "component=kvp.jjy.MispAndroid320/.Internal;end"
            )
        )

        val started = shadowOf(activity).nextStartedActivity
        assertEquals(Uri.parse("ispmobile://pay"), started.data)
        assertTrue(started.hasCategory(Intent.CATEGORY_BROWSABLE))
        assertNull(started.component)
    }

    @Test
    fun `store link starts a view intent`() {
        install("com.skt.skaf.A000Z00040", "https")

        assertTrue(navigate("https://m.onestore.co.kr/mobilepoc/apps/appsDetail.omp?prodId=1"))

        assertEquals(
            Uri.parse("https://m.onestore.co.kr/mobilepoc/apps/appsDetail.omp?prodId=1"),
            shadowOf(activity).nextStartedActivity.data
        )
    }

    @Test
    fun `link to an app that is not installed is taken and starts nothing`() {
        assertTrue(navigate("ispmobile://pay?TID=1"))
        assertTrue(navigate("intent://pay#Intent;scheme=ispmobile;end"))
        assertTrue(navigate("intent://pay#Intent;scheme"))

        assertNull(shadowOf(activity).nextStartedActivity)
    }

    private fun navigate(url: String): Boolean {
        return navigator.overrides(activity, Uri.parse(url), true, { successes += it }, { failures += it })
    }

    private fun failedLoad(url: String, toMainFrame: Boolean = true) {
        navigator.deliverFailedResultLoad(Uri.parse(url), toMainFrame, { successes += it }, { failures += it })
    }

    private fun install(packageName: String, scheme: String) {
        val component = ComponentName(packageName, "$packageName.Entry")
        val filter = IntentFilter(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            addCategory(Intent.CATEGORY_BROWSABLE)
            addDataScheme(scheme)
        }

        shadowOf(application.packageManager).run {
            addActivityIfNotPresent(component)
            addIntentFilterForActivity(component, filter)
        }
    }
}

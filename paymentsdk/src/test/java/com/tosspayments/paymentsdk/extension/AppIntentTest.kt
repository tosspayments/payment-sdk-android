package com.tosspayments.paymentsdk.extension

import android.app.Activity
import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class AppIntentTest {
    private val application: Application = RuntimeEnvironment.getApplication()
    private val activity: Activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    private val cardAppUrl =
        "intent://pay?TID=1234#Intent;scheme=ispmobile;package=kvp.jjy.MispAndroid320;end"

    @Before
    fun setUp() {
        shadowOf(application).checkActivities(true)
    }

    @Test
    fun `intent keeps its data and package and becomes browsable`() {
        val intent = appIntent(cardAppUrl)!!

        assertEquals(Uri.parse("ispmobile://pay?TID=1234"), intent.data)
        assertEquals("kvp.jjy.MispAndroid320", intent.getPackage())
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertTrue(intent.hasCategory(Intent.CATEGORY_BROWSABLE))
    }

    @Test
    fun `intent that names a component loses it`() {
        val url = "intent://pay#Intent;scheme=ispmobile;package=kvp.jjy.MispAndroid320;" +
            "component=kvp.jjy.MispAndroid320/.Internal;end"

        assertNotNull(Intent.parseUri(url, Intent.URI_INTENT_SCHEME).component)
        assertNull(appIntent(url)!!.component)
    }

    @Test
    fun `intent that carries a selector loses it`() {
        val url = "intent://pay#Intent;scheme=ispmobile;" +
            "SEL;action=android.intent.action.VIEW;package=com.example.other;end"

        assertNotNull(Intent.parseUri(url, Intent.URI_INTENT_SCHEME).selector)
        assertNull(appIntent(url)!!.selector)
    }

    @Test
    fun `intent keeps its extras`() {
        val url = "intent://pay#Intent;scheme=ispmobile;package=kvp.jjy.MispAndroid320;" +
            "S.browser_fallback_url=https%3A%2F%2Fexample.com%2Finstall;end"

        assertEquals(
            "https://example.com/install",
            appIntent(url)!!.getStringExtra("browser_fallback_url")
        )
    }

    @Test
    fun `link that does not parse starts nothing`() {
        val url = "intent://pay#Intent;scheme=ispmobile;package"

        assertNull(appIntent(url))
        assertFalse(activity.startAppIntent(url))
        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test
    fun `installed app starts with the cleaned intent`() {
        install("kvp.jjy.MispAndroid320", "ispmobile")
        val url = "intent://pay?TID=1234#Intent;scheme=ispmobile;package=kvp.jjy.MispAndroid320;" +
            "component=kvp.jjy.MispAndroid320/.Internal;end"

        assertTrue(activity.startAppIntent(url))

        val started = shadowOf(activity).nextStartedActivity
        assertEquals(Uri.parse("ispmobile://pay?TID=1234"), started.data)
        assertEquals("kvp.jjy.MispAndroid320", started.getPackage())
        assertTrue(started.hasCategory(Intent.CATEGORY_BROWSABLE))
        assertNull(started.component)
        assertNull(started.selector)
    }

    @Test
    fun `missing app with a package opens its market page`() {
        install("com.android.vending", "market")

        assertTrue(activity.startAppIntent(cardAppUrl))

        val started = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals(Uri.parse("market://details?id=kvp.jjy.MispAndroid320"), started.data)
    }

    @Test
    fun `missing app without a package starts nothing`() {
        install("com.android.vending", "market")

        assertFalse(activity.startAppIntent("intent://pay#Intent;scheme=ispmobile;end"))
        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Suppress("DEPRECATION")
    @Test
    fun `deprecated public function starts the same cleaned intent`() {
        install("kvp.jjy.MispAndroid320", "ispmobile")
        val url = "intent://pay#Intent;scheme=ispmobile;package=kvp.jjy.MispAndroid320;" +
            "component=kvp.jjy.MispAndroid320/.Internal;end"

        assertTrue(activity.startSchemeIntent(url))
        assertNull(shadowOf(activity).nextStartedActivity.component)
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

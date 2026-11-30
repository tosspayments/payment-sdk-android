package com.tosspayments.paymentsdk.extension

import org.junit.Assert.assertEquals
import org.junit.Test

class LinkActionTest {
    @Test
    fun `intent link starts the app intent`() {
        expect(LinkAction.START_APP_INTENT, "intent", "pay")
    }

    @Test
    fun `app scheme link is viewed`() {
        listOf("ispmobile", "kakaotalk", "market", "supertoss", "onestore").forEach {
            expect(LinkAction.VIEW, it, "pay")
        }
    }

    @Test
    fun `javascript link stays in the web view`() {
        expect(LinkAction.LOAD_IN_WEBVIEW, "javascript", null)
    }

    @Test
    fun `file, content and data links are cancelled`() {
        listOf("file", "content", "data").forEach {
            expect(LinkAction.CANCEL, it, null)
            expect(LinkAction.CANCEL, it, "media")
        }
    }

    @Test
    fun `scheme compares without case`() {
        expect(LinkAction.CANCEL, "FILE", null)
        expect(LinkAction.CANCEL, "Content", "media")
        expect(LinkAction.START_APP_INTENT, "Intent", "pay")
        expect(LinkAction.LOAD_IN_WEBVIEW, "JavaScript", null)
        expect(LinkAction.VIEW, "HTTPS", "M.ONESTORE.CO.KR")
    }

    @Test
    fun `link without a scheme stays in the web view`() {
        expect(LinkAction.LOAD_IN_WEBVIEW, null, null)
        expect(LinkAction.LOAD_IN_WEBVIEW, "", "example.com")
        expect(LinkAction.LOAD_IN_WEBVIEW, null, null, webLinksLeaveApp = true)
    }

    @Test
    fun `payment window views store links`() {
        listOf("m.onestore.co.kr", "m.onestore.net", "onesto.re").forEach {
            expect(LinkAction.VIEW, "https", it)
        }
    }

    @Test
    fun `payment window loads hosts that only start with a store host`() {
        listOf(
            "m.onestore.co.kr.example.com",
            "onesto.re.example.com",
            "m.onestore.example.com",
            "m.onestorex.com",
            "onesto.renew.com",
            "example.com",
            ""
        ).forEach {
            expect(LinkAction.LOAD_IN_WEBVIEW, "https", it)
        }
        expect(LinkAction.LOAD_IN_WEBVIEW, "https", null)
    }

    @Test
    fun `payment window loads store links over http`() {
        expect(LinkAction.LOAD_IN_WEBVIEW, "http", "m.onestore.co.kr")
        expect(LinkAction.LOAD_IN_WEBVIEW, "http", "onesto.re")
    }

    @Test
    fun `payment window loads other web links`() {
        expect(LinkAction.LOAD_IN_WEBVIEW, "https", "pay.example-card.com")
        expect(LinkAction.LOAD_IN_WEBVIEW, "http", "pay.example-card.com")
    }

    @Test
    fun `widget views every web link`() {
        expect(LinkAction.VIEW, "https", "docs.tosspayments.com", webLinksLeaveApp = true)
        expect(LinkAction.VIEW, "http", "example.com", webLinksLeaveApp = true)
        expect(LinkAction.VIEW, "https", "m.onestore.co.kr", webLinksLeaveApp = true)
    }

    @Test
    fun `widget handles other schemes like the payment window`() {
        expect(LinkAction.START_APP_INTENT, "intent", "pay", webLinksLeaveApp = true)
        expect(LinkAction.VIEW, "ispmobile", "pay", webLinksLeaveApp = true)
        expect(LinkAction.LOAD_IN_WEBVIEW, "javascript", null, webLinksLeaveApp = true)
        listOf("file", "content", "data").forEach {
            expect(LinkAction.CANCEL, it, null, webLinksLeaveApp = true)
        }
    }

    private fun expect(
        expected: LinkAction,
        scheme: String?,
        host: String?,
        webLinksLeaveApp: Boolean = false
    ) {
        assertEquals("$scheme://$host", expected, linkAction(scheme, host, webLinksLeaveApp))
    }
}

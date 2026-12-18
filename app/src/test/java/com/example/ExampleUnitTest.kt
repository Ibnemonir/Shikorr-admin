package com.example

import com.example.webview.ShikorrConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun trustedHosts_matchShikorrOnly() {
        assertTrue(ShikorrConfig.isTrustedShikorrHost("shikorr.com"))
        assertTrue(ShikorrConfig.isTrustedShikorrHost("www.shikorr.com"))
        assertTrue(ShikorrConfig.isTrustedShikorrHost("shop.shikorr.com"))
        assertFalse(ShikorrConfig.isTrustedShikorrHost("evilshikorr.com"))
        assertFalse(ShikorrConfig.isTrustedShikorrHost("google.com"))
    }

    @Test
    fun normalizeDeepLink_upgradesHttpAndRejectsUntrusted() {
        assertEquals(
            "https://shikorr.com/product/honey",
            ShikorrConfig.normalizeDeepLink("http://shikorr.com/product/honey"),
        )
        assertEquals(
            "https://shikorr.com/product/%E0%A6%AE%E0%A6%A7%E0%A7%81%20special",
            ShikorrConfig.normalizeDeepLink("https://shikorr.com/product/%E0%A6%AE%E0%A6%A7%E0%A7%81 special"),
        )
        assertNull(ShikorrConfig.normalizeDeepLink("https://example.com/phishing"))
        assertNull(ShikorrConfig.normalizeDeepLink("javascript:alert(1)"))
    }

    @Test
    fun hotlineAndCategories_matchVerifiedStorefront() {
        assertEquals("tel:+8801736729708", ShikorrConfig.HOTLINE_TEL_URI)
        assertEquals(9, ShikorrConfig.verifiedCategories.size)
        assertTrue(ShikorrConfig.verifiedCategories.any { it.id == "shikorr_craft" })
        assertTrue(ShikorrConfig.verifiedCategories.any { it.id == "giftneer" })
    }

    @Test
    fun buildSearchUrl_encodesQuerySafely() {
        assertEquals(
            "https://shikorr.com/?s=Pure+Honey",
            ShikorrConfig.buildSearchUrl("  Pure Honey  "),
        )
        assertEquals("https://shikorr.com", ShikorrConfig.buildSearchUrl("   "))
    }

    @Test
    fun paymentDetection_identifiesGatewaysAndCheckoutPaths() {
        assertTrue(ShikorrConfig.isPaymentOrCheckoutUrl("https://securepay.sslcommerz.com/gwprocess/v4"))
        assertTrue(ShikorrConfig.isPaymentOrCheckoutUrl("https://shikorr.com/checkout"))
        assertFalse(ShikorrConfig.isPaymentOrCheckoutUrl("https://shikorr.com/about"))
    }
}

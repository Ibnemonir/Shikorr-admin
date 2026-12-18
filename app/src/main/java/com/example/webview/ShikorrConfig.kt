package com.example.webview

import android.net.Uri
import androidx.annotation.StringRes
import com.example.R
import org.json.JSONObject
import java.net.URI
import java.net.URLEncoder
import java.util.Locale

sealed interface UrlAction {
    data class LoadInWebView(val url: String) : UrlAction
    data class UpgradeToHttps(val httpsUrl: String) : UrlAction
    data object BlockInsecureHttp : UrlAction
    data class LaunchExternalApp(val uri: Uri) : UrlAction
    data class ShareViaNativeSheet(val title: String?, val text: String?, val url: String?) : UrlAction
    data class OpenInExternalBrowser(val uri: Uri) : UrlAction
}

data class StoreCategory(
    val id: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val subtitleRes: Int,
    val keywords: List<String>,
    val searchFallbackQuery: String,
)

data class DiscoveredStoreRoutes(
    val flashSalesUrl: String? = null,
    val trackOrderUrl: String? = null,
    val cartUrl: String? = null,
    val accountUrl: String? = null,
)

object ShikorrConfig {
    const val BASE_URL = "https://shikorr.com"
    const val PRIMARY_HOST = "shikorr.com"
    const val WWW_HOST = "www.shikorr.com"
    const val HOTLINE_PHONE = "+8801736729708"
    const val HOTLINE_TEL_URI = "tel:+8801736729708"
    const val APP_VERSION_NAME = "2.0"

    val verifiedCategories: List<StoreCategory> = listOf(
        StoreCategory(
            id = "fashion",
            titleRes = R.string.cat_fashion,
            subtitleRes = R.string.cat_fashion_sub,
            keywords = listOf("fashion", "clothing", "men", "women", "baby", "apparel"),
            searchFallbackQuery = "Fashion",
        ),
        StoreCategory(
            id = "electronics",
            titleRes = R.string.cat_electronics,
            subtitleRes = R.string.cat_electronics_sub,
            keywords = listOf("electronics", "tech", "gadget", "mobile", "device"),
            searchFallbackQuery = "Electronics",
        ),
        StoreCategory(
            id = "health_beauty",
            titleRes = R.string.cat_health_beauty,
            subtitleRes = R.string.cat_health_beauty_sub,
            keywords = listOf("health", "beauty", "hospital", "clinic", "care"),
            searchFallbackQuery = "Health",
        ),
        StoreCategory(
            id = "home_living",
            titleRes = R.string.cat_home_living,
            subtitleRes = R.string.cat_home_living_sub,
            keywords = listOf("home-living", "home & living", "living", "kitchen"),
            searchFallbackQuery = "Home Living",
        ),
        StoreCategory(
            id = "organic_grocery",
            titleRes = R.string.cat_organic_grocery,
            subtitleRes = R.string.cat_organic_grocery_sub,
            keywords = listOf("organic", "grocery", "honey", "oil", "food"),
            searchFallbackQuery = "Organic",
        ),
        StoreCategory(
            id = "books_stationery",
            titleRes = R.string.cat_books_stationery,
            subtitleRes = R.string.cat_books_stationery_sub,
            keywords = listOf("book", "books", "stationery"),
            searchFallbackQuery = "Books",
        ),
        StoreCategory(
            id = "home_decor",
            titleRes = R.string.cat_home_decor,
            subtitleRes = R.string.cat_home_decor_sub,
            keywords = listOf("home-decor", "decor", "interior"),
            searchFallbackQuery = "Home Decor",
        ),
        StoreCategory(
            id = "giftneer",
            titleRes = R.string.cat_giftneer,
            subtitleRes = R.string.cat_giftneer_sub,
            keywords = listOf("giftneer", "gift"),
            searchFallbackQuery = "Giftneer",
        ),
        StoreCategory(
            id = "shikorr_craft",
            titleRes = R.string.cat_shikorr_craft,
            subtitleRes = R.string.cat_shikorr_craft_sub,
            keywords = listOf("craft", "handicraft", "shikorr-craft", "artisan"),
            searchFallbackQuery = "Craft",
        ),
    )

    private val externalAppSchemes = setOf(
        "tel",
        "mailto",
        "sms",
        "smsto",
        "whatsapp",
        "fb",
        "fb-messenger",
        "tg",
        "viber",
        "geo",
        "market",
        "intent",
        "bkash",
        "nagad",
    )

    private val knownPaymentDomainSuffixes = setOf(
        "sslcommerz.com",
        "bkash.com",
        "bka.sh",
        "mynagad.com",
        "nagad.com",
        "aamarpay.com",
        "shurjopay.com.bd",
        "uddoktapay.com",
        "piprapay.com",
        "portwallet.com",
        "portpos.com",
        "paystation.com.bd",
        "epay.com.bd",
        "stripe.com",
        "paypal.com",
        "razorpay.com",
        "bracbank.com",
        "dutchbanglabank.com",
        "thecitybank.com",
        "easternbank.com",
        "cardinalcommerce.com",
        "arcot.com",
        "securesuite.co.uk",
    )

    private val trustedAuthDomainSuffixes = setOf(
        "accounts.google.com",
        "appleid.apple.com",
    )

    private val checkoutPathHints = listOf(
        "/checkout",
        "/payment",
        "/pay/",
        "/pay?",
        "/order-pay",
        "/sslcommerz",
        "/bkash",
        "/nagad",
        "/aamarpay",
        "/shurjopay",
        "/uddokta",
        "/gateway",
        "/3ds",
        "/acs",
    )

    val DISCOVER_ROUTES_JS: String = """
        (function() {
            try {
                var anchors = Array.prototype.slice.call(document.querySelectorAll('a[href]'));
                var result = { flash: null, track: null, cart: null, account: null };
                function acceptHost(href) {
                    try {
                        var u = new URL(href, window.location.href);
                        if (u.protocol !== 'https:') return null;
                        var h = u.hostname.toLowerCase();
                        if (h === 'shikorr.com' || h.endsWith('.shikorr.com')) return u.toString();
                    } catch (e) {}
                    return null;
                }
                for (var i = 0; i < anchors.length; i++) {
                    var a = anchors[i];
                    var validUrl = acceptHost(a.getAttribute('href'));
                    if (!validUrl) continue;
                    var hay = (validUrl + ' ' + (a.textContent || '')).toLowerCase();
                    if (!result.flash && (hay.indexOf('flash') !== -1 || hay.indexOf('hot-deal') !== -1 || hay.indexOf('offer') !== -1)) {
                        result.flash = validUrl;
                    }
                    if (!result.track && (hay.indexOf('track') !== -1 || hay.indexOf('order-track') !== -1)) {
                        result.track = validUrl;
                    }
                    if (!result.cart && (validUrl.toLowerCase().indexOf('/cart') !== -1 || validUrl.toLowerCase().indexOf('/checkout') !== -1)) {
                        result.cart = validUrl;
                    }
                    if (!result.account && (validUrl.toLowerCase().indexOf('login') !== -1 || validUrl.toLowerCase().indexOf('account') !== -1 || validUrl.toLowerCase().indexOf('signin') !== -1 || validUrl.toLowerCase().indexOf('register') !== -1)) {
                        result.account = validUrl;
                    }
                }
                return JSON.stringify(result);
            } catch (e) {
                return '{}';
            }
        })();
    """.trimIndent()

    fun parseDiscoveredRoutes(rawJson: String?): DiscoveredStoreRoutes {
        if (rawJson.isNullOrBlank()) return DiscoveredStoreRoutes()
        val unquoted = rawJson.trim().let { raw ->
            if (raw.startsWith("\"") && raw.endsWith("\"") && raw.length >= 2) {
                runCatching { JSONObject("{\"v\":$raw}").optString("v") }.getOrDefault(raw)
            } else {
                raw
            }
        }
        return runCatching {
            val obj = JSONObject(unquoted)
            DiscoveredStoreRoutes(
                flashSalesUrl = normalizeDeepLink(obj.optString("flash").takeIf { it.isNotBlank() && it != "null" }),
                trackOrderUrl = normalizeDeepLink(obj.optString("track").takeIf { it.isNotBlank() && it != "null" }),
                cartUrl = normalizeDeepLink(obj.optString("cart").takeIf { it.isNotBlank() && it != "null" }),
                accountUrl = normalizeDeepLink(obj.optString("account").takeIf { it.isNotBlank() && it != "null" }),
            )
        }.getOrDefault(DiscoveredStoreRoutes())
    }

    fun buildSearchUrl(query: String): String {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return BASE_URL
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        return "$BASE_URL/?s=$encoded"
    }

    fun buildFindAndNavigateJs(keywords: List<String>, fallbackUrl: String): String {
        val encodedKeywords = keywords.joinToString(",") { JSONObject.quote(it.lowercase(Locale.ROOT)) }
        val encodedFallback = JSONObject.quote(fallbackUrl)
        return """
            (function() {
                try {
                    var keys = [$encodedKeywords];
                    var anchors = Array.prototype.slice.call(document.querySelectorAll('a[href]'));
                    for (var i = 0; i < anchors.length; i++) {
                        var a = anchors[i];
                        var rawHref = a.getAttribute('href');
                        if (!rawHref) continue;
                        var u = new URL(rawHref, window.location.href);
                        if (u.protocol !== 'https:') continue;
                        var h = u.hostname.toLowerCase();
                        if (h !== 'shikorr.com' && !h.endsWith('.shikorr.com')) continue;
                        var hay = (u.pathname + ' ' + u.search + ' ' + (a.textContent || '')).toLowerCase();
                        for (var k = 0; k < keys.length; k++) {
                            if (hay.indexOf(keys[k]) !== -1) {
                                window.location.href = u.toString();
                                return 'matched';
                            }
                        }
                    }
                } catch (e) {}
                window.location.href = $encodedFallback;
                return 'fallback';
            })();
        """.trimIndent()
    }

    fun isTrustedShikorrHost(host: String?): Boolean {
        val normalized = host?.lowercase(Locale.ROOT)?.trimEnd('.') ?: return false
        return normalized == PRIMARY_HOST || normalized.endsWith(".$PRIMARY_HOST")
    }

    fun isPaymentDomain(host: String?): Boolean {
        val normalized = host?.lowercase(Locale.ROOT)?.trimEnd('.') ?: return false
        return knownPaymentDomainSuffixes.any { suffix ->
            normalized == suffix || normalized.endsWith(".$suffix")
        }
    }

    fun isTrustedAuthDomain(host: String?): Boolean {
        val normalized = host?.lowercase(Locale.ROOT)?.trimEnd('.') ?: return false
        return trustedAuthDomainSuffixes.any { suffix ->
            normalized == suffix || normalized.endsWith(".$suffix")
        }
    }

    fun isPaymentOrCheckoutUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val parsed = parseUriSafe(url) ?: return false
        if (isPaymentDomain(parsed.host)) return true
        val lowerPath = (parsed.rawPath ?: "").lowercase(Locale.ROOT)
        return checkoutPathHints.any { hint -> lowerPath.contains(hint) }
    }

    fun normalizeDeepLink(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        val parsed = parseUriSafe(rawUrl) ?: return null
        val scheme = parsed.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "https" && scheme != "http") return null
        if (!isTrustedShikorrHost(parsed.host)) return null
        val authority = parsed.rawAuthority ?: return null
        val path = parsed.rawPath.orEmpty()
        val query = parsed.rawQuery?.let { "?$it" }.orEmpty()
        val fragment = parsed.rawFragment?.let { "#$it" }.orEmpty()
        return "https://$authority$path$query$fragment"
    }

    fun classifyUrl(rawUrl: String?, isInPaymentFlow: Boolean): UrlAction {
        if (rawUrl.isNullOrBlank()) return UrlAction.BlockInsecureHttp
        val trimmed = rawUrl.trim()
        val scheme = extractScheme(trimmed) ?: return UrlAction.BlockInsecureHttp

        if (scheme == "about" || scheme == "blob" || scheme == "data") {
            return UrlAction.LoadInWebView(trimmed)
        }

        if (scheme in externalAppSchemes) {
            return UrlAction.LaunchExternalApp(Uri.parse(trimmed))
        }

        val parsed = parseUriSafe(trimmed)
        val host = parsed?.host?.lowercase(Locale.ROOT)

        if (scheme == "http") {
            return if (isTrustedShikorrHost(host)) {
                val upgraded = normalizeDeepLink(trimmed) ?: "https://${trimmed.removePrefix("http://")}"
                UrlAction.UpgradeToHttps(upgraded)
            } else {
                UrlAction.BlockInsecureHttp
            }
        }

        if (scheme != "https") {
            return UrlAction.LaunchExternalApp(Uri.parse(trimmed))
        }

        if (parsed != null && isShareIntentUrl(host, parsed)) {
            val params = parseQueryParams(parsed.rawQuery)
            val sharedText = params["text"] ?: params["u"] ?: params["url"]
            return UrlAction.ShareViaNativeSheet(
                title = null,
                text = sharedText,
                url = params["url"] ?: params["u"],
            )
        }

        if (isTrustedShikorrHost(host) || isPaymentDomain(host) || isTrustedAuthDomain(host)) {
            return UrlAction.LoadInWebView(trimmed)
        }

        if (isInPaymentFlow) {
            return UrlAction.LoadInWebView(trimmed)
        }

        return UrlAction.OpenInExternalBrowser(Uri.parse(trimmed))
    }

    private fun parseUriSafe(rawUrl: String): URI? {
        val trimmed = rawUrl.trim()
        return runCatching { URI(trimmed) }.getOrNull()
            ?: runCatching { URI(trimmed.replace(" ", "%20")) }.getOrNull()
    }

    private fun extractScheme(url: String): String? {
        val colonIndex = url.indexOf(':')
        if (colonIndex <= 0) return null
        return url.substring(0, colonIndex).lowercase(Locale.ROOT).takeIf { scheme ->
            scheme.all { ch -> ch.isLetterOrDigit() || ch == '+' || ch == '-' || ch == '.' }
        }
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        return rawQuery.split('&').mapNotNull { pair ->
            val eq = pair.indexOf('=')
            if (eq <= 0) return@mapNotNull null
            val key = runCatching { java.net.URLDecoder.decode(pair.substring(0, eq), "UTF-8") }.getOrNull()
                ?: return@mapNotNull null
            val value = runCatching { java.net.URLDecoder.decode(pair.substring(eq + 1), "UTF-8") }.getOrNull()
                ?: ""
            key to value
        }.toMap()
    }

    private fun isShareIntentUrl(host: String?, uri: URI): Boolean {
        if (host == null) return false
        val path = (uri.rawPath ?: "").lowercase(Locale.ROOT)
        val params = parseQueryParams(uri.rawQuery)
        val hasPhoneRecipient = !params["phone"].isNullOrBlank() ||
            (host == "wa.me" && path.trim('/').any { it.isDigit() })
        if (hasPhoneRecipient) return false

        return ((host == "wa.me" || host == "api.whatsapp.com") &&
            (path.contains("send") || !params["text"].isNullOrBlank())) ||
            (host.endsWith("facebook.com") && path.contains("sharer")) ||
            (host == "t.me" && path.contains("share")) ||
            ((host == "twitter.com" || host == "x.com") && path.contains("/intent/tweet"))
    }
}

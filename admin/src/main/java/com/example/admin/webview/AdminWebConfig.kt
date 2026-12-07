package com.example.admin.webview

import android.net.Uri
import java.util.Locale

sealed interface AdminUrlAction {
    data class LoadInWebView(val url: String) : AdminUrlAction
    data class UpgradeToHttps(val httpsUrl: String) : AdminUrlAction
    data object BlockInsecureHttp : AdminUrlAction
    data class LaunchExternalApp(val uri: Uri) : AdminUrlAction
    data class OpenInExternalBrowser(val uri: Uri) : AdminUrlAction
}

object AdminWebConfig {
    const val DEFAULT_ADMIN_URL = "https://shikorr.com/admin/dashboard"
    const val PRIMARY_HOST = "shikorr.com"

    const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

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
        "intent",
    )

    private val trustedAuthDomains = setOf(
        "accounts.google.com",
    )

    fun isTrustedShikorrHost(host: String?): Boolean {
        val normalized = host?.lowercase(Locale.ROOT)?.trimEnd('.') ?: return false
        return normalized == PRIMARY_HOST || normalized.endsWith(".$PRIMARY_HOST")
    }

    fun isTrustedAuthDomain(host: String?): Boolean {
        val normalized = host?.lowercase(Locale.ROOT)?.trimEnd('.') ?: return false
        return trustedAuthDomains.any { suffix ->
            normalized == suffix || normalized.endsWith(".$suffix")
        }
    }

    fun normalizeTrustedAdminUrl(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        val trimmed = rawUrl.trim()
        val withScheme = if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val uri = runCatching { Uri.parse(withScheme) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "https" && scheme != "http") return null
        if (!isTrustedShikorrHost(uri.host)) return null
        return uri.buildUpon().scheme("https").build().toString()
    }

    fun classifyUrl(rawUrl: String?): AdminUrlAction {
        if (rawUrl.isNullOrBlank()) return AdminUrlAction.BlockInsecureHttp
        val uri = runCatching { Uri.parse(rawUrl.trim()) }.getOrNull() ?: return AdminUrlAction.BlockInsecureHttp
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return AdminUrlAction.BlockInsecureHttp

        if (scheme == "about" || scheme == "blob" || scheme == "data") {
            return AdminUrlAction.LoadInWebView(rawUrl)
        }

        if (scheme in externalAppSchemes) {
            return AdminUrlAction.LaunchExternalApp(uri)
        }

        if (scheme == "http") {
            return if (isTrustedShikorrHost(uri.host)) {
                val upgraded = uri.buildUpon().scheme("https").build().toString()
                AdminUrlAction.UpgradeToHttps(upgraded)
            } else {
                AdminUrlAction.BlockInsecureHttp
            }
        }

        if (scheme != "https") {
            return AdminUrlAction.LaunchExternalApp(uri)
        }

        val host = uri.host?.lowercase(Locale.ROOT)
        if (isTrustedShikorrHost(host) || isTrustedAuthDomain(host)) {
            return AdminUrlAction.LoadInWebView(rawUrl)
        }

        return AdminUrlAction.OpenInExternalBrowser(uri)
    }
}

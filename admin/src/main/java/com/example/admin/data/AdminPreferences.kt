package com.example.admin.data

import android.content.Context
import com.example.admin.webview.AdminWebConfig

class AdminPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getAdminBaseUrl(): String {
        val saved = prefs.getString(KEY_ADMIN_BASE_URL, null)
        return AdminWebConfig.normalizeTrustedAdminUrl(saved) ?: AdminWebConfig.DEFAULT_ADMIN_URL
    }

    fun setAdminBaseUrl(url: String) {
        val normalized = AdminWebConfig.normalizeTrustedAdminUrl(url) ?: return
        prefs.edit().putString(KEY_ADMIN_BASE_URL, normalized).apply()
    }

    fun getApiBaseUrl(): String {
        val saved = prefs.getString(KEY_API_BASE_URL, null)
        return AdminWebConfig.normalizeTrustedAdminUrl(saved)?.trimEnd('/') ?: DEFAULT_API_BASE_URL
    }

    fun setApiBaseUrl(url: String) {
        val normalized = AdminWebConfig.normalizeTrustedAdminUrl(url)?.trimEnd('/') ?: return
        prefs.edit().putString(KEY_API_BASE_URL, normalized).apply()
    }

    fun getApiBearerToken(): String {
        return prefs.getString(KEY_API_BEARER_TOKEN, "").orEmpty()
    }

    fun setApiBearerToken(token: String) {
        prefs.edit().putString(KEY_API_BEARER_TOKEN, token.trim()).apply()
    }

    fun isDemoMode(): Boolean = prefs.getBoolean(KEY_DEMO_MODE, true)

    fun setDemoMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DEMO_MODE, enabled).apply()
    }

    fun getOrdersUrl(): String? {
        return AdminWebConfig.normalizeTrustedAdminUrl(prefs.getString(KEY_ORDERS_URL, null))
    }

    fun setOrdersUrl(url: String) {
        val normalized = AdminWebConfig.normalizeTrustedAdminUrl(url) ?: return
        prefs.edit().putString(KEY_ORDERS_URL, normalized).apply()
    }

    fun getUploadUrl(): String? {
        return AdminWebConfig.normalizeTrustedAdminUrl(prefs.getString(KEY_UPLOAD_URL, null))
    }

    fun setUploadUrl(url: String) {
        val normalized = AdminWebConfig.normalizeTrustedAdminUrl(url) ?: return
        prefs.edit().putString(KEY_UPLOAD_URL, normalized).apply()
    }

    fun getNotificationsUrl(): String? {
        return AdminWebConfig.normalizeTrustedAdminUrl(prefs.getString(KEY_NOTIFICATIONS_URL, null))
    }

    fun setNotificationsUrl(url: String) {
        val normalized = AdminWebConfig.normalizeTrustedAdminUrl(url) ?: return
        prefs.edit().putString(KEY_NOTIFICATIONS_URL, normalized).apply()
    }

    fun isDesktopMode(): Boolean = prefs.getBoolean(KEY_DESKTOP_MODE, false)

    fun setDesktopMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DESKTOP_MODE, enabled).apply()
    }

    fun getTextZoomPercent(): Int {
        val saved = prefs.getInt(KEY_TEXT_ZOOM, 110)
        return saved.coerceIn(100, 140)
    }

    fun setTextZoomPercent(percent: Int) {
        prefs.edit().putInt(KEY_TEXT_ZOOM, percent.coerceIn(100, 140)).apply()
    }

    companion object {
        const val DEFAULT_API_BASE_URL = "https://shikorr.com/api/admin/v1"
        private const val PREFS_NAME = "shikorr_admin_prefs"
        private const val KEY_ADMIN_BASE_URL = "admin_base_url"
        private const val KEY_API_BASE_URL = "api_base_url"
        private const val KEY_API_BEARER_TOKEN = "api_bearer_token"
        private const val KEY_DEMO_MODE = "demo_mode"
        private const val KEY_ORDERS_URL = "orders_url"
        private const val KEY_UPLOAD_URL = "upload_url"
        private const val KEY_NOTIFICATIONS_URL = "notifications_url"
        private const val KEY_DESKTOP_MODE = "desktop_mode"
        private const val KEY_TEXT_ZOOM = "text_zoom"
    }
}

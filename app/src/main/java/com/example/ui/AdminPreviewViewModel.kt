package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.connectivity.NetworkMonitor
import com.example.webview.ShikorrConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PreviewAdminFailure {
    NONE,
    OFFLINE,
    PAGE_ERROR,
    SSL_ERROR,
    RENDERER_CRASHED,
}

enum class PreviewAdminTab {
    DASHBOARD,
    ORDERS,
    UPLOAD,
    ALERTS,
    TOOLS,
}

data class AdminPreviewUiState(
    val adminBaseUrl: String,
    val ordersUrl: String?,
    val uploadUrl: String?,
    val notificationsUrl: String?,
    val currentUrl: String,
    val initialUrl: String,
    val pageTitle: String = "",
    val activeTab: PreviewAdminTab = PreviewAdminTab.DASHBOARD,
    val progress: Int = 0,
    val isLoading: Boolean = true,
    val isOnline: Boolean = true,
    val failureType: PreviewAdminFailure = PreviewAdminFailure.NONE,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
    val textZoomPercent: Int = 110,
    val showSystemSplash: Boolean = true,
    val showBrandOverlay: Boolean = true,
    val webViewGeneration: Int = 0,
    val rendererCrashCount: Int = 0,
    val useSoftwareLayerFallback: Boolean = false,
    val isRendererRecoveryPending: Boolean = false,
)

sealed interface AdminPreviewEvent {
    data class ShowMessage(val message: String) : AdminPreviewEvent
    data class NavigateToUrl(val url: String) : AdminPreviewEvent
    data object ReloadCurrentPage : AdminPreviewEvent
}

class AdminPreviewViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val networkMonitor = NetworkMonitor(application)

    private val initialBaseUrl = ShikorrConfig.normalizeDeepLink(
        prefs.getString(KEY_ADMIN_BASE_URL, DEFAULT_ADMIN_URL),
    ) ?: DEFAULT_ADMIN_URL

    private val _uiState = MutableStateFlow(
        AdminPreviewUiState(
            adminBaseUrl = initialBaseUrl,
            ordersUrl = ShikorrConfig.normalizeDeepLink(prefs.getString(KEY_ORDERS_URL, null)),
            uploadUrl = ShikorrConfig.normalizeDeepLink(prefs.getString(KEY_UPLOAD_URL, null)),
            notificationsUrl = ShikorrConfig.normalizeDeepLink(prefs.getString(KEY_ALERTS_URL, null)),
            currentUrl = initialBaseUrl,
            initialUrl = initialBaseUrl,
            isOnline = networkMonitor.isOnline.value,
            failureType = if (networkMonitor.isOnline.value) PreviewAdminFailure.NONE else PreviewAdminFailure.OFFLINE,
            isDesktopMode = prefs.getBoolean(KEY_DESKTOP_MODE, false),
            textZoomPercent = prefs.getInt(KEY_TEXT_ZOOM, 110).coerceIn(100, 140),
        ),
    )
    val uiState: StateFlow<AdminPreviewUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AdminPreviewEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<AdminPreviewEvent> = _events.asSharedFlow()

    var webViewSavedState: Bundle? = null

    init {
        networkMonitor.start()

        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                val wasOffline = !_uiState.value.isOnline
                val wasFailureOffline = _uiState.value.failureType == PreviewAdminFailure.OFFLINE
                _uiState.update { state ->
                    state.copy(
                        isOnline = online,
                        failureType = when {
                            !online && state.failureType == PreviewAdminFailure.NONE && state.isLoading ->
                                PreviewAdminFailure.OFFLINE
                            online && state.failureType == PreviewAdminFailure.OFFLINE ->
                                PreviewAdminFailure.NONE
                            else -> state.failureType
                        },
                    )
                }
                if (online && (wasOffline || wasFailureOffline)) {
                    _events.tryEmit(AdminPreviewEvent.ReloadCurrentPage)
                }
            }
        }

        viewModelScope.launch {
            delay(250L)
            _uiState.update { it.copy(showSystemSplash = false) }
            delay(1400L)
            _uiState.update { it.copy(showBrandOverlay = false) }
        }
    }

    fun applyDeepLinkUrl(url: String?) {
        val normalized = ShikorrConfig.normalizeDeepLink(url) ?: return
        val hadLoadedBefore = !_uiState.value.showBrandOverlay
        _uiState.update {
            it.copy(
                initialUrl = normalized,
                currentUrl = normalized,
                failureType = if (it.isOnline) PreviewAdminFailure.NONE else PreviewAdminFailure.OFFLINE,
            )
        }
        if (hadLoadedBefore) {
            _events.tryEmit(AdminPreviewEvent.NavigateToUrl(normalized))
        }
    }

    fun updateAdminBaseUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        val withScheme = if (trimmed.startsWith("https://", true) || trimmed.startsWith("http://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val normalized = ShikorrConfig.normalizeDeepLink(withScheme) ?: return false
        prefs.edit().putString(KEY_ADMIN_BASE_URL, normalized).apply()
        _uiState.update {
            it.copy(
                adminBaseUrl = normalized,
                currentUrl = normalized,
                activeTab = PreviewAdminTab.DASHBOARD,
                failureType = if (it.isOnline) PreviewAdminFailure.NONE else PreviewAdminFailure.OFFLINE,
            )
        }
        _events.tryEmit(AdminPreviewEvent.NavigateToUrl(normalized))
        return true
    }

    fun pinCurrentUrlToTab(tab: PreviewAdminTab): Boolean {
        val normalized = ShikorrConfig.normalizeDeepLink(_uiState.value.currentUrl) ?: return false
        when (tab) {
            PreviewAdminTab.ORDERS -> {
                prefs.edit().putString(KEY_ORDERS_URL, normalized).apply()
                _uiState.update { it.copy(ordersUrl = normalized, activeTab = PreviewAdminTab.ORDERS) }
            }
            PreviewAdminTab.UPLOAD -> {
                prefs.edit().putString(KEY_UPLOAD_URL, normalized).apply()
                _uiState.update { it.copy(uploadUrl = normalized, activeTab = PreviewAdminTab.UPLOAD) }
            }
            PreviewAdminTab.ALERTS -> {
                prefs.edit().putString(KEY_ALERTS_URL, normalized).apply()
                _uiState.update { it.copy(notificationsUrl = normalized, activeTab = PreviewAdminTab.ALERTS) }
            }
            PreviewAdminTab.DASHBOARD -> {
                prefs.edit().putString(KEY_ADMIN_BASE_URL, normalized).apply()
                _uiState.update { it.copy(adminBaseUrl = normalized, activeTab = PreviewAdminTab.DASHBOARD) }
            }
            PreviewAdminTab.TOOLS -> return false
        }
        return true
    }

    fun openTabUrl(tab: PreviewAdminTab, url: String) {
        val normalized = ShikorrConfig.normalizeDeepLink(url) ?: return
        _uiState.update {
            it.copy(
                activeTab = tab,
                currentUrl = normalized,
                failureType = if (it.isOnline) PreviewAdminFailure.NONE else PreviewAdminFailure.OFFLINE,
            )
        }
        _events.tryEmit(AdminPreviewEvent.NavigateToUrl(normalized))
    }

    fun setActiveTab(tab: PreviewAdminTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleDesktopMode() {
        val next = !_uiState.value.isDesktopMode
        prefs.edit().putBoolean(KEY_DESKTOP_MODE, next).apply()
        _uiState.update { it.copy(isDesktopMode = next, isLoading = true) }
        _events.tryEmit(AdminPreviewEvent.ReloadCurrentPage)
    }

    fun cycleTextZoom() {
        val current = _uiState.value.textZoomPercent
        val next = when {
            current < 110 -> 110
            current < 125 -> 125
            current < 140 -> 140
            else -> 100
        }
        prefs.edit().putInt(KEY_TEXT_ZOOM, next).apply()
        _uiState.update { it.copy(textZoomPercent = next) }
    }

    fun onProgressChanged(newProgress: Int) {
        _uiState.update { state ->
            state.copy(
                progress = newProgress,
                isLoading = newProgress < 100,
                showBrandOverlay = if (newProgress >= 65) false else state.showBrandOverlay,
                showSystemSplash = if (newProgress >= 25) false else state.showSystemSplash,
            )
        }
    }

    fun onPageStarted(url: String?) {
        val safeUrl = url ?: _uiState.value.currentUrl
        _uiState.update {
            it.copy(
                currentUrl = safeUrl,
                isLoading = true,
                failureType = if (it.isOnline) PreviewAdminFailure.NONE else PreviewAdminFailure.OFFLINE,
            )
        }
    }

    fun onPageCommitVisible() {
        _uiState.update { it.copy(showSystemSplash = false, showBrandOverlay = false) }
    }

    fun onPageFinished(
        url: String?,
        title: String?,
        canGoBack: Boolean,
        canGoForward: Boolean,
    ) {
        val safeUrl = url ?: _uiState.value.currentUrl
        val inferredTab = when {
            safeUrl == _uiState.value.ordersUrl -> PreviewAdminTab.ORDERS
            safeUrl == _uiState.value.uploadUrl -> PreviewAdminTab.UPLOAD
            safeUrl == _uiState.value.notificationsUrl -> PreviewAdminTab.ALERTS
            safeUrl == _uiState.value.adminBaseUrl -> PreviewAdminTab.DASHBOARD
            else -> _uiState.value.activeTab
        }
        _uiState.update {
            it.copy(
                currentUrl = safeUrl,
                pageTitle = title.orEmpty(),
                activeTab = inferredTab,
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                showSystemSplash = false,
                showBrandOverlay = false,
                rendererCrashCount = 0,
            )
        }
    }

    fun updateNavigationHistory(canGoBack: Boolean, canGoForward: Boolean) {
        _uiState.update { it.copy(canGoBack = canGoBack, canGoForward = canGoForward) }
    }

    fun onMainFrameError() {
        val online = networkMonitor.checkNow()
        _uiState.update {
            it.copy(
                isOnline = online,
                isLoading = false,
                showSystemSplash = false,
                showBrandOverlay = false,
                failureType = if (online) PreviewAdminFailure.PAGE_ERROR else PreviewAdminFailure.OFFLINE,
            )
        }
    }

    fun onSslCertificateError() {
        _uiState.update {
            it.copy(
                isLoading = false,
                showSystemSplash = false,
                showBrandOverlay = false,
                failureType = PreviewAdminFailure.SSL_ERROR,
            )
        }
    }

    fun onRendererProcessGone(didCrash: Boolean, isForegroundResumed: Boolean) {
        val nextCount = _uiState.value.rendererCrashCount + 1
        if (nextCount > 1) {
            _uiState.update {
                it.copy(
                    rendererCrashCount = nextCount,
                    isLoading = false,
                    showSystemSplash = false,
                    showBrandOverlay = false,
                    isRendererRecoveryPending = false,
                    failureType = PreviewAdminFailure.RENDERER_CRASHED,
                )
            }
            return
        }
        if (!isForegroundResumed) {
            _uiState.update {
                it.copy(
                    rendererCrashCount = nextCount,
                    isLoading = false,
                    useSoftwareLayerFallback = it.useSoftwareLayerFallback || didCrash,
                    isRendererRecoveryPending = true,
                )
            }
            return
        }
        viewModelScope.launch {
            delay(350L)
            _uiState.update {
                it.copy(
                    rendererCrashCount = nextCount,
                    webViewGeneration = it.webViewGeneration + 1,
                    useSoftwareLayerFallback = it.useSoftwareLayerFallback || didCrash,
                    isRendererRecoveryPending = false,
                    failureType = PreviewAdminFailure.NONE,
                    isLoading = true,
                )
            }
        }
    }

    fun onActivityResumed() {
        if (_uiState.value.isRendererRecoveryPending) {
            _uiState.update {
                it.copy(
                    webViewGeneration = it.webViewGeneration + 1,
                    isRendererRecoveryPending = false,
                    failureType = PreviewAdminFailure.NONE,
                    isLoading = true,
                )
            }
        }
    }

    fun retry() {
        val online = networkMonitor.checkNow()
        if (!online) {
            _uiState.update { it.copy(isOnline = false, failureType = PreviewAdminFailure.OFFLINE) }
            return
        }
        val wasRendererCrash = _uiState.value.failureType == PreviewAdminFailure.RENDERER_CRASHED
        _uiState.update {
            it.copy(
                isOnline = true,
                failureType = PreviewAdminFailure.NONE,
                isLoading = true,
                isRendererRecoveryPending = false,
                rendererCrashCount = if (wasRendererCrash) 0 else it.rendererCrashCount,
                webViewGeneration = if (wasRendererCrash) it.webViewGeneration + 1 else it.webViewGeneration,
            )
        }
        if (!wasRendererCrash) {
            _events.tryEmit(AdminPreviewEvent.ReloadCurrentPage)
        }
    }

    fun navigateDashboard() {
        val online = networkMonitor.checkNow()
        val wasRendererCrash = _uiState.value.failureType == PreviewAdminFailure.RENDERER_CRASHED
        val target = _uiState.value.adminBaseUrl
        _uiState.update {
            it.copy(
                isOnline = online,
                activeTab = PreviewAdminTab.DASHBOARD,
                currentUrl = target,
                initialUrl = target,
                failureType = if (online) PreviewAdminFailure.NONE else PreviewAdminFailure.OFFLINE,
                isRendererRecoveryPending = false,
                rendererCrashCount = 0,
                webViewGeneration = if (wasRendererCrash) it.webViewGeneration + 1 else it.webViewGeneration,
            )
        }
        if (online && !wasRendererCrash) {
            _events.tryEmit(AdminPreviewEvent.NavigateToUrl(target))
        }
    }

    fun postMessage(message: String) {
        _events.tryEmit(AdminPreviewEvent.ShowMessage(message))
    }

    override fun onCleared() {
        networkMonitor.stop()
        super.onCleared()
    }

    companion object {
        const val DEFAULT_ADMIN_URL = "https://shikorr.com/admin/dashboard"
        const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
        private const val PREFS_NAME = "shikorr_admin_preview_prefs"
        private const val KEY_ADMIN_BASE_URL = "admin_base_url"
        private const val KEY_ORDERS_URL = "orders_url"
        private const val KEY_UPLOAD_URL = "upload_url"
        private const val KEY_ALERTS_URL = "alerts_url"
        private const val KEY_DESKTOP_MODE = "desktop_mode"
        private const val KEY_TEXT_ZOOM = "text_zoom"
    }
}

package com.example.admin.ui

import android.app.Application
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.admin.connectivity.AdminNetworkMonitor
import com.example.admin.data.AdminPreferences
import com.example.admin.notifications.AdminNotificationManager
import com.example.admin.webview.AdminWebConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AdminLoadFailure {
    NONE,
    OFFLINE,
    PAGE_ERROR,
    SSL_ERROR,
    RENDERER_CRASHED,
}

enum class AdminTab {
    DASHBOARD,
    ORDERS,
    UPLOAD,
    ALERTS,
    TOOLS,
}

data class AdminUiState(
    val adminBaseUrl: String,
    val ordersUrl: String?,
    val uploadUrl: String?,
    val notificationsUrl: String?,
    val currentUrl: String,
    val initialUrl: String,
    val pageTitle: String = "",
    val activeTab: AdminTab = AdminTab.DASHBOARD,
    val progress: Int = 0,
    val isLoading: Boolean = true,
    val isOnline: Boolean = true,
    val failureType: AdminLoadFailure = AdminLoadFailure.NONE,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
    val textZoomPercent: Int = 110,
    val hasNotificationPermission: Boolean = false,
    val showSystemSplash: Boolean = true,
    val showBrandOverlay: Boolean = true,
    val webViewGeneration: Int = 0,
    val rendererCrashCount: Int = 0,
    val useSoftwareLayerFallback: Boolean = false,
    val isRendererRecoveryPending: Boolean = false,
)

sealed interface AdminUiEvent {
    data class ShowMessage(val message: String) : AdminUiEvent
    data class NavigateToUrl(val url: String) : AdminUiEvent
    data object ReloadCurrentPage : AdminUiEvent
}

class AdminViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AdminPreferences(application)
    private val networkMonitor = AdminNetworkMonitor(application)

    private val initialBaseUrl = prefs.getAdminBaseUrl()

    private val _uiState = MutableStateFlow(
        AdminUiState(
            adminBaseUrl = initialBaseUrl,
            ordersUrl = prefs.getOrdersUrl(),
            uploadUrl = prefs.getUploadUrl(),
            notificationsUrl = prefs.getNotificationsUrl(),
            currentUrl = initialBaseUrl,
            initialUrl = initialBaseUrl,
            isOnline = networkMonitor.isOnline.value,
            failureType = if (networkMonitor.isOnline.value) AdminLoadFailure.NONE else AdminLoadFailure.OFFLINE,
            isDesktopMode = prefs.isDesktopMode(),
            textZoomPercent = prefs.getTextZoomPercent(),
            hasNotificationPermission = AdminNotificationManager.hasNotificationPermission(application),
        ),
    )
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AdminUiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<AdminUiEvent> = _events.asSharedFlow()

    var webViewSavedState: Bundle? = null

    init {
        networkMonitor.start()

        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                val wasOffline = !_uiState.value.isOnline
                val wasFailureOffline = _uiState.value.failureType == AdminLoadFailure.OFFLINE
                _uiState.update { state ->
                    state.copy(
                        isOnline = online,
                        failureType = when {
                            !online && state.failureType == AdminLoadFailure.NONE && state.isLoading ->
                                AdminLoadFailure.OFFLINE
                            online && state.failureType == AdminLoadFailure.OFFLINE ->
                                AdminLoadFailure.NONE
                            else -> state.failureType
                        },
                    )
                }
                if (online && (wasOffline || wasFailureOffline)) {
                    _events.tryEmit(AdminUiEvent.ReloadCurrentPage)
                }
            }
        }

        viewModelScope.launch {
            delay(250L)
            _uiState.update { it.copy(showSystemSplash = false) }
            delay(1750L)
            _uiState.update { it.copy(showBrandOverlay = false) }
        }
    }

    fun applyDeepLinkUrl(url: String?) {
        val normalized = AdminWebConfig.normalizeTrustedAdminUrl(url) ?: return
        val hadLoadedBefore = !_uiState.value.showBrandOverlay
        _uiState.update {
            it.copy(
                initialUrl = normalized,
                currentUrl = normalized,
                failureType = if (it.isOnline) AdminLoadFailure.NONE else AdminLoadFailure.OFFLINE,
            )
        }
        if (hadLoadedBefore) {
            _events.tryEmit(AdminUiEvent.NavigateToUrl(normalized))
        }
    }

    fun refreshNotificationPermission() {
        val granted = AdminNotificationManager.hasNotificationPermission(getApplication())
        _uiState.update { it.copy(hasNotificationPermission = granted) }
    }

    fun updateAdminBaseUrl(rawUrl: String): Boolean {
        val normalized = AdminWebConfig.normalizeTrustedAdminUrl(rawUrl) ?: return false
        prefs.setAdminBaseUrl(normalized)
        _uiState.update {
            it.copy(
                adminBaseUrl = normalized,
                currentUrl = normalized,
                activeTab = AdminTab.DASHBOARD,
                failureType = if (it.isOnline) AdminLoadFailure.NONE else AdminLoadFailure.OFFLINE,
            )
        }
        _events.tryEmit(AdminUiEvent.NavigateToUrl(normalized))
        return true
    }

    fun pinCurrentUrlToTab(tab: AdminTab): Boolean {
        val normalized = AdminWebConfig.normalizeTrustedAdminUrl(_uiState.value.currentUrl) ?: return false
        when (tab) {
            AdminTab.ORDERS -> {
                prefs.setOrdersUrl(normalized)
                _uiState.update { it.copy(ordersUrl = normalized, activeTab = AdminTab.ORDERS) }
            }
            AdminTab.UPLOAD -> {
                prefs.setUploadUrl(normalized)
                _uiState.update { it.copy(uploadUrl = normalized, activeTab = AdminTab.UPLOAD) }
            }
            AdminTab.ALERTS -> {
                prefs.setNotificationsUrl(normalized)
                _uiState.update { it.copy(notificationsUrl = normalized, activeTab = AdminTab.ALERTS) }
            }
            AdminTab.DASHBOARD -> {
                prefs.setAdminBaseUrl(normalized)
                _uiState.update { it.copy(adminBaseUrl = normalized, activeTab = AdminTab.DASHBOARD) }
            }
            AdminTab.TOOLS -> return false
        }
        return true
    }

    fun openTabUrl(tab: AdminTab, url: String) {
        val normalized = AdminWebConfig.normalizeTrustedAdminUrl(url) ?: return
        _uiState.update {
            it.copy(
                activeTab = tab,
                currentUrl = normalized,
                failureType = if (it.isOnline) AdminLoadFailure.NONE else AdminLoadFailure.OFFLINE,
            )
        }
        _events.tryEmit(AdminUiEvent.NavigateToUrl(normalized))
    }

    fun setActiveTab(tab: AdminTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleDesktopMode() {
        val next = !_uiState.value.isDesktopMode
        prefs.setDesktopMode(next)
        _uiState.update { it.copy(isDesktopMode = next, isLoading = true) }
        _events.tryEmit(AdminUiEvent.ReloadCurrentPage)
    }

    fun cycleTextZoom() {
        val current = _uiState.value.textZoomPercent
        val next = when {
            current < 110 -> 110
            current < 125 -> 125
            current < 140 -> 140
            else -> 100
        }
        prefs.setTextZoomPercent(next)
        _uiState.update { it.copy(textZoomPercent = next) }
    }

    fun onProgressChanged(newProgress: Int) {
        _uiState.update { state ->
            val dismissOverlay = newProgress >= 65
            state.copy(
                progress = newProgress,
                isLoading = newProgress < 100,
                showBrandOverlay = if (dismissOverlay) false else state.showBrandOverlay,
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
                failureType = if (it.isOnline) AdminLoadFailure.NONE else AdminLoadFailure.OFFLINE,
            )
        }
    }

    fun onPageCommitVisible() {
        _uiState.update {
            it.copy(
                showSystemSplash = false,
                showBrandOverlay = false,
            )
        }
    }

    fun onPageFinished(
        url: String?,
        title: String?,
        canGoBack: Boolean,
        canGoForward: Boolean,
    ) {
        val safeUrl = url ?: _uiState.value.currentUrl
        val inferredTab = when {
            safeUrl == _uiState.value.ordersUrl -> AdminTab.ORDERS
            safeUrl == _uiState.value.uploadUrl -> AdminTab.UPLOAD
            safeUrl == _uiState.value.notificationsUrl -> AdminTab.ALERTS
            safeUrl == _uiState.value.adminBaseUrl -> AdminTab.DASHBOARD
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
                failureType = if (online) AdminLoadFailure.PAGE_ERROR else AdminLoadFailure.OFFLINE,
            )
        }
    }

    fun onSslCertificateError() {
        _uiState.update {
            it.copy(
                isLoading = false,
                showSystemSplash = false,
                showBrandOverlay = false,
                failureType = AdminLoadFailure.SSL_ERROR,
            )
        }
    }

    fun onRendererProcessGone(didCrash: Boolean, isForegroundResumed: Boolean) {
        val nextCount = _uiState.value.rendererCrashCount + 1
        if (nextCount > MAX_AUTO_RENDERER_RECOVERIES) {
            _uiState.update {
                it.copy(
                    rendererCrashCount = nextCount,
                    isLoading = false,
                    showSystemSplash = false,
                    showBrandOverlay = false,
                    isRendererRecoveryPending = false,
                    failureType = AdminLoadFailure.RENDERER_CRASHED,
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
                    failureType = AdminLoadFailure.NONE,
                    isLoading = true,
                )
            }
        }
    }

    fun onActivityResumed() {
        refreshNotificationPermission()
        if (_uiState.value.isRendererRecoveryPending) {
            _uiState.update {
                it.copy(
                    webViewGeneration = it.webViewGeneration + 1,
                    isRendererRecoveryPending = false,
                    failureType = AdminLoadFailure.NONE,
                    isLoading = true,
                )
            }
        }
    }

    fun retry() {
        val online = networkMonitor.checkNow()
        if (!online) {
            _uiState.update {
                it.copy(
                    isOnline = false,
                    failureType = AdminLoadFailure.OFFLINE,
                )
            }
            return
        }
        val wasRendererCrash = _uiState.value.failureType == AdminLoadFailure.RENDERER_CRASHED
        _uiState.update {
            it.copy(
                isOnline = true,
                failureType = AdminLoadFailure.NONE,
                isLoading = true,
                isRendererRecoveryPending = false,
                rendererCrashCount = if (wasRendererCrash) 0 else it.rendererCrashCount,
                webViewGeneration = if (wasRendererCrash) it.webViewGeneration + 1 else it.webViewGeneration,
            )
        }
        if (!wasRendererCrash) {
            _events.tryEmit(AdminUiEvent.ReloadCurrentPage)
        }
    }

    fun navigateDashboard() {
        val online = networkMonitor.checkNow()
        val wasRendererCrash = _uiState.value.failureType == AdminLoadFailure.RENDERER_CRASHED
        val target = _uiState.value.adminBaseUrl
        _uiState.update {
            it.copy(
                isOnline = online,
                activeTab = AdminTab.DASHBOARD,
                currentUrl = target,
                initialUrl = target,
                failureType = if (online) AdminLoadFailure.NONE else AdminLoadFailure.OFFLINE,
                isRendererRecoveryPending = false,
                rendererCrashCount = 0,
                webViewGeneration = if (wasRendererCrash) it.webViewGeneration + 1 else it.webViewGeneration,
            )
        }
        if (online && !wasRendererCrash) {
            _events.tryEmit(AdminUiEvent.NavigateToUrl(target))
        }
    }

    fun postMessage(message: String) {
        _events.tryEmit(AdminUiEvent.ShowMessage(message))
    }

    override fun onCleared() {
        networkMonitor.stop()
        super.onCleared()
    }

    companion object {
        private const val MAX_AUTO_RENDERER_RECOVERIES = 1
    }
}

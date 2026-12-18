package com.example.ui

import android.app.Application
import android.net.Uri
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.connectivity.NetworkMonitor
import com.example.data.StorePreferences
import com.example.ui.theme.AppThemeMode
import com.example.webview.DiscoveredStoreRoutes
import com.example.webview.ShikorrConfig
import com.example.webview.StoreCategory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LoadFailureType {
    NONE,
    OFFLINE,
    PAGE_ERROR,
    SSL_ERROR,
    RENDERER_CRASHED,
}

enum class StoreNavTab {
    HOME,
    CATEGORIES,
    FLASH_SALES,
    TRACK_ORDER,
    CART_ACCOUNT,
}

data class ShikorrUiState(
    val currentUrl: String = ShikorrConfig.BASE_URL,
    val initialUrl: String = ShikorrConfig.BASE_URL,
    val progress: Int = 0,
    val isLoading: Boolean = true,
    val isOnline: Boolean = true,
    val failureType: LoadFailureType = LoadFailureType.NONE,
    val canGoBack: Boolean = false,
    val isInPaymentFlow: Boolean = false,
    val showSystemSplash: Boolean = true,
    val showBrandOverlay: Boolean = true,
    val webViewGeneration: Int = 0,
    val rendererCrashCount: Int = 0,
    val useSoftwareLayerFallback: Boolean = false,
    val isRendererRecoveryPending: Boolean = false,
    val activeTab: StoreNavTab = StoreNavTab.HOME,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val discoveredRoutes: DiscoveredStoreRoutes = DiscoveredStoreRoutes(),
)

sealed interface ShikorrUiEvent {
    data class ShowMessage(val message: String) : ShikorrUiEvent
    data class NavigateToUrl(val url: String) : ShikorrUiEvent
    data class EvaluateNavigationScript(val script: String) : ShikorrUiEvent
    data object ReloadCurrentPage : ShikorrUiEvent
    data object ClearWebViewCache : ShikorrUiEvent
}

class ShikorrViewModel(application: Application) : AndroidViewModel(application) {

    private val networkMonitor = NetworkMonitor(application)
    private val preferences = StorePreferences(application)

    private val _uiState = MutableStateFlow(
        ShikorrUiState(
            isOnline = networkMonitor.isOnline.value,
            failureType = if (networkMonitor.isOnline.value) LoadFailureType.NONE else LoadFailureType.OFFLINE,
            themeMode = preferences.getThemeMode(),
        ),
    )
    val uiState: StateFlow<ShikorrUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ShikorrUiEvent>(extraBufferCapacity = 12)
    val events: SharedFlow<ShikorrUiEvent> = _events.asSharedFlow()

    var webViewSavedState: Bundle? = null

    init {
        networkMonitor.start()

        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                val previousOffline = !_uiState.value.isOnline
                val wasFailureOffline = _uiState.value.failureType == LoadFailureType.OFFLINE
                _uiState.update { state ->
                    state.copy(
                        isOnline = online,
                        failureType = when {
                            !online && state.failureType == LoadFailureType.NONE && state.isLoading ->
                                LoadFailureType.OFFLINE
                            online && state.failureType == LoadFailureType.OFFLINE ->
                                LoadFailureType.NONE
                            else -> state.failureType
                        },
                    )
                }
                if (online && (previousOffline || wasFailureOffline)) {
                    _events.tryEmit(ShikorrUiEvent.ReloadCurrentPage)
                }
            }
        }

        viewModelScope.launch {
            delay(250L)
            _uiState.update { it.copy(showSystemSplash = false) }
            delay(2000L)
            _uiState.update { it.copy(showBrandOverlay = false) }
        }
    }

    fun applyInitialOrDeepLinkUrl(url: String?) {
        val normalized = ShikorrConfig.normalizeDeepLink(url) ?: return
        val hadLoadedBefore = !_uiState.value.showBrandOverlay
        _uiState.update {
            it.copy(
                initialUrl = normalized,
                currentUrl = normalized,
                failureType = if (it.isOnline) LoadFailureType.NONE else LoadFailureType.OFFLINE,
            )
        }
        if (hadLoadedBefore) {
            _events.tryEmit(ShikorrUiEvent.NavigateToUrl(normalized))
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        preferences.setThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun clearCache() {
        _events.tryEmit(ShikorrUiEvent.ClearWebViewCache)
        _events.tryEmit(
            ShikorrUiEvent.ShowMessage(getApplication<Application>().getString(R.string.cache_cleared_message)),
        )
    }

    fun reloadPage() {
        val online = networkMonitor.checkNow()
        if (!online) {
            _uiState.update { it.copy(isOnline = false, failureType = LoadFailureType.OFFLINE) }
            return
        }
        _uiState.update { it.copy(isOnline = true, failureType = LoadFailureType.NONE, isLoading = true) }
        _events.tryEmit(ShikorrUiEvent.ReloadCurrentPage)
    }

    fun openFlashSales() {
        _uiState.update { it.copy(activeTab = StoreNavTab.FLASH_SALES) }
        val discovered = _uiState.value.discoveredRoutes.flashSalesUrl
        if (discovered != null) {
            navigateToStoreUrl(discovered)
        } else {
            val js = ShikorrConfig.buildFindAndNavigateJs(
                keywords = listOf("flash", "hot-deal", "offer", "discount", "sale"),
                fallbackUrl = ShikorrConfig.buildSearchUrl("Flash Sale"),
            )
            _events.tryEmit(ShikorrUiEvent.EvaluateNavigationScript(js))
        }
    }

    fun openTrackOrder() {
        _uiState.update { it.copy(activeTab = StoreNavTab.TRACK_ORDER) }
        val discovered = _uiState.value.discoveredRoutes.trackOrderUrl
        if (discovered != null) {
            navigateToStoreUrl(discovered)
        } else {
            val js = ShikorrConfig.buildFindAndNavigateJs(
                keywords = listOf("track", "order-track", "tracking"),
                fallbackUrl = ShikorrConfig.buildSearchUrl("Track Order"),
            )
            _events.tryEmit(ShikorrUiEvent.EvaluateNavigationScript(js))
        }
    }

    fun openCartCheckout() {
        _uiState.update { it.copy(activeTab = StoreNavTab.CART_ACCOUNT) }
        val discovered = _uiState.value.discoveredRoutes.cartUrl
        if (discovered != null) {
            navigateToStoreUrl(discovered)
        } else {
            val js = ShikorrConfig.buildFindAndNavigateJs(
                keywords = listOf("/cart", "checkout", "basket", "cart"),
                fallbackUrl = ShikorrConfig.BASE_URL,
            )
            _events.tryEmit(ShikorrUiEvent.EvaluateNavigationScript(js))
        }
    }

    fun openLoginAccount() {
        _uiState.update { it.copy(activeTab = StoreNavTab.CART_ACCOUNT) }
        val discovered = _uiState.value.discoveredRoutes.accountUrl
        if (discovered != null) {
            navigateToStoreUrl(discovered)
        } else {
            val js = ShikorrConfig.buildFindAndNavigateJs(
                keywords = listOf("login", "signin", "my-account", "account", "register", "signup"),
                fallbackUrl = ShikorrConfig.BASE_URL,
            )
            _events.tryEmit(ShikorrUiEvent.EvaluateNavigationScript(js))
        }
    }

    fun openCategory(category: StoreCategory) {
        _uiState.update { it.copy(activeTab = StoreNavTab.CATEGORIES) }
        val js = ShikorrConfig.buildFindAndNavigateJs(
            keywords = category.keywords,
            fallbackUrl = ShikorrConfig.buildSearchUrl(category.searchFallbackQuery),
        )
        _events.tryEmit(ShikorrUiEvent.EvaluateNavigationScript(js))
    }

    fun searchStore(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { it.copy(activeTab = StoreNavTab.CATEGORIES) }
        navigateToStoreUrl(ShikorrConfig.buildSearchUrl(trimmed))
    }

    fun selectNavTab(tab: StoreNavTab) {
        _uiState.update { it.copy(activeTab = tab) }
        when (tab) {
            StoreNavTab.HOME -> navigateHome()
            StoreNavTab.FLASH_SALES -> openFlashSales()
            StoreNavTab.TRACK_ORDER -> openTrackOrder()
            StoreNavTab.CATEGORIES, StoreNavTab.CART_ACCOUNT -> Unit
        }
    }

    fun updateDiscoveredRoutes(rawJson: String?) {
        val parsed = ShikorrConfig.parseDiscoveredRoutes(rawJson)
        _uiState.update { state ->
            val current = state.discoveredRoutes
            state.copy(
                discoveredRoutes = DiscoveredStoreRoutes(
                    flashSalesUrl = parsed.flashSalesUrl ?: current.flashSalesUrl,
                    trackOrderUrl = parsed.trackOrderUrl ?: current.trackOrderUrl,
                    cartUrl = parsed.cartUrl ?: current.cartUrl,
                    accountUrl = parsed.accountUrl ?: current.accountUrl,
                ),
            )
        }
    }

    private fun navigateToStoreUrl(url: String) {
        val online = networkMonitor.checkNow()
        _uiState.update {
            it.copy(
                isOnline = online,
                currentUrl = url,
                failureType = if (online) LoadFailureType.NONE else LoadFailureType.OFFLINE,
                isLoading = online,
            )
        }
        if (online) {
            _events.tryEmit(ShikorrUiEvent.NavigateToUrl(url))
        }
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
        val paymentActive = _uiState.value.isInPaymentFlow || ShikorrConfig.isPaymentOrCheckoutUrl(safeUrl)
        _uiState.update {
            it.copy(
                currentUrl = safeUrl,
                isLoading = true,
                failureType = if (it.isOnline) LoadFailureType.NONE else LoadFailureType.OFFLINE,
                isInPaymentFlow = paymentActive,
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

    fun onPageFinished(url: String?, canGoBack: Boolean) {
        val safeUrl = url ?: _uiState.value.currentUrl
        val host = runCatching { Uri.parse(safeUrl).host }.getOrNull()
        val isBackOnMainSiteNonCheckout =
            ShikorrConfig.isTrustedShikorrHost(host) &&
                !ShikorrConfig.isPaymentOrCheckoutUrl(safeUrl)
        _uiState.update {
            it.copy(
                currentUrl = safeUrl,
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                showSystemSplash = false,
                showBrandOverlay = false,
                rendererCrashCount = 0,
                isInPaymentFlow = if (isBackOnMainSiteNonCheckout) false else it.isInPaymentFlow,
            )
        }
    }

    fun updateCanGoBack(canGoBack: Boolean) {
        _uiState.update { it.copy(canGoBack = canGoBack) }
    }

    fun onMainFrameError() {
        val online = networkMonitor.checkNow()
        _uiState.update {
            it.copy(
                isOnline = online,
                isLoading = false,
                showSystemSplash = false,
                showBrandOverlay = false,
                failureType = if (online) LoadFailureType.PAGE_ERROR else LoadFailureType.OFFLINE,
            )
        }
    }

    fun onSslCertificateError() {
        _uiState.update {
            it.copy(
                isLoading = false,
                showSystemSplash = false,
                showBrandOverlay = false,
                failureType = LoadFailureType.SSL_ERROR,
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
                    failureType = LoadFailureType.RENDERER_CRASHED,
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
                    failureType = LoadFailureType.NONE,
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
                    failureType = LoadFailureType.NONE,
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
                    failureType = LoadFailureType.OFFLINE,
                )
            }
            return
        }
        val wasRendererCrash = _uiState.value.failureType == LoadFailureType.RENDERER_CRASHED
        _uiState.update {
            it.copy(
                isOnline = true,
                failureType = LoadFailureType.NONE,
                isLoading = true,
                isRendererRecoveryPending = false,
                rendererCrashCount = if (wasRendererCrash) 0 else it.rendererCrashCount,
                webViewGeneration = if (wasRendererCrash) it.webViewGeneration + 1 else it.webViewGeneration,
            )
        }
        if (!wasRendererCrash) {
            _events.tryEmit(ShikorrUiEvent.ReloadCurrentPage)
        }
    }

    fun navigateHome() {
        val online = networkMonitor.checkNow()
        val wasRendererCrash = _uiState.value.failureType == LoadFailureType.RENDERER_CRASHED
        _uiState.update {
            it.copy(
                isOnline = online,
                activeTab = StoreNavTab.HOME,
                currentUrl = ShikorrConfig.BASE_URL,
                initialUrl = ShikorrConfig.BASE_URL,
                failureType = if (online) LoadFailureType.NONE else LoadFailureType.OFFLINE,
                isInPaymentFlow = false,
                isRendererRecoveryPending = false,
                rendererCrashCount = 0,
                webViewGeneration = if (wasRendererCrash) it.webViewGeneration + 1 else it.webViewGeneration,
            )
        }
        if (online && !wasRendererCrash) {
            _events.tryEmit(ShikorrUiEvent.NavigateToUrl(ShikorrConfig.BASE_URL))
        }
    }

    fun postMessage(message: String) {
        _events.tryEmit(ShikorrUiEvent.ShowMessage(message))
    }

    override fun onCleared() {
        networkMonitor.stop()
        super.onCleared()
    }

    companion object {
        private const val MAX_AUTO_RENDERER_RECOVERIES = 1
    }
}

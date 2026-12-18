package com.example.admin.ui

import android.app.Application
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.admin.R
import com.example.admin.connectivity.AdminNetworkMonitor
import com.example.admin.data.AdminOrder
import com.example.admin.data.AdminPreferences
import com.example.admin.data.AdminProduct
import com.example.admin.data.ApiCallResult
import com.example.admin.data.ApiConnectionMode
import com.example.admin.data.OrderFilter
import com.example.admin.data.OrderStatus
import com.example.admin.data.SmartAdminApiClient
import com.example.admin.data.SmartAdminLogic
import com.example.admin.data.SmartSectionTab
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
    SMART_HUB,
    WEB_PANEL,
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
    val activeTab: AdminTab = AdminTab.SMART_HUB,
    val smartTab: SmartSectionTab = SmartSectionTab.ORDERS,
    val orders: List<AdminOrder> = SmartAdminLogic.defaultDemoOrders(),
    val products: List<AdminProduct> = SmartAdminLogic.defaultDemoProducts(),
    val orderSearchQuery: String = "",
    val orderFilter: OrderFilter = OrderFilter.ALL,
    val apiBaseUrl: String = AdminPreferences.DEFAULT_API_BASE_URL,
    val apiBearerToken: String = "",
    val isDemoMode: Boolean = true,
    val apiConnectionMode: ApiConnectionMode = ApiConnectionMode.DEMO_MODE,
    val progress: Int = 0,
    val isLoading: Boolean = false,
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
) {
    val filteredOrders: List<AdminOrder>
        get() = SmartAdminLogic.filterOrders(orders, orderSearchQuery, orderFilter)

    val pendingOrdersCount: Int
        get() = SmartAdminLogic.countPendingOrders(orders)

    val lowStockCount: Int
        get() = SmartAdminLogic.countLowStockProducts(products)

    val todaySalesAmount: Int
        get() = SmartAdminLogic.computeTodaySalesDisplay(orders, isDemoMode)
}

sealed interface AdminUiEvent {
    data class ShowMessage(val message: String) : AdminUiEvent
    data class NavigateToUrl(val url: String) : AdminUiEvent
    data object ReloadCurrentPage : AdminUiEvent
}

class AdminViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AdminPreferences(application)
    private val networkMonitor = AdminNetworkMonitor(application)
    private val apiClient = SmartAdminApiClient()

    private val initialBaseUrl = prefs.getAdminBaseUrl()
    private val savedDemo = prefs.isDemoMode()
    private val savedToken = prefs.getApiBearerToken()

    private val _uiState = MutableStateFlow(
        AdminUiState(
            adminBaseUrl = initialBaseUrl,
            ordersUrl = prefs.getOrdersUrl(),
            uploadUrl = prefs.getUploadUrl(),
            notificationsUrl = prefs.getNotificationsUrl(),
            currentUrl = initialBaseUrl,
            initialUrl = initialBaseUrl,
            apiBaseUrl = prefs.getApiBaseUrl(),
            apiBearerToken = savedToken,
            isDemoMode = savedDemo || savedToken.isBlank(),
            apiConnectionMode = ApiConnectionMode.DEMO_MODE,
            isOnline = networkMonitor.isOnline.value,
            failureType = AdminLoadFailure.NONE,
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
                            !online && state.activeTab != AdminTab.SMART_HUB && state.failureType == AdminLoadFailure.NONE && state.isLoading ->
                                AdminLoadFailure.OFFLINE
                            online && state.failureType == AdminLoadFailure.OFFLINE ->
                                AdminLoadFailure.NONE
                            else -> state.failureType
                        },
                    )
                }
                if (online && (wasOffline || wasFailureOffline) && _uiState.value.activeTab != AdminTab.SMART_HUB) {
                    _events.tryEmit(AdminUiEvent.ReloadCurrentPage)
                }
            }
        }

        viewModelScope.launch {
            delay(200L)
            _uiState.update { it.copy(showSystemSplash = false) }
            delay(750L)
            _uiState.update { it.copy(showBrandOverlay = false) }
        }
    }

    fun selectSmartTab(tab: SmartSectionTab) {
        _uiState.update { it.copy(smartTab = tab) }
    }

    fun updateOrderSearch(query: String) {
        _uiState.update { it.copy(orderSearchQuery = query) }
    }

    fun updateOrderFilter(filter: OrderFilter) {
        _uiState.update { it.copy(orderFilter = filter) }
    }

    fun updateOrderStatus(orderId: String, newStatus: OrderStatus) {
        _uiState.update { state ->
            state.copy(
                orders = state.orders.map { if (it.id == orderId) it.copy(status = newStatus) else it },
            )
        }
        val app = getApplication<Application>()
        postMessage(app.getString(R.string.order_status_updated, orderId, newStatus.displayLabel))

        val state = _uiState.value
        if (!state.isDemoMode && state.apiBearerToken.isNotBlank()) {
            viewModelScope.launch {
                apiClient.updateOrderStatus(state.apiBaseUrl, state.apiBearerToken, orderId, newStatus)
            }
        }
    }

    fun addProduct(name: String, category: String, price: Int, stock: Int) {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || price <= 0) {
            postMessage(getApplication<Application>().getString(R.string.product_invalid_message))
            return
        }
        val newProduct = AdminProduct(
            id = System.currentTimeMillis(),
            name = cleanName,
            category = category.ifBlank { "Shikorr Craft" },
            price = price,
            stock = stock.coerceAtLeast(0),
            isFlash = false,
        )
        _uiState.update { it.copy(products = listOf(newProduct) + it.products) }
        postMessage(getApplication<Application>().getString(R.string.product_added_message, cleanName))
    }

    fun toggleProductFlash(productId: Long) {
        var updatedFlash = false
        _uiState.update { state ->
            state.copy(
                products = state.products.map { product ->
                    if (product.id == productId) {
                        updatedFlash = !product.isFlash
                        product.copy(isFlash = updatedFlash)
                    } else {
                        product
                    }
                },
            )
        }
        val state = _uiState.value
        if (!state.isDemoMode && state.apiBearerToken.isNotBlank()) {
            viewModelScope.launch {
                apiClient.toggleFlash(state.apiBaseUrl, state.apiBearerToken, productId, updatedFlash)
            }
        }
    }

    fun saveAndTestApiSettings(rawBaseUrl: String, rawToken: String, demoEnabled: Boolean) {
        val app = getApplication<Application>()
        val normalizedBase = AdminWebConfig.normalizeTrustedAdminUrl(rawBaseUrl)?.trimEnd('/')
        if (normalizedBase == null) {
            postMessage(app.getString(R.string.api_invalid_url))
            return
        }
        val cleanToken = rawToken.trim()
        prefs.setApiBaseUrl(normalizedBase)
        prefs.setApiBearerToken(cleanToken)
        prefs.setDemoMode(demoEnabled)

        if (demoEnabled || cleanToken.isBlank()) {
            _uiState.update {
                it.copy(
                    apiBaseUrl = normalizedBase,
                    apiBearerToken = cleanToken,
                    isDemoMode = true,
                    apiConnectionMode = ApiConnectionMode.DEMO_MODE,
                )
            }
            postMessage(app.getString(R.string.api_saved_demo))
            return
        }

        _uiState.update {
            it.copy(
                apiBaseUrl = normalizedBase,
                apiBearerToken = cleanToken,
                isDemoMode = false,
                apiConnectionMode = ApiConnectionMode.TESTING,
            )
        }

        viewModelScope.launch {
            when (val pingResult = apiClient.ping(normalizedBase, cleanToken)) {
                is ApiCallResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isDemoMode = false,
                            apiConnectionMode = ApiConnectionMode.LIVE_CONNECTED,
                        )
                    }
                    postMessage(app.getString(R.string.api_connected_msg))
                    syncLiveDataIfAvailable(normalizedBase, cleanToken)
                }
                is ApiCallResult.Error -> {
                    prefs.setDemoMode(true)
                    _uiState.update {
                        it.copy(
                            isDemoMode = true,
                            apiConnectionMode = ApiConnectionMode.DEMO_MODE,
                        )
                    }
                    postMessage(app.getString(R.string.api_connect_failed_msg, pingResult.message))
                }
            }
        }
    }

    private suspend fun syncLiveDataIfAvailable(baseUrl: String, token: String) {
        val ordersResult = apiClient.fetchOrders(baseUrl, token)
        if (ordersResult is ApiCallResult.Success && ordersResult.data.isNotEmpty()) {
            _uiState.update { it.copy(orders = ordersResult.data) }
        }
        val productsResult = apiClient.fetchProducts(baseUrl, token)
        if (productsResult is ApiCallResult.Success && productsResult.data.isNotEmpty()) {
            _uiState.update { it.copy(products = productsResult.data) }
        }
    }

    fun applyDeepLinkUrl(url: String?) {
        val normalized = AdminWebConfig.normalizeTrustedAdminUrl(url) ?: return
        _uiState.update {
            it.copy(
                activeTab = AdminTab.WEB_PANEL,
                initialUrl = normalized,
                currentUrl = normalized,
                failureType = if (it.isOnline) AdminLoadFailure.NONE else AdminLoadFailure.OFFLINE,
            )
        }
        _events.tryEmit(AdminUiEvent.NavigateToUrl(normalized))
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
                activeTab = AdminTab.WEB_PANEL,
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
            AdminTab.WEB_PANEL -> {
                prefs.setAdminBaseUrl(normalized)
                _uiState.update { it.copy(adminBaseUrl = normalized, activeTab = AdminTab.WEB_PANEL) }
            }
            AdminTab.SMART_HUB, AdminTab.TOOLS -> return false
        }
        return true
    }

    fun openTabUrl(tab: AdminTab, url: String) {
        val normalized = AdminWebConfig.normalizeTrustedAdminUrl(url) ?: return
        _uiState.update {
            it.copy(
                activeTab = tab,
                currentUrl = normalized,
                isLoading = true,
                failureType = if (it.isOnline) AdminLoadFailure.NONE else AdminLoadFailure.OFFLINE,
            )
        }
        _events.tryEmit(AdminUiEvent.NavigateToUrl(normalized))
    }

    fun openWebPanel() {
        val online = networkMonitor.checkNow()
        val target = _uiState.value.currentUrl.ifBlank { _uiState.value.adminBaseUrl }
        _uiState.update {
            it.copy(
                activeTab = AdminTab.WEB_PANEL,
                isOnline = online,
                failureType = if (online) AdminLoadFailure.NONE else AdminLoadFailure.OFFLINE,
            )
        }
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
                failureType = if (it.isOnline) AdminLoadFailure.NONE else AdminLoadFailure.OFFLINE,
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
        _uiState.update {
            it.copy(
                currentUrl = safeUrl,
                pageTitle = title.orEmpty(),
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
            _uiState.update { it.copy(isOnline = false, failureType = AdminLoadFailure.OFFLINE) }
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
                activeTab = AdminTab.WEB_PANEL,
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

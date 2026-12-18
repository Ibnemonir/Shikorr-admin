package com.example.admin.ui

import android.Manifest
import android.net.Uri
import android.os.Build
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.admin.R
import com.example.admin.notifications.AdminNotificationManager
import com.example.admin.ui.components.AddProductDialog
import com.example.admin.ui.components.AdminBottomBar
import com.example.admin.ui.components.AdminBrandSplashOverlay
import com.example.admin.ui.components.AdminNotificationSheet
import com.example.admin.ui.components.AdminToolsBottomSheet
import com.example.admin.ui.components.AdminTopHeaderBar
import com.example.admin.ui.components.AdminWebViewPane
import com.example.admin.ui.components.ApiSettingsDialog
import com.example.admin.ui.components.EditAdminUrlDialog
import com.example.admin.ui.components.SmartAdminDashboard
import com.example.admin.webview.AdminPlatformActions
import kotlinx.coroutines.launch

@Composable
fun AdminScreen(
    viewModel: AdminViewModel,
    onWebViewAttached: (WebView?) -> Unit,
    onExitApp: () -> Unit,
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var attachedWebView by remember { mutableStateOf<WebView?>(null) }
    var lastBackPressMs by remember { mutableLongStateOf(0L) }

    var showToolsSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showApiSettingsDialog by remember { mutableStateOf(false) }
    var showAddProductDialog by remember { mutableStateOf(false) }
    var showEditUrlDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshNotificationPermission()
        if (granted) {
            AdminNotificationManager.showTestAdminAlert(context, uiState.adminBaseUrl)
            viewModel.postMessage(context.getString(R.string.test_notification_sent))
        } else {
            viewModel.postMessage(context.getString(R.string.notifications_permission_denied))
        }
    }

    BackHandler(enabled = true) {
        when {
            showToolsSheet -> showToolsSheet = false
            showNotificationsSheet -> showNotificationsSheet = false
            showApiSettingsDialog -> showApiSettingsDialog = false
            showAddProductDialog -> showAddProductDialog = false
            showEditUrlDialog -> showEditUrlDialog = false
            uiState.activeTab != AdminTab.SMART_HUB &&
                uiState.failureType == AdminLoadFailure.NONE &&
                attachedWebView?.canGoBack() == true -> {
                attachedWebView?.goBack()
            }
            uiState.activeTab != AdminTab.SMART_HUB -> {
                viewModel.setActiveTab(AdminTab.SMART_HUB)
            }
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressMs < 2000L) {
                    onExitApp()
                } else {
                    lastBackPressMs = now
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.press_back_again_to_exit),
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AdminUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is AdminUiEvent.NavigateToUrl -> attachedWebView?.loadUrl(event.url)
                is AdminUiEvent.ReloadCurrentPage -> {
                    val webView = attachedWebView
                    if (webView != null) {
                        if (webView.url.isNullOrBlank()) {
                            webView.loadUrl(uiState.currentUrl)
                        } else {
                            webView.reload()
                        }
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                AdminTopHeaderBar(
                    uiState = uiState,
                    onOpenApiSettings = { showApiSettingsDialog = true },
                    onReload = {
                        if (uiState.isOnline) attachedWebView?.reload() else viewModel.retry()
                    },
                    onToggleDesktop = { viewModel.toggleDesktopMode() },
                    onCycleZoom = {
                        viewModel.cycleTextZoom()
                        viewModel.postMessage(
                            context.getString(
                                R.string.action_text_size,
                                viewModel.uiState.value.textZoomPercent,
                            ),
                        )
                    },
                )
            },
            bottomBar = {
                AdminBottomBar(
                    activeTab = uiState.activeTab,
                    onSelectTab = { tab ->
                        when (tab) {
                            AdminTab.SMART_HUB -> viewModel.setActiveTab(AdminTab.SMART_HUB)
                            AdminTab.WEB_PANEL -> viewModel.openWebPanel()
                            AdminTab.UPLOAD -> {
                                val pinnedUpload = uiState.uploadUrl
                                if (pinnedUpload != null) {
                                    viewModel.openTabUrl(AdminTab.UPLOAD, pinnedUpload)
                                } else {
                                    viewModel.setActiveTab(AdminTab.SMART_HUB)
                                    showAddProductDialog = true
                                }
                            }
                            AdminTab.ALERTS -> showNotificationsSheet = true
                            AdminTab.TOOLS -> showToolsSheet = true
                            AdminTab.ORDERS -> viewModel.openWebPanel()
                        }
                    },
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .imePadding(),
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (uiState.activeTab == AdminTab.SMART_HUB) {
                        SmartAdminDashboard(
                            uiState = uiState,
                            onSelectSmartTab = { viewModel.selectSmartTab(it) },
                            onSearchChange = { viewModel.updateOrderSearch(it) },
                            onFilterChange = { viewModel.updateOrderFilter(it) },
                            onUpdateOrderStatus = { id, status -> viewModel.updateOrderStatus(id, status) },
                            onOpenAddProduct = { showAddProductDialog = true },
                            onToggleFlash = { productId -> viewModel.toggleProductFlash(productId) },
                        )
                    } else {
                        AdminWebViewPane(
                            uiState = uiState,
                            viewModel = viewModel,
                            onWebViewAttached = { webView ->
                                attachedWebView = webView
                                onWebViewAttached(webView)
                            },
                            onOpenTools = { showToolsSheet = true },
                        )
                    }
                }
            }
        }

        AdminBrandSplashOverlay(visible = uiState.showBrandOverlay)
    }

    if (showApiSettingsDialog) {
        ApiSettingsDialog(
            initialBaseUrl = uiState.apiBaseUrl,
            initialToken = uiState.apiBearerToken,
            initialDemoMode = uiState.isDemoMode,
            onDismiss = { showApiSettingsDialog = false },
            onSaveAndTest = { baseUrl, token, demo ->
                viewModel.saveAndTestApiSettings(baseUrl, token, demo)
            },
        )
    }

    if (showAddProductDialog) {
        AddProductDialog(
            onDismiss = { showAddProductDialog = false },
            onConfirm = { name, category, price, stock ->
                viewModel.addProduct(name, category, price, stock)
            },
        )
    }

    if (showToolsSheet) {
        AdminToolsBottomSheet(
            uiState = uiState,
            onDismiss = { showToolsSheet = false },
            onOpenApiSettings = { showApiSettingsDialog = true },
            onEditAdminUrl = { showEditUrlDialog = true },
            onPinTab = { tab ->
                if (viewModel.pinCurrentUrlToTab(tab)) {
                    val labelRes = if (tab == AdminTab.UPLOAD) R.string.nav_upload else R.string.nav_notifications
                    viewModel.postMessage(
                        context.getString(R.string.shortcut_pinned_message, context.getString(labelRes)),
                    )
                }
            },
            onToggleDesktop = { viewModel.toggleDesktopMode() },
            onCycleZoom = {
                viewModel.cycleTextZoom()
                viewModel.postMessage(
                    context.getString(R.string.action_text_size, viewModel.uiState.value.textZoomPercent),
                )
            },
            onGoBack = { attachedWebView?.takeIf { it.canGoBack() }?.goBack() },
            onGoForward = { attachedWebView?.takeIf { it.canGoForward() }?.goForward() },
            onReload = { attachedWebView?.reload() },
            onShareCurrent = {
                AdminPlatformActions.shareText(
                    context = context,
                    title = attachedWebView?.title,
                    url = attachedWebView?.url ?: uiState.currentUrl,
                )
            },
            onCopyCurrent = {
                AdminPlatformActions.copyToClipboard(context, attachedWebView?.url ?: uiState.currentUrl)
                viewModel.postMessage(context.getString(R.string.link_copied_message))
            },
            onOpenInBrowser = {
                val uri = Uri.parse(attachedWebView?.url ?: uiState.currentUrl)
                if (uri.scheme?.lowercase() == "https") {
                    AdminPlatformActions.launchExternalUri(context, uri) { err ->
                        viewModel.postMessage(err)
                    }
                } else {
                    viewModel.postMessage(context.getString(R.string.insecure_http_blocked))
                }
            },
        )
    }

    if (showNotificationsSheet) {
        AdminNotificationSheet(
            uiState = uiState,
            onDismiss = { showNotificationsSheet = false },
            onRequestNotificationPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.refreshNotificationPermission()
                    AdminNotificationManager.showTestAdminAlert(context, uiState.adminBaseUrl)
                    viewModel.postMessage(context.getString(R.string.test_notification_sent))
                }
            },
            onSendTestAlert = {
                AdminNotificationManager.showTestAdminAlert(context, uiState.adminBaseUrl)
                viewModel.postMessage(context.getString(R.string.test_notification_sent))
            },
            onOpenNotificationsPage = { url -> viewModel.openTabUrl(AdminTab.ALERTS, url) },
            onPinCurrentAsAlerts = {
                if (viewModel.pinCurrentUrlToTab(AdminTab.ALERTS)) {
                    viewModel.postMessage(
                        context.getString(R.string.shortcut_pinned_message, context.getString(R.string.nav_notifications)),
                    )
                }
            },
        )
    }

    if (showEditUrlDialog) {
        EditAdminUrlDialog(
            initialUrl = uiState.adminBaseUrl,
            onDismiss = { showEditUrlDialog = false },
            onConfirm = { newUrl ->
                val ok = viewModel.updateAdminBaseUrl(newUrl)
                if (ok) viewModel.postMessage(context.getString(R.string.admin_url_saved))
                ok
            },
        )
    }
}

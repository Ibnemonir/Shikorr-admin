package com.example.admin.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Message
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.admin.R
import com.example.admin.notifications.AdminNotificationManager
import com.example.admin.ui.components.AdminBottomBar
import com.example.admin.ui.components.AdminBrandSplashOverlay
import com.example.admin.ui.components.AdminNotificationSheet
import com.example.admin.ui.components.AdminOfflineOrErrorScreen
import com.example.admin.ui.components.AdminToolsBottomSheet
import com.example.admin.ui.components.AdminTopHeaderBar
import com.example.admin.ui.components.EditAdminUrlDialog
import com.example.admin.ui.components.PinShortcutPromptSheet
import com.example.admin.ui.theme.AdminAmber
import com.example.admin.webview.AdminPlatformActions
import com.example.admin.webview.AdminUrlAction
import com.example.admin.webview.AdminWebConfig
import kotlinx.coroutines.launch

private const val TAG = "ShikorrAdminWebView"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AdminScreen(
    viewModel: AdminViewModel,
    onWebViewAttached: (WebView?) -> Unit,
    onExitApp: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var activeWebView by remember { mutableStateOf<WebView?>(null) }
    var swipeRefreshLayout by remember { mutableStateOf<SwipeRefreshLayout?>(null) }
    var defaultUserAgent by remember { mutableStateOf<String?>(null) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var lastBackPressMs by remember { mutableLongStateOf(0L) }

    var showToolsSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showEditUrlDialog by remember { mutableStateOf(false) }
    var pendingPinTab by remember { mutableStateOf<AdminTab?>(null) }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val callback = pendingFileCallback
        pendingFileCallback = null
        if (callback == null) return@rememberLauncherForActivityResult
        callback.onReceiveValue(extractSelectedUris(result.resultCode, result.data))
    }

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

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    activeWebView?.let { webView ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            webView.setRendererPriorityPolicy(
                                WebView.RENDERER_PRIORITY_IMPORTANT,
                                false,
                            )
                        }
                    }
                    viewModel.onActivityResumed()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    activeWebView?.let { webView ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            webView.setRendererPriorityPolicy(
                                WebView.RENDERER_PRIORITY_BOUND,
                                true,
                            )
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler(enabled = true) {
        when {
            showToolsSheet -> showToolsSheet = false
            showNotificationsSheet -> showNotificationsSheet = false
            pendingPinTab != null -> pendingPinTab = null
            uiState.failureType == AdminLoadFailure.NONE && activeWebView?.canGoBack() == true -> {
                activeWebView?.goBack()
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
                is AdminUiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is AdminUiEvent.NavigateToUrl -> {
                    activeWebView?.loadUrl(event.url)
                }
                is AdminUiEvent.ReloadCurrentPage -> {
                    val webView = activeWebView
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
                    onReload = {
                        if (uiState.isOnline) {
                            activeWebView?.reload()
                        } else {
                            viewModel.retry()
                        }
                    },
                    onToggleDesktop = { viewModel.toggleDesktopMode() },
                    onCycleZoom = {
                        viewModel.cycleTextZoom()
                        viewModel.postMessage(
                            context.getString(R.string.action_text_size, viewModel.uiState.value.textZoomPercent),
                        )
                    },
                    onOpenTools = { showToolsSheet = true },
                )
            },
            bottomBar = {
                AdminBottomBar(
                    activeTab = uiState.activeTab,
                    onSelectTab = { tab ->
                        when (tab) {
                            AdminTab.DASHBOARD -> viewModel.navigateDashboard()
                            AdminTab.ORDERS -> {
                                val target = uiState.ordersUrl
                                if (target != null) {
                                    viewModel.openTabUrl(AdminTab.ORDERS, target)
                                } else {
                                    pendingPinTab = AdminTab.ORDERS
                                }
                            }
                            AdminTab.UPLOAD -> {
                                val target = uiState.uploadUrl
                                if (target != null) {
                                    viewModel.openTabUrl(AdminTab.UPLOAD, target)
                                } else {
                                    pendingPinTab = AdminTab.UPLOAD
                                }
                            }
                            AdminTab.ALERTS -> {
                                viewModel.setActiveTab(AdminTab.ALERTS)
                                showNotificationsSheet = true
                            }
                            AdminTab.TOOLS -> {
                                showToolsSheet = true
                            }
                        }
                    },
                )
            },
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState)
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal),
                    )
                    .imePadding(),
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (uiState.failureType != AdminLoadFailure.RENDERER_CRASHED) {
                        key(uiState.webViewGeneration) {
                            AndroidView(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("admin_webview"),
                                factory = { ctx ->
                                    lateinit var webViewInstance: WebView

                                    val swipeLayout = SwipeRefreshLayout(ctx).apply {
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                        )
                                        setColorSchemeColors(0xFF1B7A2B.toInt(), 0xFFF5941E.toInt())
                                    }

                                    webViewInstance = WebView(ctx).apply {
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                        )

                                        if (defaultUserAgent == null) {
                                            defaultUserAgent = settings.userAgentString
                                        }

                                        if (uiState.useSoftwareLayerFallback) {
                                            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                                        }

                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            setRendererPriorityPolicy(
                                                WebView.RENDERER_PRIORITY_IMPORTANT,
                                                false,
                                            )
                                        }

                                        configureAdminWebView(
                                            webView = this,
                                            viewModel = viewModel,
                                            isDesktopMode = uiState.isDesktopMode,
                                            defaultUserAgent = defaultUserAgent ?: settings.userAgentString,
                                            textZoomPercent = uiState.textZoomPercent,
                                            onLaunchFileChooser = { callback, params ->
                                                pendingFileCallback?.onReceiveValue(null)
                                                pendingFileCallback = callback
                                                val intent = buildFileChooserIntent(params)
                                                try {
                                                    fileChooserLauncher.launch(intent)
                                                } catch (_: ActivityNotFoundException) {
                                                    pendingFileCallback = null
                                                    callback.onReceiveValue(null)
                                                    viewModel.postMessage(ctx.getString(R.string.external_app_missing))
                                                }
                                            },
                                            onRendererTerminated = { deadView, didCrash ->
                                                Log.e(
                                                    TAG,
                                                    "Admin WebView renderer terminated (didCrash=$didCrash).",
                                                )
                                                safelyDestroyWebView(deadView)
                                                if (activeWebView === deadView) {
                                                    activeWebView = null
                                                    onWebViewAttached(null)
                                                }
                                                val isResumed = lifecycleOwner.lifecycle.currentState
                                                    .isAtLeast(Lifecycle.State.RESUMED)
                                                viewModel.onRendererProcessGone(
                                                    didCrash = didCrash,
                                                    isForegroundResumed = isResumed,
                                                )
                                            },
                                        )

                                        val savedBundle = viewModel.webViewSavedState
                                        if (savedBundle != null) {
                                            restoreState(savedBundle)
                                            viewModel.webViewSavedState = null
                                        } else {
                                            loadUrl(uiState.currentUrl.ifBlank { uiState.initialUrl })
                                        }
                                    }

                                    swipeLayout.apply {
                                        addView(webViewInstance)
                                        setOnChildScrollUpCallback { _, _ -> webViewInstance.scrollY > 0 }
                                        setOnRefreshListener {
                                            if (viewModel.uiState.value.isOnline) {
                                                webViewInstance.reload()
                                            } else {
                                                isRefreshing = false
                                                viewModel.retry()
                                            }
                                        }
                                    }

                                    swipeRefreshLayout = swipeLayout
                                    activeWebView = webViewInstance
                                    onWebViewAttached(webViewInstance)
                                    swipeLayout
                                },
                                update = { swipeLayout ->
                                    if (!uiState.isLoading && swipeLayout.isRefreshing) {
                                        swipeLayout.isRefreshing = false
                                    }
                                    swipeLayout.isEnabled =
                                        uiState.failureType == AdminLoadFailure.NONE && !uiState.showBrandOverlay

                                    val childWebView = (0 until swipeLayout.childCount)
                                        .map { swipeLayout.getChildAt(it) }
                                        .filterIsInstance<WebView>()
                                        .firstOrNull()

                                    childWebView?.settings?.let { settings ->
                                        if (settings.textZoom != uiState.textZoomPercent) {
                                            settings.textZoom = uiState.textZoomPercent
                                        }
                                        val desiredUa = if (uiState.isDesktopMode) {
                                            AdminWebConfig.DESKTOP_USER_AGENT
                                        } else {
                                            defaultUserAgent ?: settings.userAgentString
                                        }
                                        if (settings.userAgentString != desiredUa) {
                                            settings.userAgentString = desiredUa
                                            settings.loadWithOverviewMode = true
                                            settings.useWideViewPort = true
                                        }
                                    }
                                },
                                onRelease = { releasedSwipe ->
                                    for (i in 0 until releasedSwipe.childCount) {
                                        val child = releasedSwipe.getChildAt(i)
                                        if (child is WebView) {
                                            safelyDestroyWebView(child)
                                            if (activeWebView === child) {
                                                activeWebView = null
                                                onWebViewAttached(null)
                                            }
                                        }
                                    }
                                    if (swipeRefreshLayout === releasedSwipe) {
                                        swipeRefreshLayout = null
                                    }
                                },
                            )
                        }
                    }

                    if (uiState.failureType != AdminLoadFailure.NONE) {
                        AdminOfflineOrErrorScreen(
                            failureType = uiState.failureType,
                            onRetry = { viewModel.retry() },
                            onGoDashboard = { viewModel.navigateDashboard() },
                            onOpenTools = { showToolsSheet = true },
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.isLoading && uiState.progress in 1..99 && !uiState.showBrandOverlay,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.TopCenter),
                    ) {
                        LinearProgressIndicator(
                            progress = { uiState.progress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .testTag("admin_loading_progress"),
                            color = AdminAmber,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            }
        }

        AdminBrandSplashOverlay(visible = uiState.showBrandOverlay)
    }

    if (showToolsSheet) {
        AdminToolsBottomSheet(
            uiState = uiState,
            onDismiss = { showToolsSheet = false },
            onEditAdminUrl = { showEditUrlDialog = true },
            onPinTab = { tab ->
                if (viewModel.pinCurrentUrlToTab(tab)) {
                    val labelRes = when (tab) {
                        AdminTab.ORDERS -> R.string.nav_orders
                        AdminTab.UPLOAD -> R.string.nav_upload
                        AdminTab.ALERTS -> R.string.nav_notifications
                        AdminTab.DASHBOARD -> R.string.nav_dashboard
                        AdminTab.TOOLS -> R.string.nav_tools
                    }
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
            onGoBack = { activeWebView?.takeIf { it.canGoBack() }?.goBack() },
            onGoForward = { activeWebView?.takeIf { it.canGoForward() }?.goForward() },
            onReload = { activeWebView?.reload() },
            onShareCurrent = {
                AdminPlatformActions.shareText(
                    context = context,
                    title = activeWebView?.title,
                    url = activeWebView?.url ?: uiState.currentUrl,
                )
            },
            onCopyCurrent = {
                val url = activeWebView?.url ?: uiState.currentUrl
                AdminPlatformActions.copyToClipboard(context, url)
                viewModel.postMessage(context.getString(R.string.link_copied_message))
            },
            onOpenInBrowser = {
                val uri = Uri.parse(activeWebView?.url ?: uiState.currentUrl)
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
            onOpenNotificationsPage = { url ->
                viewModel.openTabUrl(AdminTab.ALERTS, url)
            },
            onPinCurrentAsAlerts = {
                if (viewModel.pinCurrentUrlToTab(AdminTab.ALERTS)) {
                    viewModel.postMessage(
                        context.getString(
                            R.string.shortcut_pinned_message,
                            context.getString(R.string.nav_notifications),
                        ),
                    )
                }
            },
        )
    }

    pendingPinTab?.let { targetTab ->
        val label = when (targetTab) {
            AdminTab.ORDERS -> stringResource(R.string.nav_orders)
            AdminTab.UPLOAD -> stringResource(R.string.nav_upload)
            AdminTab.ALERTS -> stringResource(R.string.nav_notifications)
            AdminTab.DASHBOARD -> stringResource(R.string.nav_dashboard)
            AdminTab.TOOLS -> stringResource(R.string.nav_tools)
        }
        PinShortcutPromptSheet(
            tabLabel = label,
            onDismiss = { pendingPinTab = null },
            onPinCurrentPage = {
                if (viewModel.pinCurrentUrlToTab(targetTab)) {
                    viewModel.postMessage(context.getString(R.string.shortcut_pinned_message, label))
                }
            },
            onGoDashboard = { viewModel.navigateDashboard() },
        )
    }

    if (showEditUrlDialog) {
        EditAdminUrlDialog(
            initialUrl = uiState.adminBaseUrl,
            onDismiss = { showEditUrlDialog = false },
            onConfirm = { newUrl ->
                val ok = viewModel.updateAdminBaseUrl(newUrl)
                if (ok) {
                    viewModel.postMessage(context.getString(R.string.admin_url_saved))
                }
                ok
            },
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            activeWebView?.let { webView ->
                runCatching { CookieManager.getInstance().flush() }
                safelyDestroyWebView(webView)
            }
            activeWebView = null
            swipeRefreshLayout = null
            onWebViewAttached(null)
        }
    }
}

private fun safelyDestroyWebView(webView: WebView) {
    runCatching {
        webView.stopLoading()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.destroy()
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun configureAdminWebView(
    webView: WebView,
    viewModel: AdminViewModel,
    isDesktopMode: Boolean,
    defaultUserAgent: String,
    textZoomPercent: Int,
    onLaunchFileChooser: (
        callback: ValueCallback<Array<Uri>>,
        params: WebChromeClient.FileChooserParams?,
    ) -> Unit,
    onRendererTerminated: (WebView, Boolean) -> Unit,
) {
    val context = webView.context

    CookieManager.getInstance().apply {
        setAcceptCookie(true)
        setAcceptThirdPartyCookies(webView, true)
    }

    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        allowFileAccess = false
        allowContentAccess = true
        @Suppress("DEPRECATION")
        allowFileAccessFromFileURLs = false
        @Suppress("DEPRECATION")
        allowUniversalAccessFromFileURLs = false
        @Suppress("DEPRECATION")
        saveFormData = false
        useWideViewPort = true
        loadWithOverviewMode = true
        builtInZoomControls = true
        displayZoomControls = false
        setSupportZoom(true)
        setSupportMultipleWindows(true)
        javaScriptCanOpenWindowsAutomatically = true
        mediaPlaybackRequiresUserGesture = false
        cacheMode = WebSettings.LOAD_DEFAULT
        textZoom = textZoomPercent
        userAgentString = if (isDesktopMode) AdminWebConfig.DESKTOP_USER_AGENT else defaultUserAgent
    }

    webView.setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
        AdminPlatformActions.startDownload(
            context = context,
            url = url,
            userAgent = userAgent,
            contentDisposition = contentDisposition,
            mimeType = mimetype,
            onStarted = { message -> viewModel.postMessage(message) },
            onFallbackExternal = { message -> viewModel.postMessage(message) },
        )
    }

    webView.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(
            view: WebView,
            request: WebResourceRequest,
        ): Boolean {
            return routeAdminUrl(view, request.url?.toString(), viewModel, isTargetBlank = false)
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            super.onPageStarted(view, url, favicon)
            viewModel.onPageStarted(url)
        }

        override fun onPageCommitVisible(view: WebView?, url: String?) {
            super.onPageCommitVisible(view, url)
            viewModel.onPageCommitVisible()
            viewModel.updateNavigationHistory(
                canGoBack = view?.canGoBack() == true,
                canGoForward = view?.canGoForward() == true,
            )
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            runCatching { CookieManager.getInstance().flush() }
            viewModel.onPageFinished(
                url = url,
                title = view?.title,
                canGoBack = view?.canGoBack() == true,
                canGoForward = view?.canGoForward() == true,
            )
        }

        override fun onReceivedError(
            view: WebView,
            request: WebResourceRequest,
            error: WebResourceError,
        ) {
            super.onReceivedError(view, request, error)
            if (request.isForMainFrame && error.errorCode != -999 && error.errorCode != -1) {
                viewModel.onMainFrameError()
            }
        }

        override fun onReceivedSslError(
            view: WebView,
            handler: SslErrorHandler,
            error: android.net.http.SslError,
        ) {
            handler.cancel()
            viewModel.onSslCertificateError()
        }

        override fun onRenderProcessGone(
            view: WebView,
            detail: RenderProcessGoneDetail,
        ): Boolean {
            val didCrash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                detail.didCrash()
            } else {
                true
            }
            onRendererTerminated(view, didCrash)
            return true
        }
    }

    webView.webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            super.onProgressChanged(view, newProgress)
            viewModel.onProgressChanged(newProgress)
        }

        override fun onShowFileChooser(
            webView: WebView?,
            filePathCallback: ValueCallback<Array<Uri>>,
            fileChooserParams: FileChooserParams?,
        ): Boolean {
            onLaunchFileChooser(filePathCallback, fileChooserParams)
            return true
        }

        override fun onCreateWindow(
            view: WebView?,
            isDialog: Boolean,
            isUserGesture: Boolean,
            resultMsg: Message?,
        ): Boolean {
            val mainView = view ?: return false
            val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false

            val directHref = mainView.hitTestResult.extra
            if (!directHref.isNullOrBlank()) {
                routeAdminUrl(mainView, directHref, viewModel, isTargetBlank = true)
                return false
            }

            val tempWebView = WebView(mainView.context).apply {
                webViewClient = object : WebViewClient() {
                    private var routed = false

                    override fun shouldOverrideUrlLoading(
                        popupView: WebView,
                        request: WebResourceRequest,
                    ): Boolean {
                        if (!routed) {
                            routed = true
                            routeAdminUrl(mainView, request.url?.toString(), viewModel, isTargetBlank = true)
                            safelyDestroyWebView(popupView)
                        }
                        return true
                    }

                    override fun onPageStarted(
                        popupView: WebView?,
                        url: String?,
                        favicon: Bitmap?,
                    ) {
                        if (!routed && !url.isNullOrBlank() && url != "about:blank") {
                            routed = true
                            routeAdminUrl(mainView, url, viewModel, isTargetBlank = true)
                            popupView?.let { safelyDestroyWebView(it) }
                        }
                    }

                    override fun onRenderProcessGone(
                        popupView: WebView,
                        detail: RenderProcessGoneDetail,
                    ): Boolean {
                        safelyDestroyWebView(popupView)
                        return true
                    }
                }
            }
            transport.webView = tempWebView
            resultMsg.sendToTarget()
            return true
        }
    }
}

private fun routeAdminUrl(
    mainWebView: WebView,
    rawUrl: String?,
    viewModel: AdminViewModel,
    isTargetBlank: Boolean,
): Boolean {
    val context = mainWebView.context
    return when (val action = AdminWebConfig.classifyUrl(rawUrl)) {
        is AdminUrlAction.LoadInWebView -> {
            if (isTargetBlank) {
                mainWebView.loadUrl(action.url)
                true
            } else {
                false
            }
        }
        is AdminUrlAction.UpgradeToHttps -> {
            mainWebView.loadUrl(action.httpsUrl)
            true
        }
        is AdminUrlAction.BlockInsecureHttp -> {
            viewModel.postMessage(context.getString(R.string.insecure_http_blocked))
            true
        }
        is AdminUrlAction.LaunchExternalApp,
        is AdminUrlAction.OpenInExternalBrowser,
        -> {
            val uri = when (action) {
                is AdminUrlAction.LaunchExternalApp -> action.uri
                is AdminUrlAction.OpenInExternalBrowser -> action.uri
                else -> return true
            }
            AdminPlatformActions.launchExternalUri(context, uri) { err ->
                viewModel.postMessage(err)
            }
            true
        }
    }
}

private fun buildFileChooserIntent(params: WebChromeClient.FileChooserParams?): Intent {
    val baseIntent = params?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = "*/*"
    }
    if (params?.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
        baseIntent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
    }
    val acceptTypes = params?.acceptTypes?.filter { it.isNotBlank() }.orEmpty()
    if (acceptTypes.size > 1) {
        baseIntent.putExtra(Intent.EXTRA_MIME_TYPES, acceptTypes.toTypedArray())
    }
    return Intent.createChooser(baseIntent, null)
}

private fun extractSelectedUris(resultCode: Int, data: Intent?): Array<Uri>? {
    if (resultCode != Activity.RESULT_OK || data == null) return null

    val clipData = data.clipData
    if (clipData != null && clipData.itemCount > 0) {
        val uris = (0 until clipData.itemCount)
            .mapNotNull { index -> clipData.getItemAt(index)?.uri }
            .toTypedArray()
        return if (uris.isNotEmpty()) uris else null
    }

    val singleUri = data.data
    return if (singleUri != null) arrayOf(singleUri) else null
}

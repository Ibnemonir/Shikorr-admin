package com.example.ui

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
import com.example.R
import com.example.ui.components.AdminPreviewAlertsSheet
import com.example.ui.components.AdminPreviewBottomBar
import com.example.ui.components.AdminPreviewEditUrlDialog
import com.example.ui.components.AdminPreviewPinSheet
import com.example.ui.components.AdminPreviewSplashOverlay
import com.example.ui.components.AdminPreviewToolsSheet
import com.example.ui.components.AdminPreviewTopBar
import com.example.ui.components.OfflineOrErrorScreen
import com.example.ui.theme.ShikorrAmber
import com.example.webview.ShikorrConfig
import com.example.webview.ShikorrPlatformActions
import com.example.webview.UrlAction
import kotlinx.coroutines.launch

private const val PREVIEW_TAG = "AdminPreviewWebView"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AdminPreviewScreen(
    viewModel: AdminPreviewViewModel,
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
    var showAlertsSheet by remember { mutableStateOf(false) }
    var showEditUrlDialog by remember { mutableStateOf(false) }
    var pendingPinTab by remember { mutableStateOf<PreviewAdminTab?>(null) }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val callback = pendingFileCallback
        pendingFileCallback = null
        if (callback == null) return@rememberLauncherForActivityResult
        callback.onReceiveValue(extractPreviewSelectedUris(result.resultCode, result.data))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    activeWebView?.let { webView ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                        }
                    }
                    viewModel.onActivityResumed()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    activeWebView?.let { webView ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_BOUND, true)
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = true) {
        when {
            showToolsSheet -> showToolsSheet = false
            showAlertsSheet -> showAlertsSheet = false
            pendingPinTab != null -> pendingPinTab = null
            uiState.failureType == PreviewAdminFailure.NONE && activeWebView?.canGoBack() == true -> {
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
                        snackbarHostState.showSnackbar(context.getString(R.string.admin_preview_exit_hint))
                    }
                }
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AdminPreviewEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is AdminPreviewEvent.NavigateToUrl -> activeWebView?.loadUrl(event.url)
                is AdminPreviewEvent.ReloadCurrentPage -> {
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
                AdminPreviewTopBar(
                    uiState = uiState,
                    onReload = {
                        if (uiState.isOnline) activeWebView?.reload() else viewModel.retry()
                    },
                    onToggleDesktop = { viewModel.toggleDesktopMode() },
                    onCycleZoom = {
                        viewModel.cycleTextZoom()
                        viewModel.postMessage(
                            context.getString(R.string.admin_preview_text_size, viewModel.uiState.value.textZoomPercent),
                        )
                    },
                    onOpenTools = { showToolsSheet = true },
                )
            },
            bottomBar = {
                AdminPreviewBottomBar(
                    activeTab = uiState.activeTab,
                    onSelectTab = { tab ->
                        when (tab) {
                            PreviewAdminTab.DASHBOARD -> viewModel.navigateDashboard()
                            PreviewAdminTab.ORDERS -> {
                                val target = uiState.ordersUrl
                                if (target != null) viewModel.openTabUrl(PreviewAdminTab.ORDERS, target)
                                else pendingPinTab = PreviewAdminTab.ORDERS
                            }
                            PreviewAdminTab.UPLOAD -> {
                                val target = uiState.uploadUrl
                                if (target != null) viewModel.openTabUrl(PreviewAdminTab.UPLOAD, target)
                                else pendingPinTab = PreviewAdminTab.UPLOAD
                            }
                            PreviewAdminTab.ALERTS -> {
                                viewModel.setActiveTab(PreviewAdminTab.ALERTS)
                                showAlertsSheet = true
                            }
                            PreviewAdminTab.TOOLS -> showToolsSheet = true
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
                    if (uiState.failureType != PreviewAdminFailure.RENDERER_CRASHED) {
                        key(uiState.webViewGeneration) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize().testTag("admin_preview_webview"),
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
                                            setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                                        }
                                        configureAdminPreviewWebView(
                                            webView = this,
                                            viewModel = viewModel,
                                            isDesktopMode = uiState.isDesktopMode,
                                            defaultUserAgent = defaultUserAgent ?: settings.userAgentString,
                                            textZoomPercent = uiState.textZoomPercent,
                                            onLaunchFileChooser = { callback, params ->
                                                pendingFileCallback?.onReceiveValue(null)
                                                pendingFileCallback = callback
                                                try {
                                                    fileChooserLauncher.launch(buildPreviewFileChooserIntent(params))
                                                } catch (_: ActivityNotFoundException) {
                                                    pendingFileCallback = null
                                                    callback.onReceiveValue(null)
                                                    viewModel.postMessage(ctx.getString(R.string.external_app_missing))
                                                }
                                            },
                                            onRendererTerminated = { deadView, didCrash ->
                                                Log.e(PREVIEW_TAG, "Admin preview WebView terminated (didCrash=$didCrash)")
                                                safelyDestroyPreviewWebView(deadView)
                                                if (activeWebView === deadView) {
                                                    activeWebView = null
                                                    onWebViewAttached(null)
                                                }
                                                val isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                                                viewModel.onRendererProcessGone(didCrash, isResumed)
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
                                        uiState.failureType == PreviewAdminFailure.NONE && !uiState.showBrandOverlay

                                    val childWebView = (0 until swipeLayout.childCount)
                                        .map { swipeLayout.getChildAt(it) }
                                        .filterIsInstance<WebView>()
                                        .firstOrNull()

                                    childWebView?.settings?.let { settings ->
                                        if (settings.textZoom != uiState.textZoomPercent) {
                                            settings.textZoom = uiState.textZoomPercent
                                        }
                                        val desiredUa = if (uiState.isDesktopMode) {
                                            AdminPreviewViewModel.DESKTOP_USER_AGENT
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
                                            safelyDestroyPreviewWebView(child)
                                            if (activeWebView === child) {
                                                activeWebView = null
                                                onWebViewAttached(null)
                                            }
                                        }
                                    }
                                    if (swipeRefreshLayout === releasedSwipe) swipeRefreshLayout = null
                                },
                            )
                        }
                    }

                    if (uiState.failureType != PreviewAdminFailure.NONE) {
                        val mappedFailure = when (uiState.failureType) {
                            PreviewAdminFailure.OFFLINE -> LoadFailureType.OFFLINE
                            PreviewAdminFailure.SSL_ERROR -> LoadFailureType.SSL_ERROR
                            PreviewAdminFailure.RENDERER_CRASHED -> LoadFailureType.RENDERER_CRASHED
                            PreviewAdminFailure.PAGE_ERROR, PreviewAdminFailure.NONE -> LoadFailureType.PAGE_ERROR
                        }
                        OfflineOrErrorScreen(
                            failureType = mappedFailure,
                            onRetry = { viewModel.retry() },
                            onGoHome = { viewModel.navigateDashboard() },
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
                            modifier = Modifier.fillMaxWidth().height(4.dp),
                            color = ShikorrAmber,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            }
        }

        AdminPreviewSplashOverlay(visible = uiState.showBrandOverlay)
    }

    if (showToolsSheet) {
        AdminPreviewToolsSheet(
            uiState = uiState,
            onDismiss = { showToolsSheet = false },
            onEditAdminUrl = { showEditUrlDialog = true },
            onPinTab = { tab ->
                if (viewModel.pinCurrentUrlToTab(tab)) {
                    val labelRes = previewTabLabelRes(tab)
                    viewModel.postMessage(
                        context.getString(R.string.admin_preview_pinned_msg, context.getString(labelRes)),
                    )
                }
            },
            onToggleDesktop = { viewModel.toggleDesktopMode() },
            onCycleZoom = {
                viewModel.cycleTextZoom()
                viewModel.postMessage(
                    context.getString(R.string.admin_preview_text_size, viewModel.uiState.value.textZoomPercent),
                )
            },
            onGoBack = { activeWebView?.takeIf { it.canGoBack() }?.goBack() },
            onGoForward = { activeWebView?.takeIf { it.canGoForward() }?.goForward() },
            onReload = { activeWebView?.reload() },
            onShareCurrent = {
                ShikorrPlatformActions.shareText(
                    context = context,
                    title = activeWebView?.title,
                    text = null,
                    url = activeWebView?.url ?: uiState.currentUrl,
                )
            },
            onCopyCurrent = {
                ShikorrPlatformActions.copyToClipboard(context, activeWebView?.url ?: uiState.currentUrl)
                viewModel.postMessage(context.getString(R.string.link_copied_message))
            },
            onOpenInBrowser = {
                val uri = Uri.parse(activeWebView?.url ?: uiState.currentUrl)
                if (uri.scheme?.lowercase() == "https") {
                    ShikorrPlatformActions.launchExternalUri(context, uri) { err -> viewModel.postMessage(err) }
                } else {
                    viewModel.postMessage(context.getString(R.string.insecure_http_blocked))
                }
            },
        )
    }

    if (showAlertsSheet) {
        AdminPreviewAlertsSheet(
            uiState = uiState,
            onDismiss = { showAlertsSheet = false },
            onOpenNotificationsPage = { url -> viewModel.openTabUrl(PreviewAdminTab.ALERTS, url) },
            onPinCurrentAsAlerts = {
                if (viewModel.pinCurrentUrlToTab(PreviewAdminTab.ALERTS)) {
                    viewModel.postMessage(
                        context.getString(
                            R.string.admin_preview_pinned_msg,
                            context.getString(R.string.admin_preview_nav_alerts),
                        ),
                    )
                }
            },
        )
    }

    pendingPinTab?.let { targetTab ->
        val label = stringResource(previewTabLabelRes(targetTab))
        AdminPreviewPinSheet(
            tabLabel = label,
            onDismiss = { pendingPinTab = null },
            onPinCurrentPage = {
                if (viewModel.pinCurrentUrlToTab(targetTab)) {
                    viewModel.postMessage(context.getString(R.string.admin_preview_pinned_msg, label))
                }
            },
            onGoDashboard = { viewModel.navigateDashboard() },
        )
    }

    if (showEditUrlDialog) {
        AdminPreviewEditUrlDialog(
            initialUrl = uiState.adminBaseUrl,
            onDismiss = { showEditUrlDialog = false },
            onConfirm = { newUrl ->
                val ok = viewModel.updateAdminBaseUrl(newUrl)
                if (ok) viewModel.postMessage(context.getString(R.string.admin_preview_url_saved))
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
                safelyDestroyPreviewWebView(webView)
            }
            activeWebView = null
            swipeRefreshLayout = null
            onWebViewAttached(null)
        }
    }
}

private fun previewTabLabelRes(tab: PreviewAdminTab): Int = when (tab) {
    PreviewAdminTab.ORDERS -> R.string.admin_preview_nav_orders
    PreviewAdminTab.UPLOAD -> R.string.admin_preview_nav_upload
    PreviewAdminTab.ALERTS -> R.string.admin_preview_nav_alerts
    PreviewAdminTab.DASHBOARD -> R.string.admin_preview_nav_dashboard
    PreviewAdminTab.TOOLS -> R.string.admin_preview_nav_tools
}

private fun safelyDestroyPreviewWebView(webView: WebView) {
    runCatching {
        webView.stopLoading()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.destroy()
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun configureAdminPreviewWebView(
    webView: WebView,
    viewModel: AdminPreviewViewModel,
    isDesktopMode: Boolean,
    defaultUserAgent: String,
    textZoomPercent: Int,
    onLaunchFileChooser: (ValueCallback<Array<Uri>>, WebChromeClient.FileChooserParams?) -> Unit,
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
        userAgentString = if (isDesktopMode) AdminPreviewViewModel.DESKTOP_USER_AGENT else defaultUserAgent
    }
    webView.setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
        ShikorrPlatformActions.startDownload(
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
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            return routePreviewAdminUrl(view, request.url?.toString(), viewModel, isTargetBlank = false)
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            super.onPageStarted(view, url, favicon)
            viewModel.onPageStarted(url)
        }

        override fun onPageCommitVisible(view: WebView?, url: String?) {
            super.onPageCommitVisible(view, url)
            viewModel.onPageCommitVisible()
            viewModel.updateNavigationHistory(view?.canGoBack() == true, view?.canGoForward() == true)
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            runCatching { CookieManager.getInstance().flush() }
            viewModel.onPageFinished(url, view?.title, view?.canGoBack() == true, view?.canGoForward() == true)
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            super.onReceivedError(view, request, error)
            if (request.isForMainFrame && error.errorCode != -999 && error.errorCode != -1) {
                viewModel.onMainFrameError()
            }
        }

        override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: android.net.http.SslError) {
            handler.cancel()
            viewModel.onSslCertificateError()
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            val didCrash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) detail.didCrash() else true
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
                routePreviewAdminUrl(mainView, directHref, viewModel, isTargetBlank = true)
                return false
            }
            val tempWebView = WebView(mainView.context).apply {
                webViewClient = object : WebViewClient() {
                    private var routed = false
                    override fun shouldOverrideUrlLoading(popupView: WebView, request: WebResourceRequest): Boolean {
                        if (!routed) {
                            routed = true
                            routePreviewAdminUrl(mainView, request.url?.toString(), viewModel, isTargetBlank = true)
                            safelyDestroyPreviewWebView(popupView)
                        }
                        return true
                    }
                    override fun onRenderProcessGone(popupView: WebView, detail: RenderProcessGoneDetail): Boolean {
                        safelyDestroyPreviewWebView(popupView)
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

private fun routePreviewAdminUrl(
    mainWebView: WebView,
    rawUrl: String?,
    viewModel: AdminPreviewViewModel,
    isTargetBlank: Boolean,
): Boolean {
    val context = mainWebView.context
    return when (val action = ShikorrConfig.classifyUrl(rawUrl, isInPaymentFlow = false)) {
        is UrlAction.LoadInWebView -> {
            if (isTargetBlank) {
                mainWebView.loadUrl(action.url)
                true
            } else {
                false
            }
        }
        is UrlAction.UpgradeToHttps -> {
            mainWebView.loadUrl(action.httpsUrl)
            true
        }
        is UrlAction.BlockInsecureHttp -> {
            viewModel.postMessage(context.getString(R.string.insecure_http_blocked))
            true
        }
        is UrlAction.ShareViaNativeSheet -> {
            ShikorrPlatformActions.shareText(context, action.title, action.text, action.url)
            true
        }
        is UrlAction.LaunchExternalApp -> {
            ShikorrPlatformActions.launchExternalUri(context, action.uri) { err -> viewModel.postMessage(err) }
            true
        }
        is UrlAction.OpenInExternalBrowser -> {
            ShikorrPlatformActions.launchExternalUri(context, action.uri) { err -> viewModel.postMessage(err) }
            true
        }
    }
}

private fun buildPreviewFileChooserIntent(params: WebChromeClient.FileChooserParams?): Intent {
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

private fun extractPreviewSelectedUris(resultCode: Int, data: Intent?): Array<Uri>? {
    if (resultCode != Activity.RESULT_OK || data == null) return null
    val clipData = data.clipData
    if (clipData != null && clipData.itemCount > 0) {
        val uris = (0 until clipData.itemCount).mapNotNull { clipData.getItemAt(it)?.uri }.toTypedArray()
        return if (uris.isNotEmpty()) uris else null
    }
    return data.data?.let { arrayOf(it) }
}

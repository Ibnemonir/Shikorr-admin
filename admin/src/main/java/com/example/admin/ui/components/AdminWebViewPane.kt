package com.example.admin.ui.components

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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.admin.R
import com.example.admin.ui.AdminLoadFailure
import com.example.admin.ui.AdminUiState
import com.example.admin.ui.AdminViewModel
import com.example.admin.ui.theme.AdminAmber
import com.example.admin.webview.AdminPlatformActions
import com.example.admin.webview.AdminUrlAction
import com.example.admin.webview.AdminWebConfig

private const val TAG = "ShikorrAdminWebView"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AdminWebViewPane(
    uiState: AdminUiState,
    viewModel: AdminViewModel,
    onWebViewAttached: (WebView?) -> Unit,
    onOpenTools: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var activeWebView by remember { mutableStateOf<WebView?>(null) }
    var swipeRefreshLayout by remember { mutableStateOf<SwipeRefreshLayout?>(null) }
    var defaultUserAgent by remember { mutableStateOf<String?>(null) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val callback = pendingFileCallback
        pendingFileCallback = null
        callback?.onReceiveValue(extractSelectedUris(result.resultCode, result.data))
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

    Box(modifier = modifier.fillMaxSize()) {
        if (uiState.failureType != AdminLoadFailure.RENDERER_CRASHED) {
            key(uiState.webViewGeneration) {
                AndroidView(
                    modifier = Modifier.fillMaxSize().testTag("admin_webview"),
                    factory = { ctx ->
                        lateinit var webViewInstance: WebView
                        val swipeLayout = SwipeRefreshLayout(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            setColorSchemeColors(0xFF0F4C3A.toInt(), 0xFFFF9147.toInt())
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

                            configureAdminWebView(
                                webView = this,
                                viewModel = viewModel,
                                isDesktopMode = uiState.isDesktopMode,
                                defaultUserAgent = defaultUserAgent ?: settings.userAgentString,
                                textZoomPercent = uiState.textZoomPercent,
                                onLaunchFileChooser = { callback, params ->
                                    pendingFileCallback?.onReceiveValue(null)
                                    pendingFileCallback = callback
                                    try {
                                        fileChooserLauncher.launch(buildFileChooserIntent(params))
                                    } catch (_: ActivityNotFoundException) {
                                        pendingFileCallback = null
                                        callback.onReceiveValue(null)
                                        viewModel.postMessage(ctx.getString(R.string.external_app_missing))
                                    }
                                },
                                onRendererTerminated = { deadView, didCrash ->
                                    Log.e(TAG, "Admin WebView renderer terminated (didCrash=$didCrash).")
                                    safelyDestroyWebView(deadView)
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
                onOpenTools = onOpenTools,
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
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            return routeAdminUrl(view, request.url?.toString(), viewModel, isTargetBlank = false)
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
            viewModel.onPageFinished(
                url = url,
                title = view?.title,
                canGoBack = view?.canGoBack() == true,
                canGoForward = view?.canGoForward() == true,
            )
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
                routeAdminUrl(mainView, directHref, viewModel, isTargetBlank = true)
                return false
            }
            val tempWebView = WebView(mainView.context).apply {
                webViewClient = object : WebViewClient() {
                    private var routed = false
                    override fun shouldOverrideUrlLoading(popupView: WebView, request: WebResourceRequest): Boolean {
                        if (!routed) {
                            routed = true
                            routeAdminUrl(mainView, request.url?.toString(), viewModel, isTargetBlank = true)
                            safelyDestroyWebView(popupView)
                        }
                        return true
                    }

                    override fun onPageStarted(popupView: WebView?, url: String?, favicon: Bitmap?) {
                        if (!routed && !url.isNullOrBlank() && url != "about:blank") {
                            routed = true
                            routeAdminUrl(mainView, url, viewModel, isTargetBlank = true)
                            popupView?.let { safelyDestroyWebView(it) }
                        }
                    }

                    override fun onRenderProcessGone(popupView: WebView, detail: RenderProcessGoneDetail): Boolean {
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
            .mapNotNull { clipData.getItemAt(it)?.uri }
            .toTypedArray()
        return if (uris.isNotEmpty()) uris else null
    }
    return data.data?.let { arrayOf(it) }
}

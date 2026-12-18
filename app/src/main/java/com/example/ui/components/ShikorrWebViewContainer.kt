package com.example.ui.components

import android.annotation.SuppressLint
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
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.R
import com.example.ui.LoadFailureType
import com.example.ui.ShikorrUiState
import com.example.ui.ShikorrViewModel
import com.example.webview.ShikorrConfig
import com.example.webview.ShikorrJsBridge
import com.example.webview.ShikorrPlatformActions
import com.example.webview.UrlAction

private const val TAG = "ShikorrWebView"

@Composable
fun ShikorrWebViewPane(
    uiState: ShikorrUiState,
    viewModel: ShikorrViewModel,
    lifecycleOwner: LifecycleOwner,
    fileChooserLauncher: ActivityResultLauncher<Intent>,
    getActiveWebView: () -> WebView?,
    onActiveWebViewChanged: (WebView?) -> Unit,
    onSwipeRefreshChanged: (SwipeRefreshLayout?) -> Unit,
    onSetPendingFileCallback: (ValueCallback<Array<Uri>>?) -> Unit,
    onLongPressLink: (String) -> Unit,
) {
    if (uiState.failureType == LoadFailureType.RENDERER_CRASHED) return

    key(uiState.webViewGeneration) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("shikorr_webview"),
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

                    if (uiState.useSoftwareLayerFallback) {
                        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        setRendererPriorityPolicy(
                            WebView.RENDERER_PRIORITY_IMPORTANT,
                            false,
                        )
                    }

                    configureShikorrWebView(
                        webView = this,
                        viewModel = viewModel,
                        onLaunchFileChooser = { callback, params ->
                            onSetPendingFileCallback(callback)
                            val intent = buildFileChooserIntent(params)
                            try {
                                fileChooserLauncher.launch(intent)
                            } catch (_: ActivityNotFoundException) {
                                onSetPendingFileCallback(null)
                                callback.onReceiveValue(null)
                                viewModel.postMessage(ctx.getString(R.string.external_app_missing))
                            }
                        },
                        onLongPressLink = onLongPressLink,
                        onRendererTerminated = { deadView, didCrash ->
                            Log.e(
                                TAG,
                                "WebView renderer terminated (didCrash=$didCrash). Cleaning up instance.",
                            )
                            safelyDestroyWebView(deadView)
                            if (getActiveWebView() === deadView) {
                                onActiveWebViewChanged(null)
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
                    setOnChildScrollUpCallback { _, _ ->
                        webViewInstance.canScrollVertically(-1) || webViewInstance.scrollY > 0
                    }
                    setOnRefreshListener {
                        if (viewModel.uiState.value.isOnline) {
                            webViewInstance.reload()
                        } else {
                            isRefreshing = false
                            viewModel.retry()
                        }
                    }
                }

                onSwipeRefreshChanged(swipeLayout)
                onActiveWebViewChanged(webViewInstance)
                swipeLayout
            },
            update = { swipeLayout ->
                if (!uiState.isLoading && swipeLayout.isRefreshing) {
                    swipeLayout.isRefreshing = false
                }
                swipeLayout.isEnabled =
                    uiState.failureType == LoadFailureType.NONE && !uiState.showBrandOverlay
            },
            onRelease = { releasedSwipeLayout ->
                for (i in 0 until releasedSwipeLayout.childCount) {
                    val child = releasedSwipeLayout.getChildAt(i)
                    if (child is WebView) {
                        safelyDestroyWebView(child)
                        if (getActiveWebView() === child) {
                            onActiveWebViewChanged(null)
                        }
                    }
                }
                onSwipeRefreshChanged(null)
            },
        )
    }
}

fun safelyDestroyWebView(webView: WebView) {
    runCatching {
        webView.stopLoading()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.removeJavascriptInterface(ShikorrJsBridge.BRIDGE_NAME)
        webView.destroy()
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun configureShikorrWebView(
    webView: WebView,
    viewModel: ShikorrViewModel,
    onLaunchFileChooser: (
        callback: ValueCallback<Array<Uri>>,
        params: WebChromeClient.FileChooserParams?,
    ) -> Unit,
    onLongPressLink: (String) -> Unit,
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
    }

    webView.addJavascriptInterface(
        ShikorrJsBridge { title, text, url ->
            webView.post {
                ShikorrPlatformActions.shareText(context, title, text, url ?: webView.url)
            }
        },
        ShikorrJsBridge.BRIDGE_NAME,
    )

    webView.setOnLongClickListener { view ->
        val result = (view as WebView).hitTestResult
        val extra = result.extra
        val isShareableType = result.type == WebView.HitTestResult.SRC_ANCHOR_TYPE ||
            result.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
        if (isShareableType && !extra.isNullOrBlank() && extra.startsWith("https://")) {
            onLongPressLink(extra)
            true
        } else {
            false
        }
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
        override fun shouldOverrideUrlLoading(
            view: WebView,
            request: WebResourceRequest,
        ): Boolean {
            return routeNavigationUrl(
                mainWebView = view,
                rawUrl = request.url?.toString(),
                viewModel = viewModel,
                isTargetBlank = false,
            )
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            super.onPageStarted(view, url, favicon)
            viewModel.onPageStarted(url)
        }

        override fun onPageCommitVisible(view: WebView?, url: String?) {
            super.onPageCommitVisible(view, url)
            viewModel.onPageCommitVisible()
            viewModel.updateCanGoBack(view?.canGoBack() == true)
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            runCatching { CookieManager.getInstance().flush() }
            viewModel.onPageFinished(url, view?.canGoBack() == true)

            val host = runCatching { Uri.parse(url).host }.getOrNull()
            if (ShikorrConfig.isTrustedShikorrHost(host)) {
                view?.evaluateJavascript(ShikorrJsBridge.NAVIGATOR_SHARE_POLYFILL_JS, null)
                view?.evaluateJavascript(ShikorrConfig.DISCOVER_ROUTES_JS) { rawJson ->
                    viewModel.updateDiscoveredRoutes(rawJson)
                }
            }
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

            val hitResult = mainView.hitTestResult
            val directHref = hitResult.extra
            if (!directHref.isNullOrBlank()) {
                routeNavigationUrl(
                    mainWebView = mainView,
                    rawUrl = directHref,
                    viewModel = viewModel,
                    isTargetBlank = true,
                )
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
                            routeNavigationUrl(
                                mainWebView = mainView,
                                rawUrl = request.url?.toString(),
                                viewModel = viewModel,
                                isTargetBlank = true,
                            )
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
                            routeNavigationUrl(
                                mainWebView = mainView,
                                rawUrl = url,
                                viewModel = viewModel,
                                isTargetBlank = true,
                            )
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

private fun routeNavigationUrl(
    mainWebView: WebView,
    rawUrl: String?,
    viewModel: ShikorrViewModel,
    isTargetBlank: Boolean,
): Boolean {
    val context = mainWebView.context
    val isPaymentFlow = viewModel.uiState.value.isInPaymentFlow ||
        ShikorrConfig.isPaymentOrCheckoutUrl(rawUrl)

    return when (val action = ShikorrConfig.classifyUrl(rawUrl, isPaymentFlow)) {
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
            ShikorrPlatformActions.shareText(
                context = context,
                title = mainWebView.title,
                text = action.text,
                url = action.url ?: mainWebView.url,
            )
            true
        }
        is UrlAction.LaunchExternalApp -> {
            ShikorrPlatformActions.launchExternalUri(context, action.uri) { err ->
                viewModel.postMessage(err)
            }
            true
        }
        is UrlAction.OpenInExternalBrowser -> {
            ShikorrPlatformActions.launchExternalUri(context, action.uri) { err ->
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

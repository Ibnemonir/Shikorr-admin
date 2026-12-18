package com.example.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.R
import com.example.ui.components.BrandSplashOverlay
import com.example.ui.components.CartAccountChooserSheet
import com.example.ui.components.CategoriesDirectorySheet
import com.example.ui.components.LongPressLinkSheet
import com.example.ui.components.OfflineOrErrorScreen
import com.example.ui.components.ShikorrBottomBar
import com.example.ui.components.ShikorrNavigationRail
import com.example.ui.components.ShikorrTopBar
import com.example.ui.components.ShikorrWebViewPane
import com.example.ui.components.StoreSettingsSheet
import com.example.ui.components.SupportFab
import com.example.ui.components.SupportHelpSheet
import com.example.ui.components.safelyDestroyWebView
import com.example.ui.theme.ShikorrOrange
import com.example.webview.ShikorrConfig
import com.example.webview.ShikorrPlatformActions
import kotlinx.coroutines.launch

@Composable
fun ShikorrScreen(
    viewModel: ShikorrViewModel,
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
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var longPressedUrl by remember { mutableStateOf<String?>(null) }
    var lastBackPressMs by remember { mutableLongStateOf(0L) }

    var showCategoriesSheet by remember { mutableStateOf(false) }
    var showSupportSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showCartAccountSheet by remember { mutableStateOf(false) }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val callback = pendingFileCallback
        pendingFileCallback = null
        if (callback == null) return@rememberLauncherForActivityResult
        callback.onReceiveValue(extractSelectedUris(result.resultCode, result.data))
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
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = true) {
        val webView = activeWebView
        if (uiState.failureType == LoadFailureType.NONE && webView != null && webView.canGoBack()) {
            webView.goBack()
        } else {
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

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ShikorrUiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is ShikorrUiEvent.NavigateToUrl -> {
                    activeWebView?.loadUrl(event.url)
                }
                is ShikorrUiEvent.EvaluateNavigationScript -> {
                    activeWebView?.evaluateJavascript(event.script, null)
                }
                is ShikorrUiEvent.ReloadCurrentPage -> {
                    val webView = activeWebView
                    if (webView != null) {
                        if (webView.url.isNullOrBlank()) {
                            webView.loadUrl(uiState.currentUrl)
                        } else {
                            webView.reload()
                        }
                    }
                }
                is ShikorrUiEvent.ClearWebViewCache -> {
                    activeWebView?.clearCache(true)
                }
            }
        }
    }

    val handleTabSelection: (StoreNavTab) -> Unit = { tab ->
        when (tab) {
            StoreNavTab.CATEGORIES -> {
                viewModel.selectNavTab(StoreNavTab.CATEGORIES)
                showCategoriesSheet = true
            }
            StoreNavTab.CART_ACCOUNT -> {
                viewModel.selectNavTab(StoreNavTab.CART_ACCOUNT)
                showCartAccountSheet = true
            }
            else -> viewModel.selectNavTab(tab)
        }
    }

    val callHotline: () -> Unit = {
        ShikorrPlatformActions.launchExternalUri(
            context = context,
            uri = Uri.parse(ShikorrConfig.HOTLINE_TEL_URI),
        ) { err -> viewModel.postMessage(err) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                ShikorrNavigationRail(
                    activeTab = uiState.activeTab,
                    onSelectTab = handleTabSelection,
                    onOpenSupport = { showSupportSheet = true },
                    modifier = Modifier.fillMaxHeight(),
                )
            }

            Scaffold(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                topBar = {
                    ShikorrTopBar(
                        onReload = { viewModel.reloadPage() },
                        onShare = {
                            ShikorrPlatformActions.shareText(
                                context = context,
                                title = activeWebView?.title,
                                text = activeWebView?.title,
                                url = activeWebView?.url ?: uiState.currentUrl,
                            )
                        },
                        onOpenSettings = { showSettingsSheet = true },
                    )
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        ShikorrBottomBar(
                            activeTab = uiState.activeTab,
                            onSelectTab = handleTabSelection,
                        )
                    }
                },
                floatingActionButton = {
                    if (!useNavigationRail && !uiState.showBrandOverlay) {
                        SupportFab(onClick = { showSupportSheet = true })
                    }
                },
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                    )
                },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .windowInsetsPadding(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal),
                        )
                        .imePadding(),
                ) {
                    ShikorrWebViewPane(
                        uiState = uiState,
                        viewModel = viewModel,
                        lifecycleOwner = lifecycleOwner,
                        fileChooserLauncher = fileChooserLauncher,
                        getActiveWebView = { activeWebView },
                        onActiveWebViewChanged = { webView ->
                            activeWebView = webView
                            onWebViewAttached(webView)
                        },
                        onSwipeRefreshChanged = { layout -> swipeRefreshLayout = layout },
                        onSetPendingFileCallback = { callback ->
                            pendingFileCallback?.onReceiveValue(null)
                            pendingFileCallback = callback
                        },
                        onLongPressLink = { url -> longPressedUrl = url },
                    )

                    if (uiState.failureType != LoadFailureType.NONE) {
                        OfflineOrErrorScreen(
                            failureType = uiState.failureType,
                            onRetry = { viewModel.retry() },
                            onGoHome = { viewModel.navigateHome() },
                            onCallHotline = callHotline,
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
                                .height(3.dp)
                                .testTag("page_loading_progress"),
                            color = ShikorrOrange,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            }
        }

        BrandSplashOverlay(visible = uiState.showBrandOverlay)
    }

    if (showCategoriesSheet) {
        CategoriesDirectorySheet(
            onDismiss = { showCategoriesSheet = false },
            onSearch = { query -> viewModel.searchStore(query) },
            onSelectCategory = { category -> viewModel.openCategory(category) },
        )
    }

    if (showSupportSheet) {
        SupportHelpSheet(
            onDismiss = { showSupportSheet = false },
            onCallHotline = callHotline,
            onTrackOrder = { viewModel.openTrackOrder() },
            onOpenFlashSales = { viewModel.openFlashSales() },
        )
    }

    if (showCartAccountSheet) {
        CartAccountChooserSheet(
            onDismiss = { showCartAccountSheet = false },
            onOpenCart = { viewModel.openCartCheckout() },
            onOpenAccount = { viewModel.openLoginAccount() },
        )
    }

    if (showSettingsSheet) {
        StoreSettingsSheet(
            themeMode = uiState.themeMode,
            onSelectTheme = { mode -> viewModel.setThemeMode(mode) },
            onClearCache = { viewModel.clearCache() },
            onOpenInBrowser = {
                val target = activeWebView?.url ?: uiState.currentUrl
                val uri = Uri.parse(target)
                if (uri.scheme?.lowercase() == "https") {
                    ShikorrPlatformActions.launchExternalUri(context, uri) { err ->
                        viewModel.postMessage(err)
                    }
                } else {
                    viewModel.postMessage(context.getString(R.string.insecure_http_blocked))
                }
            },
            onDismiss = { showSettingsSheet = false },
        )
    }

    longPressedUrl?.let { targetUrl ->
        LongPressLinkSheet(
            url = targetUrl,
            onDismiss = { longPressedUrl = null },
            onShare = { url ->
                ShikorrPlatformActions.shareText(
                    context = context,
                    title = activeWebView?.title,
                    text = activeWebView?.title,
                    url = url,
                )
            },
            onCopy = { url ->
                ShikorrPlatformActions.copyToClipboard(context, url)
                viewModel.postMessage(context.getString(R.string.link_copied_message))
            },
            onOpenBrowser = { url ->
                val uri = Uri.parse(url)
                if (uri.scheme?.lowercase() == "https") {
                    ShikorrPlatformActions.launchExternalUri(context, uri) { error ->
                        viewModel.postMessage(error)
                    }
                } else {
                    viewModel.postMessage(context.getString(R.string.insecure_http_blocked))
                }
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

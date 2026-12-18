package com.example.admin

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.admin.notifications.AdminNotificationManager
import com.example.admin.ui.AdminScreen
import com.example.admin.ui.AdminViewModel
import com.example.admin.ui.theme.ShikorrAdminTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AdminViewModel by viewModels()
    private var attachedWebView: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        splashScreen.setKeepOnScreenCondition { viewModel.uiState.value.showSystemSplash }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0xFF0F4C3A.toInt()),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE),
        )

        AdminNotificationManager.createChannels(this)

        if (savedInstanceState != null) {
            viewModel.webViewSavedState = savedInstanceState.getBundle(KEY_ADMIN_WEBVIEW_STATE)
        } else {
            val targetUrl = AdminNotificationManager.extractTargetUrl(intent)
            viewModel.applyDeepLinkUrl(targetUrl)
        }

        setContent {
            ShikorrAdminTheme {
                AdminScreen(
                    viewModel = viewModel,
                    onWebViewAttached = { webView -> attachedWebView = webView },
                    onExitApp = { finish() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val targetUrl = AdminNotificationManager.extractTargetUrl(intent)
        viewModel.applyDeepLinkUrl(targetUrl)
    }

    override fun onResume() {
        super.onResume()
        attachedWebView?.onResume()
    }

    override fun onPause() {
        attachedWebView?.onPause()
        runCatching { CookieManager.getInstance().flush() }
        super.onPause()
    }

    override fun onStop() {
        runCatching { CookieManager.getInstance().flush() }
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val webViewBundle = Bundle()
        attachedWebView?.saveState(webViewBundle)
        if (!webViewBundle.isEmpty) {
            outState.putBundle(KEY_ADMIN_WEBVIEW_STATE, webViewBundle)
        }
    }

    companion object {
        private const val KEY_ADMIN_WEBVIEW_STATE = "shikorr_admin_webview_state"
    }
}

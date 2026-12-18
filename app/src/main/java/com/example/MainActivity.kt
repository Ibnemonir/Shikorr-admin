package com.example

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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.ShikorrAiRepository
import com.example.data.HubRepository
import com.example.data.StorePreferences
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutHub
import com.example.notifications.NotificationChannelManager
import com.example.notifications.NotificationRouter
import com.example.ui.HubViewModel
import com.example.ui.ShikorrScreen
import com.example.ui.ShikorrViewModel
import com.example.ui.hub.HubAuthScreen
import com.example.ui.hub.HubPinLockScreen
import com.example.ui.hub.HubScaffoldScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ShikorrForest
import com.example.ui.theme.ShikorrTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {

    private val storeViewModel: ShikorrViewModel by viewModels()
    private var attachedWebView: WebView? = null
    private lateinit var storePreferences: StorePreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // MUST execute before any ViewModel creation, setContent, or Firebase calls.
        configureAppCheck(this, intent)

        storePreferences = StorePreferences(this)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0xFF0F4C3A.toInt()),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE),
        )

        NotificationChannelManager.createChannels(this)

        if (savedInstanceState != null) {
            storeViewModel.webViewSavedState = savedInstanceState.getBundle(KEY_WEBVIEW_STATE)
        } else {
            val initialDeepLink = NotificationRouter.extractTargetUrl(intent)
            storeViewModel.applyInitialOrDeepLinkUrl(initialDeepLink)
        }

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember { CredentialManager.create(context) }

            val storeUiState by storeViewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (storeUiState.themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
            var showStoreMode by rememberSaveable { mutableStateOf(false) }
            var pinEnabled by remember { mutableStateOf(storePreferences.getPinHash() != null) }
            var isPinUnlocked by rememberSaveable { mutableStateOf(storePreferences.getPinHash() == null) }

            DisposableEffect(Unit) {
                val authListener = FirebaseAuth.AuthStateListener { auth ->
                    val user = auth.currentUser
                    val previousUid = currentUser?.uid
                    currentUser = user
                    if (user == null) {
                        isPinUnlocked = storePreferences.getPinHash() == null
                    } else if (previousUid != null && previousUid != user.uid) {
                        isPinUnlocked = storePreferences.getPinHash() == null
                    }
                }
                Firebase.auth.addAuthStateListener(authListener)
                onDispose {
                    Firebase.auth.removeAuthStateListener(authListener)
                }
            }

            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(0xFF0F4C3A.toInt()),
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(0xFF111924.toInt())
                    } else {
                        SystemBarStyle.light(Color.WHITE, Color.WHITE)
                    },
                )
            }

            val cycleTheme: () -> Unit = {
                val next = when (storeUiState.themeMode) {
                    AppThemeMode.SYSTEM -> AppThemeMode.LIGHT
                    AppThemeMode.LIGHT -> AppThemeMode.DARK
                    AppThemeMode.DARK -> AppThemeMode.SYSTEM
                }
                storeViewModel.setThemeMode(next)
            }

            val performSignOut: () -> Unit = {
                signOutHub(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = {
                        currentUser = null
                        showStoreMode = false
                        isPinUnlocked = storePreferences.getPinHash() == null
                    },
                )
            }

            ShikorrTheme(darkTheme = darkTheme) {
                if (showStoreMode) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp
                        Box(modifier = Modifier.fillMaxSize()) {
                            ShikorrScreen(
                                viewModel = storeViewModel,
                                onWebViewAttached = { webView -> attachedWebView = webView },
                                onExitApp = { showStoreMode = false },
                            )
                            Surface(
                                onClick = { showStoreMode = false },
                                shape = RoundedCornerShape(24.dp),
                                color = ShikorrForest,
                                contentColor = androidx.compose.ui.graphics.Color.White,
                                shadowElevation = 6.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .navigationBarsPadding()
                                    .padding(
                                        start = if (useRail) 96.dp else 16.dp,
                                        bottom = if (useRail) 20.dp else 96.dp,
                                    )
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("return_to_hub_button"),
                            ) {
                                androidx.compose.foundation.layout.Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = "Return to Hub",
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "হাব-এ ফিরুন",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val user = currentUser
                    if (user == null) {
                        HubAuthScreen(
                            onAuthSuccess = {
                                currentUser = Firebase.auth.currentUser
                                isPinUnlocked = storePreferences.getPinHash() == null
                            },
                            onBrowseCustomerStore = { showStoreMode = true },
                        )
                    } else if (pinEnabled && !isPinUnlocked) {
                        HubPinLockScreen(
                            onVerifyPin = { entered -> storePreferences.verifyPin(entered) },
                            onUnlocked = { isPinUnlocked = true },
                            onSignOut = performSignOut,
                        )
                    } else {
                        val uid = user.uid
                        key(uid) {
                            val hubViewModel: HubViewModel = viewModel(
                                key = uid,
                                factory = viewModelFactory {
                                    initializer {
                                        HubViewModel(
                                            repository = HubRepository(applicationContext),
                                            aiRepository = ShikorrAiRepository(),
                                            preferences = storePreferences,
                                        )
                                    }
                                },
                            )
                            HubScaffoldScreen(
                                hubViewModel = hubViewModel,
                                userEmail = user.email,
                                themeMode = storeUiState.themeMode,
                                pinEnabled = pinEnabled,
                                onCycleTheme = cycleTheme,
                                onSavePin = { newPin ->
                                    storePreferences.setPin(newPin)
                                    val enabled = storePreferences.getPinHash() != null
                                    pinEnabled = enabled
                                    if (!enabled) isPinUnlocked = true
                                },
                                onLockNow = {
                                    if (pinEnabled) isPinUnlocked = false
                                },
                                onSignOut = performSignOut,
                                onOpenStorefront = { showStoreMode = true },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val deepLinkUrl = NotificationRouter.extractTargetUrl(intent)
        storeViewModel.applyInitialOrDeepLinkUrl(deepLinkUrl)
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
            outState.putBundle(KEY_WEBVIEW_STATE, webViewBundle)
        }
    }

    companion object {
        private const val KEY_WEBVIEW_STATE = "shikorr_webview_state"
    }
}

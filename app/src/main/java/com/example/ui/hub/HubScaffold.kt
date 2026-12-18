package com.example.ui.hub

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.HubNotification
import com.example.data.OrderRecord
import com.example.ui.HubDataState
import com.example.ui.HubViewModel
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ShikorrForest
import com.example.ui.theme.ShikorrLogoBg
import com.example.ui.theme.ShikorrOrange

enum class HubTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    ORDERS("অর্ডার", Icons.Filled.ShoppingBag, Icons.Outlined.ShoppingBag, "hub_tab_orders"),
    EXPENSES("খরচ/লাভ", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "hub_tab_expenses"),
    AI_AGENT("AI এজেন্ট", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "hub_tab_ai"),
    TOOLS("টুলস", Icons.Filled.Build, Icons.Outlined.Build, "hub_tab_tools"),
    STORE("স্টোর", Icons.Filled.Storefront, Icons.Outlined.Storefront, "hub_tab_store"),
}

@Composable
fun HubScaffoldScreen(
    hubViewModel: HubViewModel,
    userEmail: String?,
    themeMode: AppThemeMode,
    pinEnabled: Boolean,
    onCycleTheme: () -> Unit,
    onSavePin: (String?) -> Unit,
    onLockNow: () -> Unit,
    onSignOut: () -> Unit,
    onOpenStorefront: () -> Unit,
) {
    var activeTab by remember { mutableStateOf(HubTab.ORDERS) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val ordersState by hubViewModel.ordersState.collectAsStateWithLifecycle()
    val expensesState by hubViewModel.expensesState.collectAsStateWithLifecycle()
    val notificationsState by hubViewModel.notificationsState.collectAsStateWithLifecycle()
    val auditLogsState by hubViewModel.auditLogsState.collectAsStateWithLifecycle()
    val savedRepliesState by hubViewModel.savedRepliesState.collectAsStateWithLifecycle()
    val captionsState by hubViewModel.captionsState.collectAsStateWithLifecycle()
    val activeHandler by hubViewModel.activeHandler.collectAsStateWithLifecycle()

    val notifications = (notificationsState as? HubDataState.Success)?.data.orEmpty()
    val unreadCount = remember(notifications) { notifications.count { !it.readState } }
    val totalRevenue = remember(ordersState) {
        ((ordersState as? HubDataState.Success)?.data ?: emptyList<OrderRecord>())
            .filter { it.status != "RETURNED" }
            .sumOf { it.totalAmount }
    }

    LaunchedEffect(hubViewModel) {
        hubViewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val handleTabClick: (HubTab) -> Unit = { tab ->
        if (tab == HubTab.STORE) {
            onOpenStorefront()
        } else {
            activeTab = tab
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    header = {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ShikorrLogoBg,
                            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp).size(42.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_shikorr_logo),
                                contentDescription = "Shikorr Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                            )
                        }
                    },
                    modifier = Modifier.fillMaxHeight().testTag("hub_navigation_rail"),
                ) {
                    HubTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { handleTabClick(tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                )
                            },
                            label = { Text(tab.label, fontSize = 11.sp, maxLines = 1) },
                            modifier = Modifier.testTag(tab.testTag),
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                topBar = {
                    HubTopBar(
                        activeHandler = activeHandler,
                        unreadCount = unreadCount,
                        themeMode = themeMode,
                        onOpenNotifications = { showNotificationsSheet = true },
                        onCycleTheme = onCycleTheme,
                        onSignOut = onSignOut,
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 6.dp,
                            windowInsets = WindowInsets.navigationBars,
                            modifier = Modifier.testTag("hub_bottom_bar"),
                        ) {
                            HubTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { handleTabClick(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    ),
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }
                },
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    when (activeTab) {
                        HubTab.ORDERS -> OrdersScreen(
                            ordersState = ordersState,
                            expensesState = expensesState,
                            activeHandler = activeHandler,
                            onAddOrder = { hubViewModel.addOrder(it) },
                            onUpdateStatus = { o, s, t -> hubViewModel.updateOrderStatus(o, s, t) },
                            onDeleteOrder = { hubViewModel.deleteOrder(it) },
                            onShowMessage = { hubViewModel.emitMessage(it) },
                        )
                        HubTab.EXPENSES -> ExpensesScreen(
                            totalRevenue = totalRevenue,
                            expensesState = expensesState,
                            onAddExpense = { hubViewModel.addExpense(it) },
                            onDeleteExpense = { hubViewModel.deleteExpense(it) },
                            onShowMessage = { hubViewModel.emitMessage(it) },
                        )
                        HubTab.AI_AGENT -> AiAgentScreen(
                            hubViewModel = hubViewModel,
                            captionsState = captionsState,
                        )
                        HubTab.TOOLS, HubTab.STORE -> ToolsAndHubScreen(
                            activeHandler = activeHandler,
                            userEmail = userEmail,
                            savedRepliesState = savedRepliesState,
                            auditLogsState = auditLogsState,
                            pinEnabled = pinEnabled,
                            onSelectHandler = { hubViewModel.setActiveHandler(it) },
                            onAddReply = { t, b -> hubViewModel.addSavedReply(t, b) },
                            onDeleteReply = { hubViewModel.deleteSavedReply(it) },
                            onSavePin = onSavePin,
                            onLockNow = onLockNow,
                            onOpenStorefront = onOpenStorefront,
                            onShowMessage = { hubViewModel.emitMessage(it) },
                        )
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        NotificationCenterSheet(
            notifications = notifications,
            onDismiss = { showNotificationsSheet = false },
            onMarkRead = { hubViewModel.markNotificationRead(it) },
            onMarkAllRead = {
                hubViewModel.markAllNotificationsRead(notifications.filter { !it.readState }.map { it.id })
            },
            onSendTestAlert = { hubViewModel.triggerTestNotification() },
        )
    }
}

@Composable
private fun HubTopBar(
    activeHandler: String,
    unreadCount: Int,
    themeMode: AppThemeMode,
    onOpenNotifications: () -> Unit,
    onCycleTheme: () -> Unit,
    onSignOut: () -> Unit,
) {
    Surface(
        color = ShikorrForest,
        contentColor = Color.White,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ShikorrLogoBg,
                modifier = Modifier.size(38.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_shikorr_logo),
                    contentDescription = "Shikorr Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Shikorr Hub v3",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = activeHandler,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier.testTag("hub_notifications_button"),
            ) {
                BadgedBox(
                    badge = {
                        if (unreadCount > 0) {
                            Badge(containerColor = ShikorrOrange, contentColor = Color.Black) {
                                Text(unreadCount.coerceAtMost(99).toString())
                            }
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = "Notifications",
                        tint = Color.White,
                    )
                }
            }
            IconButton(
                onClick = onCycleTheme,
                modifier = Modifier.testTag("hub_theme_button"),
            ) {
                Icon(
                    imageVector = if (themeMode == AppThemeMode.DARK) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = "Switch Theme",
                    tint = Color.White,
                )
            }
            IconButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("hub_signout_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Logout,
                    contentDescription = "Sign Out",
                    tint = Color.White,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationCenterSheet(
    notifications: List<HubNotification>,
    onDismiss: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onSendTestAlert: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("নোটিফিকেশন সেন্টার", style = MaterialTheme.typography.titleLarge)
                Row {
                    TextButton(onClick = onSendTestAlert) { Text("টেস্ট") }
                    TextButton(onClick = onMarkAllRead) {
                        Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("সব পড়া")
                    }
                }
            }
            HorizontalDivider()
            if (notifications.isEmpty()) {
                Text(
                    text = "এখনো কোনো নোটিফিকেশন নেই। নতুন অর্ডার বা স্ট্যাটাস পরিবর্তনে এখানে অ্যালার্ট আসবে।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 360.dp),
                ) {
                    items(notifications, key = { it.id }) { alert ->
                        Surface(
                            color = if (alert.readState) MaterialTheme.colorScheme.surfaceVariant
                            else MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { if (!alert.readState) onMarkRead(alert.id) },
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = alert.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = alert.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

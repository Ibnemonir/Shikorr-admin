package com.example.admin.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.admin.R
import com.example.admin.ui.AdminLoadFailure
import com.example.admin.ui.AdminTab
import com.example.admin.ui.AdminUiState
import com.example.admin.ui.theme.AdminAmber
import com.example.admin.ui.theme.AdminForest
import com.example.admin.ui.theme.AdminGreen

@Composable
fun AdminBrandSplashOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(AdminForest, AdminGreen),
                    ),
                )
                .testTag("admin_brand_splash"),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(24.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = AdminForest,
                    shadowElevation = 10.dp,
                    modifier = Modifier.size(144.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_shikorr_admin_logo),
                        contentDescription = stringResource(R.string.admin_logo_desc),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    )
                }
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.loading_admin_message),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.88f),
                )
                Spacer(modifier = Modifier.height(24.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .width(180.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = AdminAmber,
                    trackColor = Color.White.copy(alpha = 0.25f),
                )
            }
        }
    }
}

@Composable
fun AdminTopHeaderBar(
    uiState: AdminUiState,
    onReload: () -> Unit,
    onToggleDesktop: () -> Unit,
    onCycleZoom: () -> Unit,
    onOpenTools: () -> Unit,
) {
    Surface(
        color = AdminForest,
        contentColor = Color.White,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_top_bar"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_shikorr_admin_logo),
                contentDescription = stringResource(R.string.admin_logo_desc),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = AdminAmber,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = uiState.pageTitle.ifBlank { stringResource(R.string.admin_subtitle) },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            FilledTonalIconButton(
                onClick = onToggleDesktop,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (uiState.isDesktopMode) AdminAmber else Color.White.copy(alpha = 0.14f),
                    contentColor = if (uiState.isDesktopMode) Color.Black else Color.White,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("top_desktop_toggle"),
            ) {
                Icon(
                    imageVector = if (uiState.isDesktopMode) Icons.Outlined.Computer else Icons.Outlined.PhoneAndroid,
                    contentDescription = stringResource(
                        if (uiState.isDesktopMode) R.string.action_desktop_mode else R.string.action_mobile_mode,
                    ),
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            FilledTonalIconButton(
                onClick = onCycleZoom,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color.White.copy(alpha = 0.14f),
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("top_zoom_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.FormatSize,
                    contentDescription = stringResource(R.string.action_text_size, uiState.textZoomPercent),
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            FilledTonalIconButton(
                onClick = onReload,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color.White.copy(alpha = 0.14f),
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("top_reload_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.action_reload),
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            FilledTonalIconButton(
                onClick = onOpenTools,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color.White.copy(alpha = 0.14f),
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("top_tools_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = stringResource(R.string.nav_tools),
                )
            }
        }
    }
}

@Composable
fun AdminBottomBar(
    activeTab: AdminTab,
    onSelectTab: (AdminTab) -> Unit,
) {
    Surface(
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .navigationBarsPadding()
                .testTag("admin_bottom_bar"),
        ) {
            val itemColors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            NavigationBarItem(
                selected = activeTab == AdminTab.DASHBOARD,
                onClick = { onSelectTab(AdminTab.DASHBOARD) },
                icon = {
                    Icon(
                        imageVector = if (activeTab == AdminTab.DASHBOARD) Icons.Filled.Dashboard else Icons.Outlined.Dashboard,
                        contentDescription = stringResource(R.string.nav_dashboard),
                        modifier = Modifier.size(26.dp),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.nav_dashboard),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("nav_tab_dashboard"),
            )

            NavigationBarItem(
                selected = activeTab == AdminTab.ORDERS,
                onClick = { onSelectTab(AdminTab.ORDERS) },
                icon = {
                    Icon(
                        imageVector = if (activeTab == AdminTab.ORDERS) Icons.Filled.ShoppingBag else Icons.Outlined.ShoppingBag,
                        contentDescription = stringResource(R.string.nav_orders),
                        modifier = Modifier.size(26.dp),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.nav_orders),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("nav_tab_orders"),
            )

            NavigationBarItem(
                selected = activeTab == AdminTab.UPLOAD,
                onClick = { onSelectTab(AdminTab.UPLOAD) },
                icon = {
                    Icon(
                        imageVector = if (activeTab == AdminTab.UPLOAD) Icons.Filled.AddBox else Icons.Outlined.AddBox,
                        contentDescription = stringResource(R.string.nav_upload),
                        modifier = Modifier.size(26.dp),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.nav_upload),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("nav_tab_upload"),
            )

            NavigationBarItem(
                selected = activeTab == AdminTab.ALERTS,
                onClick = { onSelectTab(AdminTab.ALERTS) },
                icon = {
                    Icon(
                        imageVector = if (activeTab == AdminTab.ALERTS) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                        contentDescription = stringResource(R.string.nav_notifications),
                        modifier = Modifier.size(26.dp),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.nav_notifications),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("nav_tab_alerts"),
            )

            NavigationBarItem(
                selected = activeTab == AdminTab.TOOLS,
                onClick = { onSelectTab(AdminTab.TOOLS) },
                icon = {
                    Icon(
                        imageVector = if (activeTab == AdminTab.TOOLS) Icons.Filled.Tune else Icons.Outlined.Tune,
                        contentDescription = stringResource(R.string.nav_tools),
                        modifier = Modifier.size(26.dp),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.nav_tools),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("nav_tab_tools"),
            )
        }
    }
}

@Composable
fun AdminOfflineOrErrorScreen(
    failureType: AdminLoadFailure,
    onRetry: () -> Unit,
    onGoDashboard: () -> Unit,
    onOpenTools: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (icon, titleRes, subtitleRes) = when (failureType) {
        AdminLoadFailure.OFFLINE -> Triple(
            Icons.Outlined.CloudOff,
            R.string.offline_title,
            R.string.offline_subtitle,
        )
        AdminLoadFailure.SSL_ERROR -> Triple(
            Icons.Outlined.GppBad,
            R.string.ssl_error_title,
            R.string.ssl_error_subtitle,
        )
        AdminLoadFailure.PAGE_ERROR,
        AdminLoadFailure.RENDERER_CRASHED,
        AdminLoadFailure.NONE,
        -> Triple(
            Icons.Outlined.ErrorOutline,
            R.string.page_error_title,
            R.string.page_error_subtitle,
        )
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_error_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(92.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = stringResource(titleRes),
                            tint = if (failureType == AdminLoadFailure.SSL_ERROR) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.size(44.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(subtitleRes),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("admin_retry_button"),
                ) {
                    Icon(imageVector = Icons.Outlined.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.action_retry),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = onGoDashboard,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("admin_home_button"),
                    ) {
                        Icon(imageVector = Icons.Outlined.Home, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_go_dashboard),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenTools,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("admin_error_tools_button"),
                    ) {
                        Icon(imageVector = Icons.Outlined.Tune, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.nav_tools),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminToolsBottomSheet(
    uiState: AdminUiState,
    onDismiss: () -> Unit,
    onEditAdminUrl: () -> Unit,
    onPinTab: (AdminTab) -> Unit,
    onToggleDesktop: () -> Unit,
    onCycleZoom: () -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onReload: () -> Unit,
    onShareCurrent: () -> Unit,
    onCopyCurrent: () -> Unit,
    onOpenInBrowser: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("admin_tools_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.tools_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Navigation Quick Row (Large Touch Targets)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilledTonalButton(
                    onClick = {
                        onGoBack()
                        onDismiss()
                    },
                    enabled = uiState.canGoBack,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("tools_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_go_back), maxLines = 1)
                }

                FilledTonalButton(
                    onClick = {
                        onGoForward()
                        onDismiss()
                    },
                    enabled = uiState.canGoForward,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("tools_forward_button"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_go_forward), maxLines = 1)
                }

                FilledTonalButton(
                    onClick = {
                        onReload()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("tools_reload_button"),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_reload), maxLines = 1)
                }
            }

            // Display & Large Readability Card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(
                        text = stringResource(R.string.display_controls_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                    ListItem(
                        headlineContent = {
                            Text(
                                stringResource(R.string.action_desktop_mode),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        supportingContent = {
                            Text(stringResource(R.string.desktop_mode_desc))
                        },
                        leadingContent = {
                            Icon(Icons.Outlined.Computer, contentDescription = null)
                        },
                        trailingContent = {
                            Switch(
                                checked = uiState.isDesktopMode,
                                onCheckedChange = { onToggleDesktop() },
                                modifier = Modifier.testTag("tools_desktop_switch"),
                            )
                        },
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = {
                            Text(
                                stringResource(R.string.action_text_size, uiState.textZoomPercent),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        leadingContent = {
                            Icon(Icons.Outlined.FormatSize, contentDescription = null)
                        },
                        modifier = Modifier
                            .clickable { onCycleZoom() }
                            .minimumInteractiveComponentSize()
                            .testTag("tools_zoom_item"),
                    )
                }
            }

            // Admin URL + Pinned Shortcuts Card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(
                        text = stringResource(R.string.pinned_shortcuts_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                    ListItem(
                        headlineContent = {
                            Text(
                                stringResource(R.string.admin_login_url_label),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        supportingContent = {
                            Text(
                                text = uiState.adminBaseUrl,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingContent = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        modifier = Modifier
                            .clickable {
                                onDismiss()
                                onEditAdminUrl()
                            }
                            .minimumInteractiveComponentSize()
                            .testTag("tools_edit_admin_url"),
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.pin_for_orders)) },
                        supportingContent = uiState.ordersUrl?.let {
                            { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        },
                        leadingContent = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                        modifier = Modifier
                            .clickable {
                                onPinTab(AdminTab.ORDERS)
                                onDismiss()
                            }
                            .minimumInteractiveComponentSize()
                            .testTag("tools_pin_orders"),
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.pin_for_upload)) },
                        supportingContent = uiState.uploadUrl?.let {
                            { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        },
                        leadingContent = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                        modifier = Modifier
                            .clickable {
                                onPinTab(AdminTab.UPLOAD)
                                onDismiss()
                            }
                            .minimumInteractiveComponentSize()
                            .testTag("tools_pin_upload"),
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.pin_for_notifications)) },
                        supportingContent = uiState.notificationsUrl?.let {
                            { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        },
                        leadingContent = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                        modifier = Modifier
                            .clickable {
                                onPinTab(AdminTab.ALERTS)
                                onDismiss()
                            }
                            .minimumInteractiveComponentSize()
                            .testTag("tools_pin_alerts"),
                    )
                }
            }

            // Share & Browser Actions
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = {
                        onShareCurrent()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("tools_share_button"),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_share_link), maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        onCopyCurrent()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("tools_copy_button"),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_copy_link), maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = {
                    onOpenInBrowser()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("tools_browser_button"),
            ) {
                Icon(Icons.Outlined.OpenInBrowser, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_open_in_browser))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminNotificationSheet(
    uiState: AdminUiState,
    onDismiss: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSendTestAlert: () -> Unit,
    onOpenNotificationsPage: (String) -> Unit,
    onPinCurrentAsAlerts: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("admin_notifications_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.notifications_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (uiState.hasNotificationPermission) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (uiState.hasNotificationPermission) {
                                R.string.notifications_permission_granted
                            } else {
                                R.string.notifications_permission_needed
                            },
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                    )

                    if (!uiState.hasNotificationPermission) {
                        Button(
                            onClick = onRequestNotificationPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("enable_notifications_button"),
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.enable_notifications_btn),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    } else {
                        Button(
                            onClick = onSendTestAlert,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("send_test_alert_button"),
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.send_test_notification_btn),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            }

            val pinnedUrl = uiState.notificationsUrl
            if (pinnedUrl != null) {
                FilledTonalButton(
                    onClick = {
                        onOpenNotificationsPage(pinnedUrl)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("open_laravel_alerts_button"),
                ) {
                    Text(
                        text = stringResource(R.string.open_web_notifications_btn),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            } else {
                OutlinedButton(
                    onClick = {
                        onPinCurrentAsAlerts()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("pin_current_alerts_button"),
                ) {
                    Icon(Icons.Outlined.PushPin, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.pin_for_notifications))
                }
            }

            Text(
                text = stringResource(R.string.laravel_fcm_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinShortcutPromptSheet(
    tabLabel: String,
    onDismiss: () -> Unit,
    onPinCurrentPage: () -> Unit,
    onGoDashboard: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("pin_shortcut_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.shortcut_not_pinned_title, tabLabel),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(R.string.shortcut_not_pinned_body, tabLabel),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = {
                    onPinCurrentPage()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("pin_current_page_confirm"),
            ) {
                Icon(Icons.Outlined.PushPin, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.pin_current_page),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            OutlinedButton(
                onClick = {
                    onGoDashboard()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("pin_go_dashboard"),
            ) {
                Icon(Icons.Outlined.Home, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.open_dashboard_first))
            }
        }
    }
}

@Composable
fun EditAdminUrlDialog(
    initialUrl: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Boolean,
) {
    var text by remember(initialUrl) { mutableStateOf(initialUrl) }
    var isInvalid by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.admin_login_url_label),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        isInvalid = false
                    },
                    singleLine = true,
                    isError = isInvalid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_url_input"),
                )
                if (isInvalid) {
                    Text(
                        text = stringResource(R.string.invalid_admin_url),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (onConfirm(text)) {
                        onDismiss()
                    } else {
                        isInvalid = true
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_admin_url_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

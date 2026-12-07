package com.example.ui.components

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
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatSize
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AdminPreviewUiState
import com.example.ui.PreviewAdminTab
import com.example.ui.theme.ShikorrAdminForest
import com.example.ui.theme.ShikorrAmber
import com.example.ui.theme.ShikorrGreen

@Composable
fun AdminPreviewSplashOverlay(visible: Boolean) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(ShikorrAdminForest, ShikorrGreen)))
                .testTag("admin_preview_splash"),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = ShikorrAdminForest,
                    shadowElevation = 10.dp,
                    modifier = Modifier.size(136.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_shikorr_logo),
                        contentDescription = stringResource(R.string.shikorr_logo_content_description),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.admin_preview_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.admin_preview_loading),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.88f),
                )
                Spacer(modifier = Modifier.height(22.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .width(180.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = ShikorrAmber,
                    trackColor = Color.White.copy(alpha = 0.25f),
                )
            }
        }
    }
}

@Composable
fun AdminPreviewTopBar(
    uiState: AdminPreviewUiState,
    onReload: () -> Unit,
    onToggleDesktop: () -> Unit,
    onCycleZoom: () -> Unit,
    onOpenTools: () -> Unit,
) {
    Surface(
        color = ShikorrAdminForest,
        contentColor = Color.White,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_preview_top_bar"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_shikorr_logo),
                contentDescription = stringResource(R.string.shikorr_logo_content_description),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.admin_preview_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = ShikorrAmber,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = uiState.pageTitle.ifBlank { stringResource(R.string.admin_preview_subtitle) },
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
                    containerColor = if (uiState.isDesktopMode) ShikorrAmber else Color.White.copy(alpha = 0.14f),
                    contentColor = if (uiState.isDesktopMode) Color.Black else Color.White,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("preview_desktop_toggle"),
            ) {
                Icon(
                    imageVector = if (uiState.isDesktopMode) Icons.Outlined.Computer else Icons.Outlined.PhoneAndroid,
                    contentDescription = stringResource(
                        if (uiState.isDesktopMode) R.string.admin_preview_desktop_mode else R.string.admin_preview_mobile_mode,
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
                    .testTag("preview_zoom_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.FormatSize,
                    contentDescription = stringResource(R.string.admin_preview_text_size, uiState.textZoomPercent),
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
                    .testTag("preview_reload_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.admin_preview_reload),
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
                    .testTag("preview_tools_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = stringResource(R.string.admin_preview_nav_tools),
                )
            }
        }
    }
}

@Composable
fun AdminPreviewBottomBar(
    activeTab: PreviewAdminTab,
    onSelectTab: (PreviewAdminTab) -> Unit,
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
                .testTag("admin_preview_bottom_bar"),
        ) {
            val itemColors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val tabs = listOf(
                Triple(PreviewAdminTab.DASHBOARD, R.string.admin_preview_nav_dashboard, Icons.Filled.Dashboard to Icons.Outlined.Dashboard),
                Triple(PreviewAdminTab.ORDERS, R.string.admin_preview_nav_orders, Icons.Filled.ShoppingBag to Icons.Outlined.ShoppingBag),
                Triple(PreviewAdminTab.UPLOAD, R.string.admin_preview_nav_upload, Icons.Filled.AddBox to Icons.Outlined.AddBox),
                Triple(PreviewAdminTab.ALERTS, R.string.admin_preview_nav_alerts, Icons.Filled.Notifications to Icons.Outlined.Notifications),
                Triple(PreviewAdminTab.TOOLS, R.string.admin_preview_nav_tools, Icons.Filled.Tune to Icons.Outlined.Tune),
            )
            tabs.forEach { (tab, labelRes, icons) ->
                val selected = activeTab == tab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Icon(
                            imageVector = if (selected) icons.first else icons.second,
                            contentDescription = stringResource(labelRes),
                            modifier = Modifier.size(26.dp),
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = itemColors,
                    modifier = Modifier.testTag("preview_tab_${tab.name.lowercase()}"),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPreviewToolsSheet(
    uiState: AdminPreviewUiState,
    onDismiss: () -> Unit,
    onEditAdminUrl: () -> Unit,
    onPinTab: (PreviewAdminTab) -> Unit,
    onToggleDesktop: () -> Unit,
    onCycleZoom: () -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onReload: () -> Unit,
    onShareCurrent: () -> Unit,
    onCopyCurrent: () -> Unit,
    onOpenInBrowser: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.admin_preview_tools_title),
                style = MaterialTheme.typography.titleLarge,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = {
                        onGoBack()
                        onDismiss()
                    },
                    enabled = uiState.canGoBack,
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp).minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.admin_preview_back), maxLines = 1)
                }
                FilledTonalButton(
                    onClick = {
                        onGoForward()
                        onDismiss()
                    },
                    enabled = uiState.canGoForward,
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp).minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.admin_preview_forward), maxLines = 1)
                }
                FilledTonalButton(
                    onClick = {
                        onReload()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp).minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.admin_preview_reload), maxLines = 1)
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(
                        text = stringResource(R.string.admin_preview_display_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.admin_preview_desktop_mode)) },
                        supportingContent = { Text(stringResource(R.string.admin_preview_desktop_desc)) },
                        leadingContent = { Icon(Icons.Outlined.Computer, contentDescription = null) },
                        trailingContent = {
                            Switch(checked = uiState.isDesktopMode, onCheckedChange = { onToggleDesktop() })
                        },
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.admin_preview_text_size, uiState.textZoomPercent)) },
                        leadingContent = { Icon(Icons.Outlined.FormatSize, contentDescription = null) },
                        modifier = Modifier.clickable { onCycleZoom() }.minimumInteractiveComponentSize(),
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.admin_preview_url_label)) },
                        supportingContent = { Text(uiState.adminBaseUrl, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingContent = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        modifier = Modifier.clickable {
                            onDismiss()
                            onEditAdminUrl()
                        }.minimumInteractiveComponentSize(),
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.admin_preview_pin_orders)) },
                        supportingContent = uiState.ordersUrl?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                        leadingContent = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                        modifier = Modifier.clickable {
                            onPinTab(PreviewAdminTab.ORDERS)
                            onDismiss()
                        }.minimumInteractiveComponentSize(),
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.admin_preview_pin_upload)) },
                        supportingContent = uiState.uploadUrl?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                        leadingContent = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                        modifier = Modifier.clickable {
                            onPinTab(PreviewAdminTab.UPLOAD)
                            onDismiss()
                        }.minimumInteractiveComponentSize(),
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.admin_preview_pin_alerts)) },
                        supportingContent = uiState.notificationsUrl?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                        leadingContent = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                        modifier = Modifier.clickable {
                            onPinTab(PreviewAdminTab.ALERTS)
                            onDismiss()
                        }.minimumInteractiveComponentSize(),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        onShareCurrent()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp).minimumInteractiveComponentSize(),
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
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp).minimumInteractiveComponentSize(),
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
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).minimumInteractiveComponentSize(),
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
fun AdminPreviewAlertsSheet(
    uiState: AdminPreviewUiState,
    onDismiss: () -> Unit,
    onOpenNotificationsPage: (String) -> Unit,
    onPinCurrentAsAlerts: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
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
                Text(stringResource(R.string.admin_preview_alerts_title), style = MaterialTheme.typography.titleLarge)
            }

            val pinnedUrl = uiState.notificationsUrl
            if (pinnedUrl != null) {
                FilledTonalButton(
                    onClick = {
                        onOpenNotificationsPage(pinnedUrl)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).minimumInteractiveComponentSize(),
                ) {
                    Text(stringResource(R.string.admin_preview_open_alerts_btn))
                }
            } else {
                OutlinedButton(
                    onClick = {
                        onPinCurrentAsAlerts()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.PushPin, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.admin_preview_pin_alerts))
                }
            }

            Text(
                text = stringResource(R.string.admin_preview_alerts_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPreviewPinSheet(
    tabLabel: String,
    onDismiss: () -> Unit,
    onPinCurrentPage: () -> Unit,
    onGoDashboard: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.admin_preview_pin_title, tabLabel), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.admin_preview_pin_body, tabLabel),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = {
                    onPinCurrentPage()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.Outlined.PushPin, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.admin_preview_pin_btn))
            }
            OutlinedButton(
                onClick = {
                    onGoDashboard()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.Outlined.Home, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.admin_preview_home_btn))
            }
        }
    }
}

@Composable
fun AdminPreviewEditUrlDialog(
    initialUrl: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Boolean,
) {
    var text by remember(initialUrl) { mutableStateOf(initialUrl) }
    var isInvalid by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.admin_preview_url_label), style = MaterialTheme.typography.titleLarge) },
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
                    modifier = Modifier.fillMaxWidth(),
                )
                if (isInvalid) {
                    Text(
                        text = stringResource(R.string.admin_preview_invalid_url),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (onConfirm(text)) onDismiss() else isInvalid = true
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text(stringResource(R.string.admin_preview_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text(stringResource(R.string.admin_preview_cancel))
            }
        },
    )
}

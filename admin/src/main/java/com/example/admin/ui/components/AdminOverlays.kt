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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
                .background(Brush.verticalGradient(listOf(AdminForest, AdminGreen)))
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
                    modifier = Modifier.size(136.dp),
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
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.admin_header_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.loading_admin_message),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.88f),
                )
                Spacer(modifier = Modifier.height(22.dp))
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
                        Text(stringResource(R.string.action_go_dashboard), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        Text(stringResource(R.string.nav_tools), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    onOpenApiSettings: () -> Unit,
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
                    Text(stringResource(R.string.action_go_back), maxLines = 1)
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
                    Text(stringResource(R.string.action_go_forward), maxLines = 1)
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
                    Text(stringResource(R.string.action_reload), maxLines = 1)
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.action_api_settings)) },
                        supportingContent = { Text(uiState.apiBaseUrl, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingContent = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                        modifier = Modifier
                            .clickable {
                                onDismiss()
                                onOpenApiSettings()
                            }
                            .minimumInteractiveComponentSize(),
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.action_desktop_mode)) },
                        supportingContent = { Text(stringResource(R.string.desktop_mode_desc)) },
                        leadingContent = { Icon(Icons.Outlined.Computer, contentDescription = null) },
                        trailingContent = {
                            Switch(checked = uiState.isDesktopMode, onCheckedChange = { onToggleDesktop() })
                        },
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.action_text_size, uiState.textZoomPercent)) },
                        leadingContent = { Icon(Icons.Outlined.FormatSize, contentDescription = null) },
                        modifier = Modifier
                            .clickable { onCycleZoom() }
                            .minimumInteractiveComponentSize(),
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.admin_login_url_label)) },
                        supportingContent = { Text(uiState.adminBaseUrl, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingContent = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        modifier = Modifier
                            .clickable {
                                onDismiss()
                                onEditAdminUrl()
                            }
                            .minimumInteractiveComponentSize(),
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.pin_for_upload)) },
                        supportingContent = uiState.uploadUrl?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                        leadingContent = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                        modifier = Modifier
                            .clickable {
                                onPinTab(AdminTab.UPLOAD)
                                onDismiss()
                            }
                            .minimumInteractiveComponentSize(),
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.pin_for_notifications)) },
                        supportingContent = uiState.notificationsUrl?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                        leadingContent = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                        modifier = Modifier
                            .clickable {
                                onPinTab(AdminTab.ALERTS)
                                onDismiss()
                            }
                            .minimumInteractiveComponentSize(),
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
                Text(stringResource(R.string.notifications_sheet_title), style = MaterialTheme.typography.titleLarge)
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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.enable_notifications_btn))
                        }
                    } else {
                        Button(
                            onClick = onSendTestAlert,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.send_test_notification_btn))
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).minimumInteractiveComponentSize(),
                ) {
                    Text(stringResource(R.string.open_web_notifications_btn))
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
        title = { Text(stringResource(R.string.admin_login_url_label), style = MaterialTheme.typography.titleLarge) },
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
                    modifier = Modifier.fillMaxWidth().testTag("admin_url_input"),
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
                    if (onConfirm(text)) onDismiss() else isInvalid = true
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("save_admin_url_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

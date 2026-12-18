package com.example.admin.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.admin.R
import com.example.admin.data.ApiConnectionMode
import com.example.admin.ui.AdminTab
import com.example.admin.ui.AdminUiState
import com.example.admin.ui.theme.AdminAmber
import com.example.admin.ui.theme.AdminEmerald
import com.example.admin.ui.theme.AdminForest

@Composable
fun AdminTopHeaderBar(
    uiState: AdminUiState,
    onOpenApiSettings: () -> Unit,
    onReload: () -> Unit,
    onToggleDesktop: () -> Unit,
    onCycleZoom: () -> Unit,
) {
    Surface(
        color = AdminForest,
        contentColor = Color.White,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_top_bar"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_shikorr_admin_logo),
                    contentDescription = stringResource(R.string.admin_logo_desc),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.admin_header_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.admin_subtitle),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val (badgeBg, badgeBorder, badgeTextRes) = when (uiState.apiConnectionMode) {
                    ApiConnectionMode.DEMO_MODE -> Triple(
                        AdminAmber.copy(alpha = 0.22f),
                        AdminAmber.copy(alpha = 0.45f),
                        R.string.mode_demo,
                    )
                    ApiConnectionMode.TESTING -> Triple(
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.30f),
                        R.string.mode_testing,
                    )
                    ApiConnectionMode.LIVE_CONNECTED -> Triple(
                        AdminEmerald.copy(alpha = 0.32f),
                        AdminEmerald.copy(alpha = 0.65f),
                        R.string.mode_live,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg,
                    border = BorderStroke(1.dp, badgeBorder),
                    modifier = Modifier.testTag("api_mode_badge"),
                ) {
                    Text(
                        text = stringResource(badgeTextRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                FilledTonalButton(
                    onClick = onOpenApiSettings,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("top_api_settings_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_api_settings),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                }
            }

            // Show quick WebView display controls cleanly when Web Panel is active
            if (uiState.activeTab == AdminTab.WEB_PANEL ||
                uiState.activeTab == AdminTab.ORDERS ||
                uiState.activeTab == AdminTab.UPLOAD
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = uiState.pageTitle.ifBlank { uiState.currentUrl },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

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
                }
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
                selected = activeTab == AdminTab.SMART_HUB,
                onClick = { onSelectTab(AdminTab.SMART_HUB) },
                icon = {
                    Icon(
                        imageVector = if (activeTab == AdminTab.SMART_HUB) Icons.Filled.Dashboard else Icons.Outlined.Dashboard,
                        contentDescription = stringResource(R.string.nav_smart_hub),
                        modifier = Modifier.size(25.dp),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.nav_smart_hub),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("nav_tab_smart_hub"),
            )

            NavigationBarItem(
                selected = activeTab == AdminTab.WEB_PANEL || activeTab == AdminTab.ORDERS,
                onClick = { onSelectTab(AdminTab.WEB_PANEL) },
                icon = {
                    Icon(
                        imageVector = if (activeTab == AdminTab.WEB_PANEL || activeTab == AdminTab.ORDERS) {
                            Icons.Filled.Public
                        } else {
                            Icons.Outlined.Public
                        },
                        contentDescription = stringResource(R.string.nav_web_panel),
                        modifier = Modifier.size(25.dp),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.nav_web_panel),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("nav_tab_web_panel"),
            )

            NavigationBarItem(
                selected = activeTab == AdminTab.UPLOAD,
                onClick = { onSelectTab(AdminTab.UPLOAD) },
                icon = {
                    Icon(
                        imageVector = if (activeTab == AdminTab.UPLOAD) Icons.Filled.AddBox else Icons.Outlined.AddBox,
                        contentDescription = stringResource(R.string.nav_upload),
                        modifier = Modifier.size(25.dp),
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
                        modifier = Modifier.size(25.dp),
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
                        modifier = Modifier.size(25.dp),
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

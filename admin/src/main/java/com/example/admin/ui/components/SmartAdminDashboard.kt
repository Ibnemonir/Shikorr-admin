package com.example.admin.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.admin.R
import com.example.admin.data.AdminOrder
import com.example.admin.data.AdminProduct
import com.example.admin.data.OrderFilter
import com.example.admin.data.OrderStatus
import com.example.admin.data.SmartSectionTab
import com.example.admin.ui.AdminUiState
import com.example.admin.ui.theme.AdminAmber
import com.example.admin.ui.theme.AdminAmberSoft
import com.example.admin.ui.theme.AdminEmerald
import com.example.admin.ui.theme.AdminEmeraldSoft
import com.example.admin.ui.theme.AdminForest
import com.example.admin.ui.theme.AdminRose
import com.example.admin.ui.theme.AdminRoseSoft
import java.text.NumberFormat
import java.util.Locale

@Composable
fun SmartAdminDashboard(
    uiState: AdminUiState,
    onSelectSmartTab: (SmartSectionTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (OrderFilter) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
    onOpenAddProduct: () -> Unit,
    onToggleFlash: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val salesFormatted = remember(uiState.todaySalesAmount) {
        NumberFormat.getNumberInstance(Locale.US).format(uiState.todaySalesAmount)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp
        val isExpanded = maxWidth >= 840.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .testTag("smart_admin_dashboard"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // KPI Cards Grid (2x2 on Phone, 4-across on Tablet)
            val kpiItems = listOf(
                KpiCardData(
                    title = stringResource(R.string.kpi_sales_title),
                    value = stringResource(R.string.kpi_sales_value, salesFormatted),
                    subtitle = stringResource(R.string.kpi_sales_sub),
                    valueColor = MaterialTheme.colorScheme.primary,
                    subtitleColor = AdminEmerald,
                    tag = "kpi_sales_card",
                ),
                KpiCardData(
                    title = stringResource(R.string.kpi_orders_title),
                    value = uiState.orders.size.toString(),
                    subtitle = stringResource(R.string.kpi_orders_sub),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    tag = "kpi_orders_card",
                ),
                KpiCardData(
                    title = stringResource(R.string.kpi_pending_title),
                    value = uiState.pendingOrdersCount.toString(),
                    subtitle = stringResource(R.string.kpi_pending_sub),
                    valueColor = AdminAmber,
                    subtitleColor = AdminAmber,
                    tag = "kpi_pending_card",
                ),
                KpiCardData(
                    title = stringResource(R.string.kpi_low_stock_title),
                    value = uiState.lowStockCount.toString(),
                    subtitle = stringResource(R.string.kpi_low_stock_sub),
                    valueColor = AdminRose,
                    subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    tag = "kpi_low_stock_card",
                ),
            )

            if (isWide) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    kpiItems.forEach { kpi ->
                        KpiMetricCard(data = kpi, modifier = Modifier.weight(1f))
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        KpiMetricCard(data = kpiItems[0], modifier = Modifier.weight(1f))
                        KpiMetricCard(data = kpiItems[1], modifier = Modifier.weight(1f))
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        KpiMetricCard(data = kpiItems[2], modifier = Modifier.weight(1f))
                        KpiMetricCard(data = kpiItems[3], modifier = Modifier.weight(1f))
                    }
                }
            }

            // Section Pill Tabs
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                val tabs = listOf(
                    SmartSectionTab.ORDERS to R.string.tab_smart_orders,
                    SmartSectionTab.PRODUCTS to R.string.tab_smart_products,
                    SmartSectionTab.FLASH_SALE to R.string.tab_smart_flash,
                    SmartSectionTab.HEALTH_SERVICES to R.string.tab_smart_health,
                )
                tabs.forEach { (tab, labelRes) ->
                    val selected = uiState.smartTab == tab
                    Surface(
                        onClick = { onSelectSmartTab(tab) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) AdminForest else MaterialTheme.colorScheme.surface,
                        contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("smart_tab_${tab.name.lowercase()}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Active Section Card
            when (uiState.smartTab) {
                SmartSectionTab.ORDERS -> OrderManagerSection(
                    orders = uiState.filteredOrders,
                    searchQuery = uiState.orderSearchQuery,
                    selectedFilter = uiState.orderFilter,
                    onSearchChange = onSearchChange,
                    onFilterChange = onFilterChange,
                    onUpdateOrderStatus = onUpdateOrderStatus,
                )
                SmartSectionTab.PRODUCTS -> ProductsCraftSection(
                    products = uiState.products,
                    columns = if (isExpanded) 3 else if (isWide) 2 else 1,
                    onOpenAddProduct = onOpenAddProduct,
                    onToggleFlash = onToggleFlash,
                )
                SmartSectionTab.FLASH_SALE -> FlashSaleSection(
                    products = uiState.products,
                    onToggleFlash = onToggleFlash,
                )
                SmartSectionTab.HEALTH_SERVICES -> HealthServicesSection(isWide = isWide)
            }
        }
    }
}

private data class KpiCardData(
    val title: String,
    val value: String,
    val subtitle: String,
    val valueColor: Color,
    val subtitleColor: Color,
    val tag: String,
)

@Composable
private fun KpiMetricCard(
    data: KpiCardData,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.testTag(data.tag),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = data.title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = data.value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = data.valueColor,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = data.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = data.subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OrderManagerSection(
    orders: List<AdminOrder>,
    searchQuery: String,
    selectedFilter: OrderFilter,
    onSearchChange: (String) -> Unit,
    onFilterChange: (OrderFilter) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.orders_section_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(stringResource(R.string.orders_search_hint)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("orders_search_input"),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                val filterChips = listOf(
                    OrderFilter.ALL to stringResource(R.string.filter_all_status),
                    OrderFilter.PENDING to OrderStatus.PENDING.displayLabel,
                    OrderFilter.CONFIRMED to OrderStatus.CONFIRMED.displayLabel,
                    OrderFilter.SHIPPED to OrderStatus.SHIPPED.displayLabel,
                    OrderFilter.DELIVERED to OrderStatus.DELIVERED.displayLabel,
                )
                filterChips.forEach { (filter, label) ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("order_filter_${filter.apiValue}"),
                    )
                }
            }

            if (orders.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ShoppingBag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.orders_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.orders_empty_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                orders.forEach { order ->
                    OrderRowCard(
                        order = order,
                        onStatusSelected = { newStatus -> onUpdateOrderStatus(order.id, newStatus) },
                    )
                }
            }
        }
    }
}

@Composable
private fun OrderRowCard(
    order: AdminOrder,
    onStatusSelected: (OrderStatus) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = order.id,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = AdminEmeraldSoft,
                ) {
                    Text(
                        text = order.payment,
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.customer,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = order.phone,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(R.string.order_total_label, order.total),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                val (statusBg, statusFg) = when (order.status) {
                    OrderStatus.PENDING -> AdminAmberSoft to AdminAmber
                    OrderStatus.CONFIRMED -> AdminEmeraldSoft to AdminEmerald
                    OrderStatus.SHIPPED, OrderStatus.DELIVERED ->
                        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusBg,
                ) {
                    Text(
                        text = order.status.displayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }

                Box {
                    OutlinedButton(
                        onClick = { expanded = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("order_status_btn_${order.id}"),
                    ) {
                        Text(order.status.displayLabel)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                    ) {
                        OrderStatus.entries.forEach { statusOption ->
                            DropdownMenuItem(
                                text = { Text(statusOption.displayLabel) },
                                onClick = {
                                    expanded = false
                                    onStatusSelected(statusOption)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductsCraftSection(
    products: List<AdminProduct>,
    columns: Int,
    onOpenAddProduct: () -> Unit,
    onToggleFlash: (Long) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.products_section_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )

            Button(
                onClick = onOpenAddProduct,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdminAmber,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("add_product_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.add_product_btn),
                    style = MaterialTheme.typography.titleSmall,
                )
            }

            products.chunked(columns.coerceAtLeast(1)).forEach { rowProducts ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    rowProducts.forEach { product ->
                        ProductItemCard(
                            product = product,
                            onToggleFlash = { onToggleFlash(product.id) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - rowProducts.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductItemCard(
    product: AdminProduct,
    onToggleFlash: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLowStock = product.stock <= 5
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.testTag("product_card_${product.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Text(
                    text = product.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = stringResource(R.string.order_total_label, product.price),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.primary,
            )

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.stock_label, product.stock),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isLowStock) AdminRose else MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Button(
                    onClick = onToggleFlash,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (product.isFlash) AdminAmber else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (product.isFlash) Color.White else MaterialTheme.colorScheme.onSurface,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("flash_toggle_${product.id}"),
                ) {
                    Text(
                        text = stringResource(if (product.isFlash) R.string.flash_on else R.string.flash_off),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashSaleSection(
    products: List<AdminProduct>,
    onToggleFlash: (Long) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.FlashOn, contentDescription = null, tint = AdminAmber)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.flash_section_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = stringResource(R.string.flash_section_sub),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            products.forEach { product ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = product.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.flash_price_label, product.price),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = { onToggleFlash(product.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (product.isFlash) AdminAmber else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (product.isFlash) Color.White else MaterialTheme.colorScheme.onSurface,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("flash_list_toggle_${product.id}"),
                        ) {
                            Text(
                                stringResource(
                                    if (product.isFlash) R.string.flash_turn_off else R.string.flash_turn_on,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthServicesSection(isWide: Boolean) {
    val cards = listOf(
        Triple(
            stringResource(R.string.health_doctor_title),
            stringResource(R.string.health_doctor_sub),
            AdminEmeraldSoft to AdminForest,
        ),
        Triple(
            stringResource(R.string.health_ambulance_title),
            stringResource(R.string.health_ambulance_sub),
            AdminAmberSoft to AdminAmber,
        ),
        Triple(
            stringResource(R.string.health_nursing_title),
            stringResource(R.string.health_nursing_sub),
            MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurface,
        ),
    )

    val icons = listOf(
        Icons.Outlined.LocalHospital,
        Icons.Outlined.LocalShipping,
        Icons.Outlined.MedicalServices,
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.health_section_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )

            if (isWide) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    cards.forEachIndexed { idx, (title, sub, colors) ->
                        HealthInfoCard(
                            icon = icons[idx],
                            title = title,
                            subtitle = sub,
                            containerColor = colors.first,
                            titleColor = colors.second,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                cards.forEachIndexed { idx, (title, sub, colors) ->
                    HealthInfoCard(
                        icon = icons[idx],
                        title = title,
                        subtitle = sub,
                        containerColor = colors.first,
                        titleColor = colors.second,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun HealthInfoCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    containerColor: Color,
    titleColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = titleColor,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = titleColor,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

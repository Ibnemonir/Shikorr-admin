package com.example.ui.hub

import android.net.Uri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CourierPartner
import com.example.data.DeliveryArea
import com.example.data.ExpenseRecord
import com.example.data.HubCalculators
import com.example.data.OrderRecord
import com.example.data.OrderStatus
import com.example.data.ShikorrTeam
import com.example.ui.HubDataState
import com.example.ui.theme.ShikorrForest
import com.example.ui.theme.ShikorrForestDark
import com.example.ui.theme.ShikorrOrange
import com.example.webview.ShikorrPlatformActions
import kotlin.math.roundToInt

@Composable
fun OrdersScreen(
    ordersState: HubDataState<List<OrderRecord>>,
    expensesState: HubDataState<List<ExpenseRecord>>,
    activeHandler: String,
    onAddOrder: (OrderRecord) -> Unit,
    onUpdateStatus: (OrderRecord, OrderStatus, String?) -> Unit,
    onDeleteOrder: (OrderRecord) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showAddSheet by remember { mutableStateOf(false) }

    val orders = (ordersState as? HubDataState.Success)?.data.orEmpty()
    val totalExpenses = remember(expensesState) {
        ((expensesState as? HubDataState.Success)?.data ?: emptyList()).sumOf { it.amount }
    }
    val totalRevenue = remember(orders) { orders.filter { it.status != "RETURNED" }.sumOf { it.totalAmount } }
    val codPending = remember(orders) {
        orders.filter { it.status != "DELIVERED" && it.status != "RETURNED" }.sumOf { it.codDue }
    }
    val netProfit = totalRevenue - totalExpenses

    val filtered = remember(orders, search, selectedFilter) {
        orders.filter { o ->
            val matchFilter = when (selectedFilter) {
                "ALL" -> true
                "FOLLOW_UP" -> !o.followUpDate.isNullOrBlank() && o.status != "DELIVERED" && o.status != "RETURNED"
                else -> o.status == selectedFilter
            }
            val q = search.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                o.customerName.lowercase().contains(q) ||
                o.phone.lowercase().contains(q) ||
                o.productDetails.lowercase().contains(q) ||
                o.trackingId.orEmpty().lowercase().contains(q)
            matchFilter && matchQuery
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = ShikorrOrange,
                contentColor = ShikorrForestDark,
                modifier = Modifier.testTag("add_order_fab"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "নতুন অর্ডার যোগ করুন")
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp),
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard("মোট অর্ডার", "${orders.size}", ShikorrForest, Modifier.weight(1f))
                KpiCard("বিক্রি (BDT)", "৳${totalRevenue.roundToInt()}", ShikorrForest, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard("COD বকেয়া", "৳${codPending.roundToInt()}", ShikorrOrange, Modifier.weight(1f))
                KpiCard("নেট লাভ", "৳${netProfit.roundToInt()}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("নাম, ফোন বা ট্র্যাকিং খুঁজুন…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("order_search_input"),
                )
                IconButton(
                    onClick = {
                        if (orders.isEmpty()) {
                            onShowMessage("এক্সপোর্ট করার মতো কোনো অর্ডার নেই।")
                        } else {
                            val csv = HubCalculators.ordersToCsv(orders)
                            ShikorrPlatformActions.shareText(context, "Shikorr Orders CSV", csv, null)
                        }
                    },
                    modifier = Modifier.testTag("export_orders_csv_button"),
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = "Export CSV")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    "ALL" to "সব",
                    "PENDING" to "পেন্ডিং",
                    "CONFIRMED" to "কনফার্মড",
                    "PACKED" to "প্যাকড",
                    "DISPATCHED" to "পাঠানো",
                    "DELIVERED" to "ডেলিভার্ড",
                    "RETURNED" to "রিটার্নড",
                    "FOLLOW_UP" to "ফলো-আপ",
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            when (ordersState) {
                is HubDataState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("অর্ডার লোড হচ্ছে…")
                    }
                }
                is HubDataState.Error -> {
                    Text(
                        text = ordersState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                is HubDataState.Success -> {
                    if (filtered.isEmpty()) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(36.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("কোনো অর্ডার পাওয়া যায়নি", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "নিচের + বাটনে ট্যাপ করে প্রথম অর্ডার যোগ করুন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 84.dp),
                        ) {
                            items(filtered, key = { it.id }) { order ->
                                OrderCard(
                                    order = order,
                                    onCall = {
                                        ShikorrPlatformActions.launchExternalUri(
                                            context,
                                            Uri.parse("tel:${order.phone}"),
                                        ) { onShowMessage(it) }
                                    },
                                    onWhatsApp = {
                                        val msg = HubCalculators.applyReplyPlaceholders(
                                            ShikorrTeam.defaultReplies[1].second,
                                            order.customerName,
                                            order.trackingId.orEmpty(),
                                        )
                                        ShikorrPlatformActions.launchExternalUri(
                                            context,
                                            Uri.parse(HubCalculators.toWhatsAppUrl(order.phone, msg)),
                                        ) { onShowMessage(it) }
                                    },
                                    onCopySlip = {
                                        ShikorrPlatformActions.copyToClipboard(
                                            context,
                                            HubCalculators.formatParcelSlip(order),
                                        )
                                        onShowMessage("পার্সেল স্লিপ কপি হয়েছে ✓")
                                    },
                                    onAdvanceStatus = {
                                        onUpdateStatus(order, order.statusEnum.next(), order.trackingId)
                                    },
                                    onDelete = { onDeleteOrder(order) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddOrderBottomSheet(
            defaultHandler = activeHandler,
            onDismiss = { showAddSheet = false },
            onSave = { newOrder ->
                onAddOrder(newOrder)
                showAddSheet = false
            },
        )
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OrderCard(
    order: OrderRecord,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onCopySlip: () -> Unit,
    onAdvanceStatus: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("order_card_${order.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.customerName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${order.phone} • ${order.source}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = order.statusEnum.labelBn,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = "${order.productDetails} (x${order.quantity})",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "মোট ৳${order.totalAmount.roundToInt()} • অগ্রিম ৳${order.advancePaid.roundToInt()} • COD ৳${order.codDue.roundToInt()}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = ShikorrForest,
            )
            Text(
                text = "${order.courierEnum.label} • ${order.areaEnum.labelBn} • ${order.assignedHandler}" +
                    (order.trackingId?.takeIf { it.isNotBlank() }?.let { " • ID: $it" } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row {
                    IconButton(onClick = onCall) {
                        Icon(Icons.Outlined.Call, contentDescription = "Call")
                    }
                    IconButton(onClick = onWhatsApp) {
                        Icon(Icons.Outlined.Share, contentDescription = "WhatsApp")
                    }
                    IconButton(onClick = onCopySlip) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy Slip")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
                if (order.statusEnum != OrderStatus.DELIVERED) {
                    TextButton(
                        onClick = onAdvanceStatus,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(order.statusEnum.next().labelBn)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddOrderBottomSheet(
    defaultHandler: String,
    onDismiss: () -> Unit,
    onSave: (OrderRecord) -> Unit,
) {
    var customerName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var productDetails by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var totalText by remember { mutableStateOf("") }
    var advanceText by remember { mutableStateOf("0") }
    var address by remember { mutableStateOf("") }
    var trackingId by remember { mutableStateOf("") }
    var followUpDate by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var source by remember { mutableStateOf(ShikorrTeam.orderSources.first()) }
    var area by remember { mutableStateOf(DeliveryArea.OUTSIDE_BRAHMANBARIA) }
    var courier by remember { mutableStateOf(CourierPartner.STEADFAST) }
    var handler by remember { mutableStateOf(defaultHandler) }

    val totalAmt = totalText.toDoubleOrNull() ?: 0.0
    val advAmt = advanceText.toDoubleOrNull() ?: 0.0
    val codDue = (totalAmt - advAmt).coerceAtLeast(0.0)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("নতুন অর্ডার এন্ট্রি", style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(customerName, { customerName = it }, label = { Text("ক্রেতার নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("order_name_input"))
            OutlinedTextField(phone, { phone = it }, label = { Text("মোবাইল নম্বর *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth().testTag("order_phone_input"))
            OutlinedTextField(productDetails, { productDetails = it }, label = { Text("পণ্য/বান্ডেল বিবরণ *") }, modifier = Modifier.fillMaxWidth())

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(qtyText, { qtyText = it.filter(Char::isDigit) }, label = { Text("পরিমাণ") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                OutlinedTextField(totalText, { totalText = it }, label = { Text("মোট (৳)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                OutlinedTextField(advanceText, { advanceText = it }, label = { Text("অগ্রিম (৳)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            }

            Text(
                text = "স্বয়ংক্রিয় COD বকেয়া: ৳${codDue.roundToInt()}",
                style = MaterialTheme.typography.labelLarge,
                color = ShikorrForest,
            )

            OutlinedTextField(address, { address = it }, label = { Text("পূর্ণ ঠিকানা *") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(trackingId, { trackingId = it }, label = { Text("ট্র্যাকিং আইডি") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(followUpDate, { followUpDate = it }, label = { Text("ফলো-আপ (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
            }

            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DeliveryArea.entries.forEach { d ->
                    FilterChip(selected = area == d, onClick = { area = d }, label = { Text(d.labelBn) })
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CourierPartner.entries.forEach { c ->
                    FilterChip(selected = courier == c, onClick = { courier = c }, label = { Text(c.label) })
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ShikorrTeam.orderSources.forEach { s ->
                    FilterChip(selected = source == s, onClick = { source = s }, label = { Text(s) })
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ShikorrTeam.members.forEach { m ->
                    FilterChip(selected = handler == m.name, onClick = { handler = m.name }, label = { Text(m.name) })
                }
            }

            OutlinedTextField(note, { note = it }, label = { Text("নোট (ঐচ্ছিক)") }, modifier = Modifier.fillMaxWidth())

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("বাতিল")
                }
                Button(
                    onClick = {
                        onSave(
                            OrderRecord(
                                customerName = customerName,
                                phone = phone,
                                source = source,
                                productDetails = productDetails.ifBlank { "Shikorr Product" },
                                quantity = qtyText.toLongOrNull()?.coerceAtLeast(1L) ?: 1L,
                                totalAmount = totalAmt,
                                advancePaid = advAmt,
                                deliveryArea = area.name,
                                address = address.ifBlank { "Bangladesh" },
                                courier = courier.name,
                                trackingId = trackingId.takeIf { it.isNotBlank() },
                                assignedHandler = handler,
                                status = OrderStatus.PENDING.name,
                                followUpDate = followUpDate.takeIf { it.isNotBlank() },
                                note = note.takeIf { it.isNotBlank() },
                            ),
                        )
                    },
                    enabled = customerName.isNotBlank() && phone.isNotBlank(),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("save_order_button"),
                ) {
                    Text("অর্ডার সেভ")
                }
            }
        }
    }
}

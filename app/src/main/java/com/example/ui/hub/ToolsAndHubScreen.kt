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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AuditLogEntry
import com.example.data.CourierPartner
import com.example.data.DeliveryArea
import com.example.data.HubCalculators
import com.example.data.SavedReplyTemplate
import com.example.data.ShikorrTeam
import com.example.ui.HubDataState
import com.example.ui.theme.ShikorrForest
import com.example.ui.theme.ShikorrOrange
import com.example.webview.ShikorrConfig
import com.example.webview.ShikorrPlatformActions
import kotlin.math.roundToInt

@Composable
fun ToolsAndHubScreen(
    activeHandler: String,
    userEmail: String?,
    savedRepliesState: HubDataState<List<SavedReplyTemplate>>,
    auditLogsState: HubDataState<List<AuditLogEntry>>,
    pinEnabled: Boolean,
    onSelectHandler: (String) -> Unit,
    onAddReply: (String, String) -> Unit,
    onDeleteReply: (String) -> Unit,
    onSavePin: (String?) -> Unit,
    onLockNow: () -> Unit,
    onOpenStorefront: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current

    var courier by remember { mutableStateOf(CourierPartner.STEADFAST) }
    var area by remember { mutableStateOf(DeliveryArea.OUTSIDE_BRAHMANBARIA) }
    var weightText by remember { mutableStateOf("1.0") }
    var itemPriceText by remember { mutableStateOf("1000") }
    var costPriceText by remember { mutableStateOf("650") }

    var newReplyTitle by remember { mutableStateOf("") }
    var newReplyBody by remember { mutableStateOf("") }
    var sampleTrackingId by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }

    val quote = remember(courier, area, weightText, itemPriceText, costPriceText) {
        HubCalculators.calculateCourierQuote(
            courier = courier,
            area = area,
            weightKg = weightText.toDoubleOrNull() ?: 1.0,
            itemPrice = itemPriceText.toDoubleOrNull() ?: 0.0,
            costPrice = costPriceText.toDoubleOrNull() ?: 0.0,
        )
    }

    val savedReplies = (savedRepliesState as? HubDataState.Success)?.data.orEmpty()
    val auditLogs = (auditLogsState as? HubDataState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
    ) {
        // 1. Quick-Launch Hub
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("কুইক-লঞ্চ হাব", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onOpenStorefront, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Icon(Icons.Outlined.Storefront, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("shikorr.com")
                        }
                        OutlinedButton(
                            onClick = {
                                ShikorrPlatformActions.launchExternalUri(context, Uri.parse(ShikorrConfig.HOTLINE_TEL_URI)) { onShowMessage(it) }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Outlined.Call, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("হটলাইন")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                ShikorrPlatformActions.launchExternalUri(context, Uri.parse(HubCalculators.BRAND_FB_URL)) { onShowMessage(it) }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Outlined.OpenInBrowser, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("FB Page")
                        }
                        OutlinedButton(
                            onClick = {
                                ShikorrPlatformActions.launchExternalUri(context, Uri.parse(HubCalculators.META_BUSINESS_URL)) { onShowMessage(it) }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Outlined.OpenInBrowser, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Meta Inbox")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            ShikorrPlatformActions.launchExternalUri(context, Uri.parse(HubCalculators.ADMIN_DASHBOARD_URL)) { onShowMessage(it) }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text("ওয়েব অ্যাডমিন প্যানেল (shikorr.com/admin/dashboard)")
                    }
                }
            }
        }

        // 2. Courier Charge & Profit Calculator
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("কুরিয়ার চার্জ ও লাভ ক্যালকুলেটর", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DeliveryArea.entries.forEach { d ->
                            FilterChip(selected = area == d, onClick = { area = d }, label = { Text(d.labelBn) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(CourierPartner.STEADFAST, CourierPartner.PATHAO, CourierPartner.REDX).forEach { c ->
                            FilterChip(selected = courier == c, onClick = { courier = c }, label = { Text(c.label) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(weightText, { weightText = it }, label = { Text("ওজন (কেজি)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(itemPriceText, { itemPriceText = it }, label = { Text("বিক্রয়মূল্য (৳)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(costPriceText, { costPriceText = it }, label = { Text("ক্রয়মূল্য (৳)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("ডেলিভারি: ৳${quote.deliveryCharge.roundToInt()} • COD ফি (১%): ৳${quote.codFee.roundToInt()}", style = MaterialTheme.typography.bodySmall)
                            Text("ক্রেতার প্রদেয়: ৳${quote.customerPayable.roundToInt()} | মার্চেন্ট পাবেন: ৳${quote.merchantReceivable.roundToInt()}", fontWeight = FontWeight.SemiBold, color = ShikorrForest)
                            Text("আনুমানিক লাভ: ৳${quote.estimatedProfit.roundToInt()}", fontWeight = FontWeight.Bold, color = ShikorrOrange)
                        }
                    }
                    Button(
                        onClick = {
                            ShikorrPlatformActions.copyToClipboard(context, quote.toBanglaQuoteText())
                            onShowMessage("বাংলা কোটেশন কপি হয়েছে ✓")
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("copy_courier_quote_button"),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("বাংলা কোটেশন কপি করুন")
                    }
                }
            }
        }

        // 3. Smart Saved Replies
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("বাংলা সেভড রিপ্লাই সেন্টার", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    OutlinedTextField(
                        value = sampleTrackingId,
                        onValueChange = { sampleTrackingId = it },
                        label = { Text("ডাইনামিক ট্র্যাকিং ID (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ShikorrTeam.defaultReplies.forEach { (title, body) ->
                        val resolved = HubCalculators.applyReplyPlaceholders(body, "গ্রাহক", sampleTrackingId)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                    Text(resolved, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                }
                                IconButton(
                                    onClick = {
                                        ShikorrPlatformActions.copyToClipboard(context, resolved)
                                        onShowMessage("রিপ্লাই কপি হয়েছে ✓")
                                    },
                                ) { Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy Reply") }
                            }
                        }
                    }

                    savedReplies.forEach { reply ->
                        val resolved = HubCalculators.applyReplyPlaceholders(reply.body, "গ্রাহক", sampleTrackingId)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(reply.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                    Text(resolved, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                }
                                IconButton(onClick = {
                                    ShikorrPlatformActions.copyToClipboard(context, resolved)
                                    onShowMessage("রিপ্লাই কপি হয়েছে ✓")
                                }) { Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy") }
                                IconButton(onClick = { onDeleteReply(reply.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    OutlinedTextField(newReplyTitle, { newReplyTitle = it }, label = { Text("নতুন টেমপ্লেট শিরোনাম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(newReplyBody, { newReplyBody = it }, label = { Text("বার্তা ({customer_name}, {tracking_id})") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(
                        onClick = {
                            onAddReply(newReplyTitle, newReplyBody)
                            newReplyTitle = ""
                            newReplyBody = ""
                        },
                        enabled = newReplyTitle.isNotBlank() && newReplyBody.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("রিপ্লাই টেমপ্লেট সেভ করুন") }
                }
            }
        }

        // 4. Team Roles, PIN Lock & Server-Side Webhook Info
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("টিম রোল ও সিকিউরিটি", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("সাইন-ইন: ${userEmail ?: "Google Account"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ShikorrTeam.members.forEach { member ->
                        FilterChip(
                            selected = activeHandler == member.name,
                            onClick = { onSelectHandler(member.name) },
                            label = { Text("${member.name} (${member.roleTitle})") },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newPinInput,
                            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPinInput = it },
                            label = { Text(if (pinEnabled) "নতুন PIN (চালু আছে)" else "মোবাইল PIN সেট করুন") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                if (newPinInput.length >= 4) {
                                    onSavePin(newPinInput)
                                    newPinInput = ""
                                    onShowMessage("PIN লক চালু হয়েছে ✓")
                                } else {
                                    onShowMessage("কমপক্ষে ৪ ডিজিটের PIN দিন।")
                                }
                            },
                            modifier = Modifier.heightIn(min = 52.dp),
                        ) { Text("সেভ") }
                    }
                    if (pinEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = onLockNow, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Icon(Icons.Outlined.Lock, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("এখনই লক")
                            }
                            OutlinedButton(
                                onClick = {
                                    onSavePin(null)
                                    onShowMessage("PIN লক বন্ধ করা হয়েছে")
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) { Text("PIN সরান") }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Backend & Webhook Bundle: প্রজেক্ট রুটে functions/index.js (HMAC SHA-256 + SMTP), laravel/ShikorrHubWebhookController.php এবং public/manifest.json + public/sw.js যুক্ত আছে। সব API সিক্রেট কেবল সার্ভার .env/Secret Manager-এ রাখুন।",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
        }

        if (auditLogs.isNotEmpty()) {
            item {
                Text("সাম্প্রতিক অডিট লগ", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            items(auditLogs.take(15), key = { it.id }) { entry ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("${entry.actor} • ${entry.action}", style = MaterialTheme.typography.labelLarge)
                        Text(entry.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

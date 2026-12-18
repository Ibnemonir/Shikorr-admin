package com.example.ui.hub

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PostCaptionDraft
import com.example.ui.AiPostState
import com.example.ui.AiReplyState
import com.example.ui.HubDataState
import com.example.ui.HubViewModel
import com.example.ui.theme.ShikorrForest
import com.example.ui.theme.ShikorrForestDark
import com.example.ui.theme.ShikorrOrange
import com.example.webview.ShikorrPlatformActions

@Composable
fun AiAgentScreen(
    hubViewModel: HubViewModel,
    captionsState: HubDataState<List<PostCaptionDraft>>,
) {
    val context = LocalContext.current
    var modeIndex by remember { mutableIntStateOf(0) } // 0 = Auto Reply, 1 = Post Generator

    val replyState by hubViewModel.aiReplyState.collectAsStateWithLifecycle()
    val postState by hubViewModel.aiPostState.collectAsStateWithLifecycle()

    var customerMsg by remember { mutableStateOf("") }
    var productContext by remember { mutableStateOf("") }
    var trackingId by remember { mutableStateOf("") }
    var tone by remember { mutableStateOf("ভদ্র ও বন্ধুত্বপূর্ণ") }

    var productName by remember { mutableStateOf("") }
    var priceBdt by remember { mutableStateOf("") }
    var offerNote by remember { mutableStateOf("৫% অগ্রিম বিকাশ ছাড় + ক্যাশ অন ডেলিভারি") }
    var category by remember { mutableStateOf("Organic & Grocery") }

    val savedDrafts = (captionsState as? HubDataState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Gemini AI অটো-এজেন্ট (No API Key Needed)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "কাস্টমার রিপ্লাই ও ফেসবুক/স্টোর পোস্ট সরাসরি তৈরি, কপি ও সেভ করুন। ChatGPT/Custom webhook সার্ভার-সাইড Cloud Functions-এ যুক্ত করা যাবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = modeIndex == 0,
                    onClick = { modeIndex = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("ai_mode_reply"),
                ) { Text("অটো রিপ্লাই এজেন্ট") }
                SegmentedButton(
                    selected = modeIndex == 1,
                    onClick = { modeIndex = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("ai_mode_post"),
                ) { Text("পোস্ট জেনারেটর") }
            }
        }

        if (modeIndex == 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = customerMsg,
                            onValueChange = { customerMsg = it },
                            label = { Text("কাস্টমারের মেসেজ / কমেন্ট পেস্ট করুন *") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("ai_customer_msg_input"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = productContext,
                                onValueChange = { productContext = it },
                                label = { Text("পণ্য (ঐচ্ছিক)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = trackingId,
                                onValueChange = { trackingId = it },
                                label = { Text("ট্র্যাকিং ID") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("ভদ্র ও বন্ধুত্বপূর্ণ", "বিক্রয়মুখী (Persuasive)", "অর্ডার ট্র্যাকিং", "অভিযোগ সমাধান").forEach { t ->
                                FilterChip(selected = tone == t, onClick = { tone = t }, label = { Text(t) })
                            }
                        }
                        Button(
                            onClick = { hubViewModel.generateAiReply(customerMsg, tone, trackingId, productContext) },
                            enabled = replyState !is AiReplyState.Loading && replyState !is AiReplyState.Streaming,
                            colors = ButtonDefaults.buttonColors(containerColor = ShikorrForest, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("ai_generate_reply_button"),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI স্মার্ট রিপ্লাই তৈরি করুন")
                        }
                    }
                }
            }

            item {
                when (val s = replyState) {
                    is AiReplyState.Idle -> Unit
                    is AiReplyState.Loading -> Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Gemini AI উত্তর লিখছে…")
                        }
                    }
                    is AiReplyState.Streaming, is AiReplyState.Success -> {
                        val replyText = if (s is AiReplyState.Streaming) s.text else (s as AiReplyState.Success).text
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("ai_reply_output_card"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("প্রস্তুত বাংলা রিপ্লাই", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ShikorrForest)
                                Text(replyText, style = MaterialTheme.typography.bodyMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            ShikorrPlatformActions.copyToClipboard(context, replyText)
                                            hubViewModel.emitMessage("রিপ্লাই কপি হয়েছে ✓")
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("কপি")
                                    }
                                    Button(
                                        onClick = {
                                            hubViewModel.addSavedReply("AI: ${productContext.ifBlank { "Reply" }.take(24)}", replyText)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = ShikorrOrange, contentColor = ShikorrForestDark),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) {
                                        Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("সেভ")
                                    }
                                    IconButton(
                                        onClick = { ShikorrPlatformActions.shareText(context, "Shikorr Reply", replyText, null) },
                                    ) {
                                        Icon(Icons.Outlined.Share, contentDescription = "Share Reply")
                                    }
                                }
                            }
                        }
                    }
                    is AiReplyState.Error -> Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(s.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(14.dp))
                    }
                }
            }
        } else {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(productName, { productName = it }, label = { Text("পণ্যের নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("ai_post_product_input"))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(priceBdt, { priceBdt = it }, label = { Text("দাম (৳)") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(category, { category = it }, label = { Text("ক্যাটাগরি") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(offerNote, { offerNote = it }, label = { Text("অফার / ডিসকাউন্ট নোট") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = { hubViewModel.generateAiPost(productName, priceBdt, offerNote, category) },
                            enabled = postState !is AiPostState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = ShikorrForest, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("ai_generate_post_button"),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ফেসবুক ও স্টোর পোস্ট তৈরি করুন")
                        }
                    }
                }
            }

            item {
                when (val s = postState) {
                    is AiPostState.Idle -> Unit
                    is AiPostState.Loading -> Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Gemini AI মার্কেটিং পোস্ট তৈরি করছে…")
                        }
                    }
                    is AiPostState.Success -> {
                        val fullPost = "${s.post.headline}\n\n${s.post.facebookCaption}\n\n${s.post.callToAction}\n\n${s.post.hashtags}"
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("ai_post_output_card"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(s.post.headline, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ShikorrForest)
                                Text(s.post.facebookCaption, style = MaterialTheme.typography.bodyMedium)
                                Text(s.post.callToAction, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(s.post.hashtags, style = MaterialTheme.typography.labelSmall, color = ShikorrOrange)
                                Text("সেরা পোস্ট সময়: ${s.post.bestPostTime}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            ShikorrPlatformActions.copyToClipboard(context, fullPost)
                                            hubViewModel.emitMessage("সম্পূর্ণ পোস্ট কপি হয়েছে ✓")
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) { Text("কপি") }
                                    Button(
                                        onClick = { hubViewModel.saveGeneratedPost(s.productName, s.post) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ShikorrOrange, contentColor = ShikorrForestDark),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) { Text("ড্রাফট সেভ") }
                                    IconButton(
                                        onClick = { ShikorrPlatformActions.shareText(context, s.post.headline, fullPost, null) },
                                    ) {
                                        Icon(Icons.Outlined.Share, contentDescription = "Share Post")
                                    }
                                }
                            }
                        }
                    }
                    is AiPostState.Error -> Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(s.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(14.dp))
                    }
                }
            }

            if (savedDrafts.isNotEmpty()) {
                item {
                    Text("সংরক্ষিত পোস্ট ড্রাফট", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
                items(savedDrafts, key = { it.id }) { draft ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(draft.headline, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
                                Text(draft.hashtags, style = MaterialTheme.typography.labelSmall, color = ShikorrForest, maxLines = 1)
                            }
                            IconButton(
                                onClick = {
                                    ShikorrPlatformActions.copyToClipboard(context, "${draft.caption}\n\n${draft.hashtags}")
                                    hubViewModel.emitMessage("ড্রাফট কপি হয়েছে ✓")
                                },
                            ) { Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy Draft") }
                            IconButton(onClick = { hubViewModel.deleteCaptionDraft(draft.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete Draft", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

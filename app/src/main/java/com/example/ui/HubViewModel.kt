package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeneratedSocialPost
import com.example.ai.ShikorrAiRepository
import com.example.data.AuditLogEntry
import com.example.data.ExpenseRecord
import com.example.data.HubNotification
import com.example.data.HubRepository
import com.example.data.NotificationCategory
import com.example.data.OrderRecord
import com.example.data.OrderStatus
import com.example.data.PostCaptionDraft
import com.example.data.SavedReplyTemplate
import com.example.data.ShikorrTeam
import com.example.data.StorePreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "HubViewModel"

sealed interface HubDataState<out T> {
    data object Loading : HubDataState<Nothing>
    data class Success<T>(val data: T) : HubDataState<T>
    data class Error(val message: String) : HubDataState<Nothing>
}

sealed interface AiReplyState {
    data object Idle : AiReplyState
    data object Loading : AiReplyState
    data class Streaming(val text: String) : AiReplyState
    data class Success(val text: String) : AiReplyState
    data class Error(val message: String) : AiReplyState
}

sealed interface AiPostState {
    data object Idle : AiPostState
    data object Loading : AiPostState
    data class Success(val post: GeneratedSocialPost, val productName: String) : AiPostState
    data class Error(val message: String) : AiPostState
}

class HubViewModel(
    private val repository: HubRepository,
    private val aiRepository: ShikorrAiRepository,
    private val preferences: StorePreferences,
) : ViewModel() {

    private fun <T> Flow<List<T>>.toHubStateFlow(label: String): StateFlow<HubDataState<List<T>>> =
        this.map<List<T>, HubDataState<List<T>>> { HubDataState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(HubDataState.Error(root.message ?: "Unable to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = HubDataState.Loading,
            )

    val ordersState: StateFlow<HubDataState<List<OrderRecord>>> =
        repository.observeOrders().toHubStateFlow("orders")

    val expensesState: StateFlow<HubDataState<List<ExpenseRecord>>> =
        repository.observeExpenses().toHubStateFlow("expenses")

    val notificationsState: StateFlow<HubDataState<List<HubNotification>>> =
        repository.observeNotifications().toHubStateFlow("notifications")

    val auditLogsState: StateFlow<HubDataState<List<AuditLogEntry>>> =
        repository.observeAuditLogs().toHubStateFlow("audit logs")

    val savedRepliesState: StateFlow<HubDataState<List<SavedReplyTemplate>>> =
        repository.observeSavedReplies().toHubStateFlow("saved replies")

    val captionsState: StateFlow<HubDataState<List<PostCaptionDraft>>> =
        repository.observeCaptions().toHubStateFlow("captions")

    private val _activeHandler = MutableStateFlow(preferences.getActiveHandler())
    val activeHandler: StateFlow<String> = _activeHandler.asStateFlow()

    private val _aiReplyState = MutableStateFlow<AiReplyState>(AiReplyState.Idle)
    val aiReplyState: StateFlow<AiReplyState> = _aiReplyState.asStateFlow()

    private val _aiPostState = MutableStateFlow<AiPostState>(AiPostState.Idle)
    val aiPostState: StateFlow<AiPostState> = _aiPostState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun setActiveHandler(handlerName: String) {
        val safe = handlerName.trim().ifBlank { ShikorrTeam.members.first().name }
        preferences.setActiveHandler(safe)
        _activeHandler.value = safe
        emitMessage("দায়িত্বশীল প্রোফাইল: $safe")
    }

    fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    fun addOrder(order: OrderRecord) {
        viewModelScope.launch {
            repository.addOrder(order.copy(assignedHandler = order.assignedHandler.ifBlank { _activeHandler.value }), _activeHandler.value)
                .onSuccess { emitMessage("অর্ডার সফলভাবে সেভ হয়েছে ✓") }
                .onFailure { emitMessage(it.localizedMessage ?: "অর্ডার সেভ করা যায়নি") }
        }
    }

    fun updateOrderStatus(order: OrderRecord, newStatus: OrderStatus, trackingId: String? = null) {
        viewModelScope.launch {
            repository.updateOrderStatus(order.id, order.customerName, newStatus, trackingId, _activeHandler.value)
                .onSuccess { emitMessage("স্ট্যাটাস আপডেট: ${newStatus.labelBn}") }
                .onFailure { emitMessage(it.localizedMessage ?: "স্ট্যাটাস আপডেট ব্যর্থ") }
        }
    }

    fun deleteOrder(order: OrderRecord) {
        viewModelScope.launch {
            repository.deleteOrder(order.id, order.customerName, _activeHandler.value)
                .onSuccess { emitMessage("অর্ডার মুছে ফেলা হয়েছে") }
                .onFailure { emitMessage(it.localizedMessage ?: "অর্ডার মোছা যায়নি") }
        }
    }

    fun addExpense(expense: ExpenseRecord) {
        viewModelScope.launch {
            repository.addExpense(expense, _activeHandler.value)
                .onSuccess { emitMessage("খরচ যুক্ত হয়েছে ✓") }
                .onFailure { emitMessage(it.localizedMessage ?: "খরচ সেভ করা যায়নি") }
        }
    }

    fun deleteExpense(expense: ExpenseRecord) {
        viewModelScope.launch {
            repository.deleteExpense(expense.id, expense.title, _activeHandler.value)
                .onSuccess { emitMessage("খরচ মুছে ফেলা হয়েছে") }
                .onFailure { emitMessage(it.localizedMessage ?: "খরচ মোছা যায়নি") }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun markAllNotificationsRead(unreadIds: List<String>) {
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            repository.markAllNotificationsRead(unreadIds)
                .onSuccess { emitMessage("সব নোটিফিকেশন পড়া হয়েছে") }
        }
    }

    fun triggerTestNotification() {
        viewModelScope.launch {
            repository.createAlertNotification(
                title = "টেস্ট অ্যালার্ট • শিকড় হাব",
                body = "ইমেইল ও মোবাইল নোটিফিকেশন সেন্টার সচল আছে (+880 1736-729708)",
                category = NotificationCategory.SYSTEM,
            )
        }
    }

    fun addSavedReply(title: String, body: String) {
        if (title.isBlank() || body.isBlank()) return
        viewModelScope.launch {
            repository.addSavedReply(title, body)
                .onSuccess { emitMessage("রিপ্লাই টেমপ্লেট সেভ হয়েছে ✓") }
                .onFailure { emitMessage(it.localizedMessage ?: "টেমপ্লেট সেভ ব্যর্থ") }
        }
    }

    fun deleteSavedReply(replyId: String) {
        viewModelScope.launch {
            repository.deleteSavedReply(replyId)
        }
    }

    fun deleteCaptionDraft(captionId: String) {
        viewModelScope.launch {
            repository.deleteCaptionDraft(captionId)
        }
    }

    fun generateAiReply(
        customerMessage: String,
        tone: String,
        trackingId: String,
        productContext: String,
    ) {
        if (customerMessage.isBlank()) {
            _aiReplyState.value = AiReplyState.Error("অনুগ্রহ করে কাস্টমারের মেসেজটি লিখুন।")
            return
        }
        viewModelScope.launch {
            _aiReplyState.value = AiReplyState.Loading
            try {
                var finalReply = ""
                aiRepository.streamCustomerReply(
                    customerMessage = customerMessage.trim(),
                    tone = tone,
                    trackingId = trackingId.trim(),
                    productContext = productContext.trim(),
                ).collect { accumulated ->
                    finalReply = accumulated
                    _aiReplyState.value = AiReplyState.Streaming(accumulated)
                }
                if (finalReply.isNotBlank()) {
                    _aiReplyState.value = AiReplyState.Success(finalReply)
                } else {
                    _aiReplyState.value = AiReplyState.Error("AI কোনো রিপ্লাই দেয়নি। আবার চেষ্টা করুন।")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI reply timed out", e)
                _aiReplyState.value = AiReplyState.Error("সময় শেষ হয়ে গেছে (Timeout)। আবার চেষ্টা করুন।")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI reply generation failed", e)
                _aiReplyState.value = AiReplyState.Error(e.localizedMessage ?: "AI রিপ্লাই তৈরি ব্যর্থ হয়েছে।")
            }
        }
    }

    fun generateAiPost(
        productName: String,
        priceBdt: String,
        offerNote: String,
        category: String,
    ) {
        if (productName.isBlank()) {
            _aiPostState.value = AiPostState.Error("পণ্যের নাম লিখুন।")
            return
        }
        viewModelScope.launch {
            _aiPostState.value = AiPostState.Loading
            try {
                val post = aiRepository.generateSocialPost(
                    productName = productName.trim(),
                    priceBdt = priceBdt.trim(),
                    offerNote = offerNote.trim(),
                    category = category.trim(),
                )
                _aiPostState.value = AiPostState.Success(post, productName.trim())
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI post timed out", e)
                _aiPostState.value = AiPostState.Error("পোস্ট তৈরির সময় শেষ হয়ে গেছে। আবার চেষ্টা করুন।")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI post generation failed", e)
                _aiPostState.value = AiPostState.Error(e.localizedMessage ?: "AI পোস্ট তৈরি ব্যর্থ হয়েছে।")
            }
        }
    }

    fun saveGeneratedPost(productName: String, post: GeneratedSocialPost) {
        viewModelScope.launch {
            repository.saveCaptionDraft(
                productName = productName,
                headline = post.headline,
                caption = "${post.headline}\n\n${post.facebookCaption}\n\n${post.callToAction}",
                hashtags = post.hashtags,
                bestTime = post.bestPostTime,
            ).onSuccess { emitMessage("পোস্ট ড্রাফট Firestore-এ সেভ হয়েছে ✓") }
                .onFailure { emitMessage(it.localizedMessage ?: "ড্রাফট সেভ ব্যর্থ") }
        }
    }
}

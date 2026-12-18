package com.example.data

import android.content.Context
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private fun resolveFirestoreDatabaseId(context: Context): String {
    val appContext = context.applicationContext
    val resId = appContext.resources.getIdentifier("firestore_database_id", "string", appContext.packageName)
    if (resId != 0) {
        val value = runCatching { appContext.getString(resId) }.getOrNull()?.trim()
        if (!value.isNullOrEmpty()) return value
    }
    return "(default)"
}

class HubRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            resolveFirestoreDatabaseId(context),
        ),
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing Shikorr Hub.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeSubcollection(
        subcollection: String,
        clazz: Class<T>,
        orderByField: String = "createdAt",
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .orderBy(orderByField, Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeOrders(): Flow<List<OrderRecord>> =
        observeSubcollection("orders", OrderRecord::class.java)

    fun observeExpenses(): Flow<List<ExpenseRecord>> =
        observeSubcollection("expenses", ExpenseRecord::class.java)

    fun observeNotifications(): Flow<List<HubNotification>> =
        observeSubcollection("notifications", HubNotification::class.java)

    fun observeAuditLogs(): Flow<List<AuditLogEntry>> =
        observeSubcollection("auditLogs", AuditLogEntry::class.java)

    fun observeSavedReplies(): Flow<List<SavedReplyTemplate>> =
        observeSubcollection("savedReplies", SavedReplyTemplate::class.java)

    fun observeCaptions(): Flow<List<PostCaptionDraft>> =
        observeSubcollection("captions", PostCaptionDraft::class.java)

    suspend fun addOrder(order: OrderRecord, actor: String): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders"
        return try {
            val uid = requireUserId()
            require(order.customerName.isNotBlank() && order.phone.isNotBlank()) {
                "Customer name and phone are required."
            }
            val ref = userDoc(uid).collection("orders").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "externalOrderId" to order.externalOrderId?.takeIf { it.isNotBlank() }?.take(80),
                "customerName" to order.customerName.trim().take(120),
                "phone" to order.phone.trim().take(40),
                "email" to order.email?.takeIf { it.isNotBlank() }?.take(120),
                "source" to order.source.trim().ifBlank { "Direct" }.take(60),
                "productDetails" to order.productDetails.trim().ifBlank { "Product" }.take(500),
                "quantity" to order.quantity.coerceIn(1L, 100000L),
                "totalAmount" to order.totalAmount.coerceIn(0.0, 100000000.0),
                "advancePaid" to order.advancePaid.coerceIn(0.0, 100000000.0),
                "deliveryArea" to order.areaEnum.name,
                "address" to order.address.trim().ifBlank { "Bangladesh" }.take(500),
                "courier" to order.courierEnum.name,
                "trackingId" to order.trackingId?.takeIf { it.isNotBlank() }?.take(100),
                "assignedHandler" to order.assignedHandler.trim().ifBlank { actor }.take(80),
                "status" to order.statusEnum.name,
                "followUpDate" to order.followUpDate?.takeIf { it.isNotBlank() }?.take(40),
                "note" to order.note?.takeIf { it.isNotBlank() }?.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            appendNotification(
                uid = uid,
                title = "নতুন অর্ডার: ${order.customerName.trim().take(40)}",
                body = "${order.productDetails.take(60)} • ৳${order.totalAmount.toInt()} (${order.source})",
                category = NotificationCategory.ORDER,
            )
            appendAudit(uid, actor, "ORDER_CREATED", "Added order for ${order.customerName.trim()} (${order.phone.trim()})")
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        orderId: String,
        customerName: String,
        newStatus: OrderStatus,
        trackingId: String?,
        actor: String,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders/$orderId"
        return try {
            val uid = requireUserId()
            require(orderId.isNotBlank())
            val ref = userDoc(uid).collection("orders").document(orderId)
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!trackingId.isNullOrBlank()) {
                payload["trackingId"] = trackingId.trim().take(100)
            }
            ref.update(payload).await()
            appendNotification(
                uid = uid,
                title = "স্ট্যাটাস আপডেট: ${newStatus.labelBn}",
                body = "$customerName — ${newStatus.labelEn}" + (trackingId?.takeIf { it.isNotBlank() }?.let { " (ID: $it)" } ?: ""),
                category = NotificationCategory.COURIER,
            )
            appendAudit(uid, actor, "STATUS_UPDATED", "$customerName → ${newStatus.labelEn}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(orderId: String, customerName: String, actor: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders/$orderId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("orders").document(orderId)
            path = ref.path
            ref.delete().await()
            appendAudit(uid, actor, "ORDER_DELETED", "Deleted order for $customerName")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addExpense(expense: ExpenseRecord, actor: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses"
        return try {
            val uid = requireUserId()
            require(expense.title.isNotBlank()) { "Expense title is required." }
            val ref = userDoc(uid).collection("expenses").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "category" to expense.categoryEnum.name,
                "title" to expense.title.trim().take(160),
                "amount" to expense.amount.coerceIn(0.0, 100000000.0),
                "expenseDate" to expense.expenseDate.ifBlank { HubCalculators.todayIsoDate() }.take(40),
                "note" to expense.note?.takeIf { it.isNotBlank() }?.take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            appendAudit(uid, actor, "EXPENSE_ADDED", "${expense.title.trim()} • ৳${expense.amount.toInt()}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: String, title: String, actor: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses/$expenseId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("expenses").document(expenseId)
            path = ref.path
            ref.delete().await()
            appendAudit(uid, actor, "EXPENSE_DELETED", "Deleted expense: $title")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("notifications").document(notificationId)
            path = ref.path
            ref.update(mapOf("readState" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(unreadIds: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val batch = db.batch()
            unreadIds.take(400).forEach { id ->
                batch.update(userDoc(uid).collection("notifications").document(id), mapOf("readState" to true))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/notifications")
            Result.failure(e)
        }
    }

    suspend fun addSavedReply(title: String, body: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savedReplies"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("savedReplies").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(100),
                    "body" to body.trim().take(1500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedReply(replyId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savedReplies/$replyId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("savedReplies").document(replyId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCaptionDraft(
        productName: String,
        headline: String,
        caption: String,
        hashtags: String,
        bestTime: String,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/captions"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("captions").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "productName" to productName.trim().take(160),
                    "headline" to headline.trim().take(200),
                    "caption" to caption.trim().take(3000),
                    "hashtags" to hashtags.trim().take(500),
                    "bestTime" to bestTime.trim().take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCaptionDraft(captionId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/captions/$captionId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("captions").document(captionId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createAlertNotification(title: String, body: String, category: NotificationCategory): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            appendNotification(uid, title, body, category)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/notifications")
            Result.failure(e)
        }
    }

    private suspend fun appendNotification(
        uid: String,
        title: String,
        body: String,
        category: NotificationCategory,
    ) {
        val ref = userDoc(uid).collection("notifications").document()
        ref.set(
            mapOf(
                "userId" to uid,
                "title" to title.take(160),
                "body" to body.take(500),
                "category" to category.name,
                "readState" to false,
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    private suspend fun appendAudit(uid: String, actor: String, action: String, detail: String) {
        val ref = userDoc(uid).collection("auditLogs").document()
        ref.set(
            mapOf(
                "userId" to uid,
                "actor" to actor.take(80),
                "action" to action.take(120),
                "detail" to detail.take(400),
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }
}

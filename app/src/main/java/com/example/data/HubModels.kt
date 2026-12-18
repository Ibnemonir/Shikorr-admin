package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class OrderStatus(val labelBn: String, val labelEn: String) {
    PENDING("পেন্ডিং", "Pending"),
    CONFIRMED("কনফার্মড", "Confirmed"),
    PACKED("প্যাকড", "Packed"),
    DISPATCHED("পাঠানো হয়েছে", "Dispatched"),
    DELIVERED("ডেলিভার্ড", "Delivered"),
    RETURNED("রিটার্নড", "Returned");

    fun next(): OrderStatus = when (this) {
        PENDING -> CONFIRMED
        CONFIRMED -> PACKED
        PACKED -> DISPATCHED
        DISPATCHED -> DELIVERED
        DELIVERED -> DELIVERED
        RETURNED -> PENDING
    }

    companion object {
        fun safeValueOf(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class DeliveryArea(val labelBn: String, val labelEn: String) {
    INSIDE_BRAHMANBARIA("ব্রাহ্মণবাড়িয়ার ভেতরে", "Inside Brahmanbaria"),
    OUTSIDE_BRAHMANBARIA("ব্রাহ্মণবাড়িয়ার বাইরে", "Outside Brahmanbaria");

    companion object {
        fun safeValueOf(raw: String?): DeliveryArea =
            entries.firstOrNull { it.name == raw } ?: OUTSIDE_BRAHMANBARIA
    }
}

enum class CourierPartner(val label: String) {
    STEADFAST("Steadfast"),
    PATHAO("Pathao"),
    REDX("RedX"),
    SUNDARBAN("Sundarban"),
    SA_PARIBAHAN("SA Paribahan");

    companion object {
        fun safeValueOf(raw: String?): CourierPartner =
            entries.firstOrNull { it.name == raw } ?: STEADFAST
    }
}

enum class ExpenseCategory(val labelBn: String, val labelEn: String) {
    PRODUCT_PURCHASE("পণ্য ক্রয়", "Product Purchase"),
    PACKAGING("প্যাকেজিং", "Packaging"),
    COURIER_DELIVERY("কুরিয়ার/ডেলিভারি", "Courier/Delivery"),
    MARKETING_ADS("মার্কেটিং/অ্যাড", "Marketing/Ads"),
    MISC("অন্যান্য", "Misc");

    companion object {
        fun safeValueOf(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: MISC
    }
}

enum class NotificationCategory(val label: String) {
    ORDER("Order"),
    FOLLOW_UP("Follow-up"),
    COURIER("Courier"),
    SYSTEM("System");

    companion object {
        fun safeValueOf(raw: String?): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

data class TeamMemberRole(
    val name: String,
    val roleTitle: String,
    val permissionsSummary: String,
)

object ShikorrTeam {
    val members: List<TeamMemberRole> = listOf(
        TeamMemberRole(
            name = "মনির হোসেন",
            roleTitle = "Admin",
            permissionsSummary = "পূর্ণ অ্যাক্সেস, API/Webhook সেটিংস, টিম রোল ও অডিট লগ",
        ),
        TeamMemberRole(
            name = "মোস্তফা কামাল নাজমুল",
            roleTitle = "Marketing & Orders",
            permissionsSummary = "অর্ডার এন্ট্রি, স্ট্যাটাস আপডেট, কুরিয়ার ডিসপ্যাচ ও পোস্ট প্ল্যানিং",
        ),
        TeamMemberRole(
            name = "মোঃ বাহার মিয়া",
            roleTitle = "Customer Outreach",
            permissionsSummary = "ফলো-আপ, কাস্টমার রিপ্লাই ও COD ট্র্যাকিং",
        ),
    )

    val orderSources: List<String> = listOf(
        "Facebook Page",
        "Messenger",
        "WhatsApp",
        "shikorr.com Webhook",
        "Direct",
    )

    val defaultReplies: List<Pair<String, String>> = listOf(
        "অর্ডার কনফার্মেশন" to "আসসালামু আলাইকুম {customer_name}, শিকড় (Shikorr) থেকে আপনার অর্ডারটি কনফার্ম হয়েছে! ইনশাআল্লাহ ৩–৫ কর্মদিবসের মধ্যে ডেলিভারি পাবেন। সহায়তা: +880 1736-729708",
        "ট্র্যাকিং আপডেট" to "প্রিয় {customer_name}, আপনার পার্সেলটি কুরিয়ারে পাঠানো হয়েছে। ট্র্যাকিং আইডি: {tracking_id}। যেকোনো সহায়তায় কল করুন: +880 1736-729708। ধন্যবাদ — শিকড়!",
        "৫% বিকাশ ছাড়" to "শিকড়ে অর্ডার করার জন্য ধন্যবাদ! ক্যাশ অন ডেলিভারির পাশাপাশি অগ্রিম বিকাশ পেমেন্টে সরাসরি ৫% ছাড় রয়েছে। বিস্তারিত: https://shikorr.com",
    )
}

@Keep
@IgnoreExtraProperties
data class OrderRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val externalOrderId: String? = null,
    val customerName: String = "",
    val phone: String = "",
    val email: String? = null,
    val source: String = "Facebook Page",
    val productDetails: String = "",
    val quantity: Long = 1L,
    val totalAmount: Double = 0.0,
    val advancePaid: Double = 0.0,
    val deliveryArea: String = DeliveryArea.OUTSIDE_BRAHMANBARIA.name,
    val address: String = "",
    val courier: String = CourierPartner.STEADFAST.name,
    val trackingId: String? = null,
    val assignedHandler: String = ShikorrTeam.members.first().name,
    val status: String = OrderStatus.PENDING.name,
    val followUpDate: String? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val codDue: Double get() = (totalAmount - advancePaid).coerceAtLeast(0.0)
    val statusEnum: OrderStatus get() = OrderStatus.safeValueOf(status)
    val areaEnum: DeliveryArea get() = DeliveryArea.safeValueOf(deliveryArea)
    val courierEnum: CourierPartner get() = CourierPartner.safeValueOf(courier)
}

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = ExpenseCategory.PRODUCT_PURCHASE.name,
    val title: String = "",
    val amount: Double = 0.0,
    val expenseDate: String = "",
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: ExpenseCategory get() = ExpenseCategory.safeValueOf(category)
}

@Keep
@IgnoreExtraProperties
data class HubNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = NotificationCategory.SYSTEM.name,
    val readState: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actor: String = "",
    val action: String = "",
    val detail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavedReplyTemplate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PostCaptionDraft(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productName: String = "",
    val headline: String = "",
    val caption: String = "",
    val hashtags: String = "",
    val bestTime: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class HubProfileSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val activeHandler: String = ShikorrTeam.members.first().name,
    val emailAlertsEnabled: Boolean = true,
    val smsAlertsEnabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

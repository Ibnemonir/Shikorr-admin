package com.example.data

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

data class CourierQuote(
    val courier: CourierPartner,
    val area: DeliveryArea,
    val weightKg: Double,
    val itemPrice: Double,
    val costPrice: Double,
    val deliveryCharge: Double,
    val codFee: Double,
    val customerPayable: Double,
    val merchantReceivable: Double,
    val estimatedProfit: Double,
) {
    fun toBanglaQuoteText(): String {
        val areaLabel = area.labelBn
        return buildString {
            appendLine("শিকড় (Shikorr) — ডেলিভারি কোটেশন")
            appendLine("কুরিয়ার: ${courier.label} ($areaLabel)")
            appendLine("ওজন: ${String.format(Locale.US, "%.1f", weightKg)} কেজি")
            appendLine("পণ্যের দাম: ৳${itemPrice.roundToInt()}")
            appendLine("ডেলিভারি চার্জ: ৳${deliveryCharge.roundToInt()}")
            if (codFee > 0) appendLine("COD চার্জ (১%): ৳${codFee.roundToInt()}")
            appendLine("মোট প্রদেয়: ৳${customerPayable.roundToInt()}")
            append("অর্ডার/সহায়তা: +880 1736-729708 | shikorr.com")
        }
    }
}

object HubCalculators {

    const val BRAND_CONTACT = "+880 1736-729708"
    const val BRAND_LOCATION = "Radhika, Hablauchcha, Brahmanbaria Sadar"
    const val BRAND_FB_URL = "https://www.facebook.com/search/top?q=shikorr"
    const val META_BUSINESS_URL = "https://business.facebook.com/latest/inbox"
    const val ADMIN_DASHBOARD_URL = "https://shikorr.com/admin/dashboard"

    fun todayIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun calculateCourierQuote(
        courier: CourierPartner,
        area: DeliveryArea,
        weightKg: Double,
        itemPrice: Double,
        costPrice: Double,
    ): CourierQuote {
        val safeWeight = weightKg.coerceAtLeast(0.1)
        val extraKg = if (safeWeight > 1.0) ceil(safeWeight - 1.0) else 0.0
        val baseCharge = when (courier) {
            CourierPartner.STEADFAST -> if (area == DeliveryArea.INSIDE_BRAHMANBARIA) 60.0 else 110.0
            CourierPartner.PATHAO -> if (area == DeliveryArea.INSIDE_BRAHMANBARIA) 60.0 else 120.0
            CourierPartner.REDX -> if (area == DeliveryArea.INSIDE_BRAHMANBARIA) 65.0 else 125.0
            CourierPartner.SUNDARBAN -> if (area == DeliveryArea.INSIDE_BRAHMANBARIA) 70.0 else 130.0
            CourierPartner.SA_PARIBAHAN -> if (area == DeliveryArea.INSIDE_BRAHMANBARIA) 75.0 else 150.0
        }
        val extraCharge = extraKg * 20.0
        val deliveryCharge = baseCharge + extraCharge
        val codFee = if (area == DeliveryArea.OUTSIDE_BRAHMANBARIA) itemPrice * 0.01 else 0.0
        val customerPayable = itemPrice + deliveryCharge
        val merchantReceivable = itemPrice - codFee
        val estimatedProfit = merchantReceivable - costPrice

        return CourierQuote(
            courier = courier,
            area = area,
            weightKg = safeWeight,
            itemPrice = itemPrice,
            costPrice = costPrice,
            deliveryCharge = deliveryCharge,
            codFee = codFee,
            customerPayable = customerPayable,
            merchantReceivable = merchantReceivable,
            estimatedProfit = estimatedProfit,
        )
    }

    fun formatParcelSlip(order: OrderRecord): String = buildString {
        appendLine("📦 শিকড় (Shikorr) পার্সেল স্লিপ")
        appendLine("━━━━━━━━━━━━━━")
        appendLine("প্রাপক: ${order.customerName}")
        appendLine("ফোন: ${order.phone}")
        appendLine("ঠিকানা: ${order.address}")
        appendLine("এলাকা: ${order.areaEnum.labelBn}")
        appendLine("পণ্য: ${order.productDetails} (x${order.quantity})")
        appendLine("কুরিয়ার: ${order.courierEnum.label}")
        if (!order.trackingId.isNullOrBlank()) {
            appendLine("ট্র্যাকিং আইডি: ${order.trackingId}")
        }
        appendLine("মোট: ৳${order.totalAmount.roundToInt()} | অগ্রিম: ৳${order.advancePaid.roundToInt()}")
        appendLine("COD বকেয়া: ৳${order.codDue.roundToInt()}")
        appendLine("দায়িত্বে: ${order.assignedHandler}")
        appendLine("━━━━━━━━━━━━━━")
        append("প্রেরক: শিকড় • $BRAND_CONTACT • $BRAND_LOCATION")
    }

    fun toWhatsAppUrl(rawPhone: String, message: String? = null): String {
        val digits = rawPhone.filter { it.isDigit() }
        val bdPhone = when {
            digits.startsWith("880") -> digits
            digits.startsWith("0") -> "88$digits"
            digits.length == 10 -> "880$digits"
            else -> digits
        }
        return if (message.isNullOrBlank()) {
            "https://wa.me/$bdPhone"
        } else {
            val encoded = java.net.URLEncoder.encode(message, "UTF-8")
            "https://wa.me/$bdPhone?text=$encoded"
        }
    }

    fun ordersToCsv(orders: List<OrderRecord>): String = buildString {
        appendLine("Customer,Phone,Source,Product,Qty,TotalBDT,AdvanceBDT,CODDueBDT,Area,Address,Courier,TrackingID,Handler,Status,FollowUp,Note")
        orders.forEach { o ->
            appendLine(
                listOf(
                    o.customerName,
                    o.phone,
                    o.source,
                    o.productDetails,
                    o.quantity.toString(),
                    o.totalAmount.toString(),
                    o.advancePaid.toString(),
                    o.codDue.toString(),
                    o.areaEnum.labelEn,
                    o.address,
                    o.courierEnum.label,
                    o.trackingId.orEmpty(),
                    o.assignedHandler,
                    o.statusEnum.labelEn,
                    o.followUpDate.orEmpty(),
                    o.note.orEmpty(),
                ).joinToString(",") { escapeCsv(it) },
            )
        }
    }

    fun expensesToCsv(expenses: List<ExpenseRecord>): String = buildString {
        appendLine("Date,Category,Title,AmountBDT,Note")
        expenses.forEach { e ->
            appendLine(
                listOf(
                    e.expenseDate,
                    e.categoryEnum.labelEn,
                    e.title,
                    e.amount.toString(),
                    e.note.orEmpty(),
                ).joinToString(",") { escapeCsv(it) },
            )
        }
    }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return if (clean.contains(",") || clean.contains("\n") || clean.contains("\"")) "\"$clean\"" else clean
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun applyReplyPlaceholders(template: String, customerName: String, trackingId: String): String =
        template
            .replace("{customer_name}", customerName.ifBlank { "সম্মানিত গ্রাহক" })
            .replace("{tracking_id}", trackingId.ifBlank { "শীঘ্রই পাঠানো হবে" })
}

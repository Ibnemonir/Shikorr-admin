package com.example.admin.data

import java.util.Locale

enum class OrderStatus(val apiValue: String, val displayLabel: String) {
    PENDING("pending", "Pending"),
    CONFIRMED("confirmed", "Confirmed"),
    SHIPPED("shipped", "Shipped"),
    DELIVERED("delivered", "Delivered");

    companion object {
        fun fromApi(raw: String?): OrderStatus {
            val normalized = raw?.trim()?.lowercase(Locale.ROOT) ?: return PENDING
            return entries.firstOrNull { it.apiValue == normalized } ?: PENDING
        }
    }
}

enum class OrderFilter(val apiValue: String) {
    ALL("all"),
    PENDING("pending"),
    CONFIRMED("confirmed"),
    SHIPPED("shipped"),
    DELIVERED("delivered"),
}

data class AdminOrder(
    val id: String,
    val customer: String,
    val phone: String,
    val payment: String,
    val total: Int,
    val status: OrderStatus,
)

data class AdminProduct(
    val id: Long,
    val name: String,
    val category: String,
    val price: Int,
    val stock: Int,
    val isFlash: Boolean,
)

enum class ApiConnectionMode {
    DEMO_MODE,
    TESTING,
    LIVE_CONNECTED,
}

enum class SmartSectionTab {
    ORDERS,
    PRODUCTS,
    FLASH_SALE,
    HEALTH_SERVICES,
}

object SmartAdminLogic {

    fun defaultDemoOrders(): List<AdminOrder> = listOf(
        AdminOrder(
            id = "SHK-1041",
            customer = "রফিকুল ইসলাম",
            phone = "01711-000001",
            payment = "COD",
            total = 1450,
            status = OrderStatus.PENDING,
        ),
        AdminOrder(
            id = "SHK-1042",
            customer = "সাদিয়া আফরিন",
            phone = "01819-000002",
            payment = "bKash (-5%)",
            total = 2280,
            status = OrderStatus.CONFIRMED,
        ),
        AdminOrder(
            id = "SHK-1043",
            customer = "কামরুল হাসান",
            phone = "01912-000003",
            payment = "COD",
            total = 950,
            status = OrderStatus.SHIPPED,
        ),
    )

    fun defaultDemoProducts(): List<AdminProduct> = listOf(
        AdminProduct(
            id = 1L,
            name = "কাঠের ঘানির খাঁটি সরিষার তেল (১L)",
            category = "Organic & Grocery",
            price = 480,
            stock = 24,
            isFlash = true,
        ),
        AdminProduct(
            id = 2L,
            name = "তালটুপি (হস্তশিল্প)",
            category = "Shikorr Craft",
            price = 650,
            stock = 4,
            isFlash = false,
        ),
        AdminProduct(
            id = 3L,
            name = "Giftneer প্রিমিয়াম কম্বো বক্স",
            category = "Giftneer shikorr",
            price = 1650,
            stock = 12,
            isFlash = true,
        ),
    )

    val productCategories = listOf(
        "Shikorr Craft",
        "Organic & Grocery",
        "Giftneer shikorr",
        "Health & Care",
    )

    fun filterOrders(
        orders: List<AdminOrder>,
        query: String,
        filter: OrderFilter,
    ): List<AdminOrder> {
        val q = query.trim().lowercase(Locale.ROOT)
        return orders.filter { order ->
            val statusMatches = filter == OrderFilter.ALL || order.status.apiValue == filter.apiValue
            val queryMatches = q.isEmpty() ||
                order.customer.lowercase(Locale.ROOT).contains(q) ||
                order.phone.lowercase(Locale.ROOT).contains(q) ||
                order.id.lowercase(Locale.ROOT).contains(q)
            statusMatches && queryMatches
        }
    }

    fun countPendingOrders(orders: List<AdminOrder>): Int =
        orders.count { it.status == OrderStatus.PENDING }

    fun countLowStockProducts(products: List<AdminProduct>, threshold: Int = 5): Int =
        products.count { it.stock <= threshold }

    fun computeTodaySalesDisplay(orders: List<AdminOrder>, isDemo: Boolean): Int {
        if (isDemo && orders == defaultDemoOrders()) {
            return 18450
        }
        return orders.sumOf { it.total }
    }
}

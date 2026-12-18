package com.example.admin

import com.example.admin.data.OrderFilter
import com.example.admin.data.OrderStatus
import com.example.admin.data.SmartAdminLogic
import com.example.admin.webview.AdminWebConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminConfigTest {

    @Test
    fun `default admin dashboard url points to shikorr admin dashboard`() {
        assertEquals("https://shikorr.com/admin/dashboard", AdminWebConfig.DEFAULT_ADMIN_URL)
        assertTrue(AdminWebConfig.isTrustedShikorrHost("shikorr.com"))
        assertTrue(AdminWebConfig.isTrustedShikorrHost("admin.shikorr.com"))
        assertFalse(AdminWebConfig.isTrustedShikorrHost("notshikorr.com"))
    }

    @Test
    fun `smart admin order filtering and kpi counters behave accurately`() {
        val orders = SmartAdminLogic.defaultDemoOrders()
        val products = SmartAdminLogic.defaultDemoProducts()

        assertEquals(1, SmartAdminLogic.countPendingOrders(orders))
        assertEquals(1, SmartAdminLogic.countLowStockProducts(products))
        assertEquals(18450, SmartAdminLogic.computeTodaySalesDisplay(orders, isDemo = true))

        val confirmedOnly = SmartAdminLogic.filterOrders(orders, "", OrderFilter.CONFIRMED)
        assertEquals(1, confirmedOnly.size)
        assertEquals("SHK-1042", confirmedOnly.first().id)

        val searchByPhone = SmartAdminLogic.filterOrders(orders, "01912", OrderFilter.ALL)
        assertEquals(1, searchByPhone.size)
        assertEquals(OrderStatus.SHIPPED, searchByPhone.first().status)
    }
}

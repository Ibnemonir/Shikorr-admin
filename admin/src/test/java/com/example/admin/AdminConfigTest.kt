package com.example.admin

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
}

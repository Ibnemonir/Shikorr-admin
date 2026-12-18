package com.example.data

import android.content.Context
import com.example.ui.theme.AppThemeMode

class StorePreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getThemeMode(): AppThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
        return runCatching { AppThemeMode.valueOf(raw ?: AppThemeMode.SYSTEM.name) }
            .getOrDefault(AppThemeMode.SYSTEM)
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun getActiveHandler(): String =
        prefs.getString(KEY_ACTIVE_HANDLER, ShikorrTeam.members.first().name)
            ?: ShikorrTeam.members.first().name

    fun setActiveHandler(name: String) {
        prefs.edit().putString(KEY_ACTIVE_HANDLER, name).apply()
    }

    fun getPinHash(): String? = prefs.getString(KEY_PIN_HASH, null)?.takeIf { it.isNotBlank() }

    fun setPin(pin: String?) {
        if (pin.isNullOrBlank()) {
            prefs.edit().remove(KEY_PIN_HASH).apply()
        } else {
            prefs.edit().putString(KEY_PIN_HASH, HubCalculators.sha256Hex(pin)).apply()
        }
    }

    fun verifyPin(pin: String): Boolean {
        val stored = getPinHash() ?: return true
        return stored == HubCalculators.sha256Hex(pin)
    }

    companion object {
        private const val PREFS_NAME = "shikorr_store_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ACTIVE_HANDLER = "active_handler"
        private const val KEY_PIN_HASH = "hub_pin_hash"
    }
}

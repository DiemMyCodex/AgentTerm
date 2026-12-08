package com.termux.state

import android.content.Context
import android.os.PowerManager

enum class GlassMode {
    On,
    Reduced,
    Off
}

/**
 * Persists Glass theme mode and terminal pinch font size cleanly.
 */
class GlassSettingsStore(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadGlassMode(): GlassMode {
        val raw = prefs.getString(KEY_GLASS_MODE, GlassMode.On.name)
        return GlassMode.entries.firstOrNull { it.name == raw } ?: GlassMode.On
    }

    fun saveGlassMode(mode: GlassMode) {
        prefs.edit().putString(KEY_GLASS_MODE, mode.name).apply()
    }

    fun loadFontSizeSp(): Int = prefs.getInt(KEY_FONT_SIZE_SP, DEFAULT_FONT_SP).coerceIn(MIN_FONT_SP, MAX_FONT_SP)

    fun saveFontSizeSp(sp: Int) {
        prefs.edit().putInt(KEY_FONT_SIZE_SP, sp.coerceIn(MIN_FONT_SP, MAX_FONT_SP)).apply()
    }

    fun loadImeComposingEnabled(): Boolean {
        if (prefs.contains(KEY_IME_COMPOSING)) return prefs.getBoolean(KEY_IME_COMPOSING, true)
        return ImeComposingDefaults.shouldEnable(context)
    }

    fun saveImeComposingEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_IME_COMPOSING, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "agentterm_ui_prefs"
        private const val KEY_GLASS_MODE = "glass_mode"
        private const val KEY_FONT_SIZE_SP = "terminal_font_sp"
        private const val KEY_IME_COMPOSING = "ime_composing_enabled"
        const val MIN_FONT_SP = 8
        const val MAX_FONT_SP = 28
        const val DEFAULT_FONT_SP = 13

        fun isPowerSave(context: Context): Boolean {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            return pm?.isPowerSaveMode == true
        }

        fun resolveEffectiveMode(requested: GlassMode, isPowerSave: Boolean): GlassMode =
            if (requested == GlassMode.On && isPowerSave) GlassMode.Reduced else requested
    }
}

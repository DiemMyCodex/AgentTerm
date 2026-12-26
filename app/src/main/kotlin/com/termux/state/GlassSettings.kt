package com.termux.state

import android.content.Context
import android.os.PowerManager
import org.json.JSONArray

enum class GlassMode {
    On,
    Reduced,
    Off
}

/**
 * Persists Glass theme mode, accents, terminal scheme, font size, and quick launch prefs.
 */
class GlassSettingsStore(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val snippetsStore = SnippetsStore(context)

    fun loadGlassMode(): GlassMode {
        val raw = prefs.getString(KEY_GLASS_MODE, GlassMode.On.name)
        return GlassMode.entries.firstOrNull { it.name == raw } ?: GlassMode.On
    }

    fun saveGlassMode(mode: GlassMode) = prefs.edit().putString(KEY_GLASS_MODE, mode.name).apply()

    fun loadAccentPreset(): AccentPreset {
        val raw = prefs.getString(KEY_ACCENT_PRESET, AccentPreset.Cobalt.name)
        return AccentPreset.entries.firstOrNull { it.name == raw } ?: AccentPreset.Cobalt
    }

    fun saveAccentPreset(preset: AccentPreset) = prefs.edit().putString(KEY_ACCENT_PRESET, preset.name).apply()

    fun loadTerminalScheme(): TerminalScheme {
        val raw = prefs.getString(KEY_TERMINAL_SCHEME, TerminalScheme.Obsidian.name)
        return TerminalScheme.entries.firstOrNull { it.name == raw } ?: TerminalScheme.Obsidian
    }

    fun saveTerminalScheme(scheme: TerminalScheme) = prefs.edit().putString(KEY_TERMINAL_SCHEME, scheme.name).apply()

    fun loadFontSizeSp(): Int = prefs.getInt(KEY_FONT_SIZE_SP, DEFAULT_FONT_SP).coerceIn(MIN_FONT_SP, MAX_FONT_SP)

    fun saveFontSizeSp(sp: Int) = prefs.edit().putInt(KEY_FONT_SIZE_SP, sp.coerceIn(MIN_FONT_SP, MAX_FONT_SP)).apply()

    fun loadKeepAliveEnabled(): Boolean = prefs.getBoolean(KEY_KEEP_ALIVE_ENABLED, true)

    fun saveKeepAliveEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_KEEP_ALIVE_ENABLED, enabled).apply()

    fun saveSnippets(items: List<SnippetItem>) = snippetsStore.save(items)

    fun loadRecentProjects(defaults: List<String>): List<String> {
        val raw = prefs.getString(KEY_RECENT_PROJECTS, null) ?: return defaults
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }.ifEmpty { defaults }
        }.getOrDefault(defaults)
    }

    fun saveRecentProjects(paths: List<String>) {
        val arr = JSONArray()
        paths.take(MAX_RECENT_PROJECTS).forEach { arr.put(it) }
        prefs.edit().putString(KEY_RECENT_PROJECTS, arr.toString()).apply()
    }

    fun loadLastAgent(): Agent {
        val raw = prefs.getString(KEY_LAST_AGENT, Agent.OpenCode.name)
        return Agent.entries.firstOrNull { it.name == raw } ?: Agent.OpenCode
    }

    fun saveLastAgent(agent: Agent) = prefs.edit().putString(KEY_LAST_AGENT, agent.name).apply()

    fun loadLastProfileId(): String? = prefs.getString(KEY_LAST_PROFILE_ID, null)

    fun saveLastProfileId(profileId: String?) =
        prefs.edit().putString(KEY_LAST_PROFILE_ID, profileId ?: PROFILE_NONE).apply()

    fun buildInitialUiState(defaultProjects: List<String>, homePath: String): AppUiState = AppUiState(
        recentProjects = loadRecentProjects(defaultProjects),
        lastAgent = loadLastAgent(),
        lastProfileId = loadLastProfileId(),
        homePath = homePath,
        glassMode = loadGlassMode(),
        accentPreset = loadAccentPreset(),
        terminalScheme = loadTerminalScheme(),
        snippets = snippetsStore.load(),
        isPowerSave = isPowerSave(context),
        keepAliveEnabled = loadKeepAliveEnabled(),
        batteryUnrestricted = KeepAlivePolicy.isIgnoringBatteryOptimizations(context),
        fontSizeSp = loadFontSizeSp()
    )

    companion object {
        private const val PREFS_NAME = "agentterm_ui_prefs"
        private const val KEY_GLASS_MODE = "glass_mode"
        private const val KEY_ACCENT_PRESET = "accent_preset"
        private const val KEY_TERMINAL_SCHEME = "terminal_scheme"
        private const val KEY_FONT_SIZE_SP = "terminal_font_sp"
        private const val KEY_KEEP_ALIVE_ENABLED = "keep_alive_enabled"
        private const val KEY_RECENT_PROJECTS = "recent_projects_json"
        private const val KEY_LAST_AGENT = "last_agent"
        private const val KEY_LAST_PROFILE_ID = "last_profile_id"
        private const val MAX_RECENT_PROJECTS = 4
        const val PROFILE_NONE = ""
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

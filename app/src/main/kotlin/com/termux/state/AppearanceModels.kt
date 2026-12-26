package com.termux.state

import android.content.Context
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class AccentPreset(val label: String) {
    Cobalt("Cobalt"),
    Emerald("Emerald"),
    Amber("Amber"),
    Rose("Rose")
}

enum class TerminalScheme(val label: String) {
    Obsidian("Obsidian"),
    TokyoNight("Tokyo Night"),
    CatppuccinMocha("Catppuccin"),
    GruvboxDark("Gruvbox")
}

@Immutable
data class SnippetItem(
    val id: String,
    val label: String,
    val command: String,
    val autoEnter: Boolean = true
)

class SnippetsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): List<SnippetItem> {
        val raw = prefs.getString(KEY_SNIPPETS, null) ?: return DEFAULT_SNIPPETS
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                    val label = obj.optString("label").trim()
                    val command = obj.optString("command")
                    if (label.isNotEmpty() && command.isNotEmpty()) {
                        add(SnippetItem(id, label, command, obj.optBoolean("autoEnter", true)))
                    }
                }
            }
        }.getOrDefault(DEFAULT_SNIPPETS)
    }

    fun save(items: List<SnippetItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("label", item.label)
                    .put("command", item.command)
                    .put("autoEnter", item.autoEnter)
            )
        }
        prefs.edit().putString(KEY_SNIPPETS, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "agentterm_ui_prefs"
        private const val KEY_SNIPPETS = "quick_snippets_json"

        val DEFAULT_SNIPPETS: List<SnippetItem> = listOf(
            SnippetItem("preset_clear", "/clear", "/clear", autoEnter = true),
            SnippetItem("preset_compact", "/compact", "/compact", autoEnter = true),
            SnippetItem("preset_status", "git status", "git status", autoEnter = true),
            SnippetItem("preset_diff", "git diff", "git diff", autoEnter = true),
            SnippetItem("preset_ls", "ls -la", "ls -la", autoEnter = true)
        )
    }
}

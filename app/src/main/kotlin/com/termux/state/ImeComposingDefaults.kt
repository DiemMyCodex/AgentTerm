package com.termux.state

import android.content.Context
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
import java.util.Locale

object ImeComposingDefaults {
    private const val VI = "vi"

    fun shouldEnable(context: Context): Boolean {
        if (Locale.getDefault().language == VI) return true
        return try {
            currentImeHasVietnameseSubtype(context)
        } catch (_: Throwable) {
            false
        }
    }

    private fun currentImeHasVietnameseSubtype(context: Context): Boolean {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
        val currentId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        ) ?: return false
        val current = imm.enabledInputMethodList.firstOrNull { it.id == currentId } ?: return false
        return imm.getEnabledInputMethodSubtypeList(current, true).any(::isVietnamese)
    }

    private fun isVietnamese(subtype: InputMethodSubtype): Boolean {
        val tag = subtype.languageTag
        return tag == VI || tag.startsWith("$VI-") || tag.startsWith("${VI}_")
    }
}

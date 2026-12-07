package com.termux.ui.attach

object PathEscape {
    private const val MAX_NAME_LEN = 64
    private val unsafeChars = Regex("[^A-Za-z0-9._-]")

    /**
     * Sanitize an incoming display filename into an ASCII-safe, space-free name
     * preserving extension and bounded to 64 characters.
     */
    fun safeName(original: String?, fallbackPrefix: String = "file"): String {
        val raw = original?.trim().orEmpty()
        if (raw.isEmpty()) return fallbackPrefix

        val lastDot = raw.lastIndexOf('.')
        val hasExt = lastDot > 0 && lastDot < raw.length - 1
        val rawBase = if (hasExt) raw.substring(0, lastDot) else raw
        val rawExt = if (hasExt) raw.substring(lastDot) else ""

        val cleanExt = unsafeChars.replace(rawExt, "_").let { ext ->
            if (ext.length > 16) ext.take(16) else ext
        }
        val cleanBase = unsafeChars.replace(rawBase, "_").trim('_')
            .ifEmpty { fallbackPrefix }

        val maxBaseLen = (MAX_NAME_LEN - cleanExt.length).coerceAtLeast(1)
        val boundedBase = cleanBase.take(maxBaseLen)
        return (boundedBase + cleanExt).take(MAX_NAME_LEN)
    }

    /** Single-quote a path for POSIX shells, escaping embedded single quotes. */
    fun shellQuote(path: String): String {
        if (path.isEmpty()) return "''"
        return "'" + path.replace("'", "'\\''") + "'"
    }
}

package com.abdulrahman.lahjakey.ime.text

/**
 * Utilities for unlimited long-text clipboard handling (up to 100,000 chars),
 * atomic 4,000-char chunked InputConnection commits, and fresh quick-paste pill windows.
 */
object ChunkedTextCommitter {
    const val DEFAULT_CHUNK_SIZE = 4_000
    const val MAX_CLIPBOARD_LENGTH = 100_000

    fun splitIntoChunks(text: String, chunkSize: Int = DEFAULT_CHUNK_SIZE): List<String> {
        if (text.isEmpty()) return emptyList()
        if (text.length <= chunkSize) return listOf(text)
        val out = ArrayList<String>((text.length / chunkSize) + 1)
        var offset = 0
        while (offset < text.length) {
            val end = (offset + chunkSize).coerceAtMost(text.length)
            // Avoid splitting a UTF-16 surrogate pair in the middle
            val safeEnd = if (end < text.length && Character.isHighSurrogate(text[end - 1])) {
                end - 1
            } else {
                end
            }
            out.add(text.substring(offset, safeEnd))
            offset = safeEnd
        }
        return out
    }
}

object ClipboardQuickPastePolicy {
    const val QUICK_PASTE_WINDOW_MS = 180_000L // 3 minutes

    fun isFresh(capturedAtMs: Long, nowMs: Long, windowMs: Long = QUICK_PASTE_WINDOW_MS): Boolean {
        if (capturedAtMs <= 0L) return false
        val age = nowMs - capturedAtMs
        return age in 0L..windowMs
    }

    fun buildPreview(text: String, maxChars: Int = 36): String {
        val singleLine = text.replace(Regex("""\s+"""), " ").trim()
        return if (singleLine.length <= maxChars) singleLine else singleLine.take(maxChars - 1) + "…"
    }
}

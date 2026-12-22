package com.abdulrahman.lahjakey.domain.util

data class TextSnapshot(
    val text: String,
    val cursorStart: Int,
    val cursorEnd: Int,
    val isSelectionReplacement: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

class UndoStack(private val maxSize: Int = 20) {
    private val items = ArrayDeque<TextSnapshot>(maxSize)

    val size: Int
        get() = items.size

    val canUndo: Boolean
        get() = items.isNotEmpty()

    fun push(snapshot: TextSnapshot) {
        if (items.size >= maxSize) {
            items.removeFirst()
        }
        items.addLast(snapshot)
    }

    fun peek(): TextSnapshot? = items.lastOrNull()

    fun pop(): TextSnapshot? = if (items.isEmpty()) null else items.removeLast()

    fun clear() {
        items.clear()
    }
}

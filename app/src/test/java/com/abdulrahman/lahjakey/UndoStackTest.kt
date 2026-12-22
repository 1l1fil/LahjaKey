package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.domain.util.TextSnapshot
import com.abdulrahman.lahjakey.domain.util.UndoStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UndoStackTest {

    @Test
    fun pushesAndPopsLifoWithCursorPositions() {
        val stack = UndoStack(maxSize = 5)
        assertFalse(stack.canUndo)
        assertNull(stack.pop())

        val first = TextSnapshot("مرحبا", cursorStart = 5, cursorEnd = 5)
        val second = TextSnapshot("شلونك يا طيب", cursorStart = 2, cursorEnd = 7, isSelectionReplacement = true)
        stack.push(first)
        stack.push(second)

        assertTrue(stack.canUndo)
        assertEquals(2, stack.size)
        assertEquals(second, stack.pop())
        assertEquals(first, stack.pop())
        assertFalse(stack.canUndo)
    }

    @Test
    fun enforcesMaxCapacityDroppingOldest() {
        val stack = UndoStack(maxSize = 3)
        stack.push(TextSnapshot("1", 0, 0))
        stack.push(TextSnapshot("2", 1, 1))
        stack.push(TextSnapshot("3", 1, 1))
        stack.push(TextSnapshot("4", 1, 1))

        assertEquals(3, stack.size)
        assertEquals("4", stack.pop()?.text)
        assertEquals("3", stack.pop()?.text)
        assertEquals("2", stack.pop()?.text)
        assertNull(stack.pop())
    }

    @Test
    fun clearRemovesAllSnapshots() {
        val stack = UndoStack()
        stack.push(TextSnapshot("abc", 3, 3))
        stack.clear()
        assertEquals(0, stack.size)
        assertFalse(stack.canUndo)
    }
}

package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.ime.layout.KeyType
import com.abdulrahman.lahjakey.ime.layout.KeyboardLayouts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArabicLayoutParityTest {

    @Test
    fun exactFourRowElevenColumnArabicLayoutMatchesSpec() {
        val rows = KeyboardLayouts.arabicRows
        assertEquals(4, rows.size)

        // Row 1: 11 keys with digit hints 1..0 on cols 0..9 and NO hint on col 10 (ج)
        val row1 = rows[0]
        assertEquals(11, row1.size)
        assertEquals(
            listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج"),
            row1.map { it.label }
        )
        assertEquals(
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
            row1.subList(0, 10).map { it.secondaryHint }
        )
        assertNull(row1[10].secondaryHint)

        // Row 2: 11 keys
        val row2 = rows[1]
        assertEquals(11, row2.size)
        assertEquals(
            listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط"),
            row2.map { it.label }
        )

        // Row 3: 10 letter keys + borderless Backspace aligned in col 11
        val row3 = rows[2]
        assertEquals(11, row3.size)
        assertEquals(
            listOf("ذ", "ء", "ؤ", "ر", "ى", "ة", "و", "ز", "ظ", "د"),
            row3.subList(0, 10).map { it.label }
        )
        assertEquals(KeyType.BACKSPACE, row3[10].type)
        assertTrue(row3[10].isBorderlessIcon)

        // Row 4: 6 bottom controls (LEFT -> RIGHT)
        val row4 = rows[3]
        assertEquals(6, row4.size)
        assertEquals(KeyType.SWITCH_SYMBOLS, row4[0].type)
        assertEquals("؟123", row4[0].label)
        assertEquals("،", row4[1].label)
        assertEquals(KeyType.EMOJI_TOGGLE, row4[2].type)
        assertEquals(KeyType.SPACE, row4[3].type)
        assertEquals("العربية", row4[3].label)
        assertEquals(".", row4[4].label)
        assertEquals(KeyType.ENTER, row4[5].type)
    }

    @Test
    fun arabicLongPressAlternativesArePreserved() {
        val allKeys = KeyboardLayouts.arabicRows.flatten().associateBy { it.label }

        assertTrue(allKeys["ا"]!!.longPressOptions.containsAll(listOf("أ", "إ", "آ", "ٱ")))
        assertTrue(allKeys["ي"]!!.longPressOptions.containsAll(listOf("ئ", "ى")))
        assertTrue(allKeys["و"]!!.longPressOptions.contains("ؤ"))
        assertTrue(allKeys["ه"]!!.longPressOptions.contains("ة"))
        assertTrue(allKeys["ج"]!!.longPressOptions.contains("چ"))
        assertTrue(allKeys["ب"]!!.longPressOptions.contains("پ"))
        assertTrue(allKeys["ك"]!!.longPressOptions.contains("گ"))
        assertTrue(allKeys["ف"]!!.longPressOptions.contains("ڤ"))
        assertTrue(allKeys["." ]!!.longPressOptions.containsAll(listOf(".", "،", "؟", "!", ":", "؛", "…", "(", ")")))
    }
}

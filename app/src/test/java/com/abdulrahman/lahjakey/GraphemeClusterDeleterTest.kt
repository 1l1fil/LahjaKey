package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.ime.text.GraphemeClusterDeleter
import org.junit.Assert.assertEquals
import org.junit.Test

class GraphemeClusterDeleterTest {

    @Test
    fun deletesSingleCodepointEmojisAtomicallyInOneTap() {
        assertEquals("🫂".length, GraphemeClusterDeleter.deleteCountBeforeCursor("سلام 🫂"))
        assertEquals("🤗".length, GraphemeClusterDeleter.deleteCountBeforeCursor("اهلا 🤗"))
        assertEquals("😂".length, GraphemeClusterDeleter.deleteCountBeforeCursor("ههه 😂"))
    }

    @Test
    fun deletesVariationSelectorAndSkinToneEmojisAtomically() {
        val heart = "❤️"
        assertEquals(heart.length, GraphemeClusterDeleter.deleteCountBeforeCursor("احبك $heart"))
        val thumbsMedium = "👍🏽"
        assertEquals(thumbsMedium.length, GraphemeClusterDeleter.deleteCountBeforeCursor("تمام $thumbsMedium"))
    }

    @Test
    fun deletesRegionalIndicatorFlagsAtomically() {
        val iraq = "🇮🇶"
        assertEquals(iraq.length, GraphemeClusterDeleter.deleteCountBeforeCursor("العراق $iraq"))
        assertEquals(iraq.length, GraphemeClusterDeleter.deleteCountBeforeCursor("🇮🇶🇸🇦"))
    }

    @Test
    fun deletesZwjFamiliesAndEmoji16SequencesAtomically() {
        val family = "👨‍👩‍👧‍👦"
        assertEquals(family.length, GraphemeClusterDeleter.deleteCountBeforeCursor("عائلة $family"))
        val phoenix = "🐦‍🔥"
        assertEquals(phoenix.length, GraphemeClusterDeleter.deleteCountBeforeCursor("نار $phoenix"))
        val headShake = "🙂‍↔️"
        assertEquals(headShake.length, GraphemeClusterDeleter.deleteCountBeforeCursor("لا $headShake"))
    }

    @Test
    fun deletesKeycapsAndArabicLettersCorrectly() {
        val keycap = "1️⃣"
        assertEquals(keycap.length, GraphemeClusterDeleter.deleteCountBeforeCursor("رقم $keycap"))
        assertEquals(1, GraphemeClusterDeleter.deleteCountBeforeCursor("ب"))
        assertEquals(1, GraphemeClusterDeleter.deleteCountBeforeCursor("سلام"))
        assertEquals(0, GraphemeClusterDeleter.deleteCountBeforeCursor(""))
    }
}

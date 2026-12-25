package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.data.backup.BackupLearnedCorrection
import com.abdulrahman.lahjakey.data.backup.BackupLearnedWord
import com.abdulrahman.lahjakey.data.backup.LahjaBackupPayload
import com.abdulrahman.lahjakey.data.preferences.SpacebarSwipeMode
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacebarAndPopupSettingsTest {

    @Test
    fun v30DefaultsMatchSpecification() {
        val prefs = UserPreferences()
        assertEquals(SpacebarSwipeMode.DUAL_SMART, prefs.spacebarSwipeMode)
        assertFalse("autoCorrectOnSpace MUST default to OFF", prefs.autoCorrectOnSpace)
        assertFalse("showKeyPressPopup MUST default to OFF in v3.0", prefs.showKeyPressPopup)
        assertTrue("personalLearningEnabled should default to ON", prefs.personalLearningEnabled)
        assertTrue("smartEmojiSuggestionsEnabled should default to ON", prefs.smartEmojiSuggestionsEnabled)
        assertTrue("smartSentenceCompleteEnabled should default to ON", prefs.smartSentenceCompleteEnabled)
        assertEquals(200, prefs.longPressDelayMs)
        assertEquals(48, UserPreferences.MAX_RECENT_EMOJIS)
    }

    @Test
    fun spacebarSwipeModeRoundTripsLegacyAndFallsBackSafely() {
        assertEquals(SpacebarSwipeMode.DUAL_SMART, SpacebarSwipeMode.fromId("dual_smart"))
        assertEquals(SpacebarSwipeMode.DUAL_SMART, SpacebarSwipeMode.fromId("switch_language"))
        assertEquals(SpacebarSwipeMode.CURSOR_MOVE, SpacebarSwipeMode.fromId("cursor_move"))
        assertEquals(SpacebarSwipeMode.SWITCH_LANGUAGE_ONLY, SpacebarSwipeMode.fromId("switch_language_only"))
        assertEquals(SpacebarSwipeMode.DUAL_SMART, SpacebarSwipeMode.fromId("unknown_value"))
    }

    @Test
    fun backupPayloadV4PreservesPersonalDictionaryAndV3Preferences() {
        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val payload = LahjaBackupPayload(
            showKeyPressPopup = false,
            autoCorrectOnSpace = false,
            personalLearningEnabled = true,
            spacebarSwipeMode = SpacebarSwipeMode.DUAL_SMART.id,
            longPressDelayMs = 200,
            learnedWords = listOf(BackupLearnedWord("شلونك", "ar", useCount = 9)),
            learnedCorrections = listOf(BackupLearnedCorrection("اويد", "اريد", useCount = 4))
        )
        val decoded = json.decodeFromString<LahjaBackupPayload>(json.encodeToString(payload))
        assertEquals(4, decoded.schemaVersion)
        assertFalse(decoded.showKeyPressPopup)
        assertFalse(decoded.autoCorrectOnSpace)
        assertTrue(decoded.personalLearningEnabled)
        assertEquals("dual_smart", decoded.spacebarSwipeMode)
        assertEquals(200, decoded.longPressDelayMs)
        assertEquals("شلونك", decoded.learnedWords.single().word)
        assertEquals("اريد", decoded.learnedCorrections.single().correctedWord)
    }
}

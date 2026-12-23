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
    fun v21DefaultsMatchSpecification() {
        val prefs = UserPreferences()
        assertEquals(SpacebarSwipeMode.SWITCH_LANGUAGE, prefs.spacebarSwipeMode)
        assertFalse("autoCorrectOnSpace MUST default to OFF", prefs.autoCorrectOnSpace)
        assertTrue("showKeyPressPopup should default to ON", prefs.showKeyPressPopup)
        assertTrue("personalLearningEnabled should default to ON", prefs.personalLearningEnabled)
        assertEquals(48, UserPreferences.MAX_RECENT_EMOJIS)
    }

    @Test
    fun spacebarSwipeModeRoundTripsAndFallsBackSafely() {
        assertEquals(SpacebarSwipeMode.SWITCH_LANGUAGE, SpacebarSwipeMode.fromId("switch_language"))
        assertEquals(SpacebarSwipeMode.CURSOR_MOVE, SpacebarSwipeMode.fromId("cursor_move"))
        assertEquals(SpacebarSwipeMode.SWITCH_LANGUAGE, SpacebarSwipeMode.fromId("unknown_value"))
    }

    @Test
    fun backupPayloadV3PreservesPersonalDictionaryAndPreferences() {
        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val payload = LahjaBackupPayload(
            showKeyPressPopup = false,
            autoCorrectOnSpace = false,
            personalLearningEnabled = true,
            spacebarSwipeMode = SpacebarSwipeMode.CURSOR_MOVE.id,
            learnedWords = listOf(BackupLearnedWord("شلونك", "ar", useCount = 9)),
            learnedCorrections = listOf(BackupLearnedCorrection("اويد", "اريد", useCount = 4))
        )
        val decoded = json.decodeFromString<LahjaBackupPayload>(json.encodeToString(payload))
        assertEquals(3, decoded.schemaVersion)
        assertFalse(decoded.showKeyPressPopup)
        assertFalse(decoded.autoCorrectOnSpace)
        assertTrue(decoded.personalLearningEnabled)
        assertEquals("cursor_move", decoded.spacebarSwipeMode)
        assertEquals("شلونك", decoded.learnedWords.single().word)
        assertEquals("اريد", decoded.learnedCorrections.single().correctedWord)
    }
}

package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.data.preferences.KeyboardSoundProfile
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import com.abdulrahman.lahjakey.ime.audio.KeySoundRole
import com.abdulrahman.lahjakey.ime.audio.SoundSynthesizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundEngineAndPopupSettingsTest {

    @Test
    fun popupDefaultsOffAndSoundRespectsSilentByDefault() {
        val prefs = UserPreferences()
        assertFalse("showKeyPressPopup must default to OFF", prefs.showKeyPressPopup)
        assertEquals(KeyboardSoundProfile.SILENT, prefs.soundProfile)
        assertTrue(prefs.respectSilentRinger)
        assertTrue(prefs.soundVolume in 0.1f..1.0f)
    }

    @Test
    fun allSixNonSilentProfilesSynthesizeValidWavBuffersForAllRoles() {
        assertEquals(0, SoundSynthesizer.synthesizeWavBytes(KeyboardSoundProfile.SILENT, KeySoundRole.LETTER).size)

        val nonSilent = KeyboardSoundProfile.entries.filter { it != KeyboardSoundProfile.SILENT }
        assertEquals(6, nonSilent.size)

        for (profile in nonSilent) {
            for (role in KeySoundRole.entries) {
                val wav = SoundSynthesizer.synthesizeWavBytes(profile, role)
                assertTrue("Expected valid WAV bytes > 44 for $profile/$role", wav.size > 44)
                val riff = String(wav, 0, 4, Charsets.US_ASCII)
                val wave = String(wav, 8, 4, Charsets.US_ASCII)
                assertEquals("RIFF header missing for $profile/$role", "RIFF", riff)
                assertEquals("WAVE header missing for $profile/$role", "WAVE", wave)
            }
        }
    }
}

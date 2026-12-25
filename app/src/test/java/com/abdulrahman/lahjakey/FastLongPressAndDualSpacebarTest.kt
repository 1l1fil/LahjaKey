package com.abdulrahman.lahjakey

import com.abdulrahman.lahjakey.data.preferences.SpacebarSwipeMode
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import com.abdulrahman.lahjakey.ime.gesture.SpacebarEvent
import com.abdulrahman.lahjakey.ime.gesture.SpacebarGestureStateMachine
import com.abdulrahman.lahjakey.ime.layout.KeyboardLayouts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FastLongPressAndDualSpacebarTest {

    @Test
    fun alifMaqsuraPrimaryLongPressVariantIsYaHamzaAndDelayIs200ms() {
        val row3 = KeyboardLayouts.arabicRows[2]
        val maqsura = row3.first { it.output == "ى" }
        assertEquals("ئ", maqsura.longPressOptions.first())
        assertEquals("ئ", maqsura.secondaryHint)
        assertEquals(200, UserPreferences().longPressDelayMs)
    }

    @Test
    fun spacebarStateMachineSeparatesTapFastSwipeAndLongPressCursorScrub() {
        val sm = SpacebarGestureStateMachine(
            swipeThresholdPx = 28f,
            holdDriftLimitPx = 18f,
            cursorStepPx = 14f,
            longPressTimeoutMs = 260L
        )

        // 1. Quick tap -> CommitSpace
        assertEquals(SpacebarEvent.CommitSpace, sm.onRelease())

        // 2. Fast horizontal swipe (>= 28px before 260ms) -> single SwitchLanguage & None on release
        val sw1 = sm.onHorizontalDrag(dx = 32f, elapsedMs = 80L, setting = SpacebarSwipeMode.DUAL_SMART, isRtlTypingMode = true)
        assertTrue(sw1 is SpacebarEvent.SwitchLanguage)
        val sw2 = sm.onHorizontalDrag(dx = 40f, elapsedMs = 110L, setting = SpacebarSwipeMode.DUAL_SMART, isRtlTypingMode = true)
        assertEquals(SpacebarEvent.None, sw2)
        assertEquals(SpacebarEvent.None, sm.onRelease())

        // 3. Long-press (>= 260ms, < 18px drift) -> EnterCursorMode + ScrubCursor on drag, None on release
        assertEquals(SpacebarEvent.EnterCursorMode, sm.onLongPressTimeout(260L, SpacebarSwipeMode.DUAL_SMART))
        val scrub = sm.onHorizontalDrag(dx = 28f, elapsedMs = 340L, setting = SpacebarSwipeMode.DUAL_SMART, isRtlTypingMode = false)
        assertEquals(SpacebarEvent.ScrubCursor(2), scrub)
        assertEquals(SpacebarEvent.None, sm.onRelease())
    }
}

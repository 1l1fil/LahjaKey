package com.abdulrahman.lahjakey.ime.gesture

import com.abdulrahman.lahjakey.data.preferences.SpacebarSwipeMode
import kotlin.math.abs

enum class SpacebarGestureMode {
    IDLE,
    CURSOR_SCRUB,
    LANGUAGE_SWITCHED
}

sealed interface SpacebarEvent {
    data object None : SpacebarEvent
    data object CommitSpace : SpacebarEvent
    data class SwitchLanguage(val slideDirection: Int) : SpacebarEvent
    data object EnterCursorMode : SpacebarEvent
    data class ScrubCursor(val stepDelta: Int) : SpacebarEvent
}

/**
 * Pure-Kotlin state machine for the dual-function Spacebar:
 *   - Quick Tap (< 260ms, < 28dp)                     -> Commit " " (0ms delay on finger up)
 *   - Fast Horizontal Swipe (>= 28dp before 260ms)    -> Switch العربية <-> English ONCE per swipe
 *   - Long-Press (>= 260ms, < 18dp drift) + Drag      -> Smooth cursor scrubbing (14dp/step)
 */
class SpacebarGestureStateMachine(
    private val swipeThresholdPx: Float,
    private val holdDriftLimitPx: Float,
    private val cursorStepPx: Float,
    private val longPressTimeoutMs: Long = LONG_PRESS_CURSOR_MS
) {
    var mode: SpacebarGestureMode = SpacebarGestureMode.IDLE
        private set

    private var totalDx = 0f
    private var scrubAccum = 0f

    fun reset() {
        mode = SpacebarGestureMode.IDLE
        totalDx = 0f
        scrubAccum = 0f
    }

    fun onLongPressTimeout(elapsedMs: Long, setting: SpacebarSwipeMode): SpacebarEvent {
        if (mode != SpacebarGestureMode.IDLE) return SpacebarEvent.None
        if (setting == SpacebarSwipeMode.SWITCH_LANGUAGE_ONLY) return SpacebarEvent.None
        if (elapsedMs >= longPressTimeoutMs && abs(totalDx) < holdDriftLimitPx) {
            mode = SpacebarGestureMode.CURSOR_SCRUB
            scrubAccum = 0f
            return SpacebarEvent.EnterCursorMode
        }
        return SpacebarEvent.None
    }

    fun onHorizontalDrag(
        dx: Float,
        elapsedMs: Long,
        setting: SpacebarSwipeMode,
        isRtlTypingMode: Boolean
    ): SpacebarEvent {
        totalDx += dx
        return when (mode) {
            SpacebarGestureMode.LANGUAGE_SWITCHED -> SpacebarEvent.None

            SpacebarGestureMode.CURSOR_SCRUB -> {
                scrubAccum += dx
                if (abs(scrubAccum) >= cursorStepPx) {
                    val rawSteps = (scrubAccum / cursorStepPx).toInt()
                    scrubAccum -= rawSteps * cursorStepPx
                    val delta = if (isRtlTypingMode) -rawSteps else rawSteps
                    if (delta != 0) SpacebarEvent.ScrubCursor(delta) else SpacebarEvent.None
                } else {
                    SpacebarEvent.None
                }
            }

            SpacebarGestureMode.IDLE -> when (setting) {
                SpacebarSwipeMode.CURSOR_MOVE -> {
                    if (abs(totalDx) >= cursorStepPx) {
                        mode = SpacebarGestureMode.CURSOR_SCRUB
                        val rawSteps = (totalDx / cursorStepPx).toInt()
                        scrubAccum = totalDx - rawSteps * cursorStepPx
                        val delta = if (isRtlTypingMode) -rawSteps else rawSteps
                        if (delta != 0) SpacebarEvent.ScrubCursor(delta) else SpacebarEvent.EnterCursorMode
                    } else {
                        SpacebarEvent.None
                    }
                }
                SpacebarSwipeMode.DUAL_SMART, SpacebarSwipeMode.SWITCH_LANGUAGE_ONLY -> {
                    val allowSwipe = setting == SpacebarSwipeMode.SWITCH_LANGUAGE_ONLY || elapsedMs < longPressTimeoutMs
                    if (allowSwipe && abs(totalDx) >= swipeThresholdPx) {
                        mode = SpacebarGestureMode.LANGUAGE_SWITCHED
                        SpacebarEvent.SwitchLanguage(if (totalDx >= 0f) 1 else -1)
                    } else {
                        SpacebarEvent.None
                    }
                }
            }
        }
    }

    fun onRelease(): SpacebarEvent {
        val result = if (mode == SpacebarGestureMode.IDLE) {
            SpacebarEvent.CommitSpace
        } else {
            SpacebarEvent.None
        }
        reset()
        return result
    }

    companion object {
        const val LONG_PRESS_CURSOR_MS = 260L
        const val SWIPE_LANGUAGE_DP = 28f
        const val HOLD_DRIFT_DP = 18f
        const val CURSOR_STEP_DP = 14f
    }
}

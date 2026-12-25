package com.abdulrahman.lahjakey.ime.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.abdulrahman.lahjakey.data.preferences.SpacebarSwipeMode
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import com.abdulrahman.lahjakey.ime.gesture.SpacebarEvent
import com.abdulrahman.lahjakey.ime.gesture.SpacebarGestureStateMachine
import com.abdulrahman.lahjakey.ime.layout.KeySpec
import com.abdulrahman.lahjakey.ime.layout.KeyType
import com.abdulrahman.lahjakey.ime.layout.ShiftState
import com.abdulrahman.lahjakey.ime.layout.SmartEnterAction
import com.abdulrahman.lahjakey.ui.theme.IbmPlexSansArabic
import com.abdulrahman.lahjakey.ui.theme.KeyboardPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max

@Composable
fun KeyButton(
    spec: KeySpec,
    palette: KeyboardPalette,
    showBorders: Boolean,
    showKeyPressPopup: Boolean = false,
    spacebarSwipeMode: SpacebarSwipeMode = SpacebarSwipeMode.DUAL_SMART,
    longPressDelayMs: Int = UserPreferences.DEFAULT_LONG_PRESS_DELAY_MS,
    isLeftEdgeKey: Boolean = false,
    isRightEdgeKey: Boolean = false,
    shiftState: ShiftState,
    smartEnterAction: SmartEnterAction,
    isArabicAppUi: Boolean,
    isRtlTypingMode: Boolean,
    heightDp: Float,
    modifier: Modifier = Modifier,
    onKeyPress: (KeySpec) -> Unit,
    onCommitPopupText: (String) -> Unit,
    onSpaceScrub: (Int) -> Unit,
    onSpaceSwipeLanguage: () -> Unit = {},
    onBackspaceHoldStart: () -> Unit,
    onBackspaceHoldEnd: () -> Unit,
    onBackspaceWordDelete: () -> Unit,
    onEnterLongPressNewline: () -> Unit,
    onKeyTouchOffset: (String, Float, Float) -> Unit = { _, _, _ -> },
    onHapticTick: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val systemGestures = WindowInsets.systemGestures
    val minEdgeZonePx = remember(density) { with(density) { 20.dp.toPx() } }
    val edgeZoneLeftPx = max(minEdgeZonePx, systemGestures.getLeft(density, LayoutDirection.Ltr).toFloat())
    val edgeZoneRightPx = max(minEdgeZonePx, systemGestures.getRight(density, LayoutDirection.Ltr).toFloat())
    val edgeBackCancelPx = remember(density) { with(density) { 12.dp.toPx() } }
    val wordDeleteSwipePx = remember(density) { with(density) { 54.dp.toPx() } }
    val variantStepPx = remember(density) { with(density) { 34.dp.toPx() } }
    val spaceMachine = remember(density, spec.id) {
        SpacebarGestureStateMachine(
            swipeThresholdPx = with(density) { SpacebarGestureStateMachine.SWIPE_LANGUAGE_DP.dp.toPx() },
            holdDriftLimitPx = with(density) { SpacebarGestureStateMachine.HOLD_DRIFT_DP.dp.toPx() },
            cursorStepPx = with(density) { SpacebarGestureStateMachine.CURSOR_STEP_DP.dp.toPx() },
            longPressTimeoutMs = SpacebarGestureStateMachine.LONG_PRESS_CURSOR_MS
        )
    }

    var keyWidthPx by remember(spec.id) { mutableIntStateOf(0) }
    var keyHeightPx by remember(spec.id) { mutableIntStateOf(0) }
    var isPressed by remember(spec.id) { mutableStateOf(false) }
    var showVariants by remember(spec.id) { mutableStateOf(false) }
    var selectedVariantIndex by remember(spec.id) { mutableIntStateOf(0) }
    var showEnterMenu by remember(spec.id) { mutableStateOf(false) }
    var spaceCursorScrubbing by remember(spec.id) { mutableStateOf(false) }
    var spaceSlideDir by remember(spec.id) { mutableIntStateOf(1) }

    val currentOnKeyPress by rememberUpdatedState(onKeyPress)
    val currentOnCommitPopup by rememberUpdatedState(onCommitPopupText)
    val currentOnSpaceScrub by rememberUpdatedState(onSpaceScrub)
    val currentOnSpaceSwipeLang by rememberUpdatedState(onSpaceSwipeLanguage)
    val currentSpaceSwipeMode by rememberUpdatedState(spacebarSwipeMode)
    val currentLongPressDelayMs by rememberUpdatedState(longPressDelayMs)
    val currentOnBsStart by rememberUpdatedState(onBackspaceHoldStart)
    val currentOnBsEnd by rememberUpdatedState(onBackspaceHoldEnd)
    val currentOnWordDelete by rememberUpdatedState(onBackspaceWordDelete)
    val currentOnEnterNewline by rememberUpdatedState(onEnterLongPressNewline)
    val currentIsRtl by rememberUpdatedState(isRtlTypingMode)
    val currentOnTouchOffset by rememberUpdatedState(onKeyTouchOffset)
    val currentOnHapticTick by rememberUpdatedState(onHapticTick)
    val currentLeftEdge by rememberUpdatedState(isLeftEdgeKey)
    val currentRightEdge by rememberUpdatedState(isRightEdgeKey)

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 55),
        label = "key_scale"
    )

    val isSpecial = spec.type != KeyType.CHAR && spec.type != KeyType.SPACE && spec.type != KeyType.EMOJI_TOGGLE
    val isEnter = spec.type == KeyType.ENTER
    val isShiftActive = spec.type == KeyType.SHIFT && shiftState != ShiftState.OFF
    val isBorderless = spec.isBorderlessIcon

    val keyBg: Color = when {
        isBorderless && isPressed -> palette.keyPressed.copy(alpha = 0.45f)
        isBorderless -> Color.Transparent
        isEnter -> palette.accent
        isShiftActive -> palette.accentSoft
        spec.type == KeyType.SPACE && spaceCursorScrubbing -> palette.accentSoft
        isPressed -> palette.keyPressed
        spec.isCapsule -> palette.specialKeySurface
        isSpecial -> palette.specialKeySurface
        else -> palette.keySurface
    }
    val textColor: Color = when {
        isEnter -> palette.onAccent
        isShiftActive || (spec.type == KeyType.SPACE && spaceCursorScrubbing) -> palette.accent
        else -> palette.keyText
    }
    val displayLabel = when {
        spec.type == KeyType.SHIFT -> if (shiftState == ShiftState.CAPS_LOCK) "⇪" else "⇧"
        spec.type == KeyType.SPACE && spaceCursorScrubbing ->
            if (isArabicAppUi) "◄ تحريك المؤشر ►" else "◄ Move Cursor ►"
        else -> spec.label
    }

    val keyShape = remember(spec.isCapsule) {
        if (spec.isCapsule) CircleShape else RoundedCornerShape(9.dp)
    }
    val popupShape = remember { RoundedCornerShape(12.dp) }

    val gestureModifier = Modifier.pointerInput(spec.id, spec.longPressOptions, spec.type) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val downTimeMs = System.currentTimeMillis()
            val downX = down.position.x
            val downY = down.position.y
            val inLeftEdge = currentLeftEdge && downX <= edgeZoneLeftPx
            val inRightEdge = currentRightEdge && keyWidthPx > 0 && (keyWidthPx - downX) <= edgeZoneRightPx
            val inEdgeZone = inLeftEdge || inRightEdge

            isPressed = true
            var consumedAsLongOrSwipe = false
            var canceledByEdgeGesture = false
            var accumX = 0f
            var lastX = downX

            if (spec.type == KeyType.SPACE) {
                spaceMachine.reset()
                spaceCursorScrubbing = false
            }

            val canLongPress = spec.longPressOptions.isNotEmpty() ||
                spec.type == KeyType.ENTER ||
                spec.type == KeyType.BACKSPACE ||
                spec.type == KeyType.SPACE
            val longPressJob = if (canLongPress) {
                scope.launch {
                    delay(
                        when (spec.type) {
                            KeyType.BACKSPACE -> 260L
                            KeyType.SPACE -> SpacebarGestureStateMachine.LONG_PRESS_CURSOR_MS
                            KeyType.ENTER -> 320L
                            else -> currentLongPressDelayMs.toLong().coerceIn(150L, 400L)
                        }
                    )
                    if (canceledByEdgeGesture) return@launch
                    when {
                        spec.type == KeyType.BACKSPACE -> {
                            consumedAsLongOrSwipe = true
                            currentOnBsStart()
                        }
                        spec.type == KeyType.ENTER -> {
                            consumedAsLongOrSwipe = true
                            currentOnHapticTick()
                            showEnterMenu = true
                        }
                        spec.type == KeyType.SPACE -> {
                            val event = spaceMachine.onLongPressTimeout(
                                elapsedMs = SpacebarGestureStateMachine.LONG_PRESS_CURSOR_MS,
                                setting = currentSpaceSwipeMode
                            )
                            if (event is SpacebarEvent.EnterCursorMode) {
                                consumedAsLongOrSwipe = true
                                spaceCursorScrubbing = true
                                currentOnHapticTick()
                            }
                        }
                        spec.longPressOptions.isNotEmpty() -> {
                            consumedAsLongOrSwipe = true
                            selectedVariantIndex = 0
                            currentOnHapticTick()
                            showVariants = true
                        }
                    }
                }
            } else null

            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        if (!canceledByEdgeGesture) change.consume()
                        break
                    }
                    val dx = change.position.x - lastX
                    lastX = change.position.x
                    accumX += dx

                    // Do NOT swallow Android system side-edge Back gestures from outer columns
                    if (inEdgeZone && !consumedAsLongOrSwipe && !showVariants) {
                        val inwardSwipe = (inLeftEdge && accumX > edgeBackCancelPx) ||
                            (inRightEdge && accumX < -edgeBackCancelPx)
                        if (inwardSwipe) {
                            longPressJob?.cancel()
                            canceledByEdgeGesture = true
                            isPressed = false
                            break
                        }
                    }

                    when {
                        spec.type == KeyType.SPACE -> {
                            val elapsedMs = System.currentTimeMillis() - downTimeMs
                            when (
                                val spEvent = spaceMachine.onHorizontalDrag(
                                    dx = dx,
                                    elapsedMs = elapsedMs,
                                    setting = currentSpaceSwipeMode,
                                    isRtlTypingMode = currentIsRtl
                                )
                            ) {
                                is SpacebarEvent.SwitchLanguage -> {
                                    longPressJob?.cancel()
                                    consumedAsLongOrSwipe = true
                                    spaceSlideDir = spEvent.slideDirection
                                    currentOnHapticTick()
                                    currentOnSpaceSwipeLang()
                                }
                                SpacebarEvent.EnterCursorMode -> {
                                    longPressJob?.cancel()
                                    consumedAsLongOrSwipe = true
                                    spaceCursorScrubbing = true
                                    currentOnHapticTick()
                                }
                                is SpacebarEvent.ScrubCursor -> {
                                    longPressJob?.cancel()
                                    consumedAsLongOrSwipe = true
                                    spaceCursorScrubbing = true
                                    currentOnSpaceScrub(spEvent.stepDelta)
                                }
                                else -> Unit
                            }
                        }
                        spec.type == KeyType.BACKSPACE -> {
                            if (accumX < -wordDeleteSwipePx && !consumedAsLongOrSwipe) {
                                longPressJob?.cancel()
                                consumedAsLongOrSwipe = true
                                currentOnWordDelete()
                            }
                        }
                        showVariants && spec.longPressOptions.isNotEmpty() -> {
                            val offsetSteps = (accumX / variantStepPx).toInt()
                            selectedVariantIndex = offsetSteps.coerceIn(0, spec.longPressOptions.lastIndex)
                        }
                    }
                }
            } finally {
                longPressJob?.cancel()
                if (spec.type == KeyType.BACKSPACE) {
                    currentOnBsEnd()
                }
                val spaceReleaseEvent = if (spec.type == KeyType.SPACE) spaceMachine.onRelease() else null
                spaceCursorScrubbing = false
                if (!canceledByEdgeGesture) {
                    when {
                        showVariants && spec.longPressOptions.isNotEmpty() -> {
                            val chosen = spec.longPressOptions.getOrNull(selectedVariantIndex)
                            showVariants = false
                            if (!chosen.isNullOrEmpty()) {
                                currentOnCommitPopup(chosen)
                            }
                        }
                        spec.type == KeyType.SPACE -> {
                            if (spaceReleaseEvent is SpacebarEvent.CommitSpace && !consumedAsLongOrSwipe) {
                                currentOnKeyPress(spec)
                            }
                        }
                        !consumedAsLongOrSwipe && !showEnterMenu -> {
                            if (spec.type == KeyType.CHAR && keyWidthPx > 0 && keyHeightPx > 0) {
                                val normDx = ((downX - keyWidthPx / 2f) / keyWidthPx).coerceIn(-0.5f, 0.5f)
                                val normDy = ((downY - keyHeightPx / 2f) / keyHeightPx).coerceIn(-0.5f, 0.5f)
                                currentOnTouchOffset(spec.output, normDx, normDy)
                            }
                            currentOnKeyPress(spec)
                        }
                    }
                } else {
                    showVariants = false
                }
                isPressed = false
            }
        }
    }

    Box(
        modifier = modifier
            .height(heightDp.dp)
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .onSizeChanged {
                keyWidthPx = it.width
                keyHeightPx = it.height
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(keyBg, keyShape)
            .then(
                if (showBorders && !isEnter && !isBorderless) {
                    Modifier.border(0.6.dp, palette.keyBorder, keyShape)
                } else {
                    Modifier
                }
            )
            .then(gestureModifier),
        contentAlignment = Alignment.Center
    ) {
        // Crisp top-right digit hint (1..0) or subtle dot hint on period key
        if (spec.secondaryHint != null && spec.type == KeyType.CHAR) {
            if (spec.secondaryHint == "·") {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                        .size(4.dp)
                        .background(palette.keyHintText.copy(alpha = 0.85f), CircleShape)
                )
            } else {
                Text(
                    text = spec.secondaryHint,
                    color = palette.keyHintText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = IbmPlexSansArabic,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 3.5.dp)
                )
            }
        }

        when (spec.type) {
            KeyType.BACKSPACE -> {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = "Backspace",
                    tint = palette.keyText,
                    modifier = Modifier.size(24.dp)
                )
            }

            KeyType.EMOJI_TOGGLE -> {
                Icon(
                    imageVector = Icons.Outlined.SentimentSatisfied,
                    contentDescription = "Emoji",
                    tint = palette.keyText,
                    modifier = Modifier.size(23.dp)
                )
            }

            KeyType.ENTER -> {
                val enterIcon = when (smartEnterAction) {
                    SmartEnterAction.SEARCH -> Icons.Rounded.Search
                    SmartEnterAction.SEND -> Icons.AutoMirrored.Rounded.Send
                    SmartEnterAction.DONE -> Icons.Rounded.Check
                    SmartEnterAction.NEXT, SmartEnterAction.GO -> Icons.AutoMirrored.Rounded.ArrowForward
                    SmartEnterAction.NEWLINE -> Icons.AutoMirrored.Rounded.KeyboardReturn
                }
                Icon(
                    imageVector = enterIcon,
                    contentDescription = smartEnterAction.name,
                    tint = palette.onAccent,
                    modifier = Modifier.size(25.dp)
                )
            }

            KeyType.SPACE -> {
                AnimatedContent(
                    targetState = displayLabel,
                    transitionSpec = {
                        val dir = if (spaceSlideDir >= 0) 1 else -1
                        (slideInHorizontally(tween(130)) { width -> dir * (width / 2) } + fadeIn(tween(110))) togetherWith
                            (slideOutHorizontally(tween(130)) { width -> -dir * (width / 2) } + fadeOut(tween(90)))
                    },
                    label = "space_lang_slide"
                ) { animatedLabel ->
                    Text(
                        text = animatedLabel,
                        color = textColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = IbmPlexSansArabic,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp)
                    )
                }
            }

            else -> {
                val baseFontSp = (heightDp * 0.39f).coerceIn(20f, 26f)
                val labelFontSize = when {
                    spec.isCapsule -> 14.5.sp
                    isSpecial && displayLabel.length >= 3 -> 11.5.sp
                    isSpecial -> 18.sp
                    spec.label == "." || spec.label == "،" -> (baseFontSp + 2f).sp
                    spec.label.length >= 2 -> 16.sp
                    else -> baseFontSp.sp
                }

                Text(
                    text = displayLabel,
                    color = textColor,
                    fontSize = labelFontSize,
                    fontWeight = if (spec.isCapsule || isShiftActive) FontWeight.Medium else FontWeight.Normal,
                    fontFamily = IbmPlexSansArabic,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp)
                )
            }
        }

        // Tactile floating key preview bubble (toggleable; long-press popups always work)
        if (showKeyPressPopup && isPressed && !showVariants && spec.type == KeyType.CHAR) {
            val bubbleOffsetY = with(density) { (-(heightDp + 10f)).dp.roundToPx() }
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, bubbleOffsetY),
                properties = PopupProperties(focusable = false)
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(min = 46.dp)
                        .height(48.dp)
                        .shadow(8.dp, popupShape)
                        .background(palette.popupSurface, popupShape)
                        .border(1.dp, palette.accent.copy(alpha = 0.65f), popupShape)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = spec.label,
                        color = palette.keyText,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = IbmPlexSansArabic
                    )
                }
            }
        }

        // Long-press variant picker (digits / hamza / regional letters / punctuation)
        if (showVariants && spec.longPressOptions.isNotEmpty()) {
            val popupOffsetY = with(density) { (-(heightDp + 12f)).dp.roundToPx() }
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, popupOffsetY),
                properties = PopupProperties(focusable = false)
            ) {
                Row(
                    modifier = Modifier
                        .shadow(10.dp, popupShape)
                        .background(palette.popupSurface, popupShape)
                        .border(1.dp, palette.keyBorder, popupShape)
                        .padding(horizontal = 5.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    spec.longPressOptions.forEachIndexed { idx, option ->
                        val selected = idx == selectedVariantIndex
                        Box(
                            modifier = Modifier
                                .widthIn(min = 34.dp)
                                .height(40.dp)
                                .background(
                                    if (selected) palette.accent else Color.Transparent,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option,
                                color = if (selected) palette.onAccent else palette.keyText,
                                fontSize = 19.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                fontFamily = IbmPlexSansArabic
                            )
                        }
                    }
                }
            }
        }

        // Long-press Enter smart action menu
        if (showEnterMenu) {
            val popupOffsetY = with(density) { (-(heightDp + 12f)).dp.roundToPx() }
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, popupOffsetY),
                onDismissRequest = { showEnterMenu = false },
                properties = PopupProperties(focusable = false)
            ) {
                Row(
                    modifier = Modifier
                        .shadow(10.dp, popupShape)
                        .background(palette.popupSurface, popupShape)
                        .border(1.dp, palette.keyBorder, popupShape)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(palette.keySurface, RoundedCornerShape(8.dp))
                            .clickable {
                                showEnterMenu = false
                                currentOnEnterNewline()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (isArabicAppUi) "سطر جديد ↵" else "New line ↵",
                            color = palette.keyText,
                            fontSize = 12.sp,
                            fontFamily = IbmPlexSansArabic
                        )
                    }
                    if (smartEnterAction != SmartEnterAction.NEWLINE) {
                        Box(
                            modifier = Modifier
                                .background(palette.accent, RoundedCornerShape(8.dp))
                                .clickable {
                                    showEnterMenu = false
                                    currentOnKeyPress(spec)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isArabicAppUi) smartEnterAction.labelAr else smartEnterAction.labelEn,
                                color = palette.onAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = IbmPlexSansArabic
                            )
                        }
                    }
                }
            }
        }
    }
}

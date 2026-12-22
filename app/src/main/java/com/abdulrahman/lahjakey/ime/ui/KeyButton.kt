package com.abdulrahman.lahjakey.ime.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.abdulrahman.lahjakey.ime.layout.KeySpec
import com.abdulrahman.lahjakey.ime.layout.KeyType
import com.abdulrahman.lahjakey.ime.layout.ShiftState
import com.abdulrahman.lahjakey.ime.layout.SmartEnterAction
import com.abdulrahman.lahjakey.ui.theme.IbmPlexSansArabic
import com.abdulrahman.lahjakey.ui.theme.KeyboardPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun KeyButton(
    spec: KeySpec,
    palette: KeyboardPalette,
    showBorders: Boolean,
    shiftState: ShiftState,
    smartEnterAction: SmartEnterAction,
    isArabicAppUi: Boolean,
    isRtlTypingMode: Boolean,
    heightDp: Float,
    modifier: Modifier = Modifier,
    onKeyPress: (KeySpec) -> Unit,
    onCommitPopupText: (String) -> Unit,
    onSpaceScrub: (Int) -> Unit,
    onBackspaceHoldStart: () -> Unit,
    onBackspaceHoldEnd: () -> Unit,
    onBackspaceWordDelete: () -> Unit,
    onEnterLongPressNewline: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val scrubStepPx = remember(density) { with(density) { 18.dp.toPx() } }
    val wordDeleteSwipePx = remember(density) { with(density) { 54.dp.toPx() } }
    val variantStepPx = remember(density) { with(density) { 34.dp.toPx() } }

    var isPressed by remember(spec.id) { mutableStateOf(false) }
    var showVariants by remember(spec.id) { mutableStateOf(false) }
    var selectedVariantIndex by remember(spec.id) { mutableIntStateOf(0) }
    var showEnterMenu by remember(spec.id) { mutableStateOf(false) }

    val currentOnKeyPress by rememberUpdatedState(onKeyPress)
    val currentOnCommitPopup by rememberUpdatedState(onCommitPopupText)
    val currentOnSpaceScrub by rememberUpdatedState(onSpaceScrub)
    val currentOnBsStart by rememberUpdatedState(onBackspaceHoldStart)
    val currentOnBsEnd by rememberUpdatedState(onBackspaceHoldEnd)
    val currentOnWordDelete by rememberUpdatedState(onBackspaceWordDelete)
    val currentOnEnterNewline by rememberUpdatedState(onEnterLongPressNewline)
    val currentIsRtl by rememberUpdatedState(isRtlTypingMode)

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 55),
        label = "key_scale"
    )

    val isSpecial = spec.type != KeyType.CHAR && spec.type != KeyType.SPACE
    val isEnter = spec.type == KeyType.ENTER
    val isShiftActive = spec.type == KeyType.SHIFT && shiftState != ShiftState.OFF

    val keyBg: Color = when {
        isEnter -> palette.accent
        isShiftActive -> palette.accentSoft
        isPressed -> palette.keyPressed
        isSpecial -> palette.specialKeySurface
        else -> palette.keySurface
    }
    val textColor: Color = when {
        isEnter -> palette.onAccent
        isShiftActive -> palette.accent
        else -> palette.keyText
    }
    val displayLabel = when (spec.type) {
        KeyType.ENTER -> if (isArabicAppUi) smartEnterAction.labelAr else smartEnterAction.labelEn
        KeyType.SHIFT -> if (shiftState == ShiftState.CAPS_LOCK) "⇪" else "⇧"
        else -> spec.label
    }

    val keyShape = remember { RoundedCornerShape(9.dp) }
    val popupShape = remember { RoundedCornerShape(10.dp) }

    val gestureModifier = Modifier.pointerInput(spec.id, spec.longPressOptions, spec.type) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            isPressed = true
            var consumedAsLongOrSwipe = false
            var accumX = 0f
            var lastX = down.position.x
            var scrubAccumulator = 0f
            var longPressJob = if (spec.longPressOptions.isNotEmpty() || spec.type == KeyType.ENTER || spec.type == KeyType.BACKSPACE) {
                scope.launch {
                    delay(if (spec.type == KeyType.BACKSPACE) 260L else 330L)
                    when {
                        spec.type == KeyType.BACKSPACE -> {
                            consumedAsLongOrSwipe = true
                            currentOnBsStart()
                        }
                        spec.type == KeyType.ENTER -> {
                            consumedAsLongOrSwipe = true
                            showEnterMenu = true
                        }
                        spec.longPressOptions.isNotEmpty() -> {
                            consumedAsLongOrSwipe = true
                            selectedVariantIndex = 0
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
                        change.consume()
                        break
                    }
                    val dx = change.position.x - lastX
                    lastX = change.position.x
                    accumX += dx

                    when {
                        spec.type == KeyType.SPACE -> {
                            scrubAccumulator += dx
                            if (abs(scrubAccumulator) >= scrubStepPx) {
                                val rawSteps = (scrubAccumulator / scrubStepPx).toInt()
                                scrubAccumulator -= rawSteps * scrubStepPx
                                val delta = if (currentIsRtl) -rawSteps else rawSteps
                                if (delta != 0) {
                                    consumedAsLongOrSwipe = true
                                    currentOnSpaceScrub(delta)
                                }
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
                when {
                    showVariants && spec.longPressOptions.isNotEmpty() -> {
                        val chosen = spec.longPressOptions.getOrNull(selectedVariantIndex)
                        showVariants = false
                        if (!chosen.isNullOrEmpty()) {
                            currentOnCommitPopup(chosen)
                        }
                    }
                    !consumedAsLongOrSwipe && !showEnterMenu -> {
                        currentOnKeyPress(spec)
                    }
                }
                isPressed = false
            }
        }
    }

    Box(
        modifier = modifier
            .height(heightDp.dp)
            .padding(horizontal = 2.dp, vertical = 3.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(keyBg, keyShape)
            .then(
                if (showBorders && !isEnter) {
                    Modifier.border(0.6.dp, palette.keyBorder, keyShape)
                } else {
                    Modifier
                }
            )
            .then(gestureModifier),
        contentAlignment = Alignment.Center
    ) {
        if (spec.secondaryHint != null && spec.type == KeyType.CHAR) {
            Text(
                text = spec.secondaryHint,
                color = palette.keyHintText.copy(alpha = 0.72f),
                fontSize = 8.5.sp,
                fontFamily = IbmPlexSansArabic,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 4.dp)
            )
        }

        val labelFontSize = when {
            spec.type == KeyType.SPACE -> 12.sp
            spec.type == KeyType.ENTER -> 11.5.sp
            isSpecial && displayLabel.length >= 3 -> 11.sp
            isSpecial -> 17.sp
            spec.label.length >= 2 -> 14.sp
            else -> 19.sp
        }

        Text(
            text = displayLabel,
            color = textColor,
            fontSize = labelFontSize,
            fontWeight = if (isEnter || isShiftActive) FontWeight.Bold else FontWeight.Medium,
            fontFamily = IbmPlexSansArabic,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
        )

        // Tactile floating key preview bubble
        if (isPressed && !showVariants && spec.type == KeyType.CHAR) {
            val bubbleOffsetY = with(density) { (-(heightDp + 10f)).dp.roundToPx() }
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, bubbleOffsetY),
                properties = PopupProperties(focusable = false)
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(min = 42.dp)
                        .height(44.dp)
                        .shadow(6.dp, popupShape)
                        .background(palette.popupSurface, popupShape)
                        .border(1.dp, palette.accent.copy(alpha = 0.65f), popupShape)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = spec.label,
                        color = palette.keyText,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = IbmPlexSansArabic
                    )
                }
            }
        }

        // Long-press variant picker (hamza / Iraqi extended letters / punctuation)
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
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    spec.longPressOptions.forEachIndexed { idx, option ->
                        val selected = idx == selectedVariantIndex
                        Box(
                            modifier = Modifier
                                .widthIn(min = 34.dp)
                                .height(38.dp)
                                .background(
                                    if (selected) palette.accent else Color.Transparent,
                                    RoundedCornerShape(7.dp)
                                )
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option,
                                color = if (selected) palette.onAccent else palette.keyText,
                                fontSize = 18.sp,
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
                            .background(palette.keySurface, RoundedCornerShape(7.dp))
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
                                .background(palette.accent, RoundedCornerShape(7.dp))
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

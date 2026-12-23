package com.abdulrahman.lahjakey.ime.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.abdulrahman.lahjakey.data.preferences.SpacebarSwipeMode
import com.abdulrahman.lahjakey.ime.layout.KeySpec
import com.abdulrahman.lahjakey.ime.layout.KeyboardLayouts
import com.abdulrahman.lahjakey.ime.layout.KeyboardMode
import com.abdulrahman.lahjakey.ime.layout.ShiftState
import com.abdulrahman.lahjakey.ime.layout.SmartEnterAction
import com.abdulrahman.lahjakey.ui.theme.KeyboardPalette

@Composable
fun KeyboardGrid(
    mode: KeyboardMode,
    shiftState: ShiftState,
    showNumbersRow: Boolean,
    showKeyBorders: Boolean,
    showKeyPressPopup: Boolean = true,
    spacebarSwipeMode: SpacebarSwipeMode = SpacebarSwipeMode.SWITCH_LANGUAGE,
    smartEnterAction: SmartEnterAction,
    rowHeightDp: Int,
    isSplitTablet: Boolean,
    isArabicAppUi: Boolean,
    palette: KeyboardPalette,
    onKeyPress: (KeySpec) -> Unit,
    onCommitPopupText: (String) -> Unit,
    onSpaceScrub: (Int) -> Unit,
    onSpaceSwipeLanguage: () -> Unit = {},
    onBackspaceHoldStart: () -> Unit,
    onBackspaceHoldEnd: () -> Unit,
    onBackspaceWordDelete: () -> Unit,
    onEnterLongPressNewline: () -> Unit,
    onSwitchLanguageDirect: (KeyboardMode) -> Unit,
    onSwitchSystemIme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = remember(mode, shiftState, showNumbersRow) {
        KeyboardLayouts.rowsFor(mode, shiftState, showNumbersRow)
    }
    val mainRowHeight = rowHeightDp.toFloat()
    val numbersRowHeight = (rowHeightDp * 0.72f).coerceIn(38f, 52f)
    val isRtlTypingMode = mode == KeyboardMode.ARABIC || mode == KeyboardMode.ARABIC_ALT

    // CRITICAL RTL MIRRORING GUARD: Physical key coordinates are strictly LEFT -> RIGHT.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 3.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            rows.forEachIndexed { rowIndex, row ->
                val isNumbersRow = showNumbersRow &&
                    (mode == KeyboardMode.ARABIC || mode == KeyboardMode.ENGLISH) &&
                    rowIndex == 0
                val rowHeight = if (isNumbersRow) numbersRowHeight else mainRowHeight

                if (isSplitTablet && rowIndex < rows.lastIndex) {
                    val (leftHalf, rightHalf) = remember(row) { KeyboardLayouts.splitRow(row) }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.weight(1f)) {
                            leftHalf.forEach { spec ->
                                KeyButton(
                                    spec = spec,
                                    palette = palette,
                                    showBorders = showKeyBorders,
                                    showKeyPressPopup = showKeyPressPopup,
                                    spacebarSwipeMode = spacebarSwipeMode,
                                    shiftState = shiftState,
                                    smartEnterAction = smartEnterAction,
                                    isArabicAppUi = isArabicAppUi,
                                    isRtlTypingMode = isRtlTypingMode,
                                    heightDp = rowHeight,
                                    modifier = Modifier.weight(spec.weight),
                                    onKeyPress = onKeyPress,
                                    onCommitPopupText = onCommitPopupText,
                                    onSpaceScrub = onSpaceScrub,
                                    onSpaceSwipeLanguage = onSpaceSwipeLanguage,
                                    onBackspaceHoldStart = onBackspaceHoldStart,
                                    onBackspaceHoldEnd = onBackspaceHoldEnd,
                                    onBackspaceWordDelete = onBackspaceWordDelete,
                                    onEnterLongPressNewline = onEnterLongPressNewline,
                                    onSwitchLanguageDirect = onSwitchLanguageDirect,
                                    onSwitchSystemIme = onSwitchSystemIme
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(64.dp))
                        Row(modifier = Modifier.weight(1f)) {
                            rightHalf.forEach { spec ->
                                KeyButton(
                                    spec = spec,
                                    palette = palette,
                                    showBorders = showKeyBorders,
                                    showKeyPressPopup = showKeyPressPopup,
                                    spacebarSwipeMode = spacebarSwipeMode,
                                    shiftState = shiftState,
                                    smartEnterAction = smartEnterAction,
                                    isArabicAppUi = isArabicAppUi,
                                    isRtlTypingMode = isRtlTypingMode,
                                    heightDp = rowHeight,
                                    modifier = Modifier.weight(spec.weight),
                                    onKeyPress = onKeyPress,
                                    onCommitPopupText = onCommitPopupText,
                                    onSpaceScrub = onSpaceScrub,
                                    onSpaceSwipeLanguage = onSpaceSwipeLanguage,
                                    onBackspaceHoldStart = onBackspaceHoldStart,
                                    onBackspaceHoldEnd = onBackspaceHoldEnd,
                                    onBackspaceWordDelete = onBackspaceWordDelete,
                                    onEnterLongPressNewline = onEnterLongPressNewline,
                                    onSwitchLanguageDirect = onSwitchLanguageDirect,
                                    onSwitchSystemIme = onSwitchSystemIme
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (mode == KeyboardMode.ENGLISH &&
                                    ((showNumbersRow && rowIndex == 2) || (!showNumbersRow && rowIndex == 1))
                                ) 14.dp else 0.dp
                            )
                    ) {
                        row.forEach { spec ->
                            KeyButton(
                                spec = spec,
                                palette = palette,
                                showBorders = showKeyBorders,
                                showKeyPressPopup = showKeyPressPopup,
                                spacebarSwipeMode = spacebarSwipeMode,
                                shiftState = shiftState,
                                smartEnterAction = smartEnterAction,
                                isArabicAppUi = isArabicAppUi,
                                isRtlTypingMode = isRtlTypingMode,
                                heightDp = rowHeight,
                                modifier = Modifier.weight(spec.weight),
                                onKeyPress = onKeyPress,
                                onCommitPopupText = onCommitPopupText,
                                onSpaceScrub = onSpaceScrub,
                                onSpaceSwipeLanguage = onSpaceSwipeLanguage,
                                onBackspaceHoldStart = onBackspaceHoldStart,
                                onBackspaceHoldEnd = onBackspaceHoldEnd,
                                onBackspaceWordDelete = onBackspaceWordDelete,
                                onEnterLongPressNewline = onEnterLongPressNewline,
                                onSwitchLanguageDirect = onSwitchLanguageDirect,
                                onSwitchSystemIme = onSwitchSystemIme
                            )
                        }
                    }
                }
            }
        }
    }
}

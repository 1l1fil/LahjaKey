package com.abdulrahman.lahjakey.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.abdulrahman.lahjakey.data.preferences.AppLanguage
import com.abdulrahman.lahjakey.data.preferences.OneHandedMode
import com.abdulrahman.lahjakey.ime.ImeController
import com.abdulrahman.lahjakey.ime.KeyboardOverlayPanel
import com.abdulrahman.lahjakey.ui.theme.rememberKeyboardPalette

@Composable
fun KeyboardRoot(controller: ImeController) {
    val state by controller.uiState.collectAsState()
    val prefs by controller.preferencesFlow.collectAsState()
    val palette = rememberKeyboardPalette(prefs.themeId, prefs.useDynamicColor)
    val isArabicUi = prefs.appLanguage == AppLanguage.ARABIC
    val config = LocalConfiguration.current
    val isTabletWidth = config.screenWidthDp >= 600
    val isSplitTablet = isTabletWidth && prefs.tabletSplitKeyboard && prefs.oneHandedMode == OneHandedMode.OFF
    val panelHeightDp = ((if (prefs.showNumbersRow) 232 else 194) * prefs.keyboardHeightScale).toInt()

    val direction = if (isArabicUi) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.background)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = prefs.bottomSafeSpacingDp.dp)
        ) {
            AiToolbarStrip(
                state = state,
                prefs = prefs,
                isArabicUi = isArabicUi,
                palette = palette,
                onToggleOverlay = controller::toggleOverlay,
                onSelectDialect = { controller.selectDialect(it, convertImmediately = true) },
                onTriggerAction = { controller.triggerAiAction(it) },
                onTriggerQuickReplies = controller::triggerQuickRepliesFromClipboard,
                onToggleDiacritics = controller::toggleAutoDiacritics,
                onUndoAi = controller::undoLastAiConversion,
                onCancelAi = controller::cancelAiJob,
                onAcceptPreview = controller::acceptPreview,
                onRegeneratePreview = controller::regeneratePreview,
                onRevertPreview = controller::revertPreview,
                onInsertQuickReply = { reply ->
                    controller.commitTextDirect(reply)
                    controller.clearQuickReplies()
                },
                onClearQuickReplies = controller::clearQuickReplies,
                onApplyShortcutSuggestion = controller::applyShortcutSuggestion,
                onUndoWordDelete = controller::undoWordDelete,
                onDismissStatus = controller::dismissStatusBanner,
                onVoiceInput = controller::triggerVoiceInput,
                onCycleOneHanded = controller::cycleOneHandedMode,
                onOpenSettings = controller::openSettings
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.divider)
            )

            val mainKeyboardContent: @Composable (Modifier) -> Unit = { contentModifier ->
                when (state.overlayPanel) {
                    KeyboardOverlayPanel.EMOJI -> EmojiPickerPanel(
                        recentEmojis = prefs.recentEmojis,
                        searchQuery = state.emojiSearchQuery,
                        isArabicUi = isArabicUi,
                        palette = palette,
                        heightDp = panelHeightDp,
                        onSearchChange = controller::updateEmojiSearch,
                        onSelectEmoji = controller::onEmojiSelected,
                        onClose = controller::closeOverlay
                    )
                    KeyboardOverlayPanel.CLIPBOARD -> ClipboardPanel(
                        items = state.clipboardItems,
                        isArabicUi = isArabicUi,
                        palette = palette,
                        heightDp = panelHeightDp,
                        onPaste = {
                            controller.commitTextDirect(it)
                            controller.closeOverlay()
                        },
                        onTogglePin = controller::toggleClipboardPin,
                        onDelete = controller::deleteClipboardItem,
                        onClearUnpinned = controller::clearUnpinnedClipboard,
                        onClose = controller::closeOverlay
                    )
                    KeyboardOverlayPanel.SHORTCUTS -> ShortcutsPanel(
                        shortcuts = state.shortcuts,
                        isArabicUi = isArabicUi,
                        palette = palette,
                        heightDp = panelHeightDp,
                        onInsert = controller::insertShortcut,
                        onClose = controller::closeOverlay
                    )
                    KeyboardOverlayPanel.DIALECT_PICKER -> DialectPickerPanel(
                        selectedDialectId = prefs.selectedDialectId,
                        isArabicUi = isArabicUi,
                        palette = palette,
                        heightDp = panelHeightDp,
                        onSelect = { controller.selectDialect(it, convertImmediately = true) },
                        onClose = controller::closeOverlay
                    )
                    KeyboardOverlayPanel.TONE_PICKER -> TonePickerPanel(
                        selectedToneId = prefs.selectedToneId,
                        isArabicUi = isArabicUi,
                        palette = palette,
                        heightDp = panelHeightDp,
                        onSelect = controller::selectTone,
                        onClose = controller::closeOverlay
                    )
                    KeyboardOverlayPanel.NONE -> KeyboardGrid(
                        mode = state.mode,
                        shiftState = state.shiftState,
                        showNumbersRow = prefs.showNumbersRow,
                        showKeyBorders = prefs.showKeyBorders,
                        smartEnterAction = state.smartEnterAction,
                        heightScale = prefs.keyboardHeightScale,
                        isSplitTablet = isSplitTablet,
                        isArabicAppUi = isArabicUi,
                        palette = palette,
                        onKeyPress = controller::onKeyPressed,
                        onCommitPopupText = controller::commitTextDirect,
                        onSpaceScrub = controller::moveCursorBy,
                        onBackspaceHoldStart = controller::startRepeatDelete,
                        onBackspaceHoldEnd = controller::stopRepeatDelete,
                        onBackspaceWordDelete = controller::deletePreviousWordWithUndo,
                        onEnterLongPressNewline = { controller.handleEnter(forceNewline = true) },
                        modifier = contentModifier
                    )
                }
            }

            if (prefs.oneHandedMode == OneHandedMode.OFF) {
                mainKeyboardContent(Modifier.fillMaxWidth())
            } else {
                // Keep one-handed docking physical left/right regardless of RTL app language
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (prefs.oneHandedMode == OneHandedMode.RIGHT) {
                            OneHandedRail(
                                isDockedRight = true,
                                palette = palette,
                                onExpand = { controller.setOneHandedMode(OneHandedMode.OFF) },
                                onFlip = { controller.setOneHandedMode(OneHandedMode.LEFT) }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                                mainKeyboardContent(Modifier.fillMaxWidth())
                            }
                        }
                        if (prefs.oneHandedMode == OneHandedMode.LEFT) {
                            OneHandedRail(
                                isDockedRight = false,
                                palette = palette,
                                onExpand = { controller.setOneHandedMode(OneHandedMode.OFF) },
                                onFlip = { controller.setOneHandedMode(OneHandedMode.RIGHT) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OneHandedRail(
    isDockedRight: Boolean,
    palette: com.abdulrahman.lahjakey.ui.theme.KeyboardPalette,
    onExpand: () -> Unit,
    onFlip: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(46.dp)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.chipSurface)
                .clickable(onClick = onExpand),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.OpenInFull, contentDescription = "Expand", tint = palette.accent, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.chipSurface)
                .clickable(onClick = onFlip),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isDockedRight) {
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft
                } else {
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight
                },
                contentDescription = "Flip side",
                tint = palette.keyHintText,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

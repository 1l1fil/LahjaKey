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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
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
import com.abdulrahman.lahjakey.ui.theme.KeyboardPalette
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

    // Lock overlay panel height to exact keyboard grid height so host apps NEVER jump
    val numbersRowExtra = if (prefs.showNumbersRow) (prefs.keyRowHeightDp * 0.72f).toInt().coerceIn(38, 52) else 0
    val exactGridHeightDp = (prefs.keyRowHeightDp * 4) + numbersRowExtra + 4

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
                onToggleFeaturesHub = { controller.toggleOverlay(KeyboardOverlayPanel.FEATURES_HUB) },
                onSelectDialect = { controller.selectDialect(it, convertImmediately = true) },
                onApplyTypingSuggestion = controller::applyTypingSuggestion,
                onApplyShortcutSuggestion = controller::applyShortcutSuggestion,
                onPasteQuickClipboard = controller::pasteQuickClipboard,
                onDismissQuickClipboard = controller::dismissQuickClipboard,
                onApplySmartEmoji = controller::applySmartEmoji,
                onCompleteSentence = controller::triggerSmartSentenceComplete,
                onUndoAi = controller::undoLastAiConversion,
                onCancelAi = controller::cancelAiJob,
                onAcceptPreview = controller::acceptPreview,
                onRegeneratePreview = controller::regeneratePreview,
                onRevertPreview = controller::revertPreview,
                onRetryApi = controller::retryLastWithApi,
                onInsertQuickReply = { reply ->
                    controller.commitTextDirect(reply)
                    controller.clearQuickReplies()
                },
                onClearQuickReplies = controller::clearQuickReplies,
                onUndoWordDelete = controller::undoWordDelete,
                onDismissStatus = controller::dismissStatusBanner,
                onVoiceInput = controller::triggerVoiceInput
            )

            val mainKeyboardContent: @Composable (Modifier) -> Unit = { contentModifier ->
                when (state.overlayPanel) {
                    KeyboardOverlayPanel.FEATURES_HUB -> FeaturesHubPanel(
                        prefs = prefs,
                        isArabicUi = isArabicUi,
                        palette = palette,
                        heightDp = exactGridHeightDp,
                        onOpenPanel = controller::openOverlay,
                        onTriggerAction = { controller.triggerAiAction(it) },
                        onOpenSmartReplyStudio = controller::openSmartReplyStudio,
                        onOpenTranslator = controller::openTranslatorPanel,
                        onToggleDiacritics = controller::toggleAutoDiacritics,
                        onCycleConversionMode = controller::cycleConversionMode,
                        onCycleOneHanded = controller::cycleOneHandedMode,
                        onToggleKeyPressPopup = controller::toggleKeyPressPopup,
                        onCycleSoundProfile = controller::cycleSoundProfile,
                        onOpenSettings = controller::openSettings,
                        onClose = controller::closeOverlay
                    )
                    KeyboardOverlayPanel.QUICK_THEME_HEIGHT -> QuickThemeHeightPanel(
                        prefs = prefs,
                        isArabicUi = isArabicUi,
                        palette = palette,
                        heightDp = exactGridHeightDp,
                        onSelectTheme = controller::setThemeId,
                        onAdjustHeight = controller::adjustRowHeightDp,
                        onClose = controller::closeOverlay
                    )
                    KeyboardOverlayPanel.EMOJI -> EmojiPickerPanel(
                        dataset = state.emojiDataset,
                        mostUsedEmojis = state.mostUsedEmojis,
                        isArabicUi = isArabicUi,
                        palette = palette,
                        heightDp = exactGridHeightDp,
                        onOpenEmojiSearch = controller::openEmojiSearch,
                        onSelectEmoji = controller::onEmojiSelected,
                        onBackspace = controller::handleBackspace,
                        onClose = controller::closeOverlay
                    )
                    KeyboardOverlayPanel.EMOJI_SEARCH -> EmojiSearchPanel(
                        searchQuery = state.emojiSearchQuery,
                        searchResults = state.emojiSearchResults,
                        mostUsedEmojis = state.mostUsedEmojis,
                        searchLanguage = state.emojiSearchLanguage,
                        isArabicUi = isArabicUi,
                        palette = palette,
                        heightDp = exactGridHeightDp,
                        onBack = controller::closeEmojiSearchToPanel,
                        onClear = controller::clearEmojiSearch,
                        onSelectEmoji = controller::onEmojiSelected,
                        onSearchKey = controller::onEmojiSearchKey
                    )
                    KeyboardOverlayPanel.CLIPBOARD -> ClipboardPanel(
                        items = state.clipboardItems,
                        isArabicUi = isArabicUi,
                        palette = palette,
                        heightDp = exactGridHeightDp,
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
                        heightDp = exactGridHeightDp,
                        onInsert = controller::insertShortcut,
                        onClose = controller::closeOverlay
                    )
                    KeyboardOverlayPanel.DIALECT_PICKER -> DialectPickerPanel(
                        selectedDialectId = prefs.selectedDialectId,
                        selectedToneId = prefs.selectedToneId,
                        isArabicUi = isArabicUi,
                        palette = palette,
                        heightDp = exactGridHeightDp,
                        onSelect = { controller.selectDialect(it, convertImmediately = true) },
                        onSelectTone = { controller.openOverlay(KeyboardOverlayPanel.TONE_PICKER) },
                        onClose = controller::closeOverlay
                    )
                    KeyboardOverlayPanel.TONE_PICKER -> TonePickerPanel(
                        selectedToneId = prefs.selectedToneId,
                        isArabicUi = isArabicUi,
                        palette = palette,
                        heightDp = exactGridHeightDp,
                        onSelect = controller::selectTone,
                        onClose = controller::closeOverlay
                    )
                    KeyboardOverlayPanel.SMART_REPLY_STUDIO -> SmartReplyStudioPanel(
                        studio = state.smartReplyStudio,
                        isArabicUi = isArabicUi,
                        palette = palette,
                        heightDp = exactGridHeightDp,
                        onPasteIncoming = controller::pasteIntoSmartReplyIncoming,
                        onEditField = controller::setSmartReplyActiveField,
                        onInlineKey = controller::onSmartReplyInlineKey,
                        onSelectDialect = controller::setSmartReplyDialect,
                        onApplyQuickChip = controller::applySmartReplyQuickChip,
                        onGenerate = controller::generateSmartReplies,
                        onInsertReply = controller::insertSmartReply,
                        onClose = controller::closeOverlay
                    )
                    KeyboardOverlayPanel.TRANSLATOR -> TranslatorPanel(
                        translator = state.translatorState,
                        isArabicUi = isArabicUi,
                        palette = palette,
                        heightDp = exactGridHeightDp,
                        onSelectDirection = controller::setTranslatorDirection,
                        onTranslateHost = controller::translateHostText,
                        onPasteAndTranslate = controller::pasteAndTranslateClipboard,
                        onSetEditing = controller::setTranslatorEditingInput,
                        onInlineKey = controller::onTranslatorInlineKey,
                        onCopyResult = controller::copyTranslation,
                        onInsertResult = controller::insertTranslation,
                        onReplaceHost = controller::replaceHostWithTranslation,
                        onClose = controller::closeOverlay
                    )
                    KeyboardOverlayPanel.NONE -> KeyboardGrid(
                        mode = state.mode,
                        shiftState = state.shiftState,
                        showNumbersRow = prefs.showNumbersRow,
                        showKeyBorders = prefs.showKeyBorders,
                        showKeyPressPopup = prefs.showKeyPressPopup,
                        spacebarSwipeMode = prefs.spacebarSwipeMode,
                        longPressDelayMs = prefs.longPressDelayMs,
                        smartEnterAction = state.smartEnterAction,
                        rowHeightDp = prefs.keyRowHeightDp,
                        isSplitTablet = isSplitTablet,
                        isArabicAppUi = isArabicUi,
                        palette = palette,
                        onKeyPress = controller::onKeyPressed,
                        onCommitPopupText = controller::commitTextDirect,
                        onSpaceScrub = controller::moveCursorBy,
                        onSpaceSwipeLanguage = controller::onSpacebarSwipeSwitchLanguage,
                        onBackspaceHoldStart = controller::startRepeatDelete,
                        onBackspaceHoldEnd = controller::stopRepeatDelete,
                        onBackspaceWordDelete = controller::deletePreviousWordWithUndo,
                        onEnterLongPressNewline = { controller.handleEnter(forceNewline = true) },
                        onKeyTouchOffset = controller::onKeyTouchOffset,
                        onHapticTick = controller::triggerHapticTick,
                        modifier = contentModifier
                    )
                }
            }

            if (prefs.oneHandedMode == OneHandedMode.OFF) {
                mainKeyboardContent(Modifier.fillMaxWidth())
            } else {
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

            // Optional bottom dismiss / globe strip (OFF by default to avoid duplicating Android 15/16 nav bar buttons)
            if (prefs.showBottomSystemStrip) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Hide keyboard",
                            tint = palette.keyHintText,
                            modifier = Modifier
                                .size(24.dp)
                                .clickable(onClick = controller::dismissKeyboard)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = "Switch keyboard",
                            tint = palette.keyHintText,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable(onClick = controller::switchSystemIme)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OneHandedRail(
    isDockedRight: Boolean,
    palette: KeyboardPalette,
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

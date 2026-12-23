package com.abdulrahman.lahjakey.ime

import androidx.compose.runtime.Immutable
import com.abdulrahman.lahjakey.data.local.ClipboardItemEntity
import com.abdulrahman.lahjakey.data.local.TextShortcutEntity
import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.ResultSource
import com.abdulrahman.lahjakey.domain.model.SmartActionType
import com.abdulrahman.lahjakey.domain.model.ToneModifier
import com.abdulrahman.lahjakey.domain.util.ShortcutMatch
import com.abdulrahman.lahjakey.ime.emoji.EmojiDataset
import com.abdulrahman.lahjakey.ime.emoji.EmojiFrecencyManager
import com.abdulrahman.lahjakey.ime.emoji.EmojiItem
import com.abdulrahman.lahjakey.ime.layout.KeyboardMode
import com.abdulrahman.lahjakey.ime.layout.ShiftState
import com.abdulrahman.lahjakey.ime.layout.SmartEnterAction
import com.abdulrahman.lahjakey.ime.suggestion.SuggestionItem

enum class KeyboardOverlayPanel {
    NONE,
    FEATURES_HUB,
    QUICK_THEME_HEIGHT,
    EMOJI,
    EMOJI_SEARCH,
    CLIPBOARD,
    SHORTCUTS,
    DIALECT_PICKER,
    TONE_PICKER
}

@Immutable
data class BeforeAfterPreview(
    val originalText: String,
    val transformedText: String,
    val dialect: ArabicDialect,
    val tone: ToneModifier,
    val action: SmartActionType,
    val source: ResultSource,
    val latencyMs: Long,
    val isSelection: Boolean,
    val cursorBefore: Int,
    val usedApiFallback: Boolean = false
)

@Immutable
data class ImeStatusBanner(
    val message: String,
    val isError: Boolean = false,
    val showUndoWordDelete: Boolean = false,
    val showRetryApi: Boolean = false,
    val badgeLabel: String? = null
)

@Immutable
data class ImeUiState(
    val mode: KeyboardMode = KeyboardMode.ARABIC,
    val lastLetterMode: KeyboardMode = KeyboardMode.ARABIC,
    val shiftState: ShiftState = ShiftState.OFF,
    val overlayPanel: KeyboardOverlayPanel = KeyboardOverlayPanel.NONE,
    val isSensitiveField: Boolean = false,
    val smartEnterAction: SmartEnterAction = SmartEnterAction.NEWLINE,
    val isAiLoading: Boolean = false,
    val statusBanner: ImeStatusBanner? = null,
    val preview: BeforeAfterPreview? = null,
    val quickReplies: List<String> = emptyList(),
    val canUndoAi: Boolean = false,
    val shortcutSuggestion: ShortcutMatch? = null,
    val typingSuggestions: List<SuggestionItem> = listOf(
        SuggestionItem("شلونك"),
        SuggestionItem("السلام", isPrimaryHighlight = true),
        SuggestionItem("مرحباً")
    ),
    val clipboardItems: List<ClipboardItemEntity> = emptyList(),
    val shortcuts: List<TextShortcutEntity> = emptyList(),
    val emojiDataset: EmojiDataset = EmojiDataset(version = "loading", categories = emptyList()),
    val mostUsedEmojis: List<String> = EmojiFrecencyManager.STARTER_EMOJIS,
    val emojiSearchQuery: String = "",
    val emojiSearchLanguage: KeyboardMode = KeyboardMode.ARABIC,
    val emojiSearchResults: List<EmojiItem> = emptyList(),
    val isVoiceListening: Boolean = false,
    val canSwitchIme: Boolean = true
)


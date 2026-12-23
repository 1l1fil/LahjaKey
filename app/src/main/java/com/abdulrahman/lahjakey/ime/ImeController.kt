package com.abdulrahman.lahjakey.ime

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.abdulrahman.lahjakey.AppContainer
import com.abdulrahman.lahjakey.data.local.ClipboardItemEntity
import com.abdulrahman.lahjakey.data.local.TextShortcutEntity
import com.abdulrahman.lahjakey.data.preferences.AppLanguage
import com.abdulrahman.lahjakey.data.preferences.ConversionMode
import com.abdulrahman.lahjakey.data.preferences.KeyboardThemeId
import com.abdulrahman.lahjakey.data.preferences.OneHandedMode
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.ConversionResult
import com.abdulrahman.lahjakey.domain.model.ResultSource
import com.abdulrahman.lahjakey.domain.model.SmartActionType
import com.abdulrahman.lahjakey.domain.model.ToneModifier
import com.abdulrahman.lahjakey.domain.util.ShortcutRule
import com.abdulrahman.lahjakey.domain.util.TextShortcutExpander
import com.abdulrahman.lahjakey.domain.util.TextSnapshot
import com.abdulrahman.lahjakey.domain.util.UndoStack
import com.abdulrahman.lahjakey.ime.emoji.EmojiFrecencyManager
import com.abdulrahman.lahjakey.ime.layout.KeySpec
import com.abdulrahman.lahjakey.ime.layout.KeyType
import com.abdulrahman.lahjakey.ime.layout.KeyboardMode
import com.abdulrahman.lahjakey.ime.layout.ShiftState
import com.abdulrahman.lahjakey.ime.layout.SmartEnterAction
import com.abdulrahman.lahjakey.ime.suggestion.FuzzySuggestionEngine
import com.abdulrahman.lahjakey.ime.suggestion.SuggestionItem
import com.abdulrahman.lahjakey.ime.text.GraphemeClusterDeleter
import com.abdulrahman.lahjakey.security.SensitiveFieldDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class AutoCorrectRevertState(
    val originalWord: String,
    val correctedWord: String,
    val trailingBoundary: String
)

class ImeController(
    private val context: Context,
    private val container: AppContainer,
    private val scope: CoroutineScope,
    private val inputConnectionProvider: () -> InputConnection?,
    private val editorInfoProvider: () -> EditorInfo?,
    private val onSwitchIme: () -> Unit,
    private val onRequestVoiceInput: () -> Unit,
    private val onOpenCompanionSettings: () -> Unit,
    private val onDismissKeyboard: () -> Unit = {}
) {
    private val _uiState = MutableStateFlow(ImeUiState())
    val uiState: StateFlow<ImeUiState> = _uiState.asStateFlow()

    val preferencesFlow: StateFlow<UserPreferences>
        get() = _preferences
    private val _preferences = MutableStateFlow(UserPreferences())

    private val undoStack = UndoStack(maxSize = 20)
    private var lastWordDeleteSnapshot: TextSnapshot? = null
    private var lastAutoCorrectRevert: AutoCorrectRevertState? = null
    private var lastFailedOrFallbackContext: Triple<SmartActionType, ArabicDialect, ToneModifier>? = null
    private var activeAiJob: Job? = null
    private var repeatDeleteJob: Job? = null
    private var emojiSearchJob: Job? = null
    private var suggestionJob: Job? = null
    private var lastShiftTapMs: Long = 0L

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    init {
        scope.launch {
            container.preferencesRepository.preferencesFlow.collect { prefs ->
                _preferences.value = prefs
            }
        }
        scope.launch {
            container.database.clipboardDao().observeAll().collect { items ->
                _uiState.update { it.copy(clipboardItems = items) }
            }
        }
        scope.launch {
            container.database.textShortcutDao().observeAll().collect { items ->
                _uiState.update { it.copy(shortcuts = items) }
                container.fuzzySuggestionEngine.updateShortcutTriggers(items.map { it.trigger })
                updateSuggestions()
            }
        }
        scope.launch {
            container.database.emojiUsageDao().observeAll().collect { usage ->
                val ranked = EmojiFrecencyManager.rankMostUsed(usage)
                _uiState.update { it.copy(mostUsedEmojis = ranked) }
            }
        }
        scope.launch(Dispatchers.Default) {
            container.fuzzySuggestionEngine.ensureLoaded()
            container.personalLearningManager.refreshEngineCache()
            updateSuggestions()
        }
        scope.launch {
            container.database.learnedWordDao().observeConfirmed().collect { words ->
                container.fuzzySuggestionEngine.updateConfirmedWords(words)
            }
        }
        scope.launch {
            container.database.learnedCorrectionDao().observeAll().collect { corrs ->
                container.fuzzySuggestionEngine.updateCorrections(corrs)
            }
        }
        scope.launch {
            container.voiceResultBus.results.collect { spoken ->
                commitVoiceText(spoken)
            }
        }
        // Load full Unicode 16.0 emoji dataset asynchronously off the main thread
        scope.launch(Dispatchers.Default) {
            val dataset = container.emojiRepository.getDataset()
            _uiState.update { it.copy(emojiDataset = dataset) }
        }
    }

    fun onStartInputView(editorInfo: EditorInfo?, canSwitchIme: Boolean) {
        val sensitive = SensitiveFieldDetector.isSensitive(editorInfo)
        val enterAction = resolveEnterAction(editorInfo)
        _uiState.update {
            it.copy(
                isSensitiveField = sensitive,
                smartEnterAction = enterAction,
                canSwitchIme = canSwitchIme,
                overlayPanel = if (sensitive && it.overlayPanel in listOf(
                        KeyboardOverlayPanel.CLIPBOARD,
                        KeyboardOverlayPanel.DIALECT_PICKER,
                        KeyboardOverlayPanel.TONE_PICKER,
                        KeyboardOverlayPanel.FEATURES_HUB
                    )
                ) KeyboardOverlayPanel.NONE else it.overlayPanel,
                preview = if (sensitive) null else it.preview,
                quickReplies = if (sensitive) emptyList() else it.quickReplies,
                statusBanner = null,
                shortcutSuggestion = null
            )
        }
        if (sensitive) {
            cancelAiJob()
        } else {
            updateSuggestions()
        }
    }

    fun onFinishInputView() {
        stopRepeatDelete()
        cancelAiJob()
    }

    fun onWindowHidden() {
        stopRepeatDelete()
        _uiState.update { it.copy(overlayPanel = KeyboardOverlayPanel.NONE, isVoiceListening = false) }
    }

    private fun resolveEnterAction(editorInfo: EditorInfo?): SmartEnterAction {
        if (editorInfo == null) return SmartEnterAction.NEWLINE
        if ((editorInfo.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) {
            return SmartEnterAction.NEWLINE
        }
        return when (editorInfo.imeOptions and EditorInfo.IME_MASK_ACTION) {
            EditorInfo.IME_ACTION_SEND -> SmartEnterAction.SEND
            EditorInfo.IME_ACTION_SEARCH -> SmartEnterAction.SEARCH
            EditorInfo.IME_ACTION_DONE -> SmartEnterAction.DONE
            EditorInfo.IME_ACTION_NEXT -> SmartEnterAction.NEXT
            EditorInfo.IME_ACTION_GO -> SmartEnterAction.GO
            else -> SmartEnterAction.NEWLINE
        }
    }

    fun captureClipboardIfSafe() {
        if (_uiState.value.isSensitiveField) return
        val cm = clipboardManager ?: return
        val clip = runCatching { cm.primaryClip }.getOrNull() ?: return
        val desc = clip.description ?: return
        if (isSensitiveClip(desc)) return
        if (clip.itemCount <= 0) return
        val text = clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
        if (text.isEmpty() || text.length > 2000) return

        scope.launch {
            val dao = container.database.clipboardDao()
            val now = System.currentTimeMillis()
            val existing = dao.findByText(text)
            if (existing != null) {
                dao.touch(existing.id, now)
            } else {
                dao.upsert(ClipboardItemEntity(text = text, isPinned = false, createdAtMs = now))
                dao.pruneUnpinned(maxUnpinned = 20)
            }
        }
    }

    private fun isSensitiveClip(description: ClipDescription): Boolean {
        val extras = description.extras ?: return false
        val extraKey = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ClipDescription.EXTRA_IS_SENSITIVE
        } else {
            "android.content.extra.IS_SENSITIVE"
        }
        return extras.getBoolean(extraKey, false)
    }

    fun performFeedback(isSpecial: Boolean = false) {
        val prefs = _preferences.value
        val strength = prefs.hapticStrengthMs
        if (strength > 0 && vibrator?.hasVibrator() == true) {
            runCatching {
                val amp = ((strength / 50f) * 200f).toInt().coerceIn(30, 255)
                val duration = strength.toLong().coerceIn(5L, 50L)
                vibrator?.vibrate(VibrationEffect.createOneShot(duration, amp))
            }
        }
        if (prefs.keyClickSound) {
            val effect = if (isSpecial) AudioManager.FX_KEYPRESS_DELETE else AudioManager.FX_KEYPRESS_STANDARD
            runCatching { audioManager?.playSoundEffect(effect, 0.35f) }
        }
    }

    fun onKeyPressed(key: KeySpec) {
        performFeedback(isSpecial = key.type != KeyType.CHAR && key.type != KeyType.SPACE)
        when (key.type) {
            KeyType.CHAR -> commitChar(key.output)
            KeyType.SPACE -> handleSpace()
            KeyType.BACKSPACE -> handleBackspace()
            KeyType.ENTER -> handleEnter(forceNewline = false)
            KeyType.SHIFT -> handleShiftTap()
            KeyType.EMOJI_TOGGLE -> toggleOverlay(KeyboardOverlayPanel.EMOJI)
            KeyType.SWITCH_SYMBOLS -> _uiState.update { it.copy(mode = KeyboardMode.SYMBOLS_1) }
            KeyType.SWITCH_SYMBOLS_PAGE_2 -> _uiState.update { it.copy(mode = KeyboardMode.SYMBOLS_2) }
            KeyType.SWITCH_LETTERS -> _uiState.update { it.copy(mode = it.lastLetterMode) }
            KeyType.ARABIC_ALT_TOGGLE -> _uiState.update {
                val next = if (it.mode == KeyboardMode.ARABIC_ALT) KeyboardMode.ARABIC else KeyboardMode.ARABIC_ALT
                it.copy(mode = next, lastLetterMode = KeyboardMode.ARABIC)
            }
            KeyType.LANGUAGE_SWITCH -> switchLetterLanguage()
            KeyType.GLOBE_IME_SWITCH -> onSwitchIme()
        }
    }

    fun switchLetterLanguage(target: KeyboardMode? = null) {
        performFeedback(isSpecial = true)
        _uiState.update {
            val next = target ?: if (it.lastLetterMode == KeyboardMode.ENGLISH) KeyboardMode.ARABIC else KeyboardMode.ENGLISH
            it.copy(mode = next, lastLetterMode = next, shiftState = ShiftState.OFF)
        }
        updateSuggestions()
    }

    fun switchSystemIme() {
        performFeedback(isSpecial = true)
        onSwitchIme()
    }

    fun dismissKeyboard() {
        performFeedback(isSpecial = true)
        onDismissKeyboard()
    }

    fun commitTextDirect(text: String) {
        val ic = inputConnectionProvider() ?: return
        performFeedback()
        ic.commitText(text, 1)
        updateSuggestions()
    }

    fun commitVoiceText(text: String) {
        val ic = inputConnectionProvider() ?: return
        val before = ic.getTextBeforeCursor(1, 0)?.toString().orEmpty()
        val needsSpace = before.isNotEmpty() && !before.last().isWhitespace()
        val output = if (needsSpace) " $text" else text
        ic.commitText(output, 1)
        _uiState.update { it.copy(isVoiceListening = false) }
        updateSuggestions()
    }

    private fun commitChar(text: String) {
        val ic = inputConnectionProvider() ?: return
        lastAutoCorrectRevert = null
        val before = if (text.length == 1 && FuzzySuggestionEngine.isBoundaryChar(text[0])) {
            ic.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        } else {
            ""
        }
        val state = _uiState.value
        val isArabic = state.lastLetterMode != KeyboardMode.ENGLISH
        if (text.length == 1 && FuzzySuggestionEngine.isBoundaryChar(text[0]) && before.isNotEmpty()) {
            val token = FuzzySuggestionEngine.extractCurrentToken(before)
            if (token.isNotEmpty()) {
                val startOffset = (before.length - token.length).coerceAtLeast(0)
                val sensitive = state.isSensitiveField
                val learning = _preferences.value.personalLearningEnabled
                scope.launch(Dispatchers.Default) {
                    container.personalLearningManager.onWordCommitted(
                        word = token,
                        wordStartOffset = startOffset,
                        isArabic = isArabic,
                        isSensitiveField = sensitive,
                        learningEnabled = learning
                    )
                }
            }
        }
        ic.commitText(text, 1)
        if (state.mode == KeyboardMode.ENGLISH && state.shiftState == ShiftState.SHIFTED) {
            _uiState.update { it.copy(shiftState = ShiftState.OFF) }
        }
        updateSuggestions()
    }

    private fun handleSpace() {
        val ic = inputConnectionProvider() ?: return
        val state = _uiState.value
        val prefs = _preferences.value
        val suggestion = state.shortcutSuggestion
        if (suggestion != null) {
            lastAutoCorrectRevert = null
            ic.beginBatchEdit()
            ic.deleteSurroundingText(suggestion.replaceLength, 0)
            ic.commitText(suggestion.expansion + " ", 1)
            ic.endBatchEdit()
            _uiState.update { it.copy(shortcutSuggestion = null) }
            updateSuggestions()
            return
        }

        val before = ic.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        val token = FuzzySuggestionEngine.extractCurrentToken(before)
        val isArabic = state.lastLetterMode != KeyboardMode.ENGLISH

        // CRITICAL: Never auto-overwrite typed text on Space when autoCorrectOnSpace is OFF (default).
        if (prefs.autoCorrectOnSpace && !state.isSensitiveField && token.length >= 2) {
            val topCorrection = state.typingSuggestions.firstOrNull { it.isPrimaryHighlight && it.isCorrection }
            if (topCorrection != null && topCorrection.word != token) {
                ic.beginBatchEdit()
                ic.deleteSurroundingText(token.length, 0)
                ic.commitText("${topCorrection.word} ", 1)
                ic.endBatchEdit()
                lastAutoCorrectRevert = AutoCorrectRevertState(
                    originalWord = token,
                    correctedWord = topCorrection.word,
                    trailingBoundary = " "
                )
                val startOffset = (before.length - token.length).coerceAtLeast(0)
                val learning = prefs.personalLearningEnabled
                scope.launch(Dispatchers.Default) {
                    container.personalLearningManager.onSuggestionTapped(
                        originalToken = token,
                        chosenWord = topCorrection.word,
                        wordStartOffset = startOffset,
                        isArabic = isArabic,
                        isSensitiveField = false,
                        learningEnabled = learning
                    )
                }
                updateSuggestions()
                return
            }
        }

        lastAutoCorrectRevert = null
        ic.commitText(" ", 1)

        if (token.isNotEmpty() && !state.isSensitiveField && prefs.personalLearningEnabled) {
            val startOffset = (before.length - token.length).coerceAtLeast(0)
            scope.launch(Dispatchers.Default) {
                container.personalLearningManager.onWordCommitted(
                    word = token,
                    wordStartOffset = startOffset,
                    isArabic = isArabic,
                    isSensitiveField = false,
                    learningEnabled = true
                )
            }
        }
        updateSuggestions()
    }

    fun applyTypingSuggestion(item: SuggestionItem) {
        val ic = inputConnectionProvider() ?: return
        performFeedback()
        lastAutoCorrectRevert = null
        val before = ic.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        val endsWithBoundary = before.isEmpty() || FuzzySuggestionEngine.isBoundaryChar(before.last())
        val originalToken = if (endsWithBoundary) "" else FuzzySuggestionEngine.extractCurrentToken(before)

        ic.beginBatchEdit()
        if (originalToken.isNotEmpty()) {
            ic.deleteSurroundingText(originalToken.length, 0)
        }
        ic.commitText("${item.word} ", 1)
        ic.endBatchEdit()

        val state = _uiState.value
        val isArabic = state.lastLetterMode != KeyboardMode.ENGLISH
        val startOffset = (before.length - originalToken.length).coerceAtLeast(0)
        val learning = _preferences.value.personalLearningEnabled
        val sensitive = state.isSensitiveField
        scope.launch(Dispatchers.Default) {
            container.personalLearningManager.onSuggestionTapped(
                originalToken = originalToken,
                chosenWord = item.word,
                wordStartOffset = startOffset,
                isArabic = isArabic,
                isSensitiveField = sensitive,
                learningEnabled = learning
            )
            updateSuggestions()
        }
    }

    fun applyShortcutSuggestion() {
        val ic = inputConnectionProvider() ?: return
        val suggestion = _uiState.value.shortcutSuggestion ?: return
        performFeedback()
        lastAutoCorrectRevert = null
        ic.beginBatchEdit()
        ic.deleteSurroundingText(suggestion.replaceLength, 0)
        ic.commitText(suggestion.expansion + " ", 1)
        ic.endBatchEdit()
        _uiState.update { it.copy(shortcutSuggestion = null) }
        updateSuggestions()
    }

    private fun updateSuggestions() {
        if (_uiState.value.isSensitiveField) return
        val ic = inputConnectionProvider() ?: return
        val before = ic.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        val shortcutsSnapshot = _uiState.value.shortcuts
        val isArabic = _uiState.value.lastLetterMode != KeyboardMode.ENGLISH

        suggestionJob?.cancel()
        suggestionJob = scope.launch(Dispatchers.Default) {
            val rules = shortcutsSnapshot.map { ShortcutRule(it.trigger, it.expansion) }
            val shortcutMatch = TextShortcutExpander.findMatchBeforeCursor(before, rules)
            val suggestions = container.fuzzySuggestionEngine.suggest(before, isArabic)
            _uiState.update {
                it.copy(
                    shortcutSuggestion = shortcutMatch,
                    typingSuggestions = suggestions
                )
            }
        }
    }

    private fun handleShiftTap() {
        val now = System.currentTimeMillis()
        val isDoubleTap = (now - lastShiftTapMs) < 350L
        lastShiftTapMs = now
        _uiState.update {
            val next = when {
                isDoubleTap -> ShiftState.CAPS_LOCK
                it.shiftState == ShiftState.OFF -> ShiftState.SHIFTED
                else -> ShiftState.OFF
            }
            it.copy(shiftState = next)
        }
    }

    fun handleBackspace() {
        val ic = inputConnectionProvider() ?: return

        // Single-tap revert if user had opted into autoCorrectOnSpace
        val revert = lastAutoCorrectRevert
        if (revert != null) {
            lastAutoCorrectRevert = null
            val expectedLen = revert.correctedWord.length + revert.trailingBoundary.length
            val tail = ic.getTextBeforeCursor(expectedLen, 0)?.toString().orEmpty()
            if (tail == revert.correctedWord + revert.trailingBoundary) {
                ic.beginBatchEdit()
                ic.deleteSurroundingText(expectedLen, 0)
                ic.commitText(revert.originalWord, 1)
                ic.endBatchEdit()
                updateSuggestions()
                return
            }
        }

        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            val before = ic.getTextBeforeCursor(32, 0)?.toString().orEmpty()
            if (before.isNotEmpty()) {
                val deleteChars = GraphemeClusterDeleter.deleteCountBeforeCursor(before)
                ic.deleteSurroundingText(deleteChars, 0)
                if (!_uiState.value.isSensitiveField && _preferences.value.personalLearningEnabled) {
                    val approxCursor = (ic.getTextBeforeCursor(80, 0)?.length ?: 0)
                    container.personalLearningManager.onBackspacePressed(approxCursor)
                }
            }
        }
        updateSuggestions()
    }

    fun startRepeatDelete() {
        stopRepeatDelete()
        repeatDeleteJob = scope.launch {
            delay(380L)
            while (true) {
                handleBackspace()
                delay(52L)
            }
        }
    }

    fun stopRepeatDelete() {
        repeatDeleteJob?.cancel()
        repeatDeleteJob = null
    }

    fun deletePreviousWordWithUndo() {
        val ic = inputConnectionProvider() ?: return
        lastAutoCorrectRevert = null
        val before = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        if (before.isEmpty()) return

        var idx = before.length
        while (idx > 0 && before[idx - 1].isWhitespace()) idx--
        while (idx > 0 && !before[idx - 1].isWhitespace()) idx--
        val deleteCount = before.length - idx
        if (deleteCount <= 0) return

        val after = ic.getTextAfterCursor(4000, 0)?.toString().orEmpty()
        val fullBefore = ic.getTextBeforeCursor(4000, 0)?.toString().orEmpty()
        lastWordDeleteSnapshot = TextSnapshot(
            text = fullBefore + after,
            cursorStart = fullBefore.length,
            cursorEnd = fullBefore.length
        )

        performFeedback(isSpecial = true)
        ic.deleteSurroundingText(deleteCount, 0)
        val isArabic = _preferences.value.appLanguage == AppLanguage.ARABIC
        _uiState.update {
            it.copy(
                statusBanner = ImeStatusBanner(
                    message = if (isArabic) "تم حذف الكلمة" else "Word deleted",
                    isError = false,
                    showUndoWordDelete = true
                )
            )
        }
    }

    fun undoWordDelete() {
        val snapshot = lastWordDeleteSnapshot ?: return
        lastWordDeleteSnapshot = null
        restoreSnapshot(snapshot)
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun moveCursorBy(stepDelta: Int) {
        if (stepDelta == 0) return
        val ic = inputConnectionProvider() ?: return
        lastAutoCorrectRevert = null
        container.personalLearningManager.resetManualEditState()
        val before = ic.getTextBeforeCursor(2000, 0)?.toString().orEmpty()
        val after = ic.getTextAfterCursor(2000, 0)?.toString().orEmpty()
        val current = before.length
        val target = (current + stepDelta).coerceIn(0, before.length + after.length)
        if (target != current) {
            ic.setSelection(target, target)
            performFeedback()
        }
    }

    fun onSpacebarSwipeSwitchLanguage() {
        val next = if (_uiState.value.lastLetterMode == KeyboardMode.ENGLISH) {
            KeyboardMode.ARABIC
        } else {
            KeyboardMode.ENGLISH
        }
        switchLetterLanguage(next)
    }

    fun toggleKeyPressPopup() {
        performFeedback()
        val next = !_preferences.value.showKeyPressPopup
        scope.launch { container.preferencesRepository.setShowKeyPressPopup(next) }
    }

    fun handleEnter(forceNewline: Boolean) {
        val ic = inputConnectionProvider() ?: return
        val editorInfo = editorInfoProvider()
        lastAutoCorrectRevert = null
        val before = ic.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        val token = FuzzySuggestionEngine.extractCurrentToken(before)
        if (token.isNotEmpty() && !_uiState.value.isSensitiveField && _preferences.value.personalLearningEnabled) {
            val isArabic = _uiState.value.lastLetterMode != KeyboardMode.ENGLISH
            val startOffset = (before.length - token.length).coerceAtLeast(0)
            scope.launch(Dispatchers.Default) {
                container.personalLearningManager.onWordCommitted(
                    word = token,
                    wordStartOffset = startOffset,
                    isArabic = isArabic,
                    isSensitiveField = false,
                    learningEnabled = true
                )
            }
        }

        if (forceNewline || _uiState.value.smartEnterAction == SmartEnterAction.NEWLINE) {
            ic.commitText("\n", 1)
            updateSuggestions()
            return
        }
        val imeAction = editorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        val handled = if (imeAction != EditorInfo.IME_ACTION_NONE) {
            ic.performEditorAction(imeAction)
        } else {
            false
        }
        if (!handled) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
    }

    fun toggleOverlay(panel: KeyboardOverlayPanel) {
        performFeedback()
        _uiState.update {
            val next = if (it.overlayPanel == panel || (panel == KeyboardOverlayPanel.EMOJI && it.overlayPanel == KeyboardOverlayPanel.EMOJI_SEARCH)) {
                KeyboardOverlayPanel.NONE
            } else {
                panel
            }
            it.copy(
                overlayPanel = next,
                emojiSearchQuery = if (next == KeyboardOverlayPanel.EMOJI_SEARCH) it.emojiSearchQuery else "",
                emojiSearchResults = if (next == KeyboardOverlayPanel.EMOJI_SEARCH) it.emojiSearchResults else emptyList()
            )
        }
    }

    fun openOverlay(panel: KeyboardOverlayPanel) {
        performFeedback()
        _uiState.update { it.copy(overlayPanel = panel) }
    }

    fun closeOverlay() {
        _uiState.update {
            it.copy(
                overlayPanel = KeyboardOverlayPanel.NONE,
                emojiSearchQuery = "",
                emojiSearchResults = emptyList()
            )
        }
    }

    /** Enters Gboard-style inline emoji search editing internal query (never sends search text to host app). */
    fun openEmojiSearch() {
        performFeedback()
        _uiState.update {
            it.copy(
                overlayPanel = KeyboardOverlayPanel.EMOJI_SEARCH,
                emojiSearchQuery = "",
                emojiSearchResults = emptyList(),
                emojiSearchLanguage = it.lastLetterMode
            )
        }
    }

    fun closeEmojiSearchToPanel() {
        performFeedback()
        _uiState.update {
            it.copy(
                overlayPanel = KeyboardOverlayPanel.EMOJI,
                emojiSearchQuery = "",
                emojiSearchResults = emptyList()
            )
        }
    }

    fun clearEmojiSearch() {
        performFeedback()
        updateEmojiSearch("")
    }

    fun onEmojiSearchKey(key: KeySpec) {
        performFeedback(isSpecial = key.type != KeyType.CHAR && key.type != KeyType.SPACE)
        when (key.type) {
            KeyType.CHAR -> updateEmojiSearch(_uiState.value.emojiSearchQuery + key.output)
            KeyType.SPACE -> updateEmojiSearch(_uiState.value.emojiSearchQuery + " ")
            KeyType.BACKSPACE -> {
                val cur = _uiState.value.emojiSearchQuery
                if (cur.isNotEmpty()) {
                    val count = GraphemeClusterDeleter.deleteCountBeforeCursor(cur)
                    updateEmojiSearch(cur.dropLast(count))
                }
            }
            KeyType.LANGUAGE_SWITCH -> {
                _uiState.update {
                    val next = if (it.emojiSearchLanguage == KeyboardMode.ENGLISH) {
                        KeyboardMode.ARABIC
                    } else {
                        KeyboardMode.ENGLISH
                    }
                    it.copy(emojiSearchLanguage = next)
                }
            }
            KeyType.ENTER -> closeOverlay()
            else -> Unit
        }
    }

    fun updateEmojiSearch(query: String) {
        _uiState.update { it.copy(emojiSearchQuery = query) }
        emojiSearchJob?.cancel()
        if (query.isBlank()) {
            _uiState.update { it.copy(emojiSearchResults = emptyList()) }
            return
        }
        emojiSearchJob = scope.launch(Dispatchers.Default) {
            delay(40L)
            val results = container.emojiRepository.search(query)
            _uiState.update { it.copy(emojiSearchResults = results) }
        }
    }

    fun onEmojiSelected(emoji: String) {
        commitTextDirect(emoji)
        scope.launch {
            EmojiFrecencyManager.recordUsage(container.database.emojiUsageDao(), emoji)
            container.preferencesRepository.recordRecentEmoji(emoji)
        }
    }

    fun selectDialect(dialect: ArabicDialect, convertImmediately: Boolean = true) {
        scope.launch {
            container.preferencesRepository.setSelectedDialect(dialect)
        }
        _uiState.update { it.copy(overlayPanel = KeyboardOverlayPanel.NONE) }
        if (convertImmediately && !_uiState.value.isSensitiveField && hasTextInEditor()) {
            triggerAiAction(SmartActionType.CONVERT_DIALECT, overrideDialect = dialect)
        }
    }

    fun selectTone(tone: ToneModifier) {
        scope.launch {
            container.preferencesRepository.setSelectedTone(tone)
        }
        _uiState.update { it.copy(overlayPanel = KeyboardOverlayPanel.NONE) }
    }

    fun toggleAutoDiacritics() {
        val next = !_preferences.value.autoDiacritics
        scope.launch { container.preferencesRepository.setAutoDiacritics(next) }
    }

    fun cycleConversionMode() {
        val next = when (_preferences.value.conversionMode) {
            ConversionMode.AUTO -> ConversionMode.LOCAL_ONLY
            ConversionMode.LOCAL_ONLY -> ConversionMode.API_ONLY
            ConversionMode.API_ONLY -> ConversionMode.AUTO
        }
        scope.launch { container.preferencesRepository.setConversionMode(next) }
    }

    fun cycleOneHandedMode() {
        val next = when (_preferences.value.oneHandedMode) {
            OneHandedMode.OFF -> OneHandedMode.RIGHT
            OneHandedMode.RIGHT -> OneHandedMode.LEFT
            OneHandedMode.LEFT -> OneHandedMode.OFF
        }
        scope.launch { container.preferencesRepository.setOneHandedMode(next) }
    }

    fun setOneHandedMode(mode: OneHandedMode) {
        scope.launch { container.preferencesRepository.setOneHandedMode(mode) }
    }

    fun adjustRowHeightDp(delta: Int) {
        val target = (_preferences.value.keyRowHeightDp + delta)
            .coerceIn(UserPreferences.MIN_ROW_HEIGHT_DP, UserPreferences.MAX_ROW_HEIGHT_DP)
        scope.launch { container.preferencesRepository.setKeyRowHeightDp(target) }
    }

    fun setThemeId(themeId: KeyboardThemeId) {
        scope.launch {
            container.preferencesRepository.setDynamicColor(false)
            container.preferencesRepository.setThemeId(themeId)
        }
    }

    fun triggerVoiceInput() {
        performFeedback()
        _uiState.update { it.copy(overlayPanel = KeyboardOverlayPanel.NONE) }
        onRequestVoiceInput()
    }

    fun setVoiceListening(listening: Boolean) {
        _uiState.update { it.copy(isVoiceListening = listening) }
    }

    fun openSettings() {
        performFeedback()
        onOpenCompanionSettings()
    }

    fun toggleClipboardPin(item: ClipboardItemEntity) {
        scope.launch { container.database.clipboardDao().setPinned(item.id, !item.isPinned) }
    }

    fun deleteClipboardItem(item: ClipboardItemEntity) {
        scope.launch { container.database.clipboardDao().deleteById(item.id) }
    }

    fun clearUnpinnedClipboard() {
        scope.launch { container.database.clipboardDao().clearUnpinned() }
    }

    fun insertShortcut(shortcut: TextShortcutEntity) {
        commitTextDirect(shortcut.expansion)
        closeOverlay()
    }

    fun dismissStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun clearQuickReplies() {
        _uiState.update { it.copy(quickReplies = emptyList()) }
    }

    fun cancelAiJob() {
        activeAiJob?.cancel()
        activeAiJob = null
        _uiState.update { it.copy(isAiLoading = false) }
    }

    private fun hasTextInEditor(): Boolean {
        val ic = inputConnectionProvider() ?: return false
        if (!ic.getSelectedText(0).isNullOrBlank()) return true
        val before = ic.getTextBeforeCursor(16, 0)
        val after = ic.getTextAfterCursor(16, 0)
        return !before.isNullOrBlank() || !after.isNullOrBlank()
    }

    fun retryLastWithApi() {
        val ctx = lastFailedOrFallbackContext ?: return
        triggerAiAction(
            action = ctx.first,
            overrideDialect = ctx.second,
            overrideTone = ctx.third,
            bypassCache = true,
            forceApiOnly = true
        )
    }

    fun triggerAiAction(
        action: SmartActionType,
        overrideDialect: ArabicDialect? = null,
        overrideTone: ToneModifier? = null,
        bypassCache: Boolean = false,
        forceApiOnly: Boolean = false
    ) {
        if (_uiState.value.isSensitiveField) return
        val ic = inputConnectionProvider() ?: return
        val prefs = _preferences.value
        val dialect = overrideDialect ?: prefs.selectedDialect
        val tone = overrideTone ?: prefs.selectedTone
        val isArabic = prefs.appLanguage == AppLanguage.ARABIC

        val selectedText = ic.getSelectedText(0)?.toString().orEmpty()
        val before = ic.getTextBeforeCursor(4000, 0)?.toString().orEmpty()
        val after = ic.getTextAfterCursor(4000, 0)?.toString().orEmpty()
        val isSelection = selectedText.isNotBlank()
        val targetText = if (isSelection) selectedText else (before + after)

        if (targetText.isBlank()) {
            _uiState.update {
                it.copy(
                    overlayPanel = KeyboardOverlayPanel.NONE,
                    statusBanner = ImeStatusBanner(
                        message = if (isArabic) "اكتب نصاً أولاً لاستخدام التحويل" else "Type some text first",
                        isError = false
                    )
                )
            }
            return
        }

        lastFailedOrFallbackContext = Triple(action, dialect, tone)
        cancelAiJob()
        _uiState.update {
            it.copy(
                isAiLoading = true,
                statusBanner = null,
                quickReplies = emptyList(),
                overlayPanel = KeyboardOverlayPanel.NONE
            )
        }

        activeAiJob = scope.launch {
            val result = container.conversionRepository.transform(
                sourceText = targetText,
                action = action,
                dialect = dialect,
                tone = tone,
                autoDiacritics = prefs.autoDiacritics,
                bypassCache = bypassCache,
                allowCaching = !_uiState.value.isSensitiveField,
                forceApiOnly = forceApiOnly
            )

            when (result) {
                is ConversionResult.Success -> {
                    val badge = when (result.source) {
                        ResultSource.API -> "AI"
                        ResultSource.CACHE -> if (isArabic) "كاش" else "Cache"
                        ResultSource.LOCAL_ENGINE, ResultSource.OFFLINE_PHRASEBOOK -> if (isArabic) "محلي" else "Local"
                    }
                    if (prefs.showBeforeAfterPreview) {
                        _uiState.update {
                            it.copy(
                                isAiLoading = false,
                                preview = BeforeAfterPreview(
                                    originalText = targetText,
                                    transformedText = result.text,
                                    dialect = dialect,
                                    tone = tone,
                                    action = action,
                                    source = result.source,
                                    latencyMs = result.latencyMs,
                                    isSelection = isSelection,
                                    cursorBefore = before.length,
                                    usedApiFallback = result.usedApiFallback
                                )
                            )
                        }
                    } else {
                        applyReplacement(
                            transformed = result.text,
                            isSelection = isSelection,
                            originalText = targetText,
                            beforeText = before,
                            afterText = after
                        )
                        _uiState.update {
                            it.copy(
                                isAiLoading = false,
                                preview = null,
                                canUndoAi = undoStack.canUndo,
                                statusBanner = ImeStatusBanner(
                                    message = if (isArabic) "${dialect.arabicName} • $badge" else "${dialect.englishName} • $badge",
                                    isError = false,
                                    showRetryApi = result.usedApiFallback,
                                    badgeLabel = badge
                                )
                            )
                        }
                    }
                }

                is ConversionResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAiLoading = false,
                            statusBanner = ImeStatusBanner(
                                message = if (isArabic) result.arabicMessage else result.englishMessage,
                                isError = true
                            )
                        )
                    }
                }

                is ConversionResult.QuickRepliesSuccess -> {
                    _uiState.update {
                        it.copy(
                            isAiLoading = false,
                            quickReplies = result.replies
                        )
                    }
                }
            }
        }
    }

    /** Reads clipboard ONLY when user explicitly taps the Quick Reply button. */
    fun triggerQuickRepliesFromClipboard() {
        if (_uiState.value.isSensitiveField) return
        val prefs = _preferences.value
        val isArabic = prefs.appLanguage == AppLanguage.ARABIC
        val cm = clipboardManager
        val clip = runCatching { cm?.primaryClip }.getOrNull()
        val desc = clip?.description
        val safeClipText = if (clip != null && desc != null && !isSensitiveClip(desc) && clip.itemCount > 0) {
            clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
        } else {
            ""
        }
        val sourceMessage = safeClipText.ifBlank {
            _uiState.value.clipboardItems.firstOrNull()?.text.orEmpty()
        }
        if (sourceMessage.isBlank()) {
            _uiState.update {
                it.copy(
                    overlayPanel = KeyboardOverlayPanel.NONE,
                    statusBanner = ImeStatusBanner(
                        message = if (isArabic) "انسخ الرسالة التي تريد الرد عليها أولاً" else "Copy the incoming message first",
                        isError = false
                    )
                )
            }
            return
        }

        cancelAiJob()
        _uiState.update {
            it.copy(
                isAiLoading = true,
                statusBanner = null,
                preview = null,
                quickReplies = emptyList(),
                overlayPanel = KeyboardOverlayPanel.NONE
            )
        }

        activeAiJob = scope.launch {
            when (
                val result = container.conversionRepository.transform(
                    sourceText = sourceMessage,
                    action = SmartActionType.QUICK_REPLIES,
                    dialect = prefs.selectedDialect,
                    tone = prefs.selectedTone,
                    autoDiacritics = prefs.autoDiacritics,
                    bypassCache = true,
                    allowCaching = false
                )
            ) {
                is ConversionResult.QuickRepliesSuccess -> {
                    _uiState.update {
                        it.copy(
                            isAiLoading = false,
                            quickReplies = result.replies
                        )
                    }
                }
                is ConversionResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAiLoading = false,
                            statusBanner = ImeStatusBanner(
                                message = if (isArabic) result.arabicMessage else result.englishMessage,
                                isError = true
                            )
                        )
                    }
                }
                is ConversionResult.Success -> {
                    _uiState.update { it.copy(isAiLoading = false) }
                }
            }
        }
    }

    fun acceptPreview() {
        val preview = _uiState.value.preview ?: return
        val ic = inputConnectionProvider() ?: return
        val before = ic.getTextBeforeCursor(4000, 0)?.toString().orEmpty()
        val after = ic.getTextAfterCursor(4000, 0)?.toString().orEmpty()
        applyReplacement(
            transformed = preview.transformedText,
            isSelection = preview.isSelection,
            originalText = preview.originalText,
            beforeText = before,
            afterText = after
        )
        _uiState.update {
            it.copy(
                preview = null,
                canUndoAi = undoStack.canUndo
            )
        }
    }

    fun regeneratePreview() {
        val preview = _uiState.value.preview ?: return
        triggerAiAction(
            action = preview.action,
            overrideDialect = preview.dialect,
            overrideTone = preview.tone,
            bypassCache = true
        )
    }

    fun revertPreview() {
        _uiState.update { it.copy(preview = null) }
    }

    fun undoLastAiConversion() {
        val snapshot = undoStack.pop() ?: return
        restoreSnapshot(snapshot)
        val isArabic = _preferences.value.appLanguage == AppLanguage.ARABIC
        _uiState.update {
            it.copy(
                canUndoAi = undoStack.canUndo,
                statusBanner = ImeStatusBanner(
                    message = if (isArabic) "تم الرجوع للنص الأصلي" else "Restored original text",
                    isError = false
                )
            )
        }
    }

    private fun applyReplacement(
        transformed: String,
        isSelection: Boolean,
        originalText: String,
        beforeText: String,
        afterText: String
    ) {
        val ic = inputConnectionProvider() ?: return
        val fullOriginal = beforeText + afterText
        undoStack.push(
            TextSnapshot(
                text = fullOriginal,
                cursorStart = beforeText.length,
                cursorEnd = if (isSelection) beforeText.length + originalText.length else beforeText.length,
                isSelectionReplacement = isSelection
            )
        )

        ic.beginBatchEdit()
        if (isSelection && !ic.getSelectedText(0).isNullOrEmpty()) {
            ic.commitText(transformed, 1)
        } else {
            if (beforeText.isNotEmpty() || afterText.isNotEmpty()) {
                ic.deleteSurroundingText(beforeText.length, afterText.length)
            }
            ic.commitText(transformed, 1)
        }
        ic.endBatchEdit()
    }

    private fun restoreSnapshot(snapshot: TextSnapshot) {
        val ic = inputConnectionProvider() ?: return
        val currentBefore = ic.getTextBeforeCursor(4000, 0)?.toString().orEmpty()
        val currentAfter = ic.getTextAfterCursor(4000, 0)?.toString().orEmpty()
        ic.beginBatchEdit()
        if (currentBefore.isNotEmpty() || currentAfter.isNotEmpty()) {
            ic.deleteSurroundingText(currentBefore.length, currentAfter.length)
        }
        ic.commitText(snapshot.text, 1)
        val start = snapshot.cursorStart.coerceIn(0, snapshot.text.length)
        val end = snapshot.cursorEnd.coerceIn(start, snapshot.text.length)
        ic.setSelection(start, end)
        ic.endBatchEdit()
    }
}

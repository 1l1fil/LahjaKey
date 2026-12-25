package com.abdulrahman.lahjakey.ime

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.abdulrahman.lahjakey.LahjaKeyApplication
import com.abdulrahman.lahjakey.MainActivity
import com.abdulrahman.lahjakey.ime.layout.KeyboardMode
import com.abdulrahman.lahjakey.ime.ui.KeyboardRoot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * Production-grade InputMethodService hosting Jetpack Compose cleanly.
 * Implements LifecycleOwner, SavedStateRegistryOwner, and ViewModelStoreOwner
 * and attaches all three ViewTree owners on BOTH decorView and ComposeView root.
 */
class LahjaInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var controller: ImeController
    private var clipboardManager: ClipboardManager? = null
    private var speechRecognizer: SpeechRecognizer? = null

    private val primaryClipChangedListener = ClipboardManager.OnPrimaryClipChangedListener {
        if (::controller.isInitialized) {
            controller.captureClipboardIfSafe(fromListener = true)
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        moveLifecycleTo(Lifecycle.State.CREATED)

        val container = (application as LahjaKeyApplication).container
        controller = ImeController(
            context = this,
            container = container,
            scope = serviceScope,
            inputConnectionProvider = { currentInputConnection },
            editorInfoProvider = { currentInputEditorInfo },
            onSwitchIme = { switchToNextOrShowPicker() },
            onRequestVoiceInput = { startVoiceRecognition() },
            onOpenCompanionSettings = { openCompanionApp() },
            onDismissKeyboard = { requestHideSelf(0) }
        )

        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboardManager?.addPrimaryClipChangedListener(primaryClipChangedListener)
    }

    override fun onCreateInputView(): View {
        attachOwnersToWindowDecor()

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(this@LahjaInputMethodService)
            setViewTreeViewModelStoreOwner(this@LahjaInputMethodService)
            setViewTreeSavedStateRegistryOwner(this@LahjaInputMethodService)
            setContent {
                KeyboardRoot(controller = controller)
            }
        }
        return composeView
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        attachOwnersToWindowDecor()
        moveLifecycleTo(Lifecycle.State.STARTED)
        val canSwitch = runCatching { shouldOfferSwitchingToNextInputMethod() }.getOrDefault(true)
        controller.onStartInputView(info, canSwitch)
        controller.captureClipboardIfSafe()
    }

    override fun onWindowShown() {
        super.onWindowShown()
        attachOwnersToWindowDecor()
        moveLifecycleTo(Lifecycle.State.RESUMED)
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        stopInlineSpeechRecognizer()
        controller.onWindowHidden()
        moveLifecycleTo(Lifecycle.State.CREATED)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        stopInlineSpeechRecognizer()
        controller.onFinishInputView()
        moveLifecycleTo(Lifecycle.State.STARTED)
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onDestroy() {
        stopInlineSpeechRecognizer()
        clipboardManager?.removePrimaryClipChangedListener(primaryClipChangedListener)
        if (::controller.isInitialized) {
            controller.onFinishInputView()
        }
        serviceScope.cancel()
        moveLifecycleTo(Lifecycle.State.DESTROYED)
        store.clear()
        super.onDestroy()
    }

    private fun attachOwnersToWindowDecor() {
        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }
    }

    private fun moveLifecycleTo(target: Lifecycle.State) {
        val current = lifecycleRegistry.currentState
        if (current == Lifecycle.State.DESTROYED || current == target) return
        if (current == Lifecycle.State.INITIALIZED && target == Lifecycle.State.DESTROYED) {
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
        }
        lifecycleRegistry.currentState = target
    }

    private fun switchToNextOrShowPicker() {
        val switched = runCatching { switchToNextInputMethod(false) }.getOrDefault(false)
        if (!switched) {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        }
    }

    private fun openCompanionApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        runCatching { startActivity(intent) }
    }

    private fun startVoiceRecognition() {
        val langTag = if (controller.uiState.value.lastLetterMode == KeyboardMode.ENGLISH) "en-US" else "ar-IQ"
        val hasMicPerm = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (hasMicPerm && SpeechRecognizer.isRecognitionAvailable(this)) {
            stopInlineSpeechRecognizer()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    controller.setVoiceListening(true)
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    controller.setVoiceListening(false)
                }
                override fun onError(error: Int) {
                    controller.setVoiceListening(false)
                    stopInlineSpeechRecognizer()
                }
                override fun onResults(results: Bundle?) {
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!spoken.isNullOrBlank()) {
                        controller.commitVoiceText(spoken)
                    }
                    controller.setVoiceListening(false)
                    stopInlineSpeechRecognizer()
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            }
            runCatching {
                recognizer.startListening(intent)
            }.onFailure {
                controller.setVoiceListening(false)
                launchVoiceFallbackActivity(langTag)
            }
        } else {
            launchVoiceFallbackActivity(langTag)
        }
    }

    private fun launchVoiceFallbackActivity(langTag: String) {
        val intent = Intent(this, VoiceInputActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(VoiceInputActivity.EXTRA_LANGUAGE_TAG, langTag)
        }
        runCatching { startActivity(intent) }
    }

    private fun stopInlineSpeechRecognizer() {
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }
}

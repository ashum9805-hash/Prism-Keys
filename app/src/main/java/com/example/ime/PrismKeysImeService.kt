package com.example.ime

import android.content.ClipDescription
import android.content.Intent
import android.graphics.Bitmap
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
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
import com.example.configureAppCheck
import com.example.keyboard.emoji.EmojiMixerEngine
import com.example.keyboard.ui.KeyboardInputBridge
import com.example.keyboard.ui.KeyboardSessionController
import com.example.keyboard.ui.PrismKeyboardView
import com.example.ui.theme.PrismKeysTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

private const val IME_TAG = "PrismKeysImeService"

class PrismKeysImeService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var controller: KeyboardSessionController

    override fun onCreate() {
        super.onCreate()
        configureAppCheck(this, null)
        if (lifecycleRegistry.currentState == Lifecycle.State.INITIALIZED) {
            savedStateRegistryController.performRestore(null)
            moveToLifecycleState(Lifecycle.State.CREATED)
        }

        controller = KeyboardSessionController(
            context = this,
            scope = serviceScope,
            bridge = object : KeyboardInputBridge {
                override fun commitText(text: String) {
                    runInputSafely { currentInputConnection?.commitText(text, 1) }
                }

                override fun setComposingText(text: String) {
                    runInputSafely { currentInputConnection?.setComposingText(text, 1) }
                }

                override fun finishComposingText() {
                    runInputSafely { currentInputConnection?.finishComposingText() }
                }

                override fun deleteBackward(count: Int) {
                    runInputSafely {
                        val ic = currentInputConnection ?: return@runInputSafely
                        val selected = ic.getSelectedText(0)
                        if (!selected.isNullOrEmpty()) {
                            ic.commitText("", 1)
                        } else {
                            ic.deleteSurroundingText(count, 0)
                        }
                    }
                }

                override fun getTextBeforeCursor(maxChars: Int): String {
                    return runInputSafely {
                        currentInputConnection?.getTextBeforeCursor(maxChars, 0)?.toString()
                    }.orEmpty()
                }

                override fun getSelectedOrComposingText(): String? {
                    return runInputSafely {
                        val ic = currentInputConnection ?: return@runInputSafely null
                        val selected = ic.getSelectedText(0)?.toString()
                        if (!selected.isNullOrBlank()) return@runInputSafely selected
                        ic.getTextBeforeCursor(500, 0)?.toString()
                    }
                }

                override fun moveCursorBy(delta: Int) {
                    moveCursorStep(delta, select = false)
                }

                override fun moveCursorStep(delta: Int, select: Boolean) {
                    runInputSafely {
                        val ic = currentInputConnection ?: return@runInputSafely
                        val keyCode = if (delta > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
                        val meta = if (select) KeyEvent.META_SHIFT_ON else 0
                        ic.sendKeyEvent(KeyEvent(0L, 0L, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
                        ic.sendKeyEvent(KeyEvent(0L, 0L, KeyEvent.ACTION_UP, keyCode, 0, meta))
                    }
                }

                override fun moveCursorVertical(direction: Int, select: Boolean) {
                    runInputSafely {
                        val ic = currentInputConnection ?: return@runInputSafely
                        val keyCode = if (direction < 0) KeyEvent.KEYCODE_DPAD_UP else KeyEvent.KEYCODE_DPAD_DOWN
                        val meta = if (select) KeyEvent.META_SHIFT_ON else 0
                        ic.sendKeyEvent(KeyEvent(0L, 0L, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
                        ic.sendKeyEvent(KeyEvent(0L, 0L, KeyEvent.ACTION_UP, keyCode, 0, meta))
                    }
                }

                override fun moveCursorWord(direction: Int, select: Boolean) {
                    runInputSafely {
                        val ic = currentInputConnection ?: return@runInputSafely
                        val keyCode = if (direction > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
                        val meta = KeyEvent.META_CTRL_ON or (if (select) KeyEvent.META_SHIFT_ON else 0)
                        ic.sendKeyEvent(KeyEvent(0L, 0L, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
                        ic.sendKeyEvent(KeyEvent(0L, 0L, KeyEvent.ACTION_UP, keyCode, 0, meta))
                    }
                }

                override fun moveCursorLineEdge(toEnd: Boolean, select: Boolean) {
                    runInputSafely {
                        val ic = currentInputConnection ?: return@runInputSafely
                        val keyCode = if (toEnd) KeyEvent.KEYCODE_MOVE_END else KeyEvent.KEYCODE_MOVE_HOME
                        val meta = if (select) KeyEvent.META_SHIFT_ON else 0
                        ic.sendKeyEvent(KeyEvent(0L, 0L, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
                        ic.sendKeyEvent(KeyEvent(0L, 0L, KeyEvent.ACTION_UP, keyCode, 0, meta))
                    }
                }

                override fun selectAllText() {
                    runInputSafely { currentInputConnection?.performContextMenuAction(android.R.id.selectAll) }
                }

                override fun cutSelection(): String? {
                    return runInputSafely {
                        val ic = currentInputConnection ?: return@runInputSafely null
                        val selected = ic.getSelectedText(0)?.toString()
                        ic.performContextMenuAction(android.R.id.cut)
                        selected?.takeIf { it.isNotEmpty() }
                    }
                }

                override fun copySelection(): String? {
                    return runInputSafely {
                        val ic = currentInputConnection ?: return@runInputSafely null
                        val selected = ic.getSelectedText(0)?.toString()
                        ic.performContextMenuAction(android.R.id.copy)
                        selected?.takeIf { it.isNotEmpty() }
                    }
                }

                override fun replaceTargetText(original: String, replacement: String) {
                    runInputSafely {
                        val ic = currentInputConnection ?: return@runInputSafely
                        val selected = ic.getSelectedText(0)
                        if (!selected.isNullOrEmpty()) {
                            ic.commitText(replacement, 1)
                            return@runInputSafely
                        }
                        if (original.isNotEmpty()) {
                            val before = ic.getTextBeforeCursor(original.length + 12, 0)?.toString().orEmpty()
                            if (before.endsWith(original)) {
                                ic.deleteSurroundingText(original.length, 0)
                            }
                        }
                        ic.commitText(replacement, 1)
                    }
                }

                override fun performEnter() {
                    runInputSafely {
                        val ic = currentInputConnection ?: return@runInputSafely
                        val info = currentInputEditorInfo
                        val actionId = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
                        val isMultiLine = (info?.inputType ?: 0) and EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE != 0
                        if (!isMultiLine && actionId != EditorInfo.IME_ACTION_NONE && actionId != EditorInfo.IME_ACTION_UNSPECIFIED) {
                            ic.performEditorAction(actionId)
                        } else {
                            ic.commitText("\n", 1)
                        }
                    }
                }

                override fun commitSticker(bitmap: Bitmap, fallbackEmoji: String, label: String) {
                    runInputSafely {
                        val ic = currentInputConnection ?: return@runInputSafely
                        val info = currentInputEditorInfo ?: return@runInputSafely
                        val supportedMimes = EditorInfoCompat.getContentMimeTypes(info)
                        val acceptsPng = supportedMimes.any {
                            ClipDescription.compareMimeTypes(it, "image/png") ||
                                ClipDescription.compareMimeTypes(it, "image/*")
                        }
                        if (!acceptsPng) {
                            ic.commitText(fallbackEmoji, 1)
                            Toast.makeText(
                                this@PrismKeysImeService,
                                "App doesn't accept image stickers — sent emoji mix!",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@runInputSafely
                        }

                        val uri = EmojiMixerEngine.saveStickerAndGetUri(this@PrismKeysImeService, bitmap)
                        val contentInfo = InputContentInfoCompat(
                            uri,
                            ClipDescription(label, arrayOf("image/png")),
                            null
                        )
                        var flags = 0
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                            flags = flags or InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
                        }
                        val committed = InputConnectionCompat.commitContent(ic, info, contentInfo, flags, null)
                        if (!committed) {
                            ic.commitText(fallbackEmoji, 1)
                        }
                    }
                }

                override fun switchToNextSystemIme() {
                    runInputSafely { switchToNextInputMethod(false) }
                }

                override fun canSwitchSystemIme(): Boolean {
                    return runInputSafely { shouldOfferSwitchingToNextInputMethod() } ?: false
                }

                override fun requestVoicePermissionIfNeeded(): Boolean {
                    return runInputSafely {
                        val intent = Intent(this@PrismKeysImeService, VoicePermissionActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        startActivity(intent)
                        true
                    } ?: false
                }
            }
        )
    }

    override fun onCreateInputView(): View {
        attachTreeOwnersToWindow()

        val composeView = ComposeView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            attachTreeOwners(this)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                PrismKeysTheme {
                    PrismKeyboardView(controller = controller)
                }
            }
        }

        return FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            attachTreeOwners(this)
            addView(composeView)
        }
    }

    override fun onWindowShown() {
        super.onWindowShown()
        attachTreeOwnersToWindow()
        if (!lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            moveToLifecycleState(Lifecycle.State.STARTED)
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        attachTreeOwnersToWindow()
        moveToLifecycleState(Lifecycle.State.RESUMED)
        controller.resetComposingForNewField(resetTransientPanel = !restarting)
        controller.syncFromSystemClipboard()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        if (::controller.isInitialized) {
            controller.onSessionPaused()
        }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            moveToLifecycleState(Lifecycle.State.STARTED)
        }
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        if (::controller.isInitialized) {
            controller.onSessionPaused()
        }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            moveToLifecycleState(Lifecycle.State.CREATED)
        }
    }

    override fun onDestroy() {
        moveToLifecycleState(Lifecycle.State.DESTROYED)
        if (::controller.isInitialized) {
            controller.dispose()
        }
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun attachTreeOwnersToWindow() {
        window?.window?.decorView?.let { decor ->
            attachTreeOwners(decor)
            decor.findViewById<View>(android.R.id.content)?.let(::attachTreeOwners)
        }
    }

    private fun attachTreeOwners(view: View) {
        view.setViewTreeLifecycleOwner(this)
        view.setViewTreeViewModelStoreOwner(this)
        view.setViewTreeSavedStateRegistryOwner(this)
    }

    private fun moveToLifecycleState(target: Lifecycle.State) {
        val current = lifecycleRegistry.currentState
        if (current == Lifecycle.State.DESTROYED || current == target) return
        try {
            lifecycleRegistry.currentState = target
        } catch (t: Throwable) {
            Log.w(IME_TAG, "Skipped invalid lifecycle transition $current -> $target", t)
        }
    }

    private inline fun <T> runInputSafely(block: () -> T): T? {
        return try {
            block()
        } catch (t: Throwable) {
            Log.w(IME_TAG, "IME bridge call failed safely", t)
            null
        }
    }
}

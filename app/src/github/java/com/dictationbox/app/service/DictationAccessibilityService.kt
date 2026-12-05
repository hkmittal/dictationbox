package com.dictationbox.app.service

import android.accessibilityservice.AccessibilityService
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class DictationAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "DictationAccService"
    }

    private val serviceScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main)

    private var injectionJob: kotlinx.coroutines.Job? = null

    /** Android's own screenshot: saved to Screenshots, with the usual preview. Needs Android 9+. */
    private fun takeScreenshot() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.P) return
        val ok = performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
        Log.i(TAG, "Screenshot requested from the bubble (ok=$ok)")
    }

    private fun handleInjection(request: InjectionRequest) {
        if (request.text.isBlank()) return
        Log.d(TAG, "Injection request received (${request.text.length} chars)")
        injectTextIntoFocusedField(request.text)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "DictationAccessibilityService connected.")
        injectionJob?.cancel()
        injectionJob = serviceScope.launch {
            launch { InjectionBus.requests.collect { handleInjection(it) } }
            launch { ScreenshotBus.requests.collect { takeScreenshot() } }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Nothing to do per event: the focused field is found when a dictation arrives.
    }

    override fun onInterrupt() {
        Log.w(TAG, "DictationAccessibilityService interrupted.")
    }

    override fun onDestroy() {
        injectionJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    /**
     * Inserts [text] at the cursor of the focused editable field (replacing any selection),
     * keeping whatever the user had already typed. Falls back to paste, which also inserts at the cursor.
     */
    private fun injectTextIntoFocusedField(text: String) {
        val targetNode = findFocusedEditableNode()

        if (targetNode == null) {
            Log.e(TAG, "No focused editable text field found!")
            return
        }

        // Current content; a visible hint is not real content.
        val showingHint = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && targetNode.isShowingHintText
        val existing = if (showingHint) "" else targetNode.text?.toString().orEmpty()
        val insertion = TextInsertion.insert(existing, targetNode.textSelectionStart, targetNode.textSelectionEnd, text)
        val newText = insertion.newText
        val cursor = insertion.cursor

        val setArgs = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, newText)
        }
        val setSuccess = targetNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, setArgs)

        if (setSuccess) {
            val selArgs = Bundle().apply {
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, cursor)
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, cursor)
            }
            targetNode.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, selArgs)
            Log.i(TAG, "Inserted text at cursor via ACTION_SET_TEXT")
        } else {
            Log.w(TAG, "ACTION_SET_TEXT failed or unsupported. Attempting ACTION_PASTE fallback...")
            fallbackPasteText(targetNode, insertion.inserted)
        }

        targetNode.recycle()
    }

    private fun findFocusedEditableNode(): AccessibilityNodeInfo? {
        // Try finding focused input node first
        val focusedNode = findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (focusedNode != null && (focusedNode.isEditable || focusedNode.isFocused)) {
            return focusedNode
        }

        // Fallback: inspect root node of active window
        val rootNode = rootInActiveWindow ?: return null
        return searchEditableInTree(rootNode)
    }

    private fun searchEditableInTree(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isFocused && node.isEditable) {
            return node
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val result = searchEditableInTree(child)
            if (result != null) {
                return result
            }
            child.recycle()
        }
        return null
    }

    /** Pastes at the cursor, then puts back whatever the user had on the clipboard. */
    private fun fallbackPasteText(node: AccessibilityNodeInfo, text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val previous = clipboard.primaryClip
        clipboard.setPrimaryClip(ClipData.newPlainText("DictationBox", text))
        val pasteSuccess = node.performAction(AccessibilityNodeInfo.ACTION_PASTE)
        if (pasteSuccess) Log.i(TAG, "Inserted text via ACTION_PASTE") else Log.e(TAG, "ACTION_PASTE also failed for node.")
        if (previous != null) clipboard.setPrimaryClip(previous)
    }
}

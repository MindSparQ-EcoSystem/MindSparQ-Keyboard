package com.example.ime

import android.content.ClipboardManager
import android.content.Context
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Abstraction over Android InputConnection and Live Preview text fields so the
 * keyboard engine behaves identically inside external apps and the in-app studio.
 */
interface KeyboardActionBridge {
    fun commitText(text: String)
    fun setComposingText(text: String)
    fun finishComposingText()
    fun deleteLastGrapheme()
    fun deleteLastWord()
    fun deleteLastSentence()
    fun moveCursorBy(delta: Int)
    fun sendEnter(action: ImeEnterAction = ImeEnterAction.ENTER)
    fun selectAll()
    fun cutSelected()
    fun copySelected()
    fun pasteText(fallbackText: String? = null)
    fun editorAcceptsGif(): Boolean
    fun commitGifUri(uri: android.net.Uri, label: String): Boolean
    fun getTextBeforeCursor(maxChars: Int = 200): String
    fun getSelectedOrCurrentText(): String
    fun replaceSelectedOrComposing(replacement: String, replaceWholeSentenceIfNone: Boolean = false)
    fun canUndo(): Boolean
    fun undo()
    fun canRedo(): Boolean
    fun redo()
}

class ImeInputConnectionBridge(
    private val context: Context,
    private val inputConnectionProvider: () -> InputConnection?,
    private val editorInfoProvider: () -> EditorInfo?,
    private val onSwitchToNextIme: () -> Unit
) : KeyboardActionBridge {

    private var composingLength: Int = 0
    private var lastSnapshotBeforeEdit: String? = null
    private var redoSnapshot: String? = null

    override fun commitText(text: String) {
        val ic = inputConnectionProvider() ?: return
        ic.beginBatchEdit()
        ic.commitText(text, 1)
        composingLength = 0
        ic.endBatchEdit()
    }

    override fun setComposingText(text: String) {
        val ic = inputConnectionProvider() ?: return
        ic.setComposingText(text, 1)
        composingLength = text.length
    }

    override fun finishComposingText() {
        val ic = inputConnectionProvider() ?: return
        ic.finishComposingText()
        composingLength = 0
    }

    override fun deleteLastGrapheme() {
        val ic = inputConnectionProvider() ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            composingLength = 0
            return
        }
        val before = ic.getTextBeforeCursor(32, 0) ?: ""
        if (before.isEmpty()) return
        val len = TextEditingEngine.singleGraphemeDeleteLength(before).coerceAtLeast(1)
        ic.deleteSurroundingText(len, 0)
        composingLength = (composingLength - len).coerceAtLeast(0)
    }

    override fun deleteLastWord() {
        val ic = inputConnectionProvider() ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            lastSnapshotBeforeEdit = selected.toString()
            ic.commitText("", 1)
            composingLength = 0
            return
        }
        val before = ic.getTextBeforeCursor(160, 0) ?: ""
        if (before.isEmpty()) return
        val len = TextEditingEngine.lastWordDeleteLength(before)
        if (len > 0) {
            lastSnapshotBeforeEdit = before.toString()
            ic.beginBatchEdit()
            ic.finishComposingText()
            ic.deleteSurroundingText(len, 0)
            composingLength = 0
            ic.endBatchEdit()
        }
    }

    override fun deleteLastSentence() {
        val ic = inputConnectionProvider() ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            lastSnapshotBeforeEdit = selected.toString()
            ic.commitText("", 1)
            composingLength = 0
            return
        }
        val before = ic.getTextBeforeCursor(400, 0) ?: ""
        if (before.isEmpty()) return
        val len = TextEditingEngine.lastSentenceDeleteLength(before)
        if (len > 0) {
            lastSnapshotBeforeEdit = before.toString()
            ic.beginBatchEdit()
            ic.finishComposingText()
            ic.deleteSurroundingText(len, 0)
            composingLength = 0
            ic.endBatchEdit()
        }
    }

    override fun moveCursorBy(delta: Int) {
        if (delta == 0) return
        val ic = inputConnectionProvider() ?: return
        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)
        if (extracted != null && extracted.selectionStart >= 0) {
            val totalLen = extracted.text?.length ?: 0
            val newPos = (extracted.selectionStart + delta).coerceIn(0, totalLen)
            ic.setSelection(newPos, newPos)
        } else {
            val keyCode = if (delta < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
            repeat(kotlin.math.abs(delta).coerceAtMost(10)) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            }
        }
    }

    override fun sendEnter(action: ImeEnterAction) {
        val ic = inputConnectionProvider() ?: return
        ic.finishComposingText()
        composingLength = 0
        val ei = editorInfoProvider()
        val imeAction = when (action) {
            ImeEnterAction.SEARCH -> EditorInfo.IME_ACTION_SEARCH
            ImeEnterAction.SEND -> EditorInfo.IME_ACTION_SEND
            ImeEnterAction.GO -> EditorInfo.IME_ACTION_GO
            ImeEnterAction.NEXT -> EditorInfo.IME_ACTION_NEXT
            ImeEnterAction.DONE -> EditorInfo.IME_ACTION_DONE
            ImeEnterAction.ENTER -> EditorInfo.IME_ACTION_UNSPECIFIED
        }
        val multiLine = ei != null &&
            (ei.inputType and android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0 &&
            action == ImeEnterAction.ENTER
        if (!multiLine && imeAction != EditorInfo.IME_ACTION_UNSPECIFIED && ic.performEditorAction(imeAction)) {
            return
        }
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
    }

    override fun selectAll() {
        val ic = inputConnectionProvider() ?: return
        ic.performContextMenuAction(android.R.id.selectAll)
    }

    override fun cutSelected() {
        val ic = inputConnectionProvider() ?: return
        ic.performContextMenuAction(android.R.id.cut)
    }

    override fun copySelected() {
        val ic = inputConnectionProvider() ?: return
        ic.performContextMenuAction(android.R.id.copy)
    }

    override fun pasteText(fallbackText: String?) {
        val ic = inputConnectionProvider() ?: return
        if (!ic.performContextMenuAction(android.R.id.paste) && !fallbackText.isNullOrEmpty()) {
            commitText(fallbackText)
        }
    }

    override fun editorAcceptsGif(): Boolean {
        val ei = editorInfoProvider() ?: return false
        val mimes = androidx.core.view.inputmethod.EditorInfoCompat.getContentMimeTypes(ei)
        return mimes.any { it.equals("image/gif", ignoreCase = true) || it.equals("image/*", ignoreCase = true) }
    }

    override fun commitGifUri(uri: android.net.Uri, label: String): Boolean {
        val ic = inputConnectionProvider() ?: return false
        val ei = editorInfoProvider() ?: return false
        if (!editorAcceptsGif()) return false
        return runCatching {
            val info = androidx.core.view.inputmethod.InputContentInfoCompat(
                uri,
                android.content.ClipDescription(label, arrayOf("image/gif")),
                null
            )
            androidx.core.view.inputmethod.InputConnectionCompat.commitContent(
                ic,
                ei,
                info,
                androidx.core.view.inputmethod.InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
                null
            )
        }.getOrDefault(false)
    }

    override fun getTextBeforeCursor(maxChars: Int): String {
        val ic = inputConnectionProvider() ?: return ""
        return ic.getTextBeforeCursor(maxChars, 0)?.toString().orEmpty()
    }

    override fun getSelectedOrCurrentText(): String {
        val ic = inputConnectionProvider() ?: return ""
        val selected = ic.getSelectedText(0)?.toString().orEmpty()
        if (selected.isNotBlank()) return selected
        return getTextBeforeCursor(400)
    }

    override fun replaceSelectedOrComposing(replacement: String, replaceWholeSentenceIfNone: Boolean) {
        val ic = inputConnectionProvider() ?: return
        ic.beginBatchEdit()
        val selected = ic.getSelectedText(0)?.toString().orEmpty()
        if (selected.isNotEmpty()) {
            lastSnapshotBeforeEdit = selected
            redoSnapshot = replacement
            ic.commitText(replacement, 1)
        } else if (replaceWholeSentenceIfNone) {
            val before = ic.getTextBeforeCursor(400, 0)?.toString().orEmpty()
            if (before.isNotEmpty()) {
                lastSnapshotBeforeEdit = before
                redoSnapshot = replacement
                ic.deleteSurroundingText(before.length, 0)
            }
            ic.commitText(replacement, 1)
        } else {
            lastSnapshotBeforeEdit = null
            ic.commitText(replacement, 1)
        }
        composingLength = 0
        ic.endBatchEdit()
    }

    override fun canUndo(): Boolean = lastSnapshotBeforeEdit != null

    override fun undo() {
        val ic = inputConnectionProvider() ?: return
        val prev = lastSnapshotBeforeEdit
        if (prev != null) {
            val before = ic.getTextBeforeCursor(1000, 0)?.toString().orEmpty()
            redoSnapshot = before
            if (before.isNotEmpty()) {
                ic.beginBatchEdit()
                ic.deleteSurroundingText(before.length, 0)
                ic.commitText(prev, 1)
                ic.endBatchEdit()
            } else {
                ic.commitText(prev, 1)
            }
            lastSnapshotBeforeEdit = null
        } else {
            ic.performContextMenuAction(android.R.id.undo)
        }
    }

    override fun canRedo(): Boolean = redoSnapshot != null

    override fun redo() {
        val ic = inputConnectionProvider() ?: return
        val next = redoSnapshot
        if (next != null) {
            val before = ic.getTextBeforeCursor(1000, 0)?.toString().orEmpty()
            lastSnapshotBeforeEdit = before
            ic.beginBatchEdit()
            if (before.isNotEmpty()) ic.deleteSurroundingText(before.length, 0)
            ic.commitText(next, 1)
            ic.endBatchEdit()
            redoSnapshot = null
        } else {
            ic.performContextMenuAction(android.R.id.redo)
        }
    }

    fun switchToNextSystemIme() = onSwitchToNextIme()
}

class PreviewInputBridge(initialText: String = "Tap keys below to test.") : KeyboardActionBridge {
    private val _textFieldValue = MutableStateFlow(
        TextFieldValue(text = initialText, selection = TextRange(initialText.length))
    )
    val textFieldValue: StateFlow<TextFieldValue> = _textFieldValue.asStateFlow()

    private var composingRange: TextRange? = null
    private val undoStack: ArrayDeque<TextFieldValue> = ArrayDeque()
    private val redoStack: ArrayDeque<TextFieldValue> = ArrayDeque()
    private var localClipboardBuffer: String = ""

    fun updateFromExternalField(value: TextFieldValue) {
        _textFieldValue.value = value
    }

    private fun pushUndo() {
        undoStack.addLast(_textFieldValue.value)
        if (undoStack.size > 30) undoStack.removeFirst()
        redoStack.clear()
    }

    override fun commitText(text: String) {
        pushUndo()
        val current = _textFieldValue.value
        val activeRange = composingRange ?: current.selection
        val start = activeRange.min.coerceIn(0, current.text.length)
        val end = activeRange.max.coerceIn(start, current.text.length)
        val nextText = current.text.replaceRange(start, end, text)
        val nextCursor = start + text.length
        composingRange = null
        _textFieldValue.value = TextFieldValue(nextText, TextRange(nextCursor))
    }

    override fun setComposingText(text: String) {
        val current = _textFieldValue.value
        val activeRange = composingRange ?: current.selection
        val start = activeRange.min.coerceIn(0, current.text.length)
        val end = activeRange.max.coerceIn(start, current.text.length)
        val nextText = current.text.replaceRange(start, end, text)
        val nextCursor = start + text.length
        composingRange = TextRange(start, nextCursor)
        _textFieldValue.value = TextFieldValue(nextText, TextRange(nextCursor))
    }

    override fun finishComposingText() {
        composingRange = null
    }

    override fun deleteLastGrapheme() {
        pushUndo()
        val current = _textFieldValue.value
        val sel = current.selection
        if (!sel.collapsed) {
            val start = sel.min.coerceIn(0, current.text.length)
            val end = sel.max.coerceIn(start, current.text.length)
            val nextText = current.text.removeRange(start, end)
            composingRange = null
            _textFieldValue.value = TextFieldValue(nextText, TextRange(start))
            return
        }
        val cursor = sel.start.coerceIn(0, current.text.length)
        if (cursor == 0) return
        val before = current.text.substring(0, cursor)
        val delLen = TextEditingEngine.singleGraphemeDeleteLength(before).coerceAtLeast(1)
        val start = (cursor - delLen).coerceAtLeast(0)
        val nextText = current.text.removeRange(start, cursor)
        composingRange = composingRange?.let {
            if (it.start <= start) TextRange(it.start, start) else null
        }
        _textFieldValue.value = TextFieldValue(nextText, TextRange(start))
    }

    override fun deleteLastWord() {
        pushUndo()
        val current = _textFieldValue.value
        val sel = current.selection
        if (!sel.collapsed) {
            val start = sel.min.coerceIn(0, current.text.length)
            val end = sel.max.coerceIn(start, current.text.length)
            composingRange = null
            _textFieldValue.value = TextFieldValue(current.text.removeRange(start, end), TextRange(start))
            return
        }
        val cursor = sel.start.coerceIn(0, current.text.length)
        if (cursor == 0) return
        val before = current.text.substring(0, cursor)
        val delLen = TextEditingEngine.lastWordDeleteLength(before).coerceAtLeast(1)
        val start = (cursor - delLen).coerceAtLeast(0)
        composingRange = null
        _textFieldValue.value = TextFieldValue(current.text.removeRange(start, cursor), TextRange(start))
    }

    override fun deleteLastSentence() {
        pushUndo()
        val current = _textFieldValue.value
        val sel = current.selection
        if (!sel.collapsed) {
            val start = sel.min.coerceIn(0, current.text.length)
            val end = sel.max.coerceIn(start, current.text.length)
            composingRange = null
            _textFieldValue.value = TextFieldValue(current.text.removeRange(start, end), TextRange(start))
            return
        }
        val cursor = sel.start.coerceIn(0, current.text.length)
        if (cursor == 0) return
        val before = current.text.substring(0, cursor)
        val delLen = TextEditingEngine.lastSentenceDeleteLength(before).coerceAtLeast(1)
        val start = (cursor - delLen).coerceAtLeast(0)
        composingRange = null
        _textFieldValue.value = TextFieldValue(current.text.removeRange(start, cursor), TextRange(start))
    }

    override fun moveCursorBy(delta: Int) {
        val current = _textFieldValue.value
        val next = (current.selection.start + delta).coerceIn(0, current.text.length)
        composingRange = null
        _textFieldValue.value = current.copy(selection = TextRange(next))
    }

    override fun sendEnter(action: ImeEnterAction) = commitText("\n")

    override fun selectAll() {
        val current = _textFieldValue.value
        _textFieldValue.value = current.copy(selection = TextRange(0, current.text.length))
    }

    override fun cutSelected() {
        val current = _textFieldValue.value
        val sel = current.selection
        if (sel.collapsed) return
        localClipboardBuffer = current.text.substring(sel.min, sel.max)
        pushUndo()
        val next = current.text.removeRange(sel.min, sel.max)
        composingRange = null
        _textFieldValue.value = TextFieldValue(next, TextRange(sel.min))
    }

    override fun copySelected() {
        val current = _textFieldValue.value
        val sel = current.selection
        localClipboardBuffer = if (!sel.collapsed) {
            current.text.substring(sel.min, sel.max)
        } else {
            current.text
        }
    }

    override fun pasteText(fallbackText: String?) {
        val text = fallbackText?.takeIf { it.isNotEmpty() } ?: localClipboardBuffer
        if (text.isNotEmpty()) commitText(text)
    }

    override fun editorAcceptsGif(): Boolean = false

    override fun commitGifUri(uri: android.net.Uri, label: String): Boolean = false

    override fun getTextBeforeCursor(maxChars: Int): String {
        val current = _textFieldValue.value
        val cursor = current.selection.start.coerceIn(0, current.text.length)
        val start = (cursor - maxChars).coerceAtLeast(0)
        return current.text.substring(start, cursor)
    }

    override fun getSelectedOrCurrentText(): String {
        val current = _textFieldValue.value
        val sel = current.selection
        return if (!sel.collapsed) {
            current.text.substring(sel.min, sel.max)
        } else {
            current.text
        }
    }

    override fun replaceSelectedOrComposing(replacement: String, replaceWholeSentenceIfNone: Boolean) {
        pushUndo()
        val current = _textFieldValue.value
        val sel = current.selection
        if (!sel.collapsed) {
            val next = current.text.replaceRange(sel.min, sel.max, replacement)
            _textFieldValue.value = TextFieldValue(next, TextRange(sel.min + replacement.length))
        } else if (replaceWholeSentenceIfNone) {
            _textFieldValue.value = TextFieldValue(replacement, TextRange(replacement.length))
        } else {
            commitText(replacement)
        }
        composingRange = null
    }

    override fun canUndo(): Boolean = undoStack.isNotEmpty()

    override fun undo() {
        if (undoStack.isNotEmpty()) {
            redoStack.addLast(_textFieldValue.value)
            _textFieldValue.value = undoStack.removeLast()
            composingRange = null
        }
    }

    override fun canRedo(): Boolean = redoStack.isNotEmpty()

    override fun redo() {
        if (redoStack.isNotEmpty()) {
            undoStack.addLast(_textFieldValue.value)
            _textFieldValue.value = redoStack.removeLast()
            composingRange = null
        }
    }
}

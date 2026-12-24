package com.mindsparq.keyboard.ime

import android.content.Context
import android.net.Uri
import android.text.InputType
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Abstraction over Android InputConnection and Live Preview text fields so the
 * keyboard engine behaves identically inside external apps and the in-app studio,
 * with strict cursor-position safety when editing in the middle of text.
 */
interface KeyboardActionBridge {
    val selectionResetSignal: StateFlow<Int>
    fun commitText(text: String)
    fun setComposingText(text: String)
    fun finishComposingText()
    fun deleteLastGrapheme()
    fun deleteForwardGrapheme()
    fun deleteLastWord()
    fun deleteLastSentence()
    fun moveCursorBy(delta: Int)
    fun moveCursorByWord(direction: Int)
    fun moveCursorToLineStart()
    fun moveCursorToLineEnd()
    fun sendEnter(action: ImeEnterAction = ImeEnterAction.ENTER)
    fun selectAll()
    fun cutSelected()
    fun copySelected()
    fun pasteText(fallbackText: String? = null)
    fun editorAcceptsGif(): Boolean
    fun commitGifUri(uri: Uri, label: String): Boolean
    fun getTextBeforeCursor(maxChars: Int = 200): String
    fun getTextAfterCursor(maxChars: Int = 200): String
    fun getSelectedOrCurrentText(): String
    fun replaceSelectedOrComposing(replacement: String, replaceWholeSentenceIfNone: Boolean = false)
    fun canUndo(): Boolean
    fun undo()
    fun canRedo(): Boolean
    fun redo()
}

private data class SurgicalUndoEntry(
    val deletedText: String,
    val insertedText: String
)

class ImeInputConnectionBridge(
    private val context: Context,
    private val inputConnectionProvider: () -> InputConnection?,
    private val editorInfoProvider: () -> EditorInfo?,
    private val onSwitchToNextIme: () -> Unit
) : KeyboardActionBridge {

    private val _selectionResetSignal = MutableStateFlow(0)
    override val selectionResetSignal: StateFlow<Int> = _selectionResetSignal.asStateFlow()

    private var isComposingActive: Boolean = false
    private var composingLength: Int = 0
    private var lastSelfEditAtMs: Long = 0L
    private var lastUndoEntry: SurgicalUndoEntry? = null
    private var lastRedoEntry: SurgicalUndoEntry? = null

    private fun markSelfEdit() {
        lastSelfEditAtMs = System.currentTimeMillis()
    }

    /**
     * Called from InputMethodService.onUpdateSelection so tapping anywhere in the middle
     * of text immediately clears stale composing state instead of jumping back to the end.
     */
    fun onExternalSelectionChanged(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        val elapsedSinceSelfEdit = System.currentTimeMillis() - lastSelfEditAtMs
        val selectionActuallyChanged = oldSelStart != newSelStart || oldSelEnd != newSelEnd

        if (isComposingActive) {
            val lostComposingSpan = candidatesStart == -1 && candidatesEnd == -1
            val cursorLeftComposingEnd = candidatesStart >= 0 &&
                (newSelStart != candidatesEnd || newSelEnd != candidatesEnd)
            if (lostComposingSpan || cursorLeftComposingEnd) {
                if (elapsedSinceSelfEdit >= 60L || cursorLeftComposingEnd) {
                    if (cursorLeftComposingEnd) {
                        inputConnectionProvider()?.finishComposingText()
                    }
                    isComposingActive = false
                    composingLength = 0
                    _selectionResetSignal.value += 1
                }
            }
        } else if (selectionActuallyChanged && elapsedSinceSelfEdit > 160L) {
            // User tapped somewhere else or moved cursor externally -> clear stale glide/composing UI state
            _selectionResetSignal.value += 1
        }
    }

    fun resetSessionState() {
        isComposingActive = false
        composingLength = 0
        lastUndoEntry = null
        lastRedoEntry = null
        _selectionResetSignal.value += 1
    }

    override fun commitText(text: String) {
        val ic = inputConnectionProvider() ?: return
        markSelfEdit()
        ic.beginBatchEdit()
        ic.commitText(text, 1)
        isComposingActive = false
        composingLength = 0
        ic.endBatchEdit()
    }

    override fun setComposingText(text: String) {
        val ic = inputConnectionProvider() ?: return
        markSelfEdit()
        ic.setComposingText(text, 1)
        isComposingActive = text.isNotEmpty()
        composingLength = text.length
    }

    override fun finishComposingText() {
        val ic = inputConnectionProvider() ?: return
        if (isComposingActive) {
            markSelfEdit()
            ic.finishComposingText()
            isComposingActive = false
            composingLength = 0
        }
    }

    override fun deleteLastGrapheme() {
        val ic = inputConnectionProvider() ?: return
        markSelfEdit()
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            lastUndoEntry = SurgicalUndoEntry(deletedText = selected.toString(), insertedText = "")
            lastRedoEntry = null
            ic.commitText("", 1)
            isComposingActive = false
            composingLength = 0
            return
        }
        val before = ic.getTextBeforeCursor(32, 0) ?: ""
        if (before.isEmpty()) return
        val len = TextEditingEngine.singleGraphemeDeleteLength(before).coerceAtLeast(1)
        ic.beginBatchEdit()
        if (isComposingActive && len >= composingLength) {
            ic.finishComposingText()
            isComposingActive = false
            composingLength = 0
        } else if (isComposingActive) {
            composingLength = (composingLength - len).coerceAtLeast(0)
        }
        ic.deleteSurroundingText(len, 0)
        ic.endBatchEdit()
    }

    override fun deleteForwardGrapheme() {
        val ic = inputConnectionProvider() ?: return
        markSelfEdit()
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            lastUndoEntry = SurgicalUndoEntry(deletedText = selected.toString(), insertedText = "")
            lastRedoEntry = null
            ic.commitText("", 1)
            isComposingActive = false
            composingLength = 0
            return
        }
        val after = ic.getTextAfterCursor(32, 0) ?: ""
        if (after.isEmpty()) return
        val len = TextEditingEngine.singleForwardGraphemeDeleteLength(after).coerceAtLeast(1)
        ic.beginBatchEdit()
        if (isComposingActive) {
            ic.finishComposingText()
            isComposingActive = false
            composingLength = 0
        }
        ic.deleteSurroundingText(0, len)
        ic.endBatchEdit()
    }

    override fun deleteLastWord() {
        val ic = inputConnectionProvider() ?: return
        markSelfEdit()
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            lastUndoEntry = SurgicalUndoEntry(deletedText = selected.toString(), insertedText = "")
            lastRedoEntry = null
            ic.commitText("", 1)
            isComposingActive = false
            composingLength = 0
            return
        }
        val before = ic.getTextBeforeCursor(160, 0) ?: ""
        if (before.isEmpty()) return
        val len = TextEditingEngine.lastWordDeleteLength(before)
        if (len > 0) {
            val deleted = before.subSequence((before.length - len).coerceAtLeast(0), before.length).toString()
            lastUndoEntry = SurgicalUndoEntry(deletedText = deleted, insertedText = "")
            lastRedoEntry = null
            ic.beginBatchEdit()
            if (isComposingActive) ic.finishComposingText()
            ic.deleteSurroundingText(len, 0)
            isComposingActive = false
            composingLength = 0
            ic.endBatchEdit()
        }
    }

    override fun deleteLastSentence() {
        val ic = inputConnectionProvider() ?: return
        markSelfEdit()
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            lastUndoEntry = SurgicalUndoEntry(deletedText = selected.toString(), insertedText = "")
            lastRedoEntry = null
            ic.commitText("", 1)
            isComposingActive = false
            composingLength = 0
            return
        }
        val before = ic.getTextBeforeCursor(400, 0) ?: ""
        if (before.isEmpty()) return
        val len = TextEditingEngine.lastSentenceDeleteLength(before)
        if (len > 0) {
            val deleted = before.subSequence((before.length - len).coerceAtLeast(0), before.length).toString()
            lastUndoEntry = SurgicalUndoEntry(deletedText = deleted, insertedText = "")
            lastRedoEntry = null
            ic.beginBatchEdit()
            if (isComposingActive) ic.finishComposingText()
            ic.deleteSurroundingText(len, 0)
            isComposingActive = false
            composingLength = 0
            ic.endBatchEdit()
        }
    }

    override fun moveCursorBy(delta: Int) {
        if (delta == 0) return
        val ic = inputConnectionProvider() ?: return
        markSelfEdit()
        if (isComposingActive) {
            ic.finishComposingText()
            isComposingActive = false
            composingLength = 0
        }
        _selectionResetSignal.value += 1
        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)
        if (extracted != null && extracted.selectionStart >= 0) {
            val totalLen = extracted.text?.length ?: 0
            val anchor = if (delta < 0) extracted.selectionStart else extracted.selectionEnd
            val newPos = (anchor + delta).coerceIn(0, totalLen)
            ic.setSelection(newPos, newPos)
        } else {
            val keyCode = if (delta < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
            repeat(abs(delta).coerceAtMost(12)) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            }
        }
    }

    override fun moveCursorByWord(direction: Int) {
        if (direction == 0) return
        if (direction < 0) {
            val before = getTextBeforeCursor(160)
            val delta = TextEditingEngine.previousWordBoundaryOffset(before)
            if (delta != 0) moveCursorBy(delta)
        } else {
            val after = getTextAfterCursor(160)
            val delta = TextEditingEngine.nextWordBoundaryOffset(after)
            if (delta != 0) moveCursorBy(delta)
        }
    }

    override fun moveCursorToLineStart() {
        val before = getTextBeforeCursor(500)
        val delta = TextEditingEngine.lineStartOffset(before)
        if (delta != 0) moveCursorBy(delta)
    }

    override fun moveCursorToLineEnd() {
        val after = getTextAfterCursor(500)
        val delta = TextEditingEngine.lineEndOffset(after)
        if (delta != 0) moveCursorBy(delta)
    }

    override fun sendEnter(action: ImeEnterAction) {
        val ic = inputConnectionProvider() ?: return
        markSelfEdit()
        if (isComposingActive) {
            ic.finishComposingText()
            isComposingActive = false
            composingLength = 0
        }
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
            (ei.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0 &&
            action == ImeEnterAction.ENTER
        if (!multiLine && imeAction != EditorInfo.IME_ACTION_UNSPECIFIED && ic.performEditorAction(imeAction)) {
            return
        }
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
    }

    override fun selectAll() {
        val ic = inputConnectionProvider() ?: return
        finishComposingText()
        ic.performContextMenuAction(android.R.id.selectAll)
    }

    override fun cutSelected() {
        val ic = inputConnectionProvider() ?: return
        finishComposingText()
        ic.performContextMenuAction(android.R.id.cut)
    }

    override fun copySelected() {
        val ic = inputConnectionProvider() ?: return
        ic.performContextMenuAction(android.R.id.copy)
    }

    override fun pasteText(fallbackText: String?) {
        val ic = inputConnectionProvider() ?: return
        markSelfEdit()
        finishComposingText()
        if (!ic.performContextMenuAction(android.R.id.paste) && !fallbackText.isNullOrEmpty()) {
            commitText(fallbackText)
        }
    }

    override fun editorAcceptsGif(): Boolean {
        val ei = editorInfoProvider() ?: return false
        val mimes = EditorInfoCompat.getContentMimeTypes(ei)
        return mimes.any { it.equals("image/gif", ignoreCase = true) || it.equals("image/*", ignoreCase = true) }
    }

    override fun commitGifUri(uri: Uri, label: String): Boolean {
        val ic = inputConnectionProvider() ?: return false
        val ei = editorInfoProvider() ?: return false
        if (!editorAcceptsGif()) return false
        return runCatching {
            val info = InputContentInfoCompat(
                uri,
                android.content.ClipDescription(label, arrayOf("image/gif")),
                null
            )
            InputConnectionCompat.commitContent(
                ic,
                ei,
                info,
                InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
                null
            )
        }.getOrDefault(false)
    }

    override fun getTextBeforeCursor(maxChars: Int): String {
        val ic = inputConnectionProvider() ?: return ""
        return ic.getTextBeforeCursor(maxChars, 0)?.toString().orEmpty()
    }

    override fun getTextAfterCursor(maxChars: Int): String {
        val ic = inputConnectionProvider() ?: return ""
        return ic.getTextAfterCursor(maxChars, 0)?.toString().orEmpty()
    }

    override fun getSelectedOrCurrentText(): String {
        val ic = inputConnectionProvider() ?: return ""
        val selected = ic.getSelectedText(0)?.toString().orEmpty()
        if (selected.isNotBlank()) return selected
        return getTextBeforeCursor(400)
    }

    override fun replaceSelectedOrComposing(replacement: String, replaceWholeSentenceIfNone: Boolean) {
        val ic = inputConnectionProvider() ?: return
        markSelfEdit()
        ic.beginBatchEdit()
        val selected = ic.getSelectedText(0)?.toString().orEmpty()
        if (selected.isNotEmpty()) {
            lastUndoEntry = SurgicalUndoEntry(deletedText = selected, insertedText = replacement)
            lastRedoEntry = null
            ic.commitText(replacement, 1)
        } else if (replaceWholeSentenceIfNone) {
            val before = ic.getTextBeforeCursor(400, 0)?.toString().orEmpty()
            val len = TextEditingEngine.lastSentenceDeleteLength(before)
            if (len > 0) {
                val deleted = before.substring((before.length - len).coerceAtLeast(0))
                lastUndoEntry = SurgicalUndoEntry(deletedText = deleted, insertedText = replacement)
                lastRedoEntry = null
                ic.deleteSurroundingText(len, 0)
            } else {
                lastUndoEntry = SurgicalUndoEntry(deletedText = "", insertedText = replacement)
                lastRedoEntry = null
            }
            ic.commitText(replacement, 1)
        } else {
            lastUndoEntry = SurgicalUndoEntry(deletedText = "", insertedText = replacement)
            lastRedoEntry = null
            ic.commitText(replacement, 1)
        }
        isComposingActive = false
        composingLength = 0
        ic.endBatchEdit()
    }

    override fun canUndo(): Boolean = lastUndoEntry != null

    override fun undo() {
        val ic = inputConnectionProvider() ?: return
        markSelfEdit()
        finishComposingText()
        val entry = lastUndoEntry
        if (entry != null) {
            val currentBefore = if (entry.insertedText.isNotEmpty()) {
                ic.getTextBeforeCursor(entry.insertedText.length, 0)?.toString().orEmpty()
            } else {
                ""
            }
            val safeToRevertLocally = entry.insertedText.isEmpty() || currentBefore == entry.insertedText
            if (safeToRevertLocally) {
                ic.beginBatchEdit()
                if (entry.insertedText.isNotEmpty()) {
                    ic.deleteSurroundingText(entry.insertedText.length, 0)
                }
                if (entry.deletedText.isNotEmpty()) {
                    ic.commitText(entry.deletedText, 1)
                }
                ic.endBatchEdit()
                lastRedoEntry = entry
                lastUndoEntry = null
                _selectionResetSignal.value += 1
                return
            }
            lastUndoEntry = null
        }
        ic.performContextMenuAction(android.R.id.undo)
    }

    override fun canRedo(): Boolean = lastRedoEntry != null

    override fun redo() {
        val ic = inputConnectionProvider() ?: return
        markSelfEdit()
        finishComposingText()
        val entry = lastRedoEntry
        if (entry != null) {
            val currentBefore = if (entry.deletedText.isNotEmpty()) {
                ic.getTextBeforeCursor(entry.deletedText.length, 0)?.toString().orEmpty()
            } else {
                ""
            }
            val safeToRedoLocally = entry.deletedText.isEmpty() || currentBefore == entry.deletedText
            if (safeToRedoLocally) {
                ic.beginBatchEdit()
                if (entry.deletedText.isNotEmpty()) {
                    ic.deleteSurroundingText(entry.deletedText.length, 0)
                }
                if (entry.insertedText.isNotEmpty()) {
                    ic.commitText(entry.insertedText, 1)
                }
                ic.endBatchEdit()
                lastUndoEntry = entry
                lastRedoEntry = null
                _selectionResetSignal.value += 1
                return
            }
            lastRedoEntry = null
        }
        ic.performContextMenuAction(android.R.id.redo)
    }

    fun switchToNextSystemIme() = onSwitchToNextIme()
}

class PreviewInputBridge(initialText: String = "Tap keys below to test.") : KeyboardActionBridge {
    private val _textFieldValue = MutableStateFlow(
        TextFieldValue(text = initialText, selection = TextRange(initialText.length))
    )
    val textFieldValue: StateFlow<TextFieldValue> = _textFieldValue.asStateFlow()

    private val _selectionResetSignal = MutableStateFlow(0)
    override val selectionResetSignal: StateFlow<Int> = _selectionResetSignal.asStateFlow()

    private var composingRange: TextRange? = null
    private val undoStack: ArrayDeque<TextFieldValue> = ArrayDeque()
    private val redoStack: ArrayDeque<TextFieldValue> = ArrayDeque()
    private var localClipboardBuffer: String = ""

    /**
     * Syncs user taps/cursor moves from the host TextField and immediately clears any
     * active composing span so subsequent edits/deletes always happen at the new cursor.
     */
    fun updateFromExternalField(value: TextFieldValue) {
        val prev = _textFieldValue.value
        val selectionMoved = value.selection != prev.selection
        val textChanged = value.text != prev.text
        if (selectionMoved || textChanged) {
            composingRange = null
            _selectionResetSignal.value += 1
        }
        _textFieldValue.value = value
    }

    private fun pushUndo() {
        undoStack.addLast(_textFieldValue.value)
        if (undoStack.size > 30) undoStack.removeFirst()
        redoStack.clear()
    }

    private fun activeComposingRangeOrNull(current: TextFieldValue): TextRange? {
        val range = composingRange ?: return null
        val validBounds = range.min >= 0 && range.max <= current.text.length
        val cursorAtEndOfComposing = current.selection.min == range.max && current.selection.max == range.max
        return if (validBounds && cursorAtEndOfComposing) {
            range
        } else {
            composingRange = null
            null
        }
    }

    override fun commitText(text: String) {
        pushUndo()
        val current = _textFieldValue.value
        val activeRange = activeComposingRangeOrNull(current) ?: current.selection
        val start = activeRange.min.coerceIn(0, current.text.length)
        val end = activeRange.max.coerceIn(start, current.text.length)
        val nextText = current.text.replaceRange(start, end, text)
        val nextCursor = start + text.length
        composingRange = null
        _textFieldValue.value = TextFieldValue(nextText, TextRange(nextCursor))
    }

    override fun setComposingText(text: String) {
        val current = _textFieldValue.value
        val activeRange = activeComposingRangeOrNull(current) ?: current.selection
        val start = activeRange.min.coerceIn(0, current.text.length)
        val end = activeRange.max.coerceIn(start, current.text.length)
        val nextText = current.text.replaceRange(start, end, text)
        val nextCursor = start + text.length
        composingRange = if (text.isNotEmpty()) TextRange(start, nextCursor) else null
        _textFieldValue.value = TextFieldValue(nextText, TextRange(nextCursor))
    }

    override fun finishComposingText() {
        composingRange = null
    }

    override fun deleteLastGrapheme() {
        val current = _textFieldValue.value
        val sel = current.selection
        if (!sel.collapsed) {
            pushUndo()
            val start = sel.min.coerceIn(0, current.text.length)
            val end = sel.max.coerceIn(start, current.text.length)
            val nextText = current.text.removeRange(start, end)
            composingRange = null
            _textFieldValue.value = TextFieldValue(nextText, TextRange(start))
            return
        }
        val cursor = sel.start.coerceIn(0, current.text.length)
        if (cursor == 0) return
        pushUndo()
        val validComposing = activeComposingRangeOrNull(current)
        val before = current.text.substring(0, cursor)
        val delLen = TextEditingEngine.singleGraphemeDeleteLength(before).coerceAtLeast(1)
        val start = (cursor - delLen).coerceAtLeast(0)
        val nextText = current.text.removeRange(start, cursor)
        composingRange = validComposing?.let {
            if (start > it.min) TextRange(it.min, start) else null
        }
        _textFieldValue.value = TextFieldValue(nextText, TextRange(start))
    }

    override fun deleteForwardGrapheme() {
        val current = _textFieldValue.value
        val sel = current.selection
        if (!sel.collapsed) {
            pushUndo()
            val start = sel.min.coerceIn(0, current.text.length)
            val end = sel.max.coerceIn(start, current.text.length)
            composingRange = null
            _textFieldValue.value = TextFieldValue(current.text.removeRange(start, end), TextRange(start))
            return
        }
        val cursor = sel.start.coerceIn(0, current.text.length)
        if (cursor >= current.text.length) return
        pushUndo()
        val after = current.text.substring(cursor)
        val delLen = TextEditingEngine.singleForwardGraphemeDeleteLength(after).coerceAtLeast(1)
        val end = (cursor + delLen).coerceAtMost(current.text.length)
        composingRange = null
        _textFieldValue.value = TextFieldValue(current.text.removeRange(cursor, end), TextRange(cursor))
    }

    override fun deleteLastWord() {
        val current = _textFieldValue.value
        val sel = current.selection
        if (!sel.collapsed) {
            pushUndo()
            val start = sel.min.coerceIn(0, current.text.length)
            val end = sel.max.coerceIn(start, current.text.length)
            composingRange = null
            _textFieldValue.value = TextFieldValue(current.text.removeRange(start, end), TextRange(start))
            return
        }
        val cursor = sel.start.coerceIn(0, current.text.length)
        if (cursor == 0) return
        pushUndo()
        val before = current.text.substring(0, cursor)
        val delLen = TextEditingEngine.lastWordDeleteLength(before).coerceAtLeast(1)
        val start = (cursor - delLen).coerceAtLeast(0)
        composingRange = null
        _textFieldValue.value = TextFieldValue(current.text.removeRange(start, cursor), TextRange(start))
    }

    override fun deleteLastSentence() {
        val current = _textFieldValue.value
        val sel = current.selection
        if (!sel.collapsed) {
            pushUndo()
            val start = sel.min.coerceIn(0, current.text.length)
            val end = sel.max.coerceIn(start, current.text.length)
            composingRange = null
            _textFieldValue.value = TextFieldValue(current.text.removeRange(start, end), TextRange(start))
            return
        }
        val cursor = sel.start.coerceIn(0, current.text.length)
        if (cursor == 0) return
        pushUndo()
        val before = current.text.substring(0, cursor)
        val delLen = TextEditingEngine.lastSentenceDeleteLength(before).coerceAtLeast(1)
        val start = (cursor - delLen).coerceAtLeast(0)
        composingRange = null
        _textFieldValue.value = TextFieldValue(current.text.removeRange(start, cursor), TextRange(start))
    }

    override fun moveCursorBy(delta: Int) {
        if (delta == 0) return
        val current = _textFieldValue.value
        val anchor = if (delta < 0) current.selection.min else current.selection.max
        val next = (anchor + delta).coerceIn(0, current.text.length)
        composingRange = null
        _selectionResetSignal.value += 1
        _textFieldValue.value = current.copy(selection = TextRange(next))
    }

    override fun moveCursorByWord(direction: Int) {
        if (direction == 0) return
        if (direction < 0) {
            val delta = TextEditingEngine.previousWordBoundaryOffset(getTextBeforeCursor(160))
            moveCursorBy(delta)
        } else {
            val delta = TextEditingEngine.nextWordBoundaryOffset(getTextAfterCursor(160))
            moveCursorBy(delta)
        }
    }

    override fun moveCursorToLineStart() {
        val delta = TextEditingEngine.lineStartOffset(getTextBeforeCursor(500))
        moveCursorBy(delta)
    }

    override fun moveCursorToLineEnd() {
        val delta = TextEditingEngine.lineEndOffset(getTextAfterCursor(500))
        moveCursorBy(delta)
    }

    override fun sendEnter(action: ImeEnterAction) = commitText("\n")

    override fun selectAll() {
        val current = _textFieldValue.value
        composingRange = null
        _selectionResetSignal.value += 1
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

    override fun commitGifUri(uri: Uri, label: String): Boolean = false

    override fun getTextBeforeCursor(maxChars: Int): String {
        val current = _textFieldValue.value
        val cursor = current.selection.start.coerceIn(0, current.text.length)
        val start = (cursor - maxChars).coerceAtLeast(0)
        return current.text.substring(start, cursor)
    }

    override fun getTextAfterCursor(maxChars: Int): String {
        val current = _textFieldValue.value
        val cursor = current.selection.end.coerceIn(0, current.text.length)
        val end = (cursor + maxChars).coerceAtMost(current.text.length)
        return current.text.substring(cursor, end)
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
            val cursor = sel.start.coerceIn(0, current.text.length)
            val before = current.text.substring(0, cursor)
            val len = TextEditingEngine.lastSentenceDeleteLength(before)
            val start = (cursor - len).coerceAtLeast(0)
            val next = current.text.replaceRange(start, cursor, replacement)
            _textFieldValue.value = TextFieldValue(next, TextRange(start + replacement.length))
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
            _selectionResetSignal.value += 1
        }
    }

    override fun canRedo(): Boolean = redoStack.isNotEmpty()

    override fun redo() {
        if (redoStack.isNotEmpty()) {
            undoStack.addLast(_textFieldValue.value)
            _textFieldValue.value = redoStack.removeLast()
            composingRange = null
            _selectionResetSignal.value += 1
        }
    }
}

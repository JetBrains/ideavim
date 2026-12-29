/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.riderFrontend

import com.intellij.openapi.command.CommandProcessor
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.command.undo.UndoManager
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.RangeMarker
import com.intellij.openapi.editor.event.DocumentEvent
import com.intellij.openapi.editor.event.DocumentListener
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.TextRange
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.helper.inInsertMode
import com.maddyhome.idea.vim.listener.PairedTagSync
import com.maddyhome.idea.vim.newapi.ij
import com.maddyhome.idea.vim.state.mode.Mode

/**
 * Renames the other tag of a pair when an IdeaVim command changes a tag name in Rider's markup files (VIM-4398)
 *
 * ReSharper keeps the names the same only for typing and its own editor actions. It gets IdeaVim's changes as plain
 * document changes, and leaves the other tag alone.
 */
class RiderTagNameSync : PairedTagSync {
  private val changedNames = ChangedTagNames()

  override fun renamePairedTagsAfter(editor: VimEditor, command: () -> Unit) {
    // The outer command renames the paired tags when it's finished
    if (!isSyncedByBackend(editor.ij) || changedNames.isRecording) return command()

    changedNames.recordDuring(editor.ij.document, command)
    // A rename made while the user types would get lost when the backend applies the typing, so it waits for [modeChanged]
    if (!editor.ij.inInsertMode) changedNames.renamePairedTags(editor.ij.project)
  }

  override fun modeChanged(editor: VimEditor, oldMode: Mode) {
    val wasInsertMode = oldMode is Mode.INSERT || oldMode == Mode.REPLACE
    if (wasInsertMode && !editor.ij.inInsertMode) changedNames.renamePairedTags(editor.ij.project)
  }

  private fun isSyncedByBackend(editor: Editor): Boolean =
    editor.virtualFile?.extension?.lowercase() in SYNCED_BY_BACKEND

  private companion object {
    val SYNCED_BY_BACKEND = setOf("razor", "cshtml", "xaml", "axaml", "aspx", "ascx")
  }
}

/** The tag names changed by a command, or by all the commands of one Insert mode session */
private class ChangedTagNames : DocumentListener {
  private val pairs = mutableListOf<TagPair>()
  private var isRenaming = false

  var isRecording = false
    private set

  fun recordDuring(document: Document, command: () -> Unit) {
    document.addDocumentListener(this)
    isRecording = true
    try {
      command()
    } finally {
      isRecording = false
      document.removeDocumentListener(this)
    }
  }

  override fun beforeDocumentChange(event: DocumentEvent) {
    if (isRenaming || isUndoOrPreview()) return
    val range = TextRange.from(event.offset, event.oldLength)
    if (pairs.any { it.takesNameFrom(event.document, range) }) return
    // Both tags are changed by the command itself, so each keeps what it was changed to
    if (pairs.removeIf { it.pairedName.contains(event.document, range) }) return

    val text = event.document.immutableCharSequence
    val name = findTagNameAround(text, range) ?: return
    val pairedName = findPairedTagName(text, name) ?: return
    pairs += TagPair(event.document.createGreedyMarker(name), event.document.createGreedyMarker(pairedName))
  }

  fun renamePairedTags(project: Project?) {
    pairs.removeIf { !it.isValid }
    val renamedPairs = pairs.filter { it.needsRename() }
    if (renamedPairs.isNotEmpty()) {
      isRenaming = true
      try {
        // Insert mode can also end outside a command, e.g. when Esc closes the completion popup
        WriteCommandAction.runWriteCommandAction(project) { renamedPairs.forEach { it.rename() } }
      } finally {
        isRenaming = false
      }
    }
    // ReSharper doesn't follow a name typed into an empty pair, so the pair is kept until it gets one
    pairs.removeIf { !it.isEmpty }
    pairs.forEach { it.wasEmptied = true }
  }

  private fun isUndoOrPreview(): Boolean {
    val commandProcessor = CommandProcessor.getInstance()
    if (commandProcessor.isUndoTransparentActionInProgress) return true
    val project = commandProcessor.currentCommandProject ?: return false
    return UndoManager.getInstance(project).isUndoOrRedoInProgress
  }
}

private class TagPair(private val changedName: RangeMarker, val pairedName: RangeMarker) {
  /** Both names were deleted, so a new name in either tag belongs to both */
  var wasEmptied = false

  val isValid: Boolean
    get() = changedName.isValid && pairedName.isValid

  val isEmpty: Boolean
    get() = changedName.tagName().isEmpty() && pairedName.tagName().isEmpty()

  fun takesNameFrom(document: Document, range: TextRange): Boolean =
    changedName.contains(document, range) || wasEmptied && pairedName.contains(document, range)

  fun needsRename(): Boolean = changedName.tagName() != pairedName.tagName()

  fun rename() {
    val (source, target) = if (wasEmptied && changedName.tagName().isEmpty()) {
      pairedName to changedName
    } else {
      changedName to pairedName
    }
    val nameEnd = target.startOffset + target.tagName().length
    target.document.replaceString(target.startOffset, nameEnd, source.tagName())
  }

  /** The marker also covers what was typed after the name, e.g. an attribute */
  private fun RangeMarker.tagName(): String = document.getText(textRange).takeWhile(::isTagNameChar)
}

private fun RangeMarker.contains(document: Document, range: TextRange): Boolean =
  isValid && this.document == document && textRange.contains(range)

private fun Document.createGreedyMarker(range: TextRange): RangeMarker =
  createRangeMarker(range).apply {
    isGreedyToLeft = true
    isGreedyToRight = true
  }

private class Tag(val name: TextRange, val isClosing: Boolean, val isSelfClosing: Boolean)

private const val ATTRIBUTES = """(?:[^<>"']++|"[^"]*+"|'[^']*+')*+"""

private fun isTagNameChar(char: Char): Boolean = char.isLetterOrDigit() || char in "_:.!-"

/** The tag name that contains [range], or null if [range] is not inside a tag name */
private fun findTagNameAround(text: CharSequence, range: TextRange): TextRange? {
  var start = range.startOffset
  while (start > 0 && isTagNameChar(text[start - 1])) start--
  var end = start
  while (end < text.length && isTagNameChar(text[end])) end++

  val isTagName = text.startsWith("<", start - 1) || text.startsWith("</", start - 2)
  return TextRange(start, end).takeIf { isTagName && !it.isEmpty && it.contains(range) }
}

/** The name in the closing tag if [name] belongs to an opening tag, and the other way around */
private fun findPairedTagName(text: CharSequence, name: TextRange): TextRange? {
  val openingNames = ArrayDeque<TextRange>()
  for (tag in findTags(text, name.subSequence(text).toString())) {
    if (tag.isClosing) {
      val openingName = openingNames.removeLastOrNull() ?: continue
      if (openingName == name) return tag.name
      if (tag.name == name) return openingName
    } else if (!tag.isSelfClosing) {
      openingNames.addLast(tag.name)
    }
  }
  return null
}

private fun findTags(text: CharSequence, name: String): Sequence<Tag> =
  Regex("<(/?)${Regex.escape(name)}$ATTRIBUTES>").findAll(text)
    .map { match ->
      val slash = match.groupValues[1]
      val nameRange = TextRange.from(match.range.first + 1 + slash.length, name.length)
      Tag(nameRange, isClosing = slash.isNotEmpty(), isSelfClosing = match.value.endsWith("/>"))
    }
    .filter { !isTagNameChar(text[it.name.endOffset]) }

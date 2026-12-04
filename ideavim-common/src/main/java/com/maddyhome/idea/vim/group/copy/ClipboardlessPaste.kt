/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.group.copy

import com.intellij.idea.ActionsBundle
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.DataContext
import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.openapi.command.CommandProcessor
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.actionSystem.EditorAction
import com.intellij.openapi.editor.actionSystem.EditorTextInsertHandler
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.util.text.StringUtil
import org.jetbrains.annotations.ApiStatus
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable

/** The IDE paste of a given text, as on drag and drop, so clipboard managers don't record the text as a copy */
@ApiStatus.Internal
object ClipboardlessPaste {
  /**
   * Some paste providers and handlers (images in Markdown, links to files, Jupyter) take an image or a file list from
   * the clipboard instead of the given text.
   */
  fun isTextTakenFromClipboard(): Boolean =
    CopyPasteManager.getInstance().areDataFlavorsAvailable(DataFlavor.imageFlavor, DataFlavor.javaFileListFlavor)

  fun findInsertHandler(): EditorTextInsertHandler? {
    val pasteAction = ActionManager.getInstance().getAction(IdeActions.ACTION_EDITOR_PASTE) as? EditorAction
    return pasteAction?.getHandlerOfType(EditorTextInsertHandler::class.java)
  }

  fun paste(
    editor: Editor,
    context: DataContext,
    text: String,
    transferableData: List<Any>,
    insertHandler: EditorTextInsertHandler,
  ) {
    val content = buildIjTextTransferable(text, text, transferableData)
    val transferable = NulPreservingTransferable(StringUtil.convertLineSeparators(text), content)
    CommandProcessor.getInstance().executeCommand(
      editor.project,
      { insertHandler.execute(editor, context) { transferable } },
      ActionsBundle.actionText(IdeActions.ACTION_EDITOR_PASTE),
      null,
      editor.document,
    )
  }

  /** The text as is, while `TextBlockTransferable` replaces NUL characters with spaces outside macOS */
  private class NulPreservingTransferable(private val text: String, private val delegate: Transferable) :
    Transferable by delegate {
    override fun getTransferData(flavor: DataFlavor): Any =
      if (flavor == DataFlavor.stringFlavor) text else delegate.getTransferData(flavor)
  }
}

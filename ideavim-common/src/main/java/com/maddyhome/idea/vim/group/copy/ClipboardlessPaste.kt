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

  fun paste(editor: Editor, context: DataContext, content: Transferable, insertHandler: EditorTextInsertHandler) {
    CommandProcessor.getInstance().executeCommand(
      editor.project,
      { insertHandler.execute(editor, context) { content } },
      ActionsBundle.actionText(IdeActions.ACTION_EDITOR_PASTE),
      null,
      editor.document,
    )
  }
}

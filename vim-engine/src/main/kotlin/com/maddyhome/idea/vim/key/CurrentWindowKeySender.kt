/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.key

import com.maddyhome.idea.vim.KeyHandler
import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.state.KeyHandlerState
import javax.swing.KeyStroke

/**
 * Sends keys that IdeaVim types by itself to the editor of the current window, so that the keys after a window
 * command, or after closing the editor, go where the user would type them
 */
class CurrentWindowKeySender(editor: VimEditor, context: ExecutionContext) {
  var editor: VimEditor = editor
    private set
  var context: ExecutionContext = context
    private set

  private val startedInCurrentWindow = injector.window.currentWindowEditorIfSwitchedFrom(editor) == null

  /** Returns false when the editor was closed and there is no other editor left for the rest of the keys */
  fun handleKey(
    keyStroke: KeyStroke,
    keySource: KeySource,
    keyState: KeyHandlerState = KeyHandler.getInstance().keyHandlerState,
  ): Boolean {
    if (!followCurrentWindow()) return false
    KeyHandler.getInstance().handleKey(editor, keyStroke, keySource, context, keyState)
    return true
  }

  private fun followCurrentWindow(): Boolean {
    if (startedInCurrentWindow) {
      injector.window.currentWindowEditorIfSwitchedFrom(editor)?.let(::switchTo)
    }
    if (editor.isDisposed()) {
      switchTo(injector.editorGroup.getSelectedEditor(editor.projectId) ?: return false)
    }
    return true
  }

  private fun switchTo(newEditor: VimEditor) {
    editor = newEditor
    context = injector.executionContextManager.getEditorExecutionContext(newEditor)
  }
}

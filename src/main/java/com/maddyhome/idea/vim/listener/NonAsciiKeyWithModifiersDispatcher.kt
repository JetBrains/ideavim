/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.listener

import com.intellij.ide.IdeEventQueue
import com.intellij.openapi.editor.impl.EditorComponentImpl
import com.intellij.openapi.editor.impl.EditorImpl
import com.intellij.util.ui.UIUtil
import com.maddyhome.idea.vim.KeyHandler
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.helper.isIdeaVimDisabledHere
import com.maddyhome.idea.vim.newapi.vim
import java.awt.AWTEvent
import java.awt.KeyboardFocusManager
import java.awt.event.InputEvent
import java.awt.event.KeyEvent
import javax.swing.KeyStroke

/**
 * Runs mappings of Ctrl and Alt with a non-ASCII character, e.g. `<M-æ>` or `<C-ą>` (VIM-2599).
 *
 * The IDE matches shortcuts by key code, which for such a key is not the character. In the Danish layout `æ` has the
 * code of the US key at the same place (`;`), so no shortcut fires. In the Polish layout `ą` is AltGr+A and has the
 * code of `A`, so Ctrl+AltGr+A fires `<C-a>`. The editor ignores the KEY_TYPED event because of the modifier, so only
 * the key char of KEY_PRESSED tells which character was typed, and it has to be read before the shortcuts are matched.
 */
internal object NonAsciiKeyWithModifiersDispatcher : IdeEventQueue.EventDispatcher {
  private const val KEY_STROKE_MODIFIERS =
    InputEvent.CTRL_DOWN_MASK or InputEvent.ALT_DOWN_MASK or InputEvent.SHIFT_DOWN_MASK or InputEvent.META_DOWN_MASK

  override fun dispatch(e: AWTEvent): Boolean {
    if (e !is KeyEvent || e.id != KeyEvent.KEY_PRESSED || !e.isNonAsciiCharIgnoredByEditor) return false
    val editor = e.targetEditor ?: return false
    if (editor.isIdeaVimDisabledHere) return false

    val keyStroke = e.toMappingKeyStroke()
    val vimEditor = editor.vim
    val keyHandler = KeyHandler.getInstance()
    if (!keyHandler.isPartOfMapping(vimEditor, keyStroke)) return false

    val context = injector.executionContextManager.getEditorExecutionContext(vimEditor)
    keyHandler.handleUserKey(vimEditor, keyStroke, context)
    return true
  }

  private val KeyEvent.isNonAsciiCharIgnoredByEditor: Boolean
    get() = keyChar != KeyEvent.CHAR_UNDEFINED && !keyChar.isAscii && !UIUtil.isReallyTypedEvent(this)

  private val Char.isAscii: Boolean
    get() = code <= 0x7F

  // The IDE sends key events to the focused component only after the dispatchers run
  private val KeyEvent.targetEditor: EditorImpl?
    get() {
      val component = component as? EditorComponentImpl
        ?: KeyboardFocusManager.getCurrentKeyboardFocusManager().focusOwner as? EditorComponentImpl
      return component?.editor
    }

  private fun KeyEvent.toMappingKeyStroke(): KeyStroke =
    KeyStroke.getKeyStroke(keyChar.uppercaseChar().code, modifiersEx and KEY_STROKE_MODIFIERS)
}

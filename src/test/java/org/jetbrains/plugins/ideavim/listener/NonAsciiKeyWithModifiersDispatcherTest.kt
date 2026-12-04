/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.listener

import com.intellij.ide.IdeEventQueue
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.util.SystemInfo
import com.maddyhome.idea.vim.listener.NonAsciiKeyWithModifiersDispatcher
import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assumptions.assumeFalse
import org.junit.jupiter.api.Test
import java.awt.event.InputEvent
import java.awt.event.KeyEvent

/**
 * The events are the ones the Danish and Polish layouts send on Linux: the key code is the one of the US key at the
 * same place (`;` for `æ`, `'` for `ø`, `A` for `ą`), only the key char tells which character the key types.
 */
@TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
class NonAsciiKeyWithModifiersDispatcherTest : VimTestCase() {
  @Test
  fun `test Alt mapping of a non-ASCII letter`() {
    assumeFalse(SystemInfo.isMac, "On macOS, Option with a key types a character")
    configureByText("${c}one\ntwo\nthree")
    enterCommand("nmap <M-æ> G")
    dispatchKey(KeyEvent.VK_SEMICOLON, 'æ', InputEvent.ALT_DOWN_MASK)
    assertState("one\ntwo\n${c}three")
  }

  @Test
  fun `test Ctrl mapping of a non-ASCII letter`() {
    configureByText("${c}one\ntwo\nthree")
    enterCommand("nmap <C-ø> j")
    dispatchKey(KeyEvent.VK_QUOTE, 'ø', InputEvent.CTRL_DOWN_MASK)
    assertState("one\n${c}two\nthree")
  }

  @Test
  fun `test Ctrl mapping of a non-ASCII letter whose key code is an ASCII letter`() {
    configureByText("${c}1\ntwo\nthree")
    enterCommand("nmap <C-ą> G")
    dispatchKey(KeyEvent.VK_A, 'ą', InputEvent.CTRL_DOWN_MASK)
    assertState("1\ntwo\n${c}three")
  }

  @Test
  fun `test Ctrl mapping of a non-ASCII letter in Insert mode`() {
    configureByText("${c}one")
    enterCommand("inoremap <C-æ> {")
    typeText("i")
    dispatchKey(KeyEvent.VK_SEMICOLON, 'æ', InputEvent.CTRL_DOWN_MASK)
    assertState("{${c}one")
    assertMode(Mode.INSERT)
  }

  @Test
  fun `test mapping that starts with a non-ASCII letter with Ctrl`() {
    configureByText("${c}one\ntwo\nthree")
    enterCommand("nmap <C-æ>x G")
    dispatchKey(KeyEvent.VK_SEMICOLON, 'æ', InputEvent.CTRL_DOWN_MASK)
    typeText("x")
    assertState("one\ntwo\n${c}three")
  }

  @Test
  fun `test unmapped non-ASCII letter with Ctrl does not block the next command`() {
    configureByText("${c}one\ntwo\nthree")
    assertKeyPassedOn(KeyEvent.VK_SEMICOLON, 'æ', InputEvent.CTRL_DOWN_MASK)
    typeText("j")
    assertState("one\n${c}two\nthree")
  }

  @Test
  fun `test mapped non-ASCII letter with Ctrl is not taken as a character argument`() {
    configureByText("${c}one")
    enterCommand("nmap <C-æ> G")
    typeText("r")
    assertKeyPassedOn(KeyEvent.VK_SEMICOLON, 'æ', InputEvent.CTRL_DOWN_MASK)
    typeText("x")
    assertState("${c}xne")
  }

  private fun dispatchKey(keyCode: Int, keyChar: Char, modifiers: Int) {
    ApplicationManager.getApplication().invokeAndWait {
      IdeEventQueue.getInstance().dispatchEvent(keyPressed(keyCode, keyChar, modifiers))
    }
  }

  private fun assertKeyPassedOn(keyCode: Int, keyChar: Char, modifiers: Int) {
    var consumed = true
    ApplicationManager.getApplication().invokeAndWait {
      consumed = NonAsciiKeyWithModifiersDispatcher.dispatch(keyPressed(keyCode, keyChar, modifiers))
    }
    assertFalse(consumed)
  }

  private fun keyPressed(keyCode: Int, keyChar: Char, modifiers: Int): KeyEvent {
    val time = System.currentTimeMillis()
    return KeyEvent(fixture.editor.contentComponent, KeyEvent.KEY_PRESSED, time, modifiers, keyCode, keyChar)
  }
}

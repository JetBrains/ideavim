/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.listener

import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.event.EditorMouseEvent
import com.intellij.openapi.editor.event.EditorMouseEventArea
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.group.visual.vimSetSelection
import com.maddyhome.idea.vim.newapi.globalIjOptions
import com.maddyhome.idea.vim.newapi.vim
import com.maddyhome.idea.vim.state.mode.SelectionType
import com.maddyhome.idea.vim.state.mode.selectionType
import java.awt.event.InputEvent
import javax.swing.SwingUtilities
import kotlin.math.max
import kotlin.math.min

/**
 * With 'ideashiftclick', shift+click in Visual or Select mode moves whichever end of the area is closer to the click,
 * so the area can grow in both directions. The platform keeps its own selection anchor instead, which is not the
 * Visual start.
 *
 * The area is remembered before the platform handles the press and re-anchored once the platform has moved the caret.
 */
internal object VisualShiftClick {
  private const val MODIFIERS =
    InputEvent.SHIFT_DOWN_MASK or InputEvent.CTRL_DOWN_MASK or InputEvent.ALT_DOWN_MASK or InputEvent.META_DOWN_MASK

  private class VisualArea(a: Int, b: Int) {
    val start = min(a, b)
    val end = max(a, b)
  }

  private var rememberedArea: VisualArea? = null
  private var reanchored = false

  fun rememberArea(event: EditorMouseEvent) {
    val editor = event.editor
    forget()
    if (!injector.globalIjOptions().ideashiftclick) return
    if (!isPlainShiftLeftClick(event) || !ModelessSelection.isMouseEnabled(editor)) return
    val selectionType = editor.vim.mode.selectionType ?: return
    if (selectionType == SelectionType.BLOCK_WISE) return

    val caret = editor.vim.primaryCaret()
    rememberedArea = VisualArea(caret.vimSelectionStart, caret.offset)
  }

  fun reanchor(editor: Editor) {
    val area = rememberedArea ?: return
    rememberedArea = null

    val caret = editor.vim.primaryCaret()
    val click = caret.offset
    val anchor = endFartherFromClick(editor, area, click)
    SelectionVimListenerSuppressor.lock {
      caret.vimSetSelection(anchor, click, moveCaretToSelectionEnd = true)
      if (anchor < click) makeSelectionStartTheLead(editor)
    }
    reanchored = true
  }

  /**
   * A drag after the press is a selection of its own, so the usual handling on release has to take over.
   */
  fun forget() {
    rememberedArea = null
    reanchored = false
  }

  /**
   * Whether the gesture that is being released was a shift+click that has already set the Visual area.
   */
  fun finishClick(): Boolean {
    val wasReanchored = reanchored
    forget()
    return wasReanchored
  }

  private fun isPlainShiftLeftClick(event: EditorMouseEvent): Boolean {
    val mouseEvent = event.mouseEvent
    return event.area == EditorMouseEventArea.EDITING_AREA &&
      SwingUtilities.isLeftMouseButton(mouseEvent) &&
      mouseEvent.clickCount == 1 &&
      mouseEvent.modifiersEx and MODIFIERS == InputEvent.SHIFT_DOWN_MASK
  }

  /**
   * The caret sits inside the native selection, and the platform then treats the selection end as the lead, which a
   * following shift+drag would extend from.
   */
  private fun makeSelectionStartTheLead(editor: Editor) {
    val caret = editor.caretModel.primaryCaret
    val start = caret.selectionStart
    val end = caret.selectionEnd
    caret.setSelection(editor.offsetToVisualPosition(start), start, editor.offsetToVisualPosition(end), end)
  }

  private fun endFartherFromClick(editor: Editor, area: VisualArea, click: Int): Int {
    if (click < area.start) return area.end
    if (click > area.end) return area.start

    val document = editor.document
    val startLine = document.getLineNumber(area.start)
    val endLine = document.getLineNumber(area.end)
    if (startLine == endLine) {
      val distanceFromStart = click - area.start
      val distanceToEnd = area.end - click
      return if (distanceFromStart > distanceToEnd) area.start else area.end
    }

    val clickLine = document.getLineNumber(click)
    val linesFromStart = clickLine - startLine
    val linesToEnd = endLine - clickLine
    return when {
      linesFromStart > linesToEnd -> area.start
      linesFromStart < linesToEnd -> area.end
      else -> {
        val column = click - document.getLineStartOffset(clickLine)
        val startColumn = area.start - document.getLineStartOffset(startLine)
        val endColumn = area.end - document.getLineStartOffset(endLine)
        val middleColumn = (startColumn + endColumn) / 2
        if (column < middleColumn) area.end else area.start
      }
    }
  }
}

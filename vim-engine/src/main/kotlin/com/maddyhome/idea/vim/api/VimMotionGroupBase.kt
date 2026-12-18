/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.api

import com.maddyhome.idea.vim.action.motion.leftright.TillCharacterMotionType
import com.maddyhome.idea.vim.command.Argument
import com.maddyhome.idea.vim.command.MotionType
import com.maddyhome.idea.vim.command.OperatorArguments
import com.maddyhome.idea.vim.common.Graphemes
import com.maddyhome.idea.vim.common.TextRange
import com.maddyhome.idea.vim.group.findMatchingPairOnCurrentLine
import com.maddyhome.idea.vim.group.visual.VimBlockSelection
import com.maddyhome.idea.vim.handler.ExternalActionHandler
import com.maddyhome.idea.vim.handler.Motion
import com.maddyhome.idea.vim.handler.Motion.AbsoluteOffset
import com.maddyhome.idea.vim.handler.MotionActionHandler
import com.maddyhome.idea.vim.handler.TextObjectActionHandler
import com.maddyhome.idea.vim.handler.toAdjustedMotionOrError
import com.maddyhome.idea.vim.handler.toMotionOrError
import com.maddyhome.idea.vim.helper.isEndAllowed
import com.maddyhome.idea.vim.helper.isVirtualEditActive
import com.maddyhome.idea.vim.helper.isVirtualLineEnd
import com.maddyhome.idea.vim.mark.Jump
import com.maddyhome.idea.vim.mark.JumpSource
import com.maddyhome.idea.vim.state.mode.SelectionType
import com.maddyhome.idea.vim.state.mode.isEndAllowedIgnoringOnemore
import com.maddyhome.idea.vim.tag.TagStackEntry
import com.maddyhome.idea.vim.tag.TagStackMove
import com.maddyhome.idea.vim.tag.TagStackPlace
import org.jetbrains.annotations.Range
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign

abstract class VimMotionGroupBase : VimMotionGroup {
  override var lastFTCmd: TillCharacterMotionType = TillCharacterMotionType.LAST_SMALL_T
  override var lastFTChar: Char = ' '

  override fun getVerticalMotionOffset(editor: VimEditor, caret: ImmutableVimCaret, count: Int): Motion {
    val pos = caret.getVisualPosition()
    if ((pos.line == 0 && count < 0) || (pos.line >= editor.getVisualLineCount() - 1 && count > 0)) {
      return Motion.Error
    }

    return getMotionToVisualLine(editor, caret, editor.normalizeVisualLine(pos.line + count))
  }

  override fun getBufferLineMotionOffset(editor: VimEditor, caret: ImmutableVimCaret, count: Int): Motion {
    val currentLine = caret.getBufferPosition().line
    val targetLine = findBufferLineSkippingFolds(editor, currentLine, count)
    if (targetLine == currentLine) return Motion.Error

    val targetVisualLine = if (caret.vimLastColumn == LAST_COLUMN) {
      editor.offsetToVisualPosition(editor.getLineEndOffset(targetLine)).line
    } else {
      editor.bufferLineToVisualLine(targetLine)
    }
    return getMotionToVisualLine(editor, caret, targetVisualLine)
  }

  private fun findBufferLineSkippingFolds(editor: VimEditor, startLine: Int, count: Int): Int {
    val step = count.sign
    var line = startLine
    for (i in 1..count.absoluteValue) {
      line = nextLineOnAnotherVisualLine(editor, line, step) ?: break
    }
    return line
  }

  private fun nextLineOnAnotherVisualLine(editor: VimEditor, line: Int, step: Int): Int? {
    val visualLine = editor.bufferLineToVisualLine(line)
    return generateSequence(line + step) { it + step }
      .takeWhile { it in 0 until editor.lineCount() }
      .firstOrNull { editor.bufferLineToVisualLine(it) != visualLine }
  }

  private fun getMotionToVisualLine(editor: VimEditor, caret: ImmutableVimCaret, line: Int): Motion {
    val intendedColumn = caret.vimLastColumn

    if (intendedColumn == LAST_COLUMN) {
      val normalisedColumn = injector.engineEditorHelper.normalizeVisualColumn(
        editor,
        line,
        intendedColumn,
        editor.mode.isEndAllowedIgnoringOnemore,
      )
      val newPos = VimVisualPosition(line, normalisedColumn, false)
      val newOffset = editor.visualPositionToOffset(newPos)
      val adjustedOffset = editor.normalizeOffset(newOffset, editor.isEndAllowed)
      return adjustedOffset.toAdjustedMotionOrError(intendedColumn)
    }

    if (line < 0) {
      // https://web.ea.pages.jetbrains.team/#/issue/266279
      // There is a weird exception for line < 0, but I don't understand how this may happen
      throw RuntimeException("Line is $line")
    }

    val visualColumn = injector.engineEditorHelper.inlayAwareColumnToVisualColumn(editor, line, intendedColumn)
    val newPos = VimVisualPosition(line, visualColumn, false)
    val offset = editor.visualPositionToOffset(newPos)
    val bufferLine = editor.offsetToBufferPosition(offset).line
    if (editor.isVirtualEditActive()) {
      val lineEndOffset = editor.getLineEndOffset(bufferLine)
      val lineEnd = editor.offsetToVisualPosition(lineEndOffset)
      if (lineEnd.line == line && newPos.column >= lineEnd.column) {
        return Motion.VirtualColumn(lineEndOffset, newPos, intendedColumn)
      }
    }
    val normalisedOffset = editor.normalizeOffset(bufferLine, offset, editor.isEndAllowed)
    val finalColumn = editor.offsetToVisualPosition(normalisedOffset).column
    return if (intendedColumn != finalColumn) {
      normalisedOffset.toAdjustedMotionOrError(intendedColumn)
    } else {
      normalisedOffset.toMotionOrError()
    }
  }

  override fun moveCaretToLineEnd(editor: VimEditor, line: Int, allowPastEnd: Boolean): Int {
    return editor.normalizeOffset(
      line,
      editor.getLineEndOffset(line, allowPastEnd),
      allowPastEnd,
    )
  }

  override fun moveCaretToLineStart(editor: VimEditor, line: Int): Int {
    if (line >= editor.lineCount()) {
      return editor.fileSize().toInt()
    }
    return editor.getLineStartOffset(line)
  }

  /**
   * This moves the caret to the start of the next/previous word/WORD.
   *
   * @param editor  The editor to move in
   * @param count   The number of words to skip
   * @param bigWord If true then find WORD, if false then find word
   * @return position
   */
  override fun findOffsetOfNextWord(editor: VimEditor, searchFrom: Int, count: Int, bigWord: Boolean): Motion {
    return findOffsetOfNextWord(editor.text(), searchFrom, count, bigWord, editor)
  }

  override fun findOffsetOfNextWord(
    text: CharSequence,
    searchFrom: Int,
    count: Int,
    bigWord: Boolean,
    editor: VimEditor,
  ): Motion {
    if ((searchFrom == 0 && count < 0) || (searchFrom >= text.length - 1 && count > 0)) {
      return Motion.Error
    }
    return (injector.searchHelper.findNextWord(text, editor, searchFrom, count, bigWord)).toMotionOrError()
  }

  override fun getHorizontalMotion(
    editor: VimEditor,
    caret: ImmutableVimCaret,
    charactersToMove: Int,
    allowPastEnd: Boolean,
    allowWrap: Boolean,
  ): Motion {
    if (editor.isVirtualEditActive()) {
      getVirtualHorizontalMotion(editor, caret, charactersToMove)?.let { return it }
    }

    val text = editor.text()
    val forward = isMoveForward(charactersToMove)
    val oldOffset = caret.offset
    var current = oldOffset
    repeat(charactersToMove.absoluteValue) {
      val newOffset = (if (forward) Graphemes.next(text, current) else Graphemes.prev(text, current)) ?: return@repeat
      current = if (forward) editor.skipPastSingleLineFold(newOffset) else editor.moveToSingleLineFoldStart(newOffset)
    }

    val offset = if (allowWrap) {
      var newOffset = current
      val oldLine = editor.offsetToBufferPosition(oldOffset).line
      val newLine = editor.offsetToBufferPosition(newOffset).line
      if (!allowPastEnd && forward && oldLine == newLine && newOffset == editor.getLineEndForOffset(newOffset)) {
        ++newOffset // here we skip the /n char and move caret one char forward
      }
      editor.normalizeOffset(newOffset, allowPastEnd)
    } else {
      editor.normalizeOffset(caret.getLine(), current, allowPastEnd)
    }

    return editor.moveToSingleLineFoldStart(offset).toMotionOrError()
  }

  private fun isMoveForward(charactersToMove: Int): Boolean = charactersToMove > 0

  /**
   * Returns the horizontal motion that ends past the end of the line, or null if it ends inside the text
   */
  private fun getVirtualHorizontalMotion(editor: VimEditor, caret: ImmutableVimCaret, count: Int): Motion? {
    val text = editor.text()
    val lineEndOffset = editor.getLineEndForOffset(caret.offset)
    val lineEnd = editor.offsetToVisualPosition(lineEndOffset)
    val column = if (caret.offset == lineEndOffset) caret.getVisualPosition().column else lineEnd.column

    if (count > 0) {
      var current = caret.offset
      var remaining = count
      while (remaining > 0 && current < lineEndOffset) {
        current = Graphemes.next(text, current) ?: break
        remaining--
      }
      if (current < lineEndOffset) return null
      return Motion.VirtualColumn(lineEndOffset, VimVisualPosition(lineEnd.line, column + remaining, false))
    }

    if (column <= lineEnd.column) return null
    val newColumn = column + count
    if (newColumn >= lineEnd.column) {
      return Motion.VirtualColumn(lineEndOffset, VimVisualPosition(lineEnd.line, newColumn, false))
    }
    var current = lineEndOffset
    repeat(lineEnd.column - newColumn) {
      current = Graphemes.prev(text, current) ?: return@repeat
    }
    return editor.normalizeOffset(caret.getLine(), current, false).toMotionOrError()
  }

  override fun moveCaretToRelativeLineStartSkipLeading(
    editor: VimEditor,
    caret: ImmutableVimCaret,
    linesOffset: Int,
  ): Int {
    val line = editor.normalizeVisualLine(caret.getVisualPosition().line + linesOffset)
    return moveCaretToLineStartSkipLeading(editor, editor.visualLineToBufferLine(line))
  }

  /**
   * This moves the caret next to the next/previous matching character on the current line
   *
   * @param caret  The caret to be moved
   * @param count  The number of occurrences to move to
   * @param ch     The character to search for
   * @param editor The editor to search in
   * @return True if [count] character matches were found, false if not
   */
  override fun moveCaretToBeforeNextCharacterOnLine(
    editor: VimEditor,
    caret: ImmutableVimCaret,
    count: Int,
    ch: Char,
  ): Int {
    val pos = injector.searchHelper.findNextCharacterOnLine(editor, caret, count, ch)

    return if (pos >= 0) {
      val step = if (count >= 0) 1 else -1
      pos - step
    } else {
      -1
    }
  }

  /**
   * This moves the caret to the next/previous matching character on the current line
   *
   * @param caret  The caret to be moved
   * @param count  The number of occurrences to move to
   * @param ch     The character to search for
   * @param editor The editor to search in
   * @return True if [count] character matches were found, false if not
   */
  override fun moveCaretToNextCharacterOnLine(editor: VimEditor, caret: ImmutableVimCaret, count: Int, ch: Char): Int {
    val pos = injector.searchHelper.findNextCharacterOnLine(editor, caret, count, ch)

    return if (pos >= 0) {
      pos
    } else {
      -1
    }
  }

  override fun setLastFTCmd(lastFTCmd: TillCharacterMotionType, lastChar: Char) {
    this.lastFTCmd = lastFTCmd
    this.lastFTChar = lastChar
  }

  override fun moveCaretToCurrentLineStart(editor: VimEditor, caret: ImmutableVimCaret): Int {
    val line = caret.getLine()
    return moveCaretToLineStart(editor, line)
  }

  override fun moveCaretToRelativeLineEnd(
    editor: VimEditor,
    caret: ImmutableVimCaret,
    cntForward: Int,
    allowPastEnd: Boolean,
  ): Int {
    val line = editor.normalizeVisualLine(caret.getVisualPosition().line + cntForward)

    return if (line < 0) {
      0
    } else {
      moveCaretToLineEnd(editor, editor.visualLineToBufferLine(line), allowPastEnd)
    }
  }

  override fun moveCaretToRelativeLineEndSkipTrailing(
    editor: VimEditor,
    caret: ImmutableVimCaret,
    linesOffset: Int,
  ): Int {
    val line = editor.visualLineToBufferLine(
      editor.normalizeVisualLine(caret.getVisualPosition().line + linesOffset),
    )
    return moveCaretToLineEndSkipTrailing(editor, line)
  }

  override fun repeatLastMatchChar(editor: VimEditor, caret: ImmutableVimCaret, count: Int): Int {
    var res = -1
    val startPos = editor.currentCaret().offset
    when (lastFTCmd) {
      TillCharacterMotionType.LAST_F -> res = moveCaretToNextCharacterOnLine(editor, caret, -count, lastFTChar)
      TillCharacterMotionType.LAST_SMALL_F -> res = moveCaretToNextCharacterOnLine(editor, caret, count, lastFTChar)

      TillCharacterMotionType.LAST_T -> {
        res = moveCaretToBeforeNextCharacterOnLine(editor, caret, -count, lastFTChar)
        if (res == startPos && abs(count) == 1) {
          res = moveCaretToBeforeNextCharacterOnLine(editor, caret, -2 * count, lastFTChar)
        }
      }

      TillCharacterMotionType.LAST_SMALL_T -> {
        res = moveCaretToBeforeNextCharacterOnLine(editor, caret, count, lastFTChar)
        if (res == startPos && abs(count) == 1) {
          res = moveCaretToBeforeNextCharacterOnLine(editor, caret, 2 * count, lastFTChar)
        }
      }
    }

    return res
  }

  override fun moveCaretToCurrentLineStartSkipLeading(editor: VimEditor, caret: ImmutableVimCaret): Int {
    val line = caret.getLine()
    return moveCaretToLineStartSkipLeading(editor, line)
  }

  override fun moveCaretToMark(caret: ImmutableVimCaret, ch: Char, toLineStart: Boolean): Motion {
    val markService = injector.markService
    val mark = markService.getMark(caret, ch) ?: return Motion.Error

    val editor = caret.editor

    val line = mark.line

    if (editor.getPath() == mark.filepath) {
      val offset = if (toLineStart) {
        moveCaretToLineStartSkipLeading(editor, line)
      } else {
        editor.bufferPositionToOffset(BufferPosition(line, mark.col, false))
      }
      return offset.toMotionOrError()
    }

    // TODO [vakhitov] It is super super super wrong.
    // TODO [vakhitov] We should remove all of the secondary carets and return an offset of the primary one
    val markPosition = BufferPosition(line, if (toLineStart) 0 else mark.col)
    val markEditor = injector.file.selectEditor(editor.projectId, mark.filepath, mark.protocol, markPosition)
      ?: return Motion.Error
    // todo should we move all the carets or only one?
    for (carett in markEditor.carets()) {
      val offset = if (toLineStart) {
        moveCaretToLineStartSkipLeading(markEditor, line)
      } else {
        // todo should it be the same as getting offset above?
        markEditor.bufferPositionToOffset(BufferPosition(line, mark.col))
      }
      carett.moveToOffset(offset)
    }
    // TODO remove secondary carets and return result for primary caret
    return Motion.Error
  }

  override fun moveCaretToMarkRelative(caret: ImmutableVimCaret, count: Int): Motion {
    val markService = injector.markService
    val mark = markService.getRelativeLowercaseMark(caret, count) ?: return Motion.Error
    val offset = caret.editor.bufferPositionToOffset(BufferPosition(mark.line, mark.col, false))
    return offset.toMotionOrError()
  }

  // Engine has no change list (it lives on the frontend). Frontend MotionGroup overrides.
  override fun moveCaretToChange(editor: VimEditor, caret: ImmutableVimCaret, count: Int): Motion {
    injector.messages.showErrorMessage(editor, injector.messages.message("E664"))
    return Motion.Error
  }

  override fun moveCaretToJump(editor: VimEditor, caret: ImmutableVimCaret, count: Int): Motion {
    var jump = firstJump(editor, count)
    while (jump != null) {
      if (jump.source is JumpSource.Diff && injector.jumpService.showInDiff(editor, jump)) {
        return Motion.NoMotion
      }
      if (jump.isInFile) {
        return moveCaretToJumpInFile(editor, jump)
      }
      jump = dropJumpToClosedDiff(editor, jump, isGoingBack = count < 0)
    }
    return Motion.Error
  }

  /**
   * The jump [count] steps away from the current spot of the jump list
   *
   * Leaving the newest end of the list first adds the place of the caret, so a jump forward can bring the user back
   * here. It replaces an older jump to the same place, e.g. one the IDE recorded, so the caret never jumps to where it
   * already is.
   */
  private fun firstJump(editor: VimEditor, count: Int): Jump? {
    val jumpService = injector.jumpService
    val isAtNewestEnd = jumpService.getJumpSpot(editor) == -1
    if (!isAtNewestEnd) return jumpService.getJump(editor, count)

    val hasOlderJump = count < 0 && jumpService.getJumps(editor).size + count >= 0
    if (!hasOlderJump) return null
    val here = jumpService.jumpAtCaret(editor) ?: return jumpService.getJump(editor, count)
    jumpService.addJump(editor, here, true)
    // The newest jump is the place of the caret now, so the jump to take is one step further
    return jumpService.getJump(editor, count - 1)
  }

  /**
   * Removes a jump that only its diff could show, now that the diff is closed, and returns the next jump the same way
   *
   * The list is one shorter afterwards: the next older jump is at the current spot, and the next newer one a step
   * forward.
   */
  private fun dropJumpToClosedDiff(editor: VimEditor, jump: Jump, isGoingBack: Boolean): Jump? {
    injector.jumpService.removeJump(editor, jump)
    return injector.jumpService.getJump(editor, if (isGoingBack) 0 else 1)
  }

  private fun moveCaretToJumpInFile(editor: VimEditor, jump: Jump): Motion {
    val position = BufferPosition(jump.line, jump.col, false)
    if (editor.getPath() == jump.filepath) {
      return editor.bufferPositionToOffset(position).toMotionOrError()
    }

    val editorOfFile = injector.file.selectEditor(editor.projectId, jump.filepath, jump.protocol, position)
      ?: return Motion.Error
    val offset = editorOfFile.normalizeOffset(editorOfFile.bufferPositionToOffset(position), false)
    editorOfFile.currentCaret().moveToOffset(offset)
    // The caret moved in another editor, so there is nothing to move in this one
    return Motion.NoMotion
  }

  /**
   * Walks [count] entries up the tag stack, see "h CTRL-T"
   */
  override fun moveCaretToTagForward(editor: VimEditor, caret: ImmutableVimCaret, count: Int): Motion {
    val tagService = injector.tagService
    if (tagService.getEntries(editor).isEmpty()) {
      injector.messages.showErrorMessage(editor, injector.messages.message("E73"))
      return Motion.Error
    }

    val entry = tagService.pop(editor, count)
    if (entry == null) {
      injector.messages.showErrorMessage(editor, injector.messages.message("E555"))
      return Motion.Error
    }

    injector.jumpService.saveJumpLocation(editor)
    return moveCaretToTagPosition(editor, entry)
  }

  /**
   * Walks [count] entries back down the tag stack, see "h :tag"
   */
  override fun moveCaretToTagDown(
    editor: VimEditor,
    caret: ImmutableVimCaret,
    context: ExecutionContext,
    count: Int,
  ): Motion {
    val tagService = injector.tagService
    if (tagService.getEntries(editor).isEmpty()) {
      injector.messages.showErrorMessage(editor, injector.messages.message("E73"))
      return Motion.Error
    }

    return when (val move = tagService.moveDown(editor, count)) {
      is TagStackMove.AtTop -> {
        injector.messages.showErrorMessage(editor, injector.messages.message("E556"))
        Motion.Error
      }

      is TagStackMove.ToKnownPosition -> {
        injector.jumpService.saveJumpLocation(editor)
        moveCaretToTagPosition(editor, move.landing)
      }

      is TagStackMove.ToTag -> {
        injector.jumpService.saveJumpLocation(editor)
        resolveTagAgain(editor, context, move.redone)
      }
    }
  }

  private fun moveCaretToTagPosition(editor: VimEditor, entry: TagStackEntry): Motion {
    val lp = BufferPosition(entry.line, entry.col, false)
    return if (editor.getPath() != entry.filepath) {
      injector.file.selectEditor(editor.projectId, entry.filepath, entry.protocol, lp)?.let { newEditor ->
        newEditor.currentCaret()
          .moveToOffset(newEditor.normalizeOffset(newEditor.bufferPositionToOffset(lp), false))
      }
      // The caret has already been moved, in the editor we switched to
      Motion.Error
    } else {
      editor.bufferPositionToOffset(lp).toMotionOrError()
    }
  }

  /**
   * Asks the IDE for the tag again, because nothing was ever recorded past this jump
   *
   * The IDE resolves whatever the caret is on, so the caret goes back to where the tag was originally jumped from
   * first - that is where the identifier is.
   */
  private fun resolveTagAgain(editor: VimEditor, context: ExecutionContext, entry: TagStackEntry): Motion {
    val lp = BufferPosition(entry.line, entry.col, false)
    val target = if (editor.getPath() != entry.filepath) {
      injector.file.selectEditor(editor.projectId, entry.filepath, entry.protocol, lp)
    } else {
      editor
    } ?: return Motion.Error

    target.currentCaret().moveToOffset(target.normalizeOffset(target.bufferPositionToOffset(lp), false))
    // The jump is already on the stack, so the IDE navigation must not push it again
    injector.actionExecutor.executeAction(
      target,
      name = "GotoDeclaration",
      context = context,
      place = TagStackPlace.TAG_STACK_PLACE,
    )
    // The caret has already been moved
    return Motion.Error
  }

  override fun getMotionRange(
    editor: VimEditor,
    caret: ImmutableVimCaret,
    context: ExecutionContext,
    argument: Argument,
    operatorArguments: OperatorArguments,
    expandCollapsedFolds: Boolean,
  ): TextRange? {
    if (argument !is Argument.Motion) {
      throw RuntimeException("Unexpected argument passed to getMotionRange2: $argument")
    }

    var start: Int
    var end: Int
    var isForwardMotion = false

    val action = argument.motion
    when (action) {
      is MotionActionHandler -> {
        // This is where we are now
        start = caret.offset

        // Execute the motion (without moving the cursor) and get where we end
        val motion = action.getHandlerOffset(editor, caret, context, argument.argument, operatorArguments)
        if (Motion.NoMotion == motion) return null
        if (Motion.Error == motion) {
          // A forward word motion fails at the end of the file, but with a pending operator Vim ignores the failure
          // and applies the operator to the rest of the file instead
          if (!action.clampToEndOfFileWhenOperatorPending) return null
          end = editor.fileSize().toInt()
        } else {
          end = (motion as AbsoluteOffset).offset
        }
        isForwardMotion = end >= start

        // A blockwise force (o_CTRL-V) turns the motion's two endpoints into a rectangular block. The block's own
        // machinery (VimBlockSelection) handles the column range, including the inclusive right column.
        if (argument.forcedMotion === SelectionType.BLOCK_WISE) {
          return VimBlockSelection(start, end, editor, false).toVimTextRange()
        }

        // If inclusive, add the last character to the range. A forced motion modifier (o_v) can override the type.
        if (argument.getEffectiveMotionType() === MotionType.INCLUSIVE) {
          if (start > end) {
            if (start < editor.fileSize() && !editor.isVirtualLineEnd(start)) start++
          } else {
            if (end < editor.fileSize() && !editor.isVirtualLineEnd(end)) end++
          }
        }
      }

      is TextObjectActionHandler -> {
        val range: TextRange =
          action.getRange(editor, caret, context, operatorArguments.count1, operatorArguments.count0) ?: return null
        start = range.startOffset
        end = range.endOffset
        if (argument.isLinewiseMotion()) end--
      }

      is ExternalActionHandler -> {
        val range: TextRange = action.getRange(caret) ?: return null
        start = range.startOffset
        end = range.endOffset
        if (argument.isLinewiseMotion()) end--
      }

      else -> throw RuntimeException("Commands doesn't take " + action.javaClass.simpleName + " as an operator")
    }

    // Normalize the range
    if (start > end) {
      val t = start
      start = end
      end = t
    }

    // If we are a linewise motion we need to normalize the start and stop then move the start to the beginning
    // of the line and move the end to the end of the line.
    if (argument.isLinewiseMotion()) {
      start = editor.getLineStartForOffset(start)
      end = if (caret.getBufferPosition().line != editor.lineCount() - 1) {
        min((editor.getLineEndForOffset(end) + 1).toLong(), editor.fileSize()).toInt()
      } else {
        editor.getLineEndForOffset(end)
      }
    }

    // :help exclusive - if the motion is exclusive and the end of the motion is in column 1, the end of the motion is
    // moved to the end of the previous line and the motion becomes inclusive. If, additionally, the start of the
    // motion was at or before the first non-blank in the line, the motion becomes linewise.
    // The linewise half of the rule is applied by the operators (see getDeleteRangeAndType and yankMotion), which
    // recognise it by the end of the range still being in column 1, so only adjust the end for the inclusive half.
    // Backward motions are not adjusted. Vim skips the adjustment for the ones that would be affected in practice,
    // e.g. <BS> and h wrapping to the previous line set CA_NO_ADJ_OP_END in nv_left
    if (action is MotionActionHandler && action.motionType === MotionType.EXCLUSIVE && isForwardMotion) {
      val startPosition = editor.offsetToBufferPosition(start)
      val endPosition = editor.offsetToBufferPosition(end)
      if (endPosition.column == 0 && endPosition.line > startPosition.line && editor.anyNonWhitespace(start, -1)) {
        end = max(start, editor.getLineEndOffset(endPosition.line - 1))
      }
    }

    // This is a kludge for dw, dW, and d[w. Without this kludge, an extra newline is operated when it shouldn't be.
    val text = editor.text().subSequence(start, end).toString()
    val lastNewLine = text.lastIndexOf('\n')
    if (lastNewLine > 0) {
      val id = action.id
      if (id == "VimMotionWordRightAction" || id == "VimMotionBigWordRightAction" || id == "VimMotionCamelRightAction") {
        if (!editor.anyNonWhitespace(end, -1)) {
          end = start + lastNewLine
        }
      }
    }

    val shouldExpandCollapsedFolds =
      expandCollapsedFolds && (action as? MotionActionHandler)?.expandCollapsedFolds != false
    if (shouldExpandCollapsedFolds) {
      return expandRangeForCollapsedFolds(editor, caret, start, end, argument.isLinewiseMotion())
    }

    return TextRange(start, end)
  }

  /**
   * Expands operator range to include collapsed folds when appropriate.
   *
   * A range that reaches into the hidden text of a collapsed single-line fold expands to the whole fold.
   * Linewise operators on the header line of a fold spanning several lines (e.g. `dd`) expand to the whole fold.
   * Character-wise operators expand to such a fold only when the range reaches the fold boundary
   * ([VimFoldRegion.startOffset], often the newline after `{` on the header line).
   */
  private fun expandRangeForCollapsedFolds(
    editor: VimEditor,
    caret: ImmutableVimCaret,
    start: Int,
    end: Int,
    linewise: Boolean,
  ): TextRange {
    val startOutsideFold = editor.moveToSingleLineFoldStart(start)
    val endOutsideFold = editor.skipPastSingleLineFold(end)
    return expandRangeForCollapsedMultiLineFold(editor, caret, startOutsideFold, endOutsideFold, linewise)
  }

  private fun expandRangeForCollapsedMultiLineFold(
    editor: VimEditor,
    caret: ImmutableVimCaret,
    start: Int,
    end: Int,
    linewise: Boolean,
  ): TextRange {
    val rangeStartLine = editor.offsetToBufferPosition(start).line
    val rangeEndLine = editor.offsetToBufferPosition(max(start, end - 1)).line
    val collapsedFold =
      editor.getCollapsedFoldRegionAtVisualStartLine(rangeStartLine) ?: editor.getCollapsedFoldRegionAtVisualStartLine(
        rangeEndLine
      ) ?: return TextRange(start, end)

    if (editor.document.getRangeGuard(collapsedFold.startOffset, collapsedFold.endOffset) != null) {
      return TextRange(start, end)
    }

    val shouldExpand = linewise || start + 1 >= collapsedFold.startOffset
    if (!shouldExpand) {
      return TextRange(start, end)
    }

    var expandedStart = min(start, collapsedFold.startOffset)
    var expandedEnd = max(end, collapsedFold.endOffset)
    if (linewise) {
      expandedStart = editor.getLineStartForOffset(expandedStart)
      expandedEnd = normalizeLinewiseMotionEnd(editor, caret, expandedEnd)
    }

    return TextRange(expandedStart, expandedEnd)
  }

  private fun normalizeLinewiseMotionEnd(editor: VimEditor, caret: ImmutableVimCaret, end: Int): Int {
    return if (caret.getBufferPosition().line != editor.lineCount() - 1) {
      min((editor.getLineEndForOffset(end - 1) + 1).toLong(), editor.fileSize()).toInt()
    } else {
      editor.getLineEndForOffset(end)
    }
  }

  override fun moveCaretToColumn(editor: VimEditor, caret: ImmutableVimCaret, count: Int, allowEnd: Boolean): Motion {
    val line = caret.getLine()
    if (editor.isVirtualEditActive() && count > editor.lineLength(line)) {
      val lineEndOffset = editor.getLineEndOffset(line)
      val lineEnd = editor.offsetToVisualPosition(lineEndOffset)
      val column = lineEnd.column + count - editor.lineLength(line)
      return Motion.VirtualColumn(lineEndOffset, VimVisualPosition(lineEnd.line, column, false))
    }
    val column = editor.normalizeColumn(line, count, allowEnd)
    val offset = editor.bufferPositionToOffset(BufferPosition(line, column, false))
    return if (column != count) {
      Motion.AdjustedOffset(offset, count)
    } else {
      AbsoluteOffset(offset)
    }
  }

  override fun moveCaretToLineWithSameColumn(
    editor: VimEditor,
    line: Int,
    caret: ImmutableVimCaret,
  ): @Range(from = 0, to = Int.MAX_VALUE.toLong()) Int {
    var l = line
    val c = if (l < 0) {
      l = 0
      0
    } else if (l >= editor.lineCount()) {
      l = editor.normalizeLine(editor.lineCount() - 1)
      editor.lineLength(l)
    } else {
      bufferColumnAtIntendedColumn(editor, l, caret.vimLastColumn)
    }
    val newPos = BufferPosition(l, editor.normalizeColumn(l, c, false))
    return editor.bufferPositionToOffset(newPos)
  }

  private fun bufferColumnAtIntendedColumn(editor: VimEditor, line: Int, intendedColumn: Int): Int {
    val visualLine = editor.bufferLineToVisualLine(line)
    val visualColumn = injector.engineEditorHelper.inlayAwareColumnToVisualColumn(editor, visualLine, intendedColumn)
    val position = editor.visualPositionToBufferPosition(VimVisualPosition(visualLine, visualColumn, false))
    return if (position.line == line) position.column else intendedColumn
  }

  override fun moveCaretToLinePercent(
    editor: VimEditor,
    caret: ImmutableVimCaret,
    count: Int,
  ): @Range(from = 0, to = Int.MAX_VALUE.toLong()) Int {
    return moveCaretToLineWithStartOfLineOption(
      editor,
      editor.normalizeLine(
        (editor.lineCount() * count.coerceIn(
          0, 100
        ) + 99) / 100 - 1
      ), // TODO why do we have this 99? (It is there since 2003)
      caret,
    )
  }

  override fun moveCaretToMatchingPair(editor: VimEditor, caret: ImmutableVimCaret): Motion {
    return findMatchingPairOnCurrentLine(editor, caret)?.toMotionOrError() ?: Motion.Error
  }

  override fun moveCaretToLineWithStartOfLineOption(
    editor: VimEditor,
    line: Int,
    caret: ImmutableVimCaret,
  ): @Range(from = 0, to = Int.MAX_VALUE.toLong()) Int {
    return if (injector.options(editor).startofline) {
      moveCaretToLineStartSkipLeading(editor, line)
    } else {
      moveCaretToLineWithSameColumn(editor, line, caret)
    }
  }

  override fun moveCaretToCurrentLineEnd(editor: VimEditor, caret: ImmutableVimCaret): Int {
    val (line) = caret.getVisualPosition()
    val lastVisualLineColumn = editor.getLastVisualLineColumnNumber(line)
    val visualEndOfLine = VimVisualPosition(line, lastVisualLineColumn, true)
    return moveCaretToLineEnd(editor, editor.visualPositionToBufferPosition(visualEndOfLine).line, true)
  }

  override fun moveCaretToLineStartSkipLeading(editor: VimEditor, line: Int): Int {
    return editor.getLeadingCharacterOffset(line)
  }

  override fun moveCaretToLineEndSkipTrailing(editor: VimEditor, line: Int): Int {
    val start = editor.getLineStartOffset(line)
    val end = editor.getLineEndOffset(line, true)
    val chars = editor.text()
    var pos = end
    for (offset in end downTo start + 1) {
      if (offset >= chars.length) {
        break
      }

      if (!Character.isWhitespace(chars[offset])) {
        pos = offset
        break
      }
    }

    return pos
  }

  companion object {
    const val LAST_COLUMN: Int = 9999
  }
}

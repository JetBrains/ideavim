/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.action.ex

import com.maddyhome.idea.vim.action.change.VimRedoBuffer
import com.maddyhome.idea.vim.api.CommandLineType
import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.ImmutableVimCaret
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.command.Argument
import com.maddyhome.idea.vim.command.Command
import com.maddyhome.idea.vim.group.visual.VimSelection
import com.maddyhome.idea.vim.group.visual.VimSimpleSelection
import com.maddyhome.idea.vim.handler.ExternalActionHandler
import com.maddyhome.idea.vim.helper.exitVisualMode
import com.maddyhome.idea.vim.state.mode.SelectionType
import com.maddyhome.idea.vim.state.mode.inVisualMode
import com.maddyhome.idea.vim.state.mode.selectionType
import com.maddyhome.idea.vim.vimscript.model.ExecutionResult
import kotlin.math.max
import kotlin.math.min

/**
 * An Ex command used as the motion of an operator, e.g. `d:normal! 6l<CR>` or the operator-pending mapping
 * `onoremap in( :<C-U>normal! f(vi(<CR>`.
 *
 * The command has to run before the operator, because operators run caret by caret and the command can run its own
 * per-caret actions. The operator then applies to the Visual area if the command started Visual mode, otherwise to the
 * text the carets moved over, charwise exclusive.
 */
object ExCommandMotion {
  /**
   * Returns [command] with the Ex command motion replaced by the range it selected, [command] itself if its motion is
   * not an Ex command, or null if there is nothing for the operator to act on.
   */
  fun resolve(editor: VimEditor, context: ExecutionContext, command: Command): Command? {
    val motion = command.argument as? Argument.Motion ?: return command
    val exString = motion.argument as? Argument.ExString ?: return command
    if (!exString.isExCommand) return command

    val startOffsets = editor.carets().associateWith { it.offset }
    // `.` repeats the operator with its motion, not the commands the motion ran
    val result = VimRedoBuffer.replaying { executeCommandLine(editor, context, exString.string) }
    if (result is ExecutionResult.Error) return null

    // A blockwise Visual area is applied charwise
    val isLinewise = editor.mode.selectionType == SelectionType.LINE_WISE
    val ranges = if (editor.inVisualMode) collectSelectionsAndExitVisual(editor) else movedOverRanges(editor, startOffsets)
    if (ranges.isEmpty()) return null

    val resolvedMotion = Argument.Motion(ExternalActionHandler(ranges, isLinewise), motion.forcedMotion)
    return command.copy(argument = resolvedMotion)
  }

  private val Argument.ExString.isExCommand: Boolean
    get() = type == CommandLineType.Command && processing == null

  private fun collectSelectionsAndExitVisual(editor: VimEditor): Map<ImmutableVimCaret, VimSelection> {
    val selections = editor.collectSelections().orEmpty().toMap<ImmutableVimCaret, VimSelection>()
    editor.exitVisualMode()
    return selections
  }

  private fun movedOverRanges(
    editor: VimEditor,
    startOffsets: Map<out ImmutableVimCaret, Int>,
  ): Map<ImmutableVimCaret, VimSelection> =
    editor.carets().mapNotNull { caret ->
      val startOffset = startOffsets[caret]
      if (startOffset == null || startOffset == caret.offset) return@mapNotNull null
      val start = min(startOffset, caret.offset)
      val end = max(startOffset, caret.offset)
      caret to VimSimpleSelection.createWithNative(start, end, start, end, SelectionType.CHARACTER_WISE, editor)
    }.toMap()
}

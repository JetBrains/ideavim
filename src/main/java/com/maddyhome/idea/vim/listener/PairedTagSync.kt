/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.listener

import com.intellij.openapi.extensions.ExtensionPointName
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.common.ModeChangeListener
import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.annotations.ApiStatus

internal val pairedTagSyncEP = ExtensionPointName.create<PairedTagSync>("IdeaVIM.pairedTagSync")

/**
 * Keeps the names of an opening and a closing tag the same in an IDE that doesn't do it for IdeaVim's changes
 */
@ApiStatus.Internal
interface PairedTagSync : ModeChangeListener {
  /** Performs [command] and renames the other tag of each pair it changed */
  fun renamePairedTagsAfter(editor: VimEditor, command: () -> Unit)
}

internal fun renamePairedTagsAfter(editor: VimEditor, command: () -> Unit) {
  val sync = pairedTagSyncEP.extensionList.firstOrNull() ?: return command()
  sync.renamePairedTagsAfter(editor, command)
}

internal object PairedTagSyncModeListener : ModeChangeListener {
  override fun modeChanged(editor: VimEditor, oldMode: Mode) {
    pairedTagSyncEP.extensionList.firstOrNull()?.modeChanged(editor, oldMode)
  }
}

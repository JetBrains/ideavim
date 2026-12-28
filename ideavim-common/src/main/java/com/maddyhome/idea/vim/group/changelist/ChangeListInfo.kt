/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.group.changelist

import com.intellij.platform.rpc.topics.ProjectRemoteTopic
import com.maddyhome.idea.vim.api.LineShift
import kotlinx.serialization.Serializable

/** Shifts and new entries travel together so the frontend applies them in document order. */
@Serializable
sealed interface ChangeListEvent {
  @Serializable
  data class Add(
    val line: Int,
    val col: Int,
    val filepath: String,
    val protocol: String,
    val timestamp: Long,
  ) : ChangeListEvent

  @Serializable
  data class Shift(val shift: LineShift) : ChangeListEvent
}

val CHANGE_LIST_REMOTE_TOPIC: ProjectRemoteTopic<ChangeListEvent> =
  ProjectRemoteTopic("ideavim.changelist", ChangeListEvent.serializer())

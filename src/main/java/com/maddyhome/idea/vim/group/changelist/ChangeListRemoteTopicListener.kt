/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.group.changelist

import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.platform.project.projectId
import com.intellij.platform.rpc.topics.ProjectRemoteTopic
import com.intellij.platform.rpc.topics.ProjectRemoteTopicListener

internal class ChangeListRemoteTopicListener : ProjectRemoteTopicListener<ChangeListEvent> {
  override val topic: ProjectRemoteTopic<ChangeListEvent> = CHANGE_LIST_REMOTE_TOPIC

  override fun handleEvent(project: Project, event: ChangeListEvent) {
    val changes = service<ChangeListService>()
    val projectId = project.projectId().serializeToString()
    when (event) {
      is ChangeListEvent.Shift -> changes.shiftChanges(projectId, event.shift)
      is ChangeListEvent.Add -> changes.addChange(
        projectId,
        ChangeListService.Change(event.line, event.col, event.filepath, event.protocol),
      )
    }
  }
}

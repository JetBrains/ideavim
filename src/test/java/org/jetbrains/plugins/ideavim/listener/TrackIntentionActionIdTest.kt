/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.listener

import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.idea.TestFor
import com.intellij.ide.actions.ApplyIntentionAction
import com.intellij.notification.ActionCenter
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiFile
import com.intellij.testFramework.TestActionEvent
import com.maddyhome.idea.vim.listener.IdeaSpecifics
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TrackIntentionActionIdTest : VimTestCase() {
  @Test
  @TestFor(issues = ["VIM-2541"])
  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  fun `tracking an intention reports that it has no action id`() {
    configureByText("| item | description |\n| ---- | ------------ |\n| ${c}foo | bar |\n")
    enterCommand("set trackactionids")

    val before = ActionCenter.getNotifications(fixture.project).map { it.id }.toSet()
    ApplicationManager.getApplication().invokeAndWait {
      val action = ApplyIntentionAction(ReformatTable(), "Reformat table", fixture.editor, fixture.file)
      val context = SimpleDataContext.builder()
        .add(CommonDataKeys.PROJECT, fixture.project)
        .add(CommonDataKeys.HOST_EDITOR, fixture.editor)
        .add(CommonDataKeys.EDITOR, fixture.editor)
        .build()
      IdeaSpecifics.VimActionListener().beforeActionPerformed(action, TestActionEvent.createTestEvent(action, context))
    }
    val notification = ActionCenter.getNotifications(fixture.project).last { it.id !in before }

    try {
      assertTrue("Intention \"Reformat table\" does not have an action ID" in notification.content, notification.content)
      assertFalse("Cannot detect action ID" in notification.content, notification.content)
    } finally {
      notification.expire()
    }
  }

  private class ReformatTable : IntentionAction {
    override fun getText() = "Reformat table"
    override fun getFamilyName() = "Reformat table"
    override fun isAvailable(project: Project, editor: Editor?, file: PsiFile?) = true
    override fun invoke(project: Project, editor: Editor?, file: PsiFile?) {}
    override fun startInWriteAction() = false
  }
}

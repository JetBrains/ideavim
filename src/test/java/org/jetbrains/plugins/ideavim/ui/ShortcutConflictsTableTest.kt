/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.ui

import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.ui.ComboBoxTableRenderer
import com.intellij.openapi.ui.popup.ListPopup
import com.intellij.openapi.util.Disposer
import com.intellij.ui.UiInterceptors
import com.maddyhome.idea.vim.key.ShortcutOwner
import com.maddyhome.idea.vim.key.ShortcutOwnerInfo
import com.maddyhome.idea.vim.ui.VimEmulationConfigurable
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import java.awt.event.KeyEvent
import java.awt.event.MouseEvent
import java.awt.image.BufferedImage
import javax.swing.JLabel
import javax.swing.JTable
import javax.swing.KeyStroke
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ShortcutConflictsTableTest : VimTestCase() {
  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Esc is shown as the editor Escape action`() {
    val model = VimEmulationConfigurable.VimShortcutConflictsTable.Model()
    val esc = KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0)
    val row = model.rows.find { it.keyStroke == esc }
    assertNotNull(row, "Esc should be listed in the shortcut conflicts")
    assertSame(ActionManager.getInstance().getAction(IdeActions.ACTION_EDITOR_ESCAPE), row.action)
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `edited handler keeps showing its value when the table repaints`() {
    val model = modelWithVimHandlerInFirstRowOnly()
    suppressHandlerPopup()

    ApplicationManager.getApplication().invokeAndWait {
      val table = VimEmulationConfigurable.VimShortcutConflictsTable(model)
      table.setSize(600, table.rowHeight * model.rowCount)
      clickToEdit(table, row = 0, column = HANDLER_COLUMN)
      val editor = table.editorComponent as JLabel

      paintOffscreen(table)

      assertSame(table, editor.parent, "The handler editor was taken out of the table")
      assertEquals(ShortcutOwner.VIM.toString(), editor.text)
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `handler chosen in the editor is stored in the model`() {
    val model = modelWithVimHandlerInFirstRowOnly()
    suppressHandlerPopup()

    ApplicationManager.getApplication().invokeAndWait {
      val table = VimEmulationConfigurable.VimShortcutConflictsTable(model)
      table.setSize(600, table.rowHeight * model.rowCount)
      clickToEdit(table, row = 0, column = HANDLER_COLUMN)
      paintOffscreen(table)

      (table.cellEditor as ComboBoxTableRenderer<*>).chooseItem(ShortcutOwner.IDE.ordinal)

      assertFalse(table.isEditing)
      assertEquals(ShortcutOwnerInfo.allIde, model.rows[0].owner)
      assertEquals(ShortcutOwnerInfo.allUndefined, model.rows[1].owner)
    }
  }

  private fun modelWithVimHandlerInFirstRowOnly(): VimEmulationConfigurable.VimShortcutConflictsTable.Model {
    val model = VimEmulationConfigurable.VimShortcutConflictsTable.Model()
    assertTrue(model.rows.size >= 2, "Expected at least two shortcut conflicts")
    model.rows.forEach { it.owner = ShortcutOwnerInfo.allUndefined }
    model.rows[0].owner = ShortcutOwnerInfo.allVim
    return model
  }

  private fun suppressHandlerPopup() {
    val interceptor = object : UiInterceptors.UiInterceptor<ListPopup>(ListPopup::class.java) {
      override fun doIntercept(component: ListPopup) = Disposer.dispose(component)
    }
    UiInterceptors.registerPossible(fixture.testRootDisposable, interceptor)
  }

  private fun clickToEdit(table: JTable, row: Int, column: Int) {
    val cell = table.getCellRect(row, column, true)
    val click = MouseEvent(table, MouseEvent.MOUSE_PRESSED, 0, 0, cell.centerX.toInt(), cell.centerY.toInt(), 1, false)
    table.editCellAt(row, column, click)
  }

  private fun paintOffscreen(table: JTable) {
    val image = BufferedImage(table.width, table.height, BufferedImage.TYPE_INT_ARGB)
    table.paint(image.graphics)
  }

  private companion object {
    const val HANDLER_COLUMN = 2
  }
}

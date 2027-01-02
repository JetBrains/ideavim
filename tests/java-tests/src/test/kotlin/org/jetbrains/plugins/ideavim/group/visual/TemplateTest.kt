/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

@file:Suppress("RemoveCurlyBracesFromTemplate")

package org.jetbrains.plugins.ideavim.group.visual

import com.intellij.codeInsight.lookup.Lookup
import com.intellij.codeInsight.lookup.LookupManager
import com.intellij.codeInsight.template.Template
import com.intellij.codeInsight.template.TemplateManager
import com.intellij.codeInsight.template.impl.TemplateManagerImpl
import com.intellij.ide.DataManager
import com.intellij.injected.editor.EditorWindow
import com.intellij.openapi.application.ApplicationManager
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiExpression
import com.intellij.psi.PsiMethodCallExpression
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.refactoring.introduceVariable.IntroduceVariableHandler
import com.intellij.refactoring.rename.inplace.VariableInplaceRenameHandler
import com.intellij.testFramework.PlatformTestUtil
import com.intellij.testFramework.fixtures.CodeInsightTestUtil.doInlineRename
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.state.mode.Mode
import com.maddyhome.idea.vim.state.mode.SelectionType
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimJavaTestCase
import org.jetbrains.plugins.ideavim.assertModeDoesNotChange
import org.jetbrains.plugins.ideavim.waitAndAssertMode
import org.jetbrains.plugins.ideavim.waitUntilSelectionUpdated
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInfo
import org.junit.jupiter.api.assertNotNull
import kotlin.test.fail

@TestWithoutNeovim(reason = SkipNeovimReason.TEMPLATES)
class TemplateTest : VimJavaTestCase() {
  @BeforeEach
  override fun setUp(testInfo: TestInfo) {
    super.setUp(testInfo)
    TemplateManagerImpl.setTemplateTesting(fixture.testRootDisposable)
  }

  @Test
  fun `test accept lookup in inline rename`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=keep")
    startRenaming(VariableInplaceRenameHandler())
    val lookupValue = fixture.lookupElementStrings?.get(0) ?: fail()
    ApplicationManager.getApplication().invokeAndWait {
      fixture.finishLookup(Lookup.NORMAL_SELECT_CHAR)
    }
    assertState(Mode.NORMAL())
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int ${lookupValue} = 5;
        |  }
        |}
      """.trimMargin()
    )
  }

  @Test
  fun `test typing with inline rename`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState(Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int ${s}my${c}Var${se} = 5;
        |  }
        |}
      """.trimMargin()
    )

    typeText("myNewVar", "<CR>")

    assertState(Mode.NORMAL())
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int myNewVa${c}r = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateFinished()
  }

  @Test
  fun `test typing at start of inline rename`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState(Mode.SELECT(SelectionType.CHARACTER_WISE))

    ApplicationManager.getApplication().invokeAndWait {
      LookupManager.hideActiveLookup(fixture.project)
    }

    // <Left> will move the caret to the start of the selection, removing it as well
    typeText("<Left>")
    assertState(Mode.INSERT)
    typeText("pre" + "<CR>")

    // Accepting the rename switches to Normal mode, moving the caret back one character
    assertState(Mode.NORMAL())
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int pr${c}emyVar = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateFinished()
  }


  @Test
  fun `test motion left at start of rename symbol removes Select mode without cancelling rename`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int ${c}myVar = 5;
        |  }
        |}
      """.trimMargin()
    )
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState(Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int ${s}${c}myVar${se} = 5;
        |  }
        |}
      """.trimMargin()
    )

    ApplicationManager.getApplication().invokeAndWait {
      LookupManager.hideActiveLookup(fixture.project)
    }

    typeText("<Left>")

    // <Left> will move the caret to the start of the selection, removing it as well. We're still renaming.
    assertState(Mode.INSERT)
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int ${c}myVar = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateActive()
  }

  @Test
  fun `test motion right while renaming removes Select mode without cancelling rename`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState(Mode.SELECT(SelectionType.CHARACTER_WISE))

    ApplicationManager.getApplication().invokeAndWait {
      LookupManager.hideActiveLookup(fixture.project)
    }

    typeText("<Right>")

    // <Right> will move the caret to the end of the selection, removing it as well. We're still renaming.
    assertState(Mode.INSERT)
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int myVar${c} = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateActive()
  }

  @Test
  fun `test motion right at end of rename symbol removes Select mode without cancelling rename`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int myVa${c}r = 5;
        |  }
        |}
      """.trimMargin()
    )
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState(Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int ${s}myVa${c}r${se} = 5;
        |  }
        |}
      """.trimMargin()
    )

    ApplicationManager.getApplication().invokeAndWait {
      LookupManager.hideActiveLookup(fixture.project)
    }

    typeText("<Right>")

    // <Right> will move the caret to the end of the selection, removing it as well. We're still renaming.
    assertState(Mode.INSERT)
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int myVar${c} = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateActive()
  }

  @Test
  fun `test Escape in Select mode removes selection without cancelling rename`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState(Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int ${s}my${c}Var${se} = 5;
        |  }
        |}
      """.trimMargin()
    )

    typeText("<ESC>")

    // <Escape> will remove the selection, switching us from Select to Normal. We're still renaming.
    assertState(Mode.NORMAL())
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateActive()
  }

  @Test
  fun `test Escape after typing in Select mode switches to Normal mode without cancelling rename`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState(Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int ${s}my${c}Var${se} = 5;
        |  }
        |}
      """.trimMargin()
    )

    typeText("Hello", "<ESC>")

    assertState(Mode.NORMAL())
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int Hell${c}o = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateActive()
  }

  @Test
  fun `test inline rename with keep option remains in Normal mode when starting rename`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=keep")
    startRenaming(VariableInplaceRenameHandler())
    assertModeDoesNotChange(fixture.editor, Mode.NORMAL())
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateActive()
  }

  @Test
  fun `test inline rename with keep option remains in Insert mode when starting rename`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=keep")
    typeText("i")
    startRenaming(VariableInplaceRenameHandler())
    assertModeDoesNotChange(fixture.editor, Mode.INSERT)
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateActive()
  }

  @Test
  fun `test inline rename with keep option remains in Visual mode when starting`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=keep")
    typeText("vll")
    startRenaming(VariableInplaceRenameHandler())
    assertModeDoesNotChange(fixture.editor, Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertTemplateActive()
  }

  @Test
  fun `test inline rename with select option enters Select mode from Normal`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=select")
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int ${s}my${c}Var${se} = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateActive()
  }

  @Test
  fun `test inline rename with select option enters Select mode from Insert`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=select")
    typeText("i")
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE, returnTo = Mode.INSERT))
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int ${s}my${c}Var${se} = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateActive()
  }

  @Test
  fun `test inline rename with select option enters Select mode from Visual`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=select")
    typeText("vll")
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int my${s}Va${c}r${se} = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateActive()
  }

  @Test
  fun `test inline rename with select option enters Select mode from Select`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=select")
    typeText("vll<C-G>")
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int my${s}Var${c}${se} = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateActive()
  }

  @Test
  fun `test inline rename with visual option enters Visual mode from Normal`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=visual")
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int ${s}my${c}Var${se} = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateActive()
  }

  @Test
  fun `test inline rename with visual option enters Visual mode from Insert`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=visual")
    typeText("i")
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.VISUAL(SelectionType.CHARACTER_WISE, returnTo = Mode.INSERT))
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int ${s}my${c}Var${se} = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateActive()
  }

  @Test
  fun `test inline rename with visual option enters Visual mode from Visual`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=visual")
    typeText("vll")
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int my${s}Va${c}r${se} = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateActive()
  }

  @Test
  fun `test inline rename with visual option enters Visual mode from Select`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=visual")
    typeText(injector.parser.parseKeys("vll<C-G>"))
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int my${s}Var${c}${se} = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertTemplateActive()
  }

  @Test
  fun `test inline rename with keep option ends in Normal mode`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=keep")
    ApplicationManager.getApplication().invokeAndWait {
      doInlineRename(VariableInplaceRenameHandler(), "myNewVar", fixture)
    }

    // Rename doesn't change the caret position
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}NewVar = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertState(Mode.NORMAL())
    assertTemplateFinished()
  }

  @Test
  fun `test inline rename with keep option ends in Insert mode from Insert mode`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=keep")
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.NORMAL())
    typeText("viw", "c", "myNewVar", "<CR>")

    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int myNewVar${c} = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertState(Mode.INSERT)
    assertTemplateFinished()
  }

  @Test
  fun `test inline rename with keep option ends in Normal mode from Normal mode`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=keep")
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.NORMAL())
    typeText("viw", "c", "myNewVar", "<Esc>", "<CR>")

    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int myNewVa${c}r = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertState(Mode.NORMAL())
    assertTemplateFinished()
  }

  @Test
  fun `test inline rename with keep option ends in Visual mode from Visual mode`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=keep")
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.NORMAL())
    typeText("viw", "c", "myNewVar", "<Esc>", "viw", "<CR>")

    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int myNewVa${c}r = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertState(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertTemplateFinished()
  }

  @Test
  fun `test inline rename with select option ends in Normal mode`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    ApplicationManager.getApplication().invokeAndWait {
      doInlineRename(VariableInplaceRenameHandler(), "myNewVar", fixture)
    }

    // Rename doesn't change the caret position, but changing from Select to Normal mode does
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}NewVar = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertState(Mode.NORMAL())
    assertTemplateFinished()
  }

  @Test
  fun `test inline rename with select option ends in Normal mode from Insert mode`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    typeText("myNewVar", "<CR>")  // Typing first char switches to Insert

    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int myNewVa${c}r = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertState(Mode.NORMAL())
    assertTemplateFinished()
  }

  @Test
  fun `test inline rename with select option ends in Normal mode from Normal mode`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    typeText("myNewVar", "<Esc>", "<CR>")

    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int myNewVa${c}r = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertState(Mode.NORMAL())
    assertTemplateFinished()
  }

  @Test
  fun `test inline rename with select option ends in Normal mode from Visual mode`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    typeText("myNewVar", "<Esc>", "viw", "<CR>")

    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int myNewVa${c}r = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertState(Mode.NORMAL())
    assertTemplateFinished()
  }

  @Test
  fun `test inline rename with visual option ends in Normal mode`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=visual")
    ApplicationManager.getApplication().invokeAndWait {
      doInlineRename(VariableInplaceRenameHandler(), "myNewVar", fixture)
    }

    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}NewVar = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertState(Mode.NORMAL())
    assertTemplateFinished()
  }

  @Test
  fun `test inline rename with visual option ends in Normal mode from Insert mode`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=visual")
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.VISUAL(SelectionType.CHARACTER_WISE))
    typeText("c", "myNewVar", "<CR>") // Visual -> Change -> Type -> Accept

    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int myNewVar${c} = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertState(Mode.NORMAL())
    assertTemplateFinished()
  }

  @Test
  fun `test inline rename with visual option ends in Normal mode from Normal mode`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=visual")
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.VISUAL(SelectionType.CHARACTER_WISE))
    typeText("c", "myNewVar", "<Esc>", "<CR>")  // Visual -> Change -> Type -> Normal -> Accept

    // Switching from Insert to Normal moves the caret back one char
    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int myNewVa${c}r = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertState(Mode.NORMAL())
    assertTemplateFinished()
  }

  @Test
  fun `test inline rename with visual option ends in Normal mode from Visual mode`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=visual")
    startRenaming(VariableInplaceRenameHandler())
    waitAndAssertMode(fixture, Mode.VISUAL(SelectionType.CHARACTER_WISE))
    typeText("c", "myNewVar", "<Esc>", "viw", "<CR>")

    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int myNewVa${c}r = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertState(Mode.NORMAL())
    assertTemplateFinished()
  }

  // 'idearefactormode'=select
  private fun expandColorInInsertMode() {
    configureByJavaText("\nnext")
    typeText("i")
    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("c", "user", $$"color: #$COLOR$;")
    template.addVariable("COLOR", "", "\"000\"", true)
    startTemplate(manager, template)
  }

  private fun startNameTemplate() {
    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"$NAME$")
    template.addVariable("NAME", "", "\"foo\"", true)
    startTemplate(manager, template)
  }

  @Test
  fun `test escape from template records last insertion`() {
    configureByJavaText("")
    typeText("iX")
    startNameTemplate()
    typeText("<Esc>")
    assertRegister('.', "Xfoo")
  }

  @Test
  fun `test gi returns to template insertion point`() {
    expandColorInInsertMode()
    typeText("<Esc>", "j", "gi")
    assertState("color: #000${c};\nnext")
  }

  @Test
  fun `test dot repeats typed prefix before template expansion`() {
    configureByJavaText("\nnext")
    typeText("iX")
    startNameTemplate()
    typeText("<Esc>", "j0")
    assertMode(Mode.NORMAL())
    typeText(".")
    assertEquals("Xfoo\nXnext", fixture.editor.document.text)
  }

  @Test
  fun `test dot repeats text replacing a template variable`() {
    expandColorInInsertMode()
    typeText("abc", "<Esc>", "j0", ".")
    assertEquals("color: #abc;\nabcnext", fixture.editor.document.text)
  }

  @Test
  fun `test escape from counted template insertion`() {
    configureByJavaText("")
    typeText("2i")
    startNameTemplate()
    typeText("<Esc>")
    assertEquals("foofoo", fixture.editor.document.text)
  }

  @Test
  fun `test escape from block template insertion`() {
    configureByJavaText("x\ny")
    typeText("<C-V>jI")
    startNameTemplate()
    typeText("<Esc>")
    assertEquals("foox\nfooy", fixture.editor.document.text)
  }

  @Test
  fun `test navigating template fields after typing in Insert mode`() {
    configureByJavaText("")
    typeText("i")
    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"$V1$ = $V2$;")
    template.addVariable("V1", "", "\"foo\"", true)
    template.addVariable("V2", "", "\"239\"", true)
    startTemplate(manager, template)
    typeText("bar")
    moveToNextVariable()
    assertState("bar = ${s}239${c}${se};")
    moveToPreviousVariable()
    assertState("${s}bar${c}${se} = 239;")
    typeText("<Esc>")
    assertMode(Mode.NORMAL())
  }

  @Test
  fun `test escape from a template variable expanded in Insert mode enters Normal mode`() {
    expandColorInInsertMode()
    assertMode(Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState("color: #${s}000${c}${se};\nnext")

    typeText("<Esc>")

    assertMode(Mode.NORMAL())
    assertState("color: #000${c};\nnext")
    assertTemplateActive()
  }

  @Test
  fun `test escape from manual selection inside a template returns to Insert mode`() {
    configureByJavaText("")
    enterCommand("set selectmode=key keymodel=startsel,stopsel")
    typeText("i")
    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"var $NAME$;")
    template.addVariable("NAME", "", "\"foo\"", true)

    startTemplate(manager, template)
    typeText("<Left>", "<S-Right><S-Right><S-Right>")
    assertMode(Mode.SELECT(SelectionType.CHARACTER_WISE, returnTo = Mode.INSERT))
    assertState("var ${s}foo${c}${se};")

    typeText("<Esc>")

    assertMode(Mode.INSERT)
    assertTemplateActive()
  }

  @Test
  fun `test template with select option enters Select mode for each variable and ends in Insert mode`() {
    configureByJavaText("")

    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"$V1$ $V2$ = $V3$;")
    template.addVariable("V1", "", "\"var\"", true)
    template.addVariable("V2", "", "\"foo\"", true)
    template.addVariable("V3", "", "\"239\"", true)

    startTemplate(manager, template)

    assertMode(Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState("${s}var${c}${se} foo = 239;")

    moveToNextVariable()
    assertMode(Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState("var ${s}foo${c}${se} = 239;")

    typeText("<Esc>")
    assertMode(Mode.NORMAL())

    moveToNextVariable()
    assertMode(Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState("var foo = ${s}239${c}${se};")

    moveToNextVariable()
    assertMode(Mode.INSERT)
    assertState("var foo = 239;${c}")
    assertTemplateFinished()
  }

  @Test
  fun `test template with select option enters Insert mode for variable with no default text to select`() {
    configureByJavaText("")

    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"var $V1$ = $V2$;")
    template.addVariable("V1", "", "\"foo\"", true)
    template.addVariable("V2", "", "\"\"", true)

    startTemplate(manager, template)

    assertMode(Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState("var ${s}foo${c}${se} = ;")

    moveToNextVariable()
    assertMode(Mode.INSERT)
    assertState("var foo = ${c};")

    assertTemplateActive()
  }

  @Test
  fun `test template with select option enters Insert mode when no selection change when moving`() {
    configureByJavaText("")

    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"var $V1$ = $V2$;")
    template.addVariable("V1", "", "\"foo\"", true)
    template.addVariable("V2", "", "\"\"", true)

    startTemplate(manager, template)

    assertMode(Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertState("var ${s}foo${c}${se} = ;")

    // Leave Select mode and tab to an empty next variable. No change in selection
    typeText("<Esc>")
    assertMode(Mode.NORMAL())
    moveToNextVariable()

    assertMode(Mode.INSERT)
    assertState("var foo = ${c};")

    assertTemplateActive()
  }

  @Test
  fun `test template with select option ends in Insert mode when no selection change when moving to end`() {
    configureByJavaText("")

    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"var $V1$ = $V2$;")
    template.addVariable("V1", "", "\"foo\"", true)
    template.addVariable("V2", "", "\"239\"", true)

    startTemplate(manager, template)
    moveToNextVariable()  // V1 -> V2
    typeText("<Esc>") // Select -> Normal
    moveToNextVariable()  // V2 -> End

    assertMode(Mode.INSERT)
    assertState("var foo = 239;${c}")
    assertTemplateFinished()
  }

  @Test
  fun `test template entering Insert mode ignores count of previous command`() {
    configureByJavaText("\n\n\n\n${c}\n")
    typeText("4k")

    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"var x = $V1$;")
    template.addVariable("V1", "", "\"\"", true)

    startTemplate(manager, template)

    assertMode(Mode.INSERT)
    typeText("1")
    moveToNextVariable()
    typeText("<Esc>")

    assertMode(Mode.NORMAL())
    assertState("var x = 1${c};\n\n\n\n\n")
  }

  // 'idearefactormode'=visual
  @Test
  fun `test template with visual option enters Visual mode for each variable and ends in Normal mode`() {
    configureByJavaText("")
    enterCommand("set idearefactormode=visual")

    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"$V1$ $V2$ = $V3$;")
    template.addVariable("V1", "", "\"var\"", true)
    template.addVariable("V2", "", "\"foo\"", true)
    template.addVariable("V3", "", "\"239\"", true)

    startTemplate(manager, template)

    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertState("${s}va${c}r${se} foo = 239;")

    moveToNextVariable()
    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertState("var ${s}fo${c}o${se} = 239;")

    typeText("<Esc>")
    assertMode(Mode.NORMAL())

    moveToNextVariable()
    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertState("var foo = ${s}23${c}9${se};")

    moveToNextVariable()
    assertMode(Mode.NORMAL())
    assertState("var foo = 239${c};")
    assertTemplateFinished()
  }

  @Test
  fun `test template with visual option enters Normal mode for variable with no default text to select`() {
    configureByJavaText("")
    enterCommand("set idearefactormode=visual")

    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"var $V1$ = $V2$;")
    template.addVariable("V1", "", "\"foo\"", true)
    template.addVariable("V2", "", "\"\"", true)

    startTemplate(manager, template)

    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertState("var ${s}fo${c}o${se} = ;")

    moveToNextVariable()
    assertMode(Mode.NORMAL())
    assertState("var foo = ${c};")

    assertTemplateActive()
  }

  @Test
  fun `test template with visual option enters Normal mode when no selection change when moving`() {
    configureByJavaText("")
    enterCommand("set idearefactormode=visual")

    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"var $V1$ = $V2$;")
    template.addVariable("V1", "", "\"foo\"", true)
    template.addVariable("V2", "", "\"\"", true)

    startTemplate(manager, template)

    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertState("var ${s}fo${c}o${se} = ;")

    // Leave Visual mode and tab to an empty next variable. No change in selection
    typeText("<Esc>")
    assertMode(Mode.NORMAL())
    moveToNextVariable()

    assertMode(Mode.NORMAL())
    assertState("var foo = ${c};")

    assertTemplateActive()
  }

  @Test
  fun `test template with visual option ends in Normal mode when no selection change when moving to end`() {
    configureByJavaText("")
    enterCommand("set idearefactormode=visual")

    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"var $V1$ = $V2$;")
    template.addVariable("V1", "", "\"foo\"", true)
    template.addVariable("V2", "", "\"239\"", true)

    startTemplate(manager, template)
    moveToNextVariable()  // V1 -> V2
    typeText("<Esc>") // Visual -> Normal
    moveToNextVariable()  // V2 -> End

    assertMode(Mode.NORMAL())
    assertState("var foo = 239${c};")
    assertTemplateFinished()
  }

  @Test
  fun `test template with visual option positions caret at inclusive end of selection`() {
    configureByJavaText("")
    enterCommand("set idearefactormode=visual")
    // Ensure 'selection' doesn't contain "exclusive" (this is the default)
    enterCommand("set selection=")

    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"var $V1$ = $V2$;")
    template.addVariable("V1", "", "\"hello\"", true)
    template.addVariable("V2", "", "\"world\"", true)

    startTemplate(manager, template)

    // In Visual mode with inclusive selection, caret should be on the last character, not after it
    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertState("var ${s}hell${c}o${se} = world;")

    moveToNextVariable()
    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertState("var hello = ${s}worl${c}d${se};")

    assertTemplateActive()
  }

  // 'idearefactormode'=keep
  @Test
  fun `test template with keep option keeps current mode for each variable and end`() {
    configureByJavaText("")
    enterCommand("set idearefactormode=keep")

    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"$V1$ $V2$ = $V3$;")
    template.addVariable("V1", "", "\"var\"", true)
    template.addVariable("V2", "", "\"foo\"", true)
    template.addVariable("V3", "", "\"239\"", true)

    startTemplate(manager, template)

    assertMode(Mode.NORMAL())
    assertState("${c}var foo = 239;")

    moveToNextVariable()
    assertMode(Mode.NORMAL())
    assertState("var ${c}foo = 239;")

    typeText("i")
    assertMode(Mode.INSERT)

    moveToNextVariable()
    assertMode(Mode.INSERT)
    assertState("var foo = ${c}239;")

    typeText("<Esc>")
    assertMode(Mode.NORMAL())

    // When hitting Escape from Insert, we move back a character. This puts us outside the editing segment
    // TODO: Should we prevent this? How?
    // VimChangeGroupBase.repeatInsert. We'd need to use VimTemplateManager and add the current variable range
    assertState("var foo =${c} 239;")
    typeText("l")

    moveToNextVariable()
    assertMode(Mode.NORMAL())
    assertState("var foo = 239${c};")
    assertTemplateFinished()
  }

  @Test
  fun `test template with keep option keeps current mode for variable with no default text to select`() {
    configureByJavaText("")
    enterCommand("set idearefactormode=keep")

    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"var $V1$ = $V2$;")
    template.addVariable("V1", "", "\"foo\"", true)
    template.addVariable("V2", "", "\"\"", true)

    startTemplate(manager, template)

    assertMode(Mode.NORMAL())
    assertState("var ${c}foo = ;")

    moveToNextVariable()
    assertMode(Mode.NORMAL())
    assertState("var foo = ${c};")

    assertTemplateActive()
  }

  @Test
  fun `test template with keep option keeps current mode when no selection change when moving`() {
    configureByJavaText("")
    enterCommand("set idearefactormode=keep")

    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"var $V1$ = $V2$;")
    template.addVariable("V1", "", "\"foo\"", true)
    template.addVariable("V2", "", "\"\"", true)

    startTemplate(manager, template)

    assertMode(Mode.NORMAL())
    assertState("var ${c}foo = ;")

    typeText("i")
    assertMode(Mode.INSERT)
    moveToNextVariable()

    assertMode(Mode.INSERT)
    assertState("var foo = ${c};")

    assertTemplateActive()
  }

  @Test
  fun `test template with keep option ends in current mode when no selection change when moving to end`() {
    configureByJavaText("")
    enterCommand("set idearefactormode=keep")

    val manager = TemplateManager.getInstance(fixture.project)
    val template = manager.createTemplate("vn", "user", $$"var $V1$ = $V2$;")
    template.addVariable("V1", "", "\"foo\"", true)
    template.addVariable("V2", "", "\"239\"", true)

    startTemplate(manager, template)
    moveToNextVariable()  // V1 -> V2
    typeText("v") // Normal -> Visual
    moveToNextVariable()  // V2 -> End

    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertState("var foo = 239;${c}")
    assertTemplateFinished()
  }

  @Test
  fun `test introduce variable with keep option places caret on last char of refactor box`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    System.out.println(${c}42);
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=keep")

    introduceVariable()

    assertModeDoesNotChange(fixture.editor, Mode.NORMAL())
    assertTemplateActive()

    val templateState = TemplateManagerImpl.getTemplateState(fixture.editor)!!
    val variableRange = templateState.currentVariableRange!!
    // Caret must be on the last character of the variable name (inside the box), not after it
    ApplicationManager.getApplication().runReadAction {
      assertEquals(variableRange.endOffset - 1, fixture.editor.caretModel.offset)
    }
  }

  @Test
  fun `test introduce variable with select option ends in Normal mode after typing name`() {
    configureByJavaText(
      """
        |class Hello {
        |  static class Point {}
        |  public static void main() {
        |    new ${c}Point();
        |  }
        |}
      """.trimMargin()
    )

    introduceVariable()
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))

    ApplicationManager.getApplication().invokeAndWait {
      LookupManager.hideActiveLookup(fixture.project)
    }
    typeText("myPoint", "<CR>")

    assertMode(Mode.NORMAL())
    assertTemplateFinished()
    ApplicationManager.getApplication().runReadAction {
      assertFalse(fixture.editor.selectionModel.hasSelection())
      assertTrue(fixture.editor.document.text.contains("Point myPoint = new Point();"))
    }
  }

  @Test
  fun `test typing in Select mode keeps introduce variable name suggestions open`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    ${c}getProductByIdAndName();
        |  }
        |  static String getProductByIdAndName() { return null; }
        |}
      """.trimMargin()
    )

    introduceVariable(PsiMethodCallExpression::class.java)
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertNotNull(LookupManager.getActiveLookup(fixture.editor))

    typeText("na")

    assertMode(Mode.INSERT)
    assertTemplateActive()
    val suggestions = fixture.lookupElementStrings ?: fail("Name suggestions were closed")
    assertTrue("name" in suggestions)
    assertFalse("product" in suggestions)
  }

  @Test
  fun `test create method quick fix selects the return type`() {
    configureByJavaText(
      """
        |class Hello {
        |  void main() {
        |    ${c}foo(1);
        |  }
        |}
      """.trimMargin()
    )

    fixture.doHighlighting()
    val intention = fixture.findSingleIntention("Create method 'foo'")
    ApplicationManager.getApplication().invokeAndWait {
      fixture.launchAction(intention)
      PlatformTestUtil.dispatchAllEventsInIdeEventQueue()
    }
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    assertTemplateActive()
    ApplicationManager.getApplication().runReadAction {
      assertEquals("void", fixture.editor.selectionModel.selectedText)
    }

    typeText("long")

    ApplicationManager.getApplication().runReadAction {
      assertTrue(fixture.editor.document.text.contains("long foo(int i)"))
    }
  }

  @Test
  fun `test extract method from Visual mode with select option replaces the suggested name`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    ${c}int a = 1;
        |    System.out.println(a);
        |  }
        |}
      """.trimMargin()
    )

    typeText("Vj")
    startRefactoring("ExtractMethod")
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    typeText("foo", "<CR>")

    assertState(Mode.NORMAL())
    assertTemplateFinished()
    ApplicationManager.getApplication().runReadAction {
      assertTrue(fixture.editor.document.text.contains("private static void foo()"))
    }
  }

  @Test
  fun `test introduce variable from Visual mode with select option enters Select mode`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    System.out.println(${c}42);
        |  }
        |}
      """.trimMargin()
    )

    typeText("viw")
    startRefactoring("IntroduceVariable")

    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
  }

  @Test
  fun `test extract method from Visual mode with visual option enters characterwise Visual mode`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    ${c}int a = 1;
        |    System.out.println(a);
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=visual")

    typeText("Vj")
    startRefactoring("ExtractMethod")

    waitAndAssertMode(fixture, Mode.VISUAL(SelectionType.CHARACTER_WISE))
  }

  @Test
  fun `test extract method from block Visual mode leaves one caret`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    ${c}int a = 1;
        |    int b = 2;
        |  }
        |}
      """.trimMargin()
    )

    typeText("<C-V>j$")
    startRefactoring("ExtractMethod")

    assertEquals(1, fixture.editor.caretModel.caretCount)
  }

  @Test
  fun `test introduce variable from Visual mode with keep option remains in Visual mode`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    System.out.println(${c}42);
        |  }
        |}
      """.trimMargin()
    )
    enterCommand("set idearefactormode=keep")

    typeText("viw")
    startRefactoring("IntroduceVariable")

    assertModeDoesNotChange(fixture.editor, Mode.VISUAL(SelectionType.CHARACTER_WISE))
  }

  @Test
  fun `test rename action from Visual mode with select option replaces the name`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )

    typeText("viw")
    startRefactoring("RenameElement")
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    typeText("foo", "<CR>")

    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int fo${c}o = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertState(Mode.NORMAL())
    assertTemplateFinished()
  }

  @Test
  fun `test rename action from Visual mode replaces only the selected part of the name`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )

    typeText("vll")
    startRefactoring("RenameElement")
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE))
    typeText("Name", "<CR>")

    assertState(
      """
        |class Hello {
        |  public static void main() {
        |    int myNam${c}e = 5;
        |  }
        |}
      """.trimMargin()
    )
    assertState(Mode.NORMAL())
    assertTemplateFinished()
  }

  @Test
  fun `test rename action from Insert Visual mode returns to Insert mode`() {
    configureByJavaText(
      """
        |class Hello {
        |  public static void main() {
        |    int my${c}Var = 5;
        |  }
        |}
      """.trimMargin()
    )

    typeText("i<C-O>viw")
    startRefactoring("RenameElement")
    waitAndAssertMode(fixture, Mode.SELECT(SelectionType.CHARACTER_WISE, returnTo = Mode.INSERT))
  }

  private fun startRenaming(handler: VariableInplaceRenameHandler) {
    val editor = if (fixture.editor is EditorWindow) (fixture.editor as EditorWindow).delegate else fixture.editor

    ApplicationManager.getApplication().invokeAndWait {
      var elementToRename: PsiElement? = null
      ApplicationManager.getApplication().runReadAction {
        elementToRename = fixture.elementAtCaret
      }
      ApplicationManager.getApplication().runWriteAction {
        handler.doRename(elementToRename!!, editor, dataContext)
      }
    }
  }

  private fun introduceVariable(expressionClass: Class<out PsiExpression> = PsiExpression::class.java) {
    ApplicationManager.getApplication().invokeAndWait {
      val expression = ApplicationManager.getApplication().runReadAction<PsiExpression?> {
        val element = fixture.file.findElementAt(fixture.editor.caretModel.offset)
        PsiTreeUtil.getParentOfType(element, expressionClass, false)
      }
      IntroduceVariableHandler().invoke(fixture.project, fixture.editor, expression!!)
      PlatformTestUtil.dispatchAllEventsInIdeEventQueue()
    }
  }

  private fun startRefactoring(actionId: String) {
    ApplicationManager.getApplication().invokeAndWait {
      fixture.performEditorAction(actionId)
      PlatformTestUtil.waitWithEventsDispatching("Template was not started", {
        TemplateManagerImpl.getTemplateState(fixture.editor) != null
      }, 10)
    }
  }

  private fun startTemplate(manager: TemplateManager, template: Template) {
    ApplicationManager.getApplication().invokeAndWait {
      ApplicationManager.getApplication().runWriteAction {
        manager.startTemplate(fixture.editor, template)
      }
      PlatformTestUtil.dispatchAllEventsInIdeEventQueue()
    }

    // The selection (and Vim mode) is not guaranteed to be updated. We've just waited long enough for it to be change
    waitUntilSelectionUpdated(fixture.editor)
  }

  private fun moveToPreviousVariable() {
    ApplicationManager.getApplication().invokeAndWait {
      checkNotNull(TemplateManagerImpl.getTemplateState(fixture.editor)).previousTab()
    }
    waitUntilSelectionUpdated(fixture.editor)
  }

  private fun moveToNextVariable() {
    typeText("<CR>")
    waitUntilSelectionUpdated(fixture.editor)
  }

  private fun assertTemplateActive() = assertNotNull(TemplateManagerImpl.getTemplateState(fixture.editor))

  private fun assertTemplateFinished() = assertNull(TemplateManagerImpl.getTemplateState(fixture.editor))

  private val dataContext
    get() = DataManager.getInstance().getDataContext(fixture.editor.component)
}

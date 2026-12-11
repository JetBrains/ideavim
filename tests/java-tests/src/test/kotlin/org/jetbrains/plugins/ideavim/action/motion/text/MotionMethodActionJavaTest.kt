/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.motion.text

import com.intellij.ide.structureView.StructureViewModelBase
import com.intellij.ide.structureView.StructureViewTreeElement
import com.intellij.ide.structureView.TreeBasedStructureViewBuilder
import com.intellij.ide.structureView.impl.java.JavaFileTreeElement
import com.intellij.ide.structureView.impl.java.PsiFieldTreeElement
import com.intellij.lang.LanguageStructureViewBuilder
import com.intellij.lang.PsiStructureViewFactory
import com.intellij.lang.java.JavaLanguage
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiClass
import com.intellij.psi.PsiClassOwner
import com.intellij.psi.PsiFile
import com.intellij.psi.impl.light.LightFieldBuilder
import org.jetbrains.plugins.ideavim.VimJavaTestCase
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInfo

class MotionMethodActionJavaTest : VimJavaTestCase() {
  @BeforeEach
  override fun setUp(testInfo: TestInfo) {
    super.setUp(testInfo)
    LanguageStructureViewBuilder.getInstance()
      .addExplicitExtension(JavaLanguage.INSTANCE, LombokLogFieldStructureViewFactory(), fixture.testRootDisposable)
  }

  @Test
  fun `test next method start skips generated field`() {
    configureByJavaText(
      """
      ${c}@Slf4j
      class MyClass {
         void test1() {}
         void test2() {}
      }
      """.trimIndent(),
    )
    typeText("]m]m")
    assertState(
      """
      @Slf4j
      class MyClass {
         void test1() $c{}
         void test2() {}
      }
      """.trimIndent(),
    )
  }

  @Test
  fun `test previous method start skips generated field`() {
    configureByJavaText(
      """
      @Slf4j
      class MyClass {
         void test1() {}
         void test2() {}
      $c}
      """.trimIndent(),
    )
    typeText("[m")
    assertState(
      """
      @Slf4j
      class MyClass {
         void test1() {}
         void test2() $c{}
      }
      """.trimIndent(),
    )
  }

  @Test
  fun `test next method end skips generated field`() {
    configureByJavaText(
      """
      ${c}@Slf4j
      class MyClass {
         void test1() {}
         void test2() {}
      }
      """.trimIndent(),
    )
    typeText("]M")
    assertState(
      """
      @Slf4j
      class MyClass {
         void test1() {$c}
         void test2() {}
      }
      """.trimIndent(),
    )
  }

  private class LombokLogFieldStructureViewFactory : PsiStructureViewFactory {
    override fun getStructureViewBuilder(psiFile: PsiFile) = object : TreeBasedStructureViewBuilder() {
      override fun createStructureViewModel(editor: Editor?) =
        StructureViewModelBase(psiFile, editor, LombokLogFieldFileTreeElement(psiFile as PsiClassOwner))
    }
  }

  private class LombokLogFieldFileTreeElement(file: PsiClassOwner) : JavaFileTreeElement(file) {
    override fun getChildrenBase(): Collection<StructureViewTreeElement> =
      super.getChildrenBase() + element!!.classes.map { PsiFieldTreeElement(LombokLogField(it), false) }
  }

  private class LombokLogField(containingClass: PsiClass) : LightFieldBuilder("log", "java.lang.Object", containingClass) {
    override fun getTextRange(): TextRange = TextRange.EMPTY_RANGE
  }
}

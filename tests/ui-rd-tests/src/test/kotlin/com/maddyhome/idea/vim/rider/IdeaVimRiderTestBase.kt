/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.rider

import com.intellij.driver.client.Driver
import com.intellij.driver.client.Remote
import com.intellij.driver.model.OnDispatcher
import com.intellij.driver.model.RdTarget
import com.intellij.driver.sdk.Editor
import com.intellij.driver.sdk.VirtualFile
import com.intellij.driver.sdk.invokeAction
import com.intellij.driver.sdk.invokeActionByShortcut
import com.intellij.driver.sdk.getRunContentManager
import com.intellij.driver.sdk.openEditor
import com.intellij.driver.sdk.openFile
import com.intellij.driver.sdk.singleProject
import com.intellij.driver.sdk.ui.components.UiComponent.Companion.waitFound
import com.intellij.driver.sdk.ui.components.common.JEditorUiComponent
import com.intellij.driver.sdk.ui.components.common.codeEditor
import com.intellij.driver.sdk.ui.components.common.ideFrame
import com.intellij.driver.sdk.ui.requestFocusFromIde
import com.intellij.driver.sdk.ui.ui
import com.intellij.driver.sdk.waitForIndicators
import com.intellij.ide.starter.driver.engine.BackgroundRun
import com.intellij.ide.starter.config.ConfigurationStorage
import com.intellij.ide.starter.config.splitMode
import com.intellij.ide.starter.driver.engine.runIdeWithDriver
import com.intellij.ide.starter.ide.IDERemDevTestContext
import com.intellij.ide.starter.ide.IDETestContext
import com.intellij.ide.starter.models.IdeInfo
import com.intellij.ide.starter.models.TestCase
import com.intellij.ide.starter.plugins.PluginConfigurator
import com.intellij.ide.starter.project.LocalProjectInfo
import com.intellij.ide.starter.runner.Starter
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.TestInstance
import java.awt.event.KeyEvent
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.absolutePathString
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.time.Duration.Companion.minutes

/**
 * Base class for IdeaVim tests in Rider.
 *
 * Launches Rider once per test class on a generated console project, and opens [PROGRAM]. Rider implements a lot of
 * editor features on its ReSharper backend, so these tests cover behaviour the IntelliJ tests can't.
 *
 * Without a license Rider runs on a trial. To use a license, set `RIDER_LICENSE_KEY` to the base64-encoded `rider.key`
 * from the config directory of an activated Rider. Loading the project needs a .NET SDK, which Rider installs itself.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
abstract class IdeaVimRiderTestBase {

  private lateinit var bgRun: BackgroundRun
  private lateinit var driver: Driver
  protected lateinit var projectDir: Path

  @BeforeAll
  fun launchIde() {
    projectDir = kotlin.io.path.createTempDirectory("ideavim-rider-test")
    createConsoleProject()

    ConfigurationStorage.splitMode(splitMode)
    val context = Starter.newContext(
      this::class.simpleName ?: "rider-test",
      // Open the .sln itself: given the directory, Rider asks which solution to open
      TestCase(RIDER, LocalProjectInfo(projectDir.resolve("$PROJECT.sln"))).useRelease(RIDER_VERSION)
    )
    context.trustAllSolutions()
    PluginConfigurator(context).installPluginFromPath(resolvePluginPath())
    context.useTestIdeaVimRc()
    context.disableGotItTooltips()
    if (context is IDERemDevTestContext) {
      PluginConfigurator(context.frontendIDEContext).installPluginFromPath(resolvePluginPath())
      // Keys are handled on the frontend, so its ideavimrc is the one that matters
      context.frontendIDEContext.useTestIdeaVimRc()
      context.frontendIDEContext.disableGotItTooltips()
    }
    // Without a license, Rider runs on a trial. GitHub Actions passes a missing secret as an empty string
    val license = System.getenv("RIDER_LICENSE_KEY")?.takeIf { it.isNotBlank() }
    context.setLicense(license)
    if (license == null && context is IDERemDevTestContext) {
      // The JetBrains Client holds the license and doesn't start a trial by itself: it shows the activation dialog
      context.frontendIDEContext.applyVMOptionsPatch { addSystemProperty("request.trial", true) }
    }

    // One IDE runs all tests of a class, and the default timeout of 10 minutes is shorter than some classes
    bgRun = context.runIdeWithDriver(runTimeout = 30.minutes)
    driver = bgRun.driver

    driver.withContext { waitForIndicators(10.minutes) }
    openProgram()
    waitForVim()
  }

  @AfterAll
  fun closeIde() {
    if (::bgRun.isInitialized) bgRun.closeIdeAndWait()
    ConfigurationStorage.splitMode(false)
  }

  /**
   * Runs Rider in Remote Development split mode: the backend and a JetBrains Client, IdeaVim in both. Only on Linux:
   * the Rider for macOS has no remote development backend
   */
  protected open val splitMode: Boolean = false

  /** Content of the ideavimrc the launched IDE will use */
  protected open fun ideaVimRcContent(): String = ""

  /** Points the launched IDE at a test-owned ideavimrc, so the developer's real `~/.ideavimrc` doesn't change results */
  private fun IDETestContext.useTestIdeaVimRc() {
    val vimrc = kotlin.io.path.createTempDirectory("ideavim-rider-vimrc").resolve(".ideavimrc")
    vimrc.writeText(ideaVimRcContent())
    applyVMOptionsPatch { withEnv("IDEA_VIM_CUSTOM_VIMRC", vimrc.absolutePathString()) }
  }

  /** The trial's "Free trial has started" tooltip takes the first Escape typed in the editor */
  private fun IDETestContext.disableGotItTooltips() {
    applyVMOptionsPatch { addSystemProperty("ide.integration.test.disable.got.it.tooltips", true) }
  }

  /**
   * Skips Rider's `Trust and Open Solution?` dialog. Rider keeps trusted solutions by their `.idea/.idea.<name>`
   * directory, which the starter doesn't know about, so trust everything instead
   */
  private fun IDETestContext.trustAllSolutions() {
    paths.configDir.resolve("options").createDirectories().resolve("trustedSolutions.xml").writeText(
      """
      |<application>
      |  <component name="TrustedSolutionStore">
      |    <option name="trustEverything" value="true" />
      |    <option name="trustedLocations">
      |      <set />
      |    </option>
      |  </component>
      |</application>
      |
      """.trimMargin()
    )
  }

  private fun createConsoleProject() {
    projectDir.resolve("$PROJECT.sln").writeText(
      """
      |
      |Microsoft Visual Studio Solution File, Format Version 12.00
      |Project("{FAE04EC0-301F-11D3-BF4B-00C04F79EFBC}") = "$PROJECT", "$PROJECT\$PROJECT.csproj", "{6F2C3B1E-8A4D-4C5B-9E7F-1A2B3C4D5E6F}"
      |EndProject
      |Global
      |	GlobalSection(SolutionConfigurationPlatforms) = preSolution
      |		Debug|Any CPU = Debug|Any CPU
      |	EndGlobalSection
      |	GlobalSection(ProjectConfigurationPlatforms) = postSolution
      |		{6F2C3B1E-8A4D-4C5B-9E7F-1A2B3C4D5E6F}.Debug|Any CPU.ActiveCfg = Debug|Any CPU
      |		{6F2C3B1E-8A4D-4C5B-9E7F-1A2B3C4D5E6F}.Debug|Any CPU.Build.0 = Debug|Any CPU
      |	EndGlobalSection
      |EndGlobal
      |
      """.trimMargin()
    )
    val project = projectDir.resolve(PROJECT).createDirectories()
    project.resolve("$PROJECT.csproj").writeText(
      """
      |<Project Sdk="Microsoft.NET.Sdk">
      |  <PropertyGroup>
      |    <OutputType>Exe</OutputType>
      |    <TargetFramework>net8.0</TargetFramework>
      |    <ImplicitUsings>enable</ImplicitUsings>
      |  </PropertyGroup>
      |</Project>
      |
      """.trimMargin()
    )
    project.resolve("Program.cs").writeText("\n")
  }

  /**
   * Opens [PROGRAM]. In the monolith by its absolute path: in Rider, the frontend's content roots don't contain the
   * project files
   */
  private fun openProgram() {
    if (splitMode) {
      // The frontend has no local files of the project: the backend opens it
      driver.openFile(PROGRAM, waitForCodeAnalysis = false)
      return
    }
    val path = projectDir.resolve(PROGRAM).absolutePathString()
    driver.withContext {
      val file = checkNotNull(utility(LocalFileSystemUtil::class).getInstance().refreshAndFindFileByPath(path)) {
        "Can't find $path"
      }
      openEditor(file)
    }
  }

  /** Checks that IdeaVim handles keys in the editor, by typing `gg` at the end of a two-line file */
  private fun waitForVim() {
    val ready = waitUntil(timeoutMs = 60_000, pollMs = 500) {
      try {
        setText("first\nsecond\n", caretAt = "second")
        typeVim("gg")
        waitUntil(timeoutMs = 3000) { caretOffset() == 0 }
      } catch (_: Exception) {
        false
      }
    }
    check(ready) { "IdeaVim did not handle keys in $PROGRAM" }
  }

  // ── IDE interaction helpers ─────────────────────────────────

  private fun <T> withEditor(block: JEditorUiComponent.() -> T): T {
    var result: Result<T>? = null
    driver.withContext {
      ideFrame { result = runCatching { codeEditor().apply { waitFound() }.block() } }
    }
    return checkNotNull(result).getOrThrow()
  }

  /** Runs [block] on the EDT, where the editor's models (caret, selection) may be accessed */
  private fun <T> onEdt(block: Editor.() -> T): T {
    val editor = withEditor { editor }
    return driver.withContext(OnDispatcher.EDT) { editor.block() }
  }

  /** Replaces the text of [PROGRAM] and puts the caret on the start of [caretAt], or at the start of the file */
  protected fun setText(text: String, caretAt: String? = null) {
    val offset = caretAt?.let { text.indexOf(it).also { offset -> check(offset >= 0) { "'$it' is not in the text" } } }
    withEditor { this.text = text }
    onEdt { getSelectionModel().removeSelection() }
    // Rider's backend applies its own caret state after the text change, which can move the caret again. Keep moving it
    // until it stays where it should be
    val target = offset ?: 0
    val placed = waitUntil(timeoutMs = 10_000, pollMs = 500) {
      if (caretOffset() != target) onEdt { getCaretModel().moveToOffset(target) }
      Thread.sleep(500)
      caretOffset() == target
    }
    check(placed) { "Could not put the caret at $target, it is at ${caretOffset()}" }
  }

  /** Types vim keys in the editor */
  protected fun typeVim(keys: String) {
    driver.withContext {
      requestFocusFromIde(singleProject())
      ideFrame {
        codeEditor().apply {
          waitFound()
          component.requestFocus()
          keyboard { typeText(keys) }
        }
      }
    }
  }

  /**
   * Runs an ex command (without the leading `:`). The command is pasted from the clipboard with `<C-R>+`, typing it
   * key by key is slow
   */
  protected fun exCommand(command: String) {
    setClipboard(command)
    driver.withContext {
      requestFocusFromIde(singleProject())
      ideFrame {
        codeEditor().apply {
          waitFound()
          component.requestFocus()
          keyboard {
            typeText(":")
            pressing(KeyEvent.VK_CONTROL) { key(KeyEvent.VK_R) }
            typeText("+")
            enter()
          }
        }
      }
    }
  }

  /** Presses the shortcut of the IDE action [actionId] from the active keymap */
  protected fun actionShortcut(actionId: String) {
    withEditor { invokeActionByShortcut(actionId) }
  }

  protected fun invokeEditorAction(actionId: String) {
    val component = withEditor { component }
    driver.invokeAction(actionId, component = component)
  }

  protected fun setClipboard(text: String) {
    driver.withContext(OnDispatcher.EDT) {
      utility(CopyPasteManagerUtil::class).getInstance().setContents(new(StringSelectionRef::class, text))
    }
  }

  /** Texts of the IDE clipboard history, the newest first */
  protected fun clipboardHistory(): List<String?> = driver.withContext(OnDispatcher.EDT) {
    utility(CopyPasteManagerUtil::class).getInstance().getAllContents()
      .map { utility(EditorModificationUtilRef::class).getStringContent(it) }
  }

  /** Types [keys] into whatever has the focus, e.g. a tool window */
  protected fun typeInFocused(keys: String) {
    driver.ui.keyboard { typeText(keys) }
  }

  /** Clicks the middle of the first occurrence of [text] in the editor with Ctrl held, as for Go to Declaration */
  protected fun ctrlClickOn(text: String) {
    withEditor { keyboard { pressing(KeyEvent.VK_CONTROL) { clickOn(text) } } }
  }

  /** Presses Ctrl and [keyCode] in the editor */
  protected fun ctrl(keyCode: Int) {
    withEditor { keyboard { pressing(KeyEvent.VK_CONTROL) { key(keyCode) } } }
  }

  /** Presses [keyCode] without modifiers in the editor */
  protected fun key(keyCode: Int) {
    withEditor { keyboard { key(keyCode) } }
  }

  protected fun enter() {
    withEditor { keyboard { enter() } }
  }

  protected fun esc() {
    withEditor { keyboard { escape() } }
  }

  protected fun editorText(): String = withEditor { text }

  protected fun caretLine(): Int {
    val offset = caretOffset()
    return editorText().take(offset).count { it == '\n' }
  }

  protected fun caretOffset(): Int = onEdt { getCaretModel().getOffset() }

  /** Logical column of the caret, which can be after the line end in virtual space */
  protected fun caretColumn(): Int = onEdt { getCaretModel().getLogicalPosition().getColumn() }

  /** Virtual space setting, caret offset and logical column of the backend's editors, for diagnostics */
  protected fun backendEditorStates(): List<String> = driver.withContext(OnDispatcher.EDT) {
    utility(BackendEditorFactoryUtil::class).getInstance().getAllEditors().map { editor ->
      val caret = editor.getCaretModel()
      "${editor.getDocument().getText().lineSequence().first()}| virtualSpace=${editor.getSettings().isVirtualSpace()} " +
        "offset=${caret.getOffset()} column=${caret.getLogicalPosition().getColumn()}"
    }
  }

  protected fun isVirtualSpace(): Boolean = onEdt { driver.cast(this, SettingsEditorRef::class).getSettings().isVirtualSpace() }

  /** The vertical scroll offset and the height of the sticky lines panel, in pixels */
  protected fun verticalScroll(): Pair<Int, Int> = onEdt {
    val editor = driver.cast(this, ScrollEditorRef::class)
    editor.getScrollingModel().getVerticalScrollOffset() to editor.getStickyLinesPanelHeight()
  }

  protected fun selectedText(): String? = onEdt {
    driver.cast(getSelectionModel(), SelectionModelRef::class).getSelectedText(false)
  }

  protected data class SelectionState(val start: Int, val end: Int, val caret: Int, val text: String?)

  protected fun selectionState(): SelectionState = onEdt {
    val selection = driver.cast(getSelectionModel(), SelectionModelRef::class)
    SelectionState(
      selection.getSelectionStart(),
      selection.getSelectionEnd(),
      getCaretModel().getOffset(),
      selection.getSelectedText(false),
    )
  }

  /** Titles of the open popups, e.g. `Generate` */
  protected fun popupTitles(): List<String> =
    driver.ui.xx("//div[@class='EngravedLabel']").list().flatMap { label -> label.getAllTexts().map { it.text } }

  /** Whether the completion popup is shown */
  protected fun isLookupShown(): Boolean = driver.ui.x("//div[@class='LookupList']").present()

  /** Whether the summary popup (e.g. the type of the selected item) is shown next to the completion popup */
  protected fun isLookupSummaryShown(): Boolean = driver.ui.x("//div[@class='ParameterInfoListView']").present()

  /**
   * Shows the summary popup next to the open completion popup of the JetBrains Client, as the client does when the
   * backend sends a summary. When the backend sends one depends on the state of the project, so tests can't rely on it
   */
  protected fun showLookupSummary(text: String) {
    val editor = withEditor { editor }
    driver.withContext(OnDispatcher.EDT) {
      val lookup = checkNotNull(utility(LookupManagerUtil::class).getActiveLookup(editor)) { "No completion popup" }
      val string = new(
        RichAttributedStringModelRef::class,
        null, text, null, null, null,
        utility(EffectStyleUtil::class).valueOf("None"),
        utility(FontStyleUtil::class).valueOf("Regular"),
      )
      val line = new(RichAttributedTextModelRef::class, listOf(string))
      val block = new(RichAttributedTextBlockModelRef::class, listOf(line))
      val item = new(SummaryInfoItemRef::class, block, null)
      val summary = new(LookupSummaryInfoRef::class, listOf(item), false)
      val withTexts = new(LookupSummaryInfoWithTextsRef::class, summary, "", "", "")
      val lifetime = new(LifetimeDefinitionRef::class).getLifetime()
      utility(FrontendLookupSummaryInfoUtil::class).showSummaryInfoPopup(lifetime, withTexts, lookup)
    }
  }

  /** Number of started processes in the Run tool window that are still running */
  protected fun runningProcesses(): Int = driver.withContext {
    getRunContentManager(singleProject()).getAllDescriptors().count { it.getProcessHandler()?.isProcessTerminated() == false }
  }

  /** Selected row of the focused tree, or null if the focus isn't in a tree */
  protected fun focusedTreeRow(): Int? = driver.withContext(OnDispatcher.EDT) {
    val owner = utility(KeyboardFocusManagerUtil::class).getCurrentKeyboardFocusManager().getFocusOwner()
    owner?.let { runCatching { it.getLeadSelectionRow() }.getOrNull() }
  }

  protected fun waitUntil(timeoutMs: Long = 5000, pollMs: Long = 200, check: () -> Boolean): Boolean {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < deadline) {
      if (check()) return true
      Thread.sleep(pollMs)
    }
    return false
  }

  // ── Assertions ──────────────────────────────────────────────

  /** Asserts the editor text, polling until timeout */
  protected fun assertText(expected: String) {
    var text = ""
    val found = waitUntil { text = editorText(); text == expected }
    assertTrue(found) { "Expected text:\n$expected\nActual:\n$text" }
  }

  /** Asserts the line of the caret, polling until timeout */
  protected fun assertCaretLine(expected: Int) {
    var line = -1
    waitUntil { line = caretLine(); line == expected }
    assertEquals(expected, line, "Caret line")
  }

  /** Asserts that a popup with [title] is shown, polling until timeout */
  protected fun assertPopup(title: String) {
    var titles = emptyList<String>()
    val found = waitUntil(timeoutMs = 10_000) { titles = popupTitles(); title in titles }
    assertTrue(found) { "Expected a popup '$title'. Shown popups: $titles" }
  }

  /** Asserts the selected text, polling until timeout. Rider's backend applies some changes asynchronously */
  protected fun assertSelection(expected: String?) {
    var selection: String? = null
    val found = waitUntil { selection = selectedText(); selection == expected }
    assertTrue(found) { "Expected selection '$expected'. Actual: '$selection'" }
  }

  /**
   * Asserts the caret is on the first or the last selected character, as in Vim's Visual mode with the default
   * `selection=inclusive`, polling until timeout
   */
  protected fun assertCaretOnSelectionEnd() {
    var state: SelectionState? = null
    val found = waitUntil {
      val current = selectionState()
      state = current
      current.caret == current.start || current.caret == current.end - 1
    }
    assertTrue(found) { "Expected the caret on the first or the last selected character. Actual: $state" }
  }

  /** Asserts the selected text contains [text], polling until timeout */
  protected fun assertSelectionContains(text: String) {
    var selection: String? = null
    val found = waitUntil { selection = selectedText(); selection?.contains(text) == true }
    assertTrue(found) { "Expected selection containing '$text'. Actual: '$selection'" }
  }

  companion object {
    private const val PROJECT = "ConsoleApp"
    const val PROGRAM = "$PROJECT/Program.cs"

    /** `-PriderVersion=2026.1` runs the tests in another Rider release */
    private val RIDER_VERSION = System.getProperty("ideavim.rider.version", "2026.2.3.1")

    // Inlined IdeInfo for Rider, as the IdeInfo.Rider extension lives in a separate starter module
    private val RIDER = IdeInfo(
      productCode = "RD",
      platformPrefix = "Rider",
      executableFileName = "rider",
      fullName = "Rider",
      qodanaProductCode = "QDNET",
    )

    fun resolvePluginPath(): Path {
      val pathStr = System.getProperty("ideavim.plugin.path")
        ?: error(
          "System property 'ideavim.plugin.path' is not set. " +
            "Run via: ./gradlew :tests:ui-rd-tests:testUi"
        )
      return Path(pathStr)
    }
  }
}

@Remote("com.intellij.openapi.vfs.LocalFileSystem")
interface LocalFileSystemUtil {
  fun getInstance(): LocalFileSystem
}

@Remote("com.intellij.openapi.vfs.LocalFileSystem")
interface LocalFileSystem {
  fun refreshAndFindFileByPath(path: String): VirtualFile?
}

@Remote("com.intellij.openapi.editor.SelectionModel")
// The driver SDK's SelectionModel only has getSelectedText() without arguments in 2025.3
interface SelectionModelRef {
  fun getSelectionStart(): Int
  fun getSelectionEnd(): Int
  fun getSelectedText(allCarets: Boolean): String?
}

@Remote("com.intellij.openapi.editor.Editor")
interface ScrollEditorRef {
  fun getScrollingModel(): ScrollingModelRef
  fun getStickyLinesPanelHeight(): Int
}

@Remote("com.intellij.openapi.editor.Editor")
interface SettingsEditorRef {
  fun getSettings(): EditorSettingsRef
}

@Remote("com.intellij.openapi.editor.EditorSettings")
interface EditorSettingsRef {
  fun isVirtualSpace(): Boolean
}

@Remote("com.intellij.openapi.editor.EditorFactory", rdTarget = RdTarget.BACKEND)
interface BackendEditorFactoryUtil {
  fun getInstance(): BackendEditorFactoryRef
}

@Remote("com.intellij.openapi.editor.EditorFactory", rdTarget = RdTarget.BACKEND)
interface BackendEditorFactoryRef {
  fun getAllEditors(): Array<BackendEditorRef>
}

@Remote("com.intellij.openapi.editor.Editor", rdTarget = RdTarget.BACKEND)
interface BackendEditorRef {
  fun getDocument(): BackendDocumentRef
  fun getSettings(): BackendEditorSettingsStateRef
  fun getCaretModel(): BackendCaretModelRef
}

@Remote("com.intellij.openapi.editor.Document", rdTarget = RdTarget.BACKEND)
interface BackendDocumentRef {
  fun getText(): String
}

@Remote("com.intellij.openapi.editor.EditorSettings", rdTarget = RdTarget.BACKEND)
interface BackendEditorSettingsStateRef {
  fun isVirtualSpace(): Boolean
}

@Remote("com.intellij.openapi.editor.CaretModel", rdTarget = RdTarget.BACKEND)
interface BackendCaretModelRef {
  fun getOffset(): Int
  fun getLogicalPosition(): BackendLogicalPositionRef
}

@Remote("com.intellij.openapi.editor.LogicalPosition", rdTarget = RdTarget.BACKEND)
interface BackendLogicalPositionRef {
  fun getColumn(): Int
}

@Remote("com.intellij.openapi.editor.ScrollingModel")
interface ScrollingModelRef {
  fun getVerticalScrollOffset(): Int
}

@Remote("com.intellij.openapi.ide.CopyPasteManager")
interface CopyPasteManagerUtil {
  fun getInstance(): CopyPasteManagerRef
}

@Remote("com.intellij.openapi.ide.CopyPasteManager")
interface CopyPasteManagerRef {
  fun setContents(content: StringSelectionRef)
  fun getAllContents(): Array<TransferableRef>
}

@Remote("java.awt.datatransfer.Transferable")
interface TransferableRef

@Remote("com.intellij.openapi.editor.EditorModificationUtil")
interface EditorModificationUtilRef {
  fun getStringContent(content: TransferableRef): String?
}

@Remote("java.awt.datatransfer.StringSelection")
interface StringSelectionRef

@Remote("java.awt.KeyboardFocusManager")
interface KeyboardFocusManagerUtil {
  fun getCurrentKeyboardFocusManager(): KeyboardFocusManagerRef
}

@Remote("java.awt.KeyboardFocusManager")
interface KeyboardFocusManagerRef {
  fun getFocusOwner(): JTreeRef?
}

/** Only works when the referenced component is a JTree */
@Remote("javax.swing.JTree")
interface JTreeRef {
  fun getLeadSelectionRow(): Int
}

@Remote("com.intellij.codeInsight.lookup.LookupManager", rdTarget = RdTarget.FRONTEND)
interface LookupManagerUtil {
  fun getActiveLookup(editor: Editor?): LookupImplRef?
}

@Remote("com.intellij.codeInsight.lookup.impl.LookupImpl", rdTarget = RdTarget.FRONTEND)
interface LookupImplRef

@Remote(
  "com.jetbrains.rdclient.completion.summaryInfo.FrontendLookupSummaryInfoUtilKt",
  plugin = RD_CLIENT,
  rdTarget = RdTarget.FRONTEND,
)
interface FrontendLookupSummaryInfoUtil {
  fun showSummaryInfoPopup(lifetime: LifetimeRef, summaryInfoWithTexts: LookupSummaryInfoWithTextsRef, lookup: LookupImplRef)
}

@Remote("com.jetbrains.rd.util.lifetime.LifetimeDefinition", plugin = RD_CLIENT, rdTarget = RdTarget.FRONTEND)
interface LifetimeDefinitionRef {
  fun getLifetime(): LifetimeRef
}

@Remote("com.jetbrains.rd.util.lifetime.Lifetime", plugin = RD_CLIENT, rdTarget = RdTarget.FRONTEND)
interface LifetimeRef

@Remote("com.jetbrains.rd.ide.model.LookupSummaryInfoWithTexts", plugin = RD_CLIENT, rdTarget = RdTarget.FRONTEND)
interface LookupSummaryInfoWithTextsRef

@Remote("com.jetbrains.rd.ide.model.LookupSummaryInfo", plugin = RD_CLIENT, rdTarget = RdTarget.FRONTEND)
interface LookupSummaryInfoRef

@Remote("com.jetbrains.rd.ide.model.SummaryInfoItem", plugin = RD_CLIENT, rdTarget = RdTarget.FRONTEND)
interface SummaryInfoItemRef

@Remote("com.jetbrains.rd.ide.model.RichAttributedTextBlockModel", plugin = RD_CLIENT, rdTarget = RdTarget.FRONTEND)
interface RichAttributedTextBlockModelRef

@Remote("com.jetbrains.rd.ide.model.RichAttributedTextModel", plugin = RD_CLIENT, rdTarget = RdTarget.FRONTEND)
interface RichAttributedTextModelRef

@Remote("com.jetbrains.rd.ide.model.RichAttributedStringModel", plugin = RD_CLIENT, rdTarget = RdTarget.FRONTEND)
interface RichAttributedStringModelRef

@Remote("com.jetbrains.rd.ide.model.EffectStyle", plugin = RD_CLIENT, rdTarget = RdTarget.FRONTEND)
interface EffectStyleUtil {
  fun valueOf(name: String): EffectStyleRef
}

@Remote("com.jetbrains.rd.ide.model.EffectStyle", plugin = RD_CLIENT, rdTarget = RdTarget.FRONTEND)
interface EffectStyleRef

@Remote("com.jetbrains.rd.ide.model.FontStyle", plugin = RD_CLIENT, rdTarget = RdTarget.FRONTEND)
interface FontStyleUtil {
  fun valueOf(name: String): FontStyleRef
}

@Remote("com.jetbrains.rd.ide.model.FontStyle", plugin = RD_CLIENT, rdTarget = RdTarget.FRONTEND)
interface FontStyleRef

/** The module of the Rider frontend with the completion summary popup, its classloader also sees the Rider protocol model */
private const val RD_CLIENT = "com.intellij/intellij.rd.client"

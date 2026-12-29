/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

import org.jetbrains.changelog.Changelog
import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.intellij.platform.gradle.tasks.aware.SplitModeAware
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

buildscript {
  repositories {
    maven { url = uri("https://cache-redirector.jetbrains.com/repo.maven.apache.org/maven2") }
    maven { url = uri("https://jitpack.io") }
  }

  dependencies {
    classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.3.20")
    classpath("com.github.AlexPl292:mark-down-to-slack:1.1.2")
    classpath("org.eclipse.jgit:org.eclipse.jgit:6.6.0.202305301015-r")

    // This is needed for jgit to connect to ssh
    classpath("org.eclipse.jgit:org.eclipse.jgit.ssh.apache:7.8.0.202609011348-r")
    classpath("org.kohsuke:github-api:1.305")

    classpath("io.ktor:ktor-client-core:3.6.0")
    classpath("io.ktor:ktor-client-cio:3.6.0")
    classpath("io.ktor:ktor-client-auth:3.6.0")
    classpath("io.ktor:ktor-client-content-negotiation:3.6.0")
    classpath("io.ktor:ktor-serialization-kotlinx-json:3.6.0")

    // This comes from the changelog plugin
//        classpath("org.jetbrains:markdown:0.3.1")
  }
}

plugins {
  java
  kotlin("jvm") version "2.3.20"
  application
  id("java-test-fixtures")

  // NOTE: Unignore "test block comment falls back to line comment when not available" test
  //   After changing this version. It supposed to work on the next version of the gradle plugin
  //   Or go report to the devs that this test still fails.
  id("org.jetbrains.intellij.platform") version "2.18.0"

  id("org.jetbrains.changelog") version "2.5.0"
  id("com.dorongold.task-tree") version "4.0.2"
  id("com.google.devtools.ksp")
}

val moduleSources by configurations.registering

// Import variables from gradle.properties file
val javaVersion: String by project
val kotlinVersion: String by project
val ideaVersion: String by project

val ideaBranchNumber = ideaVersion.substringBefore('-').split('.').let { parts ->
  val head = parts[0].toIntOrNull() ?: Int.MAX_VALUE // LATEST-EAP-SNAPSHOT
  val isProductVersion = head > 1000                // 2026.2 rather than 262.8665.258
  if (isProductVersion) (head % 100) * 10 + (parts.getOrNull(1)?.toIntOrNull() ?: 1) else head
}

// com.intellij.ide.bookmark.* left lib/app.jar for a bundled plugin in 2026.2; older
// product-info.json files list neither the plugin id nor the module, which fails resolution.
val bookmarksIsSeparatePlugin = ideaBranchNumber >= 262

// JCEF left the core for the bundled com.intellij.modules.jcef plugin in 2026.2; before that the id is only
// an alias of the core and there are no modules to resolve
val jcefIsSeparatePlugin = ideaBranchNumber >= 262

// In 2026.3 XML, VCS and the local process service moved from the core to bundled plugins, and the bookmarks
// plugin was renamed to com.intellij.bookmarks, keeping the old id only as an alias
val isAtLeast263 = ideaBranchNumber >= 263
val ideaType: String by project
val instrumentPluginCode: String by project
val remoteRobotVersion: String by project

val fleetRpcVersion: String by project
val publishChannels: String by project
val publishToken: String by project

val slackUrl: String by project
val youtrackToken: String by project

val releaseType: String? by project

repositories {
  maven { url = uri("https://cache-redirector.jetbrains.com/repo.maven.apache.org/maven2") }
  maven("https://cache-redirector.jetbrains.com/packages.jetbrains.team/maven/p/ij/intellij-dependencies")
  intellijPlatform {
    defaultRepositories()
  }
}

dependencies {
  api(project(":vim-engine"))
  api(project(":api"))
  api(project(":ideavim-common"))

  compileOnly("org.jetbrains.kotlin:kotlin-stdlib:$kotlinVersion")
  compileOnly("org.jetbrains:annotations:26.1.0")
  ksp(project(":annotation-processors"))
  compileOnly(project(":annotation-processors"))

  kotlinCompilerPluginClasspath("org.jetbrains.kotlin:kotlin-serialization-compiler-plugin:$kotlinVersion")
  kotlinCompilerPluginClasspath("com.jetbrains.fleet:rpc-compiler-plugin:$fleetRpcVersion")

  intellijPlatform {
    // Snapshots don't use installers
    // https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-dependencies-extension.html#target-versions-installers
    var useInstaller = "EAP-SNAPSHOT" !in ideaVersion
    if (ideaType == "RD") {
      // Using Rider as a target IntelliJ Platform with `useInstaller = true` is currently not supported, please set `useInstaller = false` instead. See: https://github.com/JetBrains/intellij-platform-gradle-plugin/issues/1852
      useInstaller = false
    }

    // Note that it is also possible to use local("...") to compile against a locally installed IDE
    // E.g. local("/Users/{user}/Applications/IntelliJ IDEA Ultimate.app")
    // Or something like: intellijIdeaUltimate(ideaVersion)
    create(ideaType, ideaVersion) { this.useInstaller = useInstaller }

    pluginVerifier()
    zipSigner()

    testFramework(TestFrameworkType.Platform)
    testFramework(TestFrameworkType.JUnit5)
    // Tests for diff previews that follow a tree of changes, which lives in this module (see :ideavim-vcs)
    testBundledModule("intellij.platform.vcs.impl")
    testBundledModule("intellij.platform.vcs.impl.shared")
    // TerminalNavDispatcherTest runs the terminal's own key dispatcher
    testBundledPlugin("org.jetbrains.plugins.terminal")
    if (isAtLeast263) {
      testBundledPlugins("com.intellij.xml", "com.intellij.platform.vcs")
      testBundledModule("intellij.platform.vcs")
      testBundledModule("intellij.platform.vcs.core")
    }

    pluginComposedModule(runtimeOnly(project(":ideavim-common")))
    pluginModule(runtimeOnly(project(":ideavim-frontend")))
    pluginModule(runtimeOnly(project(":ideavim-frontend-split")))
    pluginModule(runtimeOnly(project(":ideavim-backend")))
    pluginModule(runtimeOnly(project(":ideavim-backend-bookmarks")))
    pluginModule(runtimeOnly(project(":ideavim-backend-bookmarks-core")))
    pluginModule(runtimeOnly(project(":ideavim-backend-git")))
    pluginModule(runtimeOnly(project(":ideavim-backend-git-legacy")))
    pluginModule(runtimeOnly(project(":ideavim-acejump")))
    pluginModule(runtimeOnly(project(":ideavim-rider")))
    pluginModule(runtimeOnly(project(":ideavim-rider-frontend")))
    pluginModule(runtimeOnly(project(":ideavim-clion-nova")))
    pluginModule(runtimeOnly(project(":ideavim-terminal")))
    pluginModule(runtimeOnly(project(":ideavim-vcs")))
    pluginModule(runtimeOnly(project(":ideavim-air")))
    pluginModule(runtimeOnly(project(":ideavim-rpc")))

    bundledModule("intellij.spellchecker")
    // Not on older versions, where its classes are in the core: its dependencies would go first on the test classpath
    // and shadow the libraries of the core
    if (isAtLeast263) bundledModule("intellij.platform.rpc.topics")
    if (bookmarksIsSeparatePlugin) bundledPlugin("intellij.bookmarks.plugin")
    if (jcefIsSeparatePlugin) bundledModules("intellij.platform.ui.jcef", "intellij.libraries.jcef")
  }

  moduleSources(project(":vim-engine", "sourcesJarArtifacts"))

  // --------- Test dependencies ----------

  testApi("com.squareup.okhttp3:okhttp:5.5.0")

  // The AIR plugin isn't in the test IDE, so tests register the module's chat input provider themselves
  testImplementation(project(":ideavim-air"))
  // The same for Rider
  testImplementation(project(":ideavim-rider-frontend"))

  // https://mvnrepository.com/artifact/com.ensarsarajcic.neovim.java/neovim-api
  // Its Jackson 2.9.10 shadows the platform's own on the flat test classpath.
  val excludeStaleJackson: ExternalModuleDependency.() -> Unit = {
    exclude(group = "com.fasterxml.jackson.core")
  }
  testImplementation("com.ensarsarajcic.neovim.java:neovim-api:0.2.3", excludeStaleJackson)
  testImplementation("com.ensarsarajcic.neovim.java:core-rpc:0.2.3", excludeStaleJackson)
  testFixturesImplementation("com.ensarsarajcic.neovim.java:neovim-api:0.2.3", excludeStaleJackson)
  testFixturesImplementation("com.ensarsarajcic.neovim.java:core-rpc:0.2.3", excludeStaleJackson)

  // https://mvnrepository.com/artifact/org.jetbrains.kotlin/kotlin-test
  testImplementation("org.jetbrains.kotlin:kotlin-test:$kotlinVersion")
  testFixturesImplementation("org.jetbrains.kotlin:kotlin-test:$kotlinVersion")

  // https://mvnrepository.com/artifact/org.mockito.kotlin/mockito-kotlin
  testImplementation("org.mockito.kotlin:mockito-kotlin:6.3.0")

  testImplementation("org.junit.jupiter:junit-jupiter-api:6.0.0")
  testImplementation("org.junit.jupiter:junit-jupiter-engine:6.0.0")
  testImplementation("org.junit.jupiter:junit-jupiter-params:6.0.0")
  testFixturesImplementation("org.junit.jupiter:junit-jupiter-api:6.0.0")
  testFixturesImplementation("org.junit.jupiter:junit-jupiter-engine:6.0.0")
  testFixturesImplementation("org.junit.jupiter:junit-jupiter-params:6.0.0")

  // Temp workaround suggested in https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-faq.html#junit5-test-framework-refers-to-junit4
  // Can be removed when IJPL-159134 is fixed
//  testRuntimeOnly("junit:junit:4.13.2")
  testImplementation("org.junit.vintage:junit-vintage-engine:6.1.3")
//  testFixturesImplementation("org.junit.vintage:junit-vintage-engine:5.10.3")
}

configurations {
  runtimeClasspath {
    exclude(group = "org.antlr", module = "antlr4")
  }
}

val toolchainJavaVersion = JavaLanguageVersion.of(javaVersion)
allprojects {
  afterEvaluate {
    tasks.withType<Test>().configureEach {
      javaLauncher.set(
        project.extensions.getByType<JavaToolchainService>().launcherFor {
          languageVersion.set(toolchainJavaVersion)
        }
      )
    }
  }
}


val currentJavaVersion = javaToolchains.launcherFor {}.get().metadata.languageVersion.toString()
if (currentJavaVersion != javaVersion) {
  // NOTE: I made this exception because the default Gradle error message is horrible, noone can understand it.
  throw RuntimeException(
    """
    Incorrect java version used for building.
    IdeaVim uses java version $javaVersion, but the current java version is $currentJavaVersion.
    If IntelliJ IDEA is used, change the setting in "Settings | Build, Execution, Deployment | Build Tools | Gradle"
    If build is run from the terminal, set JAVA_HOME environment variable to the correct java version.
  """.trimIndent()
  )
}

tasks {
  test {
    useJUnitPlatform()

    // Without this the test IDE starts every plugin bundled with the product; a startup
    // error in any of them is rethrown as a failure of whichever IdeaVim test ran first.
    systemProperty(
      "idea.load.plugins.id",
      listOfNotNull(
        "com.intellij",
        "IdeaVIM",
        "AceJump",
        "intellij.bookmarks.plugin".takeIf { bookmarksIsSeparatePlugin && !isAtLeast263 },
        "com.intellij.bookmarks".takeIf { isAtLeast263 },
        "com.intellij.xml".takeIf { isAtLeast263 },
        "com.intellij.platform.vcs".takeIf { isAtLeast263 },
        "com.intellij.modules.pty4j".takeIf { isAtLeast263 },
      ).joinToString(","),
    )

    // Set teamcity env variable locally to run additional tests for leaks.
    println("Project leak checks: If you experience project leaks on TeamCity that doesn't reproduce locally")
    println("Uncomment the following line in build.gradle to enable leak checks (see build.gradle config)")
    environment("TEAMCITY_VERSION" to "X")

    systemProperty("ideavim.nvim.test", System.getProperty("nvim") ?: false)

    // This removes all localization plugins from the test version of IJ.
    // There is a bug that IJ for tests may be loaded with a different locale and some keys may be missing there,
    //   what breaks the tests. This usually happens in EAP versions of IJ.
    classpath -= classpath.filter { it.name.startsWith("localization-") && it.name.endsWith(".jar") }
  }

  compileJava {
    // CodeQL can't resolve the 'by project' property, so we need to give it a hint. This is the minimum version we need
    // so doesn't have to match exactly
    // Hint for the CodeQL autobuilder: sourceCompatibility = 17
    sourceCompatibility = javaVersion
    targetCompatibility = javaVersion

    options.encoding = "UTF-8"
  }

  // Uncomment to run the plugin in a custom IDE, rather than the IDE specified as a compile target in dependencies
  // Note that the version must be greater than the plugin's target version, for obvious reasons
  // You can also set splitMode and splitModeTarget here to test split mode in a custom IDE
//  val runIdeCustom by intellijPlatformTesting.runIde.registering {
//    type = IntelliJPlatformType.Rider
//    version = "2024.1.2"
//  }

  // Uncomment to run the plugin in a locally installed IDE
//  val runIdeLocal by intellijPlatformTesting.runIde.registering {
//    localPath = file("/Users/{user}/Applications/WebStorm.app")
//  }

  runIde {
    systemProperty("ideavim.use.debug.ideavimrc", "true")
  }

  // AIR is only published for 2026.2 (since-build 262.8665), so it can't run in the default IDE version.
  // The version is pinned because the latest compatible one on Marketplace is an x86_64-only build.
  val runIdeWithAir by intellijPlatformTesting.runIde.registering {
    version = "2026.2.3"
    task {
      systemProperty("ideavim.use.debug.ideavimrc", "true")
    }

    plugins {
      plugin("com.intellij.air", "262.8665.467")
    }
  }

  val runPycharm by intellijPlatformTesting.runIde.registering {
    type = IntelliJPlatformType.PyCharmProfessional
    version = "2026.1"
  }

  val runWebstorm by intellijPlatformTesting.runIde.registering {
    type = IntelliJPlatformType.WebStorm
    version = "2026.1"
  }

  val runClion by intellijPlatformTesting.runIde.registering {
    type = IntelliJPlatformType.CLion
    version = "2026.1"
  }

  val runIdeForUiTests by intellijPlatformTesting.runIde.registering {
    version = "2026.1"
    task {
      jvmArgumentProviders += CommandLineArgumentProvider {
        listOf(
          "-Drobot-server.port=8082",
          "-Dide.mac.message.dialogs.as.sheets=false",
          "-Djb.privacy.policy.text=<!--999.999-->",
          "-Djb.consents.confirmation.enabled=false",
          "-Dide.show.tips.on.startup.default.value=false",
        )
      }
    }

    plugins {
      robotServerPlugin(remoteRobotVersion)
    }
  }

//  val runIdeSplitMode by intellijPlatformTesting.runIde.registering {
//    version = "2026.2"
//    splitMode = true
//    splitModeTarget = SplitModeAware.SplitModeTarget.BOTH
//
//    plugins {
//      plugin("AceJump", "3.8.22")
//      plugin("org.jetbrains.IdeaVim-EasyMotion", "1.16")
//    }
//  }
  val runWebstormSplitMode by intellijPlatformTesting.runIde.registering {
    type = IntelliJPlatformType.WebStorm
    version = "2025.3.2"
    splitMode = true
    splitModeTarget = SplitModeAware.SplitModeTarget.BOTH

    plugins {
      plugin("AceJump", "3.8.22")
      plugin("org.jetbrains.IdeaVim-EasyMotion", "1.16")
    }
  }
  val runRider by intellijPlatformTesting.runIde.registering {
    type = IntelliJPlatformType.Rider
    version = "2026.2.3.1"
    // Using Rider as a target IntelliJ Platform with `useInstaller = true` is currently not supported, please set `useInstaller = false` instead. See: https://github.com/JetBrains/intellij-platform-gradle-plugin/issues/1852
    useInstaller = false
    task {
      systemProperty("idea.log.debug.categories", "com.maddyhome.idea.vim.handler.EditorHandlersChainLogger")
    }
    plugins {
      plugin("AceJump", "3.8.22")
      plugin("org.jetbrains.IdeaVim-EasyMotion", "1.16")
    }
  }
  val runCLionSplitMode by intellijPlatformTesting.runIde.registering {
    type = IntelliJPlatformType.CLion
    version = "2026.1"
    splitMode = true
    splitModeTarget = SplitModeAware.SplitModeTarget.BOTH

    plugins {
      plugin("AceJump", "3.8.22")
      plugin("org.jetbrains.IdeaVim-EasyMotion", "1.16")
    }
  }
  val runPycharmSplitMode by intellijPlatformTesting.runIde.registering {
    type = IntelliJPlatformType.PyCharmProfessional
    version = "2026.1"
    splitMode = true
    splitModeTarget = SplitModeAware.SplitModeTarget.BOTH

    plugins {
      plugin("AceJump", "3.8.22")
      plugin("org.jetbrains.IdeaVim-EasyMotion", "1.16")
    }
  }

  // Run split mode with a JDWP debug agent on the frontend (JetBrains Client) process.
  // After the frontend window appears, run the "Split Frontend Debugger" run configuration to attach.
  val runIdeSplitModeDebugFrontend by intellijPlatformTesting.runIde.registering {
    splitMode = true
    splitModeTarget = SplitModeAware.SplitModeTarget.BOTH

    plugins {
      plugin("AceJump", "3.8.22")
      plugin("org.jetbrains.IdeaVim-EasyMotion", "1.16")
    }

    prepareSandboxTask {
      val sandboxDir = project.layout.buildDirectory.dir("idea-sandbox").map { it.asFile }
      doLast {
        val debugLine = "-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5006"
        val vmoptions = sandboxDir.get().walkTopDown()
          .filter { it.name == "jetbrains_client64.vmoptions" && it.path.contains("runIdeSplitModeDebugFrontend") }
          .firstOrNull()
          ?: sandboxDir.get().walkTopDown()
            .filter { it.name == "jetbrains_client64.vmoptions" }
            .firstOrNull()

        if (vmoptions != null) {
          val content = vmoptions.readText()
          if (debugLine !in content) {
            vmoptions.appendText("\n$debugLine\n")
            logger.lifecycle("Patched frontend vmoptions with JDWP debug agent: ${vmoptions.absolutePath}")
          }
          logger.lifecycle("Connect a Remote JVM Debug configuration to localhost:5006")
        } else {
          logger.warn(
            "Could not find jetbrains_client64.vmoptions in sandbox. " +
                    "Run `./gradlew runIdeSplitMode` once first to populate the sandbox, then use this task."
          )
        }
      }
    }
  }

  val runPycharmSplitModeDebugFrontend by intellijPlatformTesting.runIde.registering {
    type = IntelliJPlatformType.PyCharmProfessional
    version = "2026.1"
    splitMode = true
    splitModeTarget = SplitModeAware.SplitModeTarget.BOTH

    plugins {
      plugin("AceJump", "3.8.22")
      plugin("org.jetbrains.IdeaVim-EasyMotion", "1.16")
    }

    prepareSandboxTask {
      val sandboxDir = project.layout.buildDirectory.dir("idea-sandbox").map { it.asFile }
      doLast {
        val debugLine = "-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5006"
        val vmoptions = sandboxDir.get().walkTopDown()
          .filter { it.name == "jetbrains_client64.vmoptions" && it.path.contains("runPycharmSplitModeDebugFrontend") }
          .firstOrNull()
          ?: sandboxDir.get().walkTopDown()
            .filter { it.name == "jetbrains_client64.vmoptions" }
            .firstOrNull()

        if (vmoptions != null) {
          val content = vmoptions.readText()
          if (debugLine !in content) {
            vmoptions.appendText("\n$debugLine\n")
            logger.lifecycle("Patched frontend vmoptions with JDWP debug agent: ${vmoptions.absolutePath}")
          }
          logger.lifecycle("Connect a Remote JVM Debug configuration to localhost:5006")
        } else {
          logger.warn(
            "Could not find jetbrains_client64.vmoptions in sandbox. " +
                    "Run `./gradlew runPycharmSplitMode` once first to populate the sandbox, then use this task."
          )
        }
      }
    }
  }

  val testIdeSplitMode by intellijPlatformTesting.testIde.registering {
    splitMode = true
    splitModeTarget = SplitModeAware.SplitModeTarget.BOTH

    plugins {
      plugin("AceJump", "3.8.22")
      plugin("org.jetbrains.IdeaVim-EasyMotion", "1.16")
    }

    task {
      useJUnitPlatform()
    }
  }

  // Add plugin open API sources to the plugin ZIP
  val sourcesJar by registering(Jar::class) {
    dependsOn(moduleSources)
    destinationDirectory.set(layout.buildDirectory.dir("libs"))
    archiveClassifier.set(DocsType.SOURCES)
    from(sourceSets.main.map { it.kotlin })
    from(provider {
      moduleSources.map {
        it.map { jarFile -> zipTree(jarFile) }
      }
    })
  }

  buildPlugin {
    dependsOn(sourcesJar)
    from(sourcesJar) { into("lib/src") }
  }
}

java {
  toolchain {
    languageVersion.set(JavaLanguageVersion.of(javaVersion))
  }
}

kotlin {
  jvmToolchain {
    languageVersion.set(JavaLanguageVersion.of(javaVersion))
  }

  compilerOptions {
    jvmTarget.set(JvmTarget.fromTarget(javaVersion))

    // See https://plugins.jetbrains.com/docs/intellij/using-kotlin.html#kotlin-standard-library
    // For the list of bundled versions
    apiVersion.set(KotlinVersion.KOTLIN_2_0)
    freeCompilerArgs = listOf(
      "-Xjvm-default=all-compatibility",

      // Needed to compile the AceJump which uses kotlin beta
      //  Without these two option compilation fails
      "-Xskip-prerelease-check",
      "-Xallow-unstable-dependencies",
    )
//            allWarningsAsErrors = true
  }
}

gradle.projectsEvaluated {
  tasks.compileJava {
//        options.compilerArgs.add("-Werror")
    options.compilerArgs.add("-Xlint:deprecation")
  }
}

// --- Intellij plugin

// The rendered change notes body, plus the version whose CHANGES.md section it came from.
// Patch releases have no section of their own (promoteChangelog.ts rolls them into the parent
// minor), so 2.45.1 resolves to 2.45.0 - and so does its YouTrack link, because releaseActions.ts
// only ever creates fix versions for minors. Note that getLatest() returns the first section in
// file order, not the highest version, so CHANGES.md must stay sorted and free of empty headers.
val changeNotesParts = provider {
  val version = project.version.toString()
  val parentMinor = Regex("""^(\d+\.\d+)\.\d+$""").matchEntire(version)?.let { "${it.groupValues[1]}.0" }
  with(changelog) {
    val item = getOrNull(version)
      ?: parentMinor?.let { getOrNull(it) }
      ?: getLatest()
    val rendered = renderItem(
      item.withHeader(false).withEmptySections(false),
      Changelog.OutputType.HTML,
    )
    rendered to item.version
  }
}

intellijPlatform {
  pluginConfiguration {
    name = "IdeaVim"
    changeNotes.set(changeNotesParts.map { (rendered, notesVersion) ->
      val youtrackUrl =
        "https://youtrack.jetbrains.com/issues/VIM?q=State:%20Fixed%20Fix%20versions:%20$notesVersion"
      "$rendered<br>\n<a href=\"$youtrackUrl\">Changelog</a>"
    })

    ideaVersion {
      // Let the Gradle plugin set the since-build version. It defaults to the version of the IDE we're building against
      // specified as two components, `{branch}.{build}` (e.g., "241.15989"). There is no third component specified.
      // The until-build version defaults to `{branch}.*`, but we want to support _all_ future versions, so we set it
      // with a null provider (the provider is important).
      // By letting the Gradle plugin handle this, the Plugin DevKit IntelliJ plugin cannot help us with the "Usage of
      // IntelliJ API not available in older IDEs" inspection. However, since our since-build is the version we compile
      // against, we can never get an API that's newer - it would be an unresolved symbol.
      untilBuild.set(provider { null })
    }
  }

  publishing {
    channels.set(publishChannels.split(","))
    token.set(publishToken)
  }

  signing {
    certificateChain.set(providers.environmentVariable("CERTIFICATE_CHAIN"))
    privateKey.set(providers.environmentVariable("PRIVATE_KEY"))
    password.set(providers.environmentVariable("PRIVATE_KEY_PASSWORD"))
  }

  pluginVerification {
    teamCityOutputFormat = true
    ides {
      recommended()
    }
    // AceJump is a third-party Marketplace plugin; the verifier doesn't have it on its classpath
    // (only bundled IDE plugins are resolved). Suppress "Package 'org.acejump' is not found" so
    // the optional integration in :ideavim-acejump doesn't fail verification.
    externalPrefixes.add("org.acejump")
    ignoredProblemsFile = layout.projectDirectory.file("plugin-verifier-ignored-problems.txt")
  }

  instrumentCode.set(instrumentPluginCode.toBoolean())
}

ksp {
  arg("generated_directory", "$projectDir/src/main/resources/ksp-generated")
  arg("commands_file", "frontend_commands.json")
  arg("ex_commands_file", "frontend_ex_commands.json")
  arg("vimscript_functions_file", "frontend_vimscript_functions.json")
  arg("extensions_file", "ideavim_extensions.json")
  arg("help_directory", layout.buildDirectory.dir("help").get().asFile.path)
  arg("help_file", "frontend_help.json")
}

afterEvaluate {
  // Written by HelpProcessor, see the generateHelp task
  tasks.named("kspKotlin").configure { outputs.dir(layout.buildDirectory.dir("help")) }
  tasks.named("kspTestFixturesKotlin").configure { enabled = false }
  tasks.named("kspTestKotlin").configure { enabled = false }
}

// Allow test and testFixtures sources to access `internal` members from :ideavim-common.
// This is needed because plugin source code was split into the common module during the
// plugin split, but tests remain in the root project. Kotlin's -Xfriend-paths compiler flag grants
// internal visibility across module boundaries for testing purposes.
// We add both the class directory and the JAR because the IntelliJ Platform Gradle plugin may resolve
// classes from the composed/instrumented JAR rather than raw class files.
val commonProject = project(":ideavim-common")
val commonClassesDir = commonProject.layout.buildDirectory.dir("classes/kotlin/main").get().asFile
tasks.named<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>("compileTestKotlin") {
  friendPaths.from(commonClassesDir)
  friendPaths.from(commonProject.layout.buildDirectory.dir("libs"))
}
tasks.named<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>("compileTestFixturesKotlin") {
  friendPaths.from(commonClassesDir)
  friendPaths.from(commonProject.layout.buildDirectory.dir("libs"))
}


// --- Changelog

changelog {
  groups.set(listOf("Features:", "Changes:", "Deprecations:", "Fixes:", "Merged PRs:"))
  itemPrefix.set("*")
  path.set("${project.projectDir}/CHANGES.md")
  unreleasedTerm.set("To Be Released")
  headerParserRegex.set("(\\d\\.\\d+(.\\d+)?)".toRegex())
//    header = { "${project.version}" }
//    version = "0.60"
}

tasks.named("publishPlugin") {
  setDependsOn(dependsOn.filterNot { it == "patchChangelog" })
}

// Guard against publishing a release with no change notes. If CHANGES.md has no section for the
// version, none for its parent minor, and the fallback section is empty, `changeNotesParts`
// renders to nothing and the marketplace entry becomes a bare link to YouTrack — which is how
// 2.42.1 through 2.45.1 shipped.
tasks.named("patchPluginXml") {
  val notes = changeNotesParts.map { it.first }
  val version = project.version.toString()
  // A stable release must never ship without notes. Anything else (EAP, dev, SNAPSHOT) only
  // warns, so local builds keep working on a half-written changelog.
  val isStableRelease = Regex("""^\d+\.\d+(\.\d+)?$""").matches(version)
  doFirst {
    if (notes.get().isNotBlank()) return@doFirst
    val message = "Change notes for version '$version' are empty: CHANGES.md has no section for it " +
            "and the fallback section has no entries. The release would be published with nothing but a " +
            "link to YouTrack."
    if (isStableRelease) throw GradleException(message)
    logger.warn("WARNING: $message")
  }
}

// Uncomment to enable FUS testing mode
// tasks {
//    withType<org.jetbrains.intellij.tasks.RunIdeTask> {
//        jvmArgs("-Didea.is.internal=true")
//        jvmArgs("-Dfus.internal.test.mode=true")
//    }
// }



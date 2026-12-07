import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.util.Properties

// Euthopiar for Windows.
//
// This module compiles the *same* Kotlin sources as the Android TV build (core + app),
// so every screen, sheet, dialog and animation is the existing Compose UI rendered
// natively on Windows by Compose Multiplatform (Skia / Direct3D).
//
//  * src/compat  - JVM implementations of the Android framework APIs the shared code calls
//                  (Context, Uri, SharedPreferences, Build, Log, ...) and a Media3-compatible
//                  player facade backed by libVLC.
//  * src/main    - Windows entry point and desktop replacements for Android-only subsystems.
//
// Files that cannot work on the desktop are excluded below and replaced in src/main with
// a file of the same package/API.

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.ksp)
}

/** Same version as the Android app; installers need the numeric part only (e.g. 0.5.2). */
val appVersionLabel: String = Regex("""versionName\s*=\s*"([^"]+)"""")
    .find(rootProject.file("app/build.gradle.kts").readText())?.groupValues?.get(1) ?: "0.0.0"
val appVersionName: String = Regex("""^\d+(\.\d+){0,2}""").find(appVersionLabel)?.value ?: "0.0.0"

/** JavaFX ships per-OS jars; the Windows installer is built on Windows (see windows.yml). */
val javafxPlatform: String = run {
    val os = System.getProperty("os.name").lowercase()
    val arm = System.getProperty("os.arch").contains("aarch64")
    when {
        os.contains("win") -> "win"
        os.contains("mac") -> if (arm) "mac-aarch64" else "mac"
        else -> if (arm) "linux-aarch64" else "linux"
    }
}

val sharedCore = rootProject.file("core/src/main/java")
val sharedApp = rootProject.file("app/src/main/java")
val sharedRes = rootProject.file("app/src/main/res")
val sharedAssets = rootProject.file("app/src/main/assets")

/**
 * Shared sources that are replaced by a desktop implementation.
 *
 * A file at src/main/kotlin/<path> automatically shadows core|app/src/main/java/<path>, so a
 * desktop override is just "the same file, written for Windows". Extra Android-only files that
 * have no desktop counterpart at all are listed explicitly.
 */
val desktopOverridesDir = file("src/main/kotlin")
val desktopReplaced: List<String> = desktopOverridesDir.walkTopDown()
    .filter { it.isFile && it.extension == "kt" }
    .map { it.relativeTo(desktopOverridesDir).invariantSeparatorsPath }
    .toList() + listOf(
    // Android entry point (the desktop window is com/euthopiar/desktop/Main.kt)
    "com/euthopiar/MainActivity.kt",
)

/** Copies the shared Android sources minus the files that have a desktop override. */
val syncSharedSources by tasks.registering(Sync::class) {
    // The source filters below live in this script: re-run the copy when they change.
    inputs.file(project.buildFile)
    from(sharedCore)
    from(sharedApp)
    exclude(desktopReplaced)
    include("**/*.kt", "**/*.java")
    into(layout.buildDirectory.dir("generated/shared/kotlin"))
    // Source-level adapters where Compose Desktop's API differs from Compose for Android only
    // in type (not behaviour). Kept deliberately tiny; everything else is shimmed by API.
    // Coil's JVM artifact takes a PlatformContext where Android takes a Context.
    val fontPadding = Regex("""PlatformTextStyle\(\s*includeFontPadding\s*=\s*(true|false)\s*\)""")
    val decorFits = Regex("""decorFitsSystemWindows\s*=\s*(true|false)\s*,?""")
    // core and app are one module here, so `x.infoHash` can smart-cast to Nothing? after a null
    // check and match both extractP2pStreamRequest overloads; name the argument to pick one.
    val p2pInfoHashArg = Regex("""extractP2pStreamRequest\(([^,()]+), ([A-Za-z_][A-Za-z0-9_.]*\.infoHash)([,)])""")
    val composeBackKey = Regex("""\bKey\.Back\b""")
    val coilCtxCall = Regex("""(ImageRequest\.Builder|ImageLoader\.Builder|SingletonImageLoader\.get|maxSizePercent)\(([A-Za-z_][A-Za-z0-9_.]*)([,)])""")
    filter { line ->
        line.replace(".nativeKeyEvent", ".androidKeyEvent")
            .replace("import androidx.lifecycle.viewmodel.compose.viewModel", "import com.euthopiar.desktop.compat.viewModel")
            .replace("import androidx.compose.ui.focus.focusRestorer", "import com.euthopiar.desktop.compat.focusRestorer")
            .replace("import coil3.toBitmap", "import com.euthopiar.desktop.compat.toBitmap")
            .replace("rememberNavController()", "com.euthopiar.desktop.compat.rememberDesktopNavController()")
            // Esc / browser-back is the desktop "Back" button
            .replace(composeBackKey, "Key.Escape")
            // Skia text has no Android font padding to turn off
            .replace(fontPadding, "null")
            .replace(decorFits, "")
            // HapticFeedbackType.Confirm arrived in Compose 1.8; desktop has no haptics anyway
            .replace("HapticFeedbackType.Confirm", "HapticFeedbackType.LongPress")
            .replace(p2pInfoHashArg) { m -> "extractP2pStreamRequest(${m.groupValues[1]}, fallbackInfoHash = ${m.groupValues[2]}${m.groupValues[3]}" }
            .replace(coilCtxCall) { m -> "${m.groupValues[1]}(com.euthopiar.desktop.compat.coilCtx(${m.groupValues[2]})${m.groupValues[3]}" }
    }
    filesMatching("**/*.kt") {
        filter { line ->
            if (line.startsWith("package ")) "$line\nimport com.euthopiar.desktop.compat.input.androidKeyEvent" else line
        }
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    sourceSets.main {
        kotlin.srcDir(syncSharedSources)
        kotlin.srcDir("src/compat/kotlin")
        kotlin.srcDir("src/compat/java")
        kotlin.srcDir(layout.buildDirectory.dir("generated/euthopiar/kotlin"))
        resources.srcDir(layout.buildDirectory.dir("generated/euthopiar/resources"))
    }
    sourceSets.test {
        kotlin.srcDir("src/test/kotlin")
    }
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        freeCompilerArgs.addAll("-Xskip-metadata-version-check", "-nowarn", "-Xjvm-default=all")
        optIn.addAll(
            "androidx.compose.ui.ExperimentalComposeUiApi",
            "androidx.compose.foundation.ExperimentalFoundationApi",
            "androidx.compose.foundation.layout.ExperimentalLayoutApi",
            "androidx.compose.material3.ExperimentalMaterial3Api",
            "androidx.compose.animation.ExperimentalAnimationApi",
        )
    }
}

composeCompiler {
    reportsDestination = layout.buildDirectory.dir("compose_compiler")
}

ksp {
    arg("room.schemaLocation", rootProject.file("app/schemas").absolutePath)
    arg("room.generateKotlin", "true")
}

dependencies {
    // Compose Multiplatform (same androidx.compose.* packages as Jetpack Compose)
    implementation(compose.desktop.currentOs)
    implementation(compose.foundation)
    implementation(compose.material)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation(compose.animation)
    implementation(compose.ui)
    implementation(compose.components.resources)
    implementation(libs.jb.lifecycle.viewmodel.compose)
    implementation(libs.jb.lifecycle.runtime.compose)
    implementation(libs.jb.navigation.compose)
    // Haze 1.5.x is the line built against Compose Multiplatform 1.7 (1.6+ needs Compose 1.8+)
    implementation("dev.chrisbanes.haze:haze:1.5.4")

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.coroutines.swing)
    implementation(libs.kotlinx.serialization.json)

    implementation("io.coil-kt.coil3:coil-compose:3.1.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.1.0")

    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.jsoup)
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.16.1")
    implementation("com.dylibso.chicory:runtime:1.0.0")
    implementation(libs.zxing.core)
    implementation("org.json:json:20240303")

    // Persistence (Kotlin Multiplatform builds of the libraries the Android app uses)
    implementation(libs.room.runtime.kmp)
    implementation(libs.sqlite.bundled)
    ksp(libs.room.compiler.kmp)
    implementation(libs.datastore.preferences.core)

    // JavaScript plugin runtime with Windows natives
    implementation(libs.quickjs.kt.jvm)

    // Headless WebView (JavaFX WebKit) for the JS-rendering source resolver
    listOf("base", "graphics", "controls", "media", "web", "swing").forEach { m ->
        implementation("org.openjfx:javafx-$m:21.0.5:$javafxPlatform")
    }

    // Video playback (libVLC) and LAN discovery
    implementation(libs.vlcj)
    implementation(libs.jmdns)

    // P2P streaming engine (libtorrent)
    implementation("com.frostwire:jlibtorrent:1.2.0.18")
    implementation("com.frostwire:jlibtorrent-windows:1.2.0.18")
    // Linux natives only for running the engine test off Windows; not packaged.
    testRuntimeOnly("com.frostwire:jlibtorrent-linux:1.2.0.18")

    testImplementation("junit:junit:4.13.2")
    testImplementation(kotlin("test"))
}

// ---------------------------------------------------------------------------------------------
// Generated sources: BuildConfig (core + app) and the R class for shared Android resources.
// ---------------------------------------------------------------------------------------------

val generateEuthopiarSources by tasks.registering {
    // Locals, not script-level vals: the configuration cache cannot store the build script object.
    val resDir = sharedRes
    val assetsDir = sharedAssets
    val versionLabel = appVersionLabel
    val buildIdProvider = providers.environmentVariable("GITHUB_SHA").orElse("")
    val vlcVersionProvider = providers.environmentVariable("VLC_VERSION").orElse("3.0.21")
    val outKotlin = layout.buildDirectory.dir("generated/euthopiar/kotlin")
    val outRes = layout.buildDirectory.dir("generated/euthopiar/resources")
    val localPropsFile = rootProject.file("local.properties")
    inputs.dir(resDir)
    inputs.dir(assetsDir)
    inputs.property("versionLabel", versionLabel)
    inputs.property("buildId", buildIdProvider)
    inputs.property("vlcVersion", vlcVersionProvider)
    if (localPropsFile.exists()) inputs.file(localPropsFile)
    outputs.dir(outKotlin)
    outputs.dir(outRes)
    doLast {
        val props = Properties().apply { if (localPropsFile.exists()) localPropsFile.inputStream().use { load(it) } }
        fun prop(name: String) = (props.getProperty(name) ?: System.getenv(name) ?: "")
            .replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$")

        val kDir = outKotlin.get().asFile.apply { deleteRecursively(); mkdirs() }
        val rDir = outRes.get().asFile.apply { deleteRecursively(); mkdirs() }

        val coreKeys = listOf(
            "SUBDL_API_KEY", "TRAKT_CLIENT_ID", "TRAKT_CLIENT_SECRET", "SIMKL_CLIENT_ID", "TMDB_API_KEY",
            "FREEKZ_KEY_TOKEN", "SUPABASE_URL", "SUPABASE_ANON_KEY", "GOOGLE_WEB_CLIENT_ID",
        )
        File(kDir, "com/euthopiar/core/BuildConfig.kt").apply { parentFile.mkdirs() }.writeText(buildString {
            appendLine("package com.euthopiar.core\n")
            appendLine("object BuildConfig {")
            appendLine("    const val DEBUG: Boolean = false")
            appendLine("    const val LIBRARY_PACKAGE_NAME: String = \"com.euthopiar.core\"")
            appendLine("    const val BUILD_TYPE: String = \"release\"")
            coreKeys.forEach { appendLine("    const val $it: String = \"${prop(it)}\"") }
            appendLine("}")
        })
        File(kDir, "com/euthopiar/BuildConfig.kt").apply { parentFile.mkdirs() }.writeText(
            """
            package com.euthopiar

            object BuildConfig {
                const val DEBUG: Boolean = false
                const val APPLICATION_ID: String = "com.euthopiar"
                const val BUILD_TYPE: String = "release"
                const val VERSION_CODE: Int = 19
                const val VERSION_NAME: String = "$versionLabel"
            }
            """.trimIndent()
        )
        val shortBuildId = buildIdProvider.get().trim().take(7).ifBlank { "dev" }
        val vlcVersion = vlcVersionProvider.get().trim().ifBlank { "3.0.21" }
        File(kDir, "com/euthopiar/desktop/DesktopBuildInfo.kt").apply { parentFile.mkdirs() }.writeText(
            """
            package com.euthopiar.desktop

            object DesktopBuildInfo {
                const val VERSION_NAME: String = "$versionLabel"
                const val BUILD_ID: String = "$shortBuildId"
                const val VLC_VERSION: String = "$vlcVersion"
                const val GITHUB_OWNER: String = "EncycloAcid"
                const val GITHUB_REPO: String = "EuthopiarTV-wIN"
            }
            """.trimIndent()
        )

        // Copy res/ and assets/ onto the classpath and build the R class.
        val types = sortedMapOf<String, MutableMap<String, String>>()
        resDir.listFiles()!!.filter { it.isDirectory }.sortedBy { it.name }.forEach { dir ->
            val type = dir.name.substringBefore('-')
            if (type == "values") return@forEach
            dir.listFiles()!!.sortedBy { it.name }.forEach { f ->
                val name = f.nameWithoutExtension
                val rel = "euthopiar-res/${dir.name}/${f.name}"
                f.copyTo(File(rDir, rel), overwrite = true)
                val entries = types.getOrPut(type) { sortedMapOf() }
                // Prefer the highest density bitmap for mipmaps, otherwise first wins.
                if (entries[name] == null || dir.name.contains("xxxhdpi") || dir.name.contains("nodpi")) entries[name] = rel
            }
        }
        assetsDir.walkTopDown().filter { it.isFile }.forEach { f ->
            f.copyTo(File(rDir, "euthopiar-assets/" + f.relativeTo(assetsDir).invariantSeparatorsPath), overwrite = true)
        }
        // strings.xml
        val strings = sortedMapOf<String, String>()
        val doc = javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File(resDir, "values/strings.xml"))
        val nodes = doc.getElementsByTagName("string")
        for (i in 0 until nodes.length) {
            val n = nodes.item(i)
            val key = n.attributes.getNamedItem("name").nodeValue
            strings[key] = n.textContent.replace("\\'", "'").replace("\\\"", "\"").replace("\\n", "\n")
        }

        var nextId = 0x7f000001
        val registry = StringBuilder()
        fun esc(s: String) = s.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$").replace("\n", "\\n")
        File(kDir, "com/euthopiar/R.kt").writeText(buildString {
            appendLine("package com.euthopiar\n")
            appendLine("@Suppress(\"ClassName\", \"unused\")")
            appendLine("object R {")
            types.forEach { (type, entries) ->
                appendLine("    object $type {")
                entries.forEach { (name, path) ->
                    val id = nextId++
                    appendLine("        const val $name: Int = $id")
                    registry.appendLine("        $id to \"$path\",")
                }
                appendLine("    }")
            }
            appendLine("    object string {")
            strings.keys.forEach { name ->
                val id = nextId++
                appendLine("        const val $name: Int = $id")
                registry.appendLine("        $id to \"string:${esc(strings[name]!!)}\",")
            }
            appendLine("    }")
            appendLine("}")
        })
        File(kDir, "com/euthopiar/desktop/compat/GeneratedResourceTable.kt").apply { parentFile.mkdirs() }.writeText(buildString {
            appendLine("package com.euthopiar.desktop.compat\n")
            appendLine("internal object GeneratedResourceTable {")
            appendLine("    val entries: Map<Int, String> = mapOf(")
            append(registry)
            appendLine("    )")
            appendLine("}")
        })
    }
}

tasks.named("compileKotlin") { dependsOn(generateEuthopiarSources) }
tasks.matching { it.name.startsWith("ksp") }.configureEach { dependsOn(generateEuthopiarSources) }
tasks.named("processResources") { dependsOn(generateEuthopiarSources) }

// ---------------------------------------------------------------------------------------------
// Windows packaging
// ---------------------------------------------------------------------------------------------

compose.desktop {
    application {
        mainClass = "com.euthopiar.desktop.MainKt"
        jvmArgs += listOf(
            "-Xmx2g", "-XX:+UseG1GC", "-XX:MaxGCPauseMillis=12",
            "-Dfile.encoding=UTF-8", "-Dsun.java2d.d3d=true",
            // WebKit request observation (android.webkit.WebViewClient.shouldInterceptRequest)
            "--add-exports=java.base/sun.net.www.protocol.http=ALL-UNNAMED",
            "--add-exports=java.base/sun.net.www.protocol.https=ALL-UNNAMED",
            "--add-opens=java.base/java.net=ALL-UNNAMED",
        )

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "Euthopiar"
            packageVersion = appVersionName
            description = "Euthopiar - movies, series and anime"
            vendor = "Euthopiar"
            copyright = "Euthopiar"
            modules(
                "java.sql", "java.naming", "java.net.http", "jdk.unsupported", "jdk.crypto.ec", "java.management",
                "jdk.jsobject", "jdk.xml.dom", "java.scripting", "jdk.httpserver", "jdk.management",
            )
            // libVLC is bundled next to the app when present (see .github/workflows/windows.yml).
            appResourcesRootDir.set(project.layout.projectDirectory.dir("appResources"))

            windows {
                menuGroup = "Euthopiar"
                shortcut = true
                dirChooser = true
                perUserInstall = true
                upgradeUuid = "6c1f6d43-5d7e-4f3b-9d1d-5c3c2f2b8a11"
                iconFile.set(project.layout.projectDirectory.file("icons/euthopiar.ico"))
            }
        }

        buildTypes.release.proguard {
            isEnabled.set(false)
        }
    }
}

sourceSets.main {
    java.srcDir("src/compat/java")
}

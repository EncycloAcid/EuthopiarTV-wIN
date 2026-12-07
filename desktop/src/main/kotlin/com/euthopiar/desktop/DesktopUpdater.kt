package com.euthopiar.desktop

import com.euthopiar.desktop.compat.DesktopPaths
import com.euthopiar.desktop.compat.DesktopPlatform
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.time.Instant
import java.util.zip.ZipInputStream

/**
 * Portable game-launcher-style self-updater for Windows builds of Euthopiar.
 *
 * Instead of running an MSI/EXE installer wizard on every update, the packaged app ships as a
 * portable folder (`Euthopiar/Euthopiar.exe`) with an `app/build-manifest.json`. When a new
 * build is published on GitHub Releases:
 *  - If only Euthopiar's app JAR (`desktop-*.jar`) and launcher config changed (the common case),
 *    we download only `euthopiar-core-patch.zip` (~10-15 MB).
 *  - If third-party dependencies, libVLC, or the bundled JVM runtime changed, we download
 *    `euthopiar-windows-portable.zip` and swap it in-place without touching `%LOCALAPPDATA%\Euthopiar`.
 *  - A detached PowerShell helper waits for `Euthopiar.exe` to exit, applies the verified staged
 *    files, cleans up the staging folder, and relaunches `Euthopiar.exe` automatically.
 */
object DesktopUpdater {

    const val MANIFEST_ASSET_NAME = "manifest.json"
    const val LOCAL_MANIFEST_REL_PATH = "app/build-manifest.json"
    const val CORE_PATCH_ASSET_NAME = "lumi-core-patch.zip"
    const val PORTABLE_ZIP_ASSET_NAME = "lumi-windows-portable.zip"
    const val PRIMARY_EXE_NAME = "Lumi.exe"
    const val LEGACY_EXE_NAME = "Euthopiar.exe"
    const val ROLLING_RELEASE_TAG = "desktop-latest"

    data class PatchArchiveInfo(
        val fileName: String,
        val sha256: String,
        val sizeBytes: Long
    )

    data class BuildManifest(
        val version: String,
        val buildId: String,
        val vlcVersion: String,
        val builtAt: String,
        val depsSignature: String,
        val runtimeSignature: String,
        val coreFiles: Map<String, String> = emptyMap(),
        val corePatch: PatchArchiveInfo? = null,
        val portableZip: PatchArchiveInfo? = null
    )

    enum class UpdatePackageMode(val cliValue: String) {
        /** Fast delta patch (~10-15 MB): only `app/desktop-*.jar`, `app/Euthopiar.cfg`, `app/build-manifest.json`. */
        CORE_PATCH("core"),
        /** Full portable replacement: `Euthopiar.exe`, `app/`, and `runtime/`. */
        FULL_PORTABLE("full")
    }

    data class UpdatePlan(
        val mode: UpdatePackageMode,
        val downloadUrl: String,
        val fileName: String,
        val expectedSha256: String?,
        val sizeBytes: Long,
        val reason: String,
        val remoteManifest: BuildManifest? = null
    )

    fun parseBuildManifest(rawJson: String): BuildManifest? {
        if (rawJson.isBlank()) return null
        return runCatching {
            val obj = JSONObject(rawJson)
            val version = obj.optString("version", "").trim()
            val buildId = obj.optString("buildId", "").trim()
            if (version.isBlank() && buildId.isBlank()) return null

            val coreFiles = linkedMapOf<String, String>()
            val coreObj = obj.optJSONObject("coreFiles")
            if (coreObj != null) {
                val keys = coreObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val sha = coreObj.optString(key, "").trim()
                    if (key.isNotBlank() && sha.isNotBlank()) {
                        coreFiles[key.replace('\\', '/')] = sha.lowercase()
                    }
                }
            }

            fun parseArchive(field: String): PatchArchiveInfo? {
                val a = obj.optJSONObject(field) ?: return null
                val name = a.optString("fileName", "").trim()
                val sha = a.optString("sha256", "").trim().lowercase()
                val size = a.optLong("sizeBytes", 0L)
                return if (name.isNotBlank() && sha.isNotBlank()) {
                    PatchArchiveInfo(fileName = name, sha256 = sha, sizeBytes = size)
                } else null
            }

            BuildManifest(
                version = version,
                buildId = buildId,
                vlcVersion = obj.optString("vlcVersion", "").trim(),
                builtAt = obj.optString("builtAt", "").trim(),
                depsSignature = obj.optString("depsSignature", "").trim().lowercase(),
                runtimeSignature = obj.optString("runtimeSignature", "").trim().lowercase(),
                coreFiles = coreFiles,
                corePatch = parseArchive("corePatch"),
                portableZip = parseArchive("portableZip")
            )
        }.getOrNull()
    }

    /**
     * Detects the portable `Lumi/` (or legacy `Euthopiar/`) installation directory when running
     * from a packaged executable. Returns `null` when running from Gradle (`:desktop:run`) or tests.
     */
    fun detectInstallRoot(
        processCommand: String? = runCatching { ProcessHandle.current().info().command().orElse(null) }.getOrNull()
    ): File? {
        if (processCommand.isNullOrBlank()) return null
        val exeFile = File(processCommand)
        val isSupportedExe = exeFile.name.equals(PRIMARY_EXE_NAME, ignoreCase = true) ||
            exeFile.name.equals(LEGACY_EXE_NAME, ignoreCase = true)
        if (!isSupportedExe) return null
        val installDir = exeFile.parentFile ?: return null
        val appDir = File(installDir, "app")
        return if (exeFile.isFile && appDir.isDirectory) installDir else null
    }

    internal fun findExecutable(installDir: File): File? {
        val primary = File(installDir, PRIMARY_EXE_NAME)
        if (primary.isFile) return primary
        val legacy = File(installDir, LEGACY_EXE_NAME)
        return if (legacy.isFile) legacy else null
    }

    fun readLocalManifest(installDir: File? = detectInstallRoot()): BuildManifest? {
        if (installDir == null) return null
        val manifestFile = File(installDir, LOCAL_MANIFEST_REL_PATH)
        if (!manifestFile.isFile) return null
        return runCatching { parseBuildManifest(manifestFile.readText(Charsets.UTF_8)) }.getOrNull()
    }

    /**
     * Compares semantic versions (ignoring leading `v` and `+build` metadata).
     * Returns `< 0` if `currentVersion < remoteVersion`, `0` if equal, `> 0` if `currentVersion > remoteVersion`.
     */
    fun compareSemver(currentVersion: String, remoteVersion: String): Int {
        val cleanCurrent = currentVersion.trim().removePrefix("v").removePrefix("V")
        val cleanRemote = remoteVersion.trim().removePrefix("v").removePrefix("V")

        val currentCore = cleanCurrent.substringBefore("+").substringBefore("-")
        val remoteCore = cleanRemote.substringBefore("+").substringBefore("-")

        val currentParts = currentCore.split(".").mapNotNull { it.toIntOrNull() }
        val remoteParts = remoteCore.split(".").mapNotNull { it.toIntOrNull() }

        val maxLen = maxOf(currentParts.size, remoteParts.size)
        for (i in 0 until maxLen) {
            val curr = currentParts.getOrElse(i) { 0 }
            val rem = remoteParts.getOrElse(i) { 0 }
            if (curr != rem) return curr.compareTo(rem)
        }

        val currentPre = cleanCurrent.substringBefore("+").substringAfter("-", "")
            .takeIf { it.isNotBlank() && !it.equals("stable", ignoreCase = true) }
        val remotePre = cleanRemote.substringBefore("+").substringAfter("-", "")
            .takeIf { it.isNotBlank() && !it.equals("stable", ignoreCase = true) }

        return when {
            currentPre == null && remotePre == null -> 0
            currentPre != null && remotePre == null -> -1 // prerelease < stable
            currentPre == null && remotePre != null -> 1  // stable > prerelease
            else -> currentPre!!.compareTo(remotePre!!, ignoreCase = true)
        }
    }

    /**
     * Determines whether a remote desktop build is newer than the currently running build,
     * supporting both semantic version bumps (`0.5.2 -> 0.5.3`) and rolling build ID updates
     * (`0.5.2-Alpha+78db2af -> 0.5.2-Alpha+9c4e21a`).
     */
    fun isDesktopUpdateNewer(
        localVersion: String,
        localBuildId: String,
        localBuiltAt: String?,
        remoteVersion: String,
        remoteBuildId: String?,
        remoteBuiltAt: String?
    ): Boolean {
        val semverCmp = compareSemver(localVersion, remoteVersion)
        if (semverCmp < 0) return true
        if (semverCmp > 0) return false

        val cleanLocalId = localBuildId.trim()
        val cleanRemoteId = remoteBuildId?.trim().orEmpty()
        if (cleanRemoteId.isBlank()) return false
        if (cleanLocalId.equals(cleanRemoteId, ignoreCase = true)) return false

        // When both timestamps are known, ensure we don't offer an older rolling build
        val localInstant = parseInstantOrNull(localBuiltAt)
        val remoteInstant = parseInstantOrNull(remoteBuiltAt)
        if (localInstant != null && remoteInstant != null) {
            return remoteInstant.isAfter(localInstant)
        }

        // Local build without a manifest timestamp (e.g. first upgrade to manifest builds)
        return cleanLocalId.isNotBlank() && !cleanLocalId.equals("dev", ignoreCase = true)
    }

    private fun parseInstantOrNull(iso: String?): Instant? {
        if (iso.isNullOrBlank()) return null
        return runCatching { Instant.parse(iso.trim()) }.getOrNull()
    }

    /**
     * Chooses between a fast core delta patch (~10-15 MB) and a full portable update (~180 MB)
     * by comparing local and remote `depsSignature`, `runtimeSignature`, and `vlcVersion`.
     */
    fun chooseUpdatePlan(
        localManifest: BuildManifest?,
        remoteManifest: BuildManifest?,
        corePatchUrl: String?,
        corePatchSize: Long,
        portableZipUrl: String?,
        portableZipSize: Long
    ): UpdatePlan? {
        val localCfgs = localManifest?.coreFiles?.keys?.filter { it.endsWith(".cfg", ignoreCase = true) }?.toSet()
        val remoteCfgs = remoteManifest?.coreFiles?.keys?.filter { it.endsWith(".cfg", ignoreCase = true) }?.toSet()
        val canUseCorePatch = localManifest != null &&
            remoteManifest != null &&
            !corePatchUrl.isNullOrBlank() &&
            localManifest.depsSignature.isNotBlank() &&
            localManifest.depsSignature == remoteManifest.depsSignature &&
            localManifest.runtimeSignature.isNotBlank() &&
            localManifest.runtimeSignature == remoteManifest.runtimeSignature &&
            localManifest.vlcVersion.isNotBlank() &&
            localManifest.vlcVersion == remoteManifest.vlcVersion &&
            localCfgs == remoteCfgs

        if (canUseCorePatch) {
            val patchInfo = remoteManifest!!.corePatch
            return UpdatePlan(
                mode = UpdatePackageMode.CORE_PATCH,
                downloadUrl = corePatchUrl!!,
                fileName = patchInfo?.fileName ?: CORE_PATCH_ASSET_NAME,
                expectedSha256 = patchInfo?.sha256,
                sizeBytes = patchInfo?.sizeBytes?.takeIf { it > 0L } ?: corePatchSize,
                reason = "Fast delta patch (app code only)",
                remoteManifest = remoteManifest
            )
        }

        if (!portableZipUrl.isNullOrBlank()) {
            val portableInfo = remoteManifest?.portableZip
            val reason = when {
                localManifest == null -> "Full portable update (initializing build manifest)"
                remoteManifest == null -> "Full portable update"
                localManifest.vlcVersion != remoteManifest.vlcVersion -> "Full update (libVLC updated to ${remoteManifest.vlcVersion})"
                localManifest.runtimeSignature != remoteManifest.runtimeSignature -> "Full update (runtime updated)"
                else -> "Full update (dependencies updated)"
            }
            return UpdatePlan(
                mode = UpdatePackageMode.FULL_PORTABLE,
                downloadUrl = portableZipUrl,
                fileName = portableInfo?.fileName ?: PORTABLE_ZIP_ASSET_NAME,
                expectedSha256 = portableInfo?.sha256,
                sizeBytes = portableInfo?.sizeBytes?.takeIf { it > 0L } ?: portableZipSize,
                reason = reason,
                remoteManifest = remoteManifest
            )
        }

        if (!corePatchUrl.isNullOrBlank()) {
            val patchInfo = remoteManifest?.corePatch
            return UpdatePlan(
                mode = UpdatePackageMode.CORE_PATCH,
                downloadUrl = corePatchUrl,
                fileName = patchInfo?.fileName ?: CORE_PATCH_ASSET_NAME,
                expectedSha256 = patchInfo?.sha256,
                sizeBytes = patchInfo?.sizeBytes?.takeIf { it > 0L } ?: corePatchSize,
                reason = "Fast delta patch",
                remoteManifest = remoteManifest
            )
        }

        return null
    }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun verifyFileSha256(file: File, expectedSha256: String?): Boolean {
        if (expectedSha256.isNullOrBlank()) return true
        if (!file.isFile) return false
        return computeSha256(file).equals(expectedSha256.trim(), ignoreCase = true)
    }

    /**
     * Extracts [zipFile] into a clean [destDir] with Zip Slip protection.
     * For full portable zips that wrap everything inside a single top-level `Euthopiar/` directory,
     * [unwrapSingleRootDir] strips that wrapper so [destDir] mirrors the install root directly.
     */
    fun extractZipSafely(zipFile: File, destDir: File, unwrapSingleRootDir: Boolean = false) {
        if (destDir.exists()) {
            destDir.deleteRecursively()
        }
        destDir.mkdirs()

        val canonicalDest = destDir.canonicalFile
        ZipInputStream(FileInputStream(zipFile).buffered()).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                val normalizedName = entry.name.replace('\\', '/').trimStart('/')
                if (normalizedName.isBlank()) {
                    zis.closeEntry()
                    continue
                }
                val outFile = File(canonicalDest, normalizedName).canonicalFile
                val destPrefix = canonicalDest.path + File.separator
                if (outFile.path != canonicalDest.path && !outFile.path.startsWith(destPrefix)) {
                    throw SecurityException("Blocked unsafe zip entry path: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { out ->
                        zis.copyTo(out)
                    }
                }
                zis.closeEntry()
            }
        }

        if (unwrapSingleRootDir) {
            val children = destDir.listFiles().orEmpty()
            if (children.size == 1 && children[0].isDirectory && File(children[0], "app").isDirectory) {
                val nestedRoot = children[0]
                nestedRoot.listFiles().orEmpty().forEach { child ->
                    val target = File(destDir, child.name)
                    if (!child.renameTo(target)) {
                        child.copyRecursively(target, overwrite = true)
                        child.deleteRecursively()
                    }
                }
                nestedRoot.deleteRecursively()
            }
        }
    }

    /**
     * Verifies all staged files listed in [BuildManifest.coreFiles] against their expected SHA-256 hashes.
     */
    fun verifyStagedCoreFiles(stagedDir: File, manifest: BuildManifest?): Boolean {
        if (manifest == null || manifest.coreFiles.isEmpty()) return true
        for ((relPath, expectedSha) in manifest.coreFiles) {
            val file = File(stagedDir, relPath)
            if (!file.isFile) return false
            if (!verifyFileSha256(file, expectedSha)) return false
        }
        return true
    }

    fun canWriteToDirectory(dir: File): Boolean {
        if (!dir.isDirectory) return false
        val probe = File(dir, ".euthopiar-update-write-test-${System.nanoTime()}.tmp")
        return runCatching {
            probe.writeText("ok")
            probe.delete()
            true
        }.getOrDefault(false)
    }

    /**
     * Generates the detached Windows PowerShell script that waits for the running app to exit,
     * swaps the staged files into the portable folder with retry handling, cleans up staging,
     * and relaunches `Euthopiar.exe`.
     */
    fun buildWindowsApplyScript(): String = """
        param(
            [Parameter(Mandatory=${'$'}true)][int]${'$'}AppPid,
            [Parameter(Mandatory=${'$'}true)][string]${'$'}InstallDir,
            [Parameter(Mandatory=${'$'}true)][string]${'$'}StagedDir,
            [Parameter(Mandatory=${'$'}true)][string]${'$'}ExePath,
            [Parameter(Mandatory=${'$'}true)][ValidateSet('core','full')][string]${'$'}Mode,
            [string]${'$'}DownloadZip = '',
            [string]${'$'}LogFile = ''
        )

        ${'$'}ErrorActionPreference = 'Stop'

        function Write-Log([string]${'$'}msg) {
            if (-not [string]::IsNullOrWhiteSpace(${'$'}LogFile)) {
                ${'$'}ts = (Get-Date).ToString('yyyy-MM-dd HH:mm:ss.fff')
                Add-Content -LiteralPath ${'$'}LogFile -Value "[${'$'}ts] ${'$'}msg" -ErrorAction SilentlyContinue
            }
        }

        function Copy-WithRetry([string]${'$'}Src, [string]${'$'}Dst) {
            ${'$'}parent = Split-Path -Parent ${'$'}Dst
            if (-not (Test-Path -LiteralPath ${'$'}parent)) {
                New-Item -ItemType Directory -Path ${'$'}parent -Force | Out-Null
            }
            for (${'$'}attempt = 1; ${'$'}attempt -le 12; ${'$'}attempt++) {
                try {
                    Copy-Item -LiteralPath ${'$'}Src -Destination ${'$'}Dst -Force
                    return
                } catch {
                    if (${'$'}attempt -eq 12) { throw }
                    Start-Sleep -Milliseconds 300
                }
            }
        }

        function Remove-WithRetry([string]${'$'}Path) {
            for (${'$'}attempt = 1; ${'$'}attempt -le 10; ${'$'}attempt++) {
                try {
                    if (Test-Path -LiteralPath ${'$'}Path) {
                        Remove-Item -LiteralPath ${'$'}Path -Force
                    }
                    return
                } catch {
                    if (${'$'}attempt -eq 10) { throw }
                    Start-Sleep -Milliseconds 300
                }
            }
        }

        Write-Log "Starting Lumi update (mode=${'$'}Mode, pid=${'$'}AppPid, install=${'$'}InstallDir)"

        try {
            # 1. Wait for app process to exit so JAR/DLL file handles are released
            for (${'$'}i = 0; ${'$'}i -lt 120; ${'$'}i++) {
                ${'$'}proc = Get-Process -Id ${'$'}AppPid -ErrorAction SilentlyContinue
                if (-not ${'$'}proc) { break }
                Start-Sleep -Milliseconds 250
            }
            Start-Sleep -Milliseconds 450

            # 2. Clean obsolete JARs before copying updated files
            ${'$'}installAppDir = Join-Path ${'$'}InstallDir 'app'
            if (${'$'}Mode -eq 'core') {
                if (Test-Path -LiteralPath ${'$'}installAppDir) {
                    Get-ChildItem -LiteralPath ${'$'}installAppDir -Filter 'desktop*.jar' -File -ErrorAction SilentlyContinue | ForEach-Object {
                        Write-Log "Removing previous app jar: ${'$'}(${'$'}_.Name)"
                        Remove-WithRetry ${'$'}_.FullName
                    }
                }
            } else {
                if (Test-Path -LiteralPath ${'$'}installAppDir) {
                    Get-ChildItem -LiteralPath ${'$'}installAppDir -Filter '*.jar' -File -ErrorAction SilentlyContinue | ForEach-Object {
                        Remove-WithRetry ${'$'}_.FullName
                    }
                }
            }

            # 3. Copy all staged files into the install directory preserving relative structure
            ${'$'}stagedRoot = (Resolve-Path -LiteralPath ${'$'}StagedDir).Path
            Get-ChildItem -LiteralPath ${'$'}stagedRoot -Recurse -File | ForEach-Object {
                ${'$'}rel = ${'$'}_.FullName.Substring(${'$'}stagedRoot.Length).TrimStart('\', '/')
                ${'$'}target = Join-Path ${'$'}InstallDir ${'$'}rel
                Copy-WithRetry ${'$'}_.FullName ${'$'}target
            }

            Write-Log "Patch applied successfully."

            # 4. Clean up temporary staging files and archive
            Remove-Item -LiteralPath ${'$'}StagedDir -Recurse -Force -ErrorAction SilentlyContinue
            if (-not [string]::IsNullOrWhiteSpace(${'$'}DownloadZip) -and (Test-Path -LiteralPath ${'$'}DownloadZip)) {
                Remove-Item -LiteralPath ${'$'}DownloadZip -Force -ErrorAction SilentlyContinue
            }
        } catch {
            Write-Log "ERROR applying update: ${'$'}(${'$'}_.Exception.Message)"
        } finally {
            ${'$'}preferredExe = Join-Path ${'$'}InstallDir 'Lumi.exe'
            ${'$'}launchExe = if (Test-Path -LiteralPath ${'$'}preferredExe) { ${'$'}preferredExe } else { ${'$'}ExePath }
            if (Test-Path -LiteralPath ${'$'}launchExe) {
                Write-Log "Relaunching ${'$'}launchExe"
                Start-Process -FilePath ${'$'}launchExe -WorkingDirectory ${'$'}InstallDir
            }
        }
    """.trimIndent()

    internal fun buildApplyProcessBuilder(
        scriptFile: File,
        pid: Long,
        installDir: File,
        stagedDir: File,
        exeFile: File,
        mode: UpdatePackageMode,
        downloadZip: File,
        logFile: File,
        needsElevation: Boolean,
        isWindows: Boolean = DesktopPaths.isWindows
    ): ProcessBuilder {
        val pb = if (!needsElevation) {
            ProcessBuilder(
                "powershell.exe",
                "-NoProfile",
                "-ExecutionPolicy", "Bypass",
                "-WindowStyle", "Hidden",
                "-File", scriptFile.absolutePath,
                "-AppPid", pid.toString(),
                "-InstallDir", installDir.absolutePath,
                "-StagedDir", stagedDir.absolutePath,
                "-ExePath", exeFile.absolutePath,
                "-Mode", mode.cliValue,
                "-DownloadZip", downloadZip.absolutePath,
                "-LogFile", logFile.absolutePath
            )
        } else {
            // Protected install directory (e.g. Program Files): request UAC elevation for the swap only.
            // Wrap paths in embedded double quotes so PowerShell 5.1 Start-Process preserves spaces.
            fun psQuotedArg(s: String): String {
                val inner = if (s.contains(' ') || s.contains('\t')) "\"$s\"" else s
                return "'" + inner.replace("'", "''") + "'"
            }
            val argList = listOf(
                "-NoProfile",
                "-ExecutionPolicy", "Bypass",
                "-WindowStyle", "Hidden",
                "-File", scriptFile.absolutePath,
                "-AppPid", pid.toString(),
                "-InstallDir", installDir.absolutePath,
                "-StagedDir", stagedDir.absolutePath,
                "-ExePath", exeFile.absolutePath,
                "-Mode", mode.cliValue,
                "-DownloadZip", downloadZip.absolutePath,
                "-LogFile", logFile.absolutePath
            ).joinToString(",") { psQuotedArg(it) }
            ProcessBuilder(
                "powershell.exe",
                "-NoProfile",
                "-ExecutionPolicy", "Bypass",
                "-WindowStyle", "Hidden",
                "-Command",
                "Start-Process -FilePath 'powershell.exe' -Verb RunAs -WindowStyle Hidden -ArgumentList @($argList)"
            )
        }

        // Redirect.DISCARD is WRITE-only and throws IllegalArgumentException on redirectInput!
        val nullInput = File(if (isWindows) "NUL" else "/dev/null")
        return pb.redirectInput(ProcessBuilder.Redirect.from(nullInput))
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
    }

    /**
     * Stages the PowerShell apply script, launches it detached from this JVM, releases the
     * single-instance lock, and cleanly exits the app so the patch applies and restarts.
     */
    fun launchApplyAndRestart(
        installDir: File,
        stagedDir: File,
        downloadZip: File,
        mode: UpdatePackageMode,
        updatesDir: File
    ) {
        require(DesktopPaths.isWindows) { "In-place self-update is only supported on Windows." }
        val exeFile = findExecutable(installDir)
            ?: throw IllegalArgumentException("Lumi.exe not found in ${installDir.absolutePath}")

        updatesDir.mkdirs()
        val scriptFile = File(updatesDir, "apply-update.ps1")
        val logFile = File(updatesDir, "last-update.log")
        scriptFile.writeText(buildWindowsApplyScript(), Charsets.UTF_8)

        val pid = ProcessHandle.current().pid()
        val needsElevation = !canWriteToDirectory(installDir) || !canWriteToDirectory(File(installDir, "app"))

        buildApplyProcessBuilder(
            scriptFile = scriptFile,
            pid = pid,
            installDir = installDir,
            stagedDir = stagedDir,
            exeFile = exeFile,
            mode = mode,
            downloadZip = downloadZip,
            logFile = logFile,
            needsElevation = needsElevation
        ).start()

        // Release the single-instance port immediately so the relaunched app starts cleanly.
        SingleInstance.release()
        DesktopPlatform.toast("Applying update and restarting...")
        DesktopPlatform.onRequestExit()

        // Failsafe: ensure JVM exits promptly even if a background non-daemon thread lingers.
        Thread {
            runCatching { Thread.sleep(2_500L) }
            Runtime.getRuntime().halt(0)
        }.apply {
            isDaemon = true
            name = "update-exit-failsafe"
        }.start()
    }
}

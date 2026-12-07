package com.euthopiar.desktop

import com.euthopiar.data.update.isRemoteVersionNewer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class DesktopUpdaterTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun sampleManifestJson(
        version: String = "0.5.2-Alpha",
        buildId: String = "9a1b2c3",
        vlcVersion: String = "3.0.21",
        builtAt: String = "2026-12-07T14:00:00Z",
        depsSig: String = "deps-sha-1",
        runtimeSig: String = "runtime-sha-1"
    ): String = """
        {
          "version": "$version",
          "buildId": "$buildId",
          "vlcVersion": "$vlcVersion",
          "builtAt": "$builtAt",
          "depsSignature": "$depsSig",
          "runtimeSignature": "$runtimeSig",
          "coreFiles": {
            "app/desktop-0.5.2.jar": "aaaa",
            "app/Lumi.cfg": "bbbb"
          },
          "corePatch": {
            "fileName": "lumi-core-patch.zip",
            "sha256": "cccc",
            "sizeBytes": 12582912
          },
          "portableZip": {
            "fileName": "lumi-windows-portable.zip",
            "sha256": "dddd",
            "sizeBytes": 195000000
          }
        }
    """.trimIndent()

    @Test
    fun parseBuildManifestParsesAllFields() {
        val manifest = DesktopUpdater.parseBuildManifest(sampleManifestJson())
        assertNotNull(manifest)
        manifest!!
        assertEquals("0.5.2-Alpha", manifest.version)
        assertEquals("9a1b2c3", manifest.buildId)
        assertEquals("3.0.21", manifest.vlcVersion)
        assertEquals("deps-sha-1", manifest.depsSignature)
        assertEquals("runtime-sha-1", manifest.runtimeSignature)
        assertEquals("aaaa", manifest.coreFiles["app/desktop-0.5.2.jar"])
        assertEquals("bbbb", manifest.coreFiles["app/Lumi.cfg"])
        assertEquals("lumi-core-patch.zip", manifest.corePatch?.fileName)
        assertEquals(12582912L, manifest.corePatch?.sizeBytes)
        assertEquals("lumi-windows-portable.zip", manifest.portableZip?.fileName)
    }

    @Test
    fun chooseUpdatePlanPicksFastCorePatchWhenRuntimeAndDepsMatch() {
        val local = DesktopUpdater.parseBuildManifest(sampleManifestJson(buildId = "78db2af"))!!
        val remote = DesktopUpdater.parseBuildManifest(sampleManifestJson(buildId = "9a1b2c3"))!!

        val plan = DesktopUpdater.chooseUpdatePlan(
            localManifest = local,
            remoteManifest = remote,
            corePatchUrl = "https://example.test/lumi-core-patch.zip",
            corePatchSize = 12_000_000L,
            portableZipUrl = "https://example.test/lumi-windows-portable.zip",
            portableZipSize = 195_000_000L
        )

        assertNotNull(plan)
        assertEquals(DesktopUpdater.UpdatePackageMode.CORE_PATCH, plan!!.mode)
        assertEquals("https://example.test/lumi-core-patch.zip", plan.downloadUrl)
        assertEquals("cccc", plan.expectedSha256)
        assertEquals(12582912L, plan.sizeBytes)
    }

    @Test
    fun chooseUpdatePlanFallsBackToFullPortableWhenDepsOrRuntimeChange() {
        val local = DesktopUpdater.parseBuildManifest(sampleManifestJson(buildId = "78db2af", depsSig = "old-deps"))!!
        val remote = DesktopUpdater.parseBuildManifest(sampleManifestJson(buildId = "9a1b2c3", depsSig = "new-deps"))!!

        val plan = DesktopUpdater.chooseUpdatePlan(
            localManifest = local,
            remoteManifest = remote,
            corePatchUrl = "https://example.test/lumi-core-patch.zip",
            corePatchSize = 12_000_000L,
            portableZipUrl = "https://example.test/lumi-windows-portable.zip",
            portableZipSize = 195_000_000L
        )

        assertNotNull(plan)
        assertEquals(DesktopUpdater.UpdatePackageMode.FULL_PORTABLE, plan!!.mode)
        assertEquals("https://example.test/lumi-windows-portable.zip", plan.downloadUrl)
        assertEquals("dddd", plan.expectedSha256)

        // Also falls back to full portable if local install has no build-manifest.json yet
        val noLocalPlan = DesktopUpdater.chooseUpdatePlan(
            localManifest = null,
            remoteManifest = remote,
            corePatchUrl = "https://example.test/lumi-core-patch.zip",
            corePatchSize = 12_000_000L,
            portableZipUrl = "https://example.test/lumi-windows-portable.zip",
            portableZipSize = 195_000_000L
        )
        assertEquals(DesktopUpdater.UpdatePackageMode.FULL_PORTABLE, noLocalPlan!!.mode)
    }

    @Test
    fun versionAndRollingBuildComparisonWorksCorrectly() {
        // Semver bump
        assertTrue(
            DesktopUpdater.isDesktopUpdateNewer(
                localVersion = "0.5.2-Alpha",
                localBuildId = "78db2af",
                localBuiltAt = "2026-12-07T10:00:00Z",
                remoteVersion = "0.5.3",
                remoteBuildId = "1111111",
                remoteBuiltAt = "2026-12-07T11:00:00Z"
            )
        )
        // Rolling build on same version with newer timestamp
        assertTrue(
            DesktopUpdater.isDesktopUpdateNewer(
                localVersion = "0.5.2-Alpha",
                localBuildId = "78db2af",
                localBuiltAt = "2026-12-07T10:00:00Z",
                remoteVersion = "0.5.2-Alpha",
                remoteBuildId = "9a1b2c3",
                remoteBuiltAt = "2026-12-07T14:00:00Z"
            )
        )
        // Same build ID is not newer
        assertFalse(
            DesktopUpdater.isDesktopUpdateNewer(
                localVersion = "0.5.2-Alpha",
                localBuildId = "9a1b2c3",
                localBuiltAt = "2026-12-07T14:00:00Z",
                remoteVersion = "0.5.2-Alpha",
                remoteBuildId = "9a1b2c3",
                remoteBuiltAt = "2026-12-07T15:00:00Z"
            )
        )
        // Older rolling build timestamp is not newer
        assertFalse(
            DesktopUpdater.isDesktopUpdateNewer(
                localVersion = "0.5.2-Alpha",
                localBuildId = "9a1b2c3",
                localBuiltAt = "2026-12-07T16:00:00Z",
                remoteVersion = "0.5.2-Alpha",
                remoteBuildId = "78db2af",
                remoteBuiltAt = "2026-12-07T10:00:00Z"
            )
        )

        // Top-level helper used by UpdateInfoDialog agrees with rolling build tags
        assertTrue(isRemoteVersionNewer("0.5.2-Alpha+78db2af", "v0.5.2-Alpha+9a1b2c3"))
        assertFalse(isRemoteVersionNewer("0.5.2-Alpha+9a1b2c3", "v0.5.2-Alpha+9a1b2c3"))
        assertTrue(isRemoteVersionNewer("0.5.2-Alpha", "v0.5.2"))
        assertTrue(isRemoteVersionNewer("0.5.2", "v0.5.3"))
        assertFalse(isRemoteVersionNewer("0.5.3", "v0.5.2"))
    }

    @Test
    fun sha256VerificationAndSafeZipExtractionWorkAndBlockZipSlip() {
        val zipFile = tempFolder.newFile("patch.zip")
        val jarContent = "fake-jar-bytes-v2".toByteArray()
        val cfgContent = "app.mainjar=desktop-0.5.2.jar\n".toByteArray()

        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            zos.putNextEntry(ZipEntry("app/desktop-0.5.2.jar"))
            zos.write(jarContent)
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("app/Lumi.cfg"))
            zos.write(cfgContent)
            zos.closeEntry()
        }

        val zipSha = DesktopUpdater.computeSha256(zipFile)
        assertTrue(DesktopUpdater.verifyFileSha256(zipFile, zipSha))
        assertFalse(DesktopUpdater.verifyFileSha256(zipFile, "0000deadbeef"))

        val staged = File(tempFolder.root, "staged")
        DesktopUpdater.extractZipSafely(zipFile, staged, unwrapSingleRootDir = false)
        val extractedJar = File(staged, "app/desktop-0.5.2.jar")
        val extractedCfg = File(staged, "app/Lumi.cfg")
        assertTrue(extractedJar.isFile)
        assertTrue(extractedCfg.isFile)

        val manifest = DesktopUpdater.BuildManifest(
            version = "0.5.2-Alpha",
            buildId = "abc1234",
            vlcVersion = "3.0.21",
            builtAt = "2026-12-07T14:00:00Z",
            depsSignature = "d",
            runtimeSignature = "r",
            coreFiles = mapOf(
                "app/desktop-0.5.2.jar" to DesktopUpdater.computeSha256(extractedJar),
                "app/Lumi.cfg" to DesktopUpdater.computeSha256(extractedCfg)
            )
        )
        assertTrue(DesktopUpdater.verifyStagedCoreFiles(staged, manifest))

        // Tamper one staged file -> verification must fail
        extractedJar.writeText("tampered")
        assertFalse(DesktopUpdater.verifyStagedCoreFiles(staged, manifest))

        // Portable zip unwrapping
        val portableZip = tempFolder.newFile("portable.zip")
        ZipOutputStream(FileOutputStream(portableZip)).use { zos ->
            zos.putNextEntry(ZipEntry("Lumi/Lumi.exe"))
            zos.write("exe".toByteArray())
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("Lumi/app/Lumi.cfg"))
            zos.write(cfgContent)
            zos.closeEntry()
        }
        val portableStaged = File(tempFolder.root, "staged-portable")
        DesktopUpdater.extractZipSafely(portableZip, portableStaged, unwrapSingleRootDir = true)
        assertTrue(File(portableStaged, "Lumi.exe").isFile)
        assertTrue(File(portableStaged, "app/Lumi.cfg").isFile)

        // Zip Slip attack must throw SecurityException
        val evilZip = tempFolder.newFile("evil.zip")
        ZipOutputStream(FileOutputStream(evilZip)).use { zos ->
            zos.putNextEntry(ZipEntry("../escaped.txt"))
            zos.write("bad".toByteArray())
            zos.closeEntry()
        }
        var blocked = false
        try {
            DesktopUpdater.extractZipSafely(evilZip, File(tempFolder.root, "staged-evil"))
        } catch (_: SecurityException) {
            blocked = true
        }
        assertTrue("Expected Zip Slip entry to be blocked", blocked)
    }

    @Test
    fun detectInstallRootRecognizesLumiAndLegacyPortableFolderAndIgnoresDevJvm() {
        val lumiRoot = tempFolder.newFolder("Lumi")
        val lumiExe = File(lumiRoot, "Lumi.exe").apply { writeText("stub") }
        File(lumiRoot, "app").mkdirs()

        val legacyRoot = tempFolder.newFolder("Euthopiar")
        val legacyExe = File(legacyRoot, "Euthopiar.exe").apply { writeText("stub") }
        File(legacyRoot, "app").mkdirs()

        assertEquals(lumiRoot, DesktopUpdater.detectInstallRoot(lumiExe.absolutePath))
        assertEquals(legacyRoot, DesktopUpdater.detectInstallRoot(legacyExe.absolutePath))
        assertEquals(lumiExe, DesktopUpdater.findExecutable(lumiRoot))
        assertEquals(legacyExe, DesktopUpdater.findExecutable(legacyRoot))
        assertNull(DesktopUpdater.detectInstallRoot("/usr/lib/jvm/java-17/bin/java"))
        assertNull(DesktopUpdater.detectInstallRoot(null))
    }

    @Test
    fun windowsApplyScriptIncludesWaitSwapCleanupAndRelaunch() {
        val script = DesktopUpdater.buildWindowsApplyScript()
        assertTrue(script.contains("Get-Process -Id \$AppPid"))
        assertTrue(script.contains("desktop*.jar"))
        assertTrue(script.contains("Copy-WithRetry"))
        assertTrue(script.contains("Lumi.exe"))
        assertTrue(script.contains("Start-Process -FilePath \$launchExe -WorkingDirectory \$InstallDir"))
    }

    @Test
    fun buildApplyProcessBuilderConfiguresValidRedirectsAndQuoting() {
        val dir = tempFolder.newFolder("Lumi App")
        val script = tempFolder.newFile("apply-update.ps1")
        val staged = tempFolder.newFolder("staged")
        val exe = File(dir, "Lumi.exe")
        val zip = tempFolder.newFile("patch.zip")
        val log = File(tempFolder.root, "last-update.log")

        // Must NOT throw IllegalArgumentException("Redirect invalid for reading: WRITE")
        val normalPb = DesktopUpdater.buildApplyProcessBuilder(
            scriptFile = script,
            pid = 1234L,
            installDir = dir,
            stagedDir = staged,
            exeFile = exe,
            mode = DesktopUpdater.UpdatePackageMode.CORE_PATCH,
            downloadZip = zip,
            logFile = log,
            needsElevation = false,
            isWindows = true
        )
        assertEquals(ProcessBuilder.Redirect.Type.READ, normalPb.redirectInput().type())
        assertEquals(ProcessBuilder.Redirect.DISCARD, normalPb.redirectOutput())
        assertEquals(ProcessBuilder.Redirect.DISCARD, normalPb.redirectError())

        val elevatedPb = DesktopUpdater.buildApplyProcessBuilder(
            scriptFile = script,
            pid = 1234L,
            installDir = dir,
            stagedDir = staged,
            exeFile = exe,
            mode = DesktopUpdater.UpdatePackageMode.FULL_PORTABLE,
            downloadZip = zip,
            logFile = log,
            needsElevation = true,
            isWindows = true
        )
        assertEquals(ProcessBuilder.Redirect.Type.READ, elevatedPb.redirectInput().type())
        assertTrue(elevatedPb.command().last().contains("-Verb RunAs"))
        assertTrue(elevatedPb.command().last().contains("\"${dir.absolutePath}\""))
    }
}

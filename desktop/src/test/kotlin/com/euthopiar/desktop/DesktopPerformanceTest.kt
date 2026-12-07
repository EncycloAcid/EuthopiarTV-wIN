package com.euthopiar.desktop

import androidx.compose.ui.res.loadBitmap
import coil3.PlatformContext
import coil3.size.Size
import com.euthopiar.EuthopiarApp
import com.euthopiar.R
import com.euthopiar.desktop.compat.DesktopPlatform
import com.euthopiar.desktop.compat.GeneratedResourceTable
import com.euthopiar.ui.navigation.NavChrome
import com.euthopiar.ui.util.TrimTransparentTransformation
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DesktopPerformanceTest {

    @Test
    fun desktopChromeDisablesLiveBlurAndUsesLauncherRail() {
        assertTrue(NavChrome.desktopChrome)
        assertTrue(NavChrome.useLauncherRail)
        assertFalse(NavChrome.useLiveBlur)
        assertEquals(
            com.euthopiar.ui.theme.LauncherStyle.PageBackground,
            com.euthopiar.ui.theme.GlassDefaults.resolveAmbientTvCanvasBase(isAmoled = false)
        )
    }

    @Test
    fun coilImageLoaderFactoryInitializesCaches() {
        val app = EuthopiarApp()
        DesktopPlatform.install(app)
        val loader = app.newImageLoader(PlatformContext.INSTANCE)
        assertNotNull(loader.memoryCache, "Expected memory cache on desktop ImageLoader")
        assertNotNull(loader.diskCache, "Expected disk cache on desktop ImageLoader")
        loader.shutdown()
    }

    @Test
    fun bitmapResourceLoadingIsCachedAcrossCalls() {
        val path = assertNotNull(GeneratedResourceTable.entries[R.drawable.ic_imdb_logo_badge])
        val first = loadBitmap(path)
        val second = loadBitmap(path)
        assertSame(first, second, "Expected loadBitmap to return cached ImageBitmap instance")
    }

    @Test
    fun trimTransparentTransformationCropsMarginsAccurately() = runBlocking {
        val src = Bitmap()
        src.allocPixels(ImageInfo.makeN32Premul(64, 48))
        Canvas(src).use { canvas ->
            val paint = Paint().apply { color = 0xFFFFFFFF.toInt() }
            canvas.drawRect(Rect.makeXYWH(10f, 8f, 20f, 12f), paint)
            paint.close()
        }
        src.setImmutable()

        val trimmed = TrimTransparentTransformation.Default.transform(src, Size.ORIGINAL)
        assertEquals(20, trimmed.width)
        assertEquals(12, trimmed.height)
        src.close()
        trimmed.close()
    }

    @Test
    fun sharedPreferencesApplyUpdatesMemoryImmediately() {
        val prefs = DesktopPlatform.application.getSharedPreferences("perf_test_prefs", 0)
        prefs.edit().putString("k", "v1").apply()
        assertEquals("v1", prefs.getString("k", null))
        prefs.edit().remove("k").apply()
        assertEquals(null, prefs.getString("k", null))
    }
}

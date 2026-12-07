package com.euthopiar.desktop

import org.junit.Assert.assertEquals
import org.junit.Test
import java.awt.Insets
import java.awt.Rectangle

class DesktopWindowChromeTest {

    @Test
    fun computeWorkAreaExcludesTaskbarInsets() {
        val screen = Rectangle(0, 0, 1920, 1080)
        val taskbarBottom = Insets(0, 0, 48, 0)
        assertEquals(
            Rectangle(0, 0, 1920, 1032),
            DesktopWindowChrome.computeWorkArea(screen, taskbarBottom)
        )

        val secondaryScreen = Rectangle(1920, 0, 2560, 1440)
        val taskbarLeft = Insets(0, 64, 0, 0)
        assertEquals(
            Rectangle(1984, 0, 2496, 1440),
            DesktopWindowChrome.computeWorkArea(secondaryScreen, taskbarLeft)
        )
    }

    @Test
    fun computeResizedBoundsHandlesAllEdgesAndClampsMinimumSize() {
        val start = Rectangle(100, 100, 1200, 800)

        // SE expand
        assertEquals(
            Rectangle(100, 100, 1300, 850),
            DesktopWindowChrome.computeResizedBounds(start, dx = 100, dy = 50, edge = DesktopWindowChrome.ResizeEdge.SE)
        )

        // NW shrink past minimum clamps cleanly without moving the SE anchor
        val clampedNw = DesktopWindowChrome.computeResizedBounds(
            start,
            dx = 500,
            dy = 500,
            edge = DesktopWindowChrome.ResizeEdge.NW
        )
        assertEquals(DesktopWindowChrome.MIN_WINDOW_WIDTH, clampedNw.width)
        assertEquals(DesktopWindowChrome.MIN_WINDOW_HEIGHT, clampedNw.height)
        assertEquals(start.x + start.width, clampedNw.x + clampedNw.width)
        assertEquals(start.y + start.height, clampedNw.y + clampedNw.height)

        // West expand leftwards
        assertEquals(
            Rectangle(50, 100, 1250, 800),
            DesktopWindowChrome.computeResizedBounds(start, dx = -50, dy = 0, edge = DesktopWindowChrome.ResizeEdge.W)
        )

        // North expand upwards
        assertEquals(
            Rectangle(100, 60, 1200, 840),
            DesktopWindowChrome.computeResizedBounds(start, dx = 0, dy = -40, edge = DesktopWindowChrome.ResizeEdge.N)
        )
    }
}

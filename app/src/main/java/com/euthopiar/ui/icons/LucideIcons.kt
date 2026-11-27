package com.euthopiar.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Lucide Design System Iconography for Euthopiar.
 * Standard 2.0px stroke width with round line caps & joins.
 * Perfectly sized and optically centered on a 24x24 grid.
 * Filled action icons (Play, Pause, FastForward, BookmarkFilled) have solid interior fill
 * so tinting (e.g. Color.Black, Color.White) fills completely solid.
 */
object LucideIcons {

    private fun strokedIcon(name: String, vararg paths: String, strokeWidth: Float = 2.0f): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        for (p in paths) {
            builder.addPath(
                pathData = addPathNodes(p),
                stroke = SolidColor(Color.White),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
        return builder.build()
    }

    private fun filledIcon(name: String, vararg paths: String): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        for (p in paths) {
            builder.addPath(
                pathData = addPathNodes(p),
                fill = SolidColor(Color.White)
            )
        }
        return builder.build()
    }

    private fun compositeIcon(
        name: String,
        strokedPaths: List<String> = emptyList(),
        filledPaths: List<String> = emptyList(),
        strokeWidth: Float = 2.0f
    ): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        for (p in strokedPaths) {
            builder.addPath(
                pathData = addPathNodes(p),
                stroke = SolidColor(Color.White),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
        for (p in filledPaths) {
            builder.addPath(
                pathData = addPathNodes(p),
                fill = SolidColor(Color.White)
            )
        }
        return builder.build()
    }

    /**
     * Solid filled Play arrow with rounded corners, sized optically (10x12) to match
     * standard play buttons perfectly without oversized bloating.
     */
    val Play: ImageVector by lazy {
        filledIcon(
            "Play",
            "M 8.5 7.2 a 1.4 1.4 0 0 1 2.1 -1.2 l 7.4 4.3 a 1.4 1.4 0 0 1 0 2.4 l -7.4 4.3 a 1.4 1.4 0 0 1 -2.1 -1.2 z"
        )
    }

    val PlayFilled: ImageVector by lazy { Play }

    /**
     * Solid filled Pause bars (two vertical rounded pills) matching Play's optical height.
     */
    val Pause: ImageVector by lazy {
        filledIcon(
            "Pause",
            "M 8.0 6.0 a 1.5 1.5 0 0 1 1.5 1.5 v 9.0 a 1.5 1.5 0 0 1 -3.0 0 v -9.0 a 1.5 1.5 0 0 1 1.5 -1.5 z",
            "M 16.0 6.0 a 1.5 1.5 0 0 1 1.5 1.5 v 9.0 a 1.5 1.5 0 0 1 -3.0 0 v -9.0 a 1.5 1.5 0 0 1 1.5 -1.5 z"
        )
    }

    /**
     * Solid filled FastForward (two rounded triangles).
     */
    val FastForward: ImageVector by lazy {
        filledIcon(
            "FastForward",
            "M 5.5 7.8 a 1.2 1.2 0 0 1 1.8 -1.0 l 5.2 3.8 a 1.2 1.2 0 0 1 0 2.0 l -5.2 3.8 a 1.2 1.2 0 0 1 -1.8 -1.0 z",
            "M 12.5 7.8 a 1.2 1.2 0 0 1 1.8 -1.0 l 5.2 3.8 a 1.2 1.2 0 0 1 0 2.0 l -5.2 3.8 a 1.2 1.2 0 0 1 -1.8 -1.0 z"
        )
    }

    val VolumeUp: ImageVector by lazy {
        strokedIcon(
            "VolumeUp",
            "M 11 5.5 a 0.8 0.8 0 0 0 -1.3 -0.6 l -3.2 2.6 H 4.5 a 1 1 0 0 0 -1 1 v 7 a 1 1 0 0 0 1 1 h 2.0 l 3.2 2.6 a 0.8 0.8 0 0 0 1.3 -0.6 z",
            "M 14.5 9.5 a 3.5 3.5 0 0 1 0 5",
            "M 17.5 6.5 a 7.5 7.5 0 0 1 0 11"
        )
    }

    val VolumeDown: ImageVector by lazy {
        strokedIcon(
            "VolumeDown",
            "M 11 5.5 a 0.8 0.8 0 0 0 -1.3 -0.6 l -3.2 2.6 H 4.5 a 1 1 0 0 0 -1 1 v 7 a 1 1 0 0 0 1 1 h 2.0 l 3.2 2.6 a 0.8 0.8 0 0 0 1.3 -0.6 z",
            "M 14.5 9.5 a 3.5 3.5 0 0 1 0 5"
        )
    }

    val VolumeMute: ImageVector by lazy {
        strokedIcon(
            "VolumeMute",
            "M 11 5.5 a 0.8 0.8 0 0 0 -1.3 -0.6 l -3.2 2.6 H 4.5 a 1 1 0 0 0 -1 1 v 7 a 1 1 0 0 0 1 1 h 2.0 l 3.2 2.6 a 0.8 0.8 0 0 0 1.3 -0.6 z",
            "m 15 9.5 l 4.5 4.5",
            "m 19.5 9.5 l -4.5 4.5"
        )
    }

    val Fullscreen: ImageVector by lazy {
        strokedIcon(
            "Fullscreen",
            "M 8 4 H 5 a 1 1 0 0 0 -1 1 v 3",
            "M 16 4 h 3 a 1 1 0 0 1 1 1 v 3",
            "M 4 16 v 3 a 1 1 0 0 0 1 1 h 3",
            "M 20 16 v 3 a 1 1 0 0 1 -1 1 h -3"
        )
    }

    val FullscreenExit: ImageVector by lazy {
        strokedIcon(
            "FullscreenExit",
            "M 4 8 h 3 a 1 1 0 0 0 1 -1 V 4",
            "M 20 8 h -3 a 1 1 0 0 1 -1 -1 V 4",
            "M 4 16 h 3 a 1 1 0 0 1 1 1 v 3",
            "M 20 16 h -3 a 1 1 0 0 0 -1 1 v 3"
        )
    }

    val Bookmark: ImageVector by lazy {
        strokedIcon(
            "Bookmark",
            "M 7 4 a 2 2 0 0 1 2 -2 h 6 a 2 2 0 0 1 2 2 v 16.5 a 0.8 0.8 0 0 1 -1.2 0.7 L 12 18.5 l -3.8 2.7 A 0.8 0.8 0 0 1 7 20.5 z"
        )
    }

    val BookmarkFilled: ImageVector by lazy {
        filledIcon(
            "BookmarkFilled",
            "M 7 4 a 2 2 0 0 1 2 -2 h 6 a 2 2 0 0 1 2 2 v 16.5 a 0.8 0.8 0 0 1 -1.2 0.7 L 12 18.5 l -3.8 2.7 A 0.8 0.8 0 0 1 7 20.5 z"
        )
    }

    val BookmarkAdd: ImageVector by lazy {
        strokedIcon(
            "BookmarkAdd",
            "M 7 4 a 2 2 0 0 1 2 -2 h 6 a 2 2 0 0 1 2 2 v 16.5 a 0.8 0.8 0 0 1 -1.2 0.7 L 12 18.5 l -3.8 2.7 A 0.8 0.8 0 0 1 7 20.5 z",
            "M 12 7 v 4",
            "M 10 9 h 4"
        )
    }

    val Cast: ImageVector by lazy {
        compositeIcon(
            name = "Cast",
            strokedPaths = listOf(
                "M3,8V6.5A2.5,2.5 0 0 1 5.5,4H18.5A2.5,2.5 0 0 1 21,6.5V17.5A2.5,2.5 0 0 1 18.5,20H14",
                "M3.5,15.5A4.5,4.5 0 0 1 8,20M3.5,11.5A8.5,8.5 0 0 1 12,20"
            ),
            filledPaths = listOf(
                "M2.5,19.7a1.3,1.3 0 1,0 2.6,0a1.3,1.3 0 1,0 -2.6,0z"
            )
        )
    }

    val CastConnected: ImageVector by lazy { Cast }

    val Lock: ImageVector by lazy {
        compositeIcon(
            name = "Lock",
            strokedPaths = listOf("M8,10.5V7.5A4,4 0 0 1 16,7.5V10.5"),
            filledPaths = listOf(
                "M7.5,10.5H16.5a3,3 0 0 1 3,3V18.5a3,3 0 0 1 -3,3H7.5a3,3 0 0 1 -3,-3V13.5a3,3 0 0 1 3,-3zM10.5,15a1.5,1.5 0 1,0 3,0a1.5,1.5 0 1,0 -3,0zM12,16.6H12a0.8,0.8 0 0 1 0.8,0.8V18.4a0.8,0.8 0 0 1 -0.8,0.8H12a0.8,0.8 0 0 1 -0.8,-0.8V17.4a0.8,0.8 0 0 1 0.8,-0.8z"
            )
        )
    }

    val Unlock: ImageVector by lazy {
        compositeIcon(
            name = "Unlock",
            strokedPaths = listOf("M8,10.5V6.5A4,4 0 0 1 16,6.5V7.5"),
            filledPaths = listOf(
                "M7.5,10.5H16.5a3,3 0 0 1 3,3V18.5a3,3 0 0 1 -3,3H7.5a3,3 0 0 1 -3,-3V13.5a3,3 0 0 1 3,-3zM10.5,15a1.5,1.5 0 1,0 3,0a1.5,1.5 0 1,0 -3,0zM12,16.6H12a0.8,0.8 0 0 1 0.8,0.8V18.4a0.8,0.8 0 0 1 -0.8,0.8H12a0.8,0.8 0 0 1 -0.8,-0.8V17.4a0.8,0.8 0 0 1 0.8,-0.8z"
            )
        )
    }

    val Pip: ImageVector by lazy {
        compositeIcon(
            name = "Pip",
            strokedPaths = listOf("M6,4.5H18a3.5,3.5 0 0 1 3.5,3.5V16a3.5,3.5 0 0 1 -3.5,3.5H6a3.5,3.5 0 0 1 -3.5,-3.5V8a3.5,3.5 0 0 1 3.5,-3.5z"),
            filledPaths = listOf("M13.5,11.5H18a1.5,1.5 0 0 1 1.5,1.5V15.5a1.5,1.5 0 0 1 -1.5,1.5H13.5a1.5,1.5 0 0 1 -1.5,-1.5V13a1.5,1.5 0 0 1 1.5,-1.5z")
        )
    }

    val Speed: ImageVector by lazy {
        compositeIcon(
            name = "Speed",
            strokedPaths = listOf(
                "M5.64,19.36A9,9 0 1 1 18.36,19.36",
                "M12,6.3V7.7M4.6,13H6M18,13H19.4M6.8,7.8L7.8,8.8",
                "M12,13L16.4,8.8"
            ),
            filledPaths = listOf(
                "M10.2,13a1.8,1.8 0 1,0 3.6,0a1.8,1.8 0 1,0 -3.6,0z"
            )
        )
    }

    val Tune: ImageVector by lazy {
        strokedIcon(
            "Tune",
            "M3,6H7M11,6H21M3,12H13M17,12H21M3,18H8M12,18H21",
            "M9,4A2,2 0,1 1,9 8A2,2 0,1 1,9 4ZM15,10A2,2 0,1 1,15 14A2,2 0,1 1,15 10ZM10,16A2,2 0,1 1,10 20A2,2 0,1 1,10 16Z"
        )
    }

    val AspectRatio: ImageVector by lazy {
        strokedIcon(
            "AspectRatio",
            "M6,5H18a3.5,3.5 0 0 1 3.5,3.5V15.5a3.5,3.5 0 0 1 -3.5,3.5H6a3.5,3.5 0 0 1 -3.5,-3.5V8.5a3.5,3.5 0 0 1 3.5,-3.5z",
            "M7,10.5V8H9.5M17,13.5V16H14.5"
        )
    }

    val Episodes: ImageVector by lazy {
        compositeIcon(
            name = "Episodes",
            strokedPaths = listOf(
                "M5.5,9H18.5a2.5,2.5 0 0 1 2.5,2.5V18.5a2.5,2.5 0 0 1 -2.5,2.5H5.5a2.5,2.5 0 0 1 -2.5,-2.5V11.5a2.5,2.5 0 0 1 2.5,-2.5z",
                "M3,9L2.5,5L20.5,2.6L21,9",
                "M7.5,9L10,4.1M13,9L15.5,3.4"
            ),
            filledPaths = listOf(
                "M10,12.5L15,15L10,17.5Z"
            )
        )
    }

    val NightMode: ImageVector by lazy {
        strokedIcon(
            "NightMode",
            "M14.5,4.05A8.5,8.5 0,1 0,14.5 19.95A8.5,8.5 0,0 1,14.5 4.05Z",
            "M13,12C14.3,9.25 15.7,9.25 17,12C18.3,14.75 19.7,14.75 21,12"
        )
    }

    val External: ImageVector by lazy {
        strokedIcon(
            "External",
            "M18,13.5V18A2.5,2.5 0 0 1 15.5,20.5H6A2.5,2.5 0 0 1 3.5,18V8.5A2.5,2.5 0 0 1 6,6H10.5",
            "M14,3.5H20.5V10M20.5,3.5L11,13"
        )
    }

    val OpenInNew: ImageVector by lazy { External }

    val Search: ImageVector by lazy {
        strokedIcon(
            "Search",
            "M 19 11 A 8 8 0 1 1 3 11 A 8 8 0 1 1 19 11 Z",
            "M 21 21 L 16.65 16.65"
        )
    }

    val Close: ImageVector by lazy {
        strokedIcon(
            "Close",
            "M 18 6 L 6 18",
            "M 6 6 L 18 18"
        )
    }

    val Clear: ImageVector by lazy { Close }

    val Paste: ImageVector by lazy {
        strokedIcon(
            "Paste",
            "M 9 2 H 15 A 1 1 0 0 1 16 3 V 5 A 1 1 0 0 1 15 6 H 9 A 1 1 0 0 1 8 5 V 3 A 1 1 0 0 1 9 2 Z",
            "M 16 4 H 18 A 2 2 0 0 1 20 6 V 7.344",
            "M 8 4 H 6 A 2 2 0 0 0 4 6 V 20 A 2 2 0 0 0 6 22 H 18 A 2 2 0 0 0 19.793 20.887",
            "M 11 14 H 21",
            "M 17 18 L 21 14 L 17 10"
        )
    }

    val ContentCopy: ImageVector by lazy {
        strokedIcon(
            "ContentCopy",
            "M 10 8 H 20 A 2 2 0 0 1 22 10 V 20 A 2 2 0 0 1 20 22 H 10 A 2 2 0 0 1 8 20 V 10 A 2 2 0 0 1 10 8 Z",
            "M 4 16 C 2.9 16 2 15.1 2 14 V 4 C 2 2.9 2.9 2 4 2 H 14 C 15.1 2 16 2.9 16 4"
        )
    }

    val ArrowBack: ImageVector by lazy {
        strokedIcon(
            "ArrowBack",
            "M 12 19 L 5 12 L 12 5",
            "M 19 12 H 5"
        )
    }

    val ArrowForward: ImageVector by lazy {
        strokedIcon(
            "ArrowForward",
            "M 5 12 H 19",
            "M 12 5 L 19 12 L 12 19"
        )
    }

    val ChevronLeft: ImageVector by lazy {
        strokedIcon("ChevronLeft", "M 15 18 L 9 12 L 15 6")
    }

    val ChevronRight: ImageVector by lazy {
        strokedIcon("ChevronRight", "M 9 18 L 15 12 L 9 6")
    }

    val ChevronDown: ImageVector by lazy {
        strokedIcon("ChevronDown", "M 6 9 L 12 15 L 18 9")
    }

    val ChevronUp: ImageVector by lazy {
        strokedIcon("ChevronUp", "M 18 15 L 12 9 L 6 15")
    }

    val Check: ImageVector by lazy {
        strokedIcon("Check", "M 20 6 L 9 17 L 4 12")
    }

    val CheckCircle: ImageVector by lazy {
        strokedIcon(
            "CheckCircle",
            "M 22 12 A 10 10 0 1 1 2 12 A 10 10 0 1 1 22 12 Z",
            "M 9 12 L 11 14 L 15 10"
        )
    }

    val Download: ImageVector by lazy {
        strokedIcon(
            "Download",
            "M 21 15 V 19 A 2 2 0 0 1 19 21 H 5 A 2 2 0 0 1 3 19 V 15",
            "M 7 10 L 12 15 L 17 10",
            "M 12 15 V 3"
        )
    }

    val DownloadDone: ImageVector by lazy {
        strokedIcon(
            "DownloadDone",
            "M 21 15 V 19 A 2 2 0 0 1 19 21 H 5 A 2 2 0 0 1 3 19 V 15",
            "M 8 10 L 11 13 L 16.5 6.5"
        )
    }

    val Schedule: ImageVector by lazy {
        strokedIcon(
            "Schedule",
            "M 22 12 A 10 10 0 1 1 2 12 A 10 10 0 1 1 22 12 Z",
            "M 12 6 V 12 L 16 14"
        )
    }

    val Wifi: ImageVector by lazy {
        strokedIcon(
            "Wifi",
            "M 12 20 H 12.01",
            "M 8.5 16.429 A 5 5 0 0 1 15.5 16.429",
            "M 5 12.859 A 10 10 0 0 1 19 12.859",
            "M 2 8.82 A 15 15 0 0 1 22 8.82"
        )
    }

    val WifiOff: ImageVector by lazy {
        strokedIcon(
            "WifiOff",
            "M 12 20 H 12.01",
            "M 8.5 16.429 A 5 5 0 0 1 15.5 16.429",
            "M 5 12.859 A 10 10 0 0 1 9.3 10.37",
            "M 14.5 10.32 A 10 10 0 0 1 19 12.859",
            "M 2 8.82 A 15 15 0 0 1 5.4 6.53",
            "M 10.2 5.11 A 15 15 0 0 1 22 8.82",
            "M 2 2 L 22 22"
        )
    }

    val ErrorOutline: ImageVector by lazy {
        strokedIcon(
            "ErrorOutline",
            "M 22 12 A 10 10 0 1 1 2 12 A 10 10 0 1 1 22 12 Z",
            "M 12 8 V 12",
            "M 12 16 H 12.01"
        )
    }

    val Info: ImageVector by lazy {
        strokedIcon(
            "Info",
            "M 22 12 A 10 10 0 1 1 2 12 A 10 10 0 1 1 22 12 Z",
            "M 12 16 V 12",
            "M 12 8 H 12.01"
        )
    }

    val Movie: ImageVector by lazy {
        strokedIcon(
            "Movie",
            "M 4 2 H 20 A 2 2 0 0 1 22 4 V 20 A 2 2 0 0 1 20 22 H 4 A 2 2 0 0 1 2 20 V 4 A 2 2 0 0 1 4 2 Z",
            "M 7 2 V 22",
            "M 17 2 V 22",
            "M 2 12 H 22",
            "M 2 7 H 7",
            "M 2 17 H 7",
            "M 17 17 H 22",
            "M 17 7 H 22"
        )
    }

    val Share: ImageVector by lazy {
        strokedIcon(
            "Share",
            "M 21 5 A 3 3 0 1 1 15 5 A 3 3 0 1 1 21 5 Z",
            "M 9 12 A 3 3 0 1 1 3 12 A 3 3 0 1 1 9 12 Z",
            "M 21 19 A 3 3 0 1 1 15 19 A 3 3 0 1 1 21 19 Z",
            "M 8.59 13.51 L 15.42 17.49",
            "M 15.41 6.51 L 8.59 10.49"
        )
    }

    val Upgrade: ImageVector by lazy {
        strokedIcon(
            "Upgrade",
            "M 22 12 A 10 10 0 1 1 2 12 A 10 10 0 1 1 22 12 Z",
            "M 16 12 L 12 8 L 8 12",
            "M 12 16 V 8"
        )
    }

    val Refresh: ImageVector by lazy {
        strokedIcon(
            "Refresh",
            "M 21 12 A 9 9 0 1 1 18.364 5.636 L 21 8",
            "M 21 3 V 8 H 16"
        )
    }

    val Add: ImageVector by lazy {
        strokedIcon(
            "Add",
            "M 5 12 H 19",
            "M 12 5 V 19"
        )
    }

    val Remove: ImageVector by lazy {
        strokedIcon("Remove", "M 5 12 H 19")
    }

    val Delete: ImageVector by lazy {
        strokedIcon(
            "Delete",
            "M 3 6 H 21",
            "M 19 6 V 20 C 19 21 18 22 17 22 H 7 C 6 22 5 21 5 20 V 6",
            "M 8 6 V 4 C 8 3 9 2 10 2 H 14 C 15 2 16 3 16 4 V 6",
            "M 10 11 V 17",
            "M 14 11 V 17"
        )
    }

    val Edit: ImageVector by lazy {
        strokedIcon(
            "Edit",
            "M 21.174 6.812 A 2.82 2.82 0 0 0 17.188 2.826 L 3.842 16.174 A 2 2 0 0 0 3.34 17.026 L 2.02 21.352 A 0.5 0.5 0 0 0 2.648 21.98 L 6.974 20.66 A 2 2 0 0 0 7.826 20.158 Z",
            "M 15 5 L 19 9"
        )
    }

    val Settings: ImageVector by lazy {
        strokedIcon(
            "Settings",
            "M 9.671 4.136 a 2.34 2.34 0 0 1 4.659 0 a 2.34 2.34 0 0 0 3.319 1.915 a 2.34 2.34 0 0 1 2.33 4.033 a 2.34 2.34 0 0 0 0 3.831 a 2.34 2.34 0 0 1 -2.33 4.033 a 2.34 2.34 0 0 0 -3.319 1.915 a 2.34 2.34 0 0 1 -4.659 0 a 2.34 2.34 0 0 0 -3.32 -1.915 a 2.34 2.34 0 0 1 -2.33 -4.033 a 2.34 2.34 0 0 0 0 -3.831 A 2.34 2.34 0 0 1 6.35 6.051 a 2.34 2.34 0 0 0 3.321 -1.915 Z",
            "M 15 12 A 3 3 0 1 1 9 12 A 3 3 0 1 1 15 12 Z"
        )
    }

    val Extension: ImageVector by lazy {
        strokedIcon(
            "Extension",
            "M 4 8.5 A 1.5 1.5 0 0 1 5.5 7 H 9.92 A 2.4 2.4 0 1 1 14.08 7 H 16.5 A 1.5 1.5 0 0 1 18 8.5 V 11.42 A 2.4 2.4 0 1 1 18 15.58 V 18.5 A 1.5 1.5 0 0 1 16.5 20 H 14.2 A 2.2 2.2 0 0 0 9.8 20 H 5.5 A 1.5 1.5 0 0 1 4 18.5 V 15.7 A 2.2 2.2 0 0 0 4 11.3 Z"
        )
    }

    val Subtitles: ImageVector by lazy {
        strokedIcon(
            "Subtitles",
            "M 4 4 H 20 A 2 2 0 0 1 22 6 V 18 A 2 2 0 0 1 20 20 H 4 A 2 2 0 0 1 2 18 V 6 A 2 2 0 0 1 4 4 Z",
            "M 7 15 H 11",
            "M 15 15 H 17",
            "M 7 11 H 9",
            "M 13 11 H 17"
        )
    }

    val History: ImageVector by lazy {
        strokedIcon(
            "History",
            "M 3 12 A 9 9 0 1 0 5.636 5.636 L 3 8",
            "M 3 3 V 8 H 8",
            "M 12 7 V 12 L 16 14"
        )
    }

    val Star: ImageVector by lazy {
        strokedIcon(
            "Star",
            "M 12 2 L 15.09 8.26 L 22 9.27 L 17 14.14 L 18.18 21.02 L 12 17.77 L 5.82 21.02 L 7 14.14 L 2 9.27 L 8.91 8.26 Z"
        )
    }

    val FavoriteBorder: ImageVector by lazy {
        strokedIcon(
            "FavoriteBorder",
            "M 19 14 C 20.49 12.54 22 10.79 22 8.5 A 5.5 5.5 0 0 0 16.5 3 C 14.74 3 13.5 3.5 12 5 C 10.5 3.5 9.26 3 7.5 3 A 5.5 5.5 0 0 0 2 8.5 C 2 10.8 3.5 12.55 5 14 L 12 21 Z"
        )
    }

    val Favorite: ImageVector by lazy {
        filledIcon(
            "Favorite",
            "M 19 14 C 20.49 12.54 22 10.79 22 8.5 A 5.5 5.5 0 0 0 16.5 3 C 14.74 3 13.5 3.5 12 5 C 10.5 3.5 9.26 3 7.5 3 A 5.5 5.5 0 0 0 2 8.5 C 2 10.8 3.5 12.55 5 14 L 12 21 Z"
        )
    }

    val ThumbUp: ImageVector by lazy {
        strokedIcon(
            "ThumbUp",
            "M 7 10 V 22",
            "M 15 5.88 L 14 10 H 19.83 A 2 2 0 0 1 21.75 12.56 L 19.42 20.56 A 2 2 0 0 1 17.5 22 H 4 A 2 2 0 0 1 2 20 V 12 A 2 2 0 0 1 4 10 H 6.76 A 2 2 0 0 0 8.55 8.89 L 12 2 A 3.13 3.13 0 0 1 15 5.88 Z"
        )
    }

    val ThumbDown: ImageVector by lazy {
        strokedIcon(
            "ThumbDown",
            "M 17 14 V 2",
            "M 9 18.12 L 10 14 H 4.17 A 2 2 0 0 1 2.25 11.44 L 4.58 3.44 A 2 2 0 0 1 6.5 2 H 20 A 2 2 0 0 1 22 4 V 12 A 2 2 0 0 1 20 14 H 17.24 A 2 2 0 0 0 15.45 15.11 L 12 22 A 3.13 3.13 0 0 1 9 18.12 Z"
        )
    }

    val SkipNext: ImageVector by lazy {
        strokedIcon(
            "SkipNext",
            "M 5 4 L 15 12 L 5 20 Z",
            "M 19 5 V 19"
        )
    }

    val SkipPrevious: ImageVector by lazy {
        strokedIcon(
            "SkipPrevious",
            "M 19 20 L 9 12 L 19 4 Z",
            "M 5 19 V 5"
        )
    }

    val Replay10: ImageVector by lazy {
        strokedIcon(
            "Replay10",
            "M 3 12 A 9 9 0 1 0 5.636 5.636 L 3 8",
            "M 3 3 V 8 H 8",
            "M 8.3 11.4 L 9.5 10.5 V 15.5",
            "M 14.3 10.5 A 1.6 1.6 0 0 1 15.9 12.1 V 13.9 A 1.6 1.6 0 0 1 14.3 15.5 A 1.6 1.6 0 0 1 12.7 13.9 V 12.1 A 1.6 1.6 0 0 1 14.3 10.5 Z"
        )
    }

    val Forward10: ImageVector by lazy {
        strokedIcon(
            "Forward10",
            "M 21 12 A 9 9 0 1 1 18.364 5.636 L 21 8",
            "M 21 3 V 8 H 16",
            "M 8.3 11.4 L 9.5 10.5 V 15.5",
            "M 14.3 10.5 A 1.6 1.6 0 0 1 15.9 12.1 V 13.9 A 1.6 1.6 0 0 1 14.3 15.5 A 1.6 1.6 0 0 1 12.7 13.9 V 12.1 A 1.6 1.6 0 0 1 14.3 10.5 Z"
        )
    }

    val Sort: ImageVector by lazy {
        strokedIcon(
            "Sort",
            "M 21 16 L 17 20 L 13 16",
            "M 17 20 V 4",
            "M 3 8 L 7 4 L 11 8",
            "M 7 4 V 20"
        )
    }

    val Visibility: ImageVector by lazy {
        strokedIcon(
            "Visibility",
            "M 2.062 12.348 a 1 1 0 0 1 0 -0.696 a 10.75 10.75 0 0 1 19.876 0 a 1 1 0 0 1 0 0.696 a 10.75 10.75 0 0 1 -19.876 0 Z",
            "M 15 12 A 3 3 0 1 1 9 12 A 3 3 0 1 1 15 12 Z"
        )
    }

    val VisibilityOff: ImageVector by lazy {
        strokedIcon(
            "VisibilityOff",
            "M 10.733 5.076 a 10.744 10.744 0 0 1 11.205 6.575 a 1 1 0 0 1 0 0.696 a 10.747 10.747 0 0 1 -1.444 2.49",
            "M 14.084 14.158 a 3 3 0 0 1 -4.242 -4.242",
            "M 17.479 17.499 a 10.75 10.75 0 0 1 -15.417 -5.151 a 1 1 0 0 1 0 -0.696 a 10.75 10.75 0 0 1 4.446 -5.143",
            "M 2 2 L 22 22"
        )
    }

    val PlaylistAdd: ImageVector by lazy {
        strokedIcon(
            "PlaylistAdd",
            "M 11 12 H 3",
            "M 16 6 H 3",
            "M 16 18 H 3",
            "M 18 9 V 15",
            "M 21 12 H 15"
        )
    }

    val QrCode: ImageVector by lazy {
        strokedIcon(
            "QrCode",
            "M 4 3 H 7 A 1 1 0 0 1 8 4 V 7 A 1 1 0 0 1 7 8 H 4 A 1 1 0 0 1 3 7 V 4 A 1 1 0 0 1 4 3 Z",
            "M 17 3 H 20 A 1 1 0 0 1 21 4 V 7 A 1 1 0 0 1 20 8 H 17 A 1 1 0 0 1 16 7 V 4 A 1 1 0 0 1 17 3 Z",
            "M 4 16 H 7 A 1 1 0 0 1 8 17 V 20 A 1 1 0 0 1 7 21 H 4 A 1 1 0 0 1 3 20 V 17 A 1 1 0 0 1 4 16 Z",
            "M 21 16 H 18 A 2 2 0 0 0 16 18 V 21",
            "M 21 21 H 21.01",
            "M 12 7 V 10 A 2 2 0 0 1 10 12 H 7",
            "M 3 12 H 3.01",
            "M 12 3 H 12.01",
            "M 12 16 H 12.01",
            "M 16 12 H 17",
            "M 21 12 H 21.01",
            "M 12 21 V 20"
        )
    }

    val Phone: ImageVector by lazy {
        strokedIcon(
            "Phone",
            "M 7 2 H 17 A 2 2 0 0 1 19 4 V 20 A 2 2 0 0 1 17 22 H 7 A 2 2 0 0 1 5 20 V 4 A 2 2 0 0 1 7 2 Z",
            "M 12 18 H 12.01"
        )
    }
}

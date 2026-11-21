package com.euthopiar.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.euthopiar.data.update.ApkDownloadState
import com.euthopiar.data.update.AppUpdateManager
import com.euthopiar.data.update.ReleaseInfo
import com.euthopiar.data.update.isRemoteVersionNewer
import com.euthopiar.ui.navigation.LocalNavbarVisible
import com.euthopiar.ui.settings.components.SettingsTokens
import com.euthopiar.ui.settings.components.settingsPressable
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.ApplyDialogWindowBlur
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.theme.rememberWindowDimensions
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/**
 * Parsed node representation of a release changelog entry.
 */
sealed interface ChangelogNode {
    data class Header(val title: String) : ChangelogNode
    data class FeatureBullet(val title: String?, val description: String) : ChangelogNode
    data class Paragraph(val text: String) : ChangelogNode
}

/**
 * Parsed changelog containing extracted release photos (1-2 images) and structured text nodes.
 */
data class ParsedChangelog(
    val photos: List<String>,
    val nodes: List<ChangelogNode>
)

/**
 * Intelligently parses raw GitHub release markdown:
 * 1. Extracts photos (markdown images, HTML img tags, standalone image URLs).
 * 2. Structures headers (## Top Features, ## What's New).
 * 3. Highlights bullet headlines (**Title:** Description) in bold with clean spacing.
 */
fun parseReleaseChangelog(rawText: String): ParsedChangelog {
    if (rawText.isBlank()) {
        return ParsedChangelog(
            photos = emptyList(),
            nodes = listOf(
                ChangelogNode.FeatureBullet(
                    title = "Bug Fixes & Improvements",
                    description = "General stability enhancements, playback optimization and performance updates."
                )
            )
        )
    }

    val imgMdRegex = Regex("""!\[.*?\]\((https?://[^\s\)]+)\)""")
    val imgHtmlRegex = Regex("""<img[^>]*src=["'](https?://[^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
    val standaloneImgRegex = Regex("""^https?://[^\s]+\.(?:png|jpg|jpeg|webp|gif)(?:\?[^\s]*)?$""", RegexOption.IGNORE_CASE)

    val extractedPhotos = mutableListOf<String>()

    imgMdRegex.findAll(rawText).forEach { m ->
        extractedPhotos.add(m.groupValues[1])
    }
    imgHtmlRegex.findAll(rawText).forEach { m ->
        extractedPhotos.add(m.groupValues[1])
    }

    var cleanText = rawText
    cleanText = imgMdRegex.replace(cleanText, "")
    cleanText = imgHtmlRegex.replace(cleanText, "")

    val nodes = mutableListOf<ChangelogNode>()
    val lines = cleanText.lines()

    for (line in lines) {
        val trimmed = line.trim()
        if (trimmed.isBlank()) continue

        // Check if standalone image line
        if (standaloneImgRegex.matches(trimmed)) {
            extractedPhotos.add(trimmed)
            continue
        }

        // Section header (## Top Features, ### What's New)
        if (trimmed.startsWith("#")) {
            val headerText = trimmed.trimStart('#').trim().removePrefix("**").removeSuffix("**").trim()
            if (headerText.isNotBlank()) {
                nodes.add(ChangelogNode.Header(headerText))
            }
            continue
        }

        // Bullet item
        var content = trimmed
        var isBullet = false
        val bulletPrefixes = listOf("* ", "- ", "• ", "+ ")
        for (prefix in bulletPrefixes) {
            if (content.startsWith(prefix)) {
                content = content.removePrefix(prefix).trim()
                isBullet = true
                break
            }
        }

        // Pattern 1: **Title:** Description
        val boldMatch = Regex("""^\*\*(.*?)\*\*(.*)$""").find(content)
        if (boldMatch != null) {
            val title = boldMatch.groupValues[1].trim().removeSuffix(":").trim()
            val desc = boldMatch.groupValues[2].trim().removePrefix(":").removePrefix("-").trim()
            nodes.add(ChangelogNode.FeatureBullet(title.ifBlank { null }, desc.ifBlank { content }))
            continue
        }

        // Pattern 2: Title: Description
        val colonIdx = content.indexOf(':')
        if (colonIdx in 2..45) {
            val potentialTitle = content.substring(0, colonIdx).trim().removePrefix("**").removeSuffix("**").trim()
            val potentialDesc = content.substring(colonIdx + 1).trim()
            if (!potentialTitle.startsWith("http", ignoreCase = true) && potentialDesc.isNotBlank()) {
                nodes.add(ChangelogNode.FeatureBullet(potentialTitle, potentialDesc))
                continue
            }
        }

        // Pattern 3: Title - Description
        val dashIdx = content.indexOf(" - ")
        if (dashIdx in 2..45) {
            val potentialTitle = content.substring(0, dashIdx).trim().removePrefix("**").removeSuffix("**").trim()
            val potentialDesc = content.substring(dashIdx + 3).trim()
            if (potentialDesc.isNotBlank()) {
                nodes.add(ChangelogNode.FeatureBullet(potentialTitle, potentialDesc))
                continue
            }
        }

        // Fallback: bullet or paragraph
        if (isBullet) {
            nodes.add(ChangelogNode.FeatureBullet(null, content))
        } else {
            nodes.add(ChangelogNode.Paragraph(content))
        }
    }

    if (nodes.isEmpty()) {
        nodes.add(
            ChangelogNode.FeatureBullet(
                title = "Bug Fixes & Improvements",
                description = "General stability enhancements, playback optimization and performance updates."
            )
        )
    }

    return ParsedChangelog(
        photos = extractedPhotos.distinct().take(2),
        nodes = nodes
    )
}

/**
 * Release Media Showcase for 1 or 2 photos:
 * - 1 Photo: Premium 16:9 hero preview card with frosted glass hairline border.
 * - 2 Photos: Emil Kowalski swipeable pager with fluid animated pill dot indicators.
 */
@Composable
private fun ReleasePhotoShowcase(
    photos: List<String>,
    modifier: Modifier = Modifier,
    pagerState: androidx.compose.foundation.pager.PagerState = rememberPagerState(pageCount = { photos.size.coerceAtLeast(1) }),
    isTv: Boolean = false
) {
    if (photos.isEmpty()) return

    if (photos.size == 1) {
        // Single Hero Image Card
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(if (isTv) 156.dp else 180.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(SettingsTokens.HairlineWidth, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
        ) {
            AppAsyncImage(
                model = photos.first(),
                contentDescription = "Release Preview",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    } else {
        // 2-Photo Horizontal Pager Carousel
        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isTv) 152.dp else 175.dp)
            ) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(SettingsTokens.HairlineWidth, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                ) {
                    AppAsyncImage(
                        model = photos[page],
                        contentDescription = "Release Preview ${page + 1}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Animated dot indicator pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                photos.indices.forEach { index ->
                    val isSelected = pagerState.currentPage == index
                    val dotWidth by animateDpAsState(
                        targetValue = if (isSelected) 18.dp else 5.dp,
                        animationSpec = spring(dampingRatio = 0.76f, stiffness = 650f),
                        label = "dotWidth"
                    )
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(if (isSelected) Color.White else Color.White.copy(alpha = 0.28f))
                    )
                }
            }
        }
    }
}

/**
 * Modern Software Update Popup Dialog.
 *
 * Designed in deep accordance with the 3 core principles:
 * - Taste: Luxury frosted glassmorphism card, subtle hairline border, no nested inner boxes, clean typography.
 * - Emil Kowalski: Fluid scrollable changelog with pinned bottom action dock over an upward gradient fade,
 *   organic spring physics on entry/exit, tactile press responses.
 * - Impeccable: Bold feature lead-ins, distinct section hierarchy, seamless 1-2 photo showcase, and high legibility.
 */
@Composable
fun UpdateInfoDialog(
    release: ReleaseInfo,
    currentVersion: String,
    downloadState: ApkDownloadState,
    onDismiss: () -> Unit,
    onDownloadAndInstall: (ReleaseInfo) -> Unit,
    onTriggerInstall: (File, String) -> Unit,
    onSkipVersion: (String) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val context = LocalContext.current
    val updateManager = remember(context) { AppUpdateManager.getInstance(context) }
    val scrollState = rememberScrollState()
    val isNewerUpdate = remember(currentVersion, release.tagName) {
        isRemoteVersionNewer(currentVersion, release.tagName)
    }

    val formattedSize = remember(release.apkSizeBytes) {
        if (release.apkSizeBytes > 0L) {
            String.format(Locale.US, "%.1f MB", release.apkSizeBytes / (1024.0 * 1024.0))
        } else null
    }

    // Parsed changelog structure with photos and formatted bullet nodes
    val parsedChangelog = remember(release.changelog) {
        parseReleaseChangelog(release.changelog)
    }

    val coroutineScope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    val isAmoled = LocalAmoledMode.current
    val isTv = rememberWindowDimensions().isTV
    val navbarVisible = LocalNavbarVisible.current
    val primaryFocusRequester = remember { FocusRequester() }
    var isDismissArmed by remember { mutableStateOf(false) }
    var sawBackOrEscapeDown by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        navbarVisible.value = false
        onDispose {
            navbarVisible.value = true
        }
    }

    val dialogProgress = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch {
            withFrameNanos { }
            withFrameNanos { }
            if (isTv) {
                runCatching { primaryFocusRequester.requestFocus() }
            }
        }
        launch {
            delay(180L)
            isDismissArmed = true
        }
        if (reduceMotion) {
            dialogProgress.snapTo(1f)
        } else {
            dialogProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 550f)
            )
        }
    }

    val dismissWithAnim: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                if (reduceMotion) {
                    onDismiss()
                } else {
                    dialogProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 180)
                    )
                    onDismiss()
                }
            }
        }
    }

    val cardShape = RoundedCornerShape(28.dp)
    val heroMoodColor = rememberHeroMoodGlassColor(label = "updateDialogMood")
    val cardFill = GlassDefaults.resolveHeroMoodSurfacePalette(
        moodColor = heroMoodColor,
        isAmoled = isAmoled
    ).solidSurfaceColor

    val isDownloading = downloadState is ApkDownloadState.Downloading
    val isReadyToInstall = downloadState is ApkDownloadState.ReadyToInstall

    Dialog(
        onDismissRequest = { if (isDismissArmed) dismissWithAnim() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        ApplyDialogWindowBlur(enabled = hazeState == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        BackHandler(enabled = isDismissArmed) { dismissWithAnim() }
        CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .drawBehind {
                    val animValue = if (reduceMotion) 1f else dialogProgress.value
                    val scrimAlpha = (0.65f * animValue).coerceIn(0f, 0.65f)
                    drawRect(Color.Black.copy(alpha = scrimAlpha))
                }
                .onPreviewKeyEvent { event ->
                    if (event.key == Key.Back || event.key == Key.Escape) {
                        if (event.type == KeyEventType.KeyDown) {
                            sawBackOrEscapeDown = true
                        } else if (event.type == KeyEventType.KeyUp) {
                            if (sawBackOrEscapeDown || isDismissArmed) {
                                sawBackOrEscapeDown = false
                                dismissWithAnim()
                            }
                        }
                        true
                    } else {
                        false
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = dismissWithAnim
                ),
            contentAlignment = Alignment.Center
        ) {
            // Modal Dialog Card
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val animValue = if (reduceMotion) 1f else dialogProgress.value
                        val cardScale = if (reduceMotion) 1f else 0.94f + 0.06f * animValue
                        val cardTranslationY = if (reduceMotion) 0f else (1f - animValue) * 30f
                        val cardAlpha = if (reduceMotion) 1f else animValue.coerceIn(0f, 1f)
                        scaleX = cardScale
                        scaleY = cardScale
                        translationY = cardTranslationY
                        alpha = cardAlpha
                    }
                    .then(
                        if (isTv) {
                            Modifier
                                .widthIn(max = 760.dp)
                                .fillMaxWidth(0.88f)
                                .heightIn(min = 340.dp, max = 456.dp)
                        } else {
                            Modifier
                                .widthIn(max = 400.dp)
                                .fillMaxWidth()
                                .fillMaxHeight(0.80f)
                        }
                    )
                    .padding(horizontal = 20.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* prevent modal dismiss on card click */ }
                    )
                    .heroMoodGlassSurface(
                        shape = cardShape,
                        moodColor = heroMoodColor,
                        isAmoled = isAmoled,
                        hazeState = hazeState,
                        blurRadius = 24.dp,
                        borderWidth = 0.75.dp,
                        topLightAlpha = 0.11f,
                        catchlightAlpha = 0.36f,
                        useWindowBlurTranslucentFill = hazeState == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    )
            ) {
                if (isTv) {
                    TvUpdateInfoDialogContent(
                        release = release,
                        currentVersion = currentVersion,
                        isNewerUpdate = isNewerUpdate,
                        formattedSize = formattedSize,
                        parsedChangelog = parsedChangelog,
                        downloadState = downloadState,
                        reduceMotion = reduceMotion,
                        primaryFocusRequester = primaryFocusRequester,
                        onDownloadAndInstall = onDownloadAndInstall,
                        onTriggerInstall = onTriggerInstall,
                        onSkipVersion = onSkipVersion,
                        onDismiss = dismissWithAnim
                    )
                } else {
                    // Main Content Area: Header + Scrollable Changelog (Mobile Touch)
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Header Block
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Software Update",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            lineHeight = 24.sp,
                            color = SettingsTokens.TextWhite96
                        ),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    val subtitleText = buildString {
                        if (isNewerUpdate) {
                            append("Euthopiar ${release.versionName} is available to download.")
                        } else {
                            append("Euthopiar ${release.tagName}")
                        }
                        if (formattedSize != null) {
                            append(" · $formattedSize")
                        }
                    }

                    Text(
                        text = subtitleText,
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = if (isTv) 14.sp else 13.sp,
                            lineHeight = if (isTv) 19.sp else 17.sp,
                            color = Color.White.copy(alpha = 0.68f)
                        ),
                        textAlign = TextAlign.Center
                    )
                }

                // Subtle Hairline Divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SettingsTokens.HairlineWidth)
                        .background(Color.White.copy(alpha = 0.10f))
                )

                // Scrollable Changelog Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    // Release Photos Showcase (1 or 2 images)
                    if (parsedChangelog.photos.isNotEmpty()) {
                        ReleasePhotoShowcase(
                            photos = parsedChangelog.photos,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }

                    // Structured Changelog Items
                    parsedChangelog.nodes.forEach { node ->
                        when (node) {
                            is ChangelogNode.Header -> {
                                Text(
                                    text = node.title,
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.5.sp,
                                        lineHeight = 21.sp,
                                        color = SettingsTokens.TextWhite96
                                    ),
                                    modifier = Modifier.padding(top = 16.dp, bottom = 6.dp)
                                )
                            }
                            is ChangelogNode.FeatureBullet -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "•",
                                        style = TextStyle(
                                            fontFamily = AppFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            color = Color.White.copy(alpha = 0.65f)
                                        ),
                                        modifier = Modifier.padding(end = 8.dp, top = 1.dp)
                                    )
                                    val annotated = buildAnnotatedString {
                                        if (!node.title.isNullOrBlank()) {
                                            withStyle(
                                                SpanStyle(
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SettingsTokens.TextWhite96
                                                )
                                            ) {
                                                append(node.title)
                                                append(": ")
                                            }
                                        }
                                        withStyle(
                                            SpanStyle(
                                                fontWeight = FontWeight.Normal,
                                                color = SettingsTokens.TextWhite72
                                            )
                                        ) {
                                            append(node.description)
                                        }
                                    }
                                    Text(
                                        text = annotated,
                                        style = TextStyle(
                                            fontFamily = AppFontFamily,
                                            fontSize = if (isTv) 14.5.sp else 13.5.sp,
                                            lineHeight = if (isTv) 21.sp else 19.sp
                                        )
                                    )
                                }
                            }
                            is ChangelogNode.Paragraph -> {
                                Text(
                                    text = node.text,
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = if (isTv) 14.5.sp else 13.5.sp,
                                        lineHeight = if (isTv) 21.sp else 19.sp,
                                        color = SettingsTokens.TextWhite72
                                    ),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Bottom padding spacer so content scrolls completely clear of the floating pinned action dock
                    Spacer(modifier = Modifier.height(115.dp))
                }
            }

            // Pinned Bottom Action Dock over Upward Gradient Mask
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                cardFill.copy(alpha = 0.75f),
                                cardFill.copy(alpha = 0.98f),
                                cardFill
                            )
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Download Progress View (when Downloading)
                    if (downloadState is ApkDownloadState.Downloading) {
                        val percent = (downloadState.progressFraction * 100).toInt()
                        val curMb = downloadState.downloadedBytes / (1024.0 * 1024.0)
                        val totMb = downloadState.totalBytes / (1024.0 * 1024.0)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Downloading APK: $percent%",
                                style = TextStyle(
                                    fontFamily = AppFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    fontFeatureSettings = "tnum",
                                    color = SettingsTokens.TextWhite82
                                )
                            )
                            if (downloadState.totalBytes > 0L) {
                                Text(
                                    text = String.format(Locale.US, "%.1f / %.1f MB", curMb, totMb),
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 13.sp,
                                        fontFeatureSettings = "tnum",
                                        color = Color.White.copy(alpha = 0.68f)
                                    )
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { downloadState.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.14f)
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Download Error Notice (when Error)
                    if (downloadState is ApkDownloadState.Error) {
                        Text(
                            text = "Download issue: ${downloadState.message}",
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = Color(0xFFFFB4AB)
                            ),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    // Primary Action Button: 48dp Solid White Pill (Mobile Touch)
                    Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(if (isDownloading) Color.White.copy(alpha = 0.50f) else Color.White)
                                .settingsPressable(
                                    enabled = !isDownloading,
                                    onClick = {
                                        if (isReadyToInstall) {
                                            onTriggerInstall((downloadState as ApkDownloadState.ReadyToInstall).apkFile, release.htmlUrl)
                                        } else {
                                            onDownloadAndInstall(release)
                                        }
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (isDownloading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = SettingsTokens.TextDark,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Downloading Update...",
                                        style = TextStyle(
                                            fontFamily = AppFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.5.sp,
                                            color = SettingsTokens.TextDark
                                        )
                                    )
                                } else {
                                    val primaryText = when {
                                        isReadyToInstall -> "Install Update"
                                        release.apkDownloadUrl != null && isNewerUpdate -> "Download Now"
                                        release.apkDownloadUrl != null -> "Download APK"
                                        else -> "View on GitHub"
                                    }
                                    Text(
                                        text = primaryText,
                                        style = TextStyle(
                                            fontFamily = AppFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.5.sp,
                                            color = SettingsTokens.TextDark
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Secondary Quiet Text Button: Remind Me Later
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .settingsPressable(onClick = dismissWithAnim)
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isNewerUpdate) "Remind Me Later" else "Close",
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.5.sp,
                                        color = SettingsTokens.TextWhite72
                                    )
                                )
                            }

                            if (isNewerUpdate) {
                                Text(
                                    text = "·",
                                    style = TextStyle(color = SettingsTokens.TextWhite42, fontSize = 13.sp),
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .settingsPressable(
                                            onClick = {
                                                onSkipVersion(release.versionName)
                                                dismissWithAnim()
                                            }
                                        )
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Skip Version",
                                        style = TextStyle(
                                            fontFamily = AppFontFamily,
                                            fontWeight = FontWeight.Normal,
                                            fontSize = 12.5.sp,
                                            color = SettingsTokens.TextWhite45
                                        )
                                    )
                                }
                            }
                        }
                }
            }
            }
        }
        }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvUpdateInfoDialogContent(
    release: ReleaseInfo,
    currentVersion: String,
    isNewerUpdate: Boolean,
    formattedSize: String?,
    parsedChangelog: ParsedChangelog,
    downloadState: ApkDownloadState,
    reduceMotion: Boolean,
    primaryFocusRequester: FocusRequester,
    onDownloadAndInstall: (ReleaseInfo) -> Unit,
    onTriggerInstall: (File, String) -> Unit,
    onSkipVersion: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isDownloading = downloadState is ApkDownloadState.Downloading
    val isReadyToInstall = downloadState is ApkDownloadState.ReadyToInstall
    val laterFocusRequester = remember { FocusRequester() }
    val skipFocusRequester = remember { FocusRequester() }
    val changelogFocusRequester = remember { FocusRequester() }
    val returnFocusRequester = primaryFocusRequester

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Left Action Pane: TV-native upgrade badge, version comparison, progress, & D-pad actions
        Column(
            modifier = Modifier
                .weight(0.42f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Upgrade,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Software Update",
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                lineHeight = 23.sp,
                                color = SettingsTokens.TextWhite96,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            )
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        val metaText = buildString {
                            if (currentVersion.isNotBlank() && isNewerUpdate) {
                                append("v$currentVersion → v${release.versionName}")
                            } else {
                                append(release.tagName.ifBlank { "v${release.versionName}" })
                            }
                            if (formattedSize != null) {
                                append(" · $formattedSize")
                            }
                        }
                        Text(
                            text = metaText,
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                fontFeatureSettings = "tnum",
                                color = Color.White.copy(alpha = 0.72f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            )
                        )
                    }
                }

                if (downloadState is ApkDownloadState.Downloading) {
                    val percent = (downloadState.progressFraction * 100).toInt()
                    val curMb = downloadState.downloadedBytes / (1024.0 * 1024.0)
                    val totMb = downloadState.totalBytes / (1024.0 * 1024.0)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Downloading · $percent%",
                                style = TextStyle(
                                    fontFamily = AppFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    fontFeatureSettings = "tnum",
                                    color = Color.White
                                )
                            )
                            if (downloadState.totalBytes > 0L) {
                                Text(
                                    text = String.format(Locale.US, "%.1f / %.1f MB", curMb, totMb),
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontSize = 12.sp,
                                        fontFeatureSettings = "tnum",
                                        color = Color.White.copy(alpha = 0.68f)
                                    )
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { downloadState.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.14f)
                        )
                    }
                }

                if (downloadState is ApkDownloadState.Error) {
                    Text(
                        text = "Download issue: ${downloadState.message}",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = Color(0xFFFFB4AB)
                        )
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                var primaryFocused by remember { mutableStateOf(false) }
                val primaryColors = rememberTvGlassFocusColors(
                    isFocused = primaryFocused,
                    isPrimary = true,
                    primaryUnfocusedContainer = Color.White.copy(alpha = 0.22f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .then(if (!isDownloading) Modifier.focusRequester(primaryFocusRequester) else Modifier)
                        .focusProperties {
                            left = FocusRequester.Cancel
                            up = FocusRequester.Cancel
                            down = laterFocusRequester
                            right = changelogFocusRequester
                        }
                        .tvClickable(
                            shape = CircleShape,
                            enabled = !isDownloading,
                            focusedScale = 1.04f,
                            pressScale = 0.965f,
                            focusedBorderWidth = 0.dp,
                            focusedElevation = 0.dp,
                            onFocusChange = { primaryFocused = it },
                            onClick = {
                                if (isReadyToInstall) {
                                    onTriggerInstall((downloadState as ApkDownloadState.ReadyToInstall).apkFile, release.htmlUrl)
                                } else {
                                    onDownloadAndInstall(release)
                                }
                            }
                        )
                        .clip(CircleShape)
                        .background(
                            if (isDownloading) Color.White.copy(alpha = 0.18f) else primaryColors.containerColor
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDownloading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Downloading…",
                                style = TextStyle(
                                    fontFamily = AppFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp,
                                    color = Color.White
                                )
                            )
                        }
                    } else {
                        val primaryText = when {
                            isReadyToInstall -> "Install Update"
                            release.apkDownloadUrl != null && isNewerUpdate -> "Download Now"
                            release.apkDownloadUrl != null -> "Download APK"
                            else -> "Open Release"
                        }
                        Text(
                            text = primaryText,
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = primaryColors.contentColor
                            )
                        )
                    }
                }

                var laterFocused by remember { mutableStateOf(false) }
                val laterColors = rememberTvGlassFocusColors(
                    isFocused = laterFocused,
                    unfocusedContainer = Color.White.copy(alpha = 0.08f),
                    unselectedContentColor = Color.White.copy(alpha = 0.86f),
                    unfocusedBorderAlpha = 0.16f
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .then(if (isDownloading) Modifier.focusRequester(primaryFocusRequester) else Modifier)
                        .focusRequester(laterFocusRequester)
                        .focusProperties {
                            left = FocusRequester.Cancel
                            up = if (isDownloading) FocusRequester.Cancel else primaryFocusRequester
                            down = if (isNewerUpdate) skipFocusRequester else FocusRequester.Cancel
                            right = changelogFocusRequester
                        }
                        .tvClickable(
                            shape = CircleShape,
                            focusedScale = 1.04f,
                            focusedBorderWidth = 0.dp,
                            focusedElevation = 0.dp,
                            onFocusChange = { laterFocused = it },
                            onClick = onDismiss
                        )
                        .clip(CircleShape)
                        .background(laterColors.containerColor)
                        .border(
                            width = 0.6.dp,
                            color = Color.White.copy(alpha = laterColors.hairlineBorderAlpha),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isNewerUpdate) "Remind Me Later" else "Close",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp,
                            color = laterColors.contentColor
                        )
                    )
                }

                if (isNewerUpdate) {
                    var skipFocused by remember { mutableStateOf(false) }
                    val skipColors = rememberTvGlassFocusColors(
                        isFocused = skipFocused,
                        unfocusedContainer = Color.White.copy(alpha = 0.05f),
                        unselectedContentColor = Color.White.copy(alpha = 0.68f),
                        unfocusedBorderAlpha = 0.12f
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .focusRequester(skipFocusRequester)
                            .focusProperties {
                                left = FocusRequester.Cancel
                                up = if (isDownloading) primaryFocusRequester else laterFocusRequester
                                down = FocusRequester.Cancel
                                right = changelogFocusRequester
                            }
                            .tvClickable(
                                shape = CircleShape,
                                focusedScale = 1.04f,
                                focusedBorderWidth = 0.dp,
                                focusedElevation = 0.dp,
                                onFocusChange = { skipFocused = it },
                                onClick = {
                                    onSkipVersion(release.versionName)
                                    onDismiss()
                                }
                            )
                            .clip(CircleShape)
                            .background(skipColors.containerColor)
                            .border(
                                width = 0.6.dp,
                                color = Color.White.copy(alpha = skipColors.hairlineBorderAlpha),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Skip Version",
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = skipColors.contentColor
                            )
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .width(0.75.dp)
                .fillMaxHeight()
                .background(Color.White.copy(alpha = 0.10f))
        )

        // Right Pane: D-pad scrollable Changelog & Photos
        TvUpdateChangelogPane(
            parsedChangelog = parsedChangelog,
            changelogFocusRequester = changelogFocusRequester,
            leftFocusRequester = returnFocusRequester,
            modifier = Modifier
                .weight(0.58f)
                .fillMaxHeight()
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvUpdateChangelogPane(
    parsedChangelog: ParsedChangelog,
    changelogFocusRequester: FocusRequester,
    leftFocusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val scrollStepPx = remember(density) { with(density) { 120.dp.toPx() } }
    val pagerState = rememberPagerState(pageCount = { parsedChangelog.photos.size.coerceAtLeast(1) })
    var isFocused by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "WHAT'S NEW",
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.12.em,
                    color = Color.White.copy(alpha = 0.56f),
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )
            val hintText = when {
                isFocused && parsedChangelog.photos.size > 1 -> "↑↓ Scroll · ←→ Photos"
                isFocused -> "↑↓ Scroll · ← Actions"
                scrollState.maxValue > 0 -> "Press → to scroll notes"
                else -> ""
            }
            if (hintText.isNotEmpty()) {
                Text(
                    text = hintText,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = if (isFocused) 0.85f else 0.48f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }
        }

        val viewportShape = RoundedCornerShape(18.dp)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(viewportShape)
                .background(Color.White.copy(alpha = if (isFocused) 0.065f else 0.03f))
                .border(
                    width = if (isFocused) 1.dp else 0.6.dp,
                    color = Color.White.copy(alpha = if (isFocused) 0.56f else 0.12f),
                    shape = viewportShape
                )
                .focusRequester(changelogFocusRequester)
                .onFocusChanged { isFocused = it.isFocused }
                .focusProperties {
                    left = leftFocusRequester
                    up = FocusRequester.Cancel
                    down = FocusRequester.Cancel
                    right = FocusRequester.Cancel
                }
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionDown -> {
                            coroutineScope.launch { scrollState.animateScrollBy(scrollStepPx) }
                            true
                        }
                        Key.DirectionUp -> {
                            coroutineScope.launch { scrollState.animateScrollBy(-scrollStepPx) }
                            true
                        }
                        Key.DirectionRight -> {
                            if (parsedChangelog.photos.size > 1 && pagerState.currentPage < pagerState.pageCount - 1) {
                                coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                true
                            } else {
                                true
                            }
                        }
                        Key.DirectionLeft -> {
                            if (parsedChangelog.photos.size > 1 && pagerState.currentPage > 0) {
                                coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                true
                            } else {
                                false
                            }
                        }
                        else -> false
                    }
                }
                .focusable()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                if (parsedChangelog.photos.isNotEmpty()) {
                    ReleasePhotoShowcase(
                        photos = parsedChangelog.photos,
                        pagerState = pagerState,
                        isTv = true,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                parsedChangelog.nodes.forEach { node ->
                    when (node) {
                        is ChangelogNode.Header -> {
                            Text(
                                text = node.title,
                                style = TextStyle(
                                    fontFamily = AppFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    lineHeight = 20.sp,
                                    color = SettingsTokens.TextWhite96
                                ),
                                modifier = Modifier.padding(top = 12.dp, bottom = 5.dp)
                            )
                        }
                        is ChangelogNode.FeatureBullet -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.5.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "•",
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = Color.White.copy(alpha = 0.65f)
                                    ),
                                    modifier = Modifier.padding(end = 8.dp, top = 1.dp)
                                )
                                val annotated = buildAnnotatedString {
                                    if (!node.title.isNullOrBlank()) {
                                        withStyle(
                                            SpanStyle(
                                                fontWeight = FontWeight.SemiBold,
                                                color = SettingsTokens.TextWhite96
                                            )
                                        ) {
                                            append(node.title)
                                            append(": ")
                                        }
                                    }
                                    withStyle(
                                        SpanStyle(
                                            fontWeight = FontWeight.Normal,
                                            color = SettingsTokens.TextWhite72
                                        )
                                    ) {
                                        append(node.description)
                                    }
                                }
                                Text(
                                    text = annotated,
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.sp
                                    )
                                )
                            }
                        }
                        is ChangelogNode.Paragraph -> {
                            Text(
                                text = node.text,
                                style = TextStyle(
                                    fontFamily = AppFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = SettingsTokens.TextWhite72
                                ),
                                modifier = Modifier.padding(vertical = 3.5.dp)
                            )
                        }
                    }
                }
            }

            if (scrollState.maxValue > 0) {
                val fraction = (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
                BoxWithConstraints(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .padding(vertical = 12.dp, horizontal = 5.dp)
                        .width(3.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                ) {
                    val trackHeight = maxHeight
                    val thumbHeight = (trackHeight * 0.28f).coerceAtLeast(24.dp)
                    val maxOffset = (trackHeight - thumbHeight).coerceAtLeast(0.dp)
                    Box(
                        modifier = Modifier
                            .offset(y = maxOffset * fraction)
                            .width(3.dp)
                            .height(thumbHeight)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (isFocused) 0.65f else 0.30f))
                    )
                }
            }
        }
    }
}

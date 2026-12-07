package com.euthopiar.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.euthopiar.data.update.ApkDownloadState
import com.euthopiar.data.update.ReleaseInfo
import com.euthopiar.data.update.isRemoteVersionNewer
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.navigation.LocalNavbarVisible
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Error
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.theme.rememberWindowDimensions
import dev.chrisbanes.haze.HazeState
import java.io.File
import java.util.Locale
import kotlinx.coroutines.launch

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

        if (standaloneImgRegex.matches(trimmed)) {
            extractedPhotos.add(trimmed)
            continue
        }

        if (trimmed.startsWith("#")) {
            val headerText = trimmed.trimStart('#').trim().removePrefix("**").removeSuffix("**").trim()
            if (headerText.isNotBlank()) {
                nodes.add(ChangelogNode.Header(headerText))
            }
            continue
        }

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

        val boldMatch = Regex("""^\*\*(.*?)\*\*(.*)$""").find(content)
        if (boldMatch != null) {
            val title = boldMatch.groupValues[1].trim().removeSuffix(":").trim()
            val desc = boldMatch.groupValues[2].trim().removePrefix(":").removePrefix("-").trim()
            nodes.add(ChangelogNode.FeatureBullet(title.ifBlank { null }, desc.ifBlank { content }))
            continue
        }

        val colonIdx = content.indexOf(':')
        if (colonIdx in 2..45) {
            val potentialTitle = content.substring(0, colonIdx).trim().removePrefix("**").removeSuffix("**").trim()
            val potentialDesc = content.substring(colonIdx + 1).trim()
            if (!potentialTitle.startsWith("http", ignoreCase = true) && potentialDesc.isNotBlank()) {
                nodes.add(ChangelogNode.FeatureBullet(potentialTitle, potentialDesc))
                continue
            }
        }

        val dashIdx = content.indexOf(" - ")
        if (dashIdx in 2..45) {
            val potentialTitle = content.substring(0, dashIdx).trim().removePrefix("**").removeSuffix("**").trim()
            val potentialDesc = content.substring(dashIdx + 3).trim()
            if (potentialDesc.isNotBlank()) {
                nodes.add(ChangelogNode.FeatureBullet(potentialTitle, potentialDesc))
                continue
            }
        }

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
 * - 1 Photo: 16:9 preview card with frosted glass hairline border.
 * - 2 Photos: Swipeable pager with critically damped animated pill dot indicators.
 */
@Composable
private fun ReleasePhotoShowcase(
    photos: List<String>,
    modifier: Modifier = Modifier,
    pagerState: PagerState = rememberPagerState(pageCount = { photos.size.coerceAtLeast(1) }),
    isTv: Boolean = false
) {
    if (photos.isEmpty()) return
    val reduceMotion = LocalReduceMotion.current

    if (photos.size == 1) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(if (isTv) 156.dp else 180.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(HairlineWidth, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
        ) {
            AppAsyncImage(
                model = photos.first(),
                contentDescription = "Release Preview",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    } else {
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
                        .border(HairlineWidth, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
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

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                photos.indices.forEach { index ->
                    val isSelected = pagerState.currentPage == index
                    val dotWidth by animateDpAsState(
                        targetValue = if (isSelected) 18.dp else 5.dp,
                        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringToggleKnob,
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
 * Software Update modal unified on [TvModalGlassContainer].
 *
 * Uses a 680dp two-pane layout on TV with Cancel/Later/Skip on the left and Update/Download/Install
 * on the right in 48dp CircleShape pills, >= 16sp body and changelog typography, and >= 14sp tnum
 * compact version badges.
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
    hazeState: HazeState? = null,
    disableWindowBlur: Boolean = false
) {
    val scrollState = rememberScrollState()
    val isNewerUpdate = remember(currentVersion, release.tagName) {
        isRemoteVersionNewer(currentVersion, release.tagName)
    }
    val formattedSize = remember(release.apkSizeBytes) {
        if (release.apkSizeBytes > 0L) {
            String.format(Locale.US, "%.1f MB", release.apkSizeBytes / (1024.0 * 1024.0))
        } else null
    }
    val parsedChangelog = remember(release.changelog) {
        parseReleaseChangelog(release.changelog)
    }

    val isAmoled = LocalAmoledMode.current
    val isTv = rememberWindowDimensions().isTV
    val navbarVisible = LocalNavbarVisible.current
    val primaryFocusRequester = remember { FocusRequester() }
    val isDownloading = downloadState is ApkDownloadState.Downloading
    val isReadyToInstall = downloadState is ApkDownloadState.ReadyToInstall

    DisposableEffect(Unit) {
        navbarVisible.value = false
        onDispose {
            navbarVisible.value = true
        }
    }

    val heroMoodColor = rememberHeroMoodGlassColor(label = "updateDialogMood")
    val cardFill = GlassDefaults.resolveHeroMoodSurfacePalette(
        moodColor = heroMoodColor,
        isAmoled = isAmoled
    ).solidSurfaceColor

    TvModalGlassContainer(
        onDismissRequest = onDismiss,
        modifier = modifier.then(if (!isTv) Modifier.fillMaxHeight(0.82f) else Modifier),
        maxWidth = if (isTv) 680.dp else 400.dp,
        maxHeight = if (isTv) 480.dp else Dp.Unspecified,
        horizontalMargin = if (isTv) 24.dp else 20.dp,
        verticalMargin = 16.dp,
        contentPadding = PaddingValues(0.dp),
        hazeState = hazeState,
        disableWindowBlur = disableWindowBlur,
        initialFocusRequester = if (isTv) primaryFocusRequester else null
    ) { dismiss ->
        if (isTv) {
            TvUpdateInfoDialogContent(
                release = release,
                currentVersion = currentVersion,
                isNewerUpdate = isNewerUpdate,
                formattedSize = formattedSize,
                parsedChangelog = parsedChangelog,
                downloadState = downloadState,
                primaryFocusRequester = primaryFocusRequester,
                onDownloadAndInstall = onDownloadAndInstall,
                onTriggerInstall = onTriggerInstall,
                onSkipVersion = onSkipVersion,
                onDismiss = dismiss
            )
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Software Update",
                            style = EuthopiarGlassTokens.HeaderTitle,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        val appDisplayName = if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) "Lumi" else "Euthopiar"
                        val subtitleText = if (isNewerUpdate) {
                            "$appDisplayName ${release.versionName} is available to download."
                        } else {
                            "$appDisplayName ${release.tagName}"
                        }
                        Text(
                            text = subtitleText,
                            style = AppTypography.bodyMedium.copy(
                                color = EuthopiarGlassTokens.TextWhite72
                            ),
                            textAlign = TextAlign.Center
                        )

                        if (formattedSize != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            UpdateMetaBadge(text = formattedSize)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(HairlineWidth)
                            .background(EuthopiarGlassTokens.HairlineDivider)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(scrollState)
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                    ) {
                        if (parsedChangelog.photos.isNotEmpty()) {
                            ReleasePhotoShowcase(
                                photos = parsedChangelog.photos,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                        }

                        ChangelogNodeList(nodes = parsedChangelog.nodes)

                        Spacer(modifier = Modifier.height(if (isNewerUpdate) 160.dp else 110.dp))
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    cardFill.copy(alpha = 0.78f),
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
                        if (downloadState is ApkDownloadState.Downloading) {
                            DownloadProgressBlock(downloadState = downloadState)
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        if (downloadState is ApkDownloadState.Error) {
                            Text(
                                text = "Download issue: ${downloadState.message}",
                                style = AppTypography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = Error.copy(alpha = 0.90f)
                                ),
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }

                        val primaryText = when {
                            isDownloading -> "Downloading…"
                            isReadyToInstall -> "Install Update"
                            release.apkDownloadUrl != null && isNewerUpdate -> "Download Now"
                            release.apkDownloadUrl != null -> "Download APK"
                            else -> "View on GitHub"
                        }

                        TvModalButtonRow(
                            confirmText = primaryText,
                            onConfirm = {
                                if (isReadyToInstall) {
                                    onTriggerInstall(
                                        (downloadState as ApkDownloadState.ReadyToInstall).apkFile,
                                        release.htmlUrl
                                    )
                                } else {
                                    onDownloadAndInstall(release)
                                }
                            },
                            dismissText = if (isNewerUpdate) "Later" else "Close",
                            onDismiss = dismiss,
                            confirmEnabled = !isDownloading
                        )

                        if (isNewerUpdate) {
                            Spacer(modifier = Modifier.height(10.dp))
                            TvModalPillButton(
                                text = "Skip Version",
                                isPrimary = false,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    onSkipVersion(release.versionName)
                                    dismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateMetaBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(HairlineWidth, Color.White.copy(alpha = 0.16f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = AppTypography.badge.copy(
                color = EuthopiarGlassTokens.TextWhite82,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun DownloadProgressBlock(
    downloadState: ApkDownloadState.Downloading,
    modifier: Modifier = Modifier
) {
    val percent = (downloadState.progressFraction * 100).toInt()
    val curMb = downloadState.downloadedBytes / (1024.0 * 1024.0)
    val totMb = downloadState.totalBytes / (1024.0 * 1024.0)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Downloading $percent%",
                style = AppTypography.timeLabel.copy(
                    color = Color.White,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )
            if (downloadState.totalBytes > 0L) {
                Text(
                    text = String.format(Locale.US, "%.1f / %.1f MB", curMb, totMb),
                    style = AppTypography.metaCompact.copy(
                        color = EuthopiarGlassTokens.TextWhite72,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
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

@Composable
private fun ChangelogNodeList(
    nodes: List<ChangelogNode>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        nodes.forEach { node ->
            when (node) {
                is ChangelogNode.Header -> {
                    Text(
                        text = node.title,
                        style = AppTypography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = EuthopiarGlassTokens.TextWhite96
                        ),
                        modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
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
                            style = AppTypography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        val annotated = buildAnnotatedString {
                            if (!node.title.isNullOrBlank()) {
                                withStyle(
                                    SpanStyle(
                                        fontWeight = FontWeight.SemiBold,
                                        color = EuthopiarGlassTokens.TextWhite96
                                    )
                                ) {
                                    append(node.title)
                                    append(": ")
                                }
                            }
                            withStyle(
                                SpanStyle(
                                    fontWeight = FontWeight.Normal,
                                    color = EuthopiarGlassTokens.TextWhite72
                                )
                            ) {
                                append(node.description)
                            }
                        }
                        Text(
                            text = annotated,
                            style = AppTypography.bodyMedium.copy(
                                lineHeight = 22.sp
                            )
                        )
                    }
                }
                is ChangelogNode.Paragraph -> {
                    Text(
                        text = node.text,
                        style = AppTypography.bodyMedium.copy(
                            lineHeight = 22.sp,
                            color = EuthopiarGlassTokens.TextWhite72
                        ),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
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

    LaunchedEffect(isDownloading, isReadyToInstall) {
        if (isDownloading) {
            runCatching { laterFocusRequester.requestFocus() }
        } else if (isReadyToInstall) {
            runCatching { primaryFocusRequester.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .focusGroup()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.40f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(HairlineWidth, Color.White.copy(alpha = 0.24f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LucideIcons.Upgrade,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = "Software Update",
                            style = EuthopiarGlassTokens.HeaderTitle.copy(
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            )
                        )
                    }

                    val versionLabel = if (currentVersion.isNotBlank() && isNewerUpdate) {
                        val curBase = currentVersion.substringBefore("+")
                        val remBase = release.versionName.substringBefore("+")
                        val curBuild = currentVersion.substringAfter("+", "")
                        val remBuild = release.versionName.substringAfter("+", "")
                        if (curBase == remBase && curBuild.isNotBlank() && remBuild.isNotBlank()) {
                            "$curBuild → $remBuild"
                        } else {
                            "v$currentVersion → v${release.versionName}"
                        }
                    } else {
                        release.tagName.ifBlank { "v${release.versionName}" }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UpdateMetaBadge(text = versionLabel)
                        if (formattedSize != null) {
                            UpdateMetaBadge(text = formattedSize)
                        }
                    }

                    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
                    Text(
                        text = if (isNewerUpdate) {
                            if (isDesktop) {
                                "A newer build is ready to patch and restart automatically."
                            } else {
                                "A newer release is ready to install on your TV."
                            }
                        } else {
                            "Release details for your current build."
                        },
                        style = AppTypography.bodyMedium.copy(
                            color = EuthopiarGlassTokens.TextWhite72,
                            lineHeight = 22.sp
                        )
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (downloadState is ApkDownloadState.Downloading) {
                        DownloadProgressBlock(downloadState = downloadState)
                    }
                    if (downloadState is ApkDownloadState.Error) {
                        Text(
                            text = "Download issue: ${downloadState.message}",
                            style = AppTypography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                color = Error.copy(alpha = 0.90f),
                                lineHeight = 22.sp
                            )
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(HairlineWidth)
                    .fillMaxHeight()
                    .background(EuthopiarGlassTokens.HairlineDivider)
            )

            TvUpdateChangelogPane(
                parsedChangelog = parsedChangelog,
                changelogFocusRequester = changelogFocusRequester,
                downFocusRequester = if (isDownloading) laterFocusRequester else primaryFocusRequester,
                modifier = Modifier
                    .weight(0.60f)
                    .fillMaxHeight()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HairlineWidth)
                .background(EuthopiarGlassTokens.HairlineDivider)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isNewerUpdate) {
                TvModalPillButton(
                    text = "Skip Version",
                    isPrimary = false,
                    modifier = Modifier
                        .focusRequester(skipFocusRequester)
                        .focusProperties {
                            left = FocusRequester.Cancel
                            right = laterFocusRequester
                            up = changelogFocusRequester
                            down = FocusRequester.Cancel
                        },
                    onClick = {
                        onSkipVersion(release.versionName)
                        onDismiss()
                    }
                )
            }

            TvModalPillButton(
                text = if (isNewerUpdate) "Remind Me Later" else "Close",
                isPrimary = false,
                modifier = Modifier
                    .then(if (isDownloading) Modifier.focusRequester(primaryFocusRequester) else Modifier)
                    .focusRequester(laterFocusRequester)
                    .focusProperties {
                        left = if (isNewerUpdate) skipFocusRequester else FocusRequester.Cancel
                        right = if (isDownloading) FocusRequester.Cancel else primaryFocusRequester
                        up = changelogFocusRequester
                        down = FocusRequester.Cancel
                    },
                onClick = onDismiss
            )

            Spacer(modifier = Modifier.weight(1f))

            val isDesktopAction = com.euthopiar.ui.navigation.NavChrome.desktopChrome
            val primaryText = when {
                isDownloading -> "Downloading…"
                isReadyToInstall -> if (isDesktopAction) "Restart & Apply" else "Install Update"
                release.apkDownloadUrl != null && isNewerUpdate -> if (isDesktopAction) "Update & Restart" else "Download Now"
                release.apkDownloadUrl != null -> if (isDesktopAction) "Reinstall Build" else "Download APK"
                else -> "Open Release"
            }

            TvModalPillButton(
                text = primaryText,
                isPrimary = true,
                enabled = !isDownloading,
                leadingContent = if (isDownloading) {
                    { contentColor ->
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = contentColor,
                            strokeWidth = 2.dp
                        )
                    }
                } else {
                    null
                },
                modifier = Modifier
                    .then(if (!isDownloading) Modifier.focusRequester(primaryFocusRequester) else Modifier)
                    .focusProperties {
                        left = laterFocusRequester
                        right = FocusRequester.Cancel
                        up = changelogFocusRequester
                        down = FocusRequester.Cancel
                    },
                onClick = {
                    if (isReadyToInstall) {
                        onTriggerInstall(
                            (downloadState as ApkDownloadState.ReadyToInstall).apkFile,
                            release.htmlUrl
                        )
                    } else {
                        onDownloadAndInstall(release)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvUpdateChangelogPane(
    parsedChangelog: ParsedChangelog,
    changelogFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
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
                text = "What's New",
                style = AppTypography.labelLarge.copy(
                    color = EuthopiarGlassTokens.TextWhite82,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )
            val hintText = when {
                isFocused && parsedChangelog.photos.size > 1 -> "↑↓ Scroll  ←→ Photos"
                isFocused -> "↑↓ Scroll  ↓ Actions"
                scrollState.maxValue > 0 -> "Press ↑ to scroll notes"
                else -> ""
            }
            if (hintText.isNotEmpty()) {
                Text(
                    text = hintText,
                    style = AppTypography.metaCompact.copy(
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = if (isFocused) 0.85f else 0.56f),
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
                    width = if (isFocused) 1.dp else HairlineWidth,
                    color = Color.White.copy(alpha = if (isFocused) 0.56f else 0.14f),
                    shape = viewportShape
                )
                .focusRequester(changelogFocusRequester)
                .onFocusChanged { isFocused = it.isFocused }
                .focusProperties {
                    left = FocusRequester.Cancel
                    up = FocusRequester.Cancel
                    right = FocusRequester.Cancel
                    down = downFocusRequester
                }
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionDown -> {
                            if (scrollState.value < scrollState.maxValue) {
                                coroutineScope.launch {
                                    if (reduceMotion) scrollState.scrollBy(scrollStepPx)
                                    else scrollState.animateScrollBy(scrollStepPx)
                                }
                                true
                            } else {
                                false
                            }
                        }
                        Key.DirectionUp -> {
                            if (scrollState.value > 0) {
                                coroutineScope.launch {
                                    if (reduceMotion) scrollState.scrollBy(-scrollStepPx)
                                    else scrollState.animateScrollBy(-scrollStepPx)
                                }
                                true
                            } else {
                                true
                            }
                        }
                        Key.DirectionRight -> {
                            if (parsedChangelog.photos.size > 1 && pagerState.currentPage < pagerState.pageCount - 1) {
                                coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                            true
                        }
                        Key.DirectionLeft -> {
                            if (parsedChangelog.photos.size > 1 && pagerState.currentPage > 0) {
                                coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            }
                            true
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

                ChangelogNodeList(nodes = parsedChangelog.nodes)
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

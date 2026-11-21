package com.euthopiar.tv.companion

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.euthopiar.R
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.ApplyDialogWindowBlur
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TvCompanionQrDialog(
    initialSection: PortalSection,
    onDismiss: () -> Unit,
    onChangesApplied: () -> Unit = {},
    onSearchQueryPushed: ((query: String, submit: Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    val mainScope = rememberCoroutineScope()
    val latestOnChangesApplied by rememberUpdatedState(onChangesApplied)
    val latestOnSearchQueryPushed by rememberUpdatedState(onSearchQueryPushed)
    val controller = remember(context) {
        TvCompanionSessionController(
            context = context.applicationContext,
            onSearchQueryPushed = { query, submit ->
                mainScope.launch { latestOnSearchQueryPushed?.invoke(query, submit) }
            },
            onChangesApplied = {
                mainScope.launch { latestOnChangesApplied() }
            }
        )
    }
    val sessionState by controller.state.collectAsState()

    DisposableEffect(controller, initialSection) {
        controller.start(initialSection)
        onDispose { controller.stop() }
    }

    val activeState = sessionState as? TvCompanionSessionState.Active
    val pendingCommit = activeState?.pendingCommit

    if (pendingCommit != null) {
        TvCommitConfirmationDialog(
            commit = pendingCommit,
            onApprove = { controller.approvePendingCommit() },
            onReject = { controller.rejectPendingCommit() }
        )
    } else {
        TvCompanionQrSessionWindow(
            state = sessionState,
            initialSection = initialSection,
            onRetry = { controller.start(initialSection) },
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun TvCompanionQrSessionWindow(
    state: TvCompanionSessionState,
    initialSection: PortalSection,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val isAmoled = LocalAmoledMode.current
    val moodColor = rememberHeroMoodGlassColor(label = "companionQrMood")
    val closeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(state) {
        withFrameNanos { }
        runCatching { closeFocusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
    ) {
        ApplyDialogWindowBlur()
        CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyUp && (event.key == Key.Back || event.key == Key.Escape)) {
                            onDismiss()
                            true
                        } else false
                    }
                    .focusGroup(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(min = 580.dp, max = 760.dp)
                        .heroMoodGlassSurface(
                            shape = RoundedCornerShape(28.dp),
                            moodColor = moodColor,
                            isAmoled = isAmoled,
                            solidAlpha = 0.92f,
                            useWindowBlurTranslucentFill = true
                        )
                        .padding(28.dp)
                        .testTag("tv_companion_qr_dialog")
                ) {
                    when (state) {
                        TvCompanionSessionState.Idle, TvCompanionSessionState.Starting -> {
                            TvCompanionStartingBody(onDismiss = onDismiss, closeFocusRequester = closeFocusRequester)
                        }
                        is TvCompanionSessionState.Error -> {
                            TvCompanionErrorBody(
                                message = state.message,
                                onRetry = onRetry,
                                onDismiss = onDismiss,
                                primaryFocusRequester = closeFocusRequester
                            )
                        }
                        is TvCompanionSessionState.Active -> {
                            TvCompanionActiveBody(
                                state = state,
                                initialSection = initialSection,
                                closeFocusRequester = closeFocusRequester,
                                onDismiss = onDismiss
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvCompanionActiveBody(
    state: TvCompanionSessionState.Active,
    initialSection: PortalSection,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit
) {
    var qrBitmap by remember(state.portalUrl) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(state.portalUrl) {
        qrBitmap = withContext(Dispatchers.Default) {
            QrCodeBitmapGenerator.generate(state.portalUrl, sizePx = 560)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(236.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            val img = qrBitmap
            if (img != null) {
                Image(bitmap = img, contentDescription = "QR code for phone portal", modifier = Modifier.fillMaxSize())
            } else {
                CircularProgressIndicator(color = Color(0xFF0B0B0F), strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TvCompanionStatusChip(phoneConnected = state.phoneConnected)
            Text(
                text = if (initialSection == PortalSection.SEARCH) "Type Search from Phone" else "Manage from Phone",
                style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, color = Color.White)
            )
            Text(
                text = if (initialSection == PortalSection.SEARCH) {
                    "Scan this QR code with your phone camera on the same Wi-Fi to type and submit searches directly to your TV."
                } else {
                    "Scan on your phone (same Wi-Fi) to add or remove ${initialSection.displayTitle}, stage changes, and press Commit. Your TV will ask you to confirm before applying."
                },
                style = TextStyle(fontFamily = AppFontFamily, fontSize = 15.sp, lineHeight = 22.sp, color = Color.White.copy(alpha = 0.72f))
            )
            Text(
                text = state.displayUrl,
                style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, fontFeatureSettings = "tnum", color = Color.White.copy(alpha = 0.54f)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            state.lastAppliedMessage?.let { msg ->
                TvCompanionAppliedBanner(message = msg)
            }
            Spacer(modifier = Modifier.height(4.dp))
            TvDialogPillButton(
                text = "Close Session",
                isPrimary = true,
                onClick = onDismiss,
                modifier = Modifier.focusRequester(closeFocusRequester).testTag("tv_companion_close_btn")
            )
        }
    }
}

@Composable
private fun TvCompanionStatusChip(phoneConnected: Boolean) {
    val dotColor = if (phoneConnected) Color(0xFF34D399) else Color.White.copy(alpha = 0.45f)
    val label = if (phoneConnected) "Phone connected · Session active" else "Waiting for phone scan..."
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
        Text(
            text = label,
            style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = Color.White.copy(alpha = 0.88f))
        )
    }
}

@Composable
private fun TvCompanionAppliedBanner(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF34D399).copy(alpha = 0.14f))
            .border(0.75.dp, Color(0xFF34D399).copy(alpha = 0.36f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(imageVector = Icons.Outlined.CheckCircle, contentDescription = null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(18.dp))
        Text(
            text = message,
            style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = Color.White),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvCompanionStartingBody(onDismiss: () -> Unit, closeFocusRequester: FocusRequester) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(32.dp))
        Text(
            text = "Starting local companion portal...",
            style = TextStyle(fontFamily = AppFontFamily, fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Color.White)
        )
        TvDialogPillButton(text = "Cancel", isPrimary = false, onClick = onDismiss, modifier = Modifier.focusRequester(closeFocusRequester))
    }
}

@Composable
private fun TvCompanionErrorBody(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    primaryFocusRequester: FocusRequester
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(imageVector = Icons.Outlined.WifiOff, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(38.dp))
        Text(
            text = "Local Portal Unavailable",
            style = TextStyle(fontFamily = AppFontFamily, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        )
        Text(
            text = message,
            style = TextStyle(fontFamily = AppFontFamily, fontSize = 15.sp, lineHeight = 22.sp, color = Color.White.copy(alpha = 0.70f))
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvDialogPillButton(text = "Retry", isPrimary = true, onClick = onRetry, modifier = Modifier.focusRequester(primaryFocusRequester))
            TvDialogPillButton(text = "Close", isPrimary = false, onClick = onDismiss)
        }
    }
}

@Composable
fun TvCommitConfirmationDialog(
    commit: PendingTvCommit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val isAmoled = LocalAmoledMode.current
    val moodColor = rememberHeroMoodGlassColor(label = "commitConfirmMood")
    val approveFocus = remember { FocusRequester() }
    val isApplying = commit.status == CommitApprovalStatus.APPLYING

    LaunchedEffect(commit.commitId) {
        withFrameNanos { }
        runCatching { approveFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = { if (!isApplying) onReject() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = !isApplying)
    ) {
        ApplyDialogWindowBlur()
        CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f))
                    .onPreviewKeyEvent { ev ->
                        if (!isApplying && ev.type == KeyEventType.KeyUp && (ev.key == Key.Back || ev.key == Key.Escape)) {
                            onReject(); true
                        } else false
                    }
                    .focusGroup(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(min = 520.dp, max = 660.dp)
                        .heroMoodGlassSurface(
                            shape = RoundedCornerShape(28.dp),
                            moodColor = moodColor,
                            isAmoled = isAmoled,
                            solidAlpha = 0.94f,
                            useWindowBlurTranslucentFill = true
                        )
                        .padding(28.dp)
                        .testTag("tv_commit_confirm_dialog"),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    TvCommitDialogHeader(count = commit.summary.size, isApplying = isApplying)
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.14f))
                    TvCommitDiffList(summary = commit.summary, warnings = commit.warnings)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TvDialogPillButton(text = "Reject", isPrimary = false, enabled = !isApplying, onClick = onReject)
                        Spacer(modifier = Modifier.width(12.dp))
                        TvDialogPillButton(
                            text = if (isApplying) "Applying..." else "Apply Changes",
                            isPrimary = true,
                            enabled = !isApplying,
                            onClick = onApprove,
                            modifier = Modifier.focusRequester(approveFocus).testTag("tv_commit_apply_btn")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvCommitDialogHeader(count: Int, isApplying: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(0.75.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (isApplying) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Icon(imageVector = Icons.Outlined.PhoneAndroid, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
        Column {
            Text(
                text = if (isApplying) "Applying Changes to TV" else "Confirm Changes from Phone",
                style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, color = Color.White)
            )
            Text(
                text = "$count staged ${if (count == 1) "change" else "changes"} ready to save",
                style = TextStyle(fontFamily = AppFontFamily, fontSize = 14.sp, color = Color.White.copy(alpha = 0.64f))
            )
        }
    }
}

@Composable
private fun TvCommitDiffList(
    summary: List<CommitChangeSummaryItem>,
    warnings: List<String>
) {
    val maxVisibleItems = 5
    val visibleItems = summary.take(maxVisibleItems)
    val overflowCount = (summary.size - maxVisibleItems).coerceAtLeast(0)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        visibleItems.forEach { item ->
            val (badgeBg, badgeText) = when (item.operation) {
                ChangeOperation.ADD -> Color(0xFF4CC38A).copy(alpha = 0.16f) to Color(0xFF6EE7B7)
                ChangeOperation.REMOVE -> Color(0xFFE5484D).copy(alpha = 0.16f) to Color(0xFFFCA5A5)
                else -> Color.White.copy(alpha = 0.12f) to Color.White.copy(alpha = 0.90f)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.045f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(badgeBg).padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = item.operation.name.lowercase().replaceFirstChar { it.uppercase() },
                        style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.5.sp, color = badgeText)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.5.sp, color = Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.detail.isNotBlank()) {
                        Text(
                            text = item.detail,
                            style = TextStyle(fontFamily = AppFontFamily, fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.56f)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        if (overflowCount > 0) {
            Text(
                text = "+$overflowCount more staged ${if (overflowCount == 1) "change" else "changes"}",
                style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.sp, fontFeatureSettings = "tnum", color = Color.White.copy(alpha = 0.56f)),
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )
        }
        warnings.take(2).forEach { warn ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFE5484D).copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = Icons.Outlined.ErrorOutline, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(16.dp))
                Text(text = warn, style = TextStyle(fontFamily = AppFontFamily, fontSize = 12.5.sp, color = Color(0xFFFECACA)), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun TvStandaloneQrDialog(
    title: String,
    subtitle: String,
    qrUrl: String? = null,
    useDonationDrawable: Boolean = false,
    onDismiss: () -> Unit
) {
    val isAmoled = LocalAmoledMode.current
    val moodColor = rememberHeroMoodGlassColor(label = "standaloneQrMood")
    val closeFocus = remember { FocusRequester() }
    var qrBitmap by remember(qrUrl) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }

    LaunchedEffect(qrUrl, useDonationDrawable) {
        if (!useDonationDrawable && !qrUrl.isNullOrBlank()) {
            qrBitmap = withContext(Dispatchers.Default) { QrCodeBitmapGenerator.generate(qrUrl, sizePx = 520) }
        }
        withFrameNanos { }
        runCatching { closeFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
    ) {
        ApplyDialogWindowBlur()
        CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyUp && (ev.key == Key.Back || ev.key == Key.Escape)) {
                            onDismiss(); true
                        } else false
                    }
                    .focusGroup(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(min = 540.dp, max = 680.dp)
                        .heroMoodGlassSurface(
                            shape = RoundedCornerShape(28.dp),
                            moodColor = moodColor,
                            isAmoled = isAmoled,
                            solidAlpha = 0.92f,
                            useWindowBlurTranslucentFill = true
                        )
                        .padding(28.dp),
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(216.dp).clip(RoundedCornerShape(20.dp)).background(Color.White).padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (useDonationDrawable) {
                            Image(painter = painterResource(id = R.drawable.qr_donation), contentDescription = title, modifier = Modifier.fillMaxSize())
                        } else if (qrBitmap != null) {
                            Image(bitmap = qrBitmap!!, contentDescription = title, modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(imageVector = Icons.Outlined.QrCode2, contentDescription = null, tint = Color(0xFF0B0B0F), modifier = Modifier.size(48.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(text = title, style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 23.sp, color = Color.White))
                        Text(text = subtitle, style = TextStyle(fontFamily = AppFontFamily, fontSize = 15.sp, lineHeight = 22.sp, color = Color.White.copy(alpha = 0.72f)))
                        if (!qrUrl.isNullOrBlank()) {
                            Text(
                                text = qrUrl,
                                style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.sp, color = Color.White.copy(alpha = 0.48f)),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        TvDialogPillButton(text = "Done", isPrimary = true, onClick = onDismiss, modifier = Modifier.focusRequester(closeFocus))
                    }
                }
            }
        }
    }
}

@Composable
internal fun TvDialogPillButton(
    text: String,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    val bg = when {
        !enabled -> Color.White.copy(alpha = 0.05f)
        focused -> Color.White
        isPrimary -> Color.White.copy(alpha = 0.15f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    val fg = when {
        !enabled -> Color.White.copy(alpha = 0.34f)
        focused -> Color(0xFF0B0B0F)
        isPrimary -> Color.White
        else -> Color.White.copy(alpha = 0.86f)
    }
    val borderAlpha = when {
        !enabled -> 0.06f
        focused -> 1f
        isPrimary -> 0.28f
        else -> 0.12f
    }
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .background(bg, shape)
            .border(0.75.dp, Color.White.copy(alpha = borderAlpha), shape)
            .tvClickable(
                shape = shape,
                enabled = enabled,
                focusedScale = 1.02f,
                pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused = it },
                onClick = onClick
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = fg),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

package com.euthopiar.tv.companion

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.euthopiar.R
import com.euthopiar.ui.components.TvModalButtonRow
import com.euthopiar.ui.components.TvModalGlassContainer
import com.euthopiar.ui.components.TvModalPillButton
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.theme.AppFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TvCompanionQrDialog(
    initialSection: PortalSection,
    onDismiss: () -> Unit,
    onChangesApplied: () -> Unit = {},
    onSearchQueryPushed: ((query: String, submit: Boolean) -> Unit)? = null,
    targetProfileId: String? = null,
    onAvatarApplied: ((avatarId: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val mainScope = rememberCoroutineScope()
    val latestOnChangesApplied by rememberUpdatedState(onChangesApplied)
    val latestOnSearchQueryPushed by rememberUpdatedState(onSearchQueryPushed)
    val latestOnAvatarApplied by rememberUpdatedState(onAvatarApplied)
    val controller = remember(context) {
        TvCompanionSessionController(
            context = context.applicationContext,
            onSearchQueryPushed = { query, submit ->
                mainScope.launch { latestOnSearchQueryPushed?.invoke(query, submit) }
            },
            onChangesApplied = {
                mainScope.launch { latestOnChangesApplied() }
            },
            onAvatarApplied = { avatarId ->
                mainScope.launch { latestOnAvatarApplied?.invoke(avatarId) }
            }
        )
    }
    val sessionState by controller.state.collectAsState()

    DisposableEffect(controller, initialSection, targetProfileId) {
        controller.start(initialSection, targetProfileId)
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
            onRetry = { controller.start(initialSection, targetProfileId) },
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
    val closeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(state is TvCompanionSessionState.Active, state is TvCompanionSessionState.Error) {
        withFrameNanos { }
        runCatching { closeFocusRequester.requestFocus() }
    }

    TvModalGlassContainer(
        onDismissRequest = onDismiss,
        maxWidth = 760.dp,
        contentPadding = PaddingValues(28.dp),
        initialFocusRequester = closeFocusRequester,
        modifier = Modifier
            .widthIn(min = 580.dp, max = 760.dp)
            .testTag("tv_companion_qr_dialog")
    ) { dismiss ->
        when (state) {
            TvCompanionSessionState.Idle, TvCompanionSessionState.Starting -> {
                TvCompanionStartingBody(
                    onDismiss = dismiss,
                    closeFocusRequester = closeFocusRequester
                )
            }
            is TvCompanionSessionState.Error -> {
                TvCompanionErrorBody(
                    message = state.message,
                    onRetry = onRetry,
                    onDismiss = dismiss,
                    primaryFocusRequester = closeFocusRequester
                )
            }
            is TvCompanionSessionState.Active -> {
                TvCompanionActiveBody(
                    state = state,
                    initialSection = initialSection,
                    closeFocusRequester = closeFocusRequester,
                    onDismiss = dismiss
                )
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

    val headerTitle = when (initialSection) {
        PortalSection.SEARCH -> "Type Search from Phone"
        PortalSection.TRAKT -> "Connect Trakt from Phone"
        PortalSection.GOOGLE -> "Google Cloud Sync from Phone"
        PortalSection.AVATAR -> "Update Profile Avatar"
        else -> "Manage ${initialSection.displayTitle} from Phone"
    }
    val bodyDescription = when (initialSection) {
        PortalSection.SEARCH ->
            "Scan this QR code with your phone camera on the same Wi-Fi to type and submit searches directly to your TV."
        PortalSection.TRAKT ->
            "Scan on your phone (same Wi-Fi) to authorize Trakt in your browser and stage the link for your TV."
        PortalSection.GOOGLE ->
            "Scan on your phone (same Wi-Fi) to authorize Google or Supabase Cloud Sync and confirm on your TV."
        PortalSection.AVATAR ->
            "Scan on your phone (same Wi-Fi) to pick a preset or crop a photo for your TV profile, then confirm on TV."
        else ->
            "Scan on your phone (same Wi-Fi) to edit ${initialSection.displayTitle}, stage changes, and press Commit. Your TV will ask before applying."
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
                text = headerTitle,
                style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, color = Color.White)
            )
            Text(
                text = bodyDescription,
                style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, lineHeight = 23.sp, color = Color.White.copy(alpha = 0.78f))
            )
            Text(
                text = state.displayUrl,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    fontFeatureSettings = "tnum",
                    color = Color.White.copy(alpha = 0.62f)
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            state.lastAppliedMessage?.let { msg ->
                TvCompanionAppliedBanner(message = msg)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TvModalPillButton(
                    text = "Done",
                    isPrimary = true,
                    onClick = onDismiss,
                    modifier = Modifier
                        .focusRequester(closeFocusRequester)
                        .testTag("tv_companion_close_btn")
                )
            }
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
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
        Text(
            text = label,
            style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = Color.White.copy(alpha = 0.90f))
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
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(imageVector = LucideIcons.CheckCircle, contentDescription = null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(20.dp))
        Text(
            text = message,
            style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White),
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
        TvModalPillButton(
            text = "Cancel",
            isPrimary = false,
            onClick = onDismiss,
            modifier = Modifier.focusRequester(closeFocusRequester)
        )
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(imageVector = LucideIcons.WifiOff, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(38.dp))
        Text(
            text = "Local Portal Unavailable",
            style = TextStyle(fontFamily = AppFontFamily, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        )
        Text(
            text = message,
            style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, lineHeight = 23.sp, color = Color.White.copy(alpha = 0.74f))
        )
        TvModalButtonRow(
            confirmText = "Retry",
            onConfirm = onRetry,
            dismissText = "Close",
            onDismiss = onDismiss,
            confirmFocusRequester = primaryFocusRequester,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun TvCommitConfirmationDialog(
    commit: PendingTvCommit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val approveFocus = remember { FocusRequester() }
    val rejectFocus = remember { FocusRequester() }
    val isApplying = commit.status == CommitApprovalStatus.APPLYING

    LaunchedEffect(commit.commitId) {
        withFrameNanos { }
        runCatching { approveFocus.requestFocus() }
    }

    TvModalGlassContainer(
        onDismissRequest = { if (!isApplying) onReject() },
        maxWidth = 660.dp,
        contentPadding = PaddingValues(28.dp),
        dismissOnBackPress = !isApplying,
        dismissOnClickOutside = !isApplying,
        initialFocusRequester = approveFocus,
        modifier = Modifier
            .widthIn(min = 520.dp, max = 660.dp)
            .testTag("tv_commit_confirm_dialog")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TvCommitDialogHeader(count = commit.summary.size, isApplying = isApplying)
            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.14f))
            TvCommitDiffList(summary = commit.summary, warnings = commit.warnings)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvModalPillButton(
                    text = "Reject",
                    isPrimary = false,
                    enabled = !isApplying,
                    onClick = onReject,
                    modifier = Modifier
                        .focusRequester(rejectFocus)
                        .focusProperties { right = approveFocus }
                )
                TvModalPillButton(
                    text = if (isApplying) "Applying..." else "Apply Changes",
                    isPrimary = true,
                    enabled = !isApplying,
                    onClick = onApprove,
                    modifier = Modifier
                        .focusRequester(approveFocus)
                        .focusProperties { left = rejectFocus }
                        .testTag("tv_commit_apply_btn")
                )
            }
        }
    }
}

@Composable
private fun TvCommitDialogHeader(count: Int, isApplying: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(0.75.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (isApplying) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
            } else {
                Icon(imageVector = LucideIcons.Phone, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
        Column {
            Text(
                text = if (isApplying) "Applying Changes to TV" else "Confirm Changes from Phone",
                style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = Color.White)
            )
            Text(
                text = "$count staged ${if (count == 1) "change" else "changes"} ready to save",
                style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, fontFeatureSettings = "tnum", color = Color.White.copy(alpha = 0.68f))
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
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(badgeBg).padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = item.operation.name.lowercase().replaceFirstChar { it.uppercase() },
                        style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = badgeText)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.detail.isNotBlank()) {
                        Text(
                            text = item.detail,
                            style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, color = Color.White.copy(alpha = 0.64f)),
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
                style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, fontFeatureSettings = "tnum", color = Color.White.copy(alpha = 0.64f)),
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
                Icon(imageVector = LucideIcons.ErrorOutline, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
                Text(text = warn, style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, color = Color(0xFFFECACA)), maxLines = 2, overflow = TextOverflow.Ellipsis)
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
    val closeFocus = remember { FocusRequester() }
    var qrBitmap by remember(qrUrl) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }

    LaunchedEffect(qrUrl, useDonationDrawable) {
        if (!useDonationDrawable && !qrUrl.isNullOrBlank()) {
            qrBitmap = withContext(Dispatchers.Default) { QrCodeBitmapGenerator.generate(qrUrl, sizePx = 520) }
        }
        withFrameNanos { }
        runCatching { closeFocus.requestFocus() }
    }

    TvModalGlassContainer(
        onDismissRequest = onDismiss,
        maxWidth = 680.dp,
        contentPadding = PaddingValues(28.dp),
        initialFocusRequester = closeFocus,
        modifier = Modifier.widthIn(min = 540.dp, max = 680.dp)
    ) { dismiss ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(26.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(216.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (useDonationDrawable) {
                    Image(painter = painterResource(id = R.drawable.qr_donation), contentDescription = title, modifier = Modifier.fillMaxSize())
                } else if (qrBitmap != null) {
                    Image(bitmap = qrBitmap!!, contentDescription = title, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(imageVector = LucideIcons.QrCode, contentDescription = null, tint = Color(0xFF0B0B0F), modifier = Modifier.size(48.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = title, style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 23.sp, color = Color.White))
                Text(text = subtitle, style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, lineHeight = 23.sp, color = Color.White.copy(alpha = 0.76f)))
                if (!qrUrl.isNullOrBlank()) {
                    Text(
                        text = qrUrl,
                        style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, color = Color.White.copy(alpha = 0.56f)),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TvModalPillButton(
                        text = "Done",
                        isPrimary = true,
                        onClick = dismiss,
                        modifier = Modifier.focusRequester(closeFocus)
                    )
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
    TvModalPillButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        isPrimary = isPrimary,
        enabled = enabled
    )
}

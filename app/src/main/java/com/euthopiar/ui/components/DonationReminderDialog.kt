package com.euthopiar.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.euthopiar.R
import com.euthopiar.data.common.DonationConfig
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.rememberWindowDimensions
import dev.chrisbanes.haze.HazeState

/**
 * 24-Hour Home Donation Reminder Popup unified on [TvModalGlassContainer].
 *
 * Preserves the monochrome QR showcase aesthetic with 0.75dp hairline dividers, >= 16sp
 * typography, 48dp CircleShape pill actions, non-focusable scrim gestures, and safe Back
 * handling with parent focus restoration.
 */
@Composable
fun DonationReminderDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    disableWindowBlur: Boolean = false
) {
    val context = LocalContext.current
    val isTv = rememberWindowDimensions().isTV
    val configuration = LocalConfiguration.current
    val scrollState = rememberScrollState()
    val focusRequester = remember { FocusRequester() }
    val maxDialogHeight = (configuration.screenHeightDp - 32).coerceAtLeast(200).dp

    TvModalGlassContainer(
        onDismissRequest = onDismiss,
        modifier = modifier,
        maxWidth = if (isTv) 440.dp else 380.dp,
        maxHeight = maxDialogHeight,
        horizontalMargin = 20.dp,
        verticalMargin = 16.dp,
        contentPadding = PaddingValues(0.dp),
        hazeState = hazeState,
        disableWindowBlur = disableWindowBlur,
        initialFocusRequester = focusRequester
    ) { dismiss ->
        val openDonationLink = {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(DonationConfig.BUY_ME_A_COFFEE_URL)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                try {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText("Buy Me a Coffee Link", DonationConfig.BUY_ME_A_COFFEE_URL)
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(context, "No browser found. Link copied to clipboard", Toast.LENGTH_LONG).show()
                } catch (_: Exception) {
                    Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
                }
            }
            dismiss()
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Enjoying Euthopiar?",
                    style = EuthopiarGlassTokens.HeaderTitle,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (isTv) {
                        "Scan QR code with your phone to support Euthopiar."
                    } else {
                        "Your contribution keeps the app free & open source."
                    },
                    style = AppTypography.bodyMedium.copy(
                        color = EuthopiarGlassTokens.TextWhiteMuted
                    ),
                    textAlign = TextAlign.Center
                )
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
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(
                            width = HairlineWidth,
                            color = Color.White.copy(alpha = 0.20f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.qr_donation),
                        contentDescription = "Buy Me a Coffee QR Code",
                        modifier = Modifier.size(144.dp)
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                if (isTv) {
                    TvModalPillButton(
                        text = "Maybe Later",
                        isPrimary = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        onClick = dismiss
                    )
                } else {
                    TvModalPillButton(
                        text = "Donate",
                        isPrimary = true,
                        leadingContent = { contentColor ->
                            Icon(
                                imageVector = LucideIcons.OpenInNew,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        onClick = openDonationLink
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    TvModalPillButton(
                        text = "Maybe Later",
                        isPrimary = false,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = dismiss
                    )
                }
            }
        }
    }
}

package com.euthopiar.ui.settings.tv

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Phonelink
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.euthopiar.tv.companion.QrCodeBitmapGenerator
import com.euthopiar.tv.ecosystem.PairedPhoneDevice
import com.euthopiar.tv.ecosystem.TvEcosystemCompanionManager
import com.euthopiar.tv.ecosystem.TvEcosystemUiState
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.theme.AppFontFamily
import kotlinx.coroutines.launch

@Composable
fun TvPhoneCompanionSettingsPane() {
    val context = LocalContext.current
    val manager = remember(context) { TvEcosystemCompanionManager.getInstance(context) }
    val state by manager.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val revokeAllFocus = remember { FocusRequester() }
    val regenPinFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) { manager.refreshNetworkState() }

    Column(modifier = Modifier.fillMaxWidth()) {
        TvSettingsSectionHeader("Mobile Companion", isFirst = true)
        TvSettingsToggleRow(
            title = "Phone Companion Mode",
            subtitle = if (state.enabled && state.isRunning) {
                "Discoverable on LAN as ${state.tvName} · Port ${state.port}"
            } else if (state.enabled) {
                state.errorMessage ?: "Starting LAN companion service..."
            } else {
                "Disabled — turn on to cast & control TV from Euthopiar Mobile"
            },
            checked = state.enabled,
            showDivider = false,
            onCheckedChange = { manager.setEnabled(it) }
        )

        TvSettingsSectionHeader("Pairing & Discovery")
        TvPhonePairingCard(
            state = state,
            regenPinFocus = regenPinFocus,
            revokeAllFocus = revokeAllFocus,
            onRegeneratePin = { manager.regeneratePin() },
            onRevokeAll = {
                manager.revokeAllDevices()
                scope.launch {
                    withFrameNanos { }
                    withFrameNanos { }
                    runCatching { regenPinFocus.requestFocus() }
                }
            }
        )

        TvSettingsSectionHeader("Paired Phones (${state.pairedDevices.size})")
        TvPairedDevicesSection(
            devices = state.pairedDevices,
            connectedNames = state.connectedDeviceNames,
            onRevokeDevice = { deviceId ->
                val wasLast = state.pairedDevices.size <= 1
                manager.revokeDevice(deviceId)
                if (wasLast) {
                    scope.launch {
                        withFrameNanos { }
                        withFrameNanos { }
                        runCatching { regenPinFocus.requestFocus() }
                    }
                }
            }
        )
    }
}

@Composable
private fun TvPhonePairingCard(
    state: TvEcosystemUiState,
    regenPinFocus: FocusRequester,
    revokeAllFocus: FocusRequester,
    onRegeneratePin: () -> Unit,
    onRevokeAll: () -> Unit
) {
    val masterFocus = LocalTvSettingsMasterFocusRequester.current
    val qrBitmap = remember(state.qrPayload) {
        if (state.qrPayload.isNotBlank()) QrCodeBitmapGenerator.generate(state.qrPayload, sizePx = 384) else null
    }
    val formattedPin = remember(state.pairingPin) {
        if (state.pairingPin.length == 6) "${state.pairingPin.take(3)} ${state.pairingPin.drop(3)}" else state.pairingPin
    }
    val endpointText = state.lanIp?.let { "$it:${state.port}" } ?: "No LAN IP"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TvCompanionStatusPill(state = state)
            TvPairingMetricBlock(label = "Pairing PIN", value = formattedPin, isLarge = true)
            TvPairingMetricBlock(label = "LAN Address", value = endpointText, isLarge = false)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                TvCompanionActionButton(
                    text = "Regenerate PIN",
                    onClick = onRegeneratePin,
                    modifier = Modifier
                        .focusRequester(regenPinFocus)
                        .focusProperties {
                            if (masterFocus != null) left = masterFocus
                            if (state.pairedDevices.isEmpty()) {
                                right = FocusRequester.Cancel
                                down = FocusRequester.Cancel
                            } else {
                                right = revokeAllFocus
                            }
                        }
                )
                if (state.pairedDevices.isNotEmpty()) {
                    TvCompanionActionButton(
                        text = "Revoke Paired Devices",
                        onClick = onRevokeAll,
                        modifier = Modifier
                            .focusRequester(revokeAllFocus)
                            .focusProperties {
                                left = regenPinFocus
                                right = FocusRequester.Cancel
                            }
                    )
                }
            }
        }
        TvPhonePairingQrColumn(qrBitmap = qrBitmap, enabled = state.enabled && state.isRunning)
    }
}

@Composable
private fun TvCompanionStatusPill(state: TvEcosystemUiState) {
    val connected = state.connectedDeviceNames
    val dotColor = when {
        connected.isNotEmpty() -> Color(0xFF4ADE80)
        state.enabled && state.isRunning -> Color.White.copy(alpha = 0.85f)
        else -> Color.White.copy(alpha = 0.35f)
    }
    val label = when {
        connected.isNotEmpty() -> "Connected · ${connected.joinToString(", ")}"
        state.enabled && state.isRunning -> "Listening on LAN · ${state.tvName}"
        else -> "Service Paused"
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
        Text(
            text = label,
            style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.88f)),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvPairingMetricBlock(
    label: String,
    value: String,
    isLarge: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = TextStyle(fontFamily = AppFontFamily, fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.56f))
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = if (isLarge) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = if (isLarge) 26.sp else 16.sp,
                fontFeatureSettings = "tnum",
                letterSpacing = if (isLarge) 1.sp else 0.sp,
                color = Color.White
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvPhonePairingQrColumn(
    qrBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    enabled: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .size(144.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (enabled && qrBitmap != null) Color.White else Color.White.copy(alpha = 0.06f))
                .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (enabled && qrBitmap != null) {
                Image(
                    bitmap = qrBitmap,
                    contentDescription = "Phone Companion Pairing QR",
                    filterQuality = FilterQuality.None,
                    modifier = Modifier.size(128.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Phonelink,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.40f),
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Text(
            text = "Scan to pair",
            style = TextStyle(fontFamily = AppFontFamily, fontSize = 12.sp, color = Color.White.copy(alpha = 0.56f))
        )
    }
}

@Composable
private fun TvPairedDevicesSection(
    devices: List<PairedPhoneDevice>,
    connectedNames: Set<String>,
    onRevokeDevice: (String) -> Unit
) {
    val masterFocus = LocalTvSettingsMasterFocusRequester.current
    if (devices.isEmpty()) {
        Text(
            text = "No phones paired yet. Open Euthopiar Mobile on the same Wi-Fi network, tap Cast to TV, and enter the PIN above.",
            style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.5.sp, lineHeight = 19.sp, color = Color.White.copy(alpha = 0.54f)),
            modifier = Modifier.padding(vertical = 8.dp)
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        devices.forEachIndexed { idx, device ->
            val isConnected = connectedNames.any { it.equals(device.deviceName, ignoreCase = true) }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(imageVector = Icons.Outlined.Phonelink, contentDescription = null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = device.deviceName, style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.5.sp, color = Color.White), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(text = if (isConnected) "Connected over WebSocket" else "Paired device", style = TextStyle(fontFamily = AppFontFamily, fontSize = 12.5.sp, color = if (isConnected) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.52f)))
                }
                TvCompanionActionButton(
                    text = "Revoke",
                    onClick = { onRevokeDevice(device.id) },
                    modifier = Modifier.focusProperties {
                        if (masterFocus != null) left = masterFocus
                        right = FocusRequester.Cancel
                    }
                )
            }
            if (idx < devices.lastIndex) {
                HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))
            }
        }
    }
}

@Composable
private fun TvCompanionActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(shape)
            .background(if (focused) Color.White else Color.White.copy(alpha = 0.09f), shape)
            .then(if (!focused) Modifier.border(0.5.dp, Color.White.copy(alpha = 0.16f), shape) else Modifier)
            .tvClickable(
                shape = shape,
                focusedScale = 1.02f,
                pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused = it },
                onClick = onClick
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 13.sp,
                color = if (focused) Color(0xFF0B0B0F) else Color.White
            ),
            maxLines = 1
        )
    }
}

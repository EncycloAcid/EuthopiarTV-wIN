package com.euthopiar.ui.settings.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.settings.models.SettingsSearchEntry
import com.euthopiar.ui.settings.search.searchTvSettings
import com.euthopiar.ui.theme.AppFontFamily
import kotlinx.coroutines.launch

private val TV_SETTINGS_QUICK_QUERIES = listOf(
    "4K Quality", "OLED Black", "Passthrough", "Subtitles",
    "Debrid", "Plugins", "Cache", "Updates"
)

private val TV_KIDS_RESTRICTED_QUICK_QUERIES = setOf("Debrid", "Plugins")

@Composable
fun TvSettingsSearchPane(
    query: String,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (TvSettingsCategory) -> Unit,
    isKids: Boolean = false
) {
    val masterFocus = LocalTvSettingsMasterFocusRequester.current
    val focusScope = rememberCoroutineScope()
    val triggerFocusRequester = remember { FocusRequester() }
    var showSearchInputModal by remember { mutableStateOf(false) }
    val results = remember(query, isKids) { searchTvSettings(query, isKids = isKids) }
    val quickQueryRows = remember(isKids) {
        val suggestions = if (isKids) {
            TV_SETTINGS_QUICK_QUERIES.filterNot { it in TV_KIDS_RESTRICTED_QUICK_QUERIES }
        } else {
            TV_SETTINGS_QUICK_QUERIES
        }
        suggestions.chunked(if (isKids) 3 else 4)
    }

    val restoreTriggerFocus: () -> Unit = {
        focusScope.launch {
            withFrameNanos { }
            withFrameNanos { }
            runCatching { triggerFocusRequester.requestFocus() }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TvSettingsSearchTriggerBar(
            query = query,
            masterFocus = masterFocus,
            triggerFocusRequester = triggerFocusRequester,
            onOpenKeyboard = { showSearchInputModal = true },
            onClear = {
                onQueryChange("")
                restoreTriggerFocus()
            }
        )

        if (query.isBlank()) {
            TvSettingsSectionHeader("Quick jumps")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quickQueryRows.forEach { rowQueries ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowQueries.forEachIndexed { colIdx, suggestion ->
                            TvQuickJumpCell(
                                label = suggestion,
                                onClick = { onQueryChange(suggestion) },
                                modifier = Modifier
                                    .weight(1f)
                                    .focusProperties {
                                        if (colIdx == 0 && masterFocus != null) left = masterFocus
                                        if (colIdx == rowQueries.lastIndex) right = FocusRequester.Cancel
                                    }
                            )
                        }
                    }
                }
            }
        } else if (results.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 36.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No TV settings found for \"$query\"",
                    style = TextStyle(fontFamily = AppFontFamily, fontSize = 15.sp, color = Color.White.copy(alpha = 0.56f))
                )
            }
        } else {
            TvSettingsSectionHeader("Results (${results.size})")
            results.forEachIndexed { idx, entry ->
                TvSettingsSearchResultRow(
                    entry = entry,
                    showDivider = idx < results.lastIndex,
                    onClick = { onSelectCategory(TvSettingsCategory.fromRoute(entry.page.route)) }
                )
            }
        }
    }

    if (showSearchInputModal) {
        TvSettingsTextInputDialog(
            title = "Search Settings",
            subtitle = if (isKids) {
                "Find playback, OLED theme, subtitles, cache, or update settings"
            } else {
                "Find playback, OLED theme, subtitles, Debrid, plugins, cache, or update settings"
            },
            initialValue = query,
            placeholder = "Search",
            confirmText = "Search",
            onConfirm = { newQ ->
                onQueryChange(newQ)
                showSearchInputModal = false
                restoreTriggerFocus()
            },
            onDismiss = {
                showSearchInputModal = false
                restoreTriggerFocus()
            }
        )
    }
}

@Composable
private fun TvQuickJumpCell(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val active = focused || (isDesktop && hovered)
    val shape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else RoundedCornerShape(10.dp)
    val bg = when {
        isDesktop -> if (active) com.euthopiar.ui.theme.LauncherStyle.SurfaceHover else com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated
        focused -> Color.White
        else -> Color.White.copy(alpha = 0.06f)
    }
    val inverted = !isDesktop && focused
    Box(
        modifier = modifier
            .height(if (isDesktop) 36.dp else 40.dp)
            .clip(shape)
            .background(bg, shape)
            .then(
                if (isDesktop) {
                    Modifier
                        .border(
                            1.dp,
                            if (active) com.euthopiar.ui.theme.LauncherStyle.BorderActive else com.euthopiar.ui.theme.LauncherStyle.BorderSubtle,
                            shape
                        )
                        .hoverable(interaction)
                } else {
                    Modifier
                }
            )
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
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                fontSize = if (isDesktop) 13.sp else 13.5.sp,
                color = if (inverted) Color(0xFF0B0B0F) else if (active) Color.White else Color.White.copy(alpha = 0.86f)
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvSettingsSearchTriggerBar(
    query: String,
    masterFocus: FocusRequester?,
    triggerFocusRequester: FocusRequester,
    onOpenKeyboard: () -> Unit,
    onClear: () -> Unit
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val active = focused || (isDesktop && hovered)
    val shape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else RoundedCornerShape(12.dp)
    val bg = when {
        isDesktop -> if (active) com.euthopiar.ui.theme.LauncherStyle.SurfaceHover else com.euthopiar.ui.theme.LauncherStyle.RailBackground
        focused -> Color.White
        else -> Color.White.copy(alpha = 0.06f)
    }
    val inverted = !isDesktop && focused

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(if (isDesktop) 42.dp else 46.dp)
                .clip(shape)
                .background(bg, shape)
                .then(
                    if (isDesktop) {
                        Modifier
                            .border(
                                1.dp,
                                if (active) com.euthopiar.ui.theme.LauncherStyle.BorderActive else com.euthopiar.ui.theme.LauncherStyle.BorderSubtle,
                                shape
                            )
                            .hoverable(interaction)
                    } else {
                        Modifier
                    }
                )
                .focusRequester(triggerFocusRequester)
                .focusProperties {
                    if (masterFocus != null) left = masterFocus
                    if (query.isBlank()) right = FocusRequester.Cancel
                }
                .tvClickable(
                    shape = shape,
                    focusedScale = 1.01f,
                    pressScale = 0.985f,
                    unfocusedBorderWidth = 0.dp,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderWidth = 0.dp,
                    focusedElevation = 0.dp,
                    onFocusChange = { focused = it },
                    onClick = onOpenKeyboard
                )
                .padding(horizontal = 14.dp)
                .testTag("tv_settings_search_trigger"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = if (inverted) Color(0xFF0B0B0F) else if (active) Color.White else Color.White.copy(alpha = 0.64f),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (query.isBlank()) (if (isDesktop) "Search settings…" else "Search TV settings") else query,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontWeight = if (query.isBlank()) FontWeight.Normal else FontWeight.Medium,
                    fontSize = if (isDesktop) 14.sp else 15.sp,
                    color = if (inverted) Color(0xFF0B0B0F) else if (query.isBlank()) Color.White.copy(alpha = 0.46f) else Color.White
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (query.isNotBlank()) {
            TvCompactIconButton(icon = Icons.Outlined.Close, contentDescription = "Clear search", onClick = onClear)
        }
    }
    Spacer(modifier = Modifier.height(2.dp))
}

@Composable
private fun TvSettingsSearchResultRow(
    entry: SettingsSearchEntry,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    TvSettingsActionRow(
        title = entry.title,
        subtitle = entry.description,
        valueText = entry.page.title,
        showDivider = showDivider,
        onClick = onClick
    )
}

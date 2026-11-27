package com.euthopiar.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.TextTertiary

private fun TextStyle.enforceMetaFloor(): TextStyle {
    val safeSize = if (fontSize.isSpecified && fontSize.value >= 14f) fontSize else 14.sp
    val safeLineHeight = if (lineHeight.isSpecified && lineHeight.value >= safeSize.value + 4f) {
        lineHeight
    } else {
        (safeSize.value + 4f).sp
    }
    val existingFeatures = fontFeatureSettings
    val mergedFeatures = when {
        existingFeatures.isNullOrBlank() -> "tnum"
        "tnum" in existingFeatures -> existingFeatures
        else -> "$existingFeatures, tnum"
    }
    return copy(
        fontSize = safeSize,
        lineHeight = safeLineHeight,
        fontFeatureSettings = mergedFeatures,
    )
}

/**
 * Standard bullet separator composable ("·") with normalized UTF-8 encoding.
 */
@Composable
fun Dot(
    modifier: Modifier = Modifier,
    style: TextStyle = AppTypography.metaCompact
) {
    val effectiveStyle = style.enforceMetaFloor()
    Text(
        text = "·",
        style = effectiveStyle,
        color = TextTertiary,
        modifier = modifier.padding(horizontal = Dimens.spacing4)
    )
}

/**
 * Shared metadata line joining up to three elements (e.g. Year, Rating, Runtime) with clean dot separators.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MetaLine(
    items: List<String>,
    modifier: Modifier = Modifier,
    style: TextStyle = AppTypography.metaCompact
) {
    val nonBlankItems = items.asSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .take(3)
        .toList()
    if (nonBlankItems.isEmpty()) return

    val effectiveStyle = style.enforceMetaFloor()

    FlowRow(
        verticalArrangement = Arrangement.Center,
        modifier = modifier
    ) {
        nonBlankItems.forEachIndexed { index, item ->
            if (index > 0) {
                Dot(style = effectiveStyle)
            }
            Text(
                text = item,
                style = effectiveStyle,
                color = TextTertiary
            )
        }
    }
}

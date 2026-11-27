package com.euthopiar.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.euthopiar.ui.theme.OverlayScrim
import com.euthopiar.ui.theme.ShapeL
import com.euthopiar.ui.theme.SurfaceMid
import com.euthopiar.ui.theme.TextSecondary
import com.euthopiar.ui.theme.rememberWindowDimensions
import dev.chrisbanes.haze.HazeState

/**
 * Adaptive modal sheet: renders a Material3 [ModalBottomSheet] on touch devices and a centered
 * [TvModalGlassContainer] on TV with KeyDown-armed Back handling and parent focus restoration.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun AppBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    maxWidth: Dp = 460.dp,
    hazeState: HazeState? = null,
    disableWindowBlur: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val isTv = rememberWindowDimensions().isTV
    if (isTv) {
        val configuration = LocalConfiguration.current
        val maxDialogHeight = (configuration.screenHeightDp - 40).coerceAtLeast(240).dp
        val sheetFocusRequester = remember { FocusRequester() }
        val scrollState = rememberScrollState()

        TvModalGlassContainer(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            maxWidth = maxWidth,
            maxHeight = maxDialogHeight,
            horizontalMargin = 24.dp,
            verticalMargin = 20.dp,
            contentPadding = PaddingValues(top = 24.dp),
            hazeState = hazeState,
            disableWindowBlur = disableWindowBlur,
            initialFocusRequester = sheetFocusRequester
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .focusRequester(sheetFocusRequester)
                    .focusRestorer()
                    .focusGroup(),
                content = content
            )
        }
        return
    }

    BackHandler(onBack = onDismissRequest)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = ShapeL,
        containerColor = SurfaceMid,
        scrimColor = OverlayScrim,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = TextSecondary.copy(alpha = 0.4f)
            )
        },
        content = content
    )
}

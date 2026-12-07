package com.euthopiar.ui.components

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.euthopiar.ui.navigation.NavChrome
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Enables left-click mouse drag-to-scroll with inertia fling on horizontal [ScrollableState]
 * containers (e.g. `LazyRow` movie carousels) on desktop.
 *
 * Compose Multiplatform Desktop's built-in `scrollable` intentionally ignores mouse drag gestures
 * (`PointerType.Mouse`), so clicking and dragging a movie row sideways otherwise does nothing and
 * triggers the card click on release.
 *
 * Listening on [PointerEventPass.Initial] lets normal clicks pass straight through to child cards
 * untouched, while once horizontal drag exceeds touch slop (`8.dp`) the move and release events
 * are consumed on `Initial` so child `clickable`/`tvClickable` cards cancel cleanly and never
 * misfire on release.
 */
fun Modifier.desktopHorizontalDragScroll(
    state: ScrollableState,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled || !NavChrome.desktopChrome) return@composed this

    val scope = rememberCoroutineScope()
    val flingBehavior = ScrollableDefaults.flingBehavior()
    val slopPx = with(LocalDensity.current) { 8.dp.toPx() }
    var flingJob by remember(state) { mutableStateOf<Job?>(null) }

    this.pointerInput(state, slopPx) {
        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial
            )
            if (down.type != PointerType.Mouse) return@awaitEachGesture
            if (!currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture

            // Catching a coasting row with a mouse press stops the fling immediately.
            flingJob?.cancel()
            flingJob = null

            val pointerId = down.id
            val startPos = down.position
            var prevPos = down.position
            var isDragging = false
            val velocityTracker = VelocityTracker()
            velocityTracker.addPosition(down.uptimeMillis, down.position)

            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break

                if (!change.pressed || !event.buttons.isPrimaryPressed) {
                    if (isDragging) {
                        change.consume()
                        val velocityX = velocityTracker.calculateVelocity().x
                        if (abs(velocityX) > 120f) {
                            flingJob?.cancel()
                            flingJob = scope.launch {
                                state.scroll(MutatePriority.UserInput) {
                                    with(flingBehavior) {
                                        performFling(-velocityX)
                                    }
                                }
                            }
                        }
                    }
                    break
                }

                val currentPos = change.position
                val totalDx = currentPos.x - startPos.x
                val totalDy = currentPos.y - startPos.y

                if (!isDragging) {
                    if (abs(totalDx) > slopPx && abs(totalDx) >= abs(totalDy) * 1.1f) {
                        isDragging = true
                        change.consume()
                        if (state.isScrollInProgress) {
                            scope.launch {
                                state.scroll(MutatePriority.UserInput) {}
                            }
                        }
                        val stepX = currentPos.x - prevPos.x
                        velocityTracker.addPosition(change.uptimeMillis, currentPos)
                        if (stepX != 0f) {
                            state.dispatchRawDelta(-stepX)
                        }
                        prevPos = currentPos
                    } else if (abs(totalDy) > slopPx && abs(totalDy) > abs(totalDx) * 1.2f) {
                        // Clearly a vertical drag — leave it untouched for vertical containers.
                        break
                    } else {
                        prevPos = currentPos
                    }
                } else {
                    change.consume()
                    val stepX = currentPos.x - prevPos.x
                    velocityTracker.addPosition(change.uptimeMillis, currentPos)
                    if (stepX != 0f) {
                        state.dispatchRawDelta(-stepX)
                    }
                    prevPos = currentPos
                }
            }
        }
    }
}

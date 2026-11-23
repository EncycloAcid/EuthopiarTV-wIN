package com.euthopiar.ui.util

import coil3.decode.DataSource
import coil3.request.ImageResult
import coil3.request.SuccessResult
import coil3.transition.CrossfadeTransition
import coil3.transition.Transition
import coil3.transition.TransitionTarget

/**
 * Crossfades ONLY on network loads.
 * Disk and Memory cache hits display instantly (0ms) without running crossfade transitions,
 * eliminating visual jank during rapid D-pad sweeps.
 */
class NetworkOnlyCrossfadeFactory(
    private val durationMillis: Int = 180
) : Transition.Factory {
    override fun create(target: TransitionTarget, result: ImageResult): Transition {
        if (result is SuccessResult && result.dataSource == DataSource.NETWORK) {
            return CrossfadeTransition(target, result, durationMillis)
        }
        return Transition.Factory.NONE.create(target, result)
    }
}

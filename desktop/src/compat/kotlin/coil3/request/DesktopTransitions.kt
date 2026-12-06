package coil3.request

import coil3.ImageLoader
import coil3.transition.Transition

/** Coil only animates transitions on Android; on desktop images appear without a crossfade. */
fun ImageLoader.Builder.transitionFactory(factory: Transition.Factory): ImageLoader.Builder = this
fun ImageRequest.Builder.transitionFactory(factory: Transition.Factory): ImageRequest.Builder = this

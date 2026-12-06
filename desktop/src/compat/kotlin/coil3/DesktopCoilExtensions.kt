package coil3

import coil3.request.ImageRequest
import coil3.transition.Transition

/** android.content.Context entry points of Coil, routed to the JVM platform context. */
val android.content.Context.imageLoader: ImageLoader get() = SingletonImageLoader.get(PlatformContext.INSTANCE)


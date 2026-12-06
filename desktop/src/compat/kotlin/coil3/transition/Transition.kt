package coil3.transition

import coil3.request.ImageResult

/** Coil's Android transition API. On desktop AsyncImage draws results directly, so these are inert. */
fun interface Transition {
    fun transition()

    fun interface Factory {
        fun create(target: TransitionTarget, result: ImageResult): Transition

        companion object {
            @JvmField val NONE: Factory = Factory { _, _ -> Transition { } }
        }
    }
}

interface TransitionTarget

class CrossfadeTransition @JvmOverloads constructor(
    private val target: TransitionTarget,
    private val result: ImageResult,
    val durationMillis: Int = 100,
    val preferExactIntrinsicSize: Boolean = false,
) : Transition {
    override fun transition() {}
}

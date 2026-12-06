package androidx.compose.ui.tooling.preview

@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.ANNOTATION_CLASS, AnnotationTarget.CLASS)
@Repeatable
annotation class Preview(
    val name: String = "", val group: String = "", val apiLevel: Int = -1, val widthDp: Int = -1, val heightDp: Int = -1,
    val locale: String = "", val fontScale: Float = 1f, val showSystemUi: Boolean = false, val showBackground: Boolean = false,
    val backgroundColor: Long = 0, val uiMode: Int = 0, val device: String = "", val wallpaper: Int = 0,
)
annotation class PreviewParameter(val provider: kotlin.reflect.KClass<*>, val limit: Int = Int.MAX_VALUE)

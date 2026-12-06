package androidx.activity.result

abstract class ActivityResultLauncher<I> {
    abstract fun launch(input: I)
    open fun unregister() {}
}
class ActivityResult(val resultCode: Int, val data: android.content.Intent?)

package androidx.annotation

import kotlin.reflect.KClass

@Retention(AnnotationRetention.BINARY)
annotation class OptIn(vararg val markerClass: KClass<out Annotation>)
@Retention(AnnotationRetention.SOURCE) annotation class RequiresApi(val value: Int = 1, val api: Int = 1)
@Retention(AnnotationRetention.SOURCE) annotation class Keep
@Retention(AnnotationRetention.SOURCE) annotation class MainThread
@Retention(AnnotationRetention.SOURCE) annotation class WorkerThread
@Retention(AnnotationRetention.SOURCE) annotation class UiThread
@Retention(AnnotationRetention.SOURCE) annotation class DrawableRes
@Retention(AnnotationRetention.SOURCE) annotation class StringRes
@Retention(AnnotationRetention.SOURCE) annotation class FontRes
@Retention(AnnotationRetention.SOURCE) annotation class ColorInt
@Retention(AnnotationRetention.SOURCE) annotation class IntRange(val from: Long = Long.MIN_VALUE, val to: Long = Long.MAX_VALUE)
@Retention(AnnotationRetention.SOURCE) annotation class FloatRange(val from: Double = Double.NEGATIVE_INFINITY, val to: Double = Double.POSITIVE_INFINITY)
@Retention(AnnotationRetention.SOURCE) annotation class VisibleForTesting(val otherwise: Int = 2)
@Retention(AnnotationRetention.SOURCE) annotation class CallSuper

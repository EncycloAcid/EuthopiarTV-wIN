package android.util

class TypedValue

class Rational(val numerator: Int, val denominator: Int) {
    fun toFloat(): Float = numerator.toFloat() / denominator
    fun toDouble(): Double = numerator.toDouble() / denominator
}
class Size(val width: Int, val height: Int)
class Pair<F, S>(@JvmField val first: F, @JvmField val second: S) { companion object { @JvmStatic fun <A, B> create(a: A, b: B) = Pair(a, b) } }

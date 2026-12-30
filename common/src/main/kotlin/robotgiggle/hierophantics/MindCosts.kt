package robotgiggle.hierophantics

import kotlin.math.exp

internal object MindCosts {
    fun discountExtension(previous: Int): Int = (6000 * exp((-previous / 12000).toDouble())).toInt()
}

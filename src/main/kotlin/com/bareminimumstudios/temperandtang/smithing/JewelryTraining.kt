package com.bareminimumstudios.temperandtang.smithing

/** Keep the original 0..90 scale. A single player tag saves the total and the final ring share together. */
data class JewelryTraining private constructor(val xp: Int, val rings: Int) {
    val level get() = 1 + xp / 10
    val necklaces get() = (xp - 70).coerceAtLeast(0) - rings
    val encoded get() = if (xp in 71..89) "$xp.$rings" else xp.toString()

    companion object {
        fun read(value: String?): JewelryTraining {
            val xp = value?.substringBefore('.')?.toIntOrNull()?.coerceIn(0, 90) ?: 0
            val advanced = (xp - 70).coerceAtLeast(0)
            // Existing saves did not distinguish rings from necklaces. Credit prior progress equally.
            val rings = value?.substringAfter('.', "")?.toIntOrNull() ?: (advanced / 2)
            return JewelryTraining(xp, rings.coerceIn(maxOf(0, advanced - 10), minOf(10, advanced)))
        }

        fun cuttingGain(xp: Int, grade: Int, resistance: Int): Int {
            if (xp !in 0..89 || grade !in 2..5) return 0
            if (xp >= 40 && (grade < 3 || resistance < 1)) return 0
            if (xp >= 70 && (grade < 4 || resistance < 2)) return 0
            val gain = if (grade == 5) 2 else 1
            val bonus = if (grade == 5 && resistance >= 3) 1 else 0
            return minOf(gain + bonus, cap(xp) - xp)
        }

        private fun cap(xp: Int) = when {
            xp < 40 -> 40
            xp < 70 -> 70
            else -> 90
        }
    }

    fun set(grade: Int, style: Int, ring: Boolean): JewelryTraining {
        if (xp == 90 || grade !in 2..5) return this
        val gain = if (grade == 5) 2 else 1
        if (xp < 40) return JewelryTraining(minOf(40, xp + gain), 0)
        if (style != 1 || grade < 3) return this
        if (xp < 70) return JewelryTraining(minOf(70, xp + gain), 0)
        if (grade < 4) return this
        if ((if (ring) rings else necklaces) >= 10) return this
        return JewelryTraining(xp + 1, if (ring) rings + 1 else rings)
    }
}

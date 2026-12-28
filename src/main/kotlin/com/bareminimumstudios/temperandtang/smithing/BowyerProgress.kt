package com.bareminimumstudios.temperandtang.smithing

/** Existing player tags store total points, ten per level. */
object BowyerProgress {
    const val MAX_XP = 90
    enum class Work { BOW, CROSSBOW, ARROWS, REFINE }
    fun level(xp: Int) = 1 + xp.coerceIn(0, MAX_XP) / 10

    fun award(work: Work, quality: Int, xp: Int, sets: Int, creative: Boolean, frameLevel: Int = 1): Int {
        if (creative || quality < 60 || xp !in 0 until MAX_XP) return 0
        val precise = quality >= 85
        val gain = when (work) {
            Work.ARROWS -> if (sets >= 4 && precise && xp < 20) 1 else 0
            Work.REFINE -> if (precise && xp < 40) 1 else 0
            Work.BOW, Work.CROSSBOW -> when {
                xp >= 60 -> if (frameLevel >= 5 && precise) (if (quality >= 95) 2 else 1) else 0
                xp >= 40 -> if (precise) (if (frameLevel >= 3) 2 else 1) else 0
                !precise -> 1
                work == Work.CROSSBOW && quality >= 95 -> 3
                else -> 2
            }
        }
        val cap = if (xp < 40) 40 else if (xp < 60) 60 else MAX_XP
        return minOf(gain, cap - xp)
    }

    // Only called after the station has accepted the score and consumed the fitting.
    fun fittingAward(requiredLevel: Int, quality: Int, xp: Int, creative: Boolean): Int {
        if (creative || xp !in 0 until MAX_XP || requiredLevel !in 2..10) return 0
        val ahead = level(xp) - requiredLevel
        if (ahead !in 0..1) return 0
        return minOf(MAX_XP - xp, if (ahead == 0 && quality >= 95) 2 else 1)
    }

    fun power(level: Int, refit: Boolean): Double {
        val mastery = .40 + (level.coerceIn(1, 10) - 1) / 15.0
        return if (refit) mastery * .75 else mastery
    }
}

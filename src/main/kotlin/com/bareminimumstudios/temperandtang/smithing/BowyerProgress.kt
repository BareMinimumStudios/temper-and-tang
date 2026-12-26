package com.bareminimumstudios.temperandtang.smithing

/** Existing player tags store total points, ten per level. */
object BowyerProgress {
    const val MAX_XP = 90
    enum class Work { BOW, CROSSBOW, ARROWS, REFINE }
    fun level(xp: Int) = 1 + xp.coerceIn(0, MAX_XP) / 10

    fun award(work: Work, quality: Int, xp: Int, sets: Int, creative: Boolean): Int {
        if (creative || quality < 60 || xp !in 0 until MAX_XP) return 0
        val precise = quality >= 85
        val gain = when (work) {
            Work.ARROWS -> if (sets >= 4 && precise && xp < 20) 1 else 0
            Work.REFINE -> if (precise && xp < 40) 1 else 0
            Work.BOW -> when {
                xp >= 40 -> if (precise) 1 else 0
                precise -> 3
                else -> 1
            }
            Work.CROSSBOW -> when {
                xp >= 60 -> if (precise) 2 else 0
                precise -> 4
                else -> 2
            }
        }
        return minOf(gain, MAX_XP - xp)
    }

    fun power(level: Int, refit: Boolean): Double {
        val mastery = .40 + (level.coerceIn(1, 10) - 1) / 15.0
        return if (refit) mastery * .75 else mastery
    }
}

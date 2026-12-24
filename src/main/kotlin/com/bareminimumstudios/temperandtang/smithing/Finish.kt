package com.bareminimumstudios.temperandtang.smithing

import kotlin.math.roundToInt

enum class FinishSlot(val key: String) {
    GEOMETRY("geometry"), TREATMENT("treatment"), FITTINGS("fittings")
}

enum class Finish(val key: String, val slot: FinishSlot, val supply: String, val ranks: Int) {
    TEMPERED("tempered", FinishSlot.TREATMENT, "tempering_compound", 3),
    KEEN("keen", FinishSlot.GEOMETRY, "honing_compound", 5),
    WEIGHTED("weighted", FinishSlot.FITTINGS, "balance_weight", 2),
    LIGHTENED("lightened", FinishSlot.FITTINGS, "lightweight_grip", 1),
    OPTIMIZED("optimized", FinishSlot.GEOMETRY, "cut_lapis", 5),
    PLATED("plated", FinishSlot.TREATMENT, "steel_nugget", 4),
    CUSHIONED("cushioned", FinishSlot.FITTINGS, "leather", 4);

    val basic get() = this in basicFinishes
    companion object {
        val basicFinishes = listOf(TEMPERED, KEEN, WEIGHTED, LIGHTENED)
        fun fromKey(key: String): Finish? = entries.firstOrNull { it.key == key }
    }
}

data class FinishStep(val finish: Finish, val rank: Int) {
    init { require(rank in 1..finish.ranks) }
    val numeral get() = if (finish.ranks == 1) "" else listOf("", " I", " II", " III", " IV", " V")[rank]
    // Shorter tracks reach their final technique at a comparable skill level.
    private val difficulty get() = when (finish.ranks) {
        2 -> if (rank == 2) 3 else 0
        3 -> (rank - 1) * 2
        4 -> if (rank == 4) 4 else rank - 1
        else -> rank - 1
    }
    val level get() = when (difficulty) { 0 -> if (finish.basic) 0 else 1; 1 -> 2; 2 -> 5; 3 -> 8; else -> 10 }
    val accuracy get() = when (difficulty) { 0 -> if (finish.basic) 0 else 55; 1 -> 65; 2 -> 75; 3 -> 85; else -> 95 }
    val quality get() = when (difficulty) {
        0 -> if (finish.basic) null else CraftGrade.ROUGH
        1 -> CraftGrade.SERVICEABLE
        2 -> CraftGrade.FINE
        else -> CraftGrade.SUPERIOR
    }
    fun qualifies(score: Double) = score.isFinite() && score in 0.0..1.0 && score >= accuracy / 100.0
}

data class FinishBalance(
    val temperedDurability: Double = 0.15,
    val keenDamage: Double = 0.05,
    val keenDurabilityCost: Double = 0.10,
    val weightedDamage: Double = 0.10,
    val weightedSpeedCost: Double = 0.05,
    val lightenedSpeed: Double = 0.05,
    val lightenedDurabilityCost: Double = 0.10,
)

data class FinishEffect(val damage: Double = 0.0, val speed: Double = 0.0, val durability: Double = 0.0)

object FinishRules {
    fun effect(finish: Finish, balance: FinishBalance = FinishBalance()): FinishEffect {
        fun safe(value: Double) = if (value.isFinite()) value.coerceIn(0.0, 1.0) else 0.0
        return when (finish) {
            Finish.OPTIMIZED -> FinishEffect(durability = -.04)
            Finish.PLATED -> FinishEffect()
            Finish.CUSHIONED -> FinishEffect()
            Finish.TEMPERED -> FinishEffect(durability = safe(balance.temperedDurability))
            Finish.KEEN -> FinishEffect(damage = safe(balance.keenDamage), durability = -safe(balance.keenDurabilityCost))
            Finish.WEIGHTED -> FinishEffect(damage = safe(balance.weightedDamage), speed = -safe(balance.weightedSpeedCost))
            Finish.LIGHTENED -> FinishEffect(speed = safe(balance.lightenedSpeed), durability = -safe(balance.lightenedDurabilityCost))
        }
    }
    fun maximumDurability(base: Int, effect: FinishEffect): Int =
        (base.toDouble().coerceAtLeast(1.0) * (1.0 + effect.durability.coerceIn(-0.9, 1.0)))
            .coerceIn(1.0, Int.MAX_VALUE.toDouble()).roundToInt()
}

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
    CUSHIONED("cushioned", FinishSlot.FITTINGS, "leather", 4),
    PRECISION_DRESSING("precision_dressing", FinishSlot.GEOMETRY, "cut_emerald", 3),
    BEVELED_EDGE("beveled_edge", FinishSlot.GEOMETRY, "prismarine_shard", 3),
    HARDENED_POINT("hardened_point", FinishSlot.GEOMETRY, "netherite_scrap", 4),
    REFRACTORY_LINING("refractory_lining", FinishSlot.TREATMENT, "magma_cream", 4),
    SHOCK_PADDING("shock_padding", FinishSlot.TREATMENT, "white_wool", 4),
    ANGLED_PLATING("angled_plating", FinishSlot.TREATMENT, "iron_bars", 4),
    SPIKED_PLATING("spiked_plating", FinishSlot.TREATMENT, "iron_nugget", 3),
    DIVING_APPARATUS("diving_apparatus", FinishSlot.FITTINGS, "cut_nacre", 3),
    DIVERS_VISOR("divers_visor", FinishSlot.FITTINGS, "cut_coral", 1),
    HYDRODYNAMIC_FINS("hydrodynamic_fins", FinishSlot.FITTINGS, "cut_prismarine", 3),
    SILENT_STITCHING("silent_stitching", FinishSlot.FITTINGS, "rabbit_hide", 3),
    INSULATED_SOLES("insulated_soles", FinishSlot.FITTINGS, "packed_ice", 2),
    REINFORCED_TREADS("reinforced_treads", FinishSlot.FITTINGS, "soul_soil", 3),
    REBOUND_HEAD("rebound_head", FinishSlot.FITTINGS, "wind_charge", 3),
    RATCHET_LOCK("ratchet_lock", FinishSlot.FITTINGS, "tripwire_hook", 3);

    val specialized get() = this !in basicFinishes && this != OPTIMIZED && this != PLATED && this != CUSHIONED
    val basic get() = this in basicFinishes
    companion object {
        val basicFinishes = listOf(TEMPERED, KEEN, WEIGHTED, LIGHTENED)
        fun fromKey(key: String): Finish? = entries.firstOrNull { it.key == key }
    }
}

data class FinishStep(val finish: Finish, val rank: Int) {
    init { require(rank in 1..finish.ranks) }
    val starter get() = rank == 1 && (finish.basic || finish == Finish.PLATED || finish == Finish.CUSHIONED)
    fun beats(score: Double, previous: Double?) = qualifies(score) && (previous == null || score > previous)
    val numeral get() = if (finish.ranks == 1) "" else listOf("", " I", " II", " III", " IV", " V")[rank]
    // Shorter tracks reach their final technique at a comparable skill level.
    val bowQuality get() = if (finish == Finish.RATCHET_LOCK) 45 + 15 * rank else 0
    val gemGrade get() = when {
        finish == Finish.OPTIMIZED -> rank
        finish == Finish.DIVERS_VISOR -> 4
        finish.supply.startsWith("cut_") -> rank + 2
        else -> 0
    }
    private val difficulty get() = if (finish.specialized) when (finish.ranks) {
        1 -> 2
        2 -> rank * 2
        3 -> when (rank) { 1 -> 1; 2 -> 2; else -> 4 }
        else -> rank
    } else when (finish.ranks) {
        2 -> if (rank == 2) 3 else 0
        3 -> (rank - 1) * 2
        4 -> if (rank == 4) 4 else rank - 1
        else -> rank - 1
    }
    val level get() = when (difficulty) { 0 -> if (starter) 0 else 1; 1 -> 2; 2 -> 5; 3 -> 8; else -> 10 }
    val accuracy get() = when (difficulty) { 0 -> if (starter) 45 else 55; 1 -> 65; 2 -> if (finish.specialized) 80 else 75; 3 -> 85; else -> 95 }
    val quality get() = when (difficulty) {
        0 -> if (starter) null else CraftGrade.ROUGH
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
    val lightenedSpeed: Double = 0.04,
    val lightenedDurabilityCost: Double = 0.0,
)

data class FinishEffect(val damage: Double = 0.0, val speed: Double = 0.0, val durability: Double = 0.0)

object FinishRules {
    fun effect(finish: Finish, balance: FinishBalance = FinishBalance()): FinishEffect {
        fun safe(value: Double) = if (value.isFinite()) value.coerceIn(0.0, 1.0) else 0.0
        return when (finish) {
            Finish.OPTIMIZED -> FinishEffect(durability = -.04)
            Finish.TEMPERED -> FinishEffect(durability = safe(balance.temperedDurability))
            Finish.KEEN -> FinishEffect(damage = safe(balance.keenDamage), durability = -safe(balance.keenDurabilityCost))
            Finish.WEIGHTED -> FinishEffect(damage = safe(balance.weightedDamage), speed = -safe(balance.weightedSpeedCost))
            Finish.LIGHTENED -> FinishEffect(speed = safe(balance.lightenedSpeed), durability = -safe(balance.lightenedDurabilityCost))
            else -> FinishEffect()
        }
    }
    // Rank I uses a fraction of the configured advanced bonus. Higher ranks replace it.
    fun effect(step: FinishStep, balance: FinishBalance = FinishBalance()): FinishEffect {
        val full = effect(step.finish, balance)
        if (!step.starter) return full
        return when (step.finish) {
            Finish.TEMPERED -> FinishEffect(durability = full.durability * 8 / 15)
            Finish.KEEN -> FinishEffect(damage = full.damage * .6)
            Finish.WEIGHTED -> FinishEffect(damage = full.damage * .5, speed = full.speed * .6)
            else -> full
        }
    }
    fun maximumDurability(base: Int, effect: FinishEffect): Int =
        (base.toDouble().coerceAtLeast(1.0) * (1.0 + effect.durability.coerceIn(-0.9, 1.0)))
            .coerceIn(1.0, Int.MAX_VALUE.toDouble()).roundToInt()
}

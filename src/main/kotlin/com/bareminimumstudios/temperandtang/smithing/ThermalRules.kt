package com.bareminimumstudios.temperandtang.smithing

import kotlin.math.abs

/** Pure rules shared by the server stations and verification fixtures. */
object ThermalRules {
    /** The configured base is the time to bring one iron ingot to working heat. */
    fun heatPerItem(material: ForgeMaterial, baseTicks: Int): Int {
        val percent = when (material) {
            ForgeMaterial.TIN -> 50
            ForgeMaterial.GOLD -> 60
            ForgeMaterial.SILVER -> 70
            ForgeMaterial.COPPER -> 80
            ForgeMaterial.BRONZE -> 90
            ForgeMaterial.IRON, ForgeMaterial.NEUTRAL -> 100
            ForgeMaterial.STEEL -> 150
            ForgeMaterial.DIAMOND -> 200
            ForgeMaterial.NETHERITE -> 250
        }
        return (baseTicks * percent / 100).coerceAtLeast(1)
    }

    fun heatingTicks(perItem: Int, count: Int): Int = (perItem.toLong().coerceAtLeast(1) * count.coerceIn(1, 8)).coerceAtMost(96000).toInt()
    fun coalCost(ticks: Int): Int = ((ticks.toLong().coerceAtLeast(1) + 1599) / 1600).toInt()
    fun cleanBeat(tick: Long, origin: Long, period: Int, window: Int): Boolean {
        if (tick < origin) return false
        val cycle = period.coerceIn(16, 60)
        val phase = ((tick - origin) % cycle).toInt()
        return abs(phase - cycle / 2) <= window.coerceIn(1, 4)
    }
}

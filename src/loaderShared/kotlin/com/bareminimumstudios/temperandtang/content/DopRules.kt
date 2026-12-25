package com.bareminimumstudios.temperandtang.content

import kotlin.math.abs
import com.bareminimumstudios.temperandtang.smithing.DopMotion

internal object DopRules {
    const val LEAD=4
    const val TOTAL=52
    const val LIMIT=DopMotion.LIMIT
    // Resistance moves the guide. Fragility determines how steady the contact must be.
    data class Stone(val resistance: Int, val clean: Int, val precise: Int, val release: Int)
    private val stones = mapOf(
        "lapis" to Stone(0, 76, 94, 4),
        "amber" to Stone(0, 78, 95, 3),
        "quartz" to Stone(1, 79, 95, 3),
        "nacre" to Stone(1, 81, 96, 2),
        "amethyst" to Stone(2, 80, 96, 3),
        "coral" to Stone(2, 84, 97, 2),
        "prismarine" to Stone(3, 82, 96, 3),
        "emerald" to Stone(3, 85, 97, 2),
        "ender_pearl" to Stone(4, 86, 97, 2),
        "diamond" to Stone(4, 88, 98, 2)
    )
    fun stone(name: String) = stones.getValue(name)
    private fun hardness(c: Lapidary.Cut) = stone(c.stone).resistance
    fun depth(c:Lapidary.Cut)=31+2*hardness(c)-c.step*2+(c.seed%3-1)*2
    fun band(c: Lapidary.Cut) = (stone(c.stone).release - if (c.step >= 2) 1 else 0).coerceAtLeast(1)
    fun percent(good:Int,count:Int)=good*100/count.coerceAtLeast(1)
    fun goal(c:Lapidary.Cut,tick:Float):Float {
        val progress = (tick - LEAD) / depth(c)
        return DopMotion.goal(c.target, c.step, c.grain, hardness(c), progress)
    }
    fun tolerance(c:Lapidary.Cut,level:Int)=6.0f-.68f*hardness(c)-.29f*c.step+(level.coerceIn(1,10)-1)*.075f
    fun aligned(c:Lapidary.Cut,tick:Float,value:Float,level:Int)=abs(value-goal(c,tick))<=tolerance(c,level)
}

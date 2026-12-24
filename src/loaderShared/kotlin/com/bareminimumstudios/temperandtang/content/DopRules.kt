package com.bareminimumstudios.temperandtang.content

import kotlin.math.abs
import kotlin.math.sin

internal object DopRules {
    const val LEAD=4
    const val TOTAL=52
    const val LIMIT=38f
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
        val section=c.target
        val amount=when(section){0->26f;1->9f;2->11f;else->25f}
        val sign=if(section<2)-1f else 1f
        val t=((tick-LEAD)/depth(c)).coerceIn(0f,1f)
        val sweep=t*t*(3f-2f*t)
        val offset=if(section==0 || section==3)-1 else 1
        val profile=(c.grain shr (c.step*3)) and 7
        val phase=(profile%4)*1.5707963f
        val pull=(3.25f+.96f*hardness(c)+.46f*c.step)
        val drift=sin(t*3.1415927f)*sin(t*(if(profile<4)8.5f else 10.7f)+phase)
        return (sign*(amount+offset*(13f+1.4f*c.step)*sweep)+drift*pull).coerceIn(-35f,35f)
    }
    fun tolerance(c:Lapidary.Cut,level:Int)=6.0f-.68f*hardness(c)-.29f*c.step+(level.coerceIn(1,10)-1)*.075f
    fun aligned(c:Lapidary.Cut,tick:Float,value:Float,level:Int)=abs(value-goal(c,tick))<=tolerance(c,level)
}

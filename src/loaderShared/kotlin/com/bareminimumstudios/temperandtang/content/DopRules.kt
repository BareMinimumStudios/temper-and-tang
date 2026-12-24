package com.bareminimumstudios.temperandtang.content

import kotlin.math.abs
import kotlin.math.sin

internal object DopRules {
    const val LEAD=4
    const val TOTAL=52
    const val LIMIT=38f
    private fun hardness(c:Lapidary.Cut)=when(c.stone) {
        "lapis", "amber" -> 0
        "quartz", "nacre" -> 1
        "amethyst", "coral" -> 2
        "emerald", "prismarine" -> 3
        else->4
    }
    fun depth(c:Lapidary.Cut)=31+2*hardness(c)-c.step*2+(c.seed%3-1)*2
    fun band(c:Lapidary.Cut)=when {
        hardness(c)+c.step>=5 -> 2
        hardness(c)+c.step>=2 -> 3
        else -> 4
    }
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
        val pull=(2.8f+.89f*hardness(c)+.46f*c.step)
        val drift=sin(t*3.1415927f)*sin(t*(if(profile<4)8.5f else 10.7f)+phase)
        return (sign*(amount+offset*(13f+1.4f*c.step)*sweep)+drift*pull).coerceIn(-35f,35f)
    }
    fun tolerance(c:Lapidary.Cut,level:Int)=6.6f-.69f*hardness(c)-.32f*c.step+(level.coerceIn(1,10)-1)*.075f
    fun aligned(c:Lapidary.Cut,tick:Float,value:Float,level:Int)=abs(value-goal(c,tick))<=tolerance(c,level)
}

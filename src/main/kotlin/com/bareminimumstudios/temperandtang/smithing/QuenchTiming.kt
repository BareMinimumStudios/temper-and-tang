package com.bareminimumstudios.temperandtang.smithing

/** A clean lift saves time only. Auto-lift never changes grade, consumes more
 * water, or strands a job when the smith leaves. All times are server ticks. */
data class QuenchTiming(val duration:Int, val lift:IntRange) {
    companion object {
        fun forMetal(material:ForgeMaterial,base:Int,scale:Boolean):QuenchTiming {
            val tier = if(!scale)1 else when(material) {
                ForgeMaterial.COPPER,ForgeMaterial.GOLD,ForgeMaterial.SILVER,ForgeMaterial.TIN -> 0
                ForgeMaterial.STEEL -> 2
                ForgeMaterial.DIAMOND,ForgeMaterial.NETHERITE -> 3
                else -> 1
            }
            val duration = (base + (tier-1)*4).coerceIn(10,208)
            // Leave enough time to recognise the cue, then lift clear of the water.
            // Very short custom dips keep the original automatic finish.
            val last = duration*72/100
            val start = (last - (11-tier)).coerceAtLeast(10)
            return QuenchTiming(duration, if (last-start>=7) start..last else IntRange.EMPTY)
        }
    }
}

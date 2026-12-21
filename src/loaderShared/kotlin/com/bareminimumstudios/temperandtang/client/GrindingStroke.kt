package com.bareminimumstudios.temperandtang.client

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance
import net.minecraft.core.BlockPos
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.RandomSource
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** One non-looping scrape. Overlap the next sample before the quiet tail. */
internal class GrindingStroke(pos: BlockPos, random: RandomSource, step: Int, polishing: Boolean) :
    AbstractTickableSoundInstance(SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, random) {
    private val gain = if (polishing) .12f else .18f
    private var age = 0
    private var release = 0
    private var releaseGain = 0f

    init {
        x = pos.x + .5
        y = pos.y + .5
        z = pos.z + .5
        pitch = if (polishing) 1.32f else 1.05f + step * .04f
        volume = gain * .22f
    }

    // SoundManager resolves the variant on play. Keep one pitch for the entire pass.
    fun handoffTicks(): Int {
        val ticks = when (sound?.location?.path?.substringAfterLast('/')) {
            "grindstone1" -> 8
            "grindstone3" -> 14
            else -> 10
        }
        return (ticks / pitch).roundToInt() - FADE
    }

    fun fadeOut() {
        if (release != 0) return
        releaseGain = volume
        release = FADE
    }

    override fun tick() {
        if (release > 0) {
            release--
            volume = releaseGain * sqrt(release.toFloat() / FADE)
            if (release == 0) stop()
        } else if (age < FADE) {
            age++
            volume = gain * sqrt(age.toFloat() / FADE)
        }
    }

    private companion object {
        const val FADE = 3
    }
}

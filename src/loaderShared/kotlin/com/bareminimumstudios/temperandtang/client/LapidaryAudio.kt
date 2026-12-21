package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.sounds.SoundEvent

/** Contact sounds are local to the focused bench. Short tails let a lifted stone fall quiet. */
internal class LapidaryAudio {
    private var nextWheel = 0.0
    private var nextContact = 0.0
    private var polishing = false

    fun update(view: StationView, now: Double, spinning: Boolean, contact: Boolean,
               polish: Boolean, aligned: Boolean) {
        if (spinning && now >= nextWheel) {
            view.playSound(wheel, "wheel", .16f, 1f)
            nextWheel = now + 1.0
        }
        if (!contact) {
            nextContact = 0.0
            return
        }
        if (now >= nextContact || polish != polishing) {
            polishing = polish
            val pitch = if (aligned) 1.02f else .92f
            view.playSound(if (polish) cloth else grit, "wheel", if (aligned) .34f else .42f, pitch)
            nextContact = now + .37 / pitch
        }
    }

    companion object {
        private val wheel = SoundEvent.createVariableRangeEvent(TemperAndTang.id("lapidary_wheel"))
        private val grit = SoundEvent.createVariableRangeEvent(TemperAndTang.id("lapidary_grind"))
        val cloth = SoundEvent.createVariableRangeEvent(TemperAndTang.id("lapidary_polish"))
    }
}

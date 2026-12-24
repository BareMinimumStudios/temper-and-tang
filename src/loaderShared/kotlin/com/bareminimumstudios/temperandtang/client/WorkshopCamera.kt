package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.client.Minecraft
import kotlin.math.exp

/** One damped translation per active station. Preserve the authored viewing angle. */
internal class WorkshopCamera {
    companion object {
        val steady get() = TemperAndTang.config.reducedStationMotion.get() ||
            Minecraft.getInstance().options.fovEffectScale().get() == 0.0
    }

    private var position = 0f

    fun follow(view: StationView, dt: Float, progress: Float, distance: Float, lift: Float = 0f) {
        if (progress <= 0f && position == 0f) return
        val target = if (steady || !view.isFocused || PatternPicker.active != null) 0f else progress.coerceIn(0f, 1f)
        position += (target - position) * (1f - exp(-dt.coerceIn(0f, .1f) * 9f))
        if (target == 0f && position < .001f) position = 0f
        view.moveCamera(0f, lift * position, distance * position)
    }
}

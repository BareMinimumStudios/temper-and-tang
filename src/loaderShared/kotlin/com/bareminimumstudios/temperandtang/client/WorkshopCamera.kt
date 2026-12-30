package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.client.Minecraft
import kotlin.math.abs
import kotlin.math.exp

/** Track the tool without changing the authored angle. No camera shake or frame-based lerps. */
internal class WorkshopCamera {
    companion object {
        val steady get() = TemperAndTang.config.reducedStationMotion.get() ||
            Minecraft.getInstance().options.fovEffectScale().get() == 0.0
    }

    private val horizontal = Axis()
    private val vertical = Axis()
    private val depth = Axis()

    // Exact critically damped spring, with separate velocity on each axis.
    private class Axis {
        var position = 0f
        private var speed = 0f
        fun follow(to: Float, dt: Float, decay: Float) {
            val displacement = position - to
            val impulse = (speed + 12f * displacement) * dt
            position = to + (displacement + impulse) * decay
            speed = (speed - 12f * impulse) * decay
            if (abs(position - to) < .001f && abs(speed) < .005f) {
                speed = 0f
                position = to
            }
        }
    }

    fun follow(view: StationView, dt: Float, progress: Float, distance: Float, lift: Float = 0f, pan: Float = 0f) {
        if (progress <= 0f && depth.position == 0f && horizontal.position == 0f && vertical.position == 0f) return
        val focus = if (steady || !view.isFocused || PatternPicker.active != null) 0f else progress.coerceIn(0f, 1f)
        val step = dt.coerceIn(0f, .1f)
        val decay = exp(-12f * step)
        horizontal.follow(pan * focus, step, decay)
        vertical.follow(lift * focus, step, decay)
        depth.follow(distance * focus, step, decay)
        if (view.isFocused) view.moveCamera(horizontal.position, vertical.position, depth.position)
    }
}

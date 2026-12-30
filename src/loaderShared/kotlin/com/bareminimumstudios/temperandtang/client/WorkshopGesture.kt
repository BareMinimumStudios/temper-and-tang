package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.nbt.CompoundTag

/** Cosmetic, station-local pointer samples. They never trigger a control or a transaction. */
internal class WorkshopGesture {
    private var next = -1L
    private var active = false
    private var last = -100L
    var x = 0
        private set
    var y = 0
        private set
    var mode = 0
        private set

    fun share(view: StationView, action: Int, x: Int, y: Int) {
        val now = view.level().gameTime
        if (!view.isFocused || now < next || action == 0 && !active) return
        next = now + 2
        active = action != 0
        view.shareEffect(effect, "", CompoundTag().apply {
            putInt("mode", action)
            putInt("x", x)
            putInt("y", y)
        })
    }

    fun receive(view: StationView, id: ResourceLocation, data: CompoundTag) {
        if (id != effect || view.isFocused || !view.isInUse) return
        last = view.level().gameTime
        x = data.intOrZero("x").coerceIn(-1000, 1000)
        y = data.intOrZero("y").coerceIn(-1000, 1000)
        mode = data.intOrZero("mode").coerceIn(0, 3)
    }

    fun current(view: StationView) = if (!view.isFocused && view.isInUse &&
        view.level().gameTime - last in 0..7) mode else 0

    private companion object {
        val effect = TemperAndTang.id("workshop_motion")
    }
}

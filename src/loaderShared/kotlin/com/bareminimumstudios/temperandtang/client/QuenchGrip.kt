package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.smithing.ThermalState
import com.bareminimumstudios.temperandtang.smithing.HotMetalHandling
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import com.bareminimumstudios.temperandtang.station.ThermalStations
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.client.Minecraft
import net.minecraft.nbt.CompoundTag
import org.joml.Vector3f
import kotlin.math.abs

/** A grab previews the existing tong path. The server still owns the workpiece and the water. */
internal class QuenchGrip {
    companion object {
        var current: QuenchGrip? = null
            private set
    }

    private var station: StationView? = null
    var overWater = false
        private set
    var held = false
        private set
    var depth = 0f
        private set
    private fun inWater(p: Vector3f?) = p != null && p.x in 4f..11.8f && p.z in 4f..12f
    private var filling = false
    private var captured = false
    private var originX = 0f
    private var awaiting = 0f
    private var phase = 0f
    val occupied get() = held || awaiting > 0f || phase > 0f

    fun close() {
        if (current === this) current = null
        station = null
        captured = false
        depth = 0f
        overWater = false
        held = false
        awaiting = 0f
        phase = 0f
    }

    private fun ready(view: StationView): Boolean {
        if (filling || !view.isFocused || PatternPicker.active != null) return false
        if (Minecraft.getInstance().player?.containerMenu?.carried?.isEmpty != true) return false
        val player = Minecraft.getInstance().player ?: return false
        if (!HotMetalHandling.equipped(player)) return false
        val state = view.state()
        return state.data().stringOrEmpty("status") == "idle" && state.data().intOrZero("water_charges") > 0 &&
            ThermalState.hot(state.getItem(ThermalStations.STOCK), view.level())
    }

    private fun at(view: StationView, x: Double, y: Double, height: Float): Vector3f? {
        val window = Minecraft.getInstance().window
        return view.screenOn(x.toFloat() / window.guiScaledWidth, y.toFloat() / window.guiScaledHeight, height).orElse(null)
    }

    fun press(button: Int, x: Double, y: Double): Boolean {
        val view = station ?: return false
        if (button != 0 || !ready(view)) return false
        val p = at(view, x, y, 16.15f) ?: return false
        if (abs(p.x - 12.5f) > 2.6f || abs(p.z - 8f) > 3f) return false
        if (awaiting <= 0f) {
            held = true
            captured = true
            originX = p.x
        }
        return true
    }

    // Intersect the actual surface so a half-full trough has the same visible drop area.
    private fun surface(view: StationView) =
        if (view.state().data().intOrZero("water_charges") == 1) 11.49f else 13.99f

    fun release(button: Int, x: Double, y: Double): Boolean {
        if (button != 0 || !captured) return false
        captured = false
        val view = station ?: return true
        if (view.isFocused && view.state().data().stringOrEmpty("status")=="quenching") {
            view.sendAction("lift",CompoundTag())
            held=false
            return true
        }
        if (held && ready(view) && inWater(at(view, x, y, surface(view))) &&
            (at(view, x, y, 16.15f)?.x ?: originX) < originX - .45f) dip(view)
        held = false
        return true
    }

    private fun dip(view: StationView) {
        held = false
        awaiting = 1.5f
        view.sendAction("quench", CompoundTag())
    }

    fun started(): Float {
        val start = phase
        held = false
        awaiting = 0f
        phase = 0f
        return start
    }

    fun frame(view: StationView, dt: Float, pouring: Boolean): Float {
        filling = pouring
        current = this
        station = view
        if (held && !ready(view)) held = false
        awaiting = (awaiting - dt).coerceAtLeast(0f)
        var z = 0f
        overWater = false
        val target = when {
            awaiting > 0f -> .42f
            held -> {
                val mc = Minecraft.getInstance()
                val x = mc.mouseHandler.xpos() / mc.window.screenWidth.coerceAtLeast(1)
                val y = mc.mouseHandler.ypos() / mc.window.screenHeight.coerceAtLeast(1)
                val cursor = view.screenOn(x.toFloat(), y.toFloat(), 16.15f).orElse(null)
                overWater = inWater(view.screenOn(x.toFloat(), y.toFloat(), surface(view)).orElse(null))
                // Crossing the rim commits the dip. The button-up belongs to this same drag.
                if (overWater && cursor != null && cursor.x < originX - .45f && phase >= .28f) dip(view)
                z = ((cursor?.z ?: 8f) - 8f).coerceIn(-2.3f,2.3f)
                .30f + .12f * ((12.5f - (cursor?.x ?: 12.5f)) / 4.5f).coerceIn(0f, 1f)
            }
            else -> 0f
        }
        // Close the jaws before lifting. Once clear, keep up with the cursor.
        val speed = when {
            !held || phase >= .30f -> 1.2f
            phase >= .14f && phase < .23f -> .44f
            else -> .85f
        }
        val step = dt.coerceIn(0f, .05f) * speed
        val travel = if (held && phase >= .3f) (target-phase) * (dt*19f).coerceIn(0f,1f) else target-phase
        phase += travel.coerceIn(-step, step)
        val follow = ((phase-.22f)/.08f).coerceIn(0f,1f)
        depth += (z*follow - depth) * (dt*16f).coerceIn(0f,1f)
        if (!held && abs(depth)<.01f) depth = 0f
        return phase
    }
}

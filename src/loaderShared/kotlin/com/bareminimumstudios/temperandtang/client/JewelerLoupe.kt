package com.bareminimumstudios.temperandtang.client

import com.mojang.blaze3d.platform.InputConstants
import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.network.chat.Component
import org.joml.Vector4f
import kotlin.math.exp
import kotlin.math.roundToInt
import com.bareminimumstudios.temperandtang.content.DopRules
import kotlin.math.sin

/** Inspection only moves the displayed stone. The server keeps it in its original slot. */
internal class JewelerLoupe {
    private var inspecting = false
    private var progress = 0.0
    private var turn = 0f
    private var yaw = 0f
    val active get() = inspecting || progress > 0.0
    private val travel get() = ease(progress)
    val release get() = ease(progress / .22)
    val ready get() = progress >= .22
    val focus get() = ease((progress - .18) / .82)

    fun open(view: StationView) {
        reset()
        // Draw the original pane separately so the frame stays opaque and the stone shows through.
        val atlas = TemperAndTang.id("textures/block/lapidary_bench.png")
        view.node("lens").ifPresent { lens ->
            lens.setPainter { stack, buffers, light ->
                val pose = stack.last()
                val size = 2f / (16f * pose.pose().getColumn(0, Vector4f()).length())
                val buffer = buffers.lensBuffer(atlas)
                val opacity = (202 - 114 * travel).toInt()
                fun corner(x: Float, z: Float) {
                    buffer.addVertex(pose, x * size, 0f, z * size)
                        .setColor(255, 255, 255, opacity)
                        .setUv((13.5f + x * .25f) / 16f, (3.375f + z * .25f) / 16f)
                        .setUv1(0, 10).setLight(light).setNormal(pose, 0f, 1f, 0f)
                }
                corner(-1f, -1f)
                corner(-1f, 1f)
                corner(1f, 1f)
                corner(1f, -1f)
            }
        }
    }

    fun reset() {
        inspecting = false
        progress = 0.0
        turn = 0f
        yaw = 0f
    }

    private val face get() = (yaw / 90f).roundToInt().mod(4)

    fun key(key: Int, cut: Lapidary.Cut?, select: (Int) -> Unit): Boolean {
        if (key == InputConstants.KEY_I) {
            inspecting = !inspecting
            return true
        }
        if (!active) return false
        val increment = if (cut?.reviewing == true) 90f else 45f
        when (key) {
            InputConstants.KEY_A, InputConstants.KEY_LEFT -> turn -= increment
            InputConstants.KEY_D, InputConstants.KEY_RIGHT -> turn += increment
            InputConstants.KEY_SPACE -> {
                if (cut?.reviewing == true) {
                    if (!inspecting || !cut.canSelect(face)) return true
                    select(face)
                }
                inspecting = false
            }
        }
        return true
    }

    fun caption(stone: String, cut: Lapidary.Cut?): Component {
        val name = Component.translatable("temperandtang.gem.$stone")
        val title = Component.translatable("temperandtang.jewel.loupe", name).tint(WorkshopText.STAGE)
        if (cut?.reviewing == true) {
            val selectable = cut.canSelect(face)
            val key = when {
                selectable && cut.grade == 1 -> "select_floor"
                selectable -> "select"
                cut.cloudy(face) -> "spent"
                else -> "clear"
            }
            return title.append(Component.literal("  ${cut.grade}/5").tint(WorkshopText.QUANTITY))
                .append("\n").append(Component.translatable("temperandtang.loupe.$key", face + 1)
                    .tint(if (selectable) WorkshopText.EMBER else WorkshopText.TEXT))
                .append("\n").append(Component.translatable("temperandtang.jewel.rotate").tint(WorkshopText.TEXT))
        }
        val detail = when {
            cut == null -> phrase("loupe.raw")
            cut.done -> phrase(if (cut.masterCut) "loupe.master" else "loupe.grade", cut.grade, cut.flaws)
            cut.correcting && face != cut.target -> phrase("loupe.find", face + 1, cut.target + 1)
            face == cut.target -> {
                val start = DopRules.goal(cut, DopRules.LEAD.toFloat()).roundToInt()
                val end = DopRules.goal(cut, (DopRules.LEAD + DopRules.depth(cut)).toFloat()).roundToInt()
                phrase(if (cut.correcting) "loupe.polish" else "loupe.sweep", start, end)
            }
            cut.cloudy(face) -> phrase("loupe.cloud")
            else -> phrase("loupe.find", face + 1, cut.target + 1)
        }
        title.append("\n").append(Component.literal(detail).tint(
            if (cut != null && !cut.done && face == cut.target) WorkshopText.BENEFIT else WorkshopText.QUANTITY))
        if (cut!=null && !cut.done) {
            val stone = DopRules.stone(cut.stone)
            title.append("\n").append(Component.translatable("temperandtang.jewel.target", stone.clean, stone.precise).tint(WorkshopText.MUTED))
        }
        return title.append("\n").append(Component.translatable("temperandtang.jewel.rotate").tint(WorkshopText.TEXT))
    }

    fun advance(delta: Double) {
        progress = (progress + delta * if (inspecting) 1.08 else -1.35).coerceIn(0.0, 1.0)
        if (!inspecting && progress == 0.0) reset()
        else yaw += (turn - yaw) * (1f - exp(-10f * delta.toFloat()))
    }

    fun draw(view: StationView) {
        // Approach from the front of the stand. The lens is fixed at (10.5, 21.375, 13).
        val slide = ease((progress - .22) / .55)
        val arc = sin(Math.PI * slide).toFloat()
        val zoom = ease((progress - .77) / .23)
        view.node("stone").ifPresent {
            it.moveTo(-12.5f * slide, .55f * slide + .76f * arc, 6.91f * slide - 3.9f * arc, 0f)
            it.rotateTo(0f, yaw * slide, 0f, 0f)
            it.scaleTo(1f - .38f * slide + .43f * zoom, 0f)
        }
    }
}

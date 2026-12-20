package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.station.JewelerStation
import com.pockyl.diegesis.api.client.StationBehavior
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import kotlin.math.cos
import kotlin.math.sin

internal class JewelerView : StationBehavior {
    private var previous: Component? = null
    private var animation: JewelrySetting? = null
    private var start = 0.0
    private var finish = Double.NEGATIVE_INFINITY
    private var rotation = 0f
    private var lastStroke = Double.NEGATIVE_INFINITY
    private var lastFrame = 0.0
    private val now get() = System.nanoTime() / 1e9

    override fun onOpen(view: StationView) {
        view.setInventoryFilter { Lapidary.raw(it) != null || Lapidary.read(it) != null || Lapidary.metal(it) != null }
        view.node("stone").ifPresent { it.setGhostItems(listOf(ItemStack(Items.EMERALD))) }
        view.node("metal").ifPresent { it.setGhostItems(listOf(ItemStack(Items.GOLD_INGOT))) }
        view.node("bezel").ifPresent { node ->
            node.setPainter { pose, buffers, light ->
                animation?.let { it.draw(pose.last(), buffers.jewelryBuffer(it.texture), light) }
            }
        }
        lastFrame = now
    }

    override fun onClose(view: StationView) {
        animation = null
        previous = null
        finish = Double.NEGATIVE_INFINITY
        lastStroke = finish
        view.moveCamera(0f, 0f, 0f)
    }

    override fun onItemClick(view: StationView, id: String, stack: ItemStack, button: Int, shift: Boolean) = busy
    override fun onInventoryShiftClick(view: StationView, slot: Int, stack: ItemStack) = busy

    private val busy get() = animation != null && !finish.isFinite()

    override fun onKey(view: StationView, keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if (!view.isFocused || keyCode == 256 ||
            Minecraft.getInstance().player?.containerMenu?.carried?.isEmpty != true) return false
        if (busy) return true
        val state = view.state()
        if (!state.getOutput("result").isEmpty) return false
        val action = when (keyCode) {
            ' '.code -> "work"
            'R'.code -> "ring"
            'N'.code -> "necklace"
            'T'.code -> "style"
            in '1'.code..'4'.code -> (keyCode - '0'.code).toString()
            else -> return false
        }
        val cut = Lapidary.read(state.getItem(JewelerStation.stone))
        if (action == "work" && cut?.done == true) {
            val metal = Lapidary.metal(state.getItem(JewelerStation.ingot)) ?: return true
            val style = state.getControl("style").toInt()
            val ring = state.getControl("kind") == 0f
            animation = JewelrySetting.load(cut, metal, style, ring)
            if (animation != null) {
                start = now
                finish = Double.NEGATIVE_INFINITY
                return true
            }
        }
        if (cut != null && !cut.done && action.length == 1) lastStroke = now
        view.sendAction(action, CompoundTag())
        return true
    }

    override fun tick(view: StationView) {
        if (!view.isFocused) return
        val state = view.state()
        val ready = !state.getOutput("result").isEmpty
        val stack = state.getItem(JewelerStation.stone)
        val cut = Lapidary.read(stack)
        val ring = state.getControl("kind") == 0f
        val tier = state.getControl("style").toInt()
        val metal = Lapidary.metal(state.getItem(JewelerStation.ingot))
        val piece = animation
        if (busy && piece != null) {
            if (ready || piece.cut != cut || piece.metal != metal || piece.tier != tier || piece.ring != ring) {
                animation = null
            } else if (now - start >= piece.duration) {
                // Keep both inputs in the station until the normal server transaction.
                finish = now
                view.sendAction("work", CompoundTag())
            }
        } else if (!ready && now - finish > .85) animation = null

        view.node("result").ifPresent { it.setVisible(ready) }
        val kind = if (ring) "Ring" else "Necklace"
        val style = Lapidary.styles[tier].replaceFirstChar { it.uppercase() }
        val hint = when {
            busy && piece != null -> piece.caption((now - start).toFloat())
            ready -> "result"
            stack.isEmpty -> "raw"
            cut == null -> "begin"
            !cut.done -> "cut"
            metal == null -> "metal"
            else -> "set"
        }
        val caption = if (busy) Component.translatable("temperandtang.jewel.$hint").withStyle(ChatFormatting.GOLD)
        else Component.translatable("temperandtang.jewel.level", state.getControl("cutting").toInt(),
            state.getControl("setting").toInt(), "$style $kind").withStyle(ChatFormatting.GOLD)
            .append("\n").append(Component.translatable("temperandtang.jewel.$hint", stack.hoverName).withStyle(ChatFormatting.WHITE))
        if (previous != caption) {
            view.showCaption(caption, 0f)
            previous = caption
        }
    }

    override fun frame(view: StationView, partialTick: Float) {
        if (!view.isFocused) return
        val t = now
        val delta = (t - lastFrame).coerceIn(0.0, .1)
        lastFrame = t
        rotation = (rotation + 210f * delta.toFloat() * ease(1 - (t - lastStroke) / .72)) % 360f
        view.node("wheel").ifPresent { it.rotateTo(0f, rotation * 2, 0f, 0f) }
        view.node("spindle").ifPresent { it.rotateTo(-rotation, 0f, 0f, 0f) }
        view.node("result").ifPresent { it.rotateTo(0f, 8.4f, 0f, 0f) }
        val ready = !view.state().getOutput("result").isEmpty
        val piece = animation
        val age = if (busy) (t - start).toFloat() else 0f
        val bench = if (busy) ease(age / .8) else ease(1.75 - (t - finish) / .93)
        val focus = if (busy) ease((age - 1.48) / 1.12) else bench
        view.moveCamera(-8 * bench - 1.5f * focus, -4 * bench - 11 * focus, 4 * bench + 11 * focus)
        val pick = ease((age - 1.28) / 1.24)
        val x = 23f + ((piece?.seatX ?: 23f) - 23f) * pick
        val y = 18.8f - 1.46f * pick + 10.8f * pick * (1 - pick)
        val z = 8f + ((piece?.seatZ ?: 8f) - 8f) * pick
        view.node("stone").ifPresent {
            it.setVisible(!ready && age < 2.48f)
            it.moveTo(x - 23f, y - 18.8f, z - 8f, 0f)
            it.scaleTo(1f - .42f * pick, 0f)
        }
        view.node("metal").ifPresent { it.setVisible(!ready && !busy) }
        view.node("bezel").ifPresent { it.setVisible(piece != null && (busy || ready)) }
        for (i in 0..1) {
            val sign = if (i == 0) 1 else -1
            val size = ease((age - 1) / .23) * ease((2.89 - age) / .24)
            view.tool("tweezer$i", x + sign * (1.25f - .45f * pick),
                y + .04f + 1.6f * ease((age - 2.5) / .65), z, 35f, sign * (13 - 5 * pick), size)
        }
        if (piece == null) {
            for (id in listOf("setter", "cloth", "glint")) view.node(id).ifPresent { it.setVisible(false) }
            return
        }
        piece.time = if (busy) age else piece.duration
        piece.showTool(view, age)
        val clean = ease((age - piece.duration + 1.12) / .24) * ease((piece.duration - age) / .22)
        view.tool("cloth", piece.seatX + sin(age * 13) * 1.2f, 17.59f, piece.seatZ + cos(age * 12) * .42f, 0f, 0f, clean, 15f)
        val shine = ease((t - finish) / .25) * ease((finish + .75 - t) / .45)
        view.tool("glint", piece.seatX - .55f + (t - finish).coerceIn(0.0, 1.0).toFloat() * 1.6f, 17.64f, piece.seatZ, 0f, 0f, shine * .72f, 14f)
    }
}

internal fun ease(value: Double): Float {
    val t = value.coerceIn(0.0, 1.0).toFloat()
    return t * t * (3 - 2 * t)
}

internal fun StationView.tool(id: String, x: Float, y: Float, z: Float, pitch: Float, roll: Float, size: Float, yaw: Float = 0f) {
    node(id).ifPresent {
        it.setVisible(size > 0f)
        if (size > 0f) {
            it.moveTo(x, y, z, 0f)
            it.rotateTo(pitch, yaw, roll, 0f)
            it.scaleTo(size, 0f)
        }
    }
}

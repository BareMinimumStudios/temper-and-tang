package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.station.BowyerStation as Bench
import com.bareminimumstudios.temperandtang.station.Tiller.Stage
import com.bareminimumstudios.temperandtang.station.Tiller.Hint
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.mojang.blaze3d.platform.InputConstants
import com.pockyl.diegesis.api.client.StationBehavior
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.client.Minecraft
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import kotlin.math.roundToInt

internal class BowyerView : StationBehavior {
    companion object { var current: BowyerView? = null; private set }
    private val board = BowyerBoard()
    private var station: StationView? = null
    private var recipe = 0
    private var caption = ""
    private var held = false
    private var step = 0
    private var phase = 0
    private var x = 0
    private var y = 0

    override fun onOpen(view: StationView) {
        caption = ""
        board.clear()
        station = view
        current = this
        view.showWorkshop(true)
        view.setInventoryFilter { stack -> Bench.inputs.indices.any { Bench.accepts(it, stack) } }
        view.node("bench_shell").ifPresent { it.setVisible(view.isBlockHidden) }
        view.node("jig").ifPresent { node ->
            node.setPainter { pose, buffers, _ ->
                board.draw(pose.last()) { buffers.jewelryBuffer(it) }
            }
        }
        showRecipe(view, PatternPicker.bookmark("bowyers_bench"))
    }

    fun showRecipe(view: StationView, id: String?) {
        if (station !== view) return
        recipe = when (id) {
            "crossbow" -> 1
            "refine" -> 2
            "arrows" -> if (TemperAndTang.config.bowyerArrows.get()) 3 else 0
            else -> 0
        }
        hints(view)
    }

    private fun hints(view: StationView) {
        val items = when (recipe) {
            1 -> listOf(Items.STICK, Items.STRING, Items.IRON_INGOT, Items.TRIPWIRE_HOOK)
            2 -> listOf(Items.BOW, Items.STRING, Items.LEATHER, null)
            3 -> listOf(Items.STICK, Items.FEATHER, Items.FLINT, null)
            else -> listOf(Items.STICK, Items.STRING, null, null)
        }
        Bench.names.forEachIndexed { i, name ->
            view.node(name).ifPresent { it.setGhostItems(listOfNotNull(items[i]?.let { item -> ItemStack(item) })) }
        }
    }

    override fun onClose(view: StationView) {
        if (current === this) current = null
        held = false
        station = null
        view.showWorkshop(false)
        view.node("bench_shell").ifPresent { it.setVisible(view.isBlockHidden) }
        WorkshopHands.close(view)
    }

    override fun onKey(view: StationView, keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if (!view.isFocused || PatternPicker.active != null || Minecraft.getInstance().player?.containerMenu?.carried?.isEmpty != true) return false
        val active = view.state().getControl("phase") > 0f
        when (keyCode) {
            InputConstants.KEY_SPACE -> {
                held = false
                view.sendAction(if (active) "cancel" else "work", CompoundTag())
            }
            InputConstants.KEY_G -> if (!active) PatternPicker.show(view)
            InputConstants.KEY_H -> if (!active) {
                recipe = (recipe + 1) % (if (TemperAndTang.config.bowyerArrows.get()) 4 else 3)
                hints(view)
            }
            else -> return false
        }
        return true
    }

    private fun locate(v: StationView, nx: Float, ny: Float) {
        val p = v.screenOn(nx, ny, 17.23f).orElse(null)
        x = if (p == null) 100 else ((16f-p.x)*10).roundToInt().coerceIn(-100,100)
        y = if (p == null) 70 else ((7f-p.z)*10).roundToInt().coerceIn(-70,70)
    }
    private fun pointer(v: StationView) {
        val mc = Minecraft.getInstance()
        locate(v, (mc.mouseHandler.xpos()/mc.window.screenWidth.coerceAtLeast(1)).toFloat(),
            (mc.mouseHandler.ypos()/mc.window.screenHeight.coerceAtLeast(1)).toFloat())
    }
    private fun send(v: StationView, action: String) {
        v.sendAction(action, CompoundTag().also {
            it.putInt("stage",phase)
            it.putInt("step",step)
            it.putInt("x",x)
            it.putInt("y",y)
        })
    }
    fun press(button: Int, px: Double, py: Double): Boolean {
        val v = station ?: return false
        if (button != 0 || !v.isFocused || PatternPicker.active != null) return false
        phase = v.state().getControl("phase").toInt()
        if (phase == 0) return false
        step = v.state().getControl("shavings").toInt()
        val w = Minecraft.getInstance().window
        locate(v,px.toFloat()/w.guiScaledWidth,py.toFloat()/w.guiScaledHeight)
        held = true
        send(v,"grab")
        return true
    }
    fun release(button: Int, px: Double, py: Double): Boolean {
        if (button != 0 || !held) return false
        held = false
        val v = station ?: return false
        val w = Minecraft.getInstance().window
        locate(v,px.toFloat()/w.guiScaledWidth,py.toFloat()/w.guiScaledHeight)
        send(v,"release")
        return true
    }
    override fun onItemClick(view: StationView, id: String, stack: ItemStack, button: Int, shift: Boolean) =
        view.state().getControl("phase") > 0f
    override fun onInventoryShiftClick(view: StationView, slot: Int, stack: ItemStack) =
        view.state().getControl("phase") > 0f

    override fun tick(view: StationView) {
        if (!view.isFocused) return
        val state = view.state()
        val stage = Stage.entries[state.getControl("phase").toInt()]
        if (held && stage.ordinal == phase) {
            pointer(view)
            send(view,"move")
        } else held = false
        val job = Bench.plan(Bench.inputs.map { state.getItem(it) })
        val hint = Hint.entries[state.getControl("hint").toInt()]
        val side = if (state.getControl("side") < 0) "left" else "right"
        val result = state.getOutput("result")
        val mark = if (stage == Stage.IDLE && !result.isEmpty)
            com.bareminimumstudios.temperandtang.smithing.BowCraft.record(result) else null
        val key = when {
            mark != null -> "made"
            stage == Stage.IDLE && !state.getOutput("result").isEmpty -> "collect"
            hint != Hint.NONE -> "error_" + hint.name.lowercase()
            stage == Stage.SHAPE || stage == Stage.BALANCE -> stage.name.lowercase()+"_"+side
            stage != Stage.IDLE -> stage.name.lowercase()+"_action"
            job != null -> job.job.name.lowercase()
            else -> "hint_$recipe"
        }
        val amount = if (mark != null) mark.intOrZero("quality") else if (key == "arrows") (job?.costs?.first() ?: 0)*4 else
            maxOf(state.getControl("left"),state.getControl("right")).toInt()
        val level = state.getControl("level").toInt()
        val xp = state.getControl("xp").toInt()
        if (caption != "$key/$amount/$level/$xp") {
            caption = "$key/$amount/$level/$xp"
            val text = Component.translatable("temperandtang.bowyer.$key",amount,level)
            if (stage == Stage.IDLE && level > 0) {
                text.append(Component.translatable(
                    if (level == 10) "temperandtang.bowyer.master" else "temperandtang.bowyer.progress",
                    level, xp % 10).withStyle(net.minecraft.ChatFormatting.GOLD))
            }
            view.showCaption(text,0f)
        }
    }

    override fun frame(view: StationView, partialTick: Float) {
        view.node("bench_shell").ifPresent { it.setVisible(view.isBlockHidden) }
        if (!view.isFocused) return
        val state = view.state()
        pointer(view)
        val stage = Stage.entries[state.getControl("phase").toInt()]
        val output = state.getOutput("result")
        val working = stage != Stage.IDLE
        val showing = !working && output.item == Items.ARROW && board.revealArrow()
        val busy = working || showing
        val source = state.getItem(Bench.inputs.first())
        val refining = source.item is net.minecraft.world.item.ProjectileWeaponItem
        view.node("rack").ifPresent { it.setVisible(!busy && !refining && (output.isEmpty || output.item == Items.ARROW)) }
        view.node("result").ifPresent { it.setVisible(!busy && !output.isEmpty) }
        view.node("jig").ifPresent { it.setVisible(busy) }
        Bench.names.forEach { name -> view.node(name).ifPresent { it.setVisible(!busy) } }
        if (working) board.update(view,stage,x,y,held)
        else if (!showing) board.clear()
    }
}

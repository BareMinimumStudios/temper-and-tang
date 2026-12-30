package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.station.BowyerStation as Bench
import com.bareminimumstudios.temperandtang.station.BowyerStation.Care
import com.bareminimumstudios.temperandtang.station.Tiller.Stage
import com.bareminimumstudios.temperandtang.station.Tiller.Hint
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.mojang.blaze3d.platform.InputConstants
import com.pockyl.diegesis.api.client.StationBehavior
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.client.Minecraft
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import com.bareminimumstudios.temperandtang.smithing.BowPattern
import com.bareminimumstudios.temperandtang.smithing.BowFitting
import com.bareminimumstudios.temperandtang.smithing.BowCraft
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import kotlin.math.roundToInt

internal class BowyerView : StationBehavior {
    companion object { var current: BowyerView? = null; private set }
    private val board = BowyerBoard()
    internal val feedback = BowyerFeedback()
    private var station: StationView? = null
    private val frames = BowPattern.entries
    private val fittings = com.bareminimumstudios.temperandtang.smithing.BowFitting.entries
    private var automaticFit: com.bareminimumstudios.temperandtang.smithing.BowFitting? = null
    private val carePages = listOf("restring","improve","recut")
    private val firstCare get() = 4 + frames.size + fittings.size
    private var recipe = 0
    private var caption = ""
    private var held = false
    private var step = 0
    private var phase = 0
    private var x = 0
    private var y = 0

    override fun onOpen(view: StationView) {
        held = false
        automaticFit = null
        caption = ""
        board.clear()
        feedback.reset()
        station = view
        current = this
        view.showWorkshop(true)
        view.setInventoryFilter { stack -> Bench.inputs.indices.any { Bench.accepts(it, stack) } }
        view.node("bench_shell").ifPresent { it.setVisible(view.isBlockHidden) }
        showRecipe(view, PatternPicker.bookmark("bowyers_bench"))
    }

    private val gesture = WorkshopGesture()

    override fun onEffect(view: StationView, effect: ResourceLocation, node: String?, data: CompoundTag) {
        gesture.receive(view, effect, data)
    }

    override fun onSceneReady(view: StationView) {
        view.node("jig").ifPresent { node ->
            node.setPainter { pose, buffers, _ ->
                board.draw(pose.last()) { buffers.jewelryBuffer(it) }
            }
        }
    }

    fun showRecipe(view: StationView, id: String?) {
        if (station !== view) return
        recipe = when (id) {
            "crossbow" -> 1
            "refine" -> 2
            in carePages -> firstCare + carePages.indexOf(id.orEmpty())
            "arrows" -> if (TemperAndTang.config.bowyerArrows.get()) 3 else 0
            else -> frames.firstOrNull { it.key == id }?.let { it.ordinal + 4 } ?: fittings.firstOrNull { it.id == id }?.let { it.ordinal + 4 + frames.size } ?: 0
        }
        hints(view)
    }

    private fun hints(view: StationView) {
        val design = frames.getOrNull(recipe-4)
        val fitting = automaticFit ?: fittings.getOrNull(recipe-4-frames.size)
        val items = if (recipe >= firstCare) listOf(Items.BOW, Items.STRING, when (carePages[recipe-firstCare]) {
                "improve" -> Items.LEATHER
                "recut" -> BowFitting.DIAMOND.material
                else -> null
            }, null)
            else if (BowCraft.serviceable(view.state().getItem(Bench.inputs.first())))
                listOf(Items.BOW, Items.STRING, fitting?.material, null)
            else if (fitting != null) listOf(Items.BOW, Items.STRING, fitting.material, null)
            else if (design != null) listOf(Items.STICK, Items.STRING, design.material,
            if (design.crossbow) Items.TRIPWIRE_HOOK else null) else when (recipe) {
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
        feedback.reset()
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
                recipe = (recipe + 1) % (firstCare + carePages.size)
                if (recipe == 3 && !TemperAndTang.config.bowyerArrows.get()) recipe++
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
            recipe >= firstCare -> "hint_" + carePages[recipe-firstCare]
            else -> "hint_$recipe"
        }
        val amount = if (mark != null) mark.intOrZero("quality") else if (key == "arrows") (job?.costs?.first() ?: 0)*4 else
            maxOf(state.getControl("left"),state.getControl("right")).toInt()
        val level = state.getControl("level").toInt()
        val xp = state.getControl("xp").toInt()
        val nextFit = if (stage == Stage.IDLE && result.isEmpty)
            com.bareminimumstudios.temperandtang.smithing.BowCraft.next(state.getItem(Bench.inputs.first())) else null
        val designKey = job?.frame?.key ?: nextFit?.name.orEmpty()
        if (nextFit != automaticFit) {
            automaticFit = nextFit
            hints(view)
        }
        feedback.update(view, stage, job, hint, !result.isEmpty)
        if (stage != Stage.IDLE) {
            val title = feedback.heading(job)
            if (caption != title.string) {
                caption = title.string
                view.showCaption(title,0f)
            }
            return
        }
        val finishedFit = BowFitting.entries.getOrNull((mark?.intOrZero("fittings") ?: 0)-1)
        val service = Care.entries[state.getControl("service").toInt()]
        val input = state.getItem(Bench.inputs.first())
        val maintenance = stage == Stage.IDLE && result.isEmpty && BowCraft.serviceable(input)
        val extra = "$service/$maintenance/$job/$finishedFit/$mark"
        val signature = "$key/$amount/$level/$xp/$designKey/$extra"
        if (caption != signature) {
            caption = signature
            val design = job?.frame
            var locked = false
            fun practice(required: Int): net.minecraft.network.chat.MutableComponent {
                locked = true
                return Component.translatable("temperandtang.bowyer.practice", level, required)
                    .tint(WorkshopText.STAGE).append("\n")
                    .append(Component.translatable(if (xp >= 60) "temperandtang.train.frames" else "temperandtang.train.bow")
                        .tint(WorkshopText.TEXT))
            }
            val text = when {
                mark != null && service == Care.RESTRING ->
                    Component.translatable("temperandtang.bowyer.repaired", result.maxDamage-result.damageValue,result.maxDamage)
                mark != null && service == Care.REWORK ->
                    Component.translatable("temperandtang.bowyer.improved", BowCraft.points(mark.intOrZero("gain")), BowCraft.points(mark.intOrZero("damage")))
                mark != null && service == Care.RECUT ->
                    Component.translatable("temperandtang.bowyer.reset", mark.intOrZero("cut_grade"),mark.intOrZero("accuracy"))
                mark != null && finishedFit != null && mark.contains("damage") &&
                    frames.any { it.key == mark.stringOrEmpty("frame") && it.builtIn == finishedFit } ->
                    Component.translatable("temperandtang.bowyer.frame_done", result.hoverName, finishedFit.label,
                        mark.intOrZero("quality"), BowCraft.points(mark.intOrZero("damage")))
                mark != null && finishedFit != null && mark.contains("damage") ->
                    Component.translatable("temperandtang.bowyer.fitted_done",finishedFit.label,mark.intOrZero("fit_score"),
                        BowCraft.points(mark.intOrZero("damage")),BowCraft.points(mark.intOrZero("gain")))
                stage == Stage.IDLE && state.getControl("resume")>0f ->
                    Component.translatable("temperandtang.meter.resume",state.getControl("resume").toInt())
                key=="arrows" && Bench.arrowCount(amount/4,100)>amount ->
                    Component.translatable("temperandtang.meter.bonus",amount,Bench.arrowCount(amount/4,100))
                hint == Hint.FIT && job != null -> Component.translatable("temperandtang.bowyer.error_fit",job.need)
                maintenance && job != null && level < job.level -> practice(job.level)
                maintenance && job?.care == Care.RESTRING -> Component.translatable("temperandtang.bowyer.restring")
                maintenance && job?.care == Care.REWORK -> Component.translatable("temperandtang.bowyer.rework_start",job.upgrade!!.label,job.prior,job.need)
                maintenance && job?.care == Care.RECUT -> Component.translatable("temperandtang.bowyer.recut",job.prior,job.grade,job.need)
                stage == Stage.IDLE && !maintenance && result.isEmpty && recipe in (4+frames.size) until firstCare -> {
                    val step = fittings[recipe-4-frames.size]
                    Component.translatable("temperandtang.bowyer.add_fit",
                        Component.translatable("temperandtang.bowyer.fit." + step.name.lowercase()),step.skill)
                }
                maintenance && nextFit == null -> Component.translatable("temperandtang.bowyer.care")
                nextFit != null && level < nextFit.level -> practice(nextFit.level)
                nextFit != null -> Component.translatable(
                    if (job?.upgrade != null) "temperandtang.bowyer.start_fit" else "temperandtang.bowyer.add_fit",
                    Component.translatable("temperandtang.bowyer.fit." + nextFit.name.lowercase()), nextFit.skill)
                stage == Stage.IDLE && mark == null && design != null && level < design.level ->
                    practice(design.level)
                stage == Stage.IDLE && mark == null && design?.builtIn != null ->
                    Component.translatable("temperandtang.bowyer.frame_start", Component.translatable("temperandtang.bowyer." + design.key),
                        design.builtIn.label, design.builtIn.skill)
                stage == Stage.IDLE && mark == null && design != null ->
                    Component.translatable("temperandtang.bowyer.ready", Component.translatable("temperandtang.bowyer." + design.key))
                else -> Component.translatable("temperandtang.bowyer.$key",amount,level)
            }
            if (job != null && hint == Hint.NONE && result.isEmpty && level >= job.level) {
                text.append(feedback.difficulty(job))
            } else if (!locked && level > 0 && finishedFit == null && hint == Hint.NONE) {
                text.append(Component.translatable(
                    if (level == 10) "temperandtang.bowyer.master" else "temperandtang.bowyer.progress",
                    level, xp % 10).withStyle(net.minecraft.ChatFormatting.GOLD))
            }
            view.showCaption(text,0f)
        }
    }

    override fun frame(view: StationView, partialTick: Float) {
        view.node("bench_shell").ifPresent { it.setVisible(view.isBlockHidden) }
        view.showWorkshop(view.isInUse || view.isBlockHidden)
        if (!view.isInUse) return
        val state = view.state()
        if (view.isFocused) {
            pointer(view)
            gesture.share(view, if (held) 1 else 0, x, y)
        }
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
        if (working) {
            board.belowGoal = view.isFocused && feedback.belowGoal
            if (view.isFocused) {
                board.update(view,stage,x,y,held)
                feedback.pointer(x,y,held,board.canRelease)
            } else {
                board.update(view,stage,gesture.x.coerceIn(-100,100),gesture.y.coerceIn(-70,70),gesture.current(view)==1)
            }
        }
        else if (!showing) board.clear()
    }
}

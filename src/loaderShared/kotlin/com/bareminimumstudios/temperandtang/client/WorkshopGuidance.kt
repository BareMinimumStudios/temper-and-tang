package com.bareminimumstudios.temperandtang.client

import net.minecraft.client.Minecraft
import com.bareminimumstudios.temperandtang.platform.storageItems
import com.bareminimumstudios.temperandtang.smithing.BlueprintStudies
import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.booleanOrFalse
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.itemById
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.station.*
import com.bareminimumstudios.temperandtang.smithing.*
import com.pockyl.diegesis.api.client.StationView
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.nbt.CompoundTag
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.world.item.ItemStack
import java.util.WeakHashMap

/** Keep normal play to stage, next action and ingredients. Extra help is deliberately opt-in. */
object WorkshopGuidance {
    private val expanded=WeakHashMap<StationView,Boolean>()
    fun showingHelp() = expanded.any { it.key.isFocused && it.value }
    fun aim(view: StationView, keyCode: Int): Boolean {
        if (!view.isFocused || view.state().data().intOrZero("hammer_face") == 0) return false
        val action = when (keyCode) {
            InputConstants.KEY_A -> "left_face"
            InputConstants.KEY_D -> "right_face"
            else -> return false
        }
        WorkshopHands.selectFace(view, if (keyCode == InputConstants.KEY_A) -1 else 1)
        view.sendAction(action, CompoundTag())
        return true
    }
    fun toggle(view:StationView) {expanded[view]=expanded[view]!=true}
    private fun key(name:String)=WorkshopText.style(Component.literal(name),WorkshopText.STAGE)
    private fun item(id:String)=ResourceLocation.tryParse(id)?.let {ItemStack(itemById(it))}?:ItemStack.EMPTY
    private fun ingredients(stacks:List<ItemStack>):Component {
        val text=Component.empty()
        for((i,group) in stacks.filterNot {it.isEmpty}.groupBy {BuiltInRegistries.ITEM.getKey(it.item)}.values.withIndex()) {
            if(i>0)text.append(Component.literal(", "))
            text.append(Component.translatable("temperandtang.guide.quantity",WorkshopText.number(group.sumOf {it.count}),WorkshopText.style(group.first().hoverName,WorkshopText.TEXT)))
        }
        return text
    }
    private fun strikeFeedback(progress: Int, required: Int, score: Float, accuracy: Int, wrong: Boolean): Component {
        if (progress == 0) return Component.translatable("temperandtang.short.first_blow", key("SPACE"),
            WorkshopText.style(Component.translatable("temperandtang.guide.green"), WorkshopText.BENEFIT))
        val timing = when {
            score >= 1f -> "perfect"
            score >= .75f -> "clean"
            score >= .4f -> "glancing"
            wrong -> "wrong_side"
            score > 0f -> "off_beat"
            else -> "missed"
        }
        val color = when {
            score >= .75f -> WorkshopText.BENEFIT
            score >= .4f -> WorkshopText.STAGE
            else -> WorkshopText.COST
        }
        return Component.translatable("temperandtang.short.blows",
            WorkshopText.style(Component.translatable("temperandtang.short." + timing), color),
            WorkshopText.number(progress), WorkshopText.number(required), WorkshopText.accuracy(accuracy))
    }

    fun caption(view:StationView,action:String,finishStatus:String?=null,notice:Component?=null):Component {
        val state=view.state();val data=state.data()
        val status=finishStatus?:data.stringOrEmpty("status").ifEmpty {"stock"}
        val process=data.stringOrEmpty("process").ifEmpty {"heat"}
        val batch = action == "heat" && (process == "alloy" || process == "refine")
        val reforging = action == "strike" && data.booleanOrFalse("reforging")
        val input=when(action) {
            "heat"->if(batch && !state.getItem(ThermalStations.STOCK).isEmpty)item(data.stringOrEmpty("target"))else state.getItem(ThermalStations.STOCK)
            "quench"->state.getItem(ThermalStations.STOCK)
            "finish"->state.getItem(FinishingStation.WEAPON)
            "strike" -> state.getOutput("result").takeUnless { it.isEmpty }
                ?: if (reforging) state.getItem(ThermalStations.GEAR) else {
                    val result = item(data.stringOrEmpty("target"))
                    val core = ForgeMaterial.parse(data.stringOrEmpty("pattern_metal"))
                    if (core == ForgeMaterial.NEUTRAL || result.isEmpty) result else CraftMaterials.stamp(result, core)
                }
            else->item(data.stringOrEmpty("target"))
        }
        val stock=if(input.isEmpty)state.getOutput("result")else input
        val shown=if(ThermalState.blank(stock))WorkpieceAppearance.shown(stock)else stock
        val name = if (shown.isEmpty) view.level().getBlockState(view.pos()).block.name else shown.hoverName
        val stage=when(action){"heat"->1;"strike"->2;"quench"->3;else->4}
        val help=expanded[view]==true
        val detail = help || detailedWorkshopFeedback
        val verb = if (action == "heat") process else action
        val label = Component.translatable(if (reforging) "temperandtang.book.reforge" else "temperandtang.guide." + verb)
        val header = if (batch) Component.translatable("temperandtang.short.batch", label, name)
            else Component.translatable("temperandtang.short.header", label, stage, name)
        val paid=action=="finish" && !state.getItem(FinishingStation.FINISHED).isEmpty
        val waiting=action=="finish" && !paid && !state.getOutput("result").isEmpty
        val required=if(action=="finish" || action=="strike")state.getControl("required").toInt() else 0
        val working=action=="strike" && status=="work" || action=="finish" && status=="instructions"
        val edge = if (action == "finish") MiningEdge.next(input, state.getItem(FinishingStation.MATERIAL)) else null
        val rework = action == "finish" && state.getControl("rework") > 0f
        val technique = if (action == "finish" && !input.isEmpty)
            WeaponFinishes.ingredient(state.getItem(FinishingStation.MATERIAL)) else null
        val previous = technique?.let { WeaponFinishes.reworkable(input, it) }
        val step = technique?.let { WeaponFinishes.step(input, it, rework) }
        val release = action == "quench" && QuenchGrip.current?.overWater == true && QuenchGrip.current?.held == true
        WorkshopSignals.forView(view).update(view, action, process, status, working, required, waiting || paid, release)
        val trade = when {
            status == "mastery" && step != null -> FinishingStation.levelKey(input)
            status == "edge_mastery" && edge != null -> "tool_level"
            else -> null
        }
        val scribeLocked = status == "blueprint" && data.intOrZero("mastery") < data.intOrZero("scribe_level")
        val cold = action == "strike" && (data.intOrZero("cold_slots") > 0 || status == "hot" || status == "hot_gear")
        val message=when {
            notice != null -> notice
            status == "study" -> {
                val id = if (action == "finish") data.compoundOrEmpty("study_locks")
                    .stringOrEmpty(step?.finish?.key ?: edge?.key.orEmpty()) else data.stringOrEmpty("study")
                Component.translatable("temperandtang.study.need", BlueprintStudies.title(id))
            }
            action == "quench" && status in setOf("idle", "stock") &&
                data.intOrZero("water_charges") > 0 &&
                Minecraft.getInstance().player?.let { !HotMetalHandling.equipped(it) } == true ->
                Component.translatable("temperandtang.short.equip_tongs")
            release -> Component.translatable("temperandtang.short.release_quench")
            trade != null -> Component.translatable("temperandtang.anvil.mastery",
                Component.translatable("temperandtang.trade.$trade"), state.getControl(trade).toInt(),
                if (status == "edge_mastery") requireNotNull(edge).tools else requireNotNull(step).level)
            step != null && status == "lock_quality" -> Component.translatable("temperandtang.short.lock_quality", step.bowQuality)
            step != null && status == "quality" -> Component.translatable("temperandtang.short.finish_quality",
                Component.translatable("temperandtang.quality." + step.quality?.key))
            step != null && status == "lapis" -> Component.translatable("temperandtang.short.finish_lapis", step.gemGrade)
            edge != null && status.startsWith("edge_") -> Component.translatable(
                "temperandtang.short.finish_" + status, edge.grade, edge.tools)
            paid->Component.translatable("temperandtang.short.take")
            waiting->Component.translatable(if(status=="need_experience")"temperandtang.short.xp_missing" else "temperandtang.short.pay",WorkshopText.number(TemperAndTang.config.finishCost()))
            working -> strikeFeedback(state.getControl("progress").toInt(), required,
                state.getControl("last_score"), state.getControl("accuracy").toInt(), data.booleanOrFalse("hammer_wrong"))
            action == "heat" && process == "alloy" && status == "heating" ->
                Component.translatable("temperandtang.short.running_alloy", WorkshopText.number(state.getControl("progress").toInt()),
                    WorkshopText.number(data.intOrZero("seconds_left")))
            (action == "heat" && status == "heating") || (action == "quench" && status == "quenching") ->
                Component.translatable("temperandtang.short.running_" + verb, WorkshopText.number(state.getControl("progress").toInt()))
            status=="ready" && data.booleanOrFalse("refining_failed")->Component.translatable("temperandtang.short.refining_failed")
            batch && !detail && status=="ready" ->
                Component.translatable("temperandtang.short.lift_batch", WorkshopText.number(state.getOutput("result").count))
            batch && (status == "ready" || status == "ready_cold") -> {
                val count = state.getOutput("result").count
                val result = Component.translatable("temperandtang.short.collect_batch", WorkshopText.number(count))
                if (status == "ready") result.append("\n").append(Component.translatable("temperandtang.short.ready_heat"))
                result
            }
            status == "ready" && action == "strike" && !ThermalState.blank(stock) -> Component.translatable("temperandtang.short.refined")
            status == "ready" && action == "strike" && !ThermalState.hot(stock, view.level()) -> Component.translatable("temperandtang.short.reheat_strike")
            status=="ready_cold"->Component.translatable("temperandtang.short.take_cooled")
            status=="ready"->Component.translatable("temperandtang.short.ready_"+action)
            action == "strike" && status == "blueprint" -> {
                val sheet = state.getItem(ThermalStations.BLUEPRINT)
                val level = data.intOrZero("scribe_level")
                when {
                    !sheet.isEmpty && !Blueprints.blank(sheet) -> Component.translatable("temperandtang.short.swap_sheet")
                    data.intOrZero("mastery") < level -> Component.translatable("temperandtang.thermal.blueprint_mastery", level, data.intOrZero("mastery"))
                    Blueprints.blank(sheet) -> Component.translatable("temperandtang.short.scribe_now")
                    else -> Component.translatable("temperandtang.short.blueprint")
                }
            }
            status == "worn_hammer" -> {
                val hammer = state.getItem(FinishingStation.HAMMER)
                Component.translatable("temperandtang.short.worn_hammer",
                    (hammer.maxDamage - hammer.damageValue).coerceAtLeast(0), required)
            }
            action == "strike" && status == "pattern" && data.stringOrEmpty("pattern_id").isEmpty() ->
                Component.translatable("temperandtang.short.choose_pattern")
            action == "strike" && status == "pattern" && state.getItem(ThermalStations.HAMMER).isEmpty ->
                Component.translatable("temperandtang.short.pattern_hammer")
            action=="heat" && process=="alloy" && status=="stock"->Component.translatable("temperandtang.short.alloy_stock")
            action=="quench" && status=="stock" && data.intOrZero("water_charges")==0->Component.translatable("temperandtang.short.water_needed")
            action=="quench" && status=="stock"->Component.translatable("temperandtang.short.workpiece")
            action=="finish"->Component.translatable("temperandtang.short.finish_"+status)
            action=="quench" && status=="idle"->Component.translatable("temperandtang.short.start_quench")
            status=="idle"->Component.translatable("temperandtang.short.start_"+if(action=="heat")process else action,key("SPACE"))
            status=="fuel_paused"->Component.translatable("temperandtang.short.fuel_paused", WorkshopText.number(state.getControl("progress").toInt()))
            status=="fuel"->Component.translatable("temperandtang.short.fuel_needed")
            status=="water"->Component.translatable("temperandtang.short.water_needed")
            else->Component.translatable("temperandtang.short."+status)
        }
        val color=when {
            notice != null -> WorkshopText.TEXT
            trade != null || scribeLocked || status == "study" -> 0xFFCD53
            cold && status in listOf("hot", "hot_gear") -> 0x82DDFF
            status in listOf("hammer","insert_hammer","worn_hammer","wrong_hammer","flux","quality","lapis","lock_quality") -> 0xFF9177
            data.booleanOrFalse("refining_failed")->WorkshopText.COST;release || paid || status=="ready" || status=="ready_cold"->WorkshopText.BENEFIT;status in listOf("repair","reload","disabled","invalid_weapon")->WorkshopText.COST;else->WorkshopText.TEXT}
        val title = when {
            action == "strike" && status == "preview" -> Component.translatable("temperandtang.short.suggested", name)
            detail -> header
            working || status=="heating" || status=="quenching" || status=="ready" && action=="heat" -> Component.translatable("temperandtang.short.batch",label,name)
            else -> header
        }
        val text = Component.empty().append(WorkshopText.style(title, WorkshopText.STAGE))
        if (!detail && status=="heating" && process=="alloy" && data.intOrZero("seconds_left")>0) {
            text.append("  ").append(Component.translatable("temperandtang.meter.seconds",data.intOrZero("seconds_left")).tint(WorkshopText.MUTED))
        }
        if (working && detail && state.getControl("perfect_window")>0f) {
            text.append(Component.translatable("temperandtang.meter.window",com.bareminimumstudios.temperandtang.smithing.RhythmLatency.millis(state.getControl("perfect_window").toInt(),view.level().tickRateManager().tickrate())).tint(WorkshopText.QUANTITY))
        }
        val face = data.intOrZero("hammer_face")
        val busy=working || status in listOf("heating","quenching","ready","ready_cold","fuel_paused") || paid || waiting
        if (working && face != 0 && detail) {
            val aimed = face == WorkshopHands.currentFace(view)
            val side = if (face < 0) "left" else "right"
            val dragging = WorkshopHands.on(view, WorkshopHands.Tool.HAMMER)
            val strike = if (dragging) Component.translatable("temperandtang.face.swing") else key("[SPACE]")
            val prompt = if (aimed) Component.translatable("temperandtang.face." + side + "_ready", strike)
                else Component.translatable("temperandtang.face." + side, key(if (face < 0) "[A]" else "[D]"), strike)
            text.append(Component.literal("\n")).append(WorkshopText.style(prompt,
                if (aimed) WorkshopText.BENEFIT else WorkshopText.STAGE))
        }
        var explainedBesideAnvil = false
        if (action == "strike" || action == "finish") {
            val shaping = action == "strike"
            val pattern = data.stringOrEmpty("pattern_id")
            val confirm = pattern.takeIf { shaping && status == "preview" && it.isNotEmpty() }
            val cancel = shaping && status != "ready" && status != "disabled" &&
                (reforging || pattern.isNotEmpty() || !state.getItem(ThermalStations.BLUEPRINT).isEmpty ||
                    (0..8).any { !state.getItem(ThermalStations.grid(it)).isEmpty })
            val started = state.getControl("progress") > 0f
            fun prompt(label: String, hint: Component?, tint: Int, vararg args: Any) {
                explainedBesideAnvil = label != "preview" && !WorkshopHands.active(view)
                AnvilPrompt.update(view, shown, Component.translatable("temperandtang.anvil.$label", *args),
                    hint, tint, confirm, cancel)
            }
            when {
                trade != null -> prompt("locked", message.copy().append("\n")
                    .append(Component.translatable("temperandtang.anvil.practice.$trade").apply {
                        val level = state.getControl(trade).toInt()
                        if (level >= 5) append(" ").append(Component.translatable("temperandtang.anvil.accuracy",
                            if (level >= 10) 70 else 50))
                    }), 0xFFCD53)
                scribeLocked -> prompt("smithing_required", Component.translatable("temperandtang.anvil.smithing",
                    data.intOrZero("mastery")).append("\n")
                    .append(Component.translatable("temperandtang.anvil.practice.smith")), 0xFFCD53, data.intOrZero("scribe_level"))
                status == "study" -> prompt("study", message, 0xFFCD53)
                cold -> {
                    val metal = item(data.stringOrEmpty("cold_metal"))
                    val count = data.intOrZero("cold_slots")
                    val hint = when {
                        count > 1 -> Component.translatable("temperandtang.anvil.reheat_many", count)
                        !metal.isEmpty -> Component.translatable("temperandtang.anvil.reheat", metal.hoverName)
                        else -> message
                    }
                    prompt("cold", hint, 0x82DDFF)
                }
                confirm != null -> prompt("preview", name, WorkshopText.STAGE)
                working && !started -> prompt("ready", Component.translatable("temperandtang.anvil.strike"), 0x74F4AC)
                !working && status in listOf("hammer", "insert_hammer", "wrong_hammer", "worn_hammer", "flux", "blueprint",
                    "quality", "lock_quality", "lapis", "repair", "invalid_weapon", "edge_grade", "need_experience", "edge_previous") ->
                    prompt("blocked", message, 0xFF9177)
                else -> AnvilPrompt.update(view, ItemStack.EMPTY, Component.empty(), null,
                    WorkshopText.STAGE, null, cancel)
            }
        }
        if (notice != null || help || (!explainedBesideAnvil && !working && status != "heating" && status != "quenching" && !(action=="quench" && QuenchGrip.current?.held==true)) ||
            (working && detail && face == 0 && state.getControl("progress") == 0f)) {
            text.append(Component.literal("\n")).append(WorkshopText.style(message, color))
        }
        if (action == "strike" && status != "ready" && status != "disabled") {
            val hasSheet = !state.getItem(ThermalStations.BLUEPRINT).isEmpty
            val hasPattern = hasSheet || data.stringOrEmpty("pattern_id").isNotEmpty() ||
                (0..8).any { !state.getItem(ThermalStations.grid(it)).isEmpty }
            val started = state.getControl("progress") > 0f
            val hint = when {
                started && data.booleanOrFalse("precision_refining") -> "cancel_refining"
                started -> "clear_pattern_hint"
                reforging -> "cancel_reforge"
                hasPattern -> "cancel_pattern"
                else -> null
            }
            if (status == "blueprint" && (!scribeLocked || help) && !hasSheet && notice == null) text.append(Component.literal("\n")).append(
                WorkshopText.style(Component.translatable("temperandtang.short.craft_blanks"), WorkshopText.MUTED))
            if (hint != null && (help || started || reforging)) {
                text.append(Component.literal("\n")).append(WorkshopText.style(
                    Component.translatable("temperandtang.short.$hint"), if (started) WorkshopText.COST else WorkshopText.MUTED))
            } else if (hint == null && !help && notice == null) {
                text.append(Component.literal("\n")).append(WorkshopText.style(
                    Component.translatable("temperandtang.short.reforge_key", key("R")), WorkshopText.MUTED))
            }
        }
        if (working && detail && action == "finish" && step == null && edge == null) {
            val fixed = Maintenance.repair(input, state.getItem(FinishingStation.MATERIAL), 1.0)
            if (!fixed.isEmpty) text.append(Component.literal("\n")).append(WorkshopText.style(
                Component.translatable("temperandtang.short.restore", input.damageValue - fixed.damageValue), WorkshopText.BENEFIT))
        }
        if (previous != null && !paid && !waiting && !help && status != "empty_cursor" && state.getControl("progress") == 0f) {
            val hint = if (rework) "leave_rework" else "offer_rework"
            text.append(Component.literal("\n")).append(WorkshopText.style(
                Component.translatable("temperandtang.short.$hint"), WorkshopText.BENEFIT))
        }
        if (step != null && working) {
            val title = Component.translatable("temperandtang.finish_name." + step.finish.key).append(step.numeral)
            val goal = if (rework && previous != null && previous.accuracy >= step.accuracy / 100.0)
                Component.translatable("temperandtang.short.beat_score", title, WorkshopDescriptions.score(previous.accuracy))
            else Component.translatable("temperandtang.edge.target", title, step.accuracy)
            text.append(Component.literal("\n")).append(WorkshopText.style(goal, WorkshopText.QUANTITY))
        }
        if (edge != null && working) {
            text.append(Component.literal("\n")).append(WorkshopText.style(Component.translatable(
                "temperandtang.edge.target", Component.translatable(edge.translation), edge.accuracy), WorkshopText.QUANTITY))
        }
        if (status == "ready" && action != "heat" || paid) {
            val result = state.getOutput("result")
            val equipment = if (ThermalState.blank(result)) WorkpieceAppearance.shown(result) else result
            Craftsmanship.grade(equipment)?.let { grade ->
                text.append(Component.literal("\n")).append(WorkshopText.craftsmanship(grade))
            }
        }
        if(working && action=="strike" && data.booleanOrFalse("precision_refining"))text.append(Component.literal("\n")).append(WorkshopText.style(Component.translatable("temperandtang.short.refining_accuracy",WorkshopText.number(data.intOrZero("refining_accuracy"))),WorkshopText.MUTED))
        fun warn(key:String, vararg args:Any) {
            text.append(Component.literal("\n")).append(WorkshopText.style(
                Component.translatable("temperandtang.meter."+key,*args), WorkshopText.COST))
        }
        if (working && action == "strike" && data.booleanOrFalse("precision_refining")) {
            if (state.getControl("progress") == 0f) warn("commit") else if (help) warn("abandon")
        }
        if (working && action=="finish") {
            if (state.getControl("unreachable") > 0f) warn("blocked", data.intOrZero("hammer_ceiling"))
            else if (help && (step != null || edge != null)) warn("finish_cost")
        }
        if (status=="ready" || paid || waiting) {
            val out = if (paid) state.getItem(FinishingStation.FINISHED) else state.getOutput("result")
            val slots = Minecraft.getInstance().player?.inventory?.storageItems()
            if (!out.isEmpty && slots!=null && slots.none { it.isEmpty } &&
                slots.filter { net.minecraft.world.item.ItemStack.isSameItemSameComponents(it,out) }
                    .sumOf { it.maxStackSize-it.count } < out.count) warn("space")
        }
        if(working && action=="finish" && TemperAndTang.config.finishCost() > 0)text.append(Component.literal("\n")).append(WorkshopText.style(Component.translatable("temperandtang.short.cost",WorkshopText.number(TemperAndTang.config.finishCost())),WorkshopText.MUTED))
        val choosingFinish = action == "finish" && status.startsWith("insert_")
        if (!busy && (help || action == "quench" || choosingFinish || data.intOrZero("yield") > 0)) {
            val needs:Component=when(action) {
                "strike"->if(data.booleanOrFalse("reforging"))Component.translatable("temperandtang.short.reforge_needs")else ingredients((0..8).map {item(data.stringOrEmpty("ghost_$it"))})
                "heat"->if(status=="fuel")Component.translatable("temperandtang.short.fuel_types")else if(process=="alloy" && data.intOrZero("yield")==0)Component.translatable("temperandtang.short.alloy_help")else if(data.intOrZero("yield")>0 && process!="heat")Component.translatable("temperandtang.short.hearth_yield",WorkshopText.number(data.intOrZero("yield")),WorkshopText.number(state.getControl("fuel_cost").toInt()))else if(stock.isEmpty)Component.translatable("temperandtang.short.fuel_types")else Component.translatable("temperandtang.short.fuel",WorkshopText.number(state.getControl("fuel_cost").toInt()))
                "quench"->Component.translatable("temperandtang.short.water", data.intOrZero("water_charges"))
                else->if (TemperAndTang.config.finishCost() == 0) Component.translatable("temperandtang.short.finish_supplies")
                    else Component.translatable("temperandtang.short.finish_cost",WorkshopText.number(TemperAndTang.config.finishCost()),state.getItem(FinishingStation.MATERIAL).takeUnless {it.isEmpty}?.hoverName?:Component.translatable("temperandtang.short.treatment"))
            }
            text.append(Component.literal("\n")).append(WorkshopText.style(if(action=="quench" || batch)needs else Component.translatable("temperandtang.short.needs",needs),WorkshopText.MUTED))
            if(action=="strike" && !data.booleanOrFalse("reforging"))text.append(WorkshopText.style(Component.translatable("temperandtang.patterns.hint"),WorkshopText.STAGE))
        }
        if(help) {
            text.append(Component.literal("\n"))
            val extra=if(working)Component.translatable("temperandtang.short.rhythm_help")else when(action) {
                "strike"->Component.translatable("temperandtang.guide.pattern_keys",key("B"),key("R"))
                "heat"->Component.translatable(if (process=="alloy") "temperandtang.book.alloy" else "temperandtang.short.heat_help")
                "quench"->Component.translatable("temperandtang.short.quench_help")
                else->Component.translatable("temperandtang.short.finish_help")
            }
            text.append(WorkshopText.style(extra,WorkshopText.MUTED))
            if(action=="strike" && !stock.isEmpty)text.append(Component.literal("\n")).append(WorkshopDescriptions.material(stock,true,(0..8).map {i->state.getItem(ThermalStations.grid(i)).takeUnless {it.isEmpty}?:item(data.stringOrEmpty("ghost_$i"))}))
            if(action=="finish" && !stock.isEmpty)WeaponFinishes.ingredient(state.getItem(FinishingStation.MATERIAL))?.let {finish->text.append(Component.literal("\n")).append(WorkshopDescriptions.finish(stock,finish,rework))}
        }
        return text
    }
}

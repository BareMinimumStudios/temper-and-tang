package com.bareminimumstudios.temperandtang.station

import com.bareminimumstudios.temperandtang.WorkshopMilestone
import com.bareminimumstudios.temperandtang.content.SupplyWorkshopBlock
import com.bareminimumstudios.temperandtang.content.WorkshopSupply
import com.bareminimumstudios.temperandtang.platform.encodeStack
import net.minecraft.nbt.ListTag

import com.bareminimumstudios.temperandtang.platform.workshopServer

import com.bareminimumstudios.temperandtang.platform.recipeById
import com.bareminimumstudios.temperandtang.platform.recipeId
import com.bareminimumstudios.temperandtang.platform.serverRecipes
import com.bareminimumstudios.temperandtang.platform.workshopResult

import com.bareminimumstudios.temperandtang.platform.booleanOrFalse
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.api.TemperAndTangApi
import com.bareminimumstudios.temperandtang.content.BarrelWater
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.content.WorkshopBlock
import com.bareminimumstudios.temperandtang.content.returnVessel
import com.bareminimumstudios.temperandtang.content.bindWorkshopItems
import com.bareminimumstudios.temperandtang.smithing.*
import com.pockyl.diegesis.api.Diegesis
import com.pockyl.diegesis.api.state.*
import com.pockyl.diegesis.api.station.*
import kotlin.math.abs
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.RecipeType
import com.bareminimumstudios.temperandtang.platform.recipesOfType
import com.bareminimumstudios.temperandtang.platform.variants
import com.bareminimumstudios.temperandtang.platform.workshopIngredient
import net.minecraft.world.level.block.Blocks

object ThermalStations {
    private fun stationSupply(station: StationContext): WorkshopSupply? {
        val level = station.level()
        if (station.isClientSide || station.blockState().block !is SupplyWorkshopBlock || !level.getBlockState(station.pos()).`is`(station.blockState().block)) return null
        return level.getBlockEntity(station.pos()) as? WorkshopSupply
            ?: WorkshopSupply(station.pos(), station.blockState()).also { level.setBlockEntity(it) }
    }

    private fun bindSupply(station: StationContext, slot: String) {
        if (!station.state().isBound(slot)) stationSupply(station)?.let { station.state().bindSlots(slot, it) }
    }

    private val WATER = SlotRef.of("water")
    val STOCK = SlotRef.of("stock")
    val ADDITIVE = SlotRef.of("additive")
    val FUEL = SlotRef.of("fuel")
    val HAMMER = SlotRef.of("hammer")
    val WORKPIECE = SlotRef.of("workpiece")
    val GEAR = SlotRef.of("gear")
    val FLUX = SlotRef.of("flux")
    val BLUEPRINT = SlotRef.of("blueprint")
    fun grid(index: Int) = SlotRef.of("grid", index)
    private val gridSlots = (0..8).map(::grid)
    private val shapingStockSlots = gridSlots + GEAR
    private fun active() = TemperAndTang.config.thermalEnabled.get()
    private fun snapshot(a: ItemStack, b: ItemStack) = a.count == b.count && ItemStack.isSameItemSameComponents(a,b)
    private fun sound(s: StationContext, event: SoundEvent, volume: Float, pitch: Float) =
        s.level().playSound(null,s.pos(),event,SoundSource.BLOCKS,volume,pitch)
    private fun note(s: StationContext, status: String, target: ItemStack = ItemStack.EMPTY, ghosts: List<ItemStack>? = null) {
        val before = s.state().data()
        val data = before.copy()
        data.putString("status", status)
        if (target.isEmpty) data.remove("target") else data.putString("target", BuiltInRegistries.ITEM.getKey(target.item).toString())
        if (ghosts == null && data.contains("ghost_0")) for (i in 0..8) data.remove("ghost_$i")
        if (ghosts != null) for (i in 0..8) data.putString("ghost_$i", if (ghosts[i].isEmpty) "" else BuiltInRegistries.ITEM.getKey(ghosts[i].item).toString())
        if (data != before) s.state().setData(data)
    }
    fun register() {
        for(name in listOf("charcoal_hearth","alloy_forge","nether_alloy_forge")) Diegesis.station(TemperAndTang.id(name)).block { TemperContent.block(name) }
            .anchor(WorkshopBlock::anchor)
            .schema(StationSchema.builder()
                .slots("stock",1,SlotRules.DEFAULT.kept().maxStack(8).accepts { if(name=="charcoal_hearth")WorkshopPlans.heatable(it) else WorkshopPlans.stock(it) })
                .slots("fuel",1,SlotRules.DEFAULT.kept().accepts(WorkshopFuel::accepts))
                .slots("additive",1,SlotRules.DEFAULT.kept().maxStack(8).accepts {name!="charcoal_hearth" && it.`is`(TemperAndTangApi.ALLOY_ADDITIVES)})
                .control("hatch",ControlSpec.button()).control("heat",ControlSpec.button()).control("progress",ControlSpec.range(0f,100f,0f).locked())
                .control("fuel_cost",ControlSpec.range(0f,64f,1f).locked()).output("result").build())
            .hidesBlocks(WorkshopBlock::span).exclusive().openWhen { player,pos,state -> !player.isSpectator && active() && WorkshopBlock.ensureSpace(player.level(),pos,state,player) }.logic { station ->
                stationSupply(station)?.let { supply ->
                    supply.bindHeatingSlots(station.state())
                    supply.heating
                } ?: Hearth()
            }.register()
        Diegesis.station(TemperAndTang.id("shaping_anvil")).block { TemperContent.block("shaping_anvil") }
            .blocks(Blocks.ANVIL,Blocks.CHIPPED_ANVIL,Blocks.DAMAGED_ANVIL)
            .anchor(WorkshopBlock::anchor)
            .schema(StationSchema.builder()
                .slots("grid",9,SlotRules.DEFAULT.kept().maxStack(1))
                .slots("hammer",1,SlotRules.DEFAULT.kept().maxStack(1).accepts(FinishingStation::isHammer))
                .slots("workpiece",1,SlotRules.DEFAULT.kept().maxStack(8).accepts { false })
                .slots("gear",1,SlotRules.DEFAULT.kept().maxStack(1).accepts(GearSupport::supported))
                .slots("flux",1,SlotRules.DEFAULT.kept().accepts {it.item==TemperContent.item("smithing_flux")})
                .slots("blueprint",1,SlotRules.DEFAULT.kept().maxStack(1).accepts {Blueprints.blank(it) || (Blueprints.filled(it) && BlueprintStudies.id(it).isEmpty())})
                .control("scribe",ControlSpec.button()).control("mode",ControlSpec.button())
                .control("accuracy",ControlSpec.range(0f,100f,0f).locked()).control("misses",ControlSpec.range(0f,10000f,0f).locked())
                .control("target",ControlSpec.range(0f,120f,0f).locked())
                .control("period",ControlSpec.range(0f,120f,0f).locked())
                .control("perfect_window",ControlSpec.range(0f,8f,0f).locked())
                .control("phrase_size",ControlSpec.range(0f,3f,0f).locked())
                .control("phrase_step",ControlSpec.range(0f,3f,0f).locked())
                .control("next_gap",ControlSpec.range(0f,120f,0f).locked())
                .control("combo",ControlSpec.range(0f,40f,0f).locked()).control("window",ControlSpec.range(0f,10f,0f).locked())
                .control("phase",ControlSpec.range(0f,1f,0f).locked()).control("last_score",ControlSpec.range(0f,1f,0f).locked())
                .control("strike",ControlSpec.button())
                .control("progress",ControlSpec.range(0f,40f,0f).locked()).control("required",ControlSpec.range(1f,40f,6f).locked())
                .control("clean",ControlSpec.range(0f,40f,0f).locked()).control("beat",ControlSpec.range(0f,1f,0f).locked())
                .output("result").build())
            .exclusive().openWhen { player,pos,state -> !player.isSpectator && active() && WorkshopBlock.ensureSpace(player.level(),pos,state,player) && (state.`is`(TemperContent.block("shaping_anvil")) || TemperAndTang.config.vanillaAnvilWorkshop.get() && player.isShiftKeyDown) }.logic { context -> bindWorkshopItems(context); Shaper() }.register()
        Diegesis.station(TemperAndTang.id("quenching_trough")).block { TemperContent.block("quenching_trough") }
            .anchor(WorkshopBlock::anchor)
            .schema(StationSchema.builder()
                .slots("stock",1,SlotRules.DEFAULT.kept().maxStack(8).accepts { ThermalState.pending(it) || WorkshopPlans.metal(it) })
                .slots("water",1,SlotRules.DEFAULT.maxStack(1).accepts(BarrelWater::canFill))
                .control("progress",ControlSpec.range(0f,100f,0f).locked())
                .output("result").build())
            .exclusive().openWhen { player,_,_ ->
                active() && !player.isSpectator
            }.logic { context -> bindWorkshopItems(context); Trough(stationSupply(context)) }.register()
    }
    internal class Hearth(private val changed: () -> Unit = {}) : StationLogic {
        private var pendingLoad: CompoundTag? = null
        private var lastTick = Long.MIN_VALUE
        private var viewOpen = false
        private var loadedAt = Long.MAX_VALUE
        override fun mayTake(s: StationContext, player: Player, slot: SlotRef) =
            HotMetalHandling.allowPickup(player, s.state().getItem(slot))

        private var nextPump = 0L
        private var forcedDraft = 0
        private var boosted = false
        // Closing a dismantled hearth must not start a new batch and spend its fuel.
        fun cancelQueuedStart() { loadedAt = Long.MAX_VALUE }

        private fun tryLoadedBatch(s: StationContext, operator: Player?) {
            loadedAt = Long.MAX_VALUE
            if (viewOpen && !s.isClientSide && operator != null && !operator.isSpectator &&
                active() && !busy && !completed && !s.state().getItem(FUEL).isEmpty) startBatch(s)
        }

        val elapsed get()=heatedTicks
        val duration get()=(end-start).toInt()
        val busy get() = start >= 0 || pendingLoad?.booleanOrFalse("working")==true
        val readyForPickup get() = completed || pendingLoad?.booleanOrFalse("completed")==true
        val burning get() = start >= 0 && !fuelPaused
        fun needsDetachedTick(): Boolean =
            !viewOpen && (start >= 0 || pendingLoad?.booleanOrFalse("working") == true)

        fun loadBatch(batch: CompoundTag) {
            pendingLoad = batch.takeUnless { it.isEmpty }
        }

        // Persist the terms of a paid smelt or cast. The same recipe ID can
        // have a different cost or yield after a reload while the chunk is away.
        private var terms: CompoundTag? = null
        private fun batchTerms(s: StationContext, recipe: WorkshopPlans.Heating): CompoundTag? {
            val holder = recipe.nativeRecipe ?: return null
            return CompoundTag().apply {
                putString("recipe", holder.recipeId().toString())
                putString("process", recipe.process)
                putInt("duration", HearthProcesses.duration(recipe, input.count))
                putInt("additive", recipe.additiveCost)
                putBoolean("advanced", recipe.requiresAdvanced)
                put("result", recipe.output.encodeStack(s.level().registryAccess()))
            }
        }

        fun saveBatch(): CompoundTag = pendingLoad ?: CompoundTag().also {
            if (completed) it.putBoolean("completed", true)
            if (start >= 0) {
                it.putBoolean("working", true)
                terms?.let { batch -> it.put("terms", batch.copy()) }
                it.putInt("heated_ticks", heatedTicks)
                it.putInt("burn_remaining", burnRemaining)
                plan?.let { recipe ->
                    it.putString("process", recipe.process)
                    it.putString("output", BuiltInRegistries.ITEM.getKey(recipe.output.item).toString())
                }
            }
        }

        private fun restore(s: StationContext) {
            val saved = pendingLoad ?: return
            pendingLoad = null
            input = s.state().getItem(STOCK).copy()
            supplement = s.state().getItem(ADDITIVE).copy()
            completed = saved.booleanOrFalse("completed") && !input.isEmpty
            if (!completed && saved.booleanOrFalse("working")) {
                val recipe = resolve(s, input) ?: return
                if (recipe.process != saved.stringOrEmpty("process") ||
                    BuiltInRegistries.ITEM.getKey(recipe.output.item).toString() != saved.stringOrEmpty("output")) return
                val restored = batchTerms(s, recipe)
                // Older saves only recorded the process and output ID.
                if (saved.contains("terms") && restored != saved.compoundOrEmpty("terms")) return
                terms = restored
                start = s.level().gameTime
                val duration = HearthProcesses.duration(recipe, input.count)
                end = start + duration
                heatedTicks = saved.intOrZero("heated_ticks").coerceIn(0, duration - 1)
                burnRemaining = saved.intOrZero("burn_remaining").coerceAtLeast(0)
                fuelPaused = burnRemaining == 0
                plan = recipe
            }
        }

        private fun resolve(s:StationContext,stock:ItemStack):WorkshopPlans.Heating? {
            if(s.blockState().`is`(TemperContent.block("charcoal_hearth")))return if(s.state().getItem(ADDITIVE).isEmpty)WorkshopPlans.heating(stock,s.level())else null
            return HearthProcesses.alloy(stock,s.state().getItem(ADDITIVE),s.level())?.takeIf {!it.requiresAdvanced || s.blockState().`is`(TemperContent.block("nether_alloy_forge"))}
        }
        override fun onOpen(s:StationContext,player:Player) {
            bindSupply(s, "fuel")
            viewOpen = true
            WorkshopRecovery.opened(s,player)
            updateOutputs(s)
        }
        override fun onClose(s: StationContext, player: Player) {
            // Diegesis has already removed the operator from users() on close.
            if (loadedAt != Long.MAX_VALUE) tryLoadedBatch(s, player)
            viewOpen = false
            WorkshopRecovery.closed(s, player)
        }
        private var start = -1L
        private var end = -1L
        private var plan: WorkshopPlans.Heating? = null
        private var input = ItemStack.EMPTY
        private var completed = false
        private var heatedTicks = 0
        private var burnRemaining = 0
        private var fuelPaused = false
        private var supplement=ItemStack.EMPTY
        private var previewSupplement=ItemStack.EMPTY
        private var committing=false
        private var previewStock = ItemStack.EMPTY
        private var preview: WorkshopPlans.Heating? = null
        private var previewTick = -20L
        private fun reset(s: StationContext) {
            start = -1; end = -1; completed = false; plan = null; terms = null
            heatedTicks = 0; burnRemaining = 0; fuelPaused = false
            changed()
            s.state().setControl("progress",0f); s.state().setOutput("result",ItemStack.EMPTY)
        }
        override fun onSlotChanged(s: StationContext, slot: SlotRef) {
            // Moving a leftover additive cannot turn a paid cast back into raw stock.
            if (slot == ADDITIVE && completed) return
            if (!s.isClientSide && !committing && viewOpen && (slot == STOCK || slot == ADDITIVE || slot == FUEL)) loadedAt = s.level().gameTime + 4L
            if (!committing && (slot == STOCK || slot == ADDITIVE)) {
                reset(s)
                val stamped = ThermalState.normalize(s.state().getItem(STOCK),s.level())
                if(!snapshot(stamped,s.state().getItem(STOCK)))s.state().setItem(STOCK,stamped)
            }
        }
        private fun burnAvailable(s: StationContext, fuel: ItemStack): Int {
            if (!WorkshopFuel.accepts(fuel) || (fuel.count != 1 && !WorkshopFuel.remainder(fuel).isEmpty)) return 0
            return WorkshopFuel.burnTime(fuel, s.level(), s.pos())
        }

        private fun ignite(s: StationContext, fuel: ItemStack, burn: Int) {
            burnRemaining = burn
            val remainder = WorkshopFuel.remainder(fuel)
            s.state().setItem(FUEL, if (remainder.isEmpty) fuel.copy().also { it.shrink(1) } else remainder)
        }

        override fun onCustomAction(s: StationContext, player: Player, action: String, data: CompoundTag) {
            if (action == "pump") {
                if (viewOpen && active() && s.operatedBy(player) &&
                    player.inventoryMenu.carried.isEmpty && start >= 0 && burnRemaining > 0 && !fuelPaused &&
                    s.blockState().block == TemperContent.block("charcoal_hearth") && s.level().gameTime >= nextPump) {
                    // One squeeze adds at most twelve ticks. Faster firing costs the same fuel per unit of work.
                    nextPump = s.level().gameTime + 24L
                    forcedDraft = 12
                }
                return
            }
            if (action == "heat") onButton(s, player, action)
            if (action != "list_patterns" || !active() || !viewOpen || !s.operatedBy(player)) return
            // Use the same recipe manager as the active station, including on dedicated servers.
            val entries = ListTag()
            val level = s.level()
            val recipes = level.serverRecipes()
            val registries = level.registryAccess()
            fun add(id: ResourceLocation, output: ItemStack, inputs: List<Pair<List<ItemStack>, Int>>) {
                if (entries.size >= 512 || output.isEmpty || inputs.any { it.first.isEmpty() }) return
                entries.add(CompoundTag().also { entry ->
                    entry.putString("id", id.toString())
                    entry.put("result", output.encodeStack(registries))
                    entry.putString("ingredients", inputs.joinToString(" ") { (options, count) ->
                        count.toString() + "*" + options.take(16).joinToString("|") { BuiltInRegistries.ITEM.getKey(it.item).toString() }
                    })
                })
            }
            if (s.blockState().block == TemperContent.block("charcoal_hearth")) {
                for (holder in recipes.recipesOfType(RecipeType.SMELTING)) {
                    val recipe = holder.value()
                    val inputs = recipe.workshopIngredient().variants().filter(HearthProcesses::listedRefiningInput)
                    if (inputs.isEmpty()) continue
                    val result = recipe.workshopResult(registries)
                    if (WorkshopPlans.stock(result)) add(holder.recipeId(), result, listOf(inputs to 1))
                }
            } else {
                val advanced = s.blockState().block == TemperContent.block("nether_alloy_forge")
                for (holder in recipes.recipesOfType(AlloyRecipes.TYPE)) {
                    val recipe = holder.value()
                    if (!advanced && recipe.requiresAdvanced) continue
                    add(holder.recipeId(), recipe.result, listOf(recipe.primary.variants() to recipe.primaryCount,
                        recipe.additive.variants() to recipe.additiveCount))
                }
            }
            s.effect(TemperAndTang.id("pattern_list"), "stock", CompoundTag().also { it.put("patterns", entries) })
        }
        override fun onButton(s: StationContext, player: Player, control: String) {
            if (control == "hatch") {
                if (active() && s.operatedBy(player))
                    s.effect(TemperAndTang.id("toggle_hatch"), "hatch", CompoundTag())
                return
            }
            if (control != "heat" || !active() || !s.operatedBy(player) || start >= 0 || completed) return
            startBatch(s)
        }
        private fun startBatch(s:StationContext) {
            forcedDraft = 0
            boosted = false
            val stock = s.state().getItem(STOCK)
            if (stock.isEmpty || ThermalState.hot(stock,s.level()) && s.state().getItem(ADDITIVE).isEmpty) { updateOutputs(s); return }
            val candidate = resolve(s,stock) ?: return
            val duration = HearthProcesses.duration(candidate,stock.count)
            val fuel = s.state().getItem(FUEL)
            val burn = burnAvailable(s, fuel)
            if (burn <= 0) {
                note(s, "fuel")
                return
            }
            loadedAt = Long.MAX_VALUE
            plan = candidate; input = stock.copy(); supplement=s.state().getItem(ADDITIVE).copy(); start = s.level().gameTime; end = start + duration
            terms = batchTerms(s, candidate)
            ignite(s, fuel, burn)
            changed()
            sound(s,SoundEvents.FIRECHARGE_USE,0.45f,0.85f)
            updateOutputs(s)
        }
        // Reloading datapacks replaces even unchanged recipe instances. Only
        // carry paid heat forward if this batch still has the same terms.
        private fun currentPlan(s: StationContext): WorkshopPlans.Heating? {
            val previous = plan ?: return null
            val recipe = previous.nativeRecipe ?: return previous
            val id = recipe.recipeId()
            if (s.level().serverRecipes().recipeById(id).orElse(null)?.value() === recipe.value()) return previous
            val next = resolve(s, input) ?: return null
            if (terms != batchTerms(s, next)) return null
            plan = next
            return next
        }

        override fun tick(s: StationContext) {
            if (s.isClientSide) return
            val tick = s.level().gameTime
            if (tick == lastTick) {
                s.state().pollStorages()
                updateOutputs(s)
                return
            }
            lastTick = tick
            restore(s)
            val stock = s.state().getItem(STOCK)
            if (!active()) {
                if (start >= 0 || completed) reset(s)
                note(s, "disabled")
                return
            }
            if (tick >= loadedAt) tryLoadedBatch(s, s.users().singleOrNull())
            if (completed) {
                val cooled = ThermalState.normalize(stock, s.level())
                if (cooled !== stock) {
                    s.state().setItem(STOCK, cooled)
                    input = cooled.copy()
                }
            }
            if (start >= 0) {
                val candidate = currentPlan(s)
                if (candidate == null || !snapshot(stock,input) || !snapshot(s.state().getItem(ADDITIVE),supplement)) {
                    reset(s)
                } else {
                    val duration = end - start
                    if (burnRemaining == 0) {
                        val fuel = s.state().getItem(FUEL)
                        val burn = burnAvailable(s, fuel)
                        if (burn > 0) ignite(s, fuel, burn)
                    }
                    boosted = false
                    val wasPaused=fuelPaused
                    fuelPaused = burnRemaining == 0
                    if(wasPaused!=fuelPaused) changed()
                    if (!fuelPaused && s.level().gameTime > start) {
                        val step=if (forcedDraft>0 && burnRemaining>=2 && heatedTicks+1<duration) 2 else 1
                        boosted = step==2
                        if (boosted) forcedDraft--
                        burnRemaining-=step
                        heatedTicks+=step
                        if (heatedTicks % 20 < step) changed()
                    }
                    if (heatedTicks >= duration) {
                        val hot = ThermalState.heated(candidate.output,s.level())
                        committing=true
                        try {
                            if(candidate.additiveCost>0)s.state().setItem(ADDITIVE,s.state().getItem(ADDITIVE).copy().also {it.shrink(candidate.additiveCost)})
                            s.state().setItem(STOCK,hot)
                        } finally {committing=false}
                        input = hot.copy(); supplement=s.state().getItem(ADDITIVE).copy(); completed = true; start = -1; changed()
                        if (candidate.process == "alloy") sound(s, SoundEvents.ANVIL_LAND, .22f, 1.5f)
                        else sound(s,SoundEvents.FURNACE_FIRE_CRACKLE,0.5f,1.2f)
                    } else if (!fuelPaused && s.level().gameTime % 40L == 0L) {
                        sound(s,SoundEvents.FURNACE_FIRE_CRACKLE,0.25f,1f)
                    }
                }
            }
            updateOutputs(s)
        }
        override fun updateOutputs(s: StationContext) {
            val stock = s.state().getItem(STOCK)
            restore(s)
            val ready = active() && completed && snapshot(stock,input)
            val progress = when {
                ready -> 100f
                start >= 0 -> 100f * heatedTicks / (end - start)
                else -> 0f
            }
            s.state().setControl("progress", progress)
            s.state().setOutput("result",if (ready) stock.copy() else ItemStack.EMPTY)
            val candidate = if (start < 0 && !completed) {
                if (!snapshot(stock,previewStock) || !snapshot(s.state().getItem(ADDITIVE),previewSupplement) || s.level().gameTime-previewTick >= 20) {
                    previewStock=stock.copy(); previewSupplement=s.state().getItem(ADDITIVE).copy(); preview=resolve(s,stock); previewTick=s.level().gameTime
                }
                preview
            } else plan
            val burn = if (candidate == null) 0 else burnAvailable(s, s.state().getItem(FUEL))
            val fuelCost = if (candidate != null && burn > 0)
                (HearthProcesses.duration(candidate, stock.count) - 1) / burn + 1
            else 0
            s.state().setControl("fuel_cost", fuelCost.toFloat())
            note(s,when { !active()->"disabled"; ready->if (ThermalState.hot(stock,s.level())) "ready" else "ready_cold"; start>=0 && fuelPaused->"fuel_paused"; start>=0->"heating"; stock.isEmpty->"stock"; ThermalState.hot(stock,s.level()) && s.state().getItem(ADDITIVE).isEmpty->"already_hot"; candidate != null && burn <= 0 -> "fuel"; candidate==null->"recipe"; else->"idle" },candidate?.output?:stock)
            val metadata=s.state().data().copy()
            val seconds = if (start >= 0) ((duration - heatedTicks + 19) / 20).coerceAtLeast(0) else 0
            metadata.putInt("seconds_left", seconds)
            metadata.putBoolean("boosted",boosted && start>=0 && !fuelPaused)
            metadata.putBoolean("recovering",start>=0 && s.level().gameTime<nextPump)
            val process=candidate?.process ?: when {
                !s.blockState().`is`(TemperContent.block("charcoal_hearth")) -> "alloy"
                HearthProcesses.refinable(stock) -> "refine"
                else -> "heat"
            }
            metadata.putString("process",process)
            metadata.putInt("yield", if (ready) stock.count else candidate?.output?.count ?: 0)
            if(metadata!=s.state().data())s.state().setData(metadata)
        }
        override fun takeOutput(s: StationContext, player: Player, output: String): ItemStack {
            val stock = s.state().getItem(STOCK)
            if (!s.operatedBy(player) || output != "result" || !active() || !completed || !snapshot(stock,input)) return ItemStack.EMPTY
            if (!HotMetalHandling.allowPickup(player, stock)) return ItemStack.EMPTY
            val result = ThermalState.normalize(stock,s.level()).copy(); s.state().setItem(STOCK,ItemStack.EMPTY); reset(s)
            return result
        }
    }
    private class Shaper : StationLogic {
        private val timing=WorkshopRhythm.Measurement()
        private fun refining() = if (reforgeMode) null else plan()?.recipe as? PrecisionRefiningRecipe
        private data class RefiningAttempt(val plan:WorkshopPlans.Forming,val inputs:List<ItemStack>)
        private var refiningAttempt:RefiningAttempt?=null
        private val removal = BreakSettlement()
        private var plans=emptyList<WorkshopPlans.Forming>()
        private var index=0
        private var explicitPattern = false
        private var reforgeMode=false
        private var committedTarget=ItemStack.EMPTY
        private var committedCost=0
        private var work:HammerWork?=null
        private fun stocks(s: StationContext) = gridSlots.map { s.state().getItem(it) }
        private fun player(s:StationContext)=s.users().firstOrNull()
        private fun plan()=plans.getOrNull(index)
        private val progress=AnvilProgress()
        private fun pattern()=if(reforgeMode)"reforge" else plan()?.id.toString()
        private fun penalty(s:StationContext):CompoundTag? {
            val recipe=refining() ?: return null
            val registry=s.level().registryAccess()
            return CompoundTag().apply {
                if(!recipe.failure.isEmpty)put("workpiece",recipe.failure.encodeStack(registry))
                plan()!!.remainders(stocks(s)).forEachIndexed { i,stack ->
                    if(!stack.isEmpty)put("grid"+i,stack.encodeStack(registry))
                }
            }
        }
        private fun watchRefining(s:StationContext) {
            refiningAttempt=RefiningAttempt(plan()!!,stocks(s).map(ItemStack::copy))
            removal.watch(s,"grid") { reset(s) }
        }
        private fun reset(s:StationContext) {
            progress.discard(s)
            removal.clear()
            val attempt=refiningAttempt
            refiningAttempt=null
            if(attempt!=null && s.state().getItem(WORKPIECE).isEmpty && attempt.inputs.zip(stocks(s)).all {(before,current)->snapshot(before,current)}) {
                val recipe=attempt.plan.recipe as PrecisionRefiningRecipe
                val remaining=attempt.plan.remainders(attempt.inputs)
                val wear=work?.hits?:0
                for(i in 0..8)s.state().setItem(grid(i),remaining.getOrNull(i)?.copy()?:ItemStack.EMPTY)
                val hammer=s.state().getItem(HAMMER).copy().also {it.damageValue+=wear}
                s.state().setItem(HAMMER,if(hammer.damageValue>=hammer.maxDamage)ItemStack.EMPTY else hammer)
                s.state().setItem(WORKPIECE,recipe.failure.copy())
                committedTarget=recipe.failure.copy();committedCost=wear
            }
            work=null
            for(key in listOf("progress","clean","accuracy","misses","beat","target","phase","last_score"))s.state().setControl(key,0f)
        }
        private fun refresh(s:StationContext) {
            val previous=plan()?.id?:ResourceLocation.tryParse(s.state().data().stringOrEmpty("pattern_id"))
            plans=WorkshopPlans.forming(s.level())
            index = plans.indexOfFirst { it.id == previous }
            if (index < 0) explicitPattern = false
            reset(s)
        }
        private fun target(s:StationContext)=if(!s.state().getItem(WORKPIECE).isEmpty && !committedTarget.isEmpty)committedTarget else if(!s.state().getItem(GEAR).isEmpty)s.state().getItem(GEAR) else if(reforgeMode)ItemStack.EMPTY else plan()?.preview(s.level().registryAccess())?:ItemStack.EMPTY
        private fun required(s: StationContext): Int {
            val state = s.state()
            if (!state.getItem(WORKPIECE).isEmpty && committedCost > 0) return committedCost
            work?.let { return it.requiredBlows }
            val gear = state.getItem(GEAR)
            if (gear.isEmpty) return plan()?.required() ?: 6
            return (CraftRules.reforgeStrikes(TemperAndTang.config.shapingStrikes.get(), GearSupport.armor(gear)) +
                WorkshopRhythm.profile(gear).extraStrikes).coerceAtMost(40)
        }
        private fun status(s:StationContext):String {
            if(!active() || progress.reserved())return "disabled"
            if(!s.state().getItem(WORKPIECE).isEmpty)return "ready"
            val gear=s.state().getItem(GEAR)
            if(reforgeMode && gear.isEmpty)return "insert_gear"
            if(!gear.isEmpty) {
                if(stocks(s).any {!it.isEmpty})return "clear_pattern"
                if(!Craftsmanship.canReforge(ThermalState.airCooled(gear,s.level())))return "repair"
                if(!ThermalState.hot(gear,s.level()))return "hot_gear"
                if(s.state().getItem(FLUX).item!=TemperContent.item("smithing_flux"))return "flux"
            } else {
                val selected=plan()?:return "pattern"
                if(!selected.current(s.level()))return "reload"
                val target=selected.recipe.workshopResult(s.level().registryAccess())
                val smith = player(s) ?: return "pattern"
                if (BlueprintStudies.missingPattern(smith, selected.id.toString()) != null) return "study"
                if(GearSupport.blueprint(target) && Blueprints.pattern(s.state().getItem(BLUEPRINT))!=selected.id.toString())return "blueprint"
                if(!selected.matches(stocks(s),s.level()))return "pattern"
                // A partial layout can exactly match a different recipe. Do not start its clock.
                if (!explicitPattern) return "preview"
                if(!selected.hot(stocks(s),s.level()))return "hot"
                if(work==null && !selected.polishing && !Craftsmanship.canReforge(selected.assemble(stocks(s),s.level())))return "repair"
            }
            val hammer=s.state().getItem(HAMMER)
            if (hammer.isEmpty) return "hammer"
            if (!FinishingStation.isHammer(hammer)) return "wrong_hammer"
            if (!FinishingStation.hammerReady(hammer, required(s))) return "worn_hammer"
            return "work"
        }
        override fun mayPlace(s:StationContext,player:Player,slot:SlotRef,stack:ItemStack):Boolean {
            if (refiningAttempt != null || progress.reserved() || !s.state().getItem(WORKPIECE).isEmpty) return false
            // Diegesis quick-move also visits invisible slots. Apply the same rules to both paths.
            val reforge = if (s.isClientSide) s.state().data().booleanOrFalse("reforging") else reforgeMode
            return when (slot) {
                in gridSlots -> !reforge && !FinishingStation.isHammer(stack) &&
                    stack.item != TemperContent.item("smithing_flux") && !Blueprints.blank(stack) && !Blueprints.filled(stack)
                GEAR -> reforge && GearSupport.supported(stack)
                FLUX -> reforge && stack.item == TemperContent.item("smithing_flux")
                BLUEPRINT -> !reforge
                HAMMER -> FinishingStation.isHammer(stack)
                else -> false
            }
        }
        override fun mayTake(s:StationContext,player:Player,slot:SlotRef)=refiningAttempt==null && !progress.reserved() &&
            HotMetalHandling.allowPickup(player, s.state().getItem(slot))
        override fun onClose(s:StationContext,player:Player) {
            if(s.isClientSide)return
            if(progress.close(s,work)) {
                removal.clear()
                refiningAttempt=null
            }
            reset(s)
            WorkshopRecovery.closed(s,player)
        }
        override fun onOpen(s:StationContext,player:Player) {
            WorkshopRecovery.opened(s,player)
            val savedPattern=progress.open(s,player)
            explicitPattern=false
            refresh(s)
            if(savedPattern!=null) {
                val choice=plans.indexOfFirst { it.id.toString()==savedPattern }
                if(choice>=0) { index=choice; explicitPattern=true }
            }
            val state=s.state()
            reforgeMode = !state.getItem(GEAR).isEmpty ||
                (!state.getItem(FLUX).isEmpty && stocks(s).all { it.isEmpty } && state.getItem(BLUEPRINT).isEmpty)
            onSlotChanged(s,BLUEPRINT)
            timing.begin(s)
            updateOutputs(s)
            if(savedPattern!=null) {
                if(progress.restore(s,work,pattern(),target(s),if(work==null)null else penalty(s))) {
                    if(refining()!=null)watchRefining(s)
                } else work=null
                updateOutputs(s)
            }
        }
        override fun onSlotChanged(s:StationContext,slot:SlotRef) {
            if(slot==GEAR && !s.state().getItem(GEAR).isEmpty)reforgeMode=true
            if(slot==BLUEPRINT) {
                val match=plans.indexOfFirst {it.id.toString()==Blueprints.pattern(s.state().getItem(BLUEPRINT))}
                if(match>=0) {index=match;explicitPattern=true}
            }
            if(s.state().getItem(WORKPIECE).isEmpty) {
                // A partly filled axe pattern can be a complete shovel recipe.
                // Only infer a pattern while the player hasn't selected one.
                if (!explicitPattern && Blueprints.pattern(s.state().getItem(BLUEPRINT)).isEmpty() &&
                    (work?.hits ?: 0) == 0 && !reforgeMode && s.state().getItem(GEAR).isEmpty &&
                    plan()?.matches(stocks(s),s.level()) != true) {
                    val matching=plans.indexOfFirst {it.matches(stocks(s),s.level())}
                    index=matching
                }
                reset(s)
            }
        }
        override fun onCustomAction(s:StationContext,player:Player,action:String,data:CompoundTag) {
            if (!progress.current(s) || progress.reserved()) return
            if (WorkshopRhythm.aim(s, player, action, work, active())) return
            if(action=="timing_ack"){timing.acknowledge(s,player,data);return}
            if (action == "list_patterns") {
                if (!active() || !s.operatedBy(player) || reforgeMode) return
                // Refresh resets hammer timing and settles partial refining attempts.
                // Browsing during a job must leave both the attempt and its output alone.
                val readOnly = (work?.hits ?: 0) > 0 || refiningAttempt != null || !s.state().getItem(WORKPIECE).isEmpty
                if (!readOnly && (plans.isEmpty() || plan()?.current(s.level()) == false)) refresh(s)
                val entries = ListTag()
                val registries = s.level().registryAccess()
                for (plan in plans.take(1024)) {
                    val result = plan.preview(registries)
                    if (result.isEmpty) continue
                    entries.add(CompoundTag().also {
                        it.putString("id", plan.id.toString())
                        it.put("result", result.encodeStack(registries))
                        it.putString("ingredients", plan.bookIngredients())
                        it.putBoolean("blueprint", plan.requiresBlueprint)
                        BlueprintStudies.missingPattern(player, plan.id.toString())?.let { id -> it.putString("study", id) }
                        it.putBoolean("refining", plan.polishing)
                        it.putInt("hits", plan.required())
                    })
                }
                s.effect(TemperAndTang.id("pattern_list"), "pattern", CompoundTag().apply {
                    put("patterns", entries)
                    putBoolean("read_only", readOnly)
                    putInt("scribe_level", TemperAndTang.config.blueprintMastery.get())
                })
                return
            }
            if(action=="select_pattern") {
                if (s.isClientSide || !active() || player.isSpectator || reforgeMode || (work?.hits ?: 0) > 0 ||
                    refiningAttempt != null || !s.state().getItem(WORKPIECE).isEmpty ||
                    !player.inventoryMenu.carried.isEmpty || !s.operatedBy(player)) return
                val chosen=plans.indexOfFirst {it.id.toString()==data.stringOrEmpty("pattern")}
                if(chosen<0 || !plans[chosen].current(s.level()))return
                explicitPattern=true;index=chosen;reset(s);updateOutputs(s);return
            }
            if(action in setOf("strike","scribe","mode","clear_pattern"))onButton(s,player,action)
        }

        // The focused station hides vanilla action-bar messages. Send a short, localizable cue.
        private fun notice(s: StationContext, key: String, count: Int = 0) {
            s.effect(TemperAndTang.id("anvil_notice"), "blueprint", CompoundTag().apply {
                putString("key", key)
                putInt("count", count)
                if (key == "study.need") putString("study", s.state().data().stringOrEmpty("study"))
            })
        }

        private fun inscribe(s: StationContext, player: Player) {
            fun tell(key: String) = notice(s, key)
            val state = s.state()
            if (!player.inventoryMenu.carried.isEmpty) return tell("station.empty_cursor")
            if (!state.getItem(WORKPIECE).isEmpty) return tell("thermal.scribe_collect")
            if (refiningAttempt != null || (work?.hits ?: 0) > 0) return tell("thermal.scribe_busy")
            if (reforgeMode) return tell("thermal.scribe_mode")
            val selected = plan()?.takeIf { it.current(s.level()) } ?: return tell("thermal.scribe_select")
            val id = selected.id.toString()
            val sheet = state.getItem(BLUEPRINT)
            if (Blueprints.pattern(sheet) == id) return tell("thermal.scribe_matched")
            if (!sheet.isEmpty && !Blueprints.blank(sheet)) return tell("short.swap_sheet")
            if (BlueprintStudies.missingPattern(player, id) != null) return tell("study.need")
            val level = player.workshopServer()?.let { SmithingProgress.get(it).level(player.uuid) } ?: 0
            val required = TemperAndTang.config.blueprintMastery.get()
            if (level < required) return notice(s, "thermal.blueprint_mastery", required)
            if (sheet.isEmpty) return tell("thermal.scribe_blank")
            val name = selected.preview(s.level().registryAccess()).hoverName
            explicitPattern = true
            state.setItem(BLUEPRINT, Blueprints.make(id, name))
            sound(s, SoundEvents.BOOK_PAGE_TURN, 0.6f, 1f)
            reset(s)
            updateOutputs(s)
            tell("thermal.scribe_done")
        }

        override fun onButton(s:StationContext,player:Player,control:String) {
            if(!progress.current(s) || progress.reserved() || !active() || !s.operatedBy(player))return
            if (control == "scribe") {
                if (!s.isClientSide && !player.isSpectator) inscribe(s, player)
                return
            }
            if(!s.state().getItem(WORKPIECE).isEmpty || !player.inventoryMenu.carried.isEmpty)return
            if (control == "clear_pattern") {
                if (s.isClientSide || player.isSpectator) return
                val state = s.state()
                val slots = gridSlots + listOf(BLUEPRINT, GEAR, FLUX)
                val occupied = slots.filter { !state.getItem(it).isEmpty }
                if (occupied.any { !HotMetalHandling.canLift(player, state.getItem(it)) }) return notice(s, "short.equip_tongs")
                // Settle committed refining first. Never refund the original inputs of a paid attempt.
                if (refiningAttempt != null) {
                    // Remainders can differ from the inputs. Reserve space before committing wear.
                    val free = (0 until 36).count { player.inventory.getItem(it).isEmpty }
                    if (free < occupied.size) return notice(s, "craft.clear_space", occupied.size - free)
                    reset(s)
                }
                val returns = slots.filter { !state.getItem(it).isEmpty }
                // Plan the entire transfer on copies. A full pack may still have enough
                // space in matching stacks. Never merge different heat or maker data.
                val inventory = player.inventory
                val planned = (0 until 36).map { inventory.getItem(it).copy() }.toMutableList()
                for (slot in returns) {
                    val stack = state.getItem(slot).copy()
                    for (existing in planned) {
                        if (stack.isEmpty) break
                        if (existing.isEmpty || !ItemStack.isSameItemSameComponents(existing, stack)) continue
                        val count = minOf(stack.count, existing.maxStackSize - existing.count)
                        if (count > 0) {
                            existing.grow(count)
                            stack.shrink(count)
                        }
                    }
                    if (!stack.isEmpty) {
                        val free = planned.indexOfFirst { it.isEmpty }
                        if (free < 0) planned.add(stack) else planned[free] = stack
                    }
                }
                if (planned.size > 36) {
                    notice(s, "craft.clear_space", planned.size - 36)
                    return
                }
                reset(s)
                explicitPattern = false
                for (slot in returns) state.setItem(slot, ItemStack.EMPTY)
                planned.forEachIndexed { i, stack ->
                    if (!snapshot(inventory.getItem(i), stack)) inventory.setItem(i, stack)
                }
                inventory.setChanged()
                index = -1
                updateOutputs(s)
                notice(s, "thermal.pattern_cleared")
                return
            }
            if(refiningAttempt!=null && control!="strike")return
            if(plans.isEmpty())refresh(s)
            if(control=="mode") {
                if(stocks(s).any {!it.isEmpty} || listOf(GEAR, FLUX, BLUEPRINT).any { !s.state().getItem(it).isEmpty }) {
                    return notice(s, "craft.clear_mode")
                }
                explicitPattern=false;reforgeMode=!reforgeMode;reset(s);updateOutputs(s);return
            }
            if(control!="strike")return
            updateOutputs(s)
            if(status(s)!="work")return
            val job=work?:return
            val score=job.strike(WorkshopRhythm.evaluationTick(s.level().gameTime,player),TemperAndTang.config.strikeIntervalTicks.get(),s.level().gameTime)?:return
            if (refining() != null && refiningAttempt == null) {
                watchRefining(s)
            }
            if(!job.ready)progress.save(s,job,pattern(),target(s),penalty(s))
            SmithingFeedback.strike(s,"grid_4",score,job)
            if(job.ready) {
                val gear=s.state().getItem(GEAR)
                val reforging=!gear.isEmpty
                val hammerCost=job.requiredBlows
                val resultTarget=target(s).copy()
                val result=if(reforging) {
                    val forged=Craftsmanship.forge(ThermalState.airCooled(gear,s.level()),job.accuracy,player,"reforge:"+BuiltInRegistries.ITEM.getKey(gear.item))
                    if(forged.isEmpty)forged else ThermalState.unquenched(forged,s.level())
                } else plan()?.output(stocks(s),s.level(),player,job.perfect,job.accuracy)?:ItemStack.EMPTY
                if(result.isEmpty || result.count !in 1..(if(refining() != null)8 else 1))return
                progress.discard(s)
                removal.clear()
                refiningAttempt=null
                if(reforging) {
                    s.state().setItem(GEAR,ItemStack.EMPTY)
                    s.state().setItem(FLUX,s.state().getItem(FLUX).copy().also {it.shrink(1)})
                } else {
                    val remaining=plan()!!.remainders(stocks(s))
                    for(i in 0..8)s.state().setItem(grid(i),remaining.getOrNull(i)?.copy()?:ItemStack.EMPTY)
                }
                val worn=s.state().getItem(HAMMER).copy().also {it.damageValue+=hammerCost}
                s.state().setItem(HAMMER,if(worn.damageValue>=worn.maxDamage)ItemStack.EMPTY else worn)
                committedTarget=if(refining() != null)result.copy()else resultTarget;committedCost=hammerCost
                s.state().setItem(WORKPIECE,result)
                val failed = refining()?.let { job.accuracy < it.minimumAccuracy } == true
                if (!failed && !reforging && ThermalState.blank(result)) WorkshopMilestone.SHAPE.award(player)
                if (!failed && !player.isCreative) player.workshopServer()?.let {
                    val trade = when {
                        reforging -> Specialty.forGear(gear)
                        refining() != null -> Specialty.METALLURGY
                        else -> Specialty.forGear(resultTarget)
                    }
                    val progress = SmithingProgress.get(it)
                    val level = progress.specialties.level(player.uuid, trade)
                    val gain = CraftRules.trainingXp(CraftRules.earnedXp(job.accuracy, reforging), job.accuracy, level, reforging)
                    if (gain > 0) progress.award(player.uuid, gain, trade)
                }

            }
            updateOutputs(s)
        }
        override fun tick(s:StationContext) {
            if(s.isClientSide || !progress.current(s) || progress.reserved())return
            if(plans.isNotEmpty() && s.level().gameTime%20L==0L && plan()?.current(s.level())==false)refresh(s)
            if(refiningAttempt!=null && gridSlots.any { slot ->
                val stack = s.state().getItem(slot)
                WorkshopPlans.metal(stack) && !ThermalState.hot(stack, s.level())
            })reset(s)
            for (slot in shapingStockSlots) {
                val stack=s.state().getItem(slot)
                val cooled = ThermalState.normalize(stack, s.level())
                if (cooled !== stack) {
                    s.state().setItem(slot, cooled)
                    reset(s)
                }
            }
            val result = s.state().getItem(WORKPIECE)
            val cooled = ThermalState.normalize(result, s.level())
            if (cooled !== result) s.state().setItem(WORKPIECE, cooled)
            if (result.isEmpty && work != null && status(s) != "work") reset(s)
            if(work?.tick(WorkshopRhythm.evaluationTick(s.level().gameTime,player(s)))==true)progress.save(s,work)
            updateOutputs(s)
        }
        override fun updateOutputs(s:StationContext) {
            val state=s.state();val actual=state.getItem(WORKPIECE);val target=target(s)
            state.setOutput("result",if(active())actual.copy() else ItemStack.EMPTY)
            val status=status(s)
            if(status=="work" && work==null && !s.isClientSide) {
                work=WorkshopRhythm.create(required(s),WorkshopRhythm.profile(target,stocks(s)),s.level().gameTime,refining() != null)
            }
            val job=work
            WorkshopRhythm.sync(state,job,WorkshopRhythm.profile(target,stocks(s)))
            state.setControl("required",required(s).toFloat())
            state.setControl("progress",job?.hits?.toFloat()?:0f);state.setControl("clean",job?.perfect?.toFloat()?:0f)
            state.setControl("accuracy",((job?.accuracy?:0.0)*100).toFloat());state.setControl("misses",job?.misses?.toFloat()?:0f)
            state.setControl("target",((job?.target?:s.level().gameTime)-s.level().gameTime).toFloat().coerceIn(0f,120f))
            state.setControl("window",job?.window?.toFloat()?:0f);state.setControl("phase",job?.phase(s.level().gameTime)?:0f)
            state.setControl("beat",if(job!=null && abs(s.level().gameTime-job.target)<=job.perfectWindow)1f else 0f)
            state.setControl("last_score",job?.lastScore?.toFloat()?:0f)
            note(s,status,target,if(reforgeMode || !state.getItem(GEAR).isEmpty || !actual.isEmpty)List(9){ItemStack.EMPTY}else plan()?.ghosts)
            val data=state.data().copy();val before=data.copy()
            if (status == "blueprint") data.putInt("scribe_level", TemperAndTang.config.blueprintMastery.get())
            else data.remove("scribe_level")
            if (status == "study") {
                player(s)?.let { data.putString("study", BlueprintStudies.missingPattern(it, plan()?.id.toString()).orEmpty()) }
            } else data.remove("study")
            data.putString("pattern_id",plan()?.id?.toString().orEmpty());data.putBoolean("reforging",reforgeMode)
            // Report cold metal even before a partial layout matches a recipe.
            val cold = if (!reforgeMode && actual.isEmpty) stocks(s).filter {
                WorkshopPlans.metal(it) && !ThermalState.hot(it, s.level())
            } else emptyList()
            data.putInt("cold_slots", cold.size)
            data.putString("cold_metal", cold.firstOrNull()?.let { BuiltInRegistries.ITEM.getKey(it.item).toString() }.orEmpty())
            val core = if (reforgeMode) null else plan()?.core()
            if (core == null) data.remove("pattern_metal") else data.putString("pattern_metal", core.key)
            val refining = refining()
            data.putBoolean("precision_refining",refining!=null)
            data.putInt("refining_accuracy",((refining?.minimumAccuracy?:0.0)*100).toInt())
            data.putBoolean("refining_failed",refining!=null && !actual.isEmpty && actual.item!=refining.workshopResult(s.level().registryAccess()).item)
            player(s)?.let {p->p.workshopServer()?.let {server->val mastery=SmithingProgress.get(server);data.putInt("mastery",mastery.level(p.uuid));data.putLong("mastery_xp",mastery.xp(p.uuid))}}
            if(data!=before)state.setData(data)
        }
        override fun takeOutput(s:StationContext,player:Player,output:String):ItemStack {
            if(!progress.current(s) || !s.operatedBy(player) || output!="result" || !active())return ItemStack.EMPTY
            val result=s.state().getItem(WORKPIECE).copy()
            if (!HotMetalHandling.allowPickup(player, result)) return ItemStack.EMPTY
            if(result.isEmpty)return result
            s.state().setItem(WORKPIECE,ItemStack.EMPTY);reset(s);return result
        }
    }
    private class Trough(private val trough: WorkshopSupply?) : StationLogic {
        // A queued pour or late close belongs to the original barrel, even when
        // another player has already placed an identical one at this position.
        private fun current(s: StationContext) = s.isClientSide ||
            trough != null && !trough.isRemoved && s.level().getBlockEntity(s.pos()) === trough

        override fun mayTake(s: StationContext, player: Player, slot: SlotRef) =
            current(s) && (slot != STOCK || start < 0 && HotMetalHandling.allowPickup(player, s.state().getItem(slot)))
        override fun mayPlace(s: StationContext, player: Player, slot: SlotRef, stack: ItemStack) =
            current(s) && (slot != STOCK || start < 0 && (!ThermalState.hot(stack, s.level()) || HotMetalHandling.requireTongs(player)))

        override fun onOpen(s:StationContext,player:Player) {
            if (!s.isClientSide) {
                if (!current(s)) return
                if (trough != null) {
                    trough.quenchOpen = true
                    if (BarrelWater.finishDue(trough)) trough.publish()
                }
                val saved = trough?.quenchUntil ?: 0L
                reset(s)
                val stock = s.state().getItem(STOCK)
                if (!stock.isEmpty && saved != 0L) {
                    input = stock.copy()
                    completed = saved == -1L
                    if (!completed) {
                        end = saved
                        val span = kotlin.math.abs(trough?.quenchSpan ?: 0).takeIf { it in 10..208 }
                            ?: TemperAndTang.config.quenchingTicks.get()
                        start = (end - span).coerceAtLeast(0L)
                    }
                }
                updateOutputs(s)
            }
            WorkshopRecovery.opened(s,player)
        }
        override fun onClose(s: StationContext, player: Player) {
            if (trough != null && current(s)) {
                trough.quenchOpen = false
                BarrelWater.resumeClosed(trough)
            }
            WorkshopRecovery.closed(s, player)
        }
        private var start = -1L
        private var end = -1L
        private var input = ItemStack.EMPTY
        private var completed = false
        private fun reset(s: StationContext) { start=-1; end=-1; completed=false; s.state().setControl("progress",0f); s.state().setOutput("result",ItemStack.EMPTY) }
        override fun onSlotChanged(s: StationContext, slot: SlotRef) {
            if (slot == STOCK && current(s)) {
                if ((completed || start >= 0) && snapshot(s.state().getItem(STOCK), input)) return
                reset(s)
                trough?.quenchUntil = 0L
                s.state().setItem(STOCK,ThermalState.normalize(s.state().getItem(STOCK),s.level()))
            }
        }
        override fun onCustomAction(s: StationContext, player: Player, action: String, data: CompoundTag) {
            if (action=="quench") onButton(s,player,action)
            if (action!="lift" || !current(s) || !active() || !s.operatedBy(player) ||
                trough==null || trough.quenchSpan<=0 || start<0 || completed || trough.quenchUntil!=end ||
                !snapshot(input,s.state().getItem(STOCK)) || !HotMetalHandling.requireTongs(player)) return
            val now = s.level().gameTime
            val elapsed = (now-start).toInt()
            val window = timing(input).lift
            if (window.isEmpty() || elapsed<4 || now>=end) return
            // One attempt. Closing, reconnecting or spamming the action cannot reset it.
            trough.quenchSpan = -trough.quenchSpan
            trough.setChanged()
            val adjusted = (WorkshopRhythm.evaluationTick(now,player)-start).toInt()
            if ((elapsed in window || adjusted in window) && end-now>5L) {
                end=now+5L
                start=(end+trough.quenchSpan).coerceAtLeast(0L)
                trough.quenchUntil=end
                trough.publish()
            }
            updateOutputs(s)
        }
        private fun timing(stack:ItemStack)=QuenchTiming.forMetal(WorkshopRhythm.material(stack),
            TemperAndTang.config.quenchingTicks.get(),TemperAndTang.config.materialDifficulty.get())
        override fun onButton(s: StationContext, player: Player, control: String) {
            if (!current(s) || !active() || !s.operatedBy(player) || control != "quench" || start>=0 || completed) return
            val stock = s.state().getItem(STOCK)
            if (!ThermalState.hot(stock,s.level()) || BarrelWater.charges(s.level(), s.pos()) == 0) { updateOutputs(s); return }
            if (ThermalState.quenched(stock,s.level()).isEmpty) { note(s,"invalid"); return }
            if (!HotMetalHandling.requireTongs(player)) return
            if (!BarrelWater.spend(s.level(), s.pos())) return
            val duration=timing(stock).duration
            input=stock.copy(); start=s.level().gameTime; end=start+duration
            trough?.quenchSpan=duration
            trough?.quenchUntil = end
            trough?.publish()
            s.effect(TemperAndTang.id("quench_started"),"quench",CompoundTag().also {it.putInt("ticks",duration)})
            updateOutputs(s)
        }
        override fun tick(s: StationContext) {
            if (s.isClientSide || !current(s)) return
            if (!active()) { reset(s); note(s,"disabled"); return }
            // Process after the inventory transfer has settled. A cancelled transfer stays with the player.
            val vessel = s.state().getItem(WATER)
            if (!vessel.isEmpty) {
                val owner = s.users().singleOrNull() ?: return
                s.state().setItem(WATER, ItemStack.EMPTY)
                val before = BarrelWater.charges(s.level(), s.pos())
                val returned = if (start < 0) BarrelWater.pour(s.level(), s.pos(), owner, vessel) else vessel
                val after = BarrelWater.charges(s.level(), s.pos())
                if (after > before) s.effect(TemperAndTang.id("trough_pour"), "water", CompoundTag().apply {
                    putInt("from", before)
                    putInt("to", after)
                })
                if (!returned.isEmpty) owner.returnVessel(returned)
            }
            val stock=s.state().getItem(STOCK)
            if (start>=0) {
                if (!snapshot(stock,input)) reset(s)
                else if (s.level().gameTime>=end) {
                    val cold=ThermalState.quenched(stock,s.level())
                    if (!cold.isEmpty) {
                        s.state().setItem(STOCK,cold); input=cold.copy(); completed=true; start=-1
                        trough?.quenchUntil = -1L
                        sound(s,SoundEvents.BUCKET_EMPTY,0.4f,0.9f)
                    } else reset(s)
                }
            } else if (!completed) {
                val cooled = ThermalState.normalize(stock, s.level())
                if (cooled !== stock) s.state().setItem(STOCK, cooled)
            }
            updateOutputs(s)
        }
        override fun updateOutputs(s: StationContext) {
            val stock=s.state().getItem(STOCK)
            val ready=current(s) && active() && completed && snapshot(stock,input)
            s.state().setOutput("result",if (ready) stock.copy() else ItemStack.EMPTY)
            val progress = when {
                ready -> 100f
                start < 0 -> 0f
                else -> (100f * (s.level().gameTime - start) / (end - start).coerceAtLeast(1L)).coerceIn(0f, 100f)
            }
            s.state().setControl("progress", progress)
            val charges = BarrelWater.charges(s.level(), s.pos())
            val before = s.state().data()
            val data = before.copy()
            data.putInt("water_charges", charges)
            val window=if(start>=0 && (trough?.quenchSpan ?: 0)>0)timing(input).lift else IntRange.EMPTY
            val age=(s.level().gameTime-start).toInt()
            data.putInt("lift_phase", when {
                window.isEmpty() || age>window.last -> 0
                age<window.first -> 1
                else -> 2
            })
            data.putInt("lift_fill", if (window.isEmpty()) 0 else (age*100/window.first).coerceIn(0,100))
            if (start >= 0) data.putInt("quench_ticks", (end - start).toInt()) else data.remove("quench_ticks")
            if (data != before) s.state().setData(data)
            note(s,when { !active()->"disabled";ready->"ready";start>=0->"quenching";stock.isEmpty->"stock";!ThermalState.hot(stock,s.level())->"cold";charges == 0->"water";else->"idle" },stock)
        }
        override fun takeOutput(s: StationContext, player: Player, output: String): ItemStack {
            val stock=s.state().getItem(STOCK)
            if (!current(s) || !active() || !s.operatedBy(player) || output!="result" || !completed || !snapshot(stock,input)) return ItemStack.EMPTY
            trough?.quenchUntil = 0L
            val result=stock.copy(); s.state().setItem(STOCK,ItemStack.EMPTY); reset(s)
            if (WorkshopPlans.basicWeapon(result)) WorkshopMilestone.QUENCH.award(player)
            return result
        }
    }
}

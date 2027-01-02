package com.bareminimumstudios.temperandtang

import net.minecraft.world.entity.EquipmentSlot
import com.bareminimumstudios.temperandtang.compat.viewer.WorkshopDisplays
import com.bareminimumstudios.temperandtang.platform.createPailFixtureCow
import com.bareminimumstudios.temperandtang.platform.WorkshopFixturePlayer
import com.bareminimumstudios.temperandtang.platform.repairableWith
import com.bareminimumstudios.temperandtang.platform.storageItems

import com.bareminimumstudios.temperandtang.platform.assembleWorkshop
import com.bareminimumstudios.temperandtang.platform.recipeById
import com.bareminimumstudios.temperandtang.platform.recipeId
import com.bareminimumstudios.temperandtang.platform.recipesOfType
import com.bareminimumstudios.temperandtang.platform.serverRecipes
import com.bareminimumstudios.temperandtang.platform.variants
import com.bareminimumstudios.temperandtang.platform.workshopIngredients
import com.bareminimumstudios.temperandtang.platform.workshopResult
import com.bareminimumstudios.temperandtang.platform.workshopModifiers

import com.bareminimumstudios.temperandtang.platform.jewelryModifiers
import com.bareminimumstudios.temperandtang.content.jewelryTags
import com.bareminimumstudios.temperandtang.platform.applyJewelryStats
import com.bareminimumstudios.temperandtang.platform.refreshWornJewelry
import com.bareminimumstudios.temperandtang.content.JewelStat
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import com.bareminimumstudios.temperandtang.platform.verifyJewelrySlots
import com.bareminimumstudios.temperandtang.platform.decodeStack
import com.bareminimumstudios.temperandtang.platform.encodeStack

import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.booleanOrFalse
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.itemById
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.content.DopRules
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty

import com.bareminimumstudios.temperandtang.compat.WorkshopRecipes
import com.bareminimumstudios.temperandtang.content.BarrelWater
import com.bareminimumstudios.temperandtang.content.WorkshopSupply
import com.bareminimumstudios.temperandtang.content.PailWear
import com.bareminimumstudios.temperandtang.content.QuenchWater
import com.bareminimumstudios.temperandtang.content.WorkshopTab
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.content.WorkshopCatalog
import com.bareminimumstudios.temperandtang.smithing.*
import com.bareminimumstudios.temperandtang.station.FinishingStation as F
import com.bareminimumstudios.temperandtang.station.JewelerStation
import com.bareminimumstudios.temperandtang.station.Tiller
import com.bareminimumstudios.temperandtang.station.BowyerStation
import com.bareminimumstudios.temperandtang.smithing.BowCraft
import com.bareminimumstudios.temperandtang.smithing.BowFitting
import com.bareminimumstudios.temperandtang.station.ThermalStations as T
import com.google.gson.JsonParser
import com.mojang.authlib.GameProfile
import com.mojang.serialization.JsonOps
import com.pockyl.diegesis.api.Diegesis
import com.pockyl.diegesis.api.state.*
import com.pockyl.diegesis.api.station.StationContext
import com.pockyl.diegesis.impl.action.ActionHandler
import com.pockyl.diegesis.impl.action.StationAction
import io.netty.buffer.Unpooled
import java.util.UUID
import net.minecraft.commands.CommandSourceStack
import net.minecraft.core.*
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.*
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.server.MinecraftServer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.EquipmentSlotGroup
import net.minecraft.world.entity.ai.attributes.*
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.item.*
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.component.*
import net.minecraft.world.item.crafting.CraftingInput
import net.minecraft.world.item.crafting.CraftingRecipe
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.item.crafting.ShapedRecipe
import net.minecraft.world.item.crafting.SmithingRecipeInput
import net.minecraft.world.item.crafting.SmithingTransformRecipe
import com.bareminimumstudios.temperandtang.platform.enchantmentAt
import net.minecraft.world.inventory.AnvilMenu
import net.minecraft.world.inventory.EnchantmentMenu
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3

/** Explicit isolated diagnostics: no connected player's inventory, mastery, blocks or clock are changed. */
object CraftVerification {
    internal class Fixture(val source:CommandSourceStack,name:String, private val stationPos: BlockPos? = null, smithId:UUID=UUID.randomUUID()) {
        val type=Diegesis.stationType(TemperAndTang.id(name)).orElseThrow()
        val state=StationState(type.schema())
        var creativeMode = false
        val player=object:WorkshopFixturePlayer(source.level,BlockPos.ZERO,GameProfile(smithId,"SmithFixture")) {
            override fun isSpectator()=false
            override fun isCreative()=creativeMode
        }.also {
            it.experienceLevel=10
            if (name in setOf("charcoal_hearth","alloy_forge","nether_alloy_forge","shaping_anvil","quenching_trough"))
                it.setItemSlot(EquipmentSlot.OFFHAND, ItemStack(TemperContent.item("wooden_tongs")))
        }
        private val operators = mutableListOf(player)
        var sparks=0
        var patternList: CompoundTag? = null
        val context=object:StationContext {
            override fun type()=type
            override fun state()=state
            override fun level()=source.level
            override fun pos()=stationPos ?: BlockPos.containing(source.position)
            override fun blockState()=stationPos?.let(source.level::getBlockState) ?: TemperContent.block(name).defaultBlockState()
            override fun facing()=Direction.NORTH
            override fun users() = operators
            override fun effect(effect:ResourceLocation,node:String?,data:CompoundTag) {
                if (effect == TemperAndTang.id("hammer_strike")) sparks++
                if (effect == TemperAndTang.id("pattern_list")) patternList = data
            }
        }
        val logic=type.logic().create(context)
        init {logic.onOpen(context,player)}
        fun put(slot:SlotRef,stack:ItemStack) {state.setItem(slot,stack.copy());logic.onSlotChanged(context,slot);logic.updateOutputs(context)}
        fun press(key:String,custom:Boolean=true,data:CompoundTag=CompoundTag()) {ActionHandler.apply(context,logic,player,if(custom)StationAction.Custom(key,data)else StationAction.Press(key))}
        fun tick()=logic.tick(context)
        fun take()=logic.takeOutput(context,player,"result")
        fun rejectGuest(guest: Fixture, action: String) {
            check(guest.player !in context.users())
            val sparksBefore = sparks
            val progress = state.getControl("progress")
            logic.onButton(context, guest.player, action)
            check(progress == state.getControl("progress") && sparksBefore == sparks) { "A guest advanced the station" }
            check(logic.takeOutput(context, guest.player, "result").isEmpty) { "A guest collected the output" }
        }
        fun close() {
            // Match ActiveStation.removeUser, including when the last user leaves.
            operators.clear()
            logic.onClose(context, player)
            ActionHandler.returnItems(context, logic, player, true)
        }
        fun count(item:Item)=player.inventory.storageItems().filter {it.item==item}.sumOf {it.count}
        fun aim(): Boolean {
            val face = state.data().intOrZero("hammer_face")
            if (face != 0 && state.data().intOrZero("hammer_aim") != face) {
                press(if (face < 0) "left_face" else "right_face")
                check(state.data().intOrZero("hammer_aim") == face)
            }
            return state.getControl("target") == 0f
        }
    }
    private data class Job(val source:CommandSourceStack,val fixtures:List<Fixture>,val cleanup:()->Unit={},val step:()->Boolean)
    private val jobs=mutableMapOf<Pair<MinecraftServer,String>,Job>()
    private fun clean(job:Job) {job.cleanup();job.fixtures.forEach {SmithingProgress.get(job.source.server).forgetFixture(it.player.uuid)}}
    fun tick(server:MinecraftServer) {
        for((key,job) in jobs.toMap()) {
            if(key.first!==server)continue
            try {job.fixtures.forEach {it.tick()};if(job.step()) {jobs.remove(key);clean(job);job.source.sendSuccess({Component.literal("Craftsmanship "+key.second+" scenarios passed.")},false)}}
            catch(failure:Exception) {jobs.remove(key);clean(job);job.source.sendFailure(Component.literal("Craftsmanship verification failed: "+failure.message));TemperAndTang.logger.error("TEMPER_CRAFT_"+key.second.uppercase()+"_FAILED",failure)}
        }
    }
    fun stop(server:MinecraftServer) {jobs.filterKeys {it.first===server}.values.forEach(::clean);jobs.keys.removeIf {it.first===server}}
    private fun verifyAnvilResume(source:CommandSourceStack) {
        val level=source.level
        val pos=BlockPos.containing(source.position).above(8)
        val hammer=TemperContent.item("smithing_hammer")
        for (name in listOf("shaping_anvil","finishing_anvil")) {
            val block=TemperContent.block(name)
            check(level.getBlockState(pos).isAir && level.setBlockAndUpdate(pos,block.defaultBlockState()))
            val owner=UUID.randomUUID()
            val guest=UUID.randomUUID()
            fun open(id:UUID=owner)=Fixture(source,name,pos,id)
            try {
                val first=open()
                val slot=if(name=="shaping_anvil")T.HAMMER else F.HAMMER
                if(name=="shaping_anvil") {
                    val plan=WorkshopPlans.forming(level).first {it.recipe.workshopResult(level.registryAccess()).item==TemperContent.item("bronze_pickaxe")}
                    first.press("select_pattern",data=CompoundTag().also {it.putString("pattern",plan.id.toString())})
                    plan.ghosts.forEachIndexed {i,it->first.put(T.grid(i),if(WorkshopPlans.metal(it))ThermalState.heated(it,level)else it)}
                } else {
                    first.put(F.WEAPON, WeaponFinishes.preview(ItemStack(Items.IRON_CHESTPLATE), Finish.TEMPERED, .6))
                    first.put(F.MATERIAL,ItemStack(TemperContent.item("tempering_compound"),2))
                }
                first.put(slot,ItemStack(hammer))
                if (name == "finishing_anvil") first.press("retry_finish")
                first.press("strike")
                check(first.state.getControl("progress")==1f) { "$name failed setup" }
                val score=first.state.getControl("accuracy")
                val supply=level.getBlockEntity(pos) as WorkshopSupply
                first.close()
                val pause=checkNotNull(supply.hammerPause).copy()
                check(supply.saveWithoutMetadata(level.registryAccess()).compoundOrEmpty("hammerWork")==pause)
                check(supply.getUpdateTag(level.registryAccess()).compoundOrEmpty("hammerWork").isEmpty)
                val visitor=open(guest)
                check(visitor.state.getControl("progress")==0f)
                visitor.close()
                check(pause==supply.hammerPause)
                repeat(3) {
                    val next=open()
                    if (name == "finishing_anvil") check(next.state.getControl("rework") == 1f)
                    check(next.state.getControl("progress")==1f && next.state.getControl("accuracy")==score) { "$name lost score" }
                    next.press("strike")
                    if (name == "finishing_anvil") check(next.state.getControl("rework") == 1f)
                    check(next.state.getControl("progress")==1f && next.take().isEmpty)
                    check(next.state.getItem(slot).damageValue==0)
                    next.close()
                    check(pause==supply.hammerPause) { "$name changed beat on repeat exit" }
                }
                val edit=open()
                edit.put(slot,ItemStack(hammer).also {it.damageValue=1})
                edit.close()
                check(supply.hammerPause==null)
                val fresh=open()
                check(fresh.state.getControl("progress")==0f)
                if (name == "shaping_anvil") {
                    // Editing the inputs discarded the job. A new match is only a preview.
                    fresh.press("strike")
                    check(fresh.state.getControl("progress") == 0f && supply.hammerPause == null)
                    val pattern = fresh.state.data().stringOrEmpty("pattern_id")
                    check(pattern.isNotEmpty())
                    fresh.press("select_pattern", data = CompoundTag().also { it.putString("pattern", pattern) })
                } else {
                    check(fresh.state.getControl("rework") == 0f)
                    fresh.press("retry_finish")
                }
                fresh.press("strike")
                check(fresh.state.getControl("progress")==1f)
                check(supply.hammerPause!=null)
                val drops=supply.drainForRemoval()
                fresh.close()
                check(drops.count {it.item==hammer}==1 && supply.drainForRemoval().all {it.isEmpty} && supply.hammerPause==null)
                TemperAndTang.logger.info("ANVIL_RESUME_PASSED {}",name)
            } finally {
                (level.getBlockEntity(pos) as? WorkshopSupply)?.drainForRemoval()
                level.removeBlock(pos,false)
                for(id in listOf(owner,guest))SmithingProgress.get(source.server).forgetFixture(id)
            }
        }
    }

    private fun verifyBowyer(source: CommandSourceStack) {
        if (!TemperAndTang.config.bowyerEnabled.get()) return
        // Reject jumping directly to a tip, even if the button stays down.
        val recovery = Tiller(false, 1, 2, false, true)
        recovery.startService(false)
        repeat(2) { n ->
            for (x in 12..54 step 3) {
                val px=x*recovery.side
                val py=Tiller.edge(recovery.stage,px,recovery.left,recovery.right)
                if(x==12) recovery.grab(px,py) else recovery.move(px,py)
                recovery.tick()
                if(x==54) recovery.release(px,py)
            }
            check(recovery.hint == if(n==0) Tiller.Hint.CORRECT else Tiller.Hint.SHORT)
            check(recovery.cuts==0 && recovery.quality==100-4*n)
        }
        val jumped = Tiller(false, 1, 2)
        jumped.grab(-12,-17)
        jumped.move(-66,-10)
        repeat(12) { jumped.tick() }
        jumped.release(-66,-10)
        check(jumped.cuts == 0 && jumped.hint == Tiller.Hint.RUSHED)
        val skipped = Tiller(false, 1, 2)
        skipped.grab(-12, -17)
        for (at in listOf(14, 14, 21, 21, 66, 66)) {
            skipped.move(-at, Tiller.edge(skipped.stage, -at, skipped.left, skipped.right))
            skipped.tick()
        }
        skipped.release(-66, -10)
        check(skipped.cuts == 0 && skipped.hint == Tiller.Hint.RUSHED)
        fun imperfect(hold: Int, extend: Boolean = false): Int {
            val pass = Tiller(false, 1, 2)
            pass.grab(-12,-17)
            for (x in -16 downTo -66 step 5) {
                pass.move(x, Tiller.edge(pass.stage, x, pass.left, pass.right) + if (x > -40) 10 else 0)
                pass.tick()
            }
            if (extend) for (x in -67 downTo -95) {
                pass.move(x, Tiller.edge(pass.stage, x, pass.left, pass.right))
                pass.tick()
            }
            repeat(hold) { pass.tick() }
            pass.release(if (extend) -95 else -66,-10)
            check(pass.cuts == 1)
            val plan = BowyerStation.plan(listOf(ItemStack(Items.STICK,3), ItemStack(Items.STRING,3),ItemStack.EMPTY,ItemStack.EMPTY))!!
            val id=java.util.UUID.randomUUID()
            val saved=BowyerStation.checkpoint(id,plan,pass)
            val restored=checkNotNull(BowyerStation.resume(saved.copy(),id,plan,false))
            check(restored.snapshot()==pass.snapshot() && !restored.pathReady)
            check(BowyerStation.resume(saved,java.util.UUID.randomUUID(),plan,false)==null)
            check(BowyerStation.resume(saved.copy().also{ it.putInt("step5",101) },id,plan,false)==null)
            check(BowyerStation.resume(saved,id,plan.copy(grade=3),false)==null)
            return pass.quality
        }
        val score = imperfect(0)
        check(score < 100 && imperfect(100) == score && imperfect(0, extend = true) == score)
        check(!jumped.pathReady && !skipped.pathReady)
        val rushed = Tiller(true, 1, 2)
        rushed.grab(-68, 0)
        rushed.move(-42, 0)
        repeat(10) { rushed.tick() }
        check(!rushed.pathReady)
        rushed.release(-42, 0)
        check(rushed.cuts == 0 && rushed.hint == Tiller.Hint.RUSHED)
        for (stage in listOf(Tiller.Stage.STRING, Tiller.Stage.TEST)) {
            val goal = Tiller.drawGoal(stage)
            check(Tiller.drawHint(stage, 14, goal) == Tiller.Hint.FOLLOW)
            check(Tiller.drawHint(stage, 0, goal + 6) == Tiller.Hint.OVER)
            check(Tiller.drawHint(stage, 0, goal - 6) == Tiller.Hint.LIGHT)
            check(Tiller.drawHint(stage, 0, goal + 5) == Tiller.Hint.NONE)
        }
        for (perfect in 1..4) for (lag in 0..5) {
            val burst = com.bareminimumstudios.temperandtang.smithing.HammerWork(4,24,4,0) { 0 }
                .configureRhythm(100,100,10,perfect,8)
            burst.arm(100L)
            val start = burst.target+lag
            check(burst.strike(start)!=null)
            val firstGreen = burst.target-perfect
            check(firstGreen-start>=8 && burst.strike(firstGreen)==1.0)
            check(burst.strike(burst.target+perfect)==1.0)
        }
        for (rate in listOf(10f,16f,20f,30f)) for (ping in listOf(0,50,100,150,250,450)) {
            val correction = com.bareminimumstudios.temperandtang.smithing.RhythmLatency.ticks(ping,3,rate)
            val tick = com.bareminimumstudios.temperandtang.smithing.RhythmLatency.evaluationTick(100L+correction,ping,3,rate)
            check(tick==100L && correction in 0..3)
            val prediction = com.bareminimumstudios.temperandtang.smithing.RhythmLatency.contactLead(ping,3,rate)
            check(prediction in 0..6)
        }
        for (offset in -5..5) {
            val job = com.bareminimumstudios.temperandtang.smithing.HammerWork(4,24,4,0) { 0 }.withFaces(true)
            job.arm(100L)
            job.aimAt(job.face)
            val score = requireNotNull(job.strike(job.target+offset))
            check((score==1.0)==(kotlin.math.abs(offset)<=2))
            check(job.lastOffset==offset && !job.lastWrongFace && job.bestPossible==(3+score)/4)
            job.aimAt(-job.face)
            check(requireNotNull(job.strike(job.target))<=.25 && job.lastWrongFace)
            val best = job.bestPossible
            check(job.tick(job.target+30) && job.misses>0 && job.bestPossible<best)
        }
        for (sets in 1..16) {
            check(com.bareminimumstudios.temperandtang.station.BowyerStation.arrowCount(sets,89)==sets*4)
            check(com.bareminimumstudios.temperandtang.station.BowyerStation.arrowCount(sets,90)==minOf(64,sets*4+sets/4))
        }
        // The same visible release point must also be the best-scoring one.
        for(grain in -4..4) for(rank in listOf(0, 3, 6)) {
            val trial=Tiller(false,1,2,false,true,rank,grain)
            trial.startService(true)
            repeat(2) {
                val y=Tiller.drawGoal(trial.stage,grain)
                trial.grab(0,Tiller.REST)
                for(i in 1..14) {
                    trial.move(0,Tiller.REST+(y-Tiller.REST)*i/14)
                    trial.tick()
                }
                repeat(Tiller.settle(rank)) { trial.tick() }
                check(trial.pathReady)
                trial.release(0,y)
            }
            check(trial.stage==Tiller.Stage.DONE && trial.tension==100 && trial.quality==100)
        }
        TemperAndTang.logger.info("BOW_DRAW_TARGETS_PASSED")
        val bench = Fixture(source, "bowyers_bench")
        val guest = Fixture(source, "bowyers_bench")
        val shaft = SlotRef.of("shaft")
        val binding = SlotRef.of("binding")
        val point = SlotRef.of("point")
        val hook = SlotRef.of("catch")
        try {
            val hot = ThermalState.heated(ItemStack(Items.IRON_INGOT), source.level)
            bench.put(point, hot)
            check(!bench.logic.mayTake(bench.context, bench.player, point))
            check(!bench.logic.mayPlace(bench.context, bench.player, point, hot))
            bench.player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack(TemperContent.item("wooden_tongs")))
            check(bench.logic.mayTake(bench.context, bench.player, point))
            bench.put(point, ItemStack.EMPTY)
            bench.put(shaft, ItemStack(Items.STICK, 6))
            bench.put(binding, ItemStack(Items.STRING, 3))
            bench.put(hook, ItemStack(Items.TRIPWIRE_HOOK))
            bench.press("work")
            check(bench.state.getControl("phase") == 0f) { "Incomplete crossbow became a bow" }
            bench.put(hook, ItemStack.EMPTY)
            bench.logic.onCustomAction(bench.context, guest.player, "work", CompoundTag())
            check(bench.state.getControl("phase") == 0f)
            bench.press("work")
            repeat(5) { bench.tick() }
            check(!bench.logic.mayTake(bench.context, bench.player, shaft))
            check(!bench.logic.mayPlace(bench.context, bench.player, binding, ItemStack(Items.STRING)))
            bench.press("cancel")
            check(bench.logic.mayTake(bench.context, bench.player, shaft))
            check(bench.state.getItem(shaft).count == 6 && bench.take().isEmpty)
            bench.press("work")
            fun value(key: String) = bench.state.getControl(key).toInt()
            fun complete(cross: Boolean = false) {
                val actions = value("actions")
                check(actions in 2..12)
                repeat(12) {
                    if (value("phase") == 0) return
                    val step = value("shavings")
                    check(value("actions")==actions && step in 0 until actions)
                    val stage = Tiller.Stage.entries[value("phase")]
                    val side = value("side")
                    fun send(action: String, index: Int) {
                        val (x,y) = when (stage) {
                            Tiller.Stage.STOCK -> 0 to -26 + 71*index/12
                            Tiller.Stage.MOUNT -> 0 to -46 + 29*index/12
                            Tiller.Stage.LOCK -> -75 + 75*index/12 to 8
                            Tiller.Stage.TRIGGER -> 55 - 55*index/12 to 32
                            Tiller.Stage.STRING,Tiller.Stage.TEST -> 0 to 12 + (Tiller.drawGoal(stage,value("grain"))-12)*index/12
                            Tiller.Stage.POINT, Tiller.Stage.FEATHER -> side*(68-26*index/12) to 0
                            else -> {
                                val pos = side*(12+(if (cross) 41 else 54)*index/12)
                                pos to Tiller.edge(stage,pos,value("left"),value("right"),cross,value("grain"))
                            }
                        }
                        bench.press(action, true, CompoundTag().apply {
                            putInt("stage",stage.ordinal)
                            putInt("step",step)
                            putInt("x",x)
                            putInt("y",y)
                        })
                    }
                    send("grab",0)
                    for (tick in 1..12) {
                        send("move",tick)
                        bench.tick()
                    }
                    if (stage == Tiller.Stage.STRING || stage == Tiller.Stage.TEST) {
                        val rank=value("fit_rank")
                        if (rank==6) check(value("path_ready")==0)
                        repeat(Tiller.settle(rank)) { bench.tick() }
                    }
                    check(value("path_ready") == 1) { "No release cue on a valid $stage stroke" }
                    send("release",12)
                    check(value("path_ready") == 0)
                    send("release",12)
                    check(if (value("phase")==0) value("actions")==0 && step+1==actions
                        else value("actions")==actions && step+1<actions)
                    check(value("phase")==0 || value("shavings")==step+1) { "Failed $stage with hint ${value("hint")}" }
                }
                error("Bowyer did not finish")
            }
            bench.press("grab",true,CompoundTag().apply {
                putInt("stage",1)
                putInt("step",0)
                putInt("x",12)
                putInt("y",-17)
            })
            check(value("hint") != 0 && value("shavings")==0)
            complete()
            check(bench.logic.takeOutput(bench.context, guest.player, "result").isEmpty)
            val bow = bench.take()
            check(bow.item == Items.BOW && bench.take().isEmpty && !BowCraft.canRefine(bow))
            check(BowCraft.record(bow) != null && bow.maxDamage > ItemStack(Items.BOW).maxDamage)
            val bonuses = bow.workshopModifiers().modifiers().map { it.modifier() }
            for (id in listOf("bowyer_tension", "bowyer_flex")) {
                check(bonuses.single { it.id() == TemperAndTang.id(id) }.amount() > 0.0)
            }
            check(bench.state.getItem(shaft).count == 3 && bench.state.getItem(binding).isEmpty)
            if (TemperAndTang.config.bowyerArrows.get()) {
                bench.put(binding, ItemStack(Items.FEATHER, 4))
                bench.put(point, ItemStack(Items.FLINT, 4))
                bench.press("work")
                complete()
                val stack = bench.take()
                check(stack.item == Items.ARROW && stack.count == 12 && bench.take().isEmpty)
                check(bench.state.getItem(binding).count == 1 && bench.state.getItem(point).count == 1)
            }
            val power = source.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.POWER)
            val worn = ItemStack(Items.BOW).apply {
                damageValue = maxDamage - 1
                enchant(power, 2)
                set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Willow"))
            }
            check(BowyerStation.guideItem(bow) == null)
            check(BowyerStation.guideItem(worn) == Items.BOW)
            check(BowyerStation.guideItem(ItemStack(Items.CROSSBOW)) == Items.CROSSBOW)
            bench.put(shaft,worn)
            bench.put(binding,ItemStack(Items.STRING))
            bench.put(point,ItemStack(Items.LEATHER))
            bench.press("work")
            complete()
            val refit = bench.take()
            check(refit.hoverName.string == "Willow" && refit.enchantments.getLevel(power) == 2)
            check(refit.maxDamage > worn.maxDamage && refit.maxDamage - refit.damageValue == 1)
            check(!BowCraft.canRefine(refit) && BowCraft.record(worn) == null)
            bench.put(shaft,refit)
            bench.put(binding,ItemStack(Items.STRING))
            bench.put(point,ItemStack(Items.LEATHER))
            bench.press("work")
            check(value("phase")==0 && bench.take().isEmpty)
            val crossbow = ItemStack(Items.CROSSBOW).apply { damageValue = maxDamage / 2 }
            bench.put(shaft, crossbow)
            bench.press("work")
            check(value("left") + value("right") in 3..4)
            check(value("phase")==Tiller.Stage.BALANCE.ordinal)
            complete(true)
            val improved = bench.take()
            check(improved.item == Items.CROSSBOW && !BowCraft.canRefine(improved))
            check(kotlin.math.abs(improved.damageValue * 2 - improved.maxDamage) <= 2)
            check(bench.take().isEmpty)
            bench.put(shaft,ItemStack(Items.STICK,3))
            bench.put(binding,ItemStack(Items.STRING,2))
            bench.put(point,ItemStack(Items.IRON_INGOT))
            bench.put(hook,ItemStack(Items.TRIPWIRE_HOOK))
            bench.press("work")
            check(value("phase") == Tiller.Stage.STOCK.ordinal)
            fun dragStock(action: String, y: Int) = bench.press(action,true,CompoundTag().apply {
                putInt("stage",Tiller.Stage.STOCK.ordinal)
                putInt("step",0)
                putInt("x",0)
                putInt("y",y)
            })
            dragStock("grab",-26)
            dragStock("move",45)
            repeat(8) { bench.tick() }
            dragStock("release",45)
            check(value("phase")==Tiller.Stage.STOCK.ordinal && value("path_ready")==0)
            check(value("quality") < 100 && bench.take().isEmpty)
            bench.press("cancel")
            check(bench.take().isEmpty && bench.state.getItem(hook).count == 1)
            bench.press("work")
            complete(true)
            val built = bench.take()
            check(built.item == Items.CROSSBOW && BowCraft.record(built) != null)
            for (frame in com.bareminimumstudios.temperandtang.smithing.BowPattern.entries) {
                bench.put(shaft,ItemStack(Items.STICK,frame.sticks))
                bench.put(binding,ItemStack(Items.STRING,frame.thread))
                bench.put(point,ItemStack(frame.material,frame.fittings))
                if (frame.crossbow) bench.put(hook,ItemStack(Items.TRIPWIRE_HOOK))
                fun train(xp: Int) {
                    bench.player.jewelryTags().filter { it.startsWith("temperandtang.bowyer.") }.forEach { bench.player.removeTag(it) }
                    bench.player.addTag("temperandtang.bowyer.$xp")
                }
                train(10*(frame.level-1)-1)
                bench.press("work")
                check(value("phase")==0 && bench.take().isEmpty)
                train(10*(frame.level-1))
                bench.press("work")
                complete(frame.crossbow)
                val made = bench.take()
                check(BowCraft.record(made)?.stringOrEmpty("frame") == frame.key)
                check(!BowCraft.canRefine(made) && bench.take().isEmpty)
                val included = (frame.builtIn?.ordinal ?: -1)+1
                fun pull(stack: ItemStack) = com.bareminimumstudios.temperandtang.platform.frameDuration(stack)
                check(pull(made) == frame.pullTicks - if (included >= 2) 2 else 0)
                check(BowCraft.next(made) == BowFitting.entries[included])
                val fitted = made.copy()
                var expectedDamage = (if (frame.crossbow) 1000 else 600) + frame.damageDelta + BowFitting.entries.take(included).sumOf { it.cap }
                for (step in BowFitting.entries.drop(included)) {
                    BowCraft.upgrade(fitted, step, 5, step.skill)
                    expectedDamage += step.cap/2
                    check(pull(fitted) == frame.pullTicks - if (step.ordinal >= 1) 2 else 0)
                    check(BowCraft.record(fitted)?.intOrZero("damage") == expectedDamage)
                    val mark = requireNotNull(BowCraft.record(fitted))
                    check(mark.stringOrEmpty("frame") == frame.key && mark.intOrZero("gain") == step.cap/2)
                }
                check(BowCraft.next(fitted) == null)
            }
            val supplies = listOf(ItemStack(Items.COPPER_INGOT),ItemStack(TemperContent.item("bronze_ingot")),
                ItemStack(Items.IRON_INGOT),ItemStack(TemperContent.item("steel_ingot")),
                Lapidary.finished("diamond",5).stack(),ItemStack(Items.NETHERITE_INGOT))
            for (start in listOf(refit,built)) {
                var weapon = start.copy()
                val old = requireNotNull(BowCraft.record(start))
                val cross = start.item == Items.CROSSBOW
                for ((i, step) in BowFitting.entries.withIndex()) {
                    check(BowCraft.next(weapon) == step && BowyerStation.accepts(0,weapon))
                    fun train(xp: Int) {
                        bench.player.jewelryTags().filter { it.startsWith("temperandtang.bowyer.") }.forEach { bench.player.removeTag(it) }
                        bench.player.addTag("temperandtang.bowyer.$xp")
                    }
                    bench.put(shaft,weapon.copy())
                    bench.put(binding,ItemStack(Items.STRING))
                    bench.put(point, supplies[if (i == 0) 1 else i-1].copy())
                    train(90)
                    bench.press("work")
                    check(value("phase")==0 && bench.take().isEmpty)
                    bench.put(point,supplies[i].copy())
                    train((step.level-1)*10 - 1)
                    bench.press("work")
                    check(value("phase")==0 && bench.take().isEmpty)
                    train((step.level-1)*10)
                    bench.press("work")
                    check(value("phase")!=0)
                    bench.press("cancel")
                    check(bench.take().isEmpty && bench.state.getItem(point).count==1)
                    bench.press("work")
                    if (step == BowFitting.COPPER) {
                        val side = value("side")
                        val phase = value("phase")
                        val px = side*12
                        val py = Tiller.edge(Tiller.Stage.entries[phase],px,value("left"),value("right"),cross)
                        repeat(9) {
                            for (action in listOf("grab","release")) bench.press(action,true,CompoundTag().apply {
                                putInt("stage",phase)
                                putInt("step",0)
                                putInt("x",px)
                                putInt("y",py)
                            })
                        }
                        check(value("phase") == 0 && value("hint") == Tiller.Hint.FIT.ordinal)
                        check(value("actions")==0 && value("shavings")==0)
                        check(bench.take().isEmpty && bench.state.getItem(point).count==1 && bench.state.getItem(binding).count==1)
                        check(BowCraft.next(bench.state.getItem(shaft))==step)
                        bench.press("work")
                    }
                    complete(cross)
                    weapon = bench.take()
                    check(!weapon.isEmpty && bench.take().isEmpty)
                    val prior = (step.level - 1) * 10
                    val expected = if (bench.player.isCreative) prior else minOf(90, prior + 2)
                    check(bench.player.jewelryTags().contains("temperandtang.bowyer.$expected")) { "Fitting XP mismatch at $step, expected $expected" }
                    val tag = requireNotNull(BowCraft.record(weapon))
                    check(tag.intOrZero("fit_score") == 100)
                    val rated = (if (cross) 1000 else 600) + BowFitting.entries.take(i+1).sumOf { it.cap }
                    check(tag.intOrZero("damage")==rated) { "Expected damage $rated for $step, got $tag" }
                    check(weapon.workshopModifiers().modifiers().single { it.modifier().id().toString()=="ranged_weapon:base_damage" }.modifier().amount()==rated/100.0)
                    check(tag.intOrZero("fittings")==i+1 && tag.intOrZero("quality")==old.intOrZero("quality"))
                    check(tag.stringOrEmpty("maker")==old.stringOrEmpty("maker"))
                    if (!cross) {
                        check(weapon.hoverName.string=="Willow" && weapon.enchantments.getLevel(power)==2)
                        check(weapon.maxDamage-weapon.damageValue==1)
                    }
                }
                val tag = requireNotNull(BowCraft.record(weapon))
                check(tag.intOrZero("accuracy")==old.intOrZero("accuracy")+5 && tag.intOrZero("cut_grade")==5)
                check(weapon.maxDamage > start.maxDamage && BowyerStation.accepts(0,weapon) && BowCraft.next(weapon)==null)
                check(weapon.workshopModifiers().modifiers().none { it.modifier().id() == TemperAndTang.id("bowyer_bronze") })
                check(com.bareminimumstudios.temperandtang.platform.frameDuration(weapon) == if (cross) 23 else 18)
                // Rebuild from a low passing score so even a Netherite piece has room for rework.
                val used = start.copy()
                for (step in BowFitting.entries) BowCraft.upgrade(used,step,1,step.skill)
                used.damageValue = used.maxDamage - 1
                val original = requireNotNull(BowCraft.record(used))
                val xpBefore = bench.player.jewelryTags().toSet()
                bench.put(shaft,used)
                bench.put(binding,ItemStack(Items.STRING))
                bench.press("work")
                check(value("phase")==Tiller.Stage.STRING.ordinal)
                bench.press("cancel")
                check(bench.state.getItem(binding).count==1 && bench.take().isEmpty)
                bench.press("work")
                complete(cross)
                var repaired=bench.take()
                check(repaired.damageValue in 1 until used.damageValue && repaired.maxDamage==used.maxDamage)
                check(BowCraft.record(repaired)==original && repaired.enchantments==used.enchantments)
                val wear = repaired.damageValue
                repeat(6) {
                    val prior = requireNotNull(BowCraft.record(repaired))
                    val next = requireNotNull(BowCraft.weakest(prior))
                    bench.put(shaft,repaired)
                    bench.put(binding,ItemStack(Items.STRING))
                    bench.put(point,ItemStack(Items.LEATHER))
                    bench.press("work")
                    check(value("phase")==Tiller.Stage.BALANCE.ordinal)
                    complete(cross)
                    repaired=bench.take()
                    check(repaired.damageValue==wear && repaired.maxDamage==used.maxDamage)
                    val now = requireNotNull(BowCraft.record(repaired))
                    check(now.intOrZero("damage") - prior.intOrZero("damage")==next.cap/2)
                    check(now.intOrZero("fittings")==6 && now.intOrZero("cut_grade")==1)
                }
                check(repaired.workshopModifiers()==weapon.workshopModifiers())
                check(BowCraft.weakest(requireNotNull(BowCraft.record(repaired)))==null)
                bench.put(shaft,repaired)
                bench.put(binding,ItemStack(Items.STRING))
                for (supply in listOf(ItemStack(Items.LEATHER),Lapidary.finished("diamond",1).stack())) {
                    bench.put(point,supply)
                    bench.press("work")
                    check(value("phase")==0 && bench.take().isEmpty)
                }
                bench.put(point, Lapidary.finished("diamond",5).stack())
                bench.press("work")
                complete(cross)
                val recut = bench.take()
                val after = requireNotNull(BowCraft.record(recut))
                check(after.intOrZero("cut_grade")==5 && after.intOrZero("accuracy")==tag.intOrZero("accuracy"))
                check(after.intOrZero("fittings")==6 && recut.damageValue==wear && recut.workshopModifiers()==weapon.workshopModifiers())
                check(!BowCraft.resetDiamond(recut,4) && !BowCraft.resetDiamond(recut,5))
                check(bench.player.jewelryTags()==xpBefore && bench.take().isEmpty)
                for (id in listOf("bowyer_steel"))
                    check(weapon.workshopModifiers().modifiers().count { it.modifier().id()==TemperAndTang.id(id) }==1)
            }
            check(BowyerStation.inputs.all { bench.state.getItem(it).isEmpty })
            check(bench.take().isEmpty)
        } finally {
            bench.close()
            guest.close()
        }
    }

    private fun verifyJewelry(source: CommandSourceStack) {
        check(Lapidary.guideItem(ItemStack(Items.DIAMOND)) == Items.DIAMOND)
        check(Lapidary.guideItem(ItemStack(Items.DIAMOND).apply {
            set(DataComponents.CUSTOM_NAME, Component.literal("Keepsake"))
        }) == null)
        val iron = ItemStack(Items.IRON_INGOT)
        check(Lapidary.guideItem(iron) == Items.IRON_INGOT)
        check(Lapidary.guideItem(ThermalState.heated(iron, source.level)) == null)
        check(Lapidary.metalSamples.keys == Lapidary.metals.toSet())
        // Use independent sessions and inventories, even when both players are cutting the same gem.
        val first = Fixture(source, "lapidary_bench")
        val second = Fixture(source, "lapidary_bench")
        val cut = Lapidary.Cut("diamond", 2, grain = 1468)
        val input = cut.stack()
        val press = CompoundTag().apply { putInt("step", 0); putInt("tilt", 110) }
        for (bench in listOf(first, second)) {
            bench.put(JewelerStation.stone, input)
            bench.press("3", data = press)
            check(bench.state.getControl("pass") > 0f) { "Wheel did not engage" }
            check(!bench.logic.mayTake(bench.context, bench.player, JewelerStation.stone))
            check(!bench.logic.mayPlace(bench.context, bench.player, JewelerStation.stone, input))
        }
        first.close()
        first.close()
        check(first.count(input.item) == 1 && first.state.getControl("pass") == 0f) { "Closed bench: inventory=${first.count(input.item)}, bound=${first.state.isBound("stone")}, stone=${first.state.getItem(JewelerStation.stone)}, pass=${first.state.getControl("pass")}" }
        check(first.player.inventory.storageItems().single { it.item == input.item }.let { Lapidary.read(it) } == cut)
        check(second.state.getControl("pass") > 0f)
        second.put(JewelerStation.stone, ItemStack.EMPTY)
        check(second.state.getControl("pass") == 0f)
        second.close()

        val inactive = Fixture(source, "lapidary_bench")
        inactive.put(JewelerStation.stone, input)
        inactive.player.health = 0f
        inactive.press("retrieve")
        check(inactive.count(input.item) == 0 && !inactive.state.getItem(JewelerStation.stone).isEmpty)
        inactive.player.health = 20f
        inactive.close()

        val mount = Fixture(source, "lapidary_bench")
        mount.put(JewelerStation.stone, ItemStack(Items.EMERALD))
        mount.press("work")
        val mounted = checkNotNull(Lapidary.read(mount.state.getItem(JewelerStation.stone)))
        mount.press((mounted.target + 1).toString(), data = press)
        check(mount.state.getControl("pass") > 0f)
        mount.press("retrieve")
        check(!mount.state.getItem(JewelerStation.stone).isEmpty)
        mount.close()

        val returnBench = Fixture(source, "lapidary_bench")
        val partial = cut.finishPass(100, 0)
        returnBench.put(JewelerStation.stone, partial.stack())
        returnBench.press("retrieve")
        returnBench.press("retrieve")
        check(returnBench.state.getItem(JewelerStation.stone).isEmpty)
        check(returnBench.count(input.item) == 1)
        check((0 until 36).any { Lapidary.read(returnBench.player.inventory.getItem(it)) == partial })
        returnBench.close()

        val finished = (1..4).fold(cut) { piece, _ -> piece.finishPass(100, 0) }
        val saved = decodeStack(source.registryAccess(), finished.stack().encodeStack(source.registryAccess()) as CompoundTag)
        check(Lapidary.read(saved) == Lapidary.finished(finished.stone, finished.grade))
        val signed = finished.copy(masterCut = true)
        val traded = checkNotNull(Lapidary.read(signed.stack()))
        check(traded == Lapidary.finished(signed.stone, signed.grade, master = true))
        fun bonus(piece: Lapidary.Cut, style: String, level: Int) =
            jewelryModifiers(Lapidary.jewel(piece, "gold", "ring", style, level, "SmithFixture"))
        check(bonus(traded, "solitaire", 10).isEmpty())
        check(bonus(traded, "inlaid", 10).isEmpty())
        check(bonus(traded, "masterwork", 9).isEmpty())
        check(bonus(traded, "masterwork", 10).single().amount() == .5)
        check(bonus(finished, "masterwork", 10).single().amount() < .5)
        // Multiple copies share a modifier per accessory type. A pendant can still
        // complement a ring. Check the actual loader component after serialization.
        for (stone in Lapidary.names) for (grade in 1..5) for (kind in listOf("ring", "necklace")) {
            val sample = Lapidary.finished(stone, grade)
            for (metal in Lapidary.metals) {
                val piece = Lapidary.jewel(sample, metal, kind, "masterwork", 10, "Test")
                val restored = decodeStack(source.registryAccess(), piece.encodeStack(source.registryAccess()) as CompoundTag)
                val mods = jewelryModifiers(restored)
                if (grade < 4) check(mods.isEmpty())
                else check(mods.single().id() == TemperAndTang.id("$kind/gem"))
            }
        }
        var cloudy = cut.finishPass(100, 0)
        val face = cloudy.target
        cloudy = cloudy.finishPass(70, 0).finishPass(100, 0).finishPass(100, 0)
        check(cloudy.reviewing && Lapidary.read(cloudy.stack())?.canSelect(face) == true)
        check(checkNotNull(cloudy.select(face)).finishPass(100, 0).flaws == 0)
        verifyLoupe(source)
        val bench = Fixture(source, "lapidary_bench")
        bench.put(JewelerStation.stone, saved)
        bench.put(JewelerStation.ingot, ItemStack(Items.GOLD_INGOT))
        bench.logic.onCustomAction(bench.context, first.player, "work", CompoundTag())
        check(bench.state.getItem(JewelerStation.stone).count == 1)
        bench.press("work")
        check(bench.logic.takeOutput(bench.context, first.player, "result").isEmpty)
        val product = bench.take()
        check(product.item == TemperContent.item("solitaire_gold_diamond_ring"))
        check(bench.take().isEmpty)
        bench.close()
        check(bench.count(saved.item) == 0 && bench.count(Items.GOLD_INGOT) == 0 && bench.count(product.item) == 0)

        check(bench.player.jewelryTags().any { it.startsWith("temperandtang.setting.") })
        val creative = Fixture(source, "lapidary_bench")
        creative.creativeMode = true
        creative.put(JewelerStation.stone, saved.copy())
        creative.put(JewelerStation.ingot, ItemStack(Items.GOLD_INGOT))
        creative.press("work")
        check(creative.take().item == product.item)
        check(creative.player.jewelryTags().none { it.startsWith("temperandtang.setting.") })
        creative.close()
        check(Craftsmanship.root(product).stringOrEmpty("jeweler") == bench.player.scoreboardName)
        check(jewelryModifiers(product).isEmpty())
        val necklace = Lapidary.jewel(finished, "gold", "necklace", "solitaire", 1, "SmithFixture")
        fun legacy(piece: ItemStack, kind: String): ItemStack {
            val old = piece.copy()
            old.remove(DataComponents.CUSTOM_DATA)
            fun stat(part: String) = JewelStat(Attributes.ARMOR,
                AttributeModifier(TemperAndTang.id("$kind/$part"), 1.0, AttributeModifier.Operation.ADD_VALUE))
            applyJewelryStats(old, kind, stat("band"), stat("gem"))
            return decodeStack(source.registryAccess(), old.encodeStack(source.registryAccess()) as CompoundTag)
        }
        check(jewelryModifiers(Lapidary.refreshLegacy(legacy(necklace, "necklace"))).isEmpty())
        val oldRing = legacy(product, "ring")
        val oldPendant = legacy(Lapidary.jewel(traded, "silver", "necklace", "masterwork", 10, "Test"), "necklace")
        check(jewelryModifiers(Lapidary.refreshLegacy(oldRing)).isEmpty())
        val converted = Lapidary.refreshLegacy(oldPendant)
        check(jewelryModifiers(converted).single().amount() == .475)
        check(Lapidary.refreshLegacy(converted) === converted)
        check(Lapidary.refreshLegacy(product) === product)
        verifyJewelrySlots(bench.player, oldRing, oldPendant)
        refreshWornJewelry(bench.player)
        TemperAndTang.logger.info("JEWELRY_SLOTS_PASSED: ring and necklace equipped together, wrong slots rejected, offhand free")
        val pending = Fixture(source, "lapidary_bench")
        pending.put(JewelerStation.stone, saved)
        pending.put(JewelerStation.ingot, ItemStack(Items.GOLD_INGOT))
        pending.press("work")
        pending.close()
        pending.close()
        check(pending.count(product.item) == 1 && pending.count(saved.item) == 0 && pending.count(Items.GOLD_INGOT) == 0)
        for (stone in Lapidary.names) {
            for (metal in Lapidary.metals) for (style in Lapidary.styles) for (kind in listOf("ring", "necklace")) {
                val perfect = finished.copy(stone = stone)
                fun stats(piece: Lapidary.Cut, master: Boolean) =
                    Lapidary.jewel(piece.copy(masterCut = master), metal, kind, style, 10, "Jeweler").let { jewel ->
                        check(jewel.get(DataComponents.ATTRIBUTE_MODIFIERS)?.modifiers().isNullOrEmpty())
                        val restored = decodeStack(source.registryAccess(), jewel.encodeStack(source.registryAccess()) as CompoundTag)
                        check(jewelryModifiers(restored) == jewelryModifiers(jewel))
                        check(Craftsmanship.root(restored).stringOrEmpty("jeweler") == "Jeweler")
                        jewelryModifiers(restored)
                    }
                val ordinary = stats(perfect, false)
                val skilled = stats(perfect, true)
                val rough = stats(perfect.copy(misses = 4, perfect = 0), false)
                check(rough.isEmpty())
                val justEnough = stats(perfect.copy(perfect = 3), true)
                val below = stats(perfect.copy(perfect = 2, misses = 2), true)
                check(below.isEmpty())
                if (style == "masterwork") {
                    val peak = skilled.single()
                    check(peak.id().path == "$kind/gem" && peak.amount() in .001.. .5)
                    check(justEnough.single().amount() < ordinary.single().amount() && ordinary.single().amount() < peak.amount())
                } else check(ordinary.isEmpty() && skilled.isEmpty() && justEnough.isEmpty())
            }
        }
        TemperAndTang.logger.info("JEWELRY_VERIFY_PASSED: 300 designs, mastery, isolated users, cancellation, save and recovery")
    }


    private fun edgeTool() = Craftsmanship.apply(ItemStack(Items.IRON_PICKAXE),
        CraftRoll(CraftGrade.FINE, 1.0, 1.0, .5, 10), "SmithFixture", "fixture")

    private fun verifyEnchantments(source: CommandSourceStack) {
        val smith = Fixture(source, "finishing_anvil")
        val table = source.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
        val silk = table.getOrThrow(Enchantments.SILK_TOUCH)
        val sharp = table.getOrThrow(Enchantments.SHARPNESS)
        val fire = table.getOrThrow(Enchantments.FIRE_ASPECT)
        val sword = ItemStack(Items.IRON_SWORD)
        val menu = AnvilMenu(12, smith.player.inventory)
        fun book(gear: ItemStack, effect: Holder<Enchantment>): ItemStack {
            val book = ItemStack(Items.ENCHANTED_BOOK)
            EnchantmentHelper.updateEnchantments(book) { it.set(effect, 1) }
            menu.getSlot(0).set(gear)
            menu.getSlot(1).set(book)
            menu.createResult()
            return menu.getSlot(2).item
        }
        val guarded = WorkshopEnchantments.applies(sword)
        check(book(sword, sharp).isEmpty == guarded)
        val crossbow = ItemStack(Items.CROSSBOW)
        check(book(crossbow, table.getOrThrow(Enchantments.QUICK_CHARGE)).isEmpty == guarded)
        check(!book(crossbow, table.getOrThrow(Enchantments.PIERCING)).isEmpty)
        check(book(ItemStack(Items.IRON_BOOTS), table.getOrThrow(Enchantments.FROST_WALKER)).isEmpty == guarded)
        check(book(ItemStack(Items.MACE), table.getOrThrow(Enchantments.WIND_BURST)).isEmpty == guarded)
        check(Craftsmanship.canReforge(ItemStack(Items.MACE)))
        check(book(edgeTool(), silk).isEmpty == guarded)
        check(!book(ItemStack(Items.STONE_SWORD), sharp).isEmpty)
        val existing = sword.copy().also { it.enchant(sharp, 1) }
        val enriched = book(existing, fire)
        check(enriched.enchantments.getLevel(sharp) == 1 && enriched.enchantments.getLevel(fire) == 1)
        check(WeaponFinishes.apply(existing, WeaponFinishes.supply(Finish.KEEN), 20, 1.0).isEmpty == guarded)
        val enchanting = EnchantmentMenu(13, smith.player.inventory, ContainerLevelAccess.create(source.level, smith.context.pos()))
        enchanting.getSlot(0).set(edgeTool())
        if (guarded) for (i in enchanting.costs.indices) {
            if (enchanting.costs[i] > 0) {
                val offered = source.registryAccess().enchantmentAt(enchanting.enchantClue[i])
                check(!WorkshopEnchantments.reserved(offered))
            }
        }
        smith.close()
        TemperAndTang.logger.info("ENCHANT_GUARD_PASSED: table offers, book restrictions, existing magic and starter gear")
    }

    private fun verifyTechniques(source: CommandSourceStack) {
        val history = CompoundTag()
        fun improves(finish: Finish, rank: Int) = FinishProfile.advances(history, FinishStep(finish, rank))
        check(improves(Finish.KEEN, 1))
        FinishProfile.write(history, AppliedFinish(Finish.KEEN, 1.0, 3))
        check(!improves(Finish.BEVELED_EDGE, 1))
        FinishProfile.write(history, AppliedFinish(Finish.BEVELED_EDGE, 1.0))
        FinishProfile.write(history, AppliedFinish(Finish.TEMPERED, 1.0))
        check(!improves(Finish.BEVELED_EDGE, 2) && improves(Finish.TEMPERED, 2))
        FinishProfile.write(history, AppliedFinish(Finish.KEEN, 1.0, 2))
        check(!improves(Finish.KEEN, 3) && improves(Finish.KEEN, 4))

        val player = Fixture(source, "finishing_anvil").player
        val looting = source.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING)

        for (finish in Finish.entries) {
            val item = when (finish) {
                Finish.OPTIMIZED -> Items.IRON_PICKAXE
                Finish.PLATED -> Items.IRON_CHESTPLATE
                Finish.REFRACTORY_LINING, Finish.SHOCK_PADDING, Finish.ANGLED_PLATING, Finish.SPIKED_PLATING -> Items.IRON_CHESTPLATE
                Finish.DIVING_APPARATUS, Finish.DIVERS_VISOR -> Items.IRON_HELMET
                Finish.HYDRODYNAMIC_FINS, Finish.INSULATED_SOLES, Finish.REINFORCED_TREADS -> Items.IRON_BOOTS
                Finish.REBOUND_HEAD -> Items.MACE
                Finish.RATCHET_LOCK -> Items.CROSSBOW
                Finish.SILENT_STITCHING -> Items.IRON_LEGGINGS
                Finish.CUSHIONED -> Items.IRON_BOOTS
                else -> Items.IRON_SWORD
            }
            val supply = WeaponFinishes.supply(finish)
            check(WeaponFinishes.ingredient(supply) == finish) { "Wrong material for $finish" }
            var gear = if (finish == Finish.RATCHET_LOCK) ItemStack(item).also {
                BowCraft.finish(it, com.bareminimumstudios.temperandtang.station.Tiller(false, -1, 0, crossbow = true), 10, "SmithFixture")
            } else Craftsmanship.apply(ItemStack(item), CraftRoll(CraftGrade.SUPERIOR, 1.0, 1.0, .5, 10), "SmithFixture", "fixture")
            if (finish.specialized) {
                val id = "temperandtang:" + finish.key
                val enabled = com.bareminimumstudios.temperandtang.compat.TemplateLoot.studyEnabled(id)
                val first = FinishStep(finish, 1)
                if (enabled) {
                    check(BlueprintStudies.missing(player, null, first, gear) == id)
                    val sheet = BlueprintStudies.sheet(id)
                    check(BlueprintStudies.study(player, sheet))
                    check(sheet.isEmpty || player.isCreative)
                }
                check(BlueprintStudies.missing(player, null, first, gear) == null)
                check(BlueprintStudies.missing(player, null, FinishStep(finish, finish.ranks), gear) == null)
            }
            gear.damageValue = 3
            for (rank in 1..finish.ranks) {
                val step = FinishStep(finish, rank)
                if (step.starter) {
                    check(WeaponFinishes.apply(gear, supply, 0, .449).isEmpty)
                    val starter = WeaponFinishes.apply(gear, supply, 0, .6)
                    check(!starter.isEmpty)
                    val snapshot = starter.copy()
                    for (score in listOf(.5, .6)) check(WeaponFinishes.apply(starter, supply, 0, score, true).isEmpty)
                    check(ItemStack.matches(starter, snapshot))
                    val improved = WeaponFinishes.apply(starter, supply, 0, .9, true)
                    check(FinishProfile.read(Craftsmanship.root(improved)).single() == AppliedFinish(finish, .9))
                    check(!FinishProfile.advances(Craftsmanship.root(improved), step))
                }
                if (step.level > 0) {
                    check(WeaponFinishes.apply(gear, supply, step.level - 1, 1.0).isEmpty)
                    check(WeaponFinishes.apply(gear, supply, 20, step.accuracy / 100.0 - .01).isEmpty)
                }
                if (step.gemGrade > 1) {
                    val inferior = Lapidary.finished(finish.supply.removePrefix("cut_"), step.gemGrade - 1).stack()
                    check(WeaponFinishes.apply(gear, inferior, step.level, 1.0).isEmpty)
                }
                val result = WeaponFinishes.apply(gear, supply, step.level, 1.0)
                check(!result.isEmpty && result.damageValue == 3 && result.enchantments.isEmpty) { "Failed $step" }
                check(FinishProfile.read(Craftsmanship.root(result)).single().rank == rank)
                check(ItemStack.matches(result, GearStats.rebuild(result)))
                when (finish) {
                    Finish.RATCHET_LOCK -> {
                        check(WeaponFinishes.apply(ItemStack(Items.CROSSBOW), supply, 20, 1.0).isEmpty)
                        check(WeaponFinishes.apply(ItemStack(Items.BOW), supply, 20, 1.0).isEmpty)
                        val loaded = gear.copy().also { it.set(DataComponents.CHARGED_PROJECTILES,
                            com.bareminimumstudios.temperandtang.platform.testArrow()) }
                        check(WeaponFinishes.problem(loaded, supply, step, 20) == "loaded")
                        val quick = source.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.QUICK_CHARGE)
                        check(WeaponFinishes.apply(gear.copy().also { it.enchant(quick, 1) }, supply, 20, 1.0).isEmpty)
                        val low = gear.copy()
                        val custom = low.get(DataComponents.CUSTOM_DATA)!!.copyTag()
                        val mark = requireNotNull(BowCraft.record(low))
                        mark.putInt("quality", step.bowQuality - 1)
                        custom.put("temperandtang:bowyer", mark)
                        low.set(DataComponents.CUSTOM_DATA, CustomData.of(custom))
                        check(WeaponFinishes.problem(low, supply, step, 20) == "lock_quality")
                        val before = BowCraft.record(result)
                        check(before == BowCraft.record(gear) && before != null)
                        check(kotlin.math.abs(EnchantmentHelper.modifyCrossbowChargingTime(result, player, 1.25f) -
                            1.25f * (1f - .12f * rank)) < .001f)
                    }
                    Finish.REBOUND_HEAD, Finish.INSULATED_SOLES, Finish.REINFORCED_TREADS -> {
                        val slot = if (finish == Finish.REBOUND_HEAD) EquipmentSlot.MAINHAND else EquipmentSlot.FEET
                        // Soul blocks can consume durability. Keep the next rank's test input pristine.
                        val equipped = result.copy()
                        player.setItemSlot(slot, equipped)
                        val key = when (finish) {
                            Finish.REBOUND_HEAD -> Enchantments.WIND_BURST
                            Finish.INSULATED_SOLES -> Enchantments.FROST_WALKER
                            else -> Enchantments.SOUL_SPEED
                        }
                        val effect = source.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key)
                        val effects = WorkshopEnchantments.equipmentEffects(result.enchantments, result, slot, player)
                        check(effects?.getLevel(effect) == rank && result.enchantments.isEmpty)
                        check(WeaponFinishes.apply(gear.copy().also { it.enchant(effect, 1) }, supply, 20, 1.0).isEmpty)
                        if (finish == Finish.INSULATED_SOLES && !TemperAndTang.config.allowRefinishing.get()) {
                            val treads = WeaponFinishes.supply(Finish.REINFORCED_TREADS)
                            check(WeaponFinishes.apply(result, treads, 20, 1.0).isEmpty)
                        }
                        if (finish == Finish.REBOUND_HEAD) {
                            verifyRebound(source, result)
                        } else {
                            val level = source.level
                            val pos = BlockPos.containing(source.position).above(6)
                            val original = level.getBlockState(pos)
                            check(original.isAir)
                            val frost = finish == Finish.INSULATED_SOLES
                            val before = player.getAttributeValue(Attributes.MOVEMENT_SPEED)
                            try {
                                level.setBlockAndUpdate(pos, (if (frost) Blocks.WATER else Blocks.SOUL_SOIL).defaultBlockState())
                                player.setPos(pos.x+.5, pos.y+1.0, pos.z+.5)
                                player.setOnGround(true)
                                EnchantmentHelper.runLocationChangedEffects(level, player)
                                if (frost) check(level.getBlockState(pos).`is`(Blocks.FROSTED_ICE)) { "Water did not freeze for $step" }
                                else check(player.getAttributeValue(Attributes.MOVEMENT_SPEED) > before) { "No movement bonus for $step" }
                            } finally {
                                EnchantmentHelper.stopLocationBasedEffects(equipped, player, slot)
                                level.setBlockAndUpdate(pos, original)
                            }
                            check(player.getAttributeValue(Attributes.MOVEMENT_SPEED) == before)
                        }
                        player.setItemSlot(slot, ItemStack.EMPTY)
                    }
                    Finish.PRECISION_DRESSING -> {
                        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, result)
                        check(EnchantmentHelper.getEnchantmentLevel(looting, player) == rank)
                    }
                    Finish.HARDENED_POINT -> {
                        val remaining = EnchantmentHelper.modifyArmorEffectiveness(source.level, result, player,
                            player.damageSources().playerAttack(player), 1f)
                        check(kotlin.math.abs(remaining - (1f - .15f * rank)) < .001f)
                    }
                    Finish.REFRACTORY_LINING -> {
                        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, result)
                        check(EnchantmentHelper.getDamageProtection(source.level, player, player.damageSources().inFire()) == 2f * rank)
                        check(EnchantmentHelper.getDamageProtection(source.level, player, player.damageSources().cactus()) == 0f)
                        check(result.enchantments.isEmpty)
                    }
                    else -> Unit
                }
                gear = result
            }
            check(WeaponFinishes.apply(gear, supply, 20, 1.0).isEmpty)
            if (finish == Finish.OPTIMIZED) {
                val quartz = Lapidary.Cut("quartz", 0, 4, perfect = 4).stack()
                check(MiningEdge.PRECISION_I.apply(gear, quartz, 10, 1.0).isEmpty)
                check(WeaponFinishes.apply(MiningEdge.PRECISION_I.apply(edgeTool(), quartz, 10, 1.0), supply, 10, 1.0).isEmpty)
            }
        }
        TemperAndTang.logger.info("RANKS_PASSED: all techniques, minimum skill, misses, rank limits, wear and exclusive edges")
    }

    private fun verifyRebound(source: CommandSourceStack, mace: ItemStack) {
        val level = source.level
        val attacker = com.bareminimumstudios.temperandtang.platform.createRangeHusk(level)
        val target = createPailFixtureCow(level)
        val spot = source.position.add(.5, 10.0, .5)
        attacker.setPos(spot)
        target.setPos(spot.add(1.0, 0.0, 0.0))
        attacker.setItemSlot(EquipmentSlot.MAINHAND, mace)
        check(level.addFreshEntity(attacker))
        try {
            val hit = attacker.damageSources().mobAttack(attacker)
            EnchantmentHelper.doPostAttackEffectsWithItemSource(level, target, hit, mace)
            check(attacker.deltaMovement.y == 0.0) { "Ordinary hit triggered Rebound Head" }
            com.bareminimumstudios.temperandtang.platform.simulateSmash(attacker)
            EnchantmentHelper.doPostAttackEffectsWithItemSource(level, target, hit, mace)
            check(attacker.deltaMovement.y > 0.0) { "Smash did not trigger Rebound Head" }
        } finally {
            attacker.discard()
        }
    }

    private fun verifyMining(source: CommandSourceStack) {
        val level = source.level
        val base = edgeTool().also { it.damageValue = 3 }
        val quartz = Lapidary.Cut("quartz", 0, 4, perfect = 4).stack()
        val amethyst = Lapidary.Cut("amethyst", 0, 4, perfect = 4).stack()
        val delicate = MiningEdge.DELICATE
        val table = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
        val silk = table.getOrThrow(Enchantments.SILK_TOUCH)
        val fortune = table.getOrThrow(Enchantments.FORTUNE)
        val enchanted = base.copy().also { it.enchant(fortune, 1) }
        check(delicate.apply(enchanted, amethyst, 10, 1.0).isEmpty)
        check(delicate.apply(ItemStack(Items.IRON_PICKAXE), amethyst, 10, 1.0).isEmpty)
        check(delicate.apply(base, quartz, 10, 1.0).isEmpty)
        check(!MiningEdge.accepts(Lapidary.Cut("quartz", 0, 2).stack()))
        check(MiningEdge.PRECISION_III.apply(base, quartz, 10, 1.0).isEmpty)
        fun drops(gear: ItemStack, block: Block) =
            Block.getDrops(block.defaultBlockState(), level, BlockPos.ZERO, null, null, gear)
        var current = base
        for (edge in MiningEdge.entries) {
            val input = if (edge == delicate) base else current
            val stone = if (edge == delicate) amethyst else quartz
            check(MiningEdge.next(input, stone) == edge)
            check(edge.apply(input, stone, edge.tools - 1, 1.0).isEmpty)
            check(edge.apply(input, stone, 10, (edge.accuracy - 1) / 100.0).isEmpty)
            check(edge.apply(input, Lapidary.Cut(edge.gem, 0, 4, misses = 3).stack(), 10, 1.0).isEmpty)
            val made = edge.apply(input, stone, edge.tools, edge.accuracy / 100.0)
            val tool = decodeStack(source.registryAccess(), made.encodeStack(source.registryAccess()) as CompoundTag)
            check(MiningEdge.read(tool) == edge && tool.damageValue == 3 && Craftsmanship.grade(tool) == CraftGrade.FINE)
            check(edge.apply(tool, stone, 20, 1.0).isEmpty)
            check(MiningEdge.read(WeaponFinishes.preview(tool, Finish.TEMPERED)) == edge)
            if (edge == delicate) {
                check(MiningEdge.PRECISION_I.apply(tool, quartz, 10, 1.0).isEmpty)
                for (block in listOf(Blocks.DIAMOND_ORE, Blocks.STONE, Blocks.GLASS)) {
                    val drop = drops(tool, block).single()
                    check(drop.item == block.asItem() && drop.count == 1) { "Delicate Extraction failed for $block" }
                }
                check(EnchantmentHelper.processBlockExperience(level, tool, 5) == 0)
                check(EnchantmentHelper.processBlockExperience(level, base, 5) == 5)
            } else {
                check(delicate.apply(tool, amethyst, 10, 1.0).isEmpty)
                val rolls = List(96) {
                    val loot = drops(tool, Blocks.DIAMOND_ORE)
                    check(loot.all { it.item == Items.DIAMOND })
                    loot.sumOf { it.count }
                }
                check(rolls.all { it in 1..(edge.yieldLevel + 1) } && rolls.max() == edge.yieldLevel + 1) {
                    "Unexpected $edge loot range: " + rolls.distinct()
                }
                check(EnchantmentHelper.processBlockExperience(level, tool, 5) == 5)
                check(drops(tool.copy().also { it.enchant(silk, 1) }, Blocks.DIAMOND_ORE).single().item == Items.DIAMOND_ORE)
                current = tool
            }
            check(!tool.isEnchanted && tool.damageValue == 3)
        }
        check(drops(base, Blocks.DIAMOND_ORE).single().count == 1 && MiningEdge.read(base) == null)
        TemperAndTang.logger.info("MINING_EDGES_PASSED: tier gates, single loot rolls, intact blocks, XP, save and conflicts")
    }

    private fun rangeTest(source: CommandSourceStack) {
        val level = source.level
        val frames = com.bareminimumstudios.temperandtang.smithing.BowPattern.entries
        for (range in listOf(8,24,124)) for (maxed in listOf(false,true)) for (kind in listOf("bow","shortbow","longbow","recurve","crossbow","arbalest")) {
            val dist=range%100
            val f = Fixture(source,"bowyers_bench")
            val player = f.player
            val frame = frames.firstOrNull { it.key == kind }
            val cross = frame?.crossbow ?: (kind=="crossbow")
            val weapon = frame?.create() ?: ItemStack(if (cross) Items.CROSSBOW else Items.BOW)
            val board = Tiller(false, -1, 2, cross, false)
            repeat(12) {
                if (board.stage==Tiller.Stage.DONE) return@repeat
                val op=Tiller.Fit.forStage(board.stage)
                val pull=board.stage==Tiller.Stage.TEST || board.stage==Tiller.Stage.STRING
                for (i in 0..12) {
                    val x=when { op!=null->op.x+op.length*op.dx*i/12;pull->0;else->board.side*(12+(if(cross)41 else 54)*i/12) }
                    val y=when { op!=null->op.y+op.length*op.dy*i/12;pull->12+(Tiller.drawGoal(board.stage)-12)*i/12;else->Tiller.edge(board.stage,x,board.left,board.right,cross) }
                    if(i==0)board.grab(x,y) else board.move(x,y)
                    board.tick()
                    if(i==12)board.release(x,y)
                }
            }
            check(board.stage==Tiller.Stage.DONE && board.quality==100 && board.tension==100)
            BowCraft.finish(weapon,board,10,"Range",frame)
            if(maxed) for (step in BowFitting.entries) if (BowCraft.next(weapon)==step) BowCraft.upgrade(weapon,step,5,100)
            val start = source.position.add(0.5,0.0,0.5)
            for(z in 0..dist step 4) level.getChunkAt(BlockPos.containing(start.add(0.0,0.0,z.toDouble())))
            player.setPos(start.x,start.y,start.z)
            player.yRot=0f
            player.yHeadRot=0f
            player.xRot=if (dist==8) 5f else -1f
            player.setItemSlot(EquipmentSlot.MAINHAND,weapon)
            player.setItemSlot(EquipmentSlot.OFFHAND,ItemStack(Items.ARROW,64))
            weapon.forEachModifier(EquipmentSlot.MAINHAND) { attr, mod -> player.getAttribute(attr)?.addTransientModifier(mod) }
            val samples=mutableListOf<Double>()
            val box = player.boundingBox.inflate(6.0)
            try {
                val ticks = if(cross) net.minecraft.world.item.CrossbowItem.getChargeDuration(weapon,player)
                    else (6..35).first { draw ->
                        weapon.releaseUsing(level,player,weapon.getUseDuration(player)-draw)
                        val trial = level.getEntitiesOfClass(com.bareminimumstudios.temperandtang.platform.RangeArrow::class.java,box)
                            .singleOrNull { !it.isRemoved && it.owner==player }
                        val full=trial?.isCritArrow==true
                        trial?.discard()
                        full
                    }
                TemperAndTang.logger.info("FULL_DRAW {} {} {} {}",kind,range,maxed,ticks)
                if(kind=="bow" && maxed && range==24) {
                    // Separate deterministic collision test. Never alter any combat sample.
                    val origin=Vec3.atCenterOf(BlockPos.containing(start).above(5))
                    fun shootTarget(d:Int, offset:Double) {
                        val pos=BlockPos.containing(origin.add(0.0,0.0,d.toDouble()))
                        val prev=level.getBlockState(pos)
                        check(prev.isAir)
                        check(level.setBlockAndUpdate(pos,Blocks.TARGET.defaultBlockState()))
                        try {
                            weapon.releaseUsing(level,player,weapon.getUseDuration(player)-ticks)
                            val arrow=level.getEntitiesOfClass(com.bareminimumstudios.temperandtang.platform.RangeArrow::class.java,box)
                                .single { !it.isRemoved && it.owner==player }
                            try {
                                arrow.setPos(origin.x+offset,origin.y,origin.z)
                                arrow.setNoGravity(true)
                                arrow.setDeltaMovement(0.0,0.0,3.0)
                                repeat(16){if(!arrow.isRemoved) arrow.tick()}
                            } finally { arrow.discard() }
                        } finally { level.setBlockAndUpdate(pos,prev) }
                    }
                    f.creativeMode=true
                    shootTarget(12,0.0)
                    f.creativeMode=false
                    shootTarget(8,0.0)
                    shootTarget(12,.24)
                    check(player.jewelryTags().none { it.startsWith("temperandtang.bowyer.") })
                    for((i,m) in listOf(12,24,36).withIndex()) {
                        repeat(2){ shootTarget(m,0.0) }
                        check(player.jewelryTags().contains("temperandtang.bowyer." + listOf(1,3,6)[i])) { "Trial $m: ${player.jewelryTags()}" }
                    }
                    TemperAndTang.logger.info("BOW_TRIALS PASS")
                }
                repeat(20) {
                    val cow=if(range==124) com.bareminimumstudios.temperandtang.platform.createRangeHusk(level).also {
                        it.getAttribute(Attributes.ARMOR)!!.baseValue=15.0
                        check(it.getAttributeValue(Attributes.ARMOR)==15.0)
                    } else createPailFixtureCow(level)
                    cow.setPos(start.x,start.y,start.z+dist)
                    cow.getAttribute(Attributes.MAX_HEALTH)!!.baseValue=100.0
                    cow.health=100f
                    check(level.addFreshEntity(cow))
                    try {
                        if(cross) {
                            weapon.set(DataComponents.CHARGED_PROJECTILES, com.bareminimumstudios.temperandtang.platform.testArrow())
                            weapon.use(level,player,InteractionHand.MAIN_HAND)
                        } else weapon.releaseUsing(level,player,weapon.getUseDuration(player)-ticks)
                        val projectile=level.getEntitiesOfClass(com.bareminimumstudios.temperandtang.platform.RangeArrow::class.java,box)
                            .singleOrNull { !it.isRemoved && it.owner==player } ?: error("No arrow: $kind $dist")
                        try {
                            repeat(18){ if(!projectile.isRemoved && cow.health==100f) {
                                projectile.tick()

                            } }
                            samples.add(kotlin.math.round((100.0-cow.health)*100)/100)
                        } finally {projectile.discard()}
                    } finally {cow.discard()}
                }
                TemperAndTang.logger.info("BOW_RANGE {} {} {} {}",kind,range,maxed,samples.joinToString(","))
            } finally { f.close() }
        }
    }

    fun verify(source:CommandSourceStack) {
        verifyMining(source)
        verifyTechniques(source)
        verifyEnchantments(source)
        val worn = WeaponFinishes.preview(edgeTool(), Finish.TEMPERED).also { it.damageValue = it.maxDamage / 2 }
        val stock = ItemStack(Items.IRON_INGOT)
        val flint = ItemStack(Items.FLINT)
        check(Maintenance.repair(worn, flint, 1.0).isEmpty)
        check(Maintenance.repair(worn, ItemStack(Items.GOLD_INGOT), 1.0).isEmpty)
        check(Maintenance.repair(worn, ThermalState.heated(stock, source.level), 1.0).isEmpty)
        val restoredTool = Maintenance.repair(worn, stock, 1.0)
        check(!restoredTool.isEmpty && restoredTool.damageValue < Maintenance.repair(worn, stock, .5).damageValue)
        val sharpened = Maintenance.repair(restoredTool, flint, 1.0)
        check(!sharpened.isEmpty && sharpened.damageValue == 0 && Maintenance.repair(sharpened, stock, 1.0).isEmpty)
        check(ItemStack.matches(sharpened, worn.copy().also { it.damageValue = 0 }))
        TemperAndTang.logger.info("REPAIR_PASSED: material match, deep wear, flint, finish retention and full durability refusal")
        val stacks=mutableListOf(ItemStack(Items.IRON_SWORD),ItemStack(Items.IRON_CHESTPLATE),ItemStack(Items.DIAMOND_HELMET))
        for(id in listOf("simplyswords:iron_longsword","magistuarmory:armet","magistuarmory:steel_bastardsword")) {
            val item=itemById(ResourceLocation.parse(id));if(item!=Items.AIR && GearSupport.supported(ItemStack(item)))stacks.add(ItemStack(item))
        }
        for(stack in stacks) {
            check(GearSupport.supported(stack)) {"Gear is not supported: "+BuiltInRegistries.ITEM.getKey(stack.item)}
            stack.damageValue=3;stack.set(DataComponents.CUSTOM_NAME,Component.literal("Craft preservation"))
            stack.enchant(source.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING),2)
            stack.set(DataComponents.CUSTOM_DATA,CustomData.of(CompoundTag().also {it.putString("foreign_fixture","keep")}))
            for(grade in CraftGrade.entries) {
                val quality=Craftsmanship.apply(stack,CraftRoll(grade,1.0,1.0,0.5,10),"SmithFixture","fixture")
                check(!quality.isEmpty && Craftsmanship.grade(quality)==grade && quality.damageValue==3)
                check(quality.get(DataComponents.CUSTOM_NAME)==stack.get(DataComponents.CUSTOM_NAME) && quality.get(DataComponents.ENCHANTMENTS)==stack.get(DataComponents.ENCHANTMENTS))
                check(quality.get(DataComponents.CUSTOM_DATA)?.copyTag()?.stringOrEmpty("foreign_fixture")=="keep")
                val max=quality.maxDamage;val attrs=quality.get(DataComponents.ATTRIBUTE_MODIFIERS)
                repeat(10) {val rebuilt=GearStats.rebuild(quality);check(rebuilt.maxDamage==max && rebuilt.get(DataComponents.ATTRIBUTE_MODIFIERS)==attrs) {"Quality multiplied itself"}}
                val finish=WeaponFinishes.preview(quality,Finish.TEMPERED)
                check(!finish.isEmpty && Craftsmanship.grade(finish)==grade)
                check(finish.maxDamage==FinishRules.maximumDurability(max,FinishRules.effect(FinishStep(Finish.TEMPERED,1),TemperAndTang.config.balance())))
                val saved=decodeStack(source.registryAccess(),finish.encodeStack(source.registryAccess()) as CompoundTag)
                check(Craftsmanship.grade(saved)==grade && saved.maxDamage==finish.maxDamage && saved.damageValue==3)
                val rerolled=Craftsmanship.apply(finish,CraftRoll(CraftGrade.ROUGH,0.0,0.0,0.0,0),"SmithFixture","fixture")
                check(!rerolled.isEmpty && rerolled.maxDamage<=finish.maxDamage) {"Reforging stacked durability"}
            }
        }
        for(material in ForgeMaterial.entries)for(raw in listOf(ItemStack(Items.IRON_SWORD),ItemStack(Items.IRON_CHESTPLATE))) {
            raw.damageValue=7
            val stamped=CraftMaterials.stamp(raw,material)
            val made=Craftsmanship.apply(stamped,CraftRoll(CraftGrade.FINE,1.0,.6,.5,5),"MaterialFixture","fixture")
            check(!made.isEmpty && made.damageValue==7 && CraftMaterials.recorded(made)==material)
            val finished=WeaponFinishes.preview(made,Finish.TEMPERED)
            check(!finished.isEmpty && CraftMaterials.recorded(finished)==material && finished.damageValue==7)
            val saved=decodeStack(source.registryAccess(),finished.encodeStack(source.registryAccess()) as CompoundTag)
            check(saved.maxDamage==finished.maxDamage && CraftMaterials.recorded(saved)==material)
            repeat(10) {val rebuilt=GearStats.rebuild(saved);check(rebuilt.maxDamage==saved.maxDamage && rebuilt.get(DataComponents.ATTRIBUTE_MODIFIERS)==saved.get(DataComponents.ATTRIBUTE_MODIFIERS)){"Material bonuses stacked"}}
        }
        TemperAndTang.logger.info("TEMPER_MATERIALS_PASSED: material preservation, finish, serialization and non-stacking across weapons and armor")
        for(trait in ForgeTrait.entries)for(item in (stacks.map {it.item}+listOf(Items.IRON_PICKAXE,Items.IRON_HOE,Items.SHIELD)).distinct()) {
            val raw=ItemStack(item);raw.damageValue=5
            val stamped=CraftTraits.stamp(CraftMaterials.stamp(raw,ForgeMaterial.IRON),trait)
            val made=Craftsmanship.apply(stamped,CraftRoll(CraftGrade.FINE,1.0,.6,.5,5),"TraitFixture","fixture")
            check(!made.isEmpty && made.damageValue==5 && CraftTraits.recorded(made)==trait)
            val finished=WeaponFinishes.preview(made,Finish.TEMPERED)
            check(!finished.isEmpty && CraftTraits.recorded(finished)==trait && finished.damageValue==5)
            val saved=decodeStack(source.registryAccess(),finished.encodeStack(source.registryAccess()) as CompoundTag)
            check(CraftTraits.recorded(saved)==trait && saved.maxDamage==finished.maxDamage)
            repeat(10) {val rebuilt=GearStats.rebuild(saved);check(rebuilt.maxDamage==saved.maxDamage && rebuilt.get(DataComponents.ATTRIBUTE_MODIFIERS)==saved.get(DataComponents.ATTRIBUTE_MODIFIERS)){"Trait bonuses stacked"}}
        }
        val unsafe=ItemStack(Items.IRON_SWORD)
        val worst=(unsafe.maxDamage*(1+CraftGrade.ROUGH.durability*TemperAndTang.config.qualityPower.get()+ForgeTrait.HONED.durability*TemperAndTang.config.traitPower.get())).toInt().coerceAtLeast(1)
        if(worst<unsafe.maxDamage){unsafe.damageValue=worst;check(!Craftsmanship.canReforge(unsafe)){"Reforge accepted wear that cannot survive the worst possible committed roll"}}
        TemperAndTang.logger.info("TEMPER_TRAITS_PASSED: all traits, four gear families, finish and serialization preservation, ten rebuilds and worst-roll wear gating")
        check(!GearSupport.supported(ItemStack(Items.WOODEN_SWORD)) && !GearSupport.supported(ItemStack(Items.LEATHER_CHESTPLATE)))
        val diamond=Craftsmanship.apply(CraftTraits.stamp(CraftMaterials.stamp(ItemStack(Items.DIAMOND_SWORD),ForgeMaterial.DIAMOND),ForgeTrait.STURDY),CraftRoll(CraftGrade.MASTERWORK,1.0,0.9,0.5,10),"SmithFixture","fixture")
        val finished=WeaponFinishes.preview(diamond,Finish.TEMPERED)
        val recipe=source.server.recipeManager.recipeById(ResourceLocation.parse("minecraft:netherite_sword_smithing")).orElseThrow().value() as SmithingTransformRecipe
        val upgrade=recipe.assembleWorkshop(SmithingRecipeInput(ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),finished,ItemStack(Items.NETHERITE_INGOT)),source.registryAccess())
        check(upgrade.item==Items.NETHERITE_SWORD && Craftsmanship.grade(upgrade)==CraftGrade.MASTERWORK)
        check(CraftMaterials.recorded(upgrade)==ForgeMaterial.NETHERITE && CraftTraits.recorded(upgrade)==ForgeTrait.STURDY){"Upgrade lost or retained the wrong material/trait"}
        check(Craftsmanship.root(upgrade).intOrZero("origin_durability")==Items.NETHERITE_SWORD.defaultInstance.maxDamage) {"Upgrade retained the old material baseline"}
        check(upgrade.maxDamage>=Items.NETHERITE_SWORD.defaultInstance.maxDamage) {"Upgrade lost craftsmanship"}
        if(TemperAndTang.modLoaded("magistuarmory") && TemperAndTang.config.epicKnights.get()) {
            val helmet=ItemStack(itemById(ResourceLocation.parse("magistuarmory:armet")))
            if(GearSupport.supported(helmet)) {
                helmet.damageValue=3
                val made=Craftsmanship.apply(CraftTraits.stamp(CraftMaterials.stamp(helmet,ForgeMaterial.STEEL),ForgeTrait.REINFORCED),CraftRoll(CraftGrade.MASTERWORK,1.0,.9,.5,10),"SmithFixture","native-upgrade")
                val base=WeaponFinishes.preview(made,Finish.TEMPERED)
                val holder=source.server.recipeManager.recipeById(ResourceLocation.parse("magistuarmory:ceremonialarmet")).orElseThrow()
                val native=holder.value() as SmithingTransformRecipe
                val input=SmithingRecipeInput(ItemStack(itemById(ResourceLocation.parse("magistuarmory:gilding_template"))),base,ItemStack(Items.GOLD_INGOT))
                check(native.matches(input,source.level))
                val gilded=native.assembleWorkshop(input,source.registryAccess())
                check(Craftsmanship.root(gilded).intOrZero("origin_durability")==gilded.item.defaultInstance.maxDamage){"Native gilding used the old armor baseline"}
                check(CraftMaterials.recorded(gilded)==ForgeMaterial.STEEL && CraftTraits.recorded(gilded)==ForgeTrait.REINFORCED && Craftsmanship.grade(gilded)==CraftGrade.MASTERWORK && gilded.damageValue==3){"Native gilding lost its recorded steel or craftsmanship"}
                check(Craftsmanship.root(gilded).stringOrEmpty("finish")==Finish.TEMPERED.key)
                check(CraftMaterials.choose(gilded,emptyList())==ForgeMaterial.STEEL){"Refining an unnamed material lost its provenance"}
                val plate=itemById(ResourceLocation.parse("magistuarmory:small_steel_plate"))
                if(plate!=Items.AIR)check(CraftMaterials.identify(ItemStack(plate))==ForgeMaterial.STEEL){"Small steel plates have no shared material identity"}
                TemperAndTang.logger.info("TEMPER_NATIVE_GILDING_PASSED: steel material, trait, finish, grade, wear and input provenance retained")
            }
        }
        val external=ItemStack(Items.IRON_SWORD).also {
            it.set(DataComponents.MAX_DAMAGE,300);it.set(DataComponents.BASE_COLOR,DyeColor.RED)
            it.set(DataComponents.CUSTOM_NAME,Component.literal("Inherited equipment"));it.damageValue=3
            it.set(DataComponents.CUSTOM_DATA,CustomData.of(CompoundTag().also {data->data.putString("foreign_fixture","preserved");data.putString("authored_priority","old")}))
        }
        val old=Craftsmanship.apply(CraftMaterials.stamp(external,ForgeMaterial.IRON),CraftRoll(CraftGrade.MASTERWORK,1.0,.9,.5,10),"SmithFixture","transfer-fixture")
        val foreignId=ResourceLocation.parse("fixture:portable_damage")
        old.set(DataComponents.ATTRIBUTE_MODIFIERS,old.get(DataComponents.ATTRIBUTE_MODIFIERS)!!.withModifierAdded(Attributes.ATTACK_DAMAGE,AttributeModifier(foreignId,1.25,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND))
        val authored=ItemStack(TemperContent.item("steel_sword")).also {it.set(DataComponents.CUSTOM_DATA,CustomData.of(CompoundTag().also {tag->tag.putString("authored_priority","new")}))}
        val transferred=GearTransfer.inherit(authored,old)
        check(transferred.maxDamage==450 && transferred.damageValue==3){"Crafting upgrade baked in old quality or lost external durability"}
        check(transferred.get(DataComponents.BASE_COLOR)==DyeColor.RED && transferred.hoverName.string=="Inherited equipment")
        check(transferred.get(DataComponents.CUSTOM_DATA)!!.copyTag().stringOrEmpty("authored_priority")=="new" && transferred.get(DataComponents.CUSTOM_DATA)!!.copyTag().stringOrEmpty("foreign_fixture")=="preserved")
        check(transferred.get(DataComponents.ATTRIBUTE_MODIFIERS)!!.modifiers().count {it.modifier().id()==foreignId}==1)
        check(transferred.get(DataComponents.ATTRIBUTE_MODIFIERS)!!.modifiers().none {it.modifier().id().namespace=="temperandtang" && it.modifier().id().path.startsWith("craft_")})
        check(Craftsmanship.grade(transferred)==null){"Crafting upgrade retained a free old quality roll"}
        TemperAndTang.logger.info("TEMPER_CRAFT_TRANSFER_PASSED: native stats, external durability, affixes, portable metadata and authored component priority")
        val progress=SmithingProgress();val uuid=UUID.randomUUID();progress.award(uuid,30,Specialty.TOOLS)
        val loaded=SmithingProgress.load(progress.save(CompoundTag(),source.registryAccess()),source.registryAccess())
        check(loaded.xp(uuid)==30L && loaded.level(uuid)==1)
        check(loaded.specialties.level(uuid, Specialty.TOOLS) == 1)
        check(loaded.specialties.level(uuid, Specialty.ARMOR) == 0)
        for (path in 0..7) {
            for (errors in 0..4) {
                var stone = Lapidary.Cut("amethyst", path)
                repeat(4) { step ->
                    check(Lapidary.read(stone.stack().copy()) == stone)
                    stone = stone.finishPass(100, if (step < errors) 8 else 0)
                }
                for (gold in listOf(false, true)) {
                    val ring = Lapidary.jewel(stone, if (gold) "gold" else "silver", "ring", "solitaire", 1, "SmithFixture")
                    check(jewelryModifiers(ring).isEmpty())
                }
                check(stone.done && stone.grade == 5 - errors && Lapidary.read(stone.stack()) == Lapidary.finished(stone.stone, stone.grade, stone.flaws))
            }
        }
        check(Lapidary.names.size == 10)
        check(Lapidary.inputs.size in 9..10 && Lapidary.names - Lapidary.inputs.keys == setOf("amber") - Lapidary.inputs.keys)
        for ((name, rawItem) in Lapidary.inputs) {
            val rawStack = ItemStack(rawItem)
            check(Lapidary.raw(rawStack) == name)
            rawStack.set(DataComponents.CUSTOM_NAME, Component.literal("Protected"))
            check(Lapidary.raw(rawStack) == null)
        }
        check(Lapidary.raw(ItemStack(Items.FIRE_CORAL)) == null)
        check(Lapidary.raw(ItemStack(Items.DEAD_FIRE_CORAL)) == "coral")
        check(("amber" in Lapidary.inputs) == ("solitaire_gold_amber_ring" in TemperContent.creativeIds))
        TemperAndTang.logger.info("Lapidary inputs: {}", Lapidary.inputs.keys)
        for (material in Lapidary.names) {
            for (seed in 0..7) {
                val rules = DopRules.stone(material)
                val raw = Lapidary.Cut(material, seed, grain = 32767)
                val polish = raw.copy(step = 3, perfect = 3)
                val late = DopRules.band(polish) + 1
                check(polish.finishPass(100, late).grade == 4 && polish.finishPass(rules.clean, 0).grade == 4)
                check(!polish.succeeds(polish.assess(100, late)) && polish.succeeds(polish.assess(rules.clean, 0)))
                var cut = raw
                repeat(4) {
                    val band = DopRules.band(cut)
                    // An unattended wheel must run past even the latest valid lift.
                    check(DopRules.LEAD+DopRules.depth(cut)+band < DopRules.TOTAL)
                    check(DopRules.percent(33,34)==97 && DopRules.percent(32,34)<97)
                    for (sign in listOf(-1,1)) {
                        check(cut.succeeds(cut.assess(100,sign*band)))
                        check(!cut.succeeds(cut.assess(100,sign*(band+1))))
                    }
                    check(cut.finishPass(rules.precise, band).perfect == cut.perfect + 1)
                    check(cut.finishPass(100, -band - 1).misses == cut.misses + 1)
                    check(cut.finishPass(rules.clean, 0).misses == cut.misses)
                    for (tick in DopRules.LEAD..DopRules.LEAD + DopRules.depth(cut)) {
                        val target = DopRules.goal(cut, tick.toFloat())
                        check(target in -DopRules.LIMIT..DopRules.LIMIT)
                        check(DopRules.aligned(cut, tick.toFloat(), target, 1))
                    }
                    cut = cut.finishPass(if (it == 0) 74 else 100, 0)
                }
                check(cut.reviewing && Lapidary.read(cut.stack()) == cut)
                cut = checkNotNull(cut.select(raw.target))
                check(cut.correcting && Lapidary.read(cut.stack()) == cut)
                check(!cut.succeeds(cut.assess(rules.precise - 1, 0)) && cut.succeeds(cut.assess(rules.precise, 0)))
                val missed = cut.finishPass(rules.precise - 1, 0)
                val repaired = cut.finishPass(rules.precise, 0)
                check(missed.done && missed.flaws == 1 && missed.grade < repaired.grade)
                check(repaired.done && repaired.flaws == 0 && repaired.grade == 4)
                check(Lapidary.read(repaired.stack()) == Lapidary.finished(repaired.stone, repaired.grade, repaired.flaws))
                check(runCatching { repaired.finishPass(100, 0) }.isFailure)
            }
        }
        verifyAnvilResume(source)
        verifyJewelry(source)
        verifyBowyer(source)
        if (System.getenv("TT_PREVIEW_RANGE") == "yes") rangeTest(source)
        TemperAndTang.logger.info("LAPIDARY_VERIFY_PASSED")
        val firstMark = Craftsmanship.apply(ItemStack(Items.IRON_SWORD), CraftRules.roll(.9, 7, .4), "First", "fixture")
        val nextMark = Craftsmanship.apply(firstMark, CraftRules.roll(.7, 3, .2), "Second", "reforge:fixture")
        val mark = Craftsmanship.data(nextMark)
        check(mark.stringOrEmpty("maker") == "First")
        check(mark.stringOrEmpty("reforged_by") == "Second" && mark.intOrZero("original_mastery") == 7)
        val movementIds=listOf(Items.IRON_HELMET,Items.IRON_CHESTPLATE,Items.IRON_LEGGINGS,Items.IRON_BOOTS).map {item->
            val light=WeaponFinishes.preview(ItemStack(item),Finish.LIGHTENED)
            val entries = light.get(DataComponents.ATTRIBUTE_MODIFIERS)!!.modifiers()
            check(entries.any { it.attribute() == Attributes.ARMOR && it.modifier().amount() > 0 }) {
                "Lightening $item removed its base protection"
            }
            entries.single {it.attribute()==Attributes.MOVEMENT_SPEED}.modifier().id()
        }
        check(movementIds.toSet().size==4) {"Armor movement modifiers collide across equipment slots"}
        check(GearSupport.supported(ItemStack(Items.IRON_HOE)) && GearSupport.supported(ItemStack(Items.GOLDEN_HOE))){"Metal tools bypass the workshop filter"}
        check(WorkshopPlans.bookSlot(emptyList()) == "-")
        check(WorkshopPlans.bookSlot(listOf(ItemStack(Items.IRON_INGOT), ItemStack(Items.GOLD_INGOT))) ==
            "minecraft:iron_ingot|minecraft:gold_ingot")
        val bench = Fixture(source, "shaping_anvil")
        val catalogPlayer = bench.player
        if (TemperAndTang.config.thermalEnabled.get()) {
            val flux = ItemStack(TemperContent.item("smithing_flux"), 2)
            val sword = ThermalState.heated(ItemStack(Items.IRON_SWORD), source.level)
            bench.press("mode")
            fun move(index: Int, stack: ItemStack) {
                catalogPlayer.inventory.setItem(index, stack.copy())
                ActionHandler.apply(bench.context, bench.logic, catalogPlayer,
                    StationAction.Click(StationAction.Target.Inventory(index), 0, StationAction.ClickKind.QUICK_MOVE))
            }
            move(9, flux)
            move(10, sword)
            check(bench.state.getItem(T.GEAR).item == sword.item && bench.state.getItem(T.FLUX).count == 2) {
                "Quick move missed reforge slots"
            }
            check((0..8).all { bench.state.getItem(T.grid(it)).isEmpty })
            bench.press("clear_pattern")
            check(bench.state.getItem(T.GEAR).isEmpty && bench.state.getItem(T.FLUX).isEmpty)
            bench.press("mode")
            move(11, ItemStack(Items.STICK))
            check((0..8).any { bench.state.getItem(T.grid(it)).item == Items.STICK })
            bench.press("clear_pattern")
            bench.press("clear_pattern")
            check((0..8).all { bench.state.getItem(T.grid(it)).isEmpty })
            val contents = (0 until 36).map { catalogPlayer.inventory.getItem(it) }
            check(contents.filter { it.item == Items.STICK }.sumOf { it.count } == 1)
            check(contents.filter { it.item == flux.item }.sumOf { it.count } == 2)
            check(contents.count { it.item == sword.item } == 1)
            val pack = catalogPlayer.inventory
            for (i in 0 until 36) pack.setItem(i, ItemStack(Items.DIRT, 64))
            pack.setItem(0, ItemStack(Items.IRON_INGOT, 62))
            bench.put(T.grid(1), ItemStack(Items.IRON_INGOT))
            bench.put(T.grid(4), ItemStack(Items.IRON_INGOT))
            bench.put(T.grid(7), ItemStack(Items.STICK))
            bench.press("clear_pattern")
            check(pack.getItem(0).count == 62 && listOf(1,4,7).all { !bench.state.getItem(T.grid(it)).isEmpty })
            pack.setItem(1, ItemStack(Items.STICK, 63))
            repeat(2) { bench.press("clear_pattern") }
            check(pack.getItem(0).count == 64 && pack.getItem(1).count == 64)
            check((0..8).all { bench.state.getItem(T.grid(it)).isEmpty })
        }
        val copper = mutableSetOf<String>()
        val cores = mutableMapOf<ForgeMaterial, Int>()
        var patterns=0;var armor=0;var knights=0;var swords=0;var more=0
        for(plan in WorkshopPlans.forming(source.level).filterNot {it.polishing}) {
            val cells = plan.bookIngredients().split(' ')
            check(cells.size == 9)
            plan.ghosts.forEachIndexed { index, stack ->
                val icon = if (stack.isEmpty) "-" else BuiltInRegistries.ITEM.getKey(stack.item).toString()
                check(cells[index].substringBefore('|') == icon) { "Misaligned book slot $index for " + plan.id }
            }
            val grid=plan.ghosts.map {if(WorkshopPlans.metal(it))ThermalState.heated(it,source.level)else it.copy()}
            check(plan.matches(grid,source.level) && plan.hot(grid,source.level)) {"Unreachable pattern: "+plan.id}
            val result=plan.assemble(grid,source.level)
            check(!result.isEmpty && GearSupport.supported(result) && Craftsmanship.canReforge(result)) {"Invalid patterned result: "+plan.id}
            val forged=plan.output(grid,source.level,catalogPlayer,plan.required(),.95)
            check(ThermalState.blank(forged)){"Could not forge pattern "+plan.id}
            val quenched=ThermalState.quenched(forged,source.level)
            check(quenched.item==result.item && Craftsmanship.grade(quenched)!=null && !ThermalState.pending(quenched)){"Quenching lost authored equipment: "+plan.id}
            val finished=WeaponFinishes.preview(quenched,Finish.TEMPERED)
            check(!finished.isEmpty && finished.item==result.item && CraftTraits.recorded(finished)==CraftTraits.recorded(quenched)){"Finishing lost equipment or trait: "+plan.id}
            val resultId = BuiltInRegistries.ITEM.getKey(result.item)
            if (resultId.namespace == "minecraft" && resultId.path.startsWith("copper_")) copper.add(resultId.path)
            if (resultId.namespace == "simplyswords" && plan.core() != null) {
                val metal = plan.core()!!
                check(CraftMaterials.recorded(finished) == metal) { "Wrong tier for ${plan.id}: ${CraftMaterials.recorded(finished)}" }
                val preview = plan.preview(source.registryAccess())
                check(preview.get(DataComponents.ITEM_NAME) == finished.get(DataComponents.ITEM_NAME))
                val reforged = Craftsmanship.forge(finished, .95, catalogPlayer, "reforge:$resultId")
                check(CraftMaterials.recorded(reforged) == metal)
                cores[metal] = cores.getOrDefault(metal, 0) + 1
            }
            if(plan.id.namespace==TemperAndTang.MOD_ID && plan.id.path.startsWith("steel_core/")) {
                check(CraftMaterials.recorded(finished)==ForgeMaterial.STEEL){"Native steel-core material lost: ${plan.id}"}
                val reforged=Craftsmanship.forge(finished,.95,catalogPlayer,"reforge:"+BuiltInRegistries.ITEM.getKey(finished.item))
                check(!reforged.isEmpty && CraftMaterials.recorded(reforged)==ForgeMaterial.STEEL){"Reforging downgraded steel to iron: ${plan.id}"}
            }
            val saved=decodeStack(source.registryAccess(),finished.encodeStack(source.registryAccess()) as CompoundTag)
            check(saved.item==result.item && saved.maxDamage==finished.maxDamage && CraftMaterials.recorded(saved)==CraftMaterials.recorded(finished)){"Catalog save failed: "+plan.id}
            patterns++;if(GearSupport.armor(result))armor++
            if(plan.id.namespace=="magistuarmory")knights++
            if(plan.id.namespace=="simplyswords")swords++
            if(plan.id.namespace=="simplymore")more++
        }
        SmithingProgress.get(source.server).forgetFixture(catalogPlayer.uuid)
        val routed=TemperAndTang.config.thermalEnabled.get() && TemperAndTang.config.recipeIntegration.get()
        TemperAndTang.logger.info("Workshop routing: copper={}, Simply Swords cores={}", copper, cores)
        if(routed)check(patterns>0 && armor>0)
        else {
            check(source.server.recipeManager.recipeById(ResourceLocation.parse("minecraft:iron_sword")).orElseThrow().value().type==RecipeType.CRAFTING)
            check(source.server.recipeManager.recipeById(TemperAndTang.id("bronze_sword")).orElseThrow().value().type==RecipeType.CRAFTING)
        }
        val exempt = com.bareminimumstudios.temperandtang.smithing.SmithingExemptions.parse(TemperAndTang.config.smithingExemptions.get())
        if(routed && "magistuarmory:" !in exempt && TemperAndTang.modLoaded("magistuarmory") && TemperAndTang.config.epicKnights.get())check(knights>0) {"Epic Knights patterns are missing"}
        if(routed && "simplyswords:" !in exempt && TemperAndTang.modLoaded("simplyswords") && TemperAndTang.config.simplySwords.get())check(swords>0) {"Simply Swords patterns are missing"}
        if(routed && "simplymore:" !in exempt && TemperAndTang.modLoaded("simplymore") && TemperAndTang.config.simplyMore.get())check(more>0){"Simply More patterns are missing"}
        TemperAndTang.logger.info("TEMPER_CRAFT_STATS_PASSED: {} gear types, five grades, stat/finish/persistence invariants; {} patterns ({} armor, {} Epic Knights, {} Simply Swords, {} Simply More)",stacks.size,patterns,armor,knights,swords,more)
    }
    fun startRefining(source:CommandSourceStack)=WorkshopVerification.start(source)
    fun startFinishing(source:CommandSourceStack) {
        val key=source.server to "finishing";check(key !in jobs)
        val f=Fixture(source,"finishing_anvil");val p=Fixture(source,"finishing_anvil")
        val hammer=TemperContent.item("smithing_hammer");val material=TemperContent.item("tempering_compound")
        val retry = Fixture(source, "finishing_anvil")
        val original = WeaponFinishes.preview(ItemStack(Items.IRON_SWORD), Finish.TEMPERED, .6)
        retry.put(F.WEAPON, original)
        retry.put(F.MATERIAL, ItemStack(material, 3))
        retry.put(F.HAMMER, ItemStack(hammer))
        retry.press("retry_finish")
        check(retry.state.getControl("rework") == 1f)
        var retryDone = false
        val concede = Fixture(source, "finishing_anvil")
        val previous = WeaponFinishes.preview(ItemStack(Items.IRON_SWORD), Finish.TEMPERED, .999)
        concede.put(F.WEAPON, previous)
        concede.put(F.MATERIAL, ItemStack(material, 2))
        concede.put(F.HAMMER, ItemStack(hammer))
        concede.press("retry_finish")
        concede.press("strike") // Deliberately early. Even perfect remaining hits cannot beat 99.9%.
        check(concede.state.getControl("unreachable") == 1f)
        concede.press("retry_finish")
        check(concede.state.getControl("progress") == 0f && concede.take().isEmpty)
        check(concede.state.getItem(F.MATERIAL).count == 1 && concede.state.getItem(F.HAMMER).damageValue == 1)
        check(ItemStack.matches(concede.state.getItem(F.WEAPON), previous))
        check(SmithingProgress.get(source.server).xp(concede.player.uuid) == 0L)
        concede.close()
        f.put(F.WEAPON,ItemStack(Items.IRON_CHESTPLATE));f.put(F.MATERIAL,ItemStack(material,2));f.put(F.HAMMER,ItemStack(hammer));f.player.experienceLevel=0
        var phase=0;val start=source.level.gameTime
        val edge = Fixture(source, "finishing_anvil")
        val quartz = Lapidary.Cut("quartz", 0, 4, perfect = 4).stack()
        edge.put(F.WEAPON, edgeTool())
        edge.put(F.HAMMER, ItemStack(hammer))
        edge.put(F.MATERIAL, quartz)
        val progress = SmithingProgress.get(source.server)
        val smith = edge.player
        val precision = "temperandtang:precision_cutting"
        val creative = mutableListOf<ItemStack>()
        TemperContent.populate(CreativeModeTabs.INGREDIENTS) { creative.add(it) }
        val sheets = creative.filter { it.item == TemperContent.item("smithing_blueprint") }
        val ids = sheets.map(BlueprintStudies::id)
        val studies = BlueprintStudies.catalog(source.server).map { it.id }
        for (id in ids) {
            check((id in studies) == com.bareminimumstudios.temperandtang.compat.TemplateLoot.studyEnabled(id)) {
                "Unexpected study requirement for $id"
            }
        }
        val workshop = mutableListOf<ItemStack>()
        WorkshopTab.populate(source.registryAccess()) { workshop.add(it) }
        check(workshop.none { it.isEmpty || it.count != 1 })
        val oldBlend = TemperContent.item("bronze_blend")
        check(!HearthProcesses.listedRefiningInput(ItemStack(oldBlend)))
        check(creative.none { it.item == oldBlend } && workshop.none { it.item == oldBlend })
        val catalog = workshop.filterNot {
            it.item == TemperContent.item("smithing_blueprint") ||
                FinishProfile.read(Craftsmanship.root(it)).isNotEmpty() || MiningEdge.read(it) != null
        }
        val bows = catalog.filter { BowCraft.record(it) != null }
        check(bows.size == 6 && bows.map { BowCraft.record(it)!!.stringOrEmpty("frame") to it.item }.distinct().size == 6)
        val singles = catalog.filterNot { Lapidary.read(it)?.done == true || BowCraft.record(it) != null }
        check(singles.map { it.item }.distinct().size == singles.size)
        check(TemperContent.creativeIds.all { id -> catalog.any { it.item == TemperContent.item(id) } })
        check(workshop.filter { it.item == TemperContent.item("smithing_blueprint") }.map(BlueprintStudies::id) == ids)
        val gems = catalog.mapNotNull(Lapidary::read)
        check(gems.filterNot { it.done }.map { it.stone } == Lapidary.names.toList())
        check(gems.filter { it.done }.map { it.stone to it.grade } ==
            Lapidary.names.flatMap { stone -> (1..5).map { stone to it } })
        val first = Lapidary.Cut("diamond", 2, step = 4, misses = 4, grain = 120)
        val sample = first.stack()
        check(sample.maxStackSize == 64)
        fun stacks(other: ItemStack) = ItemStack.isSameItemSameComponents(sample, other)
        check(stacks(first.copy(seed = 5, grain = 39).stack()))
        check(stacks(Lapidary.finished("diamond", 1).stack()))
        check(!stacks(Lapidary.finished("diamond", 2).stack()))
        check(!stacks(Lapidary.finished("diamond", 1, flaws = 1).stack()))
        check(!stacks(first.copy(masterCut = true).stack()))
        val legacy = sample.copy()
        legacy.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
            putString("stone", "diamond")
            putInt("step", 4)
            putInt("path", 2)
            putInt("misses", 4)
            putInt("grain", 120)
        }))
        check(stacks(Lapidary.refreshLegacy(legacy)))
        check(Lapidary.refreshLegacy(sample) === sample)
        TemperAndTang.logger.info("WORKSHOP_TAB_PASSED: {} ordered entries", workshop.size)
        val pages = WorkshopDisplays.studyPages()
        check(pages.map { it.id }.toSet().size == pages.size && pages.size >= ids.size * 2)
        val discovered = ids.filter { it in studies }
        check(discovered.all { id -> pages.any { BlueprintStudies.id(it.output) == id } &&
            pages.any { page -> page.catalysts.any { BlueprintStudies.id(it) == id } } })
        TemperAndTang.logger.info("STUDY_VIEWERS_PASSED: {} discovery and rank examples", pages.size)
        check(pages.none { page -> (page.catalysts + page.output).any { BlueprintStudies.id(it) in ids - discovered } })
        check(ids.size == 24 && "" !in ids && ids.distinct() == ids)
        check(sheets.all { it.count == 1 })
        for (id in ids) {
            val key = TemperAndTang.id("blueprints/" + id.substringAfter(':'))
            val recipe = source.level.serverRecipes().recipeById(key).orElse(null)
            val enabled = com.bareminimumstudios.temperandtang.compat.TemplateLoot.recipeEnabled(key)
            check((recipe != null) == enabled) { "Blueprint recipe $key, expected enabled=$enabled" }
            if (recipe != null) check(BlueprintStudies.id(recipe.value().workshopResult(source.registryAccess())) == id)
        }
        TemperAndTang.logger.info("BLUEPRINT_CREATIVE_PASSED: {} distinct techniques", ids.size)
        val gatedPlan = WorkshopPlans.forming(source.level).firstOrNull {
            BlueprintStudies.missingPattern(smith, it.id.toString()) != null
        }
        if (gatedPlan != null) {
            val pattern = gatedPlan.id.toString()
            val station = Fixture(source, "shaping_anvil")
            val user = station.player
            try {
                station.press("select_pattern", data = CompoundTag().also { it.putString("pattern", pattern) })
                val studies = BlueprintStudies.catalog(source.server).filter { pattern in it.patterns }
                for (study in studies) {
                    station.logic.updateOutputs(station.context)
                    check(station.state.data().stringOrEmpty("study") == study.id)
                    check(BlueprintStudies.study(user, BlueprintStudies.sheet(study.id)))
                }
                station.logic.updateOutputs(station.context)
                check(station.state.data().stringOrEmpty("study").isEmpty())
                check(BlueprintStudies.missingPattern(smith, pattern) != null)
                TemperAndTang.logger.info("BLUEPRINT_PATTERN_PASSED: {} learned with {} studies", pattern, studies.size)
            } finally {
                progress.forgetFixture(user.uuid)
            }
        }
        val unknown = BlueprintStudies.sheet("temperandtang:absent_test_study")
        check(!BlueprintStudies.study(smith, unknown) && unknown.count == 1)
        val sheet = sheets.single { BlueprintStudies.id(it) == precision }.copy().also { it.count = 2 }
        val gated = BlueprintStudies.missing(smith, MiningEdge.PRECISION_I, null, edgeTool())
        if (gated == precision) {
            // Enough skill and a perfect stone must not bypass a missing study.
            progress.award(smith.uuid, 100, Specialty.TOOLS)
            edge.put(F.MATERIAL, quartz)
            edge.press("strike")
            check(edge.sparks == 0 && edge.take().isEmpty && edge.state.getItem(F.MATERIAL).count == 1)
            progress.forgetFixture(smith.uuid)
            check(BlueprintStudies.study(smith, sheet) && sheet.count == 1)
            check(!BlueprintStudies.study(smith, sheet) && sheet.count == 1)
            check(!progress.journal.knows(p.player.uuid, precision))
            val restored = SmithingProgress.load(progress.save(CompoundTag(), source.registryAccess()), source.registryAccess())
            check(restored.journal.knows(smith.uuid, precision) && !restored.journal.knows(f.player.uuid, precision))
            check(BlueprintStudies.missing(smith, MiningEdge.PRECISION_III, null, edgeTool()) == null)
            edge.put(F.MATERIAL, quartz)
            TemperAndTang.logger.info("BLUEPRINT_STUDY_PASSED: locked attempt, study, duplicate, save/load, second player")
        }
        edge.press("strike")
        check(edge.state.getControl("progress") == 0f && edge.sparks == 0)
        edge.put(F.HAMMER, ItemStack.EMPTY)
        SmithingProgress.get(source.server).award(edge.player.uuid, 100, Specialty.TOOLS)
        edge.put(F.MATERIAL, quartz)
        check(edge.state.getControl("tool_level") == 2f)
        jobs[key]=Job(source,listOf(f,p,edge,retry)) {
            if (!retryDone && retry.aim()) {
                retry.press("strike")
                if (retry.state.getControl("progress") == 1f) {
                    retry.press("retry_finish")
                    check(retry.state.getControl("progress") == 1f && retry.state.getControl("rework") == 1f)
                }
                if (!retry.state.getItem(F.FINISHED).isEmpty) {
                    val improved = retry.take()
                    val entry = FinishProfile.read(Craftsmanship.root(improved)).single()
                    check(entry.finish == Finish.TEMPERED && entry.rank == 1 && entry.accuracy > .6)
                    check(retry.state.getItem(F.MATERIAL).count == 2 && retry.take().isEmpty)
                    check(progress.xp(retry.player.uuid) == 0L)
                    retryDone = true
                }
            }
            check(source.level.gameTime-start<1800) {"Finishing scenario timed out"}
            if(phase==0 && f.aim()) {
                f.rejectGuest(p, "strike")
                val before=f.state.getControl("progress")
                f.press("strike");f.press("strike",false)
                check(!f.state.getItem(F.FINISHED).isEmpty || f.state.getControl("progress")==before+1) {"Finishing spam bypass"}
                if(!f.state.getOutput("result").isEmpty) {
                    val cost = TemperAndTang.config.finishCost()
                    if (cost > 0) {
                        check(f.take().isEmpty && f.state.getItem(F.MATERIAL).count==2 && f.state.getItem(F.HAMMER).damageValue==0)
                        f.player.experienceLevel = cost + 3
                    }
                    f.rejectGuest(p, "strike")
                    check(p.player.experienceLevel == 10 && f.state.getItem(F.MATERIAL).count == if (cost > 0) 2 else 1)
                    val result = f.take()
                    check(!result.isEmpty && f.player.experienceLevel == (if (cost > 0) 3 else 0) && f.take().isEmpty)
                    check(SmithingProgress.get(source.server).xp(f.player.uuid) > 0)
                    check(f.state.getItem(F.HAMMER).damageValue==TemperAndTang.config.requiredStrikes.get())
                    check(f.sparks==TemperAndTang.config.requiredStrikes.get())
                    p.put(F.WEAPON,result);p.put(F.MATERIAL,ItemStack(material,2));p.put(F.HAMMER,ItemStack(hammer));p.press("strike")
                    check(p.state.getControl("progress")==0f) {"Repeated finish accepted"}
                    p.put(F.WEAPON,ItemStack(Items.IRON_SWORD));phase=1
                }
            } else if(phase==1 && p.aim()) {
                p.press("strike");p.close()
                check(p.count(Items.IRON_SWORD)==1 && p.count(material)==2 && p.player.experienceLevel==10) { "Cancelled: sword=${p.count(Items.IRON_SWORD)}, stock=${p.count(material)}, bound=${p.state.isBound("weapon")}, left=${p.state.getItem(F.WEAPON)}" }
                check(p.player.inventory.storageItems().first {it.item==hammer}.damageValue==0)
                edge.put(F.HAMMER, ItemStack(hammer))
                phase=2;TemperAndTang.logger.info("TEMPER_CRAFT_FINISHING_PASSED: scored strikes, tiny sparks, XP recovery, tool/material costs, duplicate refusal and partial cancellation")
            }
            if (phase == 2 && edge.state.getControl("target") > edge.state.getControl("window")) {
                edge.press("strike")
                if (edge.sparks == TemperAndTang.config.requiredStrikes.get()) {
                    check(edge.take().isEmpty && edge.state.getControl("progress") == 0f)
                    check(edge.state.getItem(F.MATERIAL).isEmpty && edge.state.getItem(F.HAMMER).damageValue == 1)
                    edge.put(F.MATERIAL, quartz)
                    check(edge.player.experienceLevel == 10 && edge.state.getItem(F.WEAPON).item == Items.IRON_PICKAXE)
                    phase = 3
                }
            } else if (phase == 3 && edge.aim()) {
                edge.rejectGuest(f, "strike")
                edge.press("strike")
                if (!edge.state.getItem(F.FINISHED).isEmpty) {
                    val made = edge.take()
                    check(MiningEdge.read(made) == MiningEdge.PRECISION_I && edge.take().isEmpty)
                    check(edge.state.getItem(F.MATERIAL).isEmpty)
                    check(edge.state.getItem(F.HAMMER).damageValue == 1 + TemperAndTang.config.requiredStrikes.get())
                    check(edge.player.experienceLevel == 10 - TemperAndTang.config.finishCost())
                    TemperAndTang.logger.info("EDGE_STATION_PASSED: mastery gate, guest rejection, missed run, retry, costs and single collection")
                    phase = 4
                }
            }
            phase==4 && retryDone
        }
        source.sendSuccess({Component.literal("Running isolated scored finishing scenarios...")},false)
    }
    fun startThermal(source:CommandSourceStack) {
        val key=source.server to "thermal";check(key !in jobs)
        val fixtures=mutableListOf<Fixture>()
        fun make(name:String)=Fixture(source,name).also {fixtures.add(it)}
        val hearth=make("charcoal_hearth");val shaper=make("shaping_anvil");val reforge=make("shaping_anvil");val blueprint=make("shaping_anvil")
        val level=source.level;val plans=WorkshopPlans.forming(level)
        val axe = plans.first { it.recipe.workshopResult(level.registryAccess()).item == TemperContent.item("bronze_axe") }
        val chosen = make("shaping_anvil")
        chosen.press("select_pattern", data = CompoundTag().also { it.putString("pattern", axe.id.toString()) })
        for (slot in listOf(4, 7, 1, 0, 3)) {
            chosen.put(T.grid(slot), ItemStack(if (slot == 4 || slot == 7) Items.STICK else TemperContent.item("bronze_ingot")))
            check(chosen.state.data().stringOrEmpty("pattern_id") == axe.id.toString()) { "Lost selected axe at slot $slot" }
        }
        chosen.close()
        fixtures.remove(chosen)
        val barrelPos = BlockPos.containing(source.position).above(5)
        val barrelBlock = TemperContent.block("quenching_trough")
        check(level.getBlockState(barrelPos).isAir)
        var trough = Fixture(source, "quenching_trough", barrelPos).also { fixtures.add(it) }
        fun reopenTrough() {
            trough.close()
            fixtures.remove(trough)
            trough = Fixture(source, "quenching_trough", barrelPos).also { fixtures.add(it) }
        }
        fun pourIntoBarrel(stack: ItemStack): ItemStack {
            val water = SlotRef.of("water")
            val inventory = trough.player.inventory
            // Empty the backpack for the container assertion without unequipping the smith.
            val offhand = trough.player.offhandItem.copy()
            inventory.clearContent()
            trough.player.setItemSlot(EquipmentSlot.OFFHAND, offhand)
            trough.put(water, stack)
            trough.tick()
            check(trough.state.getItem(water).isEmpty)
            return inventory.storageItems().single { !it.isEmpty }.copy()
        }

        val plan=plans.first {it.recipe.workshopResult(level.registryAccess()).item==TemperContent.item("bronze_pickaxe")}
        // Probe vanilla container remainders with an offset, two-column input.
        val offset = MutableList(9) { ItemStack.EMPTY }
        offset[4] = ItemStack(Items.IRON_INGOT)
        offset[5] = ItemStack(Items.WATER_BUCKET)
        offset[7] = ItemStack(Items.LAVA_BUCKET)
        val returned = plan.remainders(offset)
        check(returned.indices.filter { !returned[it].isEmpty } == listOf(5, 7) &&
            returned[5].item == Items.BUCKET && returned[7].item == Items.BUCKET) {
            "Shaping moved a returned container to the wrong slot"
        }
        val pailRecipe = level.serverRecipes().recipeById(TemperAndTang.id("wooden_pail")).orElseThrow().value() as CraftingRecipe
        val pailInput = CraftingInput.of(3, 2, listOf(
            ItemStack(Items.OAK_SLAB), ItemStack.EMPTY, ItemStack(Items.OAK_SLAB),
            ItemStack.EMPTY, ItemStack(Items.OAK_PLANKS), ItemStack.EMPTY
        ))
        check(pailRecipe.matches(pailInput, level))
        val emptyPail = pailRecipe.assembleWorkshop(pailInput, level.registryAccess())
        check(emptyPail.item == TemperContent.item("wooden_pail"))
        check(emptyPail.maxStackSize == 16)
        val pailStack = emptyPail.copyWithCount(16)
        val filledExample = ItemStack(TemperContent.item("water_pail"))
        check(filledExample.maxStackSize == 1)
        val splitRemainder = ItemUtils.createFilledResult(pailStack, trough.player, filledExample.copy())
        check(splitRemainder.count == 15 && trough.count(filledExample.item) == 1)
        var remaining = emptyPail
        repeat(5) { index ->
            val filled = PailWear.copy(remaining, filledExample.copy())
            remaining = PailWear.emptyAfterUse(filled)
            check(remaining.isEmpty == (index == 4))
            if (!remaining.isEmpty) {
                check(remaining.item == emptyPail.item && remaining.maxStackSize == 16)
                check(!ItemStack.isSameItemSameComponents(remaining, emptyPail))
            }
        }

        val waterPos = BlockPos.containing(source.position).above(4)
        val originalBlock = level.getBlockState(waterPos)
        check(originalBlock.isAir) { "Run verify_thermal in a disposable world with clear space above the command" }
        val hit = BlockHitResult(Vec3.atCenterOf(waterPos), Direction.UP, waterPos, false)
        val filledPail = try {
            check(QuenchWater.fill(level, trough.player, hit, emptyPail) == null)
            check(level.setBlockAndUpdate(waterPos, Blocks.LAVA.defaultBlockState()))
            check(QuenchWater.fill(level, trough.player, hit, emptyPail) == null)
            check(level.getBlockState(waterPos).`is`(Blocks.LAVA))
            check(level.setBlockAndUpdate(waterPos, Blocks.WATER.defaultBlockState()))
            checkNotNull(QuenchWater.fill(level, trough.player, hit, emptyPail)).also {
                check(it.item == TemperContent.item("water_pail") && level.getBlockState(waterPos).isAir)
            }
        } finally {
            level.setBlockAndUpdate(waterPos, originalBlock)
        }
        val snow = try {
            check(level.setBlockAndUpdate(waterPos, Blocks.POWDER_SNOW.defaultBlockState()))
            checkNotNull(QuenchWater.fill(level, trough.player, hit, emptyPail)).also {
                check(it.item == TemperContent.item("powder_snow_pail") && level.getBlockState(waterPos).isAir)
            }
        } finally {
            level.setBlockAndUpdate(waterPos, originalBlock)
        }
        val below = waterPos.below()
        val pourHit = BlockHitResult(Vec3.atCenterOf(below), Direction.UP, below, false)
        try {
            check(QuenchWater.pour(level, trough.player, pourHit, filledPail)) { "Pail could not pour water" }
            check(level.getFluidState(waterPos).isSource && level.getBlockState(waterPos).`is`(Blocks.WATER))
            check(level.setBlockAndUpdate(waterPos, originalBlock))
            check(QuenchWater.pour(level, trough.player, pourHit, snow))
            check(level.getBlockState(waterPos).`is`(Blocks.POWDER_SNOW))

        } finally {
            level.setBlockAndUpdate(waterPos, originalBlock)
        }
        val cow = createPailFixtureCow(level)
        try {
            val hand = InteractionHand.MAIN_HAND
            trough.player.setItemInHand(hand, emptyPail.copy())
            val original = trough.player.getItemInHand(hand)
            check(original.item.interactLivingEntity(original, trough.player, cow, hand) == InteractionResult.SUCCESS)
            check(!original.isEmpty) { "Player interaction would discard the last filled pail" }
            val milk = trough.player.getItemInHand(hand)
            check(milk.item == TemperContent.item("milk_pail") && !QuenchWater.filled(milk))
            check(ItemStack.matches(milk.item.finishUsingItem(milk, level, trough.player), PailWear.emptyAfterUse(ItemStack(milk.item))))
        } finally {
            trough.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY)
            cow.discard()
        }
        TemperAndTang.logger.info("WOODEN_PAIL_LIQUIDS_PASSED: water and powder snow pickup/pour, milk pickup/use, lava refusal, 16 empty stacks and five-use wear")
        check(QuenchWater.remainder(ItemStack(Items.WATER_BUCKET)).`is`(Items.BUCKET))
        val hammer=TemperContent.item("smithing_hammer");val bronze=TemperContent.item("bronze_ingot")
        hearth.put(T.STOCK,ItemStack(bronze,8));hearth.press("heat");check(hearth.take().isEmpty)
        hearth.put(T.FUEL,ItemStack(Items.CHARCOAL,4));hearth.press("heat");val left=hearth.state.getItem(T.FUEL).count
        repeat(5) {hearth.press("heat")};check(hearth.state.getItem(T.FUEL).count==left)
        var closedUntil = 0L
        var phase=0;var shaped=ItemStack.EMPTY;var grade:CraftGrade?=null;var accuracy=0
        val start=level.gameTime
        fun prepare(f:Fixture) {plan.ghosts.forEachIndexed {i,it->f.put(T.grid(i),if(WorkshopPlans.metal(it))ThermalState.heated(it,level)else it)};f.put(T.HAMMER,ItemStack(hammer))}
        val wheel = make("lapidary_bench")
        val rough = Lapidary.Cut("diamond", 2, grain = 1468).stack()
        wheel.put(JewelerStation.stone, rough)
        wheel.press("3", data = CompoundTag().apply { putInt("step", 0); putInt("tilt", 110) })
        val benchPos = barrelPos.above(3)
        val benchBlock = TemperContent.block("lapidary_bench")
        check(level.getBlockState(benchPos).isAir && level.setBlockAndUpdate(benchPos, benchBlock.defaultBlockState()))
        val breakWheel = Fixture(source, "lapidary_bench", benchPos).also { fixtures.add(it) }
        breakWheel.put(JewelerStation.stone, rough)
        breakWheel.press("3", data = CompoundTag().apply { putInt("step", 0); putInt("tilt", 110) })
        jobs[key]=Job(source,fixtures,cleanup = {
            if (level.getBlockState(benchPos).`is`(benchBlock)) level.removeBlock(benchPos, false)
            if (level.getBlockState(barrelPos).`is`(barrelBlock)) level.removeBlock(barrelPos,false)
        }) {
            check(level.gameTime-start<4000) {"Thermal scenario timed out phase $phase"}
            if (wheel in fixtures && level.gameTime - start >= 12L) {
                check(wheel.state.getControl("pass") > DopRules.LEAD + 1)
                // Break first, then deliver a delayed close. The drop pays for the
                // interrupted pass and neither path may produce a second gem.
                val block = level.getBlockEntity(benchPos) as WorkshopSupply
                val drop = block.drainForRemoval().single { !it.isEmpty }
                val broken = checkNotNull(Lapidary.read(drop))
                check(drop.count == 1 && broken.step == 1 && broken.misses == 1)
                check(block.drainForRemoval().all { it.isEmpty })
                breakWheel.close()
                fixtures.remove(breakWheel)
                check(breakWheel.count(rough.item) == 0 && block.bench.isEmpty())
                level.removeBlock(benchPos, false)
                TemperAndTang.logger.info("WORKSHOP_INTERRUPTION_PASSED: one scored gem on break before close")
                wheel.close()
                fixtures.remove(wheel)
                wheel.close()
                check(wheel.count(rough.item) == 1)
                val returned = wheel.player.inventory.storageItems().single { it.item == rough.item }
                val interrupted = checkNotNull(Lapidary.read(returned))
                check(interrupted.step == 1 && interrupted.misses == 1) { "Lost interrupted pass: $interrupted" }
            }
            // A bystander cannot pump. Repeated client packets cannot stack forced draft.
            val elapsed = level.gameTime-start
            if (elapsed == 1L) hearth.logic.onCustomAction(hearth.context, shaper.player, "pump", CompoundTag())
            if (elapsed == 4L) check((hearth.logic as T.Hearth).elapsed == 4)
            if (elapsed in 4L..14L) hearth.press("pump")
            if (elapsed in 5L..16L) check(hearth.state.data().booleanOrFalse("boosted"))
            if (elapsed == 18L) check(!hearth.state.data().booleanOrFalse("boosted") &&
                hearth.state.data().booleanOrFalse("recovering"))
            if (elapsed == 18L) check((hearth.logic as T.Hearth).elapsed == 30) { "Expected one 12-tick bellows boost" }
            when(phase) {
                0->if(!hearth.state.getOutput("result").isEmpty) {
                    hearth.rejectGuest(shaper, "heat")
                    run {
                        val smith = hearth.player
                        smith.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY)
                        check(hearth.take().isEmpty && !hearth.logic.mayTake(hearth.context,smith,T.STOCK))
                        smith.setItemSlot(EquipmentSlot.OFFHAND, ItemStack(TemperContent.item("smithing_tongs")))
                    }
                    val hot=hearth.take();check(hot.count==8 && ThermalState.hot(hot,level) && hearth.take().isEmpty)
                    plan.ghosts.forEachIndexed {i,it->shaper.put(T.grid(i),it)};shaper.put(T.HAMMER,ItemStack(hammer));shaper.press("strike");check(shaper.state.getControl("progress")==0f)
                    prepare(shaper)
                    check(shaper.state.data().stringOrEmpty("status") == "preview")
                    shaper.press("strike")
                    check(shaper.state.getControl("progress") == 0f && shaper.state.getControl("window") == 0f)
                    shaper.press("select_pattern", data=CompoundTag().also { it.putString("pattern", plan.id.toString()) })
                    phase=1
                }
                1->if(shaper.aim()) {
                    shaper.rejectGuest(hearth, "strike")
                    shaper.press("strike")
                    val target = shaper.state.getControl("target")
                    shaper.press("list_patterns")
                    check(shaper.patternList?.booleanOrFalse("read_only") == true)
                    check(shaper.state.getControl("progress") == 1f && shaper.state.getControl("target") == target) {
                        "Browsing patterns interrupted hammer timing"
                    }
                    phase=11
                }
                11->if(shaper.state.getControl("misses")>=1f) {check(shaper.state.getControl("progress")==1f);phase=2}
                2->if(shaper.aim()) {
                    val before=shaper.state.getControl("progress");shaper.press("strike",false);shaper.press("strike")
                    check(shaper.state.getControl("progress")==before+1) {"Shaping spam bypass"}
                    if(!shaper.state.getOutput("result").isEmpty) {
                        val xp=SmithingProgress.get(source.server).xp(shaper.player.uuid)
                        shaper.rejectGuest(hearth, "strike")
                        shaper.player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY)
                    check(shaper.take().isEmpty) { "Hot workpiece picked up without tongs" }
                    shaper.player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack(TemperContent.item("wooden_tongs")))
                    shaped=shaper.take();check(ThermalState.blank(shaped) && shaper.take().isEmpty)
                        check(SmithingProgress.get(source.server).xp(shaper.player.uuid)==xp && xp>0)
                        val contents=decodeStack(level.registryAccess(),ThermalState.data(shaped).compoundOrEmpty("weapon"))
                        grade=Craftsmanship.grade(contents);accuracy=Craftsmanship.data(contents).intOrZero("accuracy")
                        check(grade!=null && accuracy<1000 && grade!=CraftGrade.MASTERWORK)
                        contents.damageValue=3;contents.set(DataComponents.CUSTOM_NAME,Component.literal("Craft persistence"))
                        contents.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING),2)
                        shaped=ThermalState.unquenched(contents,level)
                        trough.put(T.STOCK,decodeStack(level.registryAccess(),shaped.encodeStack(level.registryAccess()) as CompoundTag));trough.press("quench");check(trough.take().isEmpty)
                        check(level.setBlockAndUpdate(barrelPos, barrelBlock.defaultBlockState()))
                        // Repeat with a real block and storage after testing the missing-trough path.
                        reopenTrough()
                        trough.put(T.STOCK, shaped)
                        check("water" in trough.type.schema().slotGroups())
                        check(ItemStack.matches(pourIntoBarrel(filledPail), PailWear.emptyAfterUse(filledPail)))
                        check(BarrelWater.charges(level,barrelPos)==1)
                        trough.player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY)
                        trough.press("quench")
                        check(BarrelWater.charges(level,barrelPos)==1 && !trough.state.getItem(T.STOCK).isEmpty)
                        trough.player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack(TemperContent.item("wooden_tongs")))
                        trough.rejectGuest(shaper, "quench")
                        check(BarrelWater.charges(level,barrelPos)==1)
                        trough.press("quench")
                        check(BarrelWater.charges(level,barrelPos)==0)
                        phase=3
                    }
                }
                3->if(!trough.state.getOutput("result").isEmpty) {
                    trough.rejectGuest(shaper, "quench")
                    val result=trough.take();check(result.item==TemperContent.item("bronze_pickaxe") && Craftsmanship.grade(result)==grade && result.damageValue==3 && result.isEnchanted && result.hoverName.string=="Craft persistence")
                    check(!ThermalState.pending(result) && trough.take().isEmpty && shaper.sparks==plan.required())
                    val ore = Blocks.IRON_ORE.defaultBlockState()
                    check(!ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(ore))
                    check(result.isCorrectToolForDrops(ore))
                    check(Block.getDrops(ore, level, waterPos, null, trough.player, result).any { it.`is`(Items.RAW_IRON) })
                    TemperAndTang.logger.info("WOODEN_PAIL_PROGRESSION_PASSED: crafted without iron, filled at a source, supplied one bronze pickaxe quench, and harvested raw iron")
                    check(ItemStack.matches(pourIntoBarrel(filledPail), PailWear.emptyAfterUse(filledPail)))
                    check(BarrelWater.charges(level,barrelPos)==1)
                    check(pourIntoBarrel(ItemStack(Items.WATER_BUCKET)).`is`(Items.BUCKET))
                    check(BarrelWater.charges(level,barrelPos)==2)
                    check(pourIntoBarrel(ItemStack(Items.WATER_BUCKET)).`is`(Items.WATER_BUCKET))
                    check(ItemStack.matches(pourIntoBarrel(filledPail),filledPail))
                    check(BarrelWater.charges(level,barrelPos)==2)
                    trough.put(T.STOCK,ThermalState.unquenched(result,level))
                    trough.press("quench")
                    check(BarrelWater.charges(level,barrelPos)==1)
                    reopenTrough()
                    trough.press("quench")
                    check(BarrelWater.charges(level,barrelPos)==1)
                    phase=30
                }
                30 -> if (trough.state.getControl("progress") >= 50f) {
                    val progress = trough.state.getControl("progress")
                    reopenTrough()
                    check(progress < 100f && trough.state.getControl("progress") == progress)
                    check(trough.state.data().intOrZero("quench_ticks") == TemperAndTang.config.quenchingTicks.get())
                    check(trough.take().isEmpty && BarrelWater.charges(level, barrelPos) == 1)
                    if(TemperAndTang.config.quenchingTicks.get()==40) {
                        check(trough.state.data().intOrZero("lift_phase")==2)
                        val barrel=level.getBlockEntity(barrelPos) as WorkshopSupply
                        trough.logic.onCustomAction(trough.context,shaper.player,"lift",CompoundTag())
                        check(barrel.quenchSpan>0)
                        repeat(3) { trough.press("lift") }
                        check(barrel.quenchUntil==level.gameTime+5L && barrel.quenchSpan<0)
                        reopenTrough()
                        check(trough.state.data().intOrZero("lift_phase")==0 && trough.take().isEmpty)
                        TemperAndTang.logger.info("LIFT_WINDOW_PASSED")
                    }
                    phase=31
                }
                31->if(!trough.state.getOutput("result").isEmpty) {
                    reopenTrough()
                    check(trough.state.getControl("progress") == 100f && BarrelWater.charges(level, barrelPos) == 1)
                    val result = trough.take()
                    check(result.item==TemperContent.item("bronze_pickaxe"))
                    trough.put(T.STOCK,ThermalState.unquenched(result,level))
                    trough.press("quench")
                    check(BarrelWater.charges(level,barrelPos)==0)
                    trough.close()
                    fixtures.remove(trough)
                    val barrel = level.getBlockEntity(barrelPos) as WorkshopSupply
                    closedUntil = barrel.quenchUntil
                    check(closedUntil > level.gameTime && !barrel.quenchOpen)
                    check(!BarrelWater.finishDue(barrel))
                    phase=32
                }
                32 -> if (level.gameTime > closedUntil + 1L) {
                    val barrel = level.getBlockEntity(barrelPos) as WorkshopSupply
                    check(barrel.quenchUntil == -1L) { "Closed trough did not finish at its deadline" }
                    val cold = checkNotNull(barrel.bench["stock"])
                    check(!ThermalState.pending(cold) && cold.item == TemperContent.item("bronze_pickaxe"))
                    trough = Fixture(source, "quenching_trough", barrelPos).also { fixtures.add(it) }
                    check(trough.state.getControl("progress") == 100f && BarrelWater.charges(level, barrelPos) == 0)
                    check(ItemStack.matches(trough.take(), cold) && trough.take().isEmpty)
                    val oldTrough = trough
                    oldTrough.put(SlotRef.of("water"), ItemStack(Items.WATER_BUCKET))
                    check(level.removeBlock(barrelPos, false))
                    check(level.setBlockAndUpdate(barrelPos, barrelBlock.defaultBlockState()))
                    trough = Fixture(source, "quenching_trough", barrelPos).also { fixtures.add(it) }
                    val replacement = level.getBlockEntity(barrelPos) as WorkshopSupply
                    oldTrough.tick()
                    oldTrough.close()
                    fixtures.remove(oldTrough)
                    check(BarrelWater.charges(level, barrelPos) == 0 && replacement.quenchOpen)
                    check(oldTrough.count(Items.WATER_BUCKET) == 1 && oldTrough.count(Items.BUCKET) == 0)
                    check(pourIntoBarrel(ItemStack(Items.WATER_BUCKET)).`is`(Items.BUCKET))
                    check(BarrelWater.charges(level, barrelPos) == 2)
                    TemperAndTang.logger.info("TROUGH_REPLACEMENT_PASSED: queued water returned and replacement still usable")
                    TemperAndTang.logger.info("WATER_BARREL_FILL_PASSED: direct filling, pail quench, two quenches per bucket, bucket returned and overflow refused")
                    val armor=Craftsmanship.apply(ItemStack(Items.IRON_CHESTPLATE),CraftRoll(CraftGrade.FINE,0.8,0.5,0.5,1),"Original","fixture")
                    armor.set(DataComponents.CUSTOM_NAME,Component.literal("Reforged armor"))
                    reforge.put(T.GEAR,ThermalState.heated(armor,level));reforge.put(T.HAMMER,ItemStack(hammer));reforge.press("strike");check(reforge.state.getControl("progress")==0f)
                    reforge.put(T.FLUX,ItemStack(TemperContent.item("smithing_flux"),2));phase=4
                }
                4->if(reforge.aim()) {
                    reforge.press("strike")
                    if(!reforge.state.getOutput("result").isEmpty) {
                        val output=ThermalState.quenched(reforge.take(),level)
                        check(output.item==Items.IRON_CHESTPLATE && output.hoverName.string=="Reforged armor" && Craftsmanship.grade(output)!=null)
                        check(reforge.state.getItem(T.FLUX).count==1 && reforge.state.getItem(T.HAMMER).damageValue==CraftRules.reforgeStrikes(TemperAndTang.config.shapingStrikes.get(), true))
                        check(SmithingProgress.get(source.server).xp(reforge.player.uuid)==5L)
                        val specialized=plans.firstOrNull {GearSupport.blueprint(it.recipe.workshopResult(level.registryAccess()))}?:plan
                        blueprint.press("select_pattern", data=CompoundTag().also { it.putString("pattern", specialized.id.toString()) })
                        check(blueprint.state.data().stringOrEmpty("pattern_id")==specialized.id.toString())
                        blueprint.put(T.BLUEPRINT,ItemStack(TemperContent.item("blank_blueprint")));blueprint.press("scribe")
                        if(TemperAndTang.config.blueprintMastery.get()>0)check(Blueprints.blank(blueprint.state.getItem(T.BLUEPRINT)))
                        SmithingProgress.get(source.server).award(blueprint.player.uuid,1000)
                        blueprint.press("scribe");check(Blueprints.pattern(blueprint.state.getItem(T.BLUEPRINT))==specialized.id.toString())
                        val written = blueprint.state.getItem(T.BLUEPRINT)
                        val outputName = specialized.recipe.workshopResult(source.level.registryAccess()).hoverName
                        val matching = Blueprints.make(specialized.id.toString(), outputName)
                        val different = Blueprints.make("temperandtang:other_pattern", outputName)
                        check(written.maxStackSize == 64 && ItemStack.isSameItemSameComponents(written, matching))
                        check(!ItemStack.isSameItemSameComponents(written, different))
                        blueprint.close();check(blueprint.count(TemperContent.item("smithing_blueprint"))==1)
                        phase=5
                        TemperAndTang.logger.info("TEMPER_CRAFT_THERMAL_PASSED: batch heat/fuel, random targets, missed-beat penalties, anti-spam, committed grade, quench preservation, paid armor reforging, mastery and reusable blueprints")
                    }
                }
            }
            phase==5
        }
        source.sendSuccess({Component.literal("Running isolated craftsmanship thermal scenarios...")},false)
    }
    fun startMetallurgy(source:CommandSourceStack) {
        val key=source.server to "metallurgy";check(key !in jobs)
        val level=source.level
        val fixtures=mutableListOf<Fixture>()
        fun make(alloy: Boolean = true) = Fixture(source, if (alloy) "alloy_forge" else "charcoal_hearth").also { fixtures.add(it) }
        val bronze=TemperContent.item("bronze_ingot");val tin=TemperContent.item("tin_ingot");val steel=TemperContent.item("steel_ingot")
        val bridgeId=ResourceLocation.fromNamespaceAndPath("magistuarmory","furnace/steel_ingot_blasting")
        val example=JsonParser.parseString("""{"type":"minecraft:blasting","ingredient":{"item":"minecraft:iron_ingot"},"result":{"id":"magistuarmory:steel_ingot"},"cookingtime":40,"experience":0.5}""")
        val original=example.deepCopy()
        val applied=WorkshopRecipes.apply(mapOf(bridgeId to example))
        check(example==original){"Integration mutated authored source data"}
        val config = TemperAndTang.config
        val exemptions = com.bareminimumstudios.temperandtang.smithing.SmithingExemptions.parse(config.smithingExemptions.get())
        if (config.recipeIntegration.get() && config.thermalEnabled.get() && config.epicKnights.get() &&
            "magistuarmory:steel_ingot" !in exemptions) {
            check(applied[bridgeId]!!.asJsonObject.get("type").asString == "temperandtang:alloying")
        } else check(applied[bridgeId] == original)
        val alternative=example.deepCopy().asJsonObject.also {it.add("ingredient",JsonParser.parseString("""[{"item":"minecraft:iron_ingot"},{"tag":"c:ingots/iron"}]"""))}
        check(WorkshopRecipes.apply(mapOf(bridgeId to alternative))[bridgeId]==alternative){"Alternative ingredient recipe was overwritten"}
        val custom=example.deepCopy().asJsonObject.also {it.addProperty("cookingtime",800)}
        check(WorkshopRecipes.apply(mapOf(bridgeId to custom))[bridgeId]==custom){"Custom steel recipe was overwritten"}
        check(bridgeId !in WorkshopRecipes.apply(emptyMap())){"Removed steel recipe was recreated"}
        var nativeSteelUses=0
        for(holder in level.serverRecipes().recipes) {
            if(holder.recipeId().namespace!="magistuarmory")continue
            val recipe=holder.value() as? CraftingRecipe?:continue
            val base=if(recipe is ShapingRecipe)recipe.base else recipe
            val shaped=base as? ShapedRecipe
            val width=shaped?.width?:3;val height=shaped?.height?:3
            var replaced=false
            val grid=recipe.workshopIngredients().map {ingredient ->
                when {
                    ingredient == null || ingredient.isEmpty->ItemStack.EMPTY
                    ingredient.test(ItemStack(steel))->{replaced=true;ItemStack(steel)}
                    ingredient.test(ItemStack(TemperContent.item("steel_nugget")))->{replaced=true;ItemStack(TemperContent.item("steel_nugget"))}
                    else->ingredient.variants().first().copy()
                }
            }.toMutableList()
            if(!replaced)continue
            while(grid.size<width*height)grid.add(ItemStack.EMPTY)
            val input=CraftingInput.of(width,height,grid)
            check(recipe.matches(input,level) && !recipe.assembleWorkshop(input,source.registryAccess()).isEmpty){"Native steel recipe rejects common workshop metal: ${holder.recipeId()}"}
            nativeSteelUses++
        }
        if(TemperAndTang.modLoaded("magistuarmory"))check(nativeSteelUses>0)
        TemperAndTang.logger.info("TEMPER_METALLURGY_COMPAT_PASSED: {} native recipes accept workshop steel/nuggets; removed/custom recipe identities respected",nativeSteelUses)
        val plans=level.serverRecipes().recipesOfType(AlloyRecipes.TYPE)
        check(plans.any {it.recipeId()==TemperAndTang.id("bronze_alloy")} && plans.any {it.recipeId()==TemperAndTang.id("steel_alloy")})
        for(holder in plans) {
            val r=holder.value();val ops=source.registryAccess().createSerializationContext(JsonOps.INSTANCE)
            val json=AlloyRecipes.SERIALIZER.codec().codec().encodeStart(ops,r).getOrThrow()
            val restored=AlloyRecipes.SERIALIZER.codec().codec().parse(ops,json).getOrThrow()
            check(ItemStack.isSameItemSameComponents(r.result,restored.result) && r.primaryCount==restored.primaryCount)
            val buffer=RegistryFriendlyByteBuf(Unpooled.buffer(),source.registryAccess())
            try {
                AlloyRecipes.SERIALIZER.streamCodec().encode(buffer,r)
                val decoded=AlloyRecipes.SERIALIZER.streamCodec().decode(buffer)
                check(decoded.additiveCount==r.additiveCount && decoded.cookingTime==r.cookingTime && ItemStack.isSameItemSameComponents(decoded.result,r.result))
            } finally {buffer.release()}
        }
        val pick=ItemStack(TemperContent.item("bronze_pickaxe"));val steelPick=ItemStack(TemperContent.item("steel_pickaxe"))
        check(pick.isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState()) && !pick.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()))
        check(steelPick.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()) && !steelPick.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()))
        for(name in WorkshopCatalog.items.keys) {
            val gear=ItemStack(TemperContent.item(name));check(GearSupport.supported(gear)) {"Unsupported catalog item $name"}
            val metal=name.substringBefore('_');check(gear.repairableWith(ItemStack(if(metal=="iron")Items.IRON_INGOT else TemperContent.item(metal+"_ingot")))) {"No common-tag repair for $name"}
        }
        check(HearthProcesses.alloy(ItemStack(Items.COPPER_INGOT,4),ItemStack(tin,2),level)==null)
        check(HearthProcesses.alloy(ItemStack(Items.COPPER_INGOT,9),ItemStack(tin,3),level)==null)
        check(HearthProcesses.alloy(ItemStack(Items.IRON_INGOT,2),ItemStack(Items.COAL),level)==null)
        check(HearthProcesses.refine(ItemStack(Items.RAW_IRON,9),level)==null)
        val outcomes=mutableListOf<Triple<Fixture,Item,Int>>()
        fun run(input:ItemStack,additive:ItemStack,result:Item,count:Int):Fixture {
            val f=make(!additive.isEmpty);f.put(T.STOCK,input);if(!additive.isEmpty)f.put(T.ADDITIVE,additive)
            f.put(T.FUEL,ItemStack(Items.CHARCOAL,8))
            f.press("heat");repeat(5){f.press("heat")};check(f.state.getItem(T.FUEL).count==7)
            outcomes.add(Triple(f,result,count));return f
        }
        run(ItemStack(Items.COPPER_INGOT,3),ItemStack(tin),bronze,4)
        val alloy=run(ItemStack(Items.COPPER_INGOT,6),ItemStack(tin,3),bronze,8)
        val steelBatch=run(ItemStack(Items.IRON_INGOT,8),ItemStack(Items.COAL,8),steel,8)
        check(steelBatch.state.getControl("fuel_cost")==2f)
        run(ItemStack(Items.RAW_IRON,2),ItemStack.EMPTY,Items.IRON_INGOT,2)
        run(ItemStack(Items.RAW_COPPER,2),ItemStack.EMPTY,Items.COPPER_INGOT,2)
        run(ItemStack(TemperContent.item("raw_tin"),2),ItemStack.EMPTY,tin,2)
        run(ItemStack(TemperContent.item("bronze_blend"),4),ItemStack.EMPTY,bronze,4)
        run(ThermalState.heated(ItemStack(Items.IRON_INGOT),level),ItemStack(Items.CHARCOAL),steel,1)
        val closed=make();closed.put(T.STOCK,ItemStack(Items.COPPER_INGOT,3));closed.put(T.ADDITIVE,ItemStack(tin));closed.put(T.FUEL,ItemStack(Items.COAL));closed.press("heat");closed.close()
        check(closed.count(Items.COPPER_INGOT) == 3 && closed.count(tin) == 1 && closed.take().isEmpty)
        check(closed.state.getItem(T.STOCK).isEmpty && closed.state.getItem(T.ADDITIVE).isEmpty)
        val changed=make();changed.put(T.STOCK,ItemStack(Items.COPPER_INGOT,3));changed.put(T.ADDITIVE,ItemStack(tin));changed.put(T.FUEL,ItemStack(Items.COAL));changed.press("heat");changed.put(T.ADDITIVE,ItemStack(Items.CHARCOAL))
        val missing=make();missing.put(T.STOCK,ItemStack(Items.COPPER_INGOT,3));missing.put(T.ADDITIVE,ItemStack(tin));missing.press("heat");check(missing.state.getControl("progress")==0f && missing.take().isEmpty)
        val collected=mutableSetOf<Fixture>();val start=level.gameTime
        jobs[key]=Job(source,fixtures) {
            check(level.gameTime-start<3000){"Metallurgy verification timed out"}
            for((f,item,count) in outcomes)if(f !in collected && !f.state.getOutput("result").isEmpty) {
                f.rejectGuest(missing, "heat")
                if (f === alloy) {
                    val spare = f.state.getItem(T.ADDITIVE).copy()
                    check(spare.count == 1 && spare.item == tin)
                    f.put(T.ADDITIVE, ItemStack.EMPTY)
                    check(f.state.getControl("progress") == 100f && f.state.getOutput("result").count == count)
                    f.put(T.ADDITIVE, spare)
                }
                val hot=f.take();check(hot.item==item && hot.count==count && ThermalState.hot(hot,level));check(f.take().isEmpty)
                val saved=decodeStack(source.registryAccess(),hot.encodeStack(source.registryAccess()) as CompoundTag)
                check(ItemStack.isSameItemSameComponents(saved,hot) && saved.count==count)
                if(f===alloy)check(f.state.getItem(T.ADDITIVE).count==1 && f.state.getItem(T.ADDITIVE).item==tin)
                if(f===steelBatch)check(f.state.getItem(T.ADDITIVE).isEmpty && f.state.getItem(T.FUEL).count==6)
                collected.add(f)
            }
            check(changed.state.getItem(T.STOCK).item==Items.COPPER_INGOT && changed.state.getItem(T.STOCK).count==3 && changed.take().isEmpty)
            check(missing.state.getItem(T.STOCK).count==3 && missing.state.getItem(T.ADDITIVE).count==1 && missing.take().isEmpty)
            if(collected.size==outcomes.size) {
                TemperAndTang.logger.info("TEMPER_METALLURGY_PASSED: codecs, native refinement, conserved bronze/steel batches, leftovers, hot input, fuel, cancellation, duplicate refusal, mutation safety, repair tags and mining tiers")
                true
            } else false
        }
        source.sendSuccess({Component.literal("Running isolated refining and alloying scenarios...")},false)
    }

}

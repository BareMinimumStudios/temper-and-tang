package com.bareminimumstudios.temperandtang.station

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.content.WorkshopBlock
import com.bareminimumstudios.temperandtang.content.bindWorkshopItems
import com.bareminimumstudios.temperandtang.platform.*
import com.pockyl.diegesis.api.Diegesis
import com.pockyl.diegesis.api.state.*
import com.pockyl.diegesis.api.station.*
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.CrossbowItem
import com.bareminimumstudios.temperandtang.content.storePractice
import com.bareminimumstudios.temperandtang.platform.workshopMessage
import net.minecraft.network.chat.Component
import com.bareminimumstudios.temperandtang.smithing.BowCraft
import com.bareminimumstudios.temperandtang.smithing.ForgeRandom
import com.bareminimumstudios.temperandtang.smithing.BowPattern
import com.bareminimumstudios.temperandtang.smithing.BowFitting
import com.bareminimumstudios.temperandtang.smithing.DiamondCut
import com.bareminimumstudios.temperandtang.smithing.BowyerProgress
import com.bareminimumstudios.temperandtang.content.workshopPoints
import com.bareminimumstudios.temperandtang.smithing.BowyerProgress.Work as Job
import com.bareminimumstudios.temperandtang.smithing.HotMetalHandling

object BowyerStation {
    private fun common(path: String) = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path))
    private val wood = common("rods/wooden")
    private val thread = common("strings")
    private val feather = common("feathers")
    private val iron = common("ingots/iron")
    private val flint = common("flints")
    private val bronze = common("ingots/bronze")
    private val steel = common("ingots/steel")
    private val copper = common("ingots/copper")
    private val netherite = common("ingots/netherite")
    private fun upgradeMaterial(stack: ItemStack): BowFitting? = when {
        stack.`is`(copper) || stack.`is`(Items.COPPER_INGOT) -> BowFitting.COPPER
        stack.`is`(iron) || stack.`is`(Items.IRON_INGOT) -> BowFitting.IRON
        stack.`is`(netherite) || stack.`is`(Items.NETHERITE_INGOT) -> BowFitting.NETHERITE
        DiamondCut.fromStone(stack) != null -> BowFitting.DIAMOND
        fitting(stack) == TemperContent.item("steel_ingot") -> BowFitting.STEEL
        fitting(stack) == TemperContent.item("bronze_ingot") -> BowFitting.BRONZE
        else -> null
    }
    private fun fitting(stack: ItemStack) = when {
        stack.`is`(leather) -> Items.LEATHER
        stack.`is`(bronze) || stack.`is`(TemperContent.item("bronze_ingot")) -> TemperContent.item("bronze_ingot")
        stack.`is`(steel) || stack.`is`(TemperContent.item("steel_ingot")) -> TemperContent.item("steel_ingot")
        else -> null
    }
    val names = listOf("shaft", "binding", "point", "catch")
    val inputs = names.map { SlotRef.of(it) }
    private val finished = SlotRef.of("finished")
    private val leather = common("leathers")
    fun enabled() = TemperAndTang.config.enabled.get() && TemperAndTang.config.bowyerEnabled.get()
    private fun arrows() = TemperAndTang.config.bowyerArrows.get()
    private val wax = com.bareminimumstudios.temperandtang.platform.ResourceLocation.fromNamespaceAndPath("rootandremedy", "beeswax")
    private fun beeswax(stack: ItemStack) = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.item) == wax
    fun accepts(i: Int, stack: ItemStack) = when (i) {
        0 -> stack.`is`(wood) || BowCraft.canRefine(stack) || BowCraft.serviceable(stack)
        1 -> stack.`is`(thread) || (arrows() && stack.`is`(feather))
        2 -> beeswax(stack) || upgradeMaterial(stack) != null || fitting(stack) != null || stack.`is`(iron) || (arrows() && stack.`is`(flint))
        3 -> stack.`is`(Items.TRIPWIRE_HOOK)
        else -> false
    }

    // Count accepted tag alternatives under the representative icon in the handbook.
    fun guideItem(stack: ItemStack) = when {
        beeswax(stack) -> stack.item
        BowCraft.canRefine(stack) -> if (stack.item is CrossbowItem) Items.CROSSBOW else Items.BOW
        upgradeMaterial(stack) != null -> upgradeMaterial(stack)?.material
        stack.`is`(wood) -> Items.STICK
        stack.`is`(thread) -> Items.STRING
        stack.`is`(iron) -> Items.IRON_INGOT
        fitting(stack) != null -> fitting(stack)
        stack.`is`(Items.TRIPWIRE_HOOK) -> Items.TRIPWIRE_HOOK
        arrows() && stack.`is`(feather) -> Items.FEATHER
        arrows() && stack.`is`(flint) -> Items.FLINT
        else -> null
    }

    enum class Care { NONE, RESTRING, REWORK, RECUT }

    data class Plan(val job: Job, val costs: List<Int>, val frame: BowPattern? = null,
                    val upgrade: BowFitting? = null, val grade: Int = 0,
                    val care: Care = Care.NONE, val prior: Int = 0) {
        val need get() = when (care) {
            Care.RESTRING -> 60
            Care.REWORK -> (prior+1..100).first { upgrade!!.bonus(it) > upgrade.bonus(prior) }
            else -> target?.skill ?: 0
        }
        val target get() = upgrade ?: frame?.builtIn
        val level get() = upgrade?.level ?: frame?.level ?: 1
    }
    fun plan(stacks: List<ItemStack>): Plan? {
        val (shaft, binding, point, hook) = stacks
        if (shaft.isEmpty || binding.isEmpty) return null
        if (BowCraft.serviceable(shaft)) {
            if (!binding.`is`(thread) || !hook.isEmpty) return null
            val mark = requireNotNull(BowCraft.record(shaft))
            if (point.isEmpty || beeswax(point)) return if (shaft.isDamaged)
                Plan(Job.REFINE,listOf(1,1,if (point.isEmpty) 0 else 1,0),care=Care.RESTRING) else null
            val costs = listOf(1,1,1,0)
            if (point.`is`(leather)) {
                val step = BowCraft.weakest(mark) ?: return null
                return Plan(Job.REFINE,costs,upgrade=step,care=Care.REWORK,prior=BowCraft.fittedScore(mark,step))
            }
            val grade = DiamondCut.fromStone(point)?.grade ?: 0
            val previous = mark.intOrZero("cut_grade")
            if (mark.intOrZero("fittings")>=5 && previous in 1..4 && grade in (previous+1)..5)
                return Plan(Job.REFINE,costs,upgrade=BowFitting.DIAMOND,grade=grade,care=Care.RECUT,prior=previous)
            val step = BowCraft.next(shaft) ?: return null
            if (upgradeMaterial(point) != step) return null
            return Plan(Job.REFINE,costs,upgrade=step,grade=grade)
        }
        if (BowCraft.canRefine(shaft)) {
            return if (shaft.count == 1 && binding.`is`(thread) && point.`is`(leather) && hook.isEmpty)
                Plan(Job.REFINE, listOf(1,1,1,0)) else null
        }
        if (!shaft.`is`(wood)) return null
        if (binding.`is`(thread) && !point.isEmpty) {
            val material = fitting(point)
            for (frame in BowPattern.entries) {
                if (material != frame.material || shaft.count < frame.sticks || point.count < frame.fittings ||
                    binding.count < frame.thread || (if (frame.crossbow) !hook.`is`(Items.TRIPWIRE_HOOK) else !hook.isEmpty)) continue
                return Plan(if (frame.crossbow) Job.CROSSBOW else Job.BOW, frame.costs, frame)
            }
        }
        return when {
            arrows() && binding.`is`(feather) && point.`is`(flint) && hook.isEmpty -> {
                val n = minOf(16, shaft.count, binding.count, point.count)
                Plan(Job.ARROWS, listOf(n,n,n,0))
            }
            shaft.count < 3 || !binding.`is`(thread) -> null
            point.isEmpty && hook.isEmpty && binding.count >= 3 -> Plan(Job.BOW, listOf(3,3,0,0))
            point.`is`(iron) && hook.`is`(Items.TRIPWIRE_HOOK) && binding.count >= 2 ->
                Plan(Job.CROSSBOW, listOf(3,2,1,1))
            else -> null
        }
    }

    fun register() {
        val schema = StationSchema.builder()
        names.forEachIndexed { i, name ->
            schema.slots(name, 1,
                SlotRules.DEFAULT.kept().maxStack(64).accepts { accepts(i, it) })
        }
        Diegesis.station(TemperAndTang.id("bowyers_bench")).block { TemperContent.block("bowyers_bench") }
            .anchor(WorkshopBlock::anchor).hidesBlocks(WorkshopBlock::span)
            .schema(schema.slots("finished", 1, SlotRules.DEFAULT.kept().maxStack(64).accepts { false })
                .control("service", ControlSpec.range(0f,3f,0f).locked())
                .control("phase", ControlSpec.range(0f, Tiller.Stage.entries.lastIndex.toFloat(), 0f).locked())
                .control("side", ControlSpec.range(-1f, 1f, 0f).locked())
                .control("left", ControlSpec.range(0f, 5f, 0f).locked())
                .control("right", ControlSpec.range(0f, 5f, 0f).locked())
                .control("hint", ControlSpec.range(0f, Tiller.Hint.entries.lastIndex.toFloat(), 0f).locked())
                .control("stroke", ControlSpec.range(0f, 100f, 0f).locked())
                .control("path_ready", ControlSpec.range(0f, 1f, 0f).locked())
                .control("pressure", ControlSpec.range(0f, 45f, 0f).locked())
                .control("grain", ControlSpec.range(-4f,4f,0f).locked())
                .control("fit_rank", ControlSpec.range(0f, 6f, 0f).locked())
                .control("steady", ControlSpec.range(0f, 6f, 0f).locked())
                .control("projected", ControlSpec.range(0f, 100f, 0f).locked())
                .control("quality", ControlSpec.range(0f, 100f, 0f).locked())
                .control("xp", ControlSpec.range(0f, BowyerProgress.MAX_XP.toFloat(), 0f).locked())
                .control("level", ControlSpec.range(0f, 10f, 0f).locked())
                .control("actions", ControlSpec.range(0f, 12f, 0f).locked())
                .control("resume", ControlSpec.range(0f, 20f, 0f).locked())
                .control("shavings", ControlSpec.range(0f, 12f, 0f).locked())
                .output("result").build())
            .exclusive().openWhen { player, pos, state ->
                !player.isSpectator && enabled() && WorkshopBlock.ensureSpace(player.level(), pos, state, player)
            }.logic { context -> bindWorkshopItems(context); Logic() }.register()
    }

    // A pass lives only for the current session. Only actual inventory is persisted.
    // No duplicated stacks. The block entity owns the inputs and invalidates work on any slot change.
    internal fun checkpoint(owner:java.util.UUID, plan:Plan, b:Tiller) = CompoundTag().apply {
        putInt("version",1)
        putString("owner",owner.toString())
        putString("recipe",listOf(plan.job.name,plan.frame?.key,plan.upgrade?.name,plan.grade,plan.care.name,plan.prior,plan.costs).joinToString("/"))
        putInt("initial",b.initial)
        if(b.grain!=0)putInt("grain",b.grain)
        b.snapshot().forEachIndexed { i,v -> putInt("step$i",v) }
    }

    internal fun resume(tag:CompoundTag, owner:java.util.UUID, plan:Plan, crossbow:Boolean):Tiller? {
        if (tag.intOrZero("version")!=1 || tag.stringOrEmpty("owner")!=owner.toString()) return null
        val initial=tag.intOrZero("initial")
        val grain=tag.intOrZero("grain")
        if(grain !in -4..4)return null
        val base=(if(crossbow) 3 else 2)+(if(plan.level>=5) 1 else 0)
        if (initial !in base..base+1 || (0..8).any { !tag.contains("step$it") }) return null
        val board=Tiller(plan.job==Job.ARROWS,1,initial,crossbow,plan.job==Job.REFINE,(plan.target?.ordinal ?: -1)+1,grain)
        if (plan.care!=Care.NONE) board.startService(plan.care==Care.RESTRING)
        if (!board.restore(List(9) { tag.intOrZero("step$it") }) || board.quality<plan.need) return null
        return board.takeIf { checkpoint(owner,plan,it)==tag }
    }

    fun arrowCount(sets:Int, quality:Int) = minOf(64, sets*4 + if (quality>=90) sets/4 else 0)

    private class Pass(val owner: Player, val plan: Plan, val board: Tiller)

    private class Logic : StationLogic {
        private var pass: Pass? = null
        private fun sync(s: StationContext) {
            val b = pass?.board
            fun set(key: String, value: Int?) {
                val v = (value ?: 0).toFloat()
                if (s.state().getControl(key) != v) s.state().setControl(key, v)
            }
            set("grain", b?.grain)
            set("fit_rank", b?.rank)
            set("steady", b?.steady)
            set("phase", b?.stage?.ordinal)
            set("side", b?.side)
            set("left", b?.left)
            set("right", b?.right)
            set("stroke", b?.stroke)
            set("path_ready", if (b?.pathReady == true) 1 else 0)
            set("pressure", b?.pressure)
            set("hint", b?.hint?.ordinal)
            set("projected", b?.projectedQuality)
            set("quality", b?.quality)
            set("actions", b?.actionCount)
            set("shavings", b?.cuts)
        }
        private fun reset(s: StationContext) {
            pass = null
            sync(s)
        }
        private fun experience(player: Player) = player.workshopPoints("bowyer")

        private fun showProgress(s: StationContext, xp: Int) {
            s.state().setControl("level", BowyerProgress.level(xp).toFloat())
            s.state().setControl("xp", xp.toFloat())
        }

        private fun award(s: StationContext, p: Pass) {
            if (p.plan.care != Care.NONE) return
            val xp = experience(p.owner)
            val gain = p.plan.upgrade?.let {
                BowyerProgress.fittingAward(it.level, p.board.quality, xp, p.owner.isCreative)
            } ?: BowyerProgress.award(p.plan.job,
                p.board.quality, xp, p.plan.costs.first(), p.owner.isCreative, p.plan.level)
            if (gain == 0) {
                if (!p.owner.isCreative && xp < 90) {
                    val hint = if (xp >= 60) "frames" else "bow"
                    p.owner.workshopMessage(Component.translatable("temperandtang.train.$hint"), true)
                }
                return
            }
            p.owner.storePractice("bowyer", (xp + gain).toString())
            showProgress(s, experience(p.owner))
        }

        private fun station(s:StationContext) = if (s.state().isBound("shaft"))
            s.level().getBlockEntity(s.pos()) as? com.bareminimumstudios.temperandtang.content.WorkshopSupply else null

        private fun saved(s:StationContext, player:Player): Tiller? {
            val tag = station(s)?.bowPause ?: return null
            val job = current(s) ?: return null
            return resume(tag,player.uuid,job,job.job==Job.CROSSBOW ||
                (job.job==Job.REFINE && s.state().getItem(inputs.first()).item is CrossbowItem))
        }

        override fun onOpen(s: StationContext, player: Player) {
            WorkshopRecovery.opened(s, player)
            if (!s.isClientSide) {
                reset(s)
                showProgress(s, experience(player))
                s.state().setControl("resume", saved(s,player)?.cuts?.toFloat() ?: 0f)
            }
        }
        override fun onClose(s: StationContext, player: Player) {
            if (!s.isClientSide) {
                val p = pass
                if (p != null && p.owner === player && p.board.cuts>0 && player.isAlive && current(s)==p.plan) {
                    station(s)?.bowPause = checkpoint(player.uuid,p.plan,p.board)
                }
                reset(s)
            }
            WorkshopRecovery.closed(s, player)
        }
        override fun mayPlace(s: StationContext, player: Player, slot: SlotRef, stack: ItemStack) =
            pass == null && HotMetalHandling.allowPickup(player, stack)

        override fun mayTake(s: StationContext, player: Player, slot: SlotRef) =
            pass == null && HotMetalHandling.allowPickup(player, s.state().getItem(slot))

        override fun onSlotChanged(s: StationContext, slot: SlotRef) {
            if (!s.isClientSide && s.state().getControl("resume")>0f) s.state().setControl("resume",0f)
            if (!s.isClientSide && (pass != null || s.state().getControl("hint") != 0f)) reset(s)
        }
        private fun current(s: StationContext): Plan? {
            if (!enabled() || !s.state().getItem(finished).isEmpty) return null
            return plan(inputs.map { s.state().getItem(it) })
        }
        override fun onCustomAction(s: StationContext, player: Player, action: String, data: CompoundTag) {
            if (!s.operatedBy(player)) return
            val active = pass
            if (active == null) {
                if (action != "work" || !player.inventoryMenu.carried.isEmpty) return
                val job = current(s) ?: return
                if (BowyerProgress.level(experience(player)) < job.level) return
                val checkpoint = saved(s, player)
                val resuming = s.state().getControl("resume")>0f
                s.state().setControl("resume",0f)
                if (checkpoint != null) {
                    pass = Pass(player, job, checkpoint)
                    sync(s)
                    return
                }
                if (resuming) return
                station(s)?.bowPause = null
                val side = if (player.random.nextBoolean()) 1 else -1
                val crossbow = job.job == Job.CROSSBOW ||
                    (job.job == Job.REFINE && s.state().getItem(inputs.first()).item is CrossbowItem)
                val steps = (if (crossbow) 3 else 2) + player.random.nextInt(2) +
                    if (job.level >= 5) 1 else 0
                val board = Tiller(job.job == Job.ARROWS, side, steps, crossbow, job.job == Job.REFINE, (job.target?.ordinal ?: -1)+1,
                    if(job.job==Job.ARROWS)0 else player.random.nextInt(9)-4)
                if (job.care != Care.NONE) board.startService(job.care == Care.RESTRING)
                pass = Pass(player, job, board)
                sync(s)
                return
            }
            if (active.owner !== player) return
            if (action == "cancel" || current(s) != active.plan) {
                station(s)?.bowPause = null
                return reset(s)
            }
            val b = active.board
            if (!data.contains("x") || !data.contains("y") || data.intOrZero("stage") != b.stage.ordinal ||
                data.intOrZero("step") != b.cuts) return
            val x = data.intOrZero("x").coerceIn(-100,100)
            val y = data.intOrZero("y").coerceIn(-70,70)
            val before = b.cuts
            when (action) {
                "grab" -> b.grab(x,y)
                "move" -> b.move(x,y)
                "release" -> b.release(x,y)
                else -> return
            }
            if (b.quality < active.plan.need) return retry(s)
            if (b.stage == Tiller.Stage.DONE) return finish(s, active)
            if (b.cuts>0 && (b.cuts!=before || b.hint!=Tiller.Hint.NONE))
                station(s)?.bowPause = checkpoint(player.uuid,active.plan,b)
            if (b.cuts > before) {
                val sound = when (b.stage) {
                    Tiller.Stage.TEST -> SoundEvents.WOOL_PLACE
                    Tiller.Stage.TRIGGER -> SoundEvents.IRON_TRAPDOOR_CLOSE
                    Tiller.Stage.STRING -> if (b.crossbow) SoundEvents.TRIPWIRE_ATTACH else SoundEvents.WOOD_HIT
                    else -> SoundEvents.WOOD_HIT
                }
                s.level().playSound(null, s.pos(), sound, SoundSource.BLOCKS, .35f, 1f + b.cuts*.055f)
            }
            sync(s)
        }
        override fun tick(s: StationContext) {
            if (s.isClientSide) return
            val p = pass ?: return
            if (!s.operatedBy(p.owner) || current(s) != p.plan)
                return reset(s)
            p.board.tick()
            sync(s)
        }
        private fun retry(s: StationContext) {
            station(s)?.bowPause = null
            reset(s)
            s.state().setControl("hint", Tiller.Hint.FIT.ordinal.toFloat())
        }
        private fun finish(s: StationContext, p: Pass) {
            val job = p.plan
            if (current(s) != job) return reset(s)
            val result = job.frame?.create() ?: when (job.job) {
                Job.BOW -> ItemStack(Items.BOW)
                Job.CROSSBOW -> ItemStack(Items.CROSSBOW)
                Job.REFINE -> s.state().getItem(inputs.first()).copy()
                Job.ARROWS -> ItemStack(Items.ARROW, arrowCount(job.costs.first(),p.board.quality))
            }
            if (job.job != Job.ARROWS) {
                val level = BowyerProgress.level(experience(p.owner))
                if (level < job.level) return reset(s)
                if (p.board.quality < job.need) return retry(s)
                if (job.job != Job.REFINE && job.frame == null) applyBowFinish(result, job.job == Job.CROSSBOW)
                when (job.care) {
                    Care.RESTRING -> if (!BowCraft.restring(result,p.board.quality,p.board.tension,job.costs[2] == 1)) return retry(s)
                    Care.REWORK -> if (!BowCraft.improve(result,requireNotNull(job.upgrade),p.board.quality)) return retry(s)
                    Care.RECUT -> if (!BowCraft.resetDiamond(result,job.grade)) return retry(s)
                    Care.NONE -> if (job.upgrade != null) {
                        BowCraft.upgrade(result, job.upgrade, job.grade, p.board.quality)
                    } else {
                        val roll = if (job.job == Job.REFINE) null else ForgeRandom.nextDouble()
                        BowCraft.finish(result, p.board, level, p.owner.scoreboardName, job.frame, roll)
                    }
                }
            }
            reset(s)
            inputs.forEachIndexed { i, slot ->
                val count = job.costs[i]
                if (count > 0) s.state().setItem(slot, s.state().getItem(slot).copy().also { it.shrink(count) })
            }
            s.state().setControl("service",job.care.ordinal.toFloat())
            s.state().setItem(finished, result)
            award(s, p)
            updateOutputs(s)
            s.level().playSound(null, s.pos(), SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, .5f, 1.1f)
        }
        override fun updateOutputs(s: StationContext) {
            s.state().setOutput("result", s.state().getItem(finished).copy())
        }
        override fun takeOutput(s: StationContext, player: Player, output: String): ItemStack {
            if (output != "result" || !s.operatedBy(player)) return ItemStack.EMPTY
            val result = s.state().getItem(finished).copy()
            s.state().setControl("service",0f)
            s.state().setItem(finished, ItemStack.EMPTY)
            updateOutputs(s)
            return result
        }
    }
}

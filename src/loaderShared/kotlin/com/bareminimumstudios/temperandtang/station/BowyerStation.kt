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
import com.bareminimumstudios.temperandtang.content.jewelryTags
import com.bareminimumstudios.temperandtang.smithing.BowCraft
import com.bareminimumstudios.temperandtang.smithing.BowyerProgress
import com.bareminimumstudios.temperandtang.smithing.BowyerProgress.Work as Job
import com.bareminimumstudios.temperandtang.smithing.HotMetalHandling

object BowyerStation {
    private fun common(path: String) = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path))
    private val wood = common("rods/wooden")
    private val thread = common("strings")
    private val feather = common("feathers")
    private val iron = common("ingots/iron")
    private val flint = common("flints")
    val names = listOf("shaft", "binding", "point", "catch")
    val inputs = names.map { SlotRef.of(it) }
    private val finished = SlotRef.of("finished")
    private val leather = common("leathers")
    fun enabled() = TemperAndTang.config.enabled.get() && TemperAndTang.config.bowyerEnabled.get()
    private fun arrows() = TemperAndTang.config.bowyerArrows.get()
    fun accepts(i: Int, stack: ItemStack) = when (i) {
        0 -> stack.`is`(wood) || BowCraft.canRefine(stack)
        1 -> stack.`is`(thread) || (arrows() && stack.`is`(feather))
        2 -> stack.`is`(leather) || stack.`is`(iron) || (arrows() && stack.`is`(flint))
        3 -> stack.`is`(Items.TRIPWIRE_HOOK)
        else -> false
    }

    // Count accepted tag alternatives under the representative icon in the handbook.
    fun guideItem(stack: ItemStack) = when {
        BowCraft.canRefine(stack) -> if (stack.item is CrossbowItem) Items.CROSSBOW else Items.BOW
        stack.`is`(wood) -> Items.STICK
        stack.`is`(thread) -> Items.STRING
        stack.`is`(iron) -> Items.IRON_INGOT
        stack.`is`(leather) -> Items.LEATHER
        stack.`is`(Items.TRIPWIRE_HOOK) -> Items.TRIPWIRE_HOOK
        arrows() && stack.`is`(feather) -> Items.FEATHER
        arrows() && stack.`is`(flint) -> Items.FLINT
        else -> null
    }

    data class Plan(val job: Job, val costs: List<Int>)
    fun plan(stacks: List<ItemStack>): Plan? {
        val (shaft, binding, point, hook) = stacks
        if (shaft.isEmpty || binding.isEmpty) return null
        if (BowCraft.canRefine(shaft)) {
            return if (shaft.count == 1 && binding.`is`(thread) && point.`is`(leather) && hook.isEmpty)
                Plan(Job.REFINE, listOf(1,1,1,0)) else null
        }
        if (!shaft.`is`(wood)) return null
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
                .control("phase", ControlSpec.range(0f, Tiller.Stage.entries.lastIndex.toFloat(), 0f).locked())
                .control("side", ControlSpec.range(-1f, 1f, 0f).locked())
                .control("left", ControlSpec.range(0f, 5f, 0f).locked())
                .control("right", ControlSpec.range(0f, 5f, 0f).locked())
                .control("hint", ControlSpec.range(0f, 9f, 0f).locked())
                .control("stroke", ControlSpec.range(0f, 100f, 0f).locked())
                .control("path_ready", ControlSpec.range(0f, 1f, 0f).locked())
                .control("pressure", ControlSpec.range(0f, 45f, 0f).locked())
                .control("quality", ControlSpec.range(0f, 100f, 0f).locked())
                .control("xp", ControlSpec.range(0f, BowyerProgress.MAX_XP.toFloat(), 0f).locked())
                .control("level", ControlSpec.range(0f, 10f, 0f).locked())
                .control("shavings", ControlSpec.range(0f, 12f, 0f).locked())
                .output("result").build())
            .exclusive().openWhen { player, pos, state ->
                !player.isSpectator && enabled() && WorkshopBlock.ensureSpace(player.level(), pos, state, player)
            }.logic { context -> bindWorkshopItems(context); Logic() }.register()
    }

    // A pass lives only for the current session. Only actual inventory is persisted.
    private class Pass(val owner: Player, val plan: Plan, val board: Tiller)

    private class Logic : StationLogic {
        private var pass: Pass? = null
        private fun sync(s: StationContext) {
            val b = pass?.board
            fun set(key: String, value: Int?) {
                val v = (value ?: 0).toFloat()
                if (s.state().getControl(key) != v) s.state().setControl(key, v)
            }
            set("phase", b?.stage?.ordinal)
            set("side", b?.side)
            set("left", b?.left)
            set("right", b?.right)
            set("stroke", b?.stroke)
            set("path_ready", if (b?.pathReady == true) 1 else 0)
            set("pressure", b?.pressure)
            set("hint", b?.hint?.ordinal)
            set("quality", b?.quality)
            set("shavings", b?.cuts)
        }
        private fun reset(s: StationContext) {
            pass = null
            sync(s)
        }
        private val prefix = "temperandtang.bowyer."
        private fun experience(player: Player) = player.jewelryTags().firstOrNull { it.startsWith(prefix) }
            ?.removePrefix(prefix)?.toIntOrNull()?.coerceIn(0, BowyerProgress.MAX_XP) ?: 0

        private fun showProgress(s: StationContext, xp: Int) {
            s.state().setControl("level", BowyerProgress.level(xp).toFloat())
            s.state().setControl("xp", xp.toFloat())
        }

        private fun award(s: StationContext, p: Pass) {
            val xp = experience(p.owner)
            val gain = BowyerProgress.award(p.plan.job,
                p.board.quality, xp, p.plan.costs.first(), p.owner.isCreative)
            if (gain == 0) return
            p.owner.jewelryTags().firstOrNull { it.startsWith(prefix) }?.let { p.owner.removeTag(it) }
            p.owner.addTag(prefix + (xp + gain))
            showProgress(s, experience(p.owner))
        }

        override fun onOpen(s: StationContext, player: Player) {
            WorkshopRecovery.opened(s, player)
            if (!s.isClientSide) {
                reset(s)
                showProgress(s, experience(player))
            }
        }
        override fun onClose(s: StationContext, player: Player) {
            if (!s.isClientSide) reset(s)
            WorkshopRecovery.closed(s, player)
        }
        override fun mayPlace(s: StationContext, player: Player, slot: SlotRef, stack: ItemStack) =
            pass == null && HotMetalHandling.allowPickup(player, stack)

        override fun mayTake(s: StationContext, player: Player, slot: SlotRef) =
            pass == null && HotMetalHandling.allowPickup(player, s.state().getItem(slot))

        override fun onSlotChanged(s: StationContext, slot: SlotRef) {
            if (!s.isClientSide && pass != null) reset(s)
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
                val side = if (player.random.nextBoolean()) 1 else -1
                val crossbow = job.job == Job.CROSSBOW ||
                    (job.job == Job.REFINE && s.state().getItem(inputs.first()).item is CrossbowItem)
                val steps = (if (crossbow) 3 else 2) + player.random.nextInt(2)
                pass = Pass(player, job, Tiller(job.job == Job.ARROWS, side, steps, crossbow, job.job == Job.REFINE))
                sync(s)
                return
            }
            if (active.owner !== player) return
            if (action == "cancel" || current(s) != active.plan) return reset(s)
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
            if (b.stage == Tiller.Stage.DONE) return finish(s, active)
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
        private fun finish(s: StationContext, p: Pass) {
            val job = p.plan
            if (current(s) != job) return reset(s)
            val result = when (job.job) {
                Job.BOW -> ItemStack(Items.BOW)
                Job.CROSSBOW -> ItemStack(Items.CROSSBOW)
                Job.REFINE -> s.state().getItem(inputs.first()).copy()
                Job.ARROWS -> ItemStack(Items.ARROW, job.costs.first() * 4)
            }
            if (job.job != Job.ARROWS) {
                val level = BowyerProgress.level(experience(p.owner))
                if (job.job != Job.REFINE) applyBowFinish(result, job.job == Job.CROSSBOW)
                BowCraft.finish(result, p.board, level, p.owner.scoreboardName)
            }
            reset(s)
            inputs.forEachIndexed { i, slot ->
                val count = job.costs[i]
                if (count > 0) s.state().setItem(slot, s.state().getItem(slot).copy().also { it.shrink(count) })
            }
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
            s.state().setItem(finished, ItemStack.EMPTY)
            updateOutputs(s)
            return result
        }
    }
}

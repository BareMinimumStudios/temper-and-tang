package com.bareminimumstudios.temperandtang.station

import com.bareminimumstudios.temperandtang.WorkshopMilestone
import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.content.WorkshopBlock
import com.bareminimumstudios.temperandtang.content.WorkshopSupply
import com.bareminimumstudios.temperandtang.content.bindWorkshopItems
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.content.workshopPoints
import com.bareminimumstudios.temperandtang.content.jewelryTraining
import com.bareminimumstudios.temperandtang.content.storePractice
import com.bareminimumstudios.temperandtang.smithing.JewelryTraining
import com.pockyl.diegesis.api.Diegesis
import com.pockyl.diegesis.api.state.*
import com.pockyl.diegesis.api.station.*
import net.minecraft.nbt.CompoundTag
import com.bareminimumstudios.temperandtang.content.DopRules
import com.bareminimumstudios.temperandtang.platform.intOrZero
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import com.bareminimumstudios.temperandtang.platform.workshopMessage
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

object JewelerStation {
    val stone = SlotRef.of("stone")
    val ingot = SlotRef.of("metal")
    private val finished = SlotRef.of("finished")
    fun register() {
        Diegesis.station(TemperAndTang.id("lapidary_bench")).block { TemperContent.block("lapidary_bench") }
            .anchor(WorkshopBlock::anchor)
            .hidesBlocks(WorkshopBlock::span)
            .schema(StationSchema.builder()
                .slots("stone", 1, SlotRules.DEFAULT.kept().maxStack(1).accepts { Lapidary.raw(it) != null || Lapidary.read(it) != null })
                .slots("metal", 1, SlotRules.DEFAULT.kept().maxStack(1).accepts { Lapidary.metal(it) != null })
                .slots("finished", 1, SlotRules.DEFAULT.kept().maxStack(1).accepts { false })
                .control("cutting", ControlSpec.range(1f,10f,1f).locked())
                .control("setting", ControlSpec.range(1f,10f,1f).locked())
                .control("setting_xp", ControlSpec.range(0f,90f,0f).locked())
                .control("ring_xp", ControlSpec.range(0f,10f,0f).locked())
                .control("style", ControlSpec.range(0f,2f,0f).locked())
                .control("kind", ControlSpec.range(0f,1f,0f).locked())
                .control("lead",ControlSpec.range(0f,12f,0f).locked())
                .control("pass",ControlSpec.range(0f,52f,0f).locked())
                .control("steady",ControlSpec.range(0f,52f,0f).locked())
                .control("depth_error",ControlSpec.range(-50f,50f,0f).locked())
                .control("score",ControlSpec.range(-1f,100f,-1f).locked())
                .output("result").build())
            .exclusive().openWhen { player, pos, state -> !player.isSpectator && TemperAndTang.config.enabled.get() && WorkshopBlock.ensureSpace(player.level(), pos, state, player) }
            .logic { context -> bindWorkshopItems(context); Logic() }.register()
    }

    private class Logic : StationLogic {
        private var last = Long.MIN_VALUE
        private class Contact(val owner:Player,val cut:Lapidary.Cut,var angle:Float,var sampled:Long,val level:Int) {
            var tick=0
            var clean=0
            var released=false
        }
        private val timing = com.bareminimumstudios.temperandtang.smithing.WorkshopRhythm.Measurement()
        private var contact:Contact?=null
        private val removal = BreakSettlement()
        private fun release(s:StationContext) {
            removal.clear()
            contact=null
            s.state().setControl("pass",0f)
            s.state().setControl("steady",0f)
        }
        override fun mayPlace(s: StationContext, player: Player, slot: SlotRef, stack: ItemStack) =
            slot != stone || contact == null

        override fun mayTake(s: StationContext, player: Player, slot: SlotRef) =
            slot != stone || contact == null

        private fun stillMounted(s: StationContext, job: Contact): Boolean {
            val input = s.state().getItem(stone)
            return input.count == 1 && Lapidary.read(input) == job.cut && s.state().getItem(finished).isEmpty
        }

        override fun onSlotChanged(s:StationContext,slot:SlotRef) {
            if(!s.isClientSide && slot==stone) {
                if(contact!=null)release(s)
                s.state().setControl("score",-1f)
            }
        }
        override fun tick(s:StationContext) {
            if(s.isClientSide)return
            val job=contact ?: return
            val time=s.level().gameTime
            if(time==job.sampled)return
            val state=s.state()
            if (!stillMounted(s, job) || !TemperAndTang.config.enabled.get()) {
                release(s)
                return
            }
            if (job.released || !s.operatedBy(job.owner)) {
                settle(s, job)
                return
            }
            job.sampled=time
            if(job.tick>=DopRules.LEAD && DopRules.aligned(job.cut,job.tick.toFloat(),job.angle,job.level))job.clean++
            job.tick++
            state.setControl("pass",job.tick.toFloat())
            state.setControl("steady",job.clean.toFloat())
            if(job.tick<DopRules.TOTAL)return
            settle(s, job)
        }

        private fun settle(s: StationContext, job: Contact) {
            val state = s.state()
            val count=job.tick-DopRules.LEAD
            // Once the wheel touches a selected face, even an immediate lift spends the attempt.
            if (count <= 0 || (count == 1 && !job.cut.correcting)) { release(s); return }
            val delta=count-DopRules.depth(job.cut)
            val percent=DopRules.percent(job.clean,count)
            val rating = job.cut.assess(percent, delta)
            val pass = job.cut.finishPass(rating)
            release(s)
            completeCut(s, job.owner, pass, job.level)
            state.setControl("depth_error",delta.toFloat())
            state.setControl("score",percent.toFloat())
            s.level().playSound(null,s.pos(),SoundEvents.AMETHYST_BLOCK_HIT,SoundSource.BLOCKS,.5f,if (job.cut.succeeds(rating)) 1.5f else .62f)
        }

        private fun completeCut(s: StationContext, player: Player, pass: Lapidary.Cut, level: Int) {
            val state = s.state()
            val next = if (pass.done && level == 10) pass.copy(masterCut = true) else pass
            state.setItem(stone, next.stack())
            if (next.done) {
                WorkshopMilestone.CUT.award(player)
                if (next.grade == 5) WorkshopMilestone.PERFECT.award(player)
                val xp = player.workshopPoints("cutting")
                val gain = JewelryTraining.cuttingGain(xp, next.grade, DopRules.stone(next.stone).resistance)
                if (gain > 0) player.storePractice("cutting", (xp + gain).toString())
                else if (!player.isCreative && xp < 90) {
                    val hint = if (xp < 40) "cut_first" else if (xp < 70) "cut_mid" else "cut_late"
                    player.workshopMessage(Component.translatable("temperandtang.train.$hint"), true)
                }
                state.setControl("cutting", cuttingLevel(player).toFloat())
            }
        }
        private fun cuttingLevel(player: Player) = 1 + player.workshopPoints("cutting") / 10

        private fun syncTraining(s: StationContext, player: Player) {
            val training = player.jewelryTraining()
            s.state().setControl("setting", training.level.toFloat())
            s.state().setControl("setting_xp", training.xp.toFloat())
            s.state().setControl("ring_xp", training.rings.toFloat())
        }
        private fun maxStyle(level: Int) = when {
            level >= 10 -> 2
            level >= 5 -> 1
            else -> 0
        }

        private fun bench(s: StationContext): WorkshopSupply? =
            if (s.state().isBound("stone")) s.level().getBlockEntity(s.pos()) as? WorkshopSupply else null

        override fun onOpen(s: StationContext, player: Player) {
            WorkshopRecovery.opened(s, player)
            if (s.isClientSide) return
            release(s)
            timing.begin(s)
            s.state().setControl("score", -1f)
            val level = player.jewelryTraining().level
            val saved = if (Lapidary.read(s.state().getItem(stone))?.done == true) bench(s) else null
            val style = saved?.settingStyle?.takeIf { it in 0..maxStyle(level) } ?: 0
            s.state().setControl("cutting", cuttingLevel(player).toFloat())
            syncTraining(s, player)
            s.state().setControl("style", style.toFloat())
            s.state().setControl("kind", if (saved?.necklace == true) 1f else 0f)
        }
        override fun onClose(s: StationContext, player: Player) {
            // Diegesis removes the user before this callback. Score only the samples
            // already taken, and never write back over a replaced stone.
            val job = contact
            if (!s.isClientSide && job != null && job.owner === player) {
                if (stillMounted(s, job)) settle(s, job) else release(s)
            }
            WorkshopRecovery.closed(s,player)
        }
        override fun onCustomAction(s: StationContext, player: Player, action: String, data: CompoundTag) {
            if (action=="timing_ack") {
                timing.acknowledge(s,player,data)
                return
            }
            val state = s.state()
            if (!s.operatedBy(player) || !TemperAndTang.config.enabled.get() ||
                !player.inventoryMenu.carried.isEmpty || !state.getItem(finished).isEmpty) return
            val stack = state.getItem(stone)
            if (stack.count != 1) return
            val cut = Lapidary.read(stack)
            val time = s.level().gameTime
            val job=contact
            if(job!=null) {
                if (job.released || job.owner !== player || job.cut != cut ||
                    !data.contains("step") || data.intOrZero("step") != job.cut.step) return
                if (job.cut.correcting && data.intOrZero("face") != job.cut.repairFace + 1) return
                if ((action == "angle" || action == "lift") && data.contains("tilt")) {
                    job.angle = (data.intOrZero("tilt") * .1f).coerceIn(-DopRules.LIMIT, DopRules.LIMIT)
                }
                if (action == "lift") job.released = true
                return
            }
            // Mount and first contact can arrive in the same server tick. Contact
            // is already exclusive and validated against the current facet below.
            if (cut != null && !cut.done && action == "retrieve") {
                val slot = (0 until 36).firstOrNull { player.inventory.getItem(it).isEmpty }
                if (slot == null) {
                    player.workshopMessage(Component.translatable("temperandtang.jewel.no_room"), true)
                    return
                }
                val saved = stack.copy()
                state.setItem(stone, ItemStack.EMPTY)
                player.inventory.setItem(slot, saved)
                return
            }
            if (cut?.reviewing == true) {
                when (action) {
                    "select_facet" -> {
                        val selected = cut.select(data.intOrZero("face") - 1) ?: return
                        state.setItem(stone, selected.stack())
                    }
                    "accept_cut" -> completeCut(s, player, cut.accept() ?: return, cuttingLevel(player))
                    else -> return
                }
                state.setControl("score", -1f)
                return
            }
            if (cut == null || cut.done) {
                if (time == last) return
                last = time
            }
            var sound = SoundEvents.AMETHYST_BLOCK_HIT
            val pitch = 1.2f
            if (cut?.done == true) {
                val level = player.jewelryTraining().level
                val max = maxStyle(level)
                val style = state.getControl("style").toInt().coerceIn(0,max)
                when (action) {
                    "ring", "necklace", "style" -> {
                        if (action == "style") state.setControl("style", ((style + 1) % (max + 1)).toFloat())
                        else state.setControl("kind", if (action == "ring") 0f else 1f)
                        bench(s)?.let {
                            it.necklace = state.getControl("kind") == 1f
                            it.settingStyle = state.getControl("style").toInt()
                            it.setChanged()
                        }
                    }
                    "work" -> {
                        val band = state.getItem(ingot)
                        if (band.isEmpty) return
                        val metal = Lapidary.metal(band) ?: return
                        val kind = if (state.getControl("kind") == 0f) "ring" else "necklace"
                        val result = Lapidary.jewel(cut, metal, kind, Lapidary.styles[style],
                            level, player.scoreboardName)
                        if (result.isEmpty) return
                        state.setItem(stone, ItemStack.EMPTY)
                        state.setItem(ingot, band.copy().also { it.shrink(1) })
                        state.setItem(finished, result)
                        WorkshopMilestone.SET.award(player)
                        if (style == 2 && cut.grade >= 4) WorkshopMilestone.MASTERWORK.award(player)
                        val training = player.jewelryTraining()
                        val earned = training.set(cut.grade, style, kind == "ring")
                        if (earned != training) player.storePractice("setting", earned.encoded)
                        syncTraining(s, player)
                        updateOutputs(s)
                        sound = SoundEvents.ANVIL_USE
                    }
                    else -> return
                }
            } else {
                val next = if (cut == null) {
                    if (action != "work") return
                    Lapidary.Cut(Lapidary.raw(stack) ?: return, s.level().random.nextInt(8),grain=s.level().random.nextInt(32768))
                } else {
                    val index = listOf("1","2","3","4").indexOf(action)
                    if(index!=cut.target || !data.contains("step") || !data.contains("tilt") || data.intOrZero("step")!=cut.step)return
                    val angle=(data.intOrZero("tilt")*.1f).coerceIn(-DopRules.LIMIT,DopRules.LIMIT)
                    val started = Contact(player, cut, angle, time, cuttingLevel(player))
                    state.setControl("lead",com.bareminimumstudios.temperandtang.smithing.WorkshopRhythm.steeringLead(player).toFloat())
                    contact = started
                    removal.watch(s, "stone") {
                        if (contact === started && stillMounted(s, started)) settle(s, started) else release(s)
                    }
                    state.setControl("pass",1f)
                    return
                }
                state.setItem(stone, next.stack())
            }
            s.level().playSound(null, s.pos(), sound, SoundSource.BLOCKS, .45f, pitch)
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

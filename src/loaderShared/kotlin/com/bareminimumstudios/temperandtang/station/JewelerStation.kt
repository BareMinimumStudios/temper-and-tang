package com.bareminimumstudios.temperandtang.station

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.content.WorkshopBlock
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.content.jewelryTags
import com.pockyl.diegesis.api.Diegesis
import com.pockyl.diegesis.api.state.*
import com.pockyl.diegesis.api.station.*
import net.minecraft.nbt.CompoundTag
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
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
                .slots("stone", 1, SlotRules.DEFAULT.maxStack(1).accepts { Lapidary.raw(it) != null || Lapidary.read(it) != null })
                .slots("metal", 1, SlotRules.DEFAULT.maxStack(1).accepts { Lapidary.metal(it) != null })
                .slots("finished", 1, SlotRules.DEFAULT.maxStack(1).accepts { false })
                .control("cutting", ControlSpec.range(1f,10f,1f).locked())
                .control("setting", ControlSpec.range(1f,10f,1f).locked())
                .control("style", ControlSpec.range(0f,2f,0f).locked())
                .control("kind", ControlSpec.range(0f,1f,0f).locked())
                .output("result").build())
            .exclusive().openWhen { player, pos, state -> !player.isSpectator && TemperAndTang.config.enabled.get() && WorkshopBlock.ensureSpace(player.level(), pos, state, player) }
            .logic { Logic() }.register()
    }

    private class Logic : StationLogic {
        private var last = Long.MIN_VALUE
        private fun mastery(player: Player, skill: String, gain: Int = 0): Int {
            val prefix = "temperandtang.$skill."
            val tag = player.jewelryTags().firstOrNull { it.startsWith(prefix) }
            val points = tag?.removePrefix(prefix)?.toIntOrNull()?.coerceIn(0,90) ?: 0
            val next = (points + gain).coerceAtMost(90)
            if (next != points) {
                if (tag != null) player.removeTag(tag)
                player.addTag(prefix + next)
            }
            return 1 + next / 10
        }
        override fun onOpen(s: StationContext, player: Player) {
            WorkshopRecovery.opened(s, player)
            if (s.isClientSide) return
            for (skill in listOf("cutting", "setting"))
                s.state().setControl(skill, mastery(player, skill).toFloat())
            s.state().setControl("style", 0f)
            s.state().setControl("kind", 0f)
        }
        override fun onClose(s: StationContext, player: Player) = WorkshopRecovery.closed(s, player)
        override fun onCustomAction(s: StationContext, player: Player, action: String, data: CompoundTag) {
            val state = s.state()
            if (s.isClientSide || player.isSpectator || !TemperAndTang.config.enabled.get() ||
                !player.inventoryMenu.carried.isEmpty || !state.getItem(finished).isEmpty) return
            val stack = state.getItem(stone)
            if (stack.count != 1) return
            val cut = Lapidary.read(stack)
            val time = s.level().gameTime
            if (time == last) return
            last = time
            var sound = SoundEvents.AMETHYST_BLOCK_HIT
            var pitch = 1.2f
            if (cut?.done == true) {
                val level = mastery(player, "setting")
                val max = if (level >= 10) 2 else if (level >= 5) 1 else 0
                val style = state.getControl("style").toInt().coerceIn(0,max)
                when (action) {
                    "ring", "necklace" -> state.setControl("kind", if (action == "ring") 0f else 1f)
                    "style" -> state.setControl("style", ((style + 1) % (max + 1)).toFloat())
                    "work" -> {
                        val band = state.getItem(ingot)
                        if (band.isEmpty) return
                        val metal = Lapidary.metal(band) ?: return
                        val kind = if (state.getControl("kind") == 0f) "ring" else "necklace"
                        val result = Lapidary.jewel(cut, metal, kind, Lapidary.styles[style],
                            mastery(player, "cutting") == 10, level == 10)
                        if (result.isEmpty) return
                        state.setItem(stone, ItemStack.EMPTY)
                        state.setItem(ingot, band.copy().also { it.shrink(1) })
                        state.setItem(finished, result)
                        state.setControl("setting", mastery(player, "setting", cut.grade).toFloat())
                        updateOutputs(s)
                        sound = SoundEvents.ANVIL_USE
                    }
                    else -> return
                }
            } else {
                val next = if (cut == null) {
                    if (action != "work") return
                    Lapidary.Cut(Lapidary.raw(stack) ?: return, s.level().random.nextInt(8))
                } else {
                    val index = listOf("1","2","3","4").indexOf(action)
                    if (index < 0) return
                    pitch = if (index == cut.target) 1.5f else .6f
                    cut.tap(index)
                }
                state.setItem(stone, next.stack())
                if (next.done) state.setControl("cutting", mastery(player,"cutting",next.grade).toFloat())
            }
            s.level().playSound(null, s.pos(), sound, SoundSource.BLOCKS, .45f, pitch)
        }
        override fun updateOutputs(s: StationContext) {
            s.state().setOutput("result", s.state().getItem(finished).copy())
        }
        override fun takeOutput(s: StationContext, player: Player, output: String): ItemStack {
            if (s.isClientSide || output != "result" || player.isSpectator) return ItemStack.EMPTY
            val result = s.state().getItem(finished).copy()
            s.state().setItem(finished, ItemStack.EMPTY)
            updateOutputs(s)
            return result
        }
    }
}

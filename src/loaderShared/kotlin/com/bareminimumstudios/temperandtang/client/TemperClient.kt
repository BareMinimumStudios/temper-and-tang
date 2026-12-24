package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.smithing.MiningEdge
import com.bareminimumstudios.temperandtang.smithing.Maintenance
import com.bareminimumstudios.temperandtang.smithing.RhythmTrack
import com.bareminimumstudios.temperandtang.smithing.WeaponFinishes
import com.bareminimumstudios.temperandtang.station.FinishingStation
import com.pockyl.diegesis.api.client.DiegesisClient
import com.pockyl.diegesis.api.client.StationBehavior
import com.pockyl.diegesis.api.client.StationView
import com.pockyl.diegesis.api.state.StationState
import net.minecraft.client.Minecraft
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.mojang.blaze3d.platform.InputConstants

/** Client feedback only. Both input routes use the same server-authoritative strike checks. */
object TemperClient {
    fun initialize() {
        ThermalClient.initialize()
        DiegesisClient.registerBehavior(TemperAndTang.id("lapidary_bench")) { JewelerView() }
        DiegesisClient.registerBehavior(TemperAndTang.id("finishing_anvil")) { Feedback() }
    }
    private class Feedback : StationBehavior {
        private var carrying = false
        private var levels = -1
        private val hammer=HammerPresentation(true)
        override fun onOpen(view: StationView) {
            view.setInventoryFilter { stack -> WeaponFinishes.accepts(stack) || FinishingStation.acceptsMaterial(stack) || FinishingStation.isHammer(stack) }
            view.node("hammer").ifPresent { it.setGhostItems(listOf(ItemStack(TemperContent.item("smithing_hammer")))) }
            hammer.sync(view)
            refresh(view)
        }
        override fun onStateChanged(view:StationView,changes:StationState.Changes) {hammer.sync(view);refresh(view)}
        override fun onEffect(view:StationView,effect:ResourceLocation,node:String?,data:CompoundTag) {hammer.effect(effect,data)}
        override fun frame(view:StationView,deltaSeconds:Float) {hammer.frame(view,deltaSeconds)}
        override fun tick(view: StationView) {
            if (!view.isFocused) return
            val now = Minecraft.getInstance().player?.containerMenu?.carried?.isEmpty == false
            val experience = Minecraft.getInstance().player?.experienceLevel ?: 0
            if (now != carrying || levels != experience) {
                carrying = now
                levels = experience
                refresh(view)
            }
        }
        override fun onClose(view: StationView) { view.moveCamera(0f, 0f, 0f) }
        override fun onKey(view: StationView, keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
            if (keyCode == InputConstants.KEY_G && view.isFocused) {
                PatternPicker.show(view)
                return true
            }
            if (WorkshopGuidance.aim(view, keyCode)) return true
            if(keyCode==InputConstants.KEY_H && view.isFocused){WorkshopGuidance.toggle(view);refresh(view);return true}
            if (keyCode != InputConstants.KEY_SPACE || !view.isFocused) return false
            if (Minecraft.getInstance().player?.containerMenu?.carried?.isEmpty != true) {
                view.showCaption(Component.translatable("temperandtang.station.empty_cursor"), 3f)
                return true
            }
            view.sendAction("strike", CompoundTag())
            return true
        }
        private fun refresh(view: StationView) {
            if (!view.isFocused) return
            val state = view.state()
            val ready=!state.getOutput("result").isEmpty
            view.node("weapon").ifPresent {it.setVisible(!ready)}
            view.node("result").ifPresent {it.setVisible(ready)}
            view.node("strike").ifPresent {it.setVisible(!ready)}
            val finish = WeaponFinishes.ingredient(state.getItem(FinishingStation.MATERIAL))
            val tool = state.getItem(FinishingStation.WEAPON)
            val abrasive = state.getItem(FinishingStation.MATERIAL)
            val edge = if (finish == null) MiningEdge.next(tool, abrasive) else null
            val blocked = edge?.problem(tool, abrasive, state.getControl("tool_level").toInt())
            val issue = if (finish == null || tool.isEmpty) null else {
                val step = WeaponFinishes.step(tool, finish)
                if (step == null) "maxed" else WeaponFinishes.problem(tool, abrasive, step,
                    state.getControl(FinishingStation.levelKey(tool)).toInt())
            }
            val upkeep = if (finish == null && edge == null && !tool.isEmpty && !abrasive.isEmpty)
                Maintenance.problem(tool, abrasive) else null
            val key = when {
                !state.getOutput("result").isEmpty && state.getItem(FinishingStation.WEAPON).isEmpty -> "take_result"
                carrying -> "empty_cursor"
                state.getItem(FinishingStation.WEAPON).isEmpty -> "insert_weapon"
                state.getItem(FinishingStation.MATERIAL).isEmpty -> "insert_material"
                upkeep != null -> upkeep
                issue != null -> issue
                blocked != null -> "edge_$blocked"
                state.getItem(FinishingStation.HAMMER).isEmpty -> "insert_hammer"
                !FinishingStation.hammerReady(state.getItem(FinishingStation.HAMMER)) -> "worn_hammer"
                !state.getOutput("result").isEmpty && (Minecraft.getInstance().player?.experienceLevel ?: 0) < TemperAndTang.config.experienceLevels.get()
                    && Minecraft.getInstance().player?.isCreative != true -> "need_experience"
                !state.getOutput("result").isEmpty -> "take_result"
                else -> "instructions"
            }
            for(id in listOf("timing_rail","timing_band","timing_marker"))view.node(id).ifPresent {it.setVisible(key=="instructions" && !ready)}
            val perfect=(state.getControl("window").toInt()/2+1).toFloat()
            view.node("timing_band").ifPresent {it.scaleTo(RhythmTrack.bandWidth(view.state().getControl("perfect_window").coerceAtLeast(1f))/2f,0.05f)}
            view.showCaption(WorkshopGuidance.caption(view,"finish",key),0f)
        }
    }
}

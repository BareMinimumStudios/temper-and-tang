package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.smithing.BlueprintStudies
import com.bareminimumstudios.temperandtang.smithing.HotMetalHandling
import com.bareminimumstudios.temperandtang.station.ThermalStations
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.booleanOrFalse
import com.bareminimumstudios.temperandtang.platform.itemById
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.content.WorkshopDisplay
import com.pockyl.diegesis.api.client.*
import com.pockyl.diegesis.api.state.StationState
import net.minecraft.client.Minecraft
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import com.mojang.blaze3d.platform.InputConstants

object ThermalClient {
    fun initialize() {
        DiegesisClient.registerParticle(TemperAndTang.id("forge_spark"),ParticleStyle.builder(ParticleStyle.frames("spark",8))
            .color(0xFFFFD38A.toInt()).size(.45f,.85f).life(.22f,.42f).gravity(42f).drag(.25f).stretch().emissive().build())
        DiegesisClient.registerParticle(TemperAndTang.id("bellows_air"),ParticleStyle.builder(ResourceLocation.fromNamespaceAndPath("diegesis","steam_3"))
            .color(0xDDE5EFF5.toInt()).size(.7f,1f).life(.42f,.52f).gravity(0f).drag(.05f).stretch().grow(1.15f).fadeIn(.18f).emissive().build())
        for ((name, action) in listOf("charcoal_hearth" to "heat", "alloy_forge" to "heat", "nether_alloy_forge" to "heat", "shaping_anvil" to "strike", "quenching_trough" to "quench"))
            DiegesisClient.registerBehavior(TemperAndTang.id(name)) { Feedback(action) }
    }
    private class Feedback(val action: String) : StationBehavior {
        private val hammer=HammerPresentation(false)
        private val quench=QuenchPresentation()
        private var equipped = false
        private val bellows=BellowsPresentation()
        private var patterns:PatternPicker?=null
        private var requestedPatterns = false
        private var quickSearch = false
        private val ghostIds=arrayOfNulls<String>(9)
        private var lastCaption:Component?=null
        private var notice: Component? = null
        private var noticeTime = 0f
        private var noticePattern = ""
        override fun onSceneReady(view: StationView) {
            // Painters are also needed on clients that never open this station.
            if (action == "heat") bellows.open(view)
            if (action == "quench") quench.open(view)
        }
        override fun onOpen(view: StationView) {
            view.showWorkshop(true)
            if (action != "quench") WorkshopHands.open(view, if (action=="heat") bellows.fire else null)
            if(action=="heat")bellows.open(view)
            ghostIds.fill(null)
            lastCaption = null
            notice = null
            when (action) {
                "heat" -> view.node("fuel").ifPresent { it.setGhostItems(listOf(ItemStack(Items.CHARCOAL))) }
                "quench" -> {
                    quench.open(view)
                }
                "strike" -> {
                    hammer.sync(view)
                    view.node("flux_guide").ifPresent { guide ->
                        guide.setPainter { pose, buffers, _ ->
                            val m = MetalSurface(pose.last(), buffers.jewelryBuffer(WorkshopDisplay.white), 1f)
                            for (x in -1..1 step 2) for (z in -1..1 step 2) {
                                m.box(x*1.48f,0f,z*1.8f,.42f,.025f,.10f,WorkshopText.STAGE)
                                m.box(x*1.8f,0f,z*1.38f,.10f,.025f,.32f,WorkshopText.STAGE)
                            }
                        }
                    }
                }
            }
            refresh(view)
        }
        override fun onStateChanged(view: StationView, changes: StationState.Changes) {
            if (action == "strike") {
                hammer.sync(view)
                // An effect may arrive before the slot update that cleared the old pattern.
                if (notice != null && view.state().data().stringOrEmpty("pattern_id") != noticePattern) notice = null
            }
            refresh(view)
        }
        override fun onEffect(view:StationView,effect:ResourceLocation,node:String?,data:CompoundTag) {
            if (action == "heat") bellows.gesture.receive(view, effect, data)
            if (action == "heat" && effect == TemperAndTang.id("toggle_hatch") && view.isFocused) {
                bellows.toggle()
                WorkshopSignals.forView(view).pulse("clank")
            }
            if (effect == TemperAndTang.id("pattern_list") && requestedPatterns && view.isFocused) {
                requestedPatterns = false
                patterns = PatternPicker(view, data, quickSearch)
                view.showOverlay(patterns)
            }
            if (action == "strike" && view.isFocused && effect == TemperAndTang.id("anvil_notice")) {
                val key = data.stringOrEmpty("key")
                val state = view.state().data()
                val count = data.intOrZero("count")
                notice = when (key) {
                    "thermal.blueprint_mastery" -> Component.translatable("temperandtang.$key", count, state.intOrZero("mastery"))
                    "craft.clear_space" -> Component.translatable("temperandtang.$key", count)
                    "study.need" -> Component.translatable("temperandtang.$key",
                        BlueprintStudies.title(data.stringOrEmpty("study")))
                    else -> Component.translatable("temperandtang.$key")
                }
                noticeTime = 2.5f
                noticePattern = if (key == "thermal.pattern_cleared") "" else state.stringOrEmpty("pattern_id")
                refresh(view)
            }
            if(action=="strike")hammer.effect(view,effect,data)
            if(action=="quench")quench.effect(view,effect,data)
        }
        override fun frame(view:StationView,deltaSeconds:Float) {
            view.showWorkshop(view.isInUse || action == "heat" && view.isBlockHidden)
            if (!view.isInUse && action != "heat") {
                if (action == "strike") hammer.idle()
                if (action == "quench" && (quench.busy || quench.dragging)) quench.close(view)
                return
            }
            if (WorkshopHands.frame(view)) refresh(view)
            if (action == "heat") {
                bellows.frame(view, deltaSeconds)
            }
            if(action=="strike") {
                if (notice != null) {
                    noticeTime -= deltaSeconds
                    if (noticeTime <= 0f) {
                        notice = null
                        refresh(view)
                    }
                }
                hammer.frame(view,deltaSeconds)
                if(!view.isFocused) for(id in listOf("scribe","mode","flux_guide","pattern_board"))
                    view.node(id).ifPresent { it.setVisible(false) }
            }
            if (action == "quench") {
                val prior = quench.prompt
                quench.frame(view,deltaSeconds)
                val tongs = Minecraft.getInstance().player?.let(HotMetalHandling::equipped) == true
                if (view.isFocused && (prior != quench.prompt || equipped != tongs)) refresh(view)
                equipped = tongs
            }
        }
        override fun onClose(view: StationView) {
            WorkshopSignals.close(view)
            view.showWorkshop(action == "heat" && view.isBlockHidden)
            if (action == "heat") bellows.fire.leave(view)
            WorkshopHands.close(view)
            view.moveCamera(0f, 0f, 0f)
            patterns?.close()
            patterns = null
            requestedPatterns = false
            if (action == "strike") view.node("pattern_board").ifPresent { it.setVisible(false) }
            if (action == "quench") {
                quench.close(view)
            }
        }
        override fun onChar(view:StationView,character:Char,modifiers:Int):Boolean = patterns?.type(character)?:false
        override fun onKey(view: StationView, keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
            if (action == "strike" && keyCode == InputConstants.KEY_X && WorkshopHands.active(view)) {
                WorkshopHands.releaseHammer(view)
            }
            if (WorkshopHands.active(view)) {
                if (action == "strike") WorkshopGuidance.aim(view, keyCode)
                return true
            }
            patterns?.let {if(it.open)return it.key(keyCode)}
            if (view.isFocused && (keyCode == InputConstants.KEY_G || action == "strike" && keyCode == InputConstants.KEY_F)) {
                if (action == "quench" || action == "strike" && view.state().data().booleanOrFalse("reforging")) {
                    PatternPicker.show(view)
                    return true
                }
                quickSearch = keyCode == InputConstants.KEY_F
                requestedPatterns = true
                view.sendAction("list_patterns", CompoundTag())
                return true
            }
            if (action == "strike" && WorkshopGuidance.aim(view, keyCode)) return true
            if(keyCode==InputConstants.KEY_H && view.isFocused){WorkshopGuidance.toggle(view);refresh(view);return true}
            if (action == "quench" && quench.dragging && keyCode == InputConstants.KEY_SPACE) return true
            val command=when {
                action=="quench" && keyCode==InputConstants.KEY_SPACE && view.state().data().stringOrEmpty("status")=="quenching" -> "lift"
                keyCode==InputConstants.KEY_SPACE -> action
                action == "strike" && (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER)
                    && view.state().data().stringOrEmpty("status") == "preview" -> "select_pattern"
                action=="strike" && keyCode==InputConstants.KEY_B -> "scribe"
                action=="strike" && keyCode==InputConstants.KEY_R -> "mode"
                action=="strike" && keyCode==InputConstants.KEY_X -> "clear_pattern"
                else -> return false
            }
            if (!view.isFocused) return false
            if (Minecraft.getInstance().player?.containerMenu?.carried?.isEmpty != true) {
                view.showCaption(Component.translatable("temperandtang.station.empty_cursor"),3f)
            } else if (command == "select_pattern") {
                // Confirm the exact suggestion the player saw, even if another slot changes in transit.
                val pattern = view.state().data().stringOrEmpty("pattern_id")
                view.sendAction(command, CompoundTag().apply { putString("pattern", pattern) })
            } else view.sendAction(command,CompoundTag())
            return true
        }
        private fun refresh(view: StationView) {
            val visibleState=view.state()
            val ready=!visibleState.getOutput("result").isEmpty
            val showItems = view.isInUse
            view.node("result").ifPresent { it.setVisible(ready && showItems) }
            if(action=="strike") {
                val reforging=visibleState.data().booleanOrFalse("reforging")
                for(i in 0..8)view.node("grid_"+i).ifPresent {it.setVisible(!reforging && !ready)}
                view.node("gear").ifPresent {it.setVisible(reforging && !ready)}
                view.node("flux").ifPresent {it.setVisible(reforging && !ready)}
                view.node("flux_guide").ifPresent {
                    it.setVisible(view.isFocused && reforging && !ready && visibleState.getItem(ThermalStations.FLUX).isEmpty)
                }
                for(key in listOf("scribe","blueprint"))view.node(key).ifPresent {it.setVisible(!reforging && !ready)}
                val working=visibleState.data().stringOrEmpty("status")=="work"
                for(key in listOf("scribe","mode"))view.node(key).ifPresent {it.setVisible(!ready && !working && (key=="mode" || !reforging))}
                view.node("strike").ifPresent {it.setVisible(!ready)}
                view.node("gear").ifPresent {it.setGhostItems(listOf(ItemStack(Items.IRON_CHESTPLATE)))}
                view.node("flux").ifPresent {it.setGhostItems(listOf(ItemStack(TemperContent.item("smithing_flux"))))}
                view.node("blueprint").ifPresent {it.setGhostItems(listOf(ItemStack(TemperContent.item("blank_blueprint"))))}
            } else {
                view.node("stock").ifPresent { it.setVisible(!ready && showItems) }
                val status=visibleState.data().stringOrEmpty("status")
                if(action=="heat") {
                    view.node("additive").ifPresent {it.setGhostItems(listOf(ItemStack(TemperContent.item("tin_ingot")),ItemStack(Items.CHARCOAL)))}
                    view.node("embers").ifPresent {it.setVisible(showItems && status == "heating")}
                    view.node("fire").ifPresent {it.setEmitting(showItems && status=="heating")}
                }
            }
            val state=view.state()
            val data=state.data()
            if(view.isFocused) {
                val caption=WorkshopGuidance.caption(view, action, notice = notice)
                if(caption!=lastCaption){view.showCaption(caption,0f);lastCaption=caption}
            }
            if(action!="strike")return
            for(i in 0..8) {
                val id=data.stringOrEmpty("ghost_"+i)
                if(ghostIds[i]==id)continue
                ghostIds[i]=id
                val ghost=ResourceLocation.tryParse(id)?.let { ItemStack(itemById(it)) }
                view.node("grid_"+i).ifPresent { it.setGhostItems(if(ghost==null || ghost.isEmpty) emptyList() else listOf(ghost)) }
            }

        }
    }
}

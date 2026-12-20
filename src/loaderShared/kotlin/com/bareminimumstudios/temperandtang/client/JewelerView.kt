package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.station.JewelerStation
import com.pockyl.diegesis.api.client.StationBehavior
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.client.Minecraft
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

internal class JewelerView : StationBehavior {
    override fun onOpen(view: StationView) {
        view.setInventoryFilter { Lapidary.raw(it) != null || Lapidary.read(it) != null || Lapidary.metal(it) != null }
        view.node("stone").ifPresent { it.setGhostItems(listOf(ItemStack(Items.EMERALD))) }
        view.node("metal").ifPresent { it.setGhostItems(listOf(ItemStack(Items.GOLD_INGOT))) }
    }
    override fun onKey(view: StationView, keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if (!view.isFocused || Minecraft.getInstance().player?.containerMenu?.carried?.isEmpty != true) return false
        val action = when (keyCode) {
            32 -> "work"
            82 -> "ring"
            78 -> "necklace"
            84 -> "style"
            in 49..52 -> (keyCode - 48).toString()
            else -> return false
        }
        view.sendAction(action, CompoundTag())
        return true
    }
    private var previous: Component? = null
    override fun tick(view: StationView) {
        if (!view.isFocused) return
        val state = view.state()
        val ready = !state.getOutput("result").isEmpty
        view.node("result").ifPresent { it.setVisible(ready) }
        view.node("stone").ifPresent { it.setVisible(!ready) }
        view.node("metal").ifPresent { it.setVisible(!ready) }
        val stack = state.getItem(JewelerStation.stone)
        val cut = Lapidary.read(stack)
        val kind = if (state.getControl("kind") == 0f) "Ring" else "Necklace"
        val style = Lapidary.styles[state.getControl("style").toInt()].replaceFirstChar { it.uppercase() }
        val hint = when {
            ready -> "result"
            stack.isEmpty -> "raw"
            cut == null -> "begin"
            !cut.done -> "cut"
            state.getItem(JewelerStation.ingot).isEmpty -> "metal"
            else -> "set"
        }
        val caption = Component.translatable("temperandtang.jewel.level", state.getControl("cutting").toInt(),
            state.getControl("setting").toInt(), "$style $kind").withStyle(net.minecraft.ChatFormatting.GOLD)
            .append("\n").append(Component.translatable("temperandtang.jewel.$hint", stack.hoverName).withStyle(net.minecraft.ChatFormatting.WHITE))
        if (previous != caption) {
            view.showCaption(caption, 0f)
            previous = caption
        }
    }
}

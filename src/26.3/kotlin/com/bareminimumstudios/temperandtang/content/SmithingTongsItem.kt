package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.TemperAndTang
import net.minecraft.ChatFormatting
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.tags.ItemTags
import net.minecraft.tags.TagKey
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import java.util.function.Consumer

class SmithingTongsItem(properties: Properties, wooden: Boolean = false) : Item(properties.repairable(if (wooden) ItemTags.PLANKS else IRON)) {
    override fun appendHoverText(stack: ItemStack, context: TooltipContext, display: TooltipDisplay, tooltip: Consumer<Component>, flag: TooltipFlag) {
        super.appendHoverText(stack, context, display, tooltip, flag)
        tooltip.accept(Component.translatable("temperandtang.tooltip.tongs").withStyle(ChatFormatting.GRAY))
        tooltip.accept(Component.translatable("temperandtang.tooltip.tongs_wear",TemperAndTang.config.tongsWearTicks.get()/20).withStyle(ChatFormatting.GRAY))
    }
    companion object {
        private val IRON=TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("c","ingots/iron"))
    }
}

package com.bareminimumstudios.temperandtang.content
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.world.item.Item
import net.minecraft.world.item.SmithingTemplateItem

class DiamondUpgradeTemplateItem(properties: Item.Properties):SmithingTemplateItem(
    Component.translatable("temperandtang.template.applies").withStyle(ChatFormatting.BLUE),
    Component.translatable("temperandtang.template.addition").withStyle(ChatFormatting.BLUE),
    Component.translatable("temperandtang.template.base_slot"),
    Component.translatable("temperandtang.template.addition_slot"),
    listOf("sword", "pickaxe", "chestplate").map { ResourceLocation.withDefaultNamespace("container/slot/$it") },
    listOf(ResourceLocation.withDefaultNamespace("container/slot/diamond")),
    properties
)

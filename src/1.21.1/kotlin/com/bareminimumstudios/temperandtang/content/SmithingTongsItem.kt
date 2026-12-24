package com.bareminimumstudios.temperandtang.content

import net.minecraft.core.registries.Registries
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.tags.ItemTags
import net.minecraft.tags.TagKey
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack

class SmithingTongsItem(properties: Properties, private val wooden: Boolean = false) : Item(properties) {
    override fun isValidRepairItem(tool: ItemStack, material: ItemStack): Boolean = material.`is`(if (wooden) ItemTags.PLANKS else IRON)
    companion object {
        private val IRON=TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("c","ingots/iron"))
    }
}

package com.bareminimumstudios.temperandtang.platform

import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.ItemAttributeModifiers
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.item.equipment.EquipmentAssets
import net.minecraft.tags.ItemTags

internal fun ItemStack.armorSlot(): EquipmentSlot? {
    val slot = get(DataComponents.EQUIPPABLE)?.slot() ?: return null
    return slot.takeIf {
        it in setOf(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET) &&
            get(DataComponents.ATTRIBUTE_MODIFIERS)?.modifiers()?.any { modifier -> modifier.attribute() == Attributes.ARMOR } == true
    }
}

internal fun ItemStack.isMiningTool() = has(DataComponents.TOOL) && !`is`(ItemTags.SWORDS)

internal fun ItemStack.isTieredEquipment() = has(DataComponents.TOOL) || has(DataComponents.WEAPON)

internal fun ItemStack.isStarterEquipment() =
    get(DataComponents.EQUIPPABLE)?.assetId()?.orElse(null) == EquipmentAssets.LEATHER

internal fun ItemStack.workshopModifiers(): ItemAttributeModifiers =
    getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)

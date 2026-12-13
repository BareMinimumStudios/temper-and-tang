package com.bareminimumstudios.temperandtang.platform

import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.ItemAttributeModifiers
import net.minecraft.world.item.AnimalArmorItem
import net.minecraft.world.item.ArmorItem
import net.minecraft.world.item.ArmorMaterials
import net.minecraft.world.item.DiggerItem
import net.minecraft.world.item.TieredItem
import net.minecraft.world.item.Tiers

internal fun ItemStack.armorSlot(): EquipmentSlot? =
    (item as? ArmorItem)?.takeUnless { it is AnimalArmorItem }?.equipmentSlot

internal fun ItemStack.isMiningTool() = item is DiggerItem
internal fun ItemStack.isTieredEquipment() = item is TieredItem
internal fun ItemStack.isStarterEquipment() =
    (item as? TieredItem)?.tier in listOf(Tiers.WOOD, Tiers.STONE) ||
        (item as? ArmorItem)?.material == ArmorMaterials.LEATHER

internal fun ItemStack.workshopModifiers(): ItemAttributeModifiers {
    val stored = getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
    val armor = item as? ArmorItem ?: return stored
    if (stored.modifiers().any { it.attribute() == Attributes.ARMOR }) return stored

    // In 1.21.1 an empty stack component falls back to the armor item's defaults.
    // Adding a movement bonus replaces that fallback, so carry the native entries forward.
    val defaults = armor.defaultAttributeModifiers
    if (stored.modifiers().isEmpty()) return defaults
    val builder = ItemAttributeModifiers.builder()
    stored.modifiers().forEach { builder.keepEntry(it) }
    for (entry in defaults.modifiers()) {
        if (stored.modifiers().none { it.attribute() == entry.attribute() && it.modifier().id() == entry.modifier().id() }) {
            builder.keepEntry(entry)
        }
    }
    return builder.buildLike(stored)
}

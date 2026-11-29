package com.bareminimumstudios.temperandtang.platform

import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.ItemStack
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

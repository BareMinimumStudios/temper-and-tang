package com.bareminimumstudios.temperandtang.platform
import com.bareminimumstudios.temperandtang.legacy.*

import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.ai.attributes.Attributes
import com.bareminimumstudios.temperandtang.legacy.DataComponents
import net.minecraft.world.item.ItemStack
import com.bareminimumstudios.temperandtang.legacy.ItemAttributeModifiers

import net.minecraft.world.item.ArmorItem
import net.minecraft.world.item.ArmorMaterials
import net.minecraft.world.item.DiggerItem
import net.minecraft.world.item.TieredItem
import net.minecraft.world.item.Tiers

internal fun ItemStack.armorSlot(): EquipmentSlot? =
    (item as? ArmorItem)?.equipmentSlot

internal fun ItemStack.isMiningTool() = item is DiggerItem
internal fun ItemStack.isTieredEquipment() = item is TieredItem
internal fun ItemStack.isStarterEquipment() =
    (item as? TieredItem)?.tier in listOf(Tiers.WOOD, Tiers.STONE) ||
        (item as? ArmorItem)?.material == ArmorMaterials.LEATHER

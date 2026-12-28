package com.bareminimumstudios.temperandtang.platform

import com.bareminimumstudios.temperandtang.legacy.*
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.ItemStack

internal fun ItemStack.workshopModifiers():ItemAttributeModifiers {
    val b=ItemAttributeModifiers.builder()
    for(slot in EquipmentSlot.entries) for((attribute,mod) in getAttributeModifiers(slot).entries())
        b.add(attribute,AttributeModifier(mod),slot)
    return b.build()
}
internal fun ItemAttributeModifiers.Builder.keepEntry(entry:ItemAttributeModifiers.Entry,
    modifier:AttributeModifier=entry.modifier())=add(entry.attribute(),modifier,entry.slot())

@Suppress("UNUSED_PARAMETER")
internal fun ItemAttributeModifiers.Builder.buildLike(original:ItemAttributeModifiers)=build()

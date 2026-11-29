package com.bareminimumstudios.temperandtang.platform

import net.minecraft.core.component.DataComponentType
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.ItemAttributeModifiers

internal fun ItemStack.componentChanges(): Map<DataComponentType<*>, Any?> =
    componentsPatch.entrySet().associate { (type, value) -> type to value.orElse(null) }

internal fun ItemAttributeModifiers.Builder.keepEntry(entry: ItemAttributeModifiers.Entry) =
    add(entry.attribute(), entry.modifier(), entry.slot())

internal fun ItemAttributeModifiers.Builder.buildLike(original: ItemAttributeModifiers) =
    build().withTooltip(original.showInTooltip())

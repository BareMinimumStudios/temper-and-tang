package com.bareminimumstudios.temperandtang.platform

import net.minecraft.core.component.DataComponentType
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.ItemAttributeModifiers

internal fun ItemStack.componentChanges(): Map<DataComponentType<*>, Any?> {
    val changes = componentsPatch.split()
    return buildMap {
        changes.added().forEach { put(it.type(), it.value()) }
        changes.removed().forEach { put(it, null) }
    }
}

internal fun ItemAttributeModifiers.Builder.keepEntry(entry: ItemAttributeModifiers.Entry,
        modifier: net.minecraft.world.entity.ai.attributes.AttributeModifier = entry.modifier()) =
    add(entry.attribute(), modifier, entry.slot(), entry.display())

@Suppress("UNUSED_PARAMETER")
internal fun ItemAttributeModifiers.Builder.buildLike(original: ItemAttributeModifiers) = build()

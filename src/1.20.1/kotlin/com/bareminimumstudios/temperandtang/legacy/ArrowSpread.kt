package com.bareminimumstudios.temperandtang.legacy

import net.minecraft.world.item.ItemStack
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.smithing.BowCraft

internal fun spreadFor(weapon: ItemStack, spread: Float): Float {
    val amount = BowCraft.record(weapon)?.intOrZero("accuracy")?.coerceIn(0,32) ?: return spread
    return spread * (1f - amount / 100f)
}

package com.bareminimumstudios.temperandtang.platform

import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack
import net.rpg_foundation.ranged_weapon.api.EntityAttributes_RangedWeapon

internal fun bowVelocity() = EntityAttributes_RangedWeapon.VELOCITY.entry
internal fun bowHaste() = EntityAttributes_RangedWeapon.HASTE.entry

internal fun applyBowFinish(stack: ItemStack, crossbow: Boolean) {
    val key = if (crossbow) "bowyer_crossbow" else "bowyer_bow"
    stack.set(DataComponents.ITEM_MODEL, com.bareminimumstudios.temperandtang.TemperAndTang.id(key))
}

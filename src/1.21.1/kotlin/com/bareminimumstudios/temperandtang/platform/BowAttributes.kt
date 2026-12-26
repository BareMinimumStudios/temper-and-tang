package com.bareminimumstudios.temperandtang.platform

import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack
import net.fabric_extras.ranged_weapon.api.EntityAttributes_RangedWeapon

internal fun bowVelocity() = EntityAttributes_RangedWeapon.VELOCITY.entry
internal fun bowHaste() = EntityAttributes_RangedWeapon.HASTE.entry

internal fun applyBowFinish(stack: ItemStack, crossbow: Boolean) {
    net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA, stack) {
        it.putBoolean("temperandtang:wrapped_grip", true)
    }
}

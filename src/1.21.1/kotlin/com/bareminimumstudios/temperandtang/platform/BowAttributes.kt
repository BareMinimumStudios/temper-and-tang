package com.bareminimumstudios.temperandtang.platform

import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack
import net.fabric_extras.ranged_weapon.api.EntityAttributes_RangedWeapon

import net.fabric_extras.ranged_weapon.api.RangedWeaponProperties
import com.bareminimumstudios.temperandtang.smithing.BowFitting

internal fun setFrameDuration(stack: ItemStack, ticks: Int) {
    val old = RangedWeaponProperties.get(stack) ?: return
    stack.set(RangedWeaponProperties.TYPE, RangedWeaponProperties(old.damage(), old.velocity(), ticks))
}

internal fun frameDuration(stack: ItemStack) = RangedWeaponProperties.get(stack)?.pull_time()

// The 1.21.1 item renderer selects the model from the fitting stored on the stack.
@Suppress("UNUSED_PARAMETER")
internal fun applyFittingLook(stack: ItemStack, frame: String, step: BowFitting) = Unit

internal fun bowVelocity() = EntityAttributes_RangedWeapon.VELOCITY.entry
internal fun bowHaste() = EntityAttributes_RangedWeapon.HASTE.entry

internal fun applyBowFinish(stack: ItemStack, crossbow: Boolean, frame: String? = null) {
    net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA, stack) {
        it.putBoolean("temperandtang:wrapped_grip", true)
        if (frame != null) it.putString("temperandtang:frame", frame)
    }
}

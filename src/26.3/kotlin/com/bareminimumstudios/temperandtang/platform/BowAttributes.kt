package com.bareminimumstudios.temperandtang.platform

import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack
import net.rpg_foundation.ranged_weapon.api.EntityAttributes_RangedWeapon

import net.rpg_foundation.ranged_weapon.api.RangedWeaponProperties
import com.bareminimumstudios.temperandtang.smithing.BowFitting
import com.bareminimumstudios.temperandtang.smithing.BowPattern
import com.bareminimumstudios.temperandtang.TemperAndTang
import net.minecraft.world.item.Items

internal fun setFrameDuration(stack: ItemStack, ticks: Int) {
    val old = RangedWeaponProperties.get(stack) ?: return
    stack.set(RangedWeaponProperties.TYPE, RangedWeaponProperties(old.damage(), old.velocity(), ticks))
}

internal fun frameDuration(stack: ItemStack) = RangedWeaponProperties.get(stack)?.pull_time()

internal fun applyFittingLook(stack: ItemStack, frame: String, step: BowFitting) {
    val cross = stack.item == Items.CROSSBOW
    if (!cross && stack.item != Items.BOW) return
    val key = BowPattern.entries.firstOrNull { it.key == frame && it.crossbow == cross }?.key
        ?: if (cross) "crossbow" else "bow"
    val current = stack.get(DataComponents.ITEM_MODEL)
    // Respect third-party models and resource-pack overrides on refitted loot.
    if (current != net.minecraft.world.item.ItemStack(stack.item).get(DataComponents.ITEM_MODEL) &&
        current != TemperAndTang.id("bowyer_$key") &&
        current != BowFitting.entries.getOrNull(step.ordinal-1)?.let { TemperAndTang.id("bowyer_${key}_${it.name.lowercase()}") }) return
    if (!stack.has(DataComponents.CUSTOM_MODEL_DATA))
        stack.set(DataComponents.ITEM_MODEL, TemperAndTang.id("bowyer_${key}_${step.name.lowercase()}"))
}

internal fun bowVelocity() = EntityAttributes_RangedWeapon.VELOCITY.entry
internal fun bowHaste() = EntityAttributes_RangedWeapon.HASTE.entry

internal fun applyBowFinish(stack: ItemStack, crossbow: Boolean, frame: String? = null) {
    val key = if (frame != null) "bowyer_$frame" else if (crossbow) "bowyer_crossbow" else "bowyer_bow"
    stack.set(DataComponents.ITEM_MODEL, com.bareminimumstudios.temperandtang.TemperAndTang.id(key))
}

package com.bareminimumstudios.temperandtang.platform
import com.bareminimumstudios.temperandtang.legacy.*

import com.bareminimumstudios.temperandtang.legacy.DataComponents
import net.minecraft.world.item.ItemStack
import net.fabric_extras.ranged_weapon.api.EntityAttributes_RangedWeapon


import com.bareminimumstudios.temperandtang.smithing.BowFitting

internal fun setFrameDuration(stack: ItemStack, ticks: Int) {
    stack.orCreateTag.putInt("temperandtang:draw_ticks",ticks)
    if (stack.item != net.minecraft.world.item.Items.BOW) return
    val pull = EntityAttributes_RangedWeapon.PULL_TIME.attribute
    val id = net.fabric_extras.ranged_weapon.api.AttributeModifierIDs.WEAPON_PULL_TIME_UUID
    val builder = ItemAttributeModifiers.builder()
    for (entry in stack.workshopModifiers().modifiers()) {
        if (entry.modifier().raw.id != id) builder.keepEntry(entry)
    }
    val amount = ticks / 20.0 - pull.defaultValue
    val raw = net.minecraft.world.entity.ai.attributes.AttributeModifier(id, "ranged_weapon:base_pull_time",
        amount, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION)
    builder.add(pull, AttributeModifier(raw), net.minecraft.world.entity.EquipmentSlot.MAINHAND)
    builder.add(pull, AttributeModifier(raw), net.minecraft.world.entity.EquipmentSlot.OFFHAND)
    builder.build().store(stack)
}

internal fun frameDuration(stack: ItemStack) = stack.tag?.getInt("temperandtang:draw_ticks")?.takeIf { it > 0 }

// The item renderer selects the model from the fitting stored on the stack.
@Suppress("UNUSED_PARAMETER")
internal fun applyFittingLook(stack: ItemStack, frame: String, step: BowFitting) = Unit

internal fun bowVelocity() = EntityAttributes_RangedWeapon.VELOCITY.entry?.value()
internal fun bowHaste() = EntityAttributes_RangedWeapon.HASTE.entry?.value()

internal fun applyBowFinish(stack: ItemStack, crossbow: Boolean, frame: String? = null) {
    com.bareminimumstudios.temperandtang.legacy.CustomData.update(DataComponents.CUSTOM_DATA, stack) {
        it.putBoolean("temperandtang:wrapped_grip", true)
        if (frame != null) it.putString("temperandtang:frame", frame)
    }
}

package com.bareminimumstudios.temperandtang.platform

import com.bareminimumstudios.temperandtang.content.JewelStat
import com.bareminimumstudios.temperandtang.content.JewelryBonuses
import com.bareminimumstudios.temperandtang.content.Lapidary
import eu.pb4.trinkets.api.TrinketsApi
import eu.pb4.trinkets.api.component.TrinketDataComponents
import eu.pb4.trinkets.api.component.TrinketsAttributeModifiersComponent
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

internal fun applyJewelryStats(stack: ItemStack, kind: String, vararg stats: JewelStat) {
    val slot = if (kind == "ring") "hand/ring" else "chest/necklace"
    val attributes = TrinketsAttributeModifiersComponent.builder()
    for (stat in stats) attributes.add(stat.attribute, stat.modifier, slot)
    stack.set(TrinketDataComponents.ATTRIBUTE_MODIFIERS, attributes.build())
}

internal fun jewelryModifiers(stack: ItemStack): List<AttributeModifier> =
    stack.get(TrinketDataComponents.ATTRIBUTE_MODIFIERS)?.modifiers()?.map { it.modifier() }.orEmpty()

internal fun refreshWornJewelry(player: Player, refreshLegacy: Boolean = true) {
    val bonuses = JewelryBonuses(player)
    for (slot in TrinketsApi.getAttachment(player).allEquipped(false)) {
        val before = slot.get()
        val after = if (refreshLegacy) Lapidary.refreshLegacy(before) else before
        if (after !== before) slot.set(after)
        val kind = slot.slotType().name()
        if (!slot.canApplyEffects() || !bonuses.accepts(kind, after)) continue
        after.get(TrinketDataComponents.ATTRIBUTE_MODIFIERS)?.forEach(slot) { attribute, modifier ->
            bonuses.add(kind, attribute, modifier)
        }
    }
    bonuses.apply()
}

internal fun verifyJewelrySlots(player: Player, ring: ItemStack, necklace: ItemStack) {
    val equipment = TrinketsApi.getAttachment(player)
    fun equip(kind: String, item: ItemStack, wrong: ItemStack) {
        val slot = checkNotNull(equipment.getSlotAccess(kind, 0))
        check(slot.slotType().validatorCheck(item, slot, player))
        check(!slot.slotType().validatorCheck(wrong, slot, player))
        check(slot.set(item.copy()) && slot.canApplyEffects())
    }
    equip("hand/ring", ring, necklace)
    equip("chest/necklace", necklace, ring)
    check(equipment.isEquipped(ring.item) && equipment.isEquipped(necklace.item))
    check(player.offhandItem.isEmpty)
}

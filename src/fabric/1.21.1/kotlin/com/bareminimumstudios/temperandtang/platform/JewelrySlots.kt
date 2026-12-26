package com.bareminimumstudios.temperandtang.platform

import com.bareminimumstudios.temperandtang.content.JewelStat
import com.bareminimumstudios.temperandtang.content.JewelryBonuses
import com.bareminimumstudios.temperandtang.content.Lapidary
import dev.emi.trinkets.TrinketSlot
import dev.emi.trinkets.api.SlotReference
import dev.emi.trinkets.api.TrinketsApi
import dev.emi.trinkets.api.TrinketsAttributeModifiersComponent
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

internal fun applyJewelryStats(stack: ItemStack, kind: String, vararg stats: JewelStat) {
    val slot = if (kind == "ring") "hand/ring" else "chest/necklace"
    val attributes = TrinketsAttributeModifiersComponent.builder()
    for (stat in stats) attributes.add(stat.attribute, stat.modifier, slot)
    stack.set(TrinketsAttributeModifiersComponent.TYPE, attributes.build())
}

internal fun jewelryModifiers(stack: ItemStack): List<AttributeModifier> =
    stack.get(TrinketsAttributeModifiersComponent.TYPE)?.modifiers()?.map { it.modifier() }.orEmpty()

internal fun refreshWornJewelry(player: Player, refreshLegacy: Boolean = true) {
    val bonuses = JewelryBonuses(player)
    val equipment = TrinketsApi.getTrinketComponent(player).orElse(null) ?: return
    for ((group, kind) in listOf("hand" to "ring", "chest" to "necklace")) {
        val slots = equipment.inventory[group]?.get(kind) ?: continue
        for (i in 0 until slots.containerSize) {
            val before = slots.getItem(i)
            val after = if (refreshLegacy) Lapidary.refreshLegacy(before) else before
            if (after !== before) slots.setItem(i, after)
            if (!bonuses.accepts(kind, after)) continue
            val entry = after.get(TrinketsAttributeModifiersComponent.TYPE)?.modifiers()?.singleOrNull() ?: continue
            bonuses.add(kind, entry.attribute(), entry.modifier())
        }
    }
    bonuses.apply()
}

internal fun verifyJewelrySlots(player: Player, ring: ItemStack, necklace: ItemStack) {
    val equipment = TrinketsApi.getTrinketComponent(player).orElseThrow()
    fun equip(group: String, kind: String, item: ItemStack, wrong: ItemStack) {
        val inventory = equipment.inventory.getValue(group).getValue(kind)
        val slot = SlotReference(inventory, 0)
        check(TrinketSlot.canInsert(item, slot, player) && !TrinketSlot.canInsert(wrong, slot, player))
        inventory.setItem(0, item.copy())
    }
    equip("hand", "ring", ring, necklace)
    equip("chest", "necklace", necklace, ring)
    check(equipment.isEquipped(ring.item) && equipment.isEquipped(necklace.item))
    check(player.offhandItem.isEmpty)
}

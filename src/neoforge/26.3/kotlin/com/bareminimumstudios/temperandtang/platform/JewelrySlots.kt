package com.bareminimumstudios.temperandtang.platform

import com.bareminimumstudios.temperandtang.content.JewelStat
import com.bareminimumstudios.temperandtang.content.JewelryBonuses
import com.bareminimumstudios.temperandtang.content.Lapidary
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import top.theillusivec4.curios.api.CurioAttributeModifiers
import top.theillusivec4.curios.api.CuriosApi
import top.theillusivec4.curios.api.CuriosDataComponents
import top.theillusivec4.curios.api.SlotContext

internal fun applyJewelryStats(stack: ItemStack, kind: String, vararg stats: JewelStat) {
    val attributes = CurioAttributeModifiers.builder()
    for (stat in stats) attributes.addModifier(stat.attribute, stat.modifier, kind)
    stack.set(CuriosDataComponents.ATTRIBUTE_MODIFIERS, attributes.build())
}

internal fun jewelryModifiers(stack: ItemStack): List<AttributeModifier> =
    stack.get(CuriosDataComponents.ATTRIBUTE_MODIFIERS)?.modifiers()?.map { it.modifier() }.orEmpty()

internal fun refreshWornJewelry(player: Player, refreshLegacy: Boolean = true) {
    val bonuses = JewelryBonuses(player)
    val inventory = CuriosApi.getCuriosInventory(player).orElse(null) ?: return
    for (kind in listOf("ring", "necklace")) {
        val handler = inventory.getStacksHandler(kind).orElse(null) ?: continue
        val slots = handler.stacks
        for (i in 0 until slots.slots) {
            val before = slots.getStackInSlot(i)
            val after = if (refreshLegacy) Lapidary.refreshLegacy(before) else before
            if (after !== before) slots.setStackInSlot(i, after)
            if (handler.activeStates.getOrNull(i) == false || !bonuses.accepts(kind, after)) continue
            val slot = SlotContext(kind, player, i, false, handler.renders.getOrNull(i) != false)
            after.get(CuriosDataComponents.ATTRIBUTE_MODIFIERS)?.forEach(slot) { attribute, modifier ->
                bonuses.add(kind, attribute, modifier)
            }
        }
    }
    bonuses.apply()
}

internal fun verifyJewelrySlots(player: Player, ring: ItemStack, necklace: ItemStack) {
    val inventory = CuriosApi.getCuriosInventory(player).orElseThrow()
    // The isolated player never runs the normal login hook.
    inventory.loadDatapacks()
    for ((kind, item, wrong) in listOf(Triple("ring", ring, necklace), Triple("necklace", necklace, ring))) {
        val slot = SlotContext(kind, player, 0, false, true)
        check(inventory.getStacksHandler(kind).orElseThrow().slots > 0)
        check(CuriosApi.isStackValid(slot, item) && !CuriosApi.isStackValid(slot, wrong))
        inventory.setEquippedCurio(kind, 0, item.copy())
    }
    check(inventory.isEquipped(ring.item) && inventory.isEquipped(necklace.item))
    check(player.offhandItem.isEmpty)
}

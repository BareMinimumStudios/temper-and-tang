package com.bareminimumstudios.temperandtang.platform

import com.bareminimumstudios.temperandtang.content.JewelStat
import com.bareminimumstudios.temperandtang.content.JewelryBonuses
import com.bareminimumstudios.temperandtang.content.Lapidary
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import top.theillusivec4.curios.api.CurioAttributeModifiers
import top.theillusivec4.curios.api.CuriosApi
import top.theillusivec4.curios.api.SlotContext
import top.theillusivec4.curios.common.CuriosRegistry

internal fun applyJewelryStats(stack: ItemStack, kind: String, vararg stats: JewelStat) {
    val attributes = CurioAttributeModifiers.builder()
    for (stat in stats) attributes.add(stat.attribute, stat.modifier, kind)
    stack.set(CuriosRegistry.CURIO_ATTRIBUTE_MODIFIERS.get(), attributes.build())
}

internal fun jewelryModifiers(stack: ItemStack): List<AttributeModifier> =
    stack.get(CuriosRegistry.CURIO_ATTRIBUTE_MODIFIERS.get())?.modifiers()?.map { it.modifier() }.orEmpty()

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
            val modifiers = CuriosApi.getAttributeModifiers(slot, CuriosApi.getSlotId(slot), after)
            for ((attribute, modifier) in modifiers.entries()) {
                if (modifier.id() == CuriosApi.getSlotId(slot)) bonuses.add(kind, attribute, modifier)
            }
        }
    }
    bonuses.apply()
}

internal fun verifyJewelrySlots(player: Player, ring: ItemStack, necklace: ItemStack) {
    val inventory = CuriosApi.getCuriosInventory(player).orElseThrow()
    for ((kind, item, wrong) in listOf(Triple("ring", ring, necklace), Triple("necklace", necklace, ring))) {
        val slot = SlotContext(kind, player, 0, false, true)
        check(inventory.getStacksHandler(kind).orElseThrow().slots > 0)
        check(CuriosApi.isStackValid(slot, item) && !CuriosApi.isStackValid(slot, wrong))
        inventory.setEquippedCurio(kind, 0, item.copy())
    }
    check(inventory.isEquipped(ring.item) && inventory.isEquipped(necklace.item))
    check(player.offhandItem.isEmpty)
}

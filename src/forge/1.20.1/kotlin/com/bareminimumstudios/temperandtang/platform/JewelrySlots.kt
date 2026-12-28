package com.bareminimumstudios.temperandtang.platform
import com.bareminimumstudios.temperandtang.content.JewelryBonuses
import com.bareminimumstudios.temperandtang.content.Lapidary
import net.minecraft.world.entity.player.Player
import top.theillusivec4.curios.api.CuriosApi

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
            bonuses.add(kind,after)
        }
    }
    bonuses.apply()
}

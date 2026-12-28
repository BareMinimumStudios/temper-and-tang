package com.bareminimumstudios.temperandtang.platform
import com.bareminimumstudios.temperandtang.content.JewelryBonuses
import com.bareminimumstudios.temperandtang.content.Lapidary
import net.minecraft.world.entity.player.Player
import dev.emi.trinkets.api.TrinketsApi

internal fun refreshWornJewelry(player: Player, refreshLegacy: Boolean = true) {
    val bonuses = JewelryBonuses(player)
    val equipment = TrinketsApi.getTrinketComponent(player).orElse(null) ?: return
    for ((group, kind) in listOf("hand" to "ring", "chest" to "necklace")) {
        val slots = equipment.inventory[group]?.get(kind) ?: continue
        for (i in 0 until slots.containerSize) {
            val before = slots.getItem(i)
            val after = if (refreshLegacy) Lapidary.refreshLegacy(before) else before
            if (after !== before) slots.setItem(i, after)
            bonuses.add(kind,after)
        }
    }
    bonuses.apply()
}

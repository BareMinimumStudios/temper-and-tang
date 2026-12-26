package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.platform.jewelryModifiers
import net.minecraft.core.Holder
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

/** One bonus per attribute and accessory type. The slot API supplies the
 * effective modifier ID, which can differ from the one stored on the item. */
internal class JewelryBonuses(private val player: Player) {
    private val strongest = mutableMapOf<Pair<String, Holder<Attribute>>, AttributeModifier>()

    fun accepts(kind: String, stack: ItemStack): Boolean =
        !stack.isEmpty && jewelryModifiers(stack).singleOrNull()?.id() == TemperAndTang.id("$kind/gem")

    fun add(kind: String, attribute: Holder<Attribute>, modifier: AttributeModifier) {
        val key = kind to attribute
        val old = strongest[key]
        if (old == null) {
            strongest[key] = modifier
            return
        }
        val stronger = modifier.amount() > old.amount()
        if (stronger) strongest[key] = modifier
        // Original Trinkets shares an ID. Curios and Trinkets Updated use one per slot.
        if (modifier.id() != old.id()) {
            player.getAttribute(attribute)?.removeModifier(if (stronger) old.id() else modifier.id())
        }
    }

    fun apply() {
        for ((key, winner) in strongest) {
            val stat = player.getAttribute(key.second) ?: continue
            // Removing a duplicate can remove the shared ID or reveal a weaker piece.
            if (stat.getModifier(winner.id()) != winner) stat.addOrUpdateTransientModifier(winner)
        }
    }
}

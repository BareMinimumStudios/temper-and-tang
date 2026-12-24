package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.TemperAndTang
import net.minecraft.core.Holder
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.Enchantments

/** Leave loot, stored books, unrelated enchantments and previously enchanted gear alone. */
object WorkshopEnchantments {
    private val overlaps = mapOf(
        Finish.TEMPERED to Enchantments.UNBREAKING,
        Finish.KEEN to Enchantments.SHARPNESS,
        Finish.WEIGHTED to Enchantments.KNOCKBACK,
        Finish.OPTIMIZED to Enchantments.EFFICIENCY,
        Finish.PLATED to Enchantments.PROTECTION,
        Finish.CUSHIONED to Enchantments.FEATHER_FALLING
    )
    private val reserved = overlaps.values + listOf(Enchantments.FORTUNE, Enchantments.SILK_TOUCH, Enchantments.MENDING)

    fun applies(stack: ItemStack) = TemperAndTang.config.enabled.get() &&
        TemperAndTang.config.reserveTechniques.get() && GearSupport.supported(stack)

    fun reserved(enchantment: Holder<Enchantment>) = reserved.any { enchantment.`is`(it) }

    fun conflicts(stack: ItemStack, finish: Finish): Boolean {
        val key = overlaps[finish] ?: return false
        return applies(stack) && stack.enchantments.keySet().any { it.`is`(key) }
    }

    fun increases(base: ItemStack, result: ItemStack) = !result.isEmpty && applies(base) &&
        result.enchantments.keySet().any {
            reserved(it) && result.enchantments.getLevel(it) > base.enchantments.getLevel(it)
        }
}

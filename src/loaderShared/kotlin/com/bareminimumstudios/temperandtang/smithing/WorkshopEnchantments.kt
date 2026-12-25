package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.TemperAndTang
import net.minecraft.core.Holder
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.enchantment.ItemEnchantments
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
        Finish.CUSHIONED to Enchantments.FEATHER_FALLING,
        Finish.PRECISION_DRESSING to Enchantments.LOOTING,
        Finish.BEVELED_EDGE to Enchantments.SWEEPING_EDGE,
        Finish.HARDENED_POINT to Enchantments.BREACH,
        Finish.REFRACTORY_LINING to Enchantments.FIRE_PROTECTION,
        Finish.SHOCK_PADDING to Enchantments.BLAST_PROTECTION,
        Finish.ANGLED_PLATING to Enchantments.PROJECTILE_PROTECTION,
        Finish.SPIKED_PLATING to Enchantments.THORNS,
        Finish.DIVING_APPARATUS to Enchantments.RESPIRATION,
        Finish.DIVERS_VISOR to Enchantments.AQUA_AFFINITY,
        Finish.HYDRODYNAMIC_FINS to Enchantments.DEPTH_STRIDER,
        Finish.SILENT_STITCHING to Enchantments.SWIFT_SNEAK
    )
    private val reserved = overlaps.values + listOf(Enchantments.FORTUNE, Enchantments.SILK_TOUCH, Enchantments.MENDING)

    fun applies(stack: ItemStack) = TemperAndTang.config.enabled.get() &&
        TemperAndTang.config.reserveTechniques.get() && GearSupport.supported(stack)

    fun reserved(enchantment: Holder<Enchantment>) = reserved.any { enchantment.`is`(it) }

    fun conflicts(stack: ItemStack, finish: Finish): Boolean {
        val key = overlaps[finish] ?: return false
        return applies(stack) && stack.enchantments.keySet().any { it.`is`(key) }
    }

    fun rank(stack: ItemStack, finish: Finish): Int {
        if (!stack.has(DataComponents.CUSTOM_DATA) || !TemperAndTang.config.enabled.get()) return 0
        val entry = FinishProfile.read(Craftsmanship.root(stack)).firstOrNull { it.finish == finish } ?: return 0
        if (!WeaponFinishes.fits(stack, finish) || stack.enchantments.keySet().any { it.`is`(overlaps.getValue(finish)) }) return 0
        return entry.rank
    }

    // Give vanilla's equipment visitor a transient effect list. Damage predicates,
    // damage caps and retaliation wear still run against the original armor.
    fun armorEffects(original: ItemEnchantments?, stack: ItemStack, wearer: LivingEntity): ItemEnchantments? {
        if (!stack.has(DataComponents.CUSTOM_DATA) || !TemperAndTang.config.enabled.get()) return original
        val treatment = FinishProfile.read(Craftsmanship.root(stack)).firstOrNull { it.finish.slot == FinishSlot.TREATMENT } ?: return original
        when (treatment.finish) {
            Finish.REFRACTORY_LINING, Finish.SHOCK_PADDING, Finish.ANGLED_PLATING, Finish.SPIKED_PLATING -> Unit
            else -> return original
        }
        if (!GearSupport.armor(stack)) return original
        val registry = wearer.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
        val effect = registry.get(overlaps.getValue(treatment.finish)).orElse(null) ?: return original
        val current = original ?: ItemEnchantments.EMPTY
        if (current.getLevel(effect) > 0) return original
        return ItemEnchantments.Mutable(current).apply { set(effect, treatment.rank) }.toImmutable()
    }

    fun increases(base: ItemStack, result: ItemStack) = !result.isEmpty && applies(base) &&
        result.enchantments.keySet().any {
            reserved(it) && result.enchantments.getLevel(it) > base.enchantments.getLevel(it)
        }
}

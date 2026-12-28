package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.TemperAndTang
import net.minecraft.core.Holder
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.EquipmentSlot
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
        Finish.SILENT_STITCHING to Enchantments.SWIFT_SNEAK,
        Finish.INSULATED_SOLES to Enchantments.FROST_WALKER,
        Finish.REINFORCED_TREADS to Enchantments.SOUL_SPEED,
        Finish.REBOUND_HEAD to Enchantments.WIND_BURST,
        Finish.RATCHET_LOCK to Enchantments.QUICK_CHARGE
    )
    private val reserved = overlaps.values + listOf(Enchantments.FORTUNE, Enchantments.SILK_TOUCH, Enchantments.MENDING)

    fun applies(stack: ItemStack) = TemperAndTang.config.enabled.get() &&
        TemperAndTang.config.reserveTechniques.get() && WeaponFinishes.accepts(stack)

    fun reserved(enchantment: Holder<Enchantment>) = reserved.any { enchantment.`is`(it) }

    fun reservedFor(stack: ItemStack, enchantment: Holder<Enchantment>) =
        enchantment.`is`(Enchantments.QUICK_CHARGE) || (reserved(enchantment) && GearSupport.supported(stack))

    fun conflicts(stack: ItemStack, finish: Finish): Boolean {
        val key = overlaps[finish] ?: return false
        return stack.enchantments.keySet().any {
            (it.`is`(key) && (applies(stack) || finish in fittedEffects || finish == Finish.RATCHET_LOCK)) ||
                (finish == Finish.INSULATED_SOLES && it.`is`(Enchantments.DEPTH_STRIDER))
        }
    }

    fun rank(stack: ItemStack, finish: Finish): Int {
        if (!stack.has(DataComponents.CUSTOM_DATA) || !TemperAndTang.config.enabled.get()) return 0
        val entry = FinishProfile.read(Craftsmanship.root(stack)).firstOrNull { it.finish == finish } ?: return 0
        if (!WeaponFinishes.fits(stack, finish) || stack.enchantments.keySet().any { it.`is`(overlaps.getValue(finish)) }) return 0
        return entry.rank
    }

    private val fittedEffects = setOf(Finish.INSULATED_SOLES, Finish.REINFORCED_TREADS, Finish.REBOUND_HEAD)

    // Give vanilla's equipment visitor a transient effect list. Damage predicates,
    // damage caps and retaliation wear still run against the original armor.
    fun equipmentEffects(original: ItemEnchantments?, stack: ItemStack, slot: EquipmentSlot, wearer: LivingEntity): ItemEnchantments? {
        if (!stack.has(DataComponents.CUSTOM_DATA) || !TemperAndTang.config.enabled.get()) return original
        if (slot == EquipmentSlot.OFFHAND) return original
        val entries = FinishProfile.read(Craftsmanship.root(stack))
        var result = original ?: ItemEnchantments.EMPTY
        for (entry in entries) {
            val finish = entry.finish
            when (finish) {
                Finish.REFRACTORY_LINING, Finish.SHOCK_PADDING, Finish.ANGLED_PLATING, Finish.SPIKED_PLATING ->
                    if (!GearSupport.armor(stack)) continue
                Finish.INSULATED_SOLES, Finish.REINFORCED_TREADS -> if (slot != EquipmentSlot.FEET) continue
                Finish.REBOUND_HEAD -> if (slot != EquipmentSlot.MAINHAND) continue
                else -> continue
            }
            if (!WeaponFinishes.fits(stack, finish)) continue
            if (finish == Finish.INSULATED_SOLES && result.keySet().any { it.`is`(Enchantments.DEPTH_STRIDER) }) continue
            val registry = wearer.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            val effect = registry.get(overlaps.getValue(finish)).orElse(null) ?: continue
            if (result.getLevel(effect) > 0) continue
            result = ItemEnchantments.Mutable(result).apply { set(effect, entry.rank) }.toImmutable()
        }
        return if (result === ItemEnchantments.EMPTY) original else result
    }

    fun increases(base: ItemStack, result: ItemStack) = !result.isEmpty && applies(base) &&
        result.enchantments.keySet().any {
            reservedFor(base, it) && result.enchantments.getLevel(it) > base.enchantments.getLevel(it)
        }
}

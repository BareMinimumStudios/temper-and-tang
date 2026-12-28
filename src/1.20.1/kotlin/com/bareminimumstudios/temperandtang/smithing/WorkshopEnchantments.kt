package com.bareminimumstudios.temperandtang.smithing
import com.bareminimumstudios.temperandtang.legacy.*

import com.bareminimumstudios.temperandtang.TemperAndTang
import net.minecraft.core.Holder
import com.bareminimumstudios.temperandtang.legacy.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.Enchantments

/** Leave loot, stored books, unrelated enchantments and previously enchanted gear alone. */
object WorkshopEnchantments {
    private val overlaps = mapOf(
        Finish.TEMPERED to Enchantments.UNBREAKING,
        Finish.KEEN to Enchantments.SHARPNESS,
        Finish.WEIGHTED to Enchantments.KNOCKBACK,
        Finish.OPTIMIZED to Enchantments.BLOCK_EFFICIENCY,
        Finish.PLATED to Enchantments.ALL_DAMAGE_PROTECTION,
        Finish.CUSHIONED to Enchantments.FALL_PROTECTION,
        Finish.PRECISION_DRESSING to Enchantments.MOB_LOOTING,
        Finish.BEVELED_EDGE to Enchantments.SWEEPING_EDGE,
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
        Finish.RATCHET_LOCK to Enchantments.QUICK_CHARGE
    )
    private val reserved = overlaps.values + listOf(Enchantments.BLOCK_FORTUNE, Enchantments.SILK_TOUCH, Enchantments.MENDING)

    fun applies(stack: ItemStack) = TemperAndTang.config.enabled.get() &&
        TemperAndTang.config.reserveTechniques.get() && WeaponFinishes.accepts(stack)

    fun reservedFor(stack:ItemStack,enchantment:Enchantment) =
        enchantment == Enchantments.QUICK_CHARGE || (enchantment in reserved && GearSupport.supported(stack))

    fun conflicts(stack:ItemStack,finish:Finish):Boolean {
        val key=overlaps[finish] ?: return false
        return EnchantmentHelper.getEnchantments(stack).keys.any {
            (it == key && (applies(stack) || finish in setOf(Finish.INSULATED_SOLES,Finish.REINFORCED_TREADS,Finish.RATCHET_LOCK))) ||
                (finish==Finish.INSULATED_SOLES && it==Enchantments.DEPTH_STRIDER)
        }
    }
    fun techniqueLevel(effect:Enchantment,stack:ItemStack):Int {
        if (!stack.has(DataComponents.CUSTOM_DATA)) return 0
        if (effect == Enchantments.SILK_TOUCH && MiningEdge.active(stack) == MiningEdge.DELICATE) return 1
        val finish = overlaps.entries.firstOrNull { it.value == effect }?.key ?: return 0
        when (finish) {
            Finish.PRECISION_DRESSING, Finish.BEVELED_EDGE, Finish.DIVING_APPARATUS, Finish.DIVERS_VISOR,
            Finish.HYDRODYNAMIC_FINS, Finish.SILENT_STITCHING, Finish.INSULATED_SOLES, Finish.REINFORCED_TREADS -> Unit
            else -> return 0
        }
        return rank(stack,finish)
    }
    fun rank(stack:ItemStack,finish:Finish):Int {
        if (!stack.has(DataComponents.CUSTOM_DATA) || !TemperAndTang.config.enabled.get()) return 0
        val entry=FinishProfile.read(Craftsmanship.root(stack)).firstOrNull {it.finish==finish} ?: return 0
        if (!WeaponFinishes.fits(stack,finish) || overlaps[finish] in EnchantmentHelper.getEnchantments(stack)) return 0
        return entry.rank
    }
    fun increases(base:ItemStack,result:ItemStack):Boolean {
        if (result.isEmpty || !applies(base)) return false
        val previous=EnchantmentHelper.getEnchantments(base)
        return EnchantmentHelper.getEnchantments(result).any { (key,value) ->
            reservedFor(base,key) && value>(previous[key]?:0)
        }
    }
}

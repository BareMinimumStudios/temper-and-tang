package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.bareminimumstudios.temperandtang.platform.isMiningTool
import net.minecraft.core.registries.Registries
import net.minecraft.tags.TagKey
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import kotlin.math.roundToInt

/** Flint can dress a dulled edge. Deep damage needs stock from the actual tier of the item. */
object Maintenance {
    private val tags = ForgeMaterial.entries.filter { it != ForgeMaterial.NEUTRAL }.associateWith {
        val path = if (it == ForgeMaterial.DIAMOND) "gems/diamond" else "ingots/" + it.key
        TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path))
    }
    fun material(gear: ItemStack) = CraftMaterials.recorded(gear).takeUnless { it == ForgeMaterial.NEUTRAL }
        ?: CraftMaterials.identify(gear)

    fun sample(metal: ForgeMaterial) = when (metal) {
        ForgeMaterial.IRON -> Items.IRON_INGOT
        ForgeMaterial.GOLD -> Items.GOLD_INGOT
        ForgeMaterial.COPPER -> Items.COPPER_INGOT
        ForgeMaterial.DIAMOND -> Items.DIAMOND
        ForgeMaterial.NETHERITE -> Items.NETHERITE_INGOT
        ForgeMaterial.NEUTRAL -> Items.AIR
        else -> TemperContent.item(metal.key + "_ingot")
    }

    internal fun stock(item: ItemStack): ForgeMaterial? {
        if (item.isEmpty || !ItemStack.isSameItemSameComponents(item, ItemStack(item.item))) return null
        return tags.entries.firstOrNull { (metal, tag) -> item.item == sample(metal) || item.`is`(tag) }?.key
    }

    private val oil = ResourceLocation.fromNamespaceAndPath("rootandremedy", "pressed_oil")
    private fun pressedOil(stack: ItemStack) =
        net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.item) == oil

    fun accepts(item: ItemStack) = item.item == Items.FLINT || pressedOil(item) || stock(item) != null

    fun problem(gear: ItemStack, supply: ItemStack): String? {
        if (!GearSupport.supported(gear) || ThermalState.pending(gear)) return "invalid_weapon"
        if (gear.damageValue <= 0) return "unworn"
        if (pressedOil(supply)) {
            // This is preventive care, never a replacement for matching stock or combat oil.
            if (gear.damageValue > gear.maxDamage / 6) return "deep_wear"
        } else if (supply.item == Items.FLINT) {
            if (GearSupport.ranged(gear) || !(gear.isMiningTool() || GearSupport.weapon(gear))) return "no_edge"
            if (gear.damageValue > gear.maxDamage / 6) return "deep_wear"
        } else if (stock(supply) != material(gear)) return "metal"
        return null
    }

    fun repair(gear: ItemStack, supply: ItemStack, score: Double): ItemStack {
        if (!score.isFinite() || score !in 0.0..1.0 || problem(gear, supply) != null) return ItemStack.EMPTY
        val fraction = when {
            pressedOil(supply) -> .05 + .10 * score
            supply.item == Items.FLINT -> .05 + .075 * score
            else -> .2 + .2 * score
        }
        val restored = (gear.maxDamage * fraction).roundToInt().coerceAtLeast(1)
        return gear.copy().also { it.damageValue = (gear.damageValue - restored).coerceAtLeast(0) }
    }
}

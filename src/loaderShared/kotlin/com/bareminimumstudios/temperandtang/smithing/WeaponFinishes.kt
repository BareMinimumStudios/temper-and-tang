package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.platform.armorSlot
import com.bareminimumstudios.temperandtang.platform.isMiningTool
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.Items
import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.api.TemperAndTangApi
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.TranslatableContents
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.item.component.ItemLore

object WeaponFinishes {
    private const val ROOT = "temperandtang"
    fun accepts(stack:ItemStack)=GearSupport.supported(stack)
    fun supply(finish: Finish) = when (finish) {
        Finish.CUSHIONED -> ItemStack(Items.LEATHER)
        Finish.OPTIMIZED -> Lapidary.Cut("lapis", 0, 4, perfect = 4).stack()
        else -> ItemStack(TemperContent.item(finish.supply))
    }

    fun ingredient(stack: ItemStack): Finish? {
        if (stack.isEmpty) return null
        return when {
            stack.item == Items.LEATHER -> Finish.CUSHIONED
            stack.item == TemperContent.item("steel_nugget") -> Finish.PLATED
            stack.item == TemperContent.item("cut_lapis") -> Finish.OPTIMIZED.takeIf { Lapidary.read(stack)?.done == true }
            else -> Finish.basicFinishes.firstOrNull { stack.`is`(TemperAndTangApi.finishingMaterialTag(it.key)) }
        }
    }

    fun step(gear: ItemStack, finish: Finish): FinishStep? {
        val previous = FinishProfile.read(Craftsmanship.root(gear)).firstOrNull { it.finish == finish }
        val rank = (previous?.rank ?: 0) + 1
        return if (rank > finish.ranks) null else FinishStep(finish, rank)
    }

    internal fun fits(gear: ItemStack, finish: Finish) = when (finish) {
        Finish.KEEN, Finish.WEIGHTED -> GearSupport.weapon(gear)
        Finish.LIGHTENED -> GearSupport.weapon(gear) || GearSupport.armor(gear)
        Finish.OPTIMIZED -> gear.isMiningTool()
        Finish.PLATED -> GearSupport.armor(gear)
        Finish.CUSHIONED -> gear.armorSlot() == EquipmentSlot.FEET
        Finish.TEMPERED -> true
    }

    fun problem(gear: ItemStack, supply: ItemStack, step: FinishStep, level: Int): String? {
        val finish = step.finish
        if (!accepts(gear) || ThermalState.pending(gear) || !fits(gear, finish) || ingredient(supply) != finish) return "invalid_weapon"
        if (WorkshopEnchantments.conflicts(gear, finish)) return "overlap"
        val current = FinishProfile.read(Craftsmanship.root(gear)).firstOrNull { it.finish.slot == finish.slot }
        if (finish.slot == FinishSlot.GEOMETRY && MiningEdge.read(gear) != null) return "occupied"
        if (current != null && current.finish != finish && !TemperAndTang.config.allowRefinishing.get()) return "occupied"
        if (step != step(gear, finish)) return "occupied"
        val grade = step.quality
        if (grade != null && (Craftsmanship.grade(gear)?.ordinal ?: -1) < grade.ordinal) return "quality"
        if (level < step.level) return "mastery"
        if (finish == Finish.OPTIMIZED && (Lapidary.read(supply)?.grade ?: 0) < step.rank) return "lapis"
        return null
    }

    fun apply(gear: ItemStack, supply: ItemStack, level: Int, accuracy: Double): ItemStack {
        val finish = ingredient(supply) ?: return ItemStack.EMPTY
        val step = step(gear, finish) ?: return ItemStack.EMPTY
        if (!step.qualifies(accuracy) || problem(gear, supply, step, level) != null) return ItemStack.EMPTY
        return preview(gear, finish, accuracy, step.rank)
    }

    fun preview(input: ItemStack, finish: Finish, precision: Double = 1.0, rank: Int = 1): ItemStack {
        if (!accepts(input) || ThermalState.pending(input) || !fits(input, finish)) return ItemStack.EMPTY
        val custom = input.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
        val prior = custom.compoundOrEmpty(ROOT)
        val existing = FinishProfile.read(prior).firstOrNull { it.finish.slot == finish.slot }
        if (existing != null && existing.finish != finish && !TemperAndTang.config.allowRefinishing.get()) return ItemStack.EMPTY
        if (finish.slot == FinishSlot.GEOMETRY && MiningEdge.read(input) != null) return ItemStack.EMPTY
        if (step(input, finish)?.rank != rank) return ItemStack.EMPTY
        val result=input.copy()
        val mark=prior.copy()
        val base=if(prior.contains("origin_durability"))prior.intOrZero("origin_durability") else if(prior.contains("base_durability"))prior.intOrZero("base_durability") else input.getOrDefault(DataComponents.MAX_DAMAGE,input.maxDamage)
        FinishProfile.write(mark, AppliedFinish(finish, precision.takeIf { it.isFinite() }?.coerceIn(0.0, 1.0) ?: 0.0, rank))
        mark.putInt("origin_durability",base);mark.putInt("base_durability",base);mark.putInt("version",3)
        custom.put(ROOT,mark);result.set(DataComponents.CUSTOM_DATA,CustomData.of(custom))
        val rebuilt=GearStats.rebuild(result)
        if(rebuilt.isEmpty)return rebuilt
        val lore = input.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().filterNot {
            (it.contents as? TranslatableContents)?.key?.startsWith("temperandtang.finish.") == true
        }.toMutableList()
        FinishProfile.read(mark).forEach { lore.add(Component.translatable("temperandtang.finish." + it.finish.key)) }
        rebuilt.set(DataComponents.LORE, ItemLore(lore))
        return rebuilt
    }
}

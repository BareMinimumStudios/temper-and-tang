package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.intOrZero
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
    fun ingredient(stack: ItemStack): Finish? = Finish.entries.firstOrNull {
        stack.`is`(TemperAndTangApi.finishingMaterialTag(it.key))
    }
    fun preview(input: ItemStack, finish: Finish, precision:Double=1.0): ItemStack {
        if (!accepts(input) || ThermalState.pending(input)) return ItemStack.EMPTY
        val custom = input.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
        val prior = custom.compoundOrEmpty(ROOT)
        val existing = FinishProfile.read(prior).firstOrNull { it.finish.slot == finish.slot }
        if (existing != null && (existing.finish == finish || !TemperAndTang.config.allowRefinishing.get())) return ItemStack.EMPTY
        if (finish.slot == FinishSlot.GEOMETRY && MiningEdge.read(input) != null) return ItemStack.EMPTY
        if(finish in listOf(Finish.KEEN,Finish.WEIGHTED) && !GearSupport.weapon(input))return ItemStack.EMPTY
        if(finish==Finish.LIGHTENED && !GearSupport.weapon(input) && !GearSupport.armor(input))return ItemStack.EMPTY
        val result=input.copy()
        val mark=prior.copy()
        val base=if(prior.contains("origin_durability"))prior.intOrZero("origin_durability") else if(prior.contains("base_durability"))prior.intOrZero("base_durability") else input.getOrDefault(DataComponents.MAX_DAMAGE,input.maxDamage)
        FinishProfile.write(mark, AppliedFinish(finish, precision.takeIf { it.isFinite() }?.coerceIn(0.0, 1.0) ?: 0.0))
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

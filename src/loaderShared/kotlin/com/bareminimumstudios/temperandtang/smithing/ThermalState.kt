package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.platform.decodeStack
import com.bareminimumstudios.temperandtang.platform.encodeStack

import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.keys
import com.bareminimumstudios.temperandtang.platform.longOrZero

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.content.TemperContent
import net.minecraft.core.HolderLookup
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.level.Level

object ThermalState {
    fun data(stack: ItemStack): CompoundTag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().compoundOrEmpty("temperandtang").compoundOrEmpty("thermal")
    private fun update(stack: ItemStack, edit: (CompoundTag) -> Unit) {
        val all = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
        val root = all.compoundOrEmpty("temperandtang")
        val thermal = root.compoundOrEmpty("thermal")
        edit(thermal)
        root.put("thermal", thermal)
        all.put("temperandtang", root)
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(all))
    }
    fun blank(stack: ItemStack) = !stack.isEmpty && stack.item == TemperContent.item("unquenched_weapon")
    fun pending(stack: ItemStack): Boolean = blank(stack) || (stack.has(DataComponents.CUSTOM_DATA) && data(stack).longOrZero("hot_until") > 0)
    fun hot(stack: ItemStack, level: Level): Boolean {
        if (stack.isEmpty || !stack.has(DataComponents.CUSTOM_DATA)) return false
        val until = data(stack).longOrZero("hot_until")
        if (until > 0) return level.gameTime < until
        return false
    }
    fun heated(stack:ItemStack,level:Level):ItemStack=stack.copy().also {result->
        update(result) {it.putInt("version",1);it.putLong("hot_until",level.gameTime+TemperAndTang.config.workingHeatTicks.get());it.putString("stage","hot")}
    }
    fun normalize(stack: ItemStack, level: Level): ItemStack =
        if (stack.has(DataComponents.CUSTOM_DATA)) normalize(stack, level, data(stack)) else stack

    fun normalize(stack: ItemStack, level: Level, thermal: CompoundTag): ItemStack {
        val until = thermal.longOrZero("hot_until")
        return if ((until > 0 && until <= level.gameTime) || (until <= 0 && !blank(stack) && !thermal.isEmpty))
            airCooled(stack, level)
        else stack
    }

    fun airCooled(stack: ItemStack, level: Level): ItemStack {
        val result = stack.copy()
        if (blank(result)) {
            update(result) { it.remove("hot_until"); it.putString("stage", "unquenched") }
        } else {
            val all = result.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return result
            val root = all.compoundOrEmpty("temperandtang")
            if (!root.contains("thermal")) return result
            root.remove("thermal")
            if (root.isEmpty) all.remove("temperandtang") else all.put("temperandtang", root)
            if (all.isEmpty) result.remove(DataComponents.CUSTOM_DATA)
            else result.set(DataComponents.CUSTOM_DATA, CustomData.of(all))
        }
        return result
    }
    fun unquenched(weapon: ItemStack, level: Level) = heated(workpiece(weapon, level.registryAccess()), level)

    fun workpiece(weapon: ItemStack, registries: HolderLookup.Provider): ItemStack {
        val result = ItemStack(TemperContent.item("unquenched_weapon"), 1)
        update(result) { it.put("weapon", weapon.encodeStack(registries)); it.putString("stage", "unquenched") }
        result.set(DataComponents.ITEM_NAME, Component.translatable("item.temperandtang.unquenched_name", weapon.hoverName))
        return result
    }
    fun quenched(stack: ItemStack, level: Level): ItemStack {
        if (blank(stack)) {
            val saved = data(stack).compoundOrEmpty("weapon")
            val result = decodeStack(level.registryAccess(), saved)
            if (result.isEmpty || result.count != 1 || !WorkshopPlans.basicWeapon(result)) return ItemStack.EMPTY
            stack.get(DataComponents.CUSTOM_NAME)?.let { result.set(DataComponents.CUSTOM_NAME, it.copy()) }
            val foreign = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
            val base = result.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
            foreign.keys().filter { it != "temperandtang" }.forEach { base.put(it, foreign.get(it)!!.copy()) }
            if (!base.isEmpty) result.set(DataComponents.CUSTOM_DATA, CustomData.of(base))
            return airCooled(result,level)
        }
        return airCooled(stack, level)
    }
}

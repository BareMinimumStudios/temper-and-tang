package com.bareminimumstudios.temperandtang.smithing

import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity

/** Loader hooks honor ordinary furnace fuels; alloy carbon remains a separate recipe ingredient. */
object WorkshopFuel {
    var burnTime:(ItemStack)->Int={AbstractFurnaceBlockEntity.getFuel()[it.item]?:0}
    var remainder:(ItemStack)->ItemStack={if(it.item.hasCraftingRemainingItem())ItemStack(it.item.craftingRemainingItem!!)else ItemStack.EMPTY}
    fun accepts(stack:ItemStack)=!stack.isEmpty && burnTime(stack)>0
    fun burnTime(stack: ItemStack, level: Level, pos: BlockPos): Int = burnTime(stack)
}

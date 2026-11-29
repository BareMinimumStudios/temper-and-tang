package com.bareminimumstudios.temperandtang.smithing

import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.FurnaceBlockEntity
import net.minecraft.world.level.storage.loot.LootContext
import net.minecraft.world.level.storage.loot.LootParams
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt
import net.minecraft.world.phys.Vec3

/** Loader hooks honor ordinary furnace fuels; alloy carbon remains a separate recipe ingredient. */
object WorkshopFuel {
    private fun burnTime(stack: ItemStack, level: Level, pos: BlockPos): Int {
        val server = level as? ServerLevel ?: return 0
        if (!accepts(stack)) return 0
        val block = server.getBlockState(pos)
        val container = FurnaceBlockEntity(pos, Blocks.FURNACE.defaultBlockState())
        val params = LootParams.Builder(server)
            .withParameter(LootContextParams.BLOCK_STATE, block)
            .withParameter(LootContextParams.BLOCK_ENTITY, container)
            .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
            .withParameter(LootContextParams.CONTAINER, container)
            .create(LootContextParamSets.CONTAINER_PROCESS)
        return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, { it.burnTime() }, LootContext.Builder(params).create(java.util.Optional.empty()), 0)
    }
    fun remainder(stack: ItemStack): ItemStack = stack.item.craftingRemainder?.create() ?: ItemStack.EMPTY
    fun accepts(stack: ItemStack) = !stack.isEmpty && stack.has(DataComponents.COOKING_FUEL)
    fun cost(stack:ItemStack,ticks:Int,level:Level,pos:BlockPos):Int {val burn=burnTime(stack,level,pos);return if(burn<=0)0 else ((ticks.toLong()+burn-1)/burn).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()}
    fun sufficient(stack:ItemStack,ticks:Int,level:Level,pos:BlockPos)=cost(stack,ticks,level,pos).let { it > 0 && stack.count >= it }
    fun spend(stack:ItemStack,ticks:Int,level:Level,pos:BlockPos):ItemStack {
        require(sufficient(stack,ticks,level,pos))
        val count=cost(stack,ticks,level,pos);val rest=remainder(stack)
        // Container fuels are nonstackable in ordinary gameplay. Reject ambiguous custom stacks rather than lose containers.
        require(rest.isEmpty || stack.count==1 && count==1)
        return if(rest.isEmpty)stack.copy().also {it.shrink(count)} else rest
    }
}

package com.bareminimumstudios.temperandtang.content

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.InteractionHand
import net.minecraft.world.ItemInteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult

class LapidaryBench(properties: BlockBehaviour.Properties) : Block(properties) {
    override fun useItemOn(
        stack: ItemStack, state: BlockState, level: Level, pos: BlockPos, player: Player,
        hand: InteractionHand, hit: BlockHitResult
    ): ItemInteractionResult {
        if (hit.direction == Direction.UP && Lapidary.use(level, pos, player, hand, hit)) return ItemInteractionResult.SUCCESS
        return super.useItemOn(stack, state, level, pos, player, hand, hit)
    }
}

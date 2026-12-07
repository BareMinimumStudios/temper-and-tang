package com.bareminimumstudios.temperandtang.content

import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.phys.BlockHitResult

object QuenchWater {
    fun filled(stack: ItemStack): Boolean = stack.`is`(Items.WATER_BUCKET) || stack.item == TemperContent.item("water_pail")

    fun remainder(stack: ItemStack): ItemStack =
        if (stack.`is`(Items.WATER_BUCKET)) ItemStack(Items.BUCKET) else ItemStack.EMPTY

    fun fill(level: Level, player: Player, hit: BlockHitResult, stack: ItemStack): ItemStack? {
        val pos = hit.blockPos
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.direction, stack)) return null
        if (!level.getBlockState(pos).`is`(Blocks.WATER) || !level.getFluidState(pos).isSource) return null
        if (!level.isClientSide) {
            if (!level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())) return null
            level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1f, 1f)
        }
        return ItemStack(TemperContent.item("water_pail"))
    }
}

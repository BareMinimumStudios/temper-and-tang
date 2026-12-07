package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.platform.workshopMessage
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.properties.IntegerProperty

internal object BarrelWater {
    const val CAPACITY = 2
    val LEVEL: IntegerProperty = IntegerProperty.create("water_level", 0, CAPACITY)

    fun charges(level: Level, pos: BlockPos): Int =
        level.getBlockState(pos).getOptionalValue(LEVEL).orElse(0)

    private fun amount(stack: ItemStack): Int = when {
        stack.`is`(Items.WATER_BUCKET) -> CAPACITY
        stack.item == TemperContent.item("water_pail") -> 1
        else -> 0
    }

    fun canFill(stack: ItemStack): Boolean = amount(stack) > 0

    fun fill(level: Level, pos: BlockPos, player: Player, hand: InteractionHand): Boolean {
        val stack = player.getItemInHand(hand)
        val incoming = amount(stack)
        if (incoming == 0) return false
        if (level.isClientSide || player.isSpectator || !level.mayInteract(player, pos)) return true
        val current = charges(level, pos)
        if (current + incoming > CAPACITY) {
            player.workshopMessage(Component.translatable("temperandtang.barrel.no_room"), true)
            return true
        }
        if (set(level, pos, current + incoming)) {
            if (!player.isCreative) player.setItemInHand(hand, QuenchWater.remainder(stack))
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1f, 1f)
        }
        return true
    }

    fun spend(level: Level, pos: BlockPos): Boolean {
        val current = charges(level, pos)
        return current > 0 && set(level, pos, current - 1)
    }

    private fun set(level: Level, pos: BlockPos, value: Int): Boolean {
        val state = level.getBlockState(pos)
        return state.hasProperty(LEVEL) && level.setBlockAndUpdate(pos, state.setValue(LEVEL, value))
    }
}

package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.platform.workshopMessage
import com.bareminimumstudios.temperandtang.smithing.ThermalState
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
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

    fun pour(level: Level, pos: BlockPos, player: Player, stack: ItemStack): ItemStack {
        val incoming = amount(stack)
        if (incoming == 0 || stack.count != 1 || level.isClientSide || player.isSpectator || !level.mayInteract(player, pos)) return stack
        val current = charges(level, pos)
        if (current >= CAPACITY) {
            player.workshopMessage(Component.translatable("temperandtang.barrel.no_room"), true)
            return stack
        }
        if (!set(level, pos, (current + incoming).coerceAtMost(CAPACITY))) return stack
        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1f, 1f)
        return if (player.isCreative) stack else QuenchWater.remainder(stack)
    }

    // Closed troughs need just one wake-up. An earlier scheduled tick can belong
    // to a previous batch at this position, so always check the stored deadline.
    fun resumeClosed(trough: WorkshopSupply) {
        val level = trough.level as? ServerLevel ?: return
        if (trough.quenchOpen || trough.quenchUntil <= 0L) return
        val left = trough.quenchUntil - level.gameTime
        if (left > 0L) {
            level.scheduleTick(trough.blockPos, trough.blockState.block, left.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
        } else if (finishDue(trough)) {
            trough.publish()
        }
    }

    fun finishDue(trough: WorkshopSupply): Boolean {
        val level = trough.level as? ServerLevel ?: return false
        if (trough.quenchUntil !in 1L..level.gameTime) return false
        val stock = trough.bench["stock"] ?: return false
        val cold = ThermalState.quenched(stock, level)
        if (cold.isEmpty) return false
        trough.bench["stock"] = cold
        trough.quenchUntil = -1L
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

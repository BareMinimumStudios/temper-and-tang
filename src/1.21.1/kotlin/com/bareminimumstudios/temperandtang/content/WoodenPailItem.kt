package com.bareminimumstudios.temperandtang.content

import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.phys.HitResult

class WoodenPailItem(properties: Properties) : Item(properties) {
    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val empty = player.getItemInHand(hand)
        val hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY)
        if (hit.type != HitResult.Type.BLOCK) return InteractionResultHolder.pass(empty)
        val filled = QuenchWater.fill(level, player, hit, empty) ?: return InteractionResultHolder.fail(empty)
        return InteractionResultHolder.sidedSuccess(filled, level.isClientSide)
    }
}

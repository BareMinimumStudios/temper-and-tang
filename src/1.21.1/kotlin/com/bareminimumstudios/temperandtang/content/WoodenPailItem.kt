package com.bareminimumstudios.temperandtang.content

import net.minecraft.world.entity.LivingEntity
import net.minecraft.network.chat.Component
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.MilkBucketItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.phys.HitResult

class WoodenPailItem(properties: Properties) : Item(properties) {
    override fun interactLivingEntity(stack: ItemStack, player: Player, target: LivingEntity, hand: InteractionHand): InteractionResult =
        QuenchWater.milk(player.level(), player, target, hand)

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val empty = player.getItemInHand(hand)
        val hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY)
        if (hit.type != HitResult.Type.BLOCK) return InteractionResultHolder.pass(empty)
        val filled = QuenchWater.fill(level, player, hit, empty) ?: return InteractionResultHolder.fail(empty)
        return InteractionResultHolder.sidedSuccess(filled, level.isClientSide)
    }
}


class FilledPailItem(properties: Properties) : Item(properties) {
    override fun getName(stack: ItemStack): Component {
        if (stack.item == TemperContent.item("fluid_pail")) {
            val bucket = QuenchWater.bucket(stack)
            if (bucket != null) return Component.translatable("item.temperandtang.fluid_pail.named", ItemStack(bucket).hoverName)
        }
        return super.getName(stack)
    }
    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val stack = player.getItemInHand(hand)
        val hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE)
        if (hit.type != HitResult.Type.BLOCK) return InteractionResultHolder.pass(stack)
        if (level.isClientSide) return InteractionResultHolder.success(stack)
        return if (QuenchWater.pour(level, player, hit, stack)) InteractionResultHolder.consume(ItemStack.EMPTY)
        else InteractionResultHolder.fail(stack)
    }
}

fun milkPail(properties: Item.Properties): Item = object : MilkBucketItem(properties) {
    override fun finishUsingItem(stack: ItemStack, level: Level, entity: LivingEntity): ItemStack {
        super.finishUsingItem(stack, level, entity)
        return stack
    }
}

package com.bareminimumstudios.temperandtang.content

import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.Items
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemUtils
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.phys.HitResult

class WoodenPailItem(properties: Properties) : PailItem(properties) {
    override fun interactLivingEntity(stack: ItemStack, player: Player, target: LivingEntity, hand: InteractionHand): InteractionResult =
        QuenchWater.milk(player.level(), player, target, hand)

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY)
        if (hit.type != HitResult.Type.BLOCK) return InteractionResult.PASS
        val empty = player.getItemInHand(hand)
        val filled = QuenchWater.fill(level, player, hit, empty) ?: return InteractionResult.FAIL
        if (level.isClientSide) return InteractionResult.SUCCESS
        return InteractionResult.SUCCESS.heldItemTransformedTo(ItemUtils.createFilledResult(empty, player, filled))
    }
}


class FilledPailItem(properties: Properties) : PailItem(properties) {
    override fun getName(stack: ItemStack): Component {
        if (stack.item == TemperContent.item("fluid_pail")) {
            val bucket = QuenchWater.bucket(stack)
            if (bucket != null) return Component.translatable("item.temperandtang.fluid_pail.named", ItemStack(bucket).hoverName)
        }
        return super.getName(stack)
    }
    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE)
        if (hit.type != HitResult.Type.BLOCK) return InteractionResult.PASS
        if (level.isClientSide) return InteractionResult.SUCCESS
        val stack = player.getItemInHand(hand)
        return if (QuenchWater.pour(level, player, hit, stack))
            InteractionResult.SUCCESS.heldItemTransformedTo(if (player.isCreative) stack else PailWear.emptyAfterUse(stack))
        else InteractionResult.FAIL
    }
}

fun milkPail(properties: Item.Properties): Item = object : PailItem(properties.component(
    DataComponents.CONSUMABLE,
    checkNotNull(Items.MILK_BUCKET.components().get(DataComponents.CONSUMABLE))
)) {
    override fun finishUsingItem(stack: ItemStack, level: Level, entity: LivingEntity): ItemStack {
        val remainder = PailWear.emptyAfterUse(stack)
        super.finishUsingItem(stack, level, entity)
        return if (entity is Player && entity.isCreative) stack else remainder
    }
}

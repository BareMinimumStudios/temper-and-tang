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
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.phys.HitResult

class WoodenPailItem(properties: Properties) : Item(properties) {
    override fun interactLivingEntity(stack: ItemStack, player: Player, target: LivingEntity, hand: InteractionHand): InteractionResult =
        QuenchWater.milk(player.level(), player, target, hand)

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY)
        if (hit.type != HitResult.Type.BLOCK) return InteractionResult.PASS
        val filled = QuenchWater.fill(level, player, hit, player.getItemInHand(hand)) ?: return InteractionResult.FAIL
        return InteractionResult.SUCCESS.heldItemTransformedTo(filled)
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
    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE)
        if (hit.type != HitResult.Type.BLOCK) return InteractionResult.PASS
        if (level.isClientSide) return InteractionResult.SUCCESS
        return if (QuenchWater.pour(level, player, hit, player.getItemInHand(hand)))
            InteractionResult.SUCCESS.heldItemTransformedTo(ItemStack.EMPTY)
        else InteractionResult.FAIL
    }
}

fun milkPail(properties: Item.Properties): Item = Item(properties.component(
    DataComponents.CONSUMABLE,
    checkNotNull(Items.MILK_BUCKET.components().get(DataComponents.CONSUMABLE))
))

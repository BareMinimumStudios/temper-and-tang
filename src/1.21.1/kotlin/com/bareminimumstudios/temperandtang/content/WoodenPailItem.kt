package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.compat.MeadowDairy
import net.minecraft.network.chat.Component
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemUtils
import net.minecraft.world.item.MilkBucketItem
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.phys.HitResult

class WoodenPailItem(properties: Properties) : PailItem(properties) {
    override fun useOn(context: UseOnContext) = MeadowDairy.use(context)

    override fun interactLivingEntity(stack: ItemStack, player: Player, target: LivingEntity, hand: InteractionHand): InteractionResult =
        MeadowDairy.milk(player.level(), player, target, hand)
            ?: QuenchWater.milk(player.level(), player, target, hand)

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val empty = player.getItemInHand(hand)
        val hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY)
        if (hit.type != HitResult.Type.BLOCK) return InteractionResultHolder.pass(empty)
        val filled = QuenchWater.fill(level, player, hit, empty) ?: return InteractionResultHolder.fail(empty)
        if (level.isClientSide) return InteractionResultHolder.success(empty)
        return InteractionResultHolder.consume(ItemUtils.createFilledResult(empty, player, filled))
    }
}


class FilledPailItem(properties: Properties) : PailItem(properties) {
    override fun useOn(context: UseOnContext) = MeadowDairy.rejectSpill(context)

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
        return if (QuenchWater.pour(level, player, hit, stack)) InteractionResultHolder.consume(if (player.isCreative) stack else PailWear.emptyAfterUse(stack))
        else InteractionResultHolder.fail(stack)
    }
}

fun milkPail(properties: Item.Properties): Item = object : MilkBucketItem(properties), MilkPailVariants {
    override fun variants() = MeadowDairy.variants()
    override fun dairyHint(stack: ItemStack) = MeadowDairy.hint(stack)
    override fun useOn(context: UseOnContext) = MeadowDairy.use(context)
    override fun getName(stack: ItemStack): Component = MeadowDairy.name(stack) ?: super.getName(stack)
    override fun isBarVisible(stack: ItemStack): Boolean = PailWear.visible(stack)
    override fun getBarWidth(stack: ItemStack): Int = PailWear.width(stack)
    override fun getBarColor(stack: ItemStack): Int = PailWear.color(stack)

    override fun finishUsingItem(stack: ItemStack, level: Level, entity: LivingEntity): ItemStack {
        val remainder = PailWear.emptyAfterUse(stack)
        super.finishUsingItem(stack, level, entity)
        return if (entity is Player && entity.isCreative) stack else remainder
    }
}

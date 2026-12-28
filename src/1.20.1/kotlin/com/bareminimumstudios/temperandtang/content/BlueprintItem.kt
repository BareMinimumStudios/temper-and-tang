package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.smithing.BlueprintStudies
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.ItemStack
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.level.Level

class BlueprintItem(properties: Properties) : Item(properties) {
    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val stack = player.getItemInHand(hand)
        if (BlueprintStudies.id(stack).isEmpty()) return InteractionResultHolder.pass(stack)
        if (level.isClientSide) return InteractionResultHolder.success(stack)
        return if (BlueprintStudies.study(player, stack)) InteractionResultHolder.consume(stack) else InteractionResultHolder.fail(stack)
    }
}

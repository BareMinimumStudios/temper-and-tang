package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.smithing.BlueprintStudies
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.level.Level

class BlueprintItem(properties: Properties) : Item(properties) {
    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val stack = player.getItemInHand(hand)
        if (BlueprintStudies.id(stack).isEmpty()) return InteractionResult.PASS
        if (level.isClientSide) return InteractionResult.SUCCESS
        return if (BlueprintStudies.study(player, stack)) InteractionResult.CONSUME else InteractionResult.FAIL
    }
}

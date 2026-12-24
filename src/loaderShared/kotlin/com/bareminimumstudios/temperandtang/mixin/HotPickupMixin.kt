package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.smithing.HotMetalHandling
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Player
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(ItemEntity::class)
abstract class HotPickupMixin {
    @Inject(method = ["playerTouch"], at = [At("HEAD")], cancellable = true)
    private fun checkHeat(player: Player, info: CallbackInfo) {
        if (!player.level().isClientSide && !HotMetalHandling.canLift(player, (this as ItemEntity).item)) info.cancel()
    }
}

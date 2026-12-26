package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.station.WorkshopRecovery
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(ServerPlayer::class)
abstract class WorkshopDeathMixin {
    // Settle before immediate respawn can copy the inventory and drop the cursor.
    @Inject(method = ["die"], at = [At("HEAD")])
    private fun closeKeptWorkshop(source: DamageSource, info: CallbackInfo) {
        WorkshopRecovery.beforeDeath(this as ServerPlayer)
    }
}

@Mixin(Player::class)
abstract class WorkshopTravelMixin {
    // Player.remove clears the cursor after marking the player removed, which
    // drops carried items in the previous dimension before the next station tick.
    @Inject(method = ["remove"], at = [At("HEAD")])
    private fun closeWorkshopBeforeTravel(reason: Entity.RemovalReason, info: CallbackInfo) {
        if (reason == Entity.RemovalReason.CHANGED_DIMENSION) {
            WorkshopRecovery.beforeTravel(this as? ServerPlayer ?: return)
        }
    }
}

package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.station.WorkshopRecovery
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.ItemStack
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import net.minecraft.nbt.CompoundTag

@Mixin(ServerPlayer::class)
abstract class WorkshopCursorMixin {
    @Inject(method = ["addAdditionalSaveData"], at = [At("TAIL")])
    private fun saveWorkshopCursor(output: CompoundTag, ci: CallbackInfo) {
        val player = this as ServerPlayer
        val stack = WorkshopRecovery.savedCursor(player)
        if (!stack.isEmpty) output.put("temperandtang:workshop_cursor", stack.save(player.registryAccess()))
    }

    @Inject(method = ["readAdditionalSaveData"], at = [At("TAIL")])
    private fun loadWorkshopCursor(input: CompoundTag, ci: CallbackInfo) {
        val player = this as ServerPlayer
        if (input.contains("temperandtang:workshop_cursor")) {
            WorkshopRecovery.loadCursor(player, ItemStack.parseOptional(player.registryAccess(), input.getCompound("temperandtang:workshop_cursor")))
        }
    }
}

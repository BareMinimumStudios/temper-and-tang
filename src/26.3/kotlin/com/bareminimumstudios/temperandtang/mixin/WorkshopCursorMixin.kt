package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.station.WorkshopRecovery
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.ItemStack
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.level.storage.ValueInput

@Mixin(ServerPlayer::class)
abstract class WorkshopCursorMixin {
    @Inject(method = ["addAdditionalSaveData"], at = [At("TAIL")])
    private fun saveWorkshopCursor(output: ValueOutput, ci: CallbackInfo) {
        val player = this as ServerPlayer
        val stack = WorkshopRecovery.savedCursor(player)
        if (!stack.isEmpty) output.store("temperandtang:workshop_cursor", ItemStack.CODEC, stack)
    }

    @Inject(method = ["readAdditionalSaveData"], at = [At("TAIL")])
    private fun loadWorkshopCursor(input: ValueInput, ci: CallbackInfo) {
        val player = this as ServerPlayer
        input.read("temperandtang:workshop_cursor", ItemStack.CODEC).ifPresent { WorkshopRecovery.loadCursor(player, it) }
    }
}

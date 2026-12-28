package com.bareminimumstudios.temperandtang.mixin

import net.minecraft.world.level.block.state.BlockState
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Rarity
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
import com.bareminimumstudios.temperandtang.legacy.*

@Mixin(ItemStack::class)
abstract class LegacyStackMixin {
    @Inject(method = ["isCorrectToolForDrops"], at = [At("HEAD")], cancellable = true)
    private fun workshopHarvest(state: BlockState, ci: CallbackInfoReturnable<Boolean>) {
        if (LegacyHarvest.excluded(this as Any as ItemStack, state)) ci.returnValue = false
    }

    @Inject(method=["getMaxDamage"],at=[At("HEAD")],cancellable=true)
    private fun workshopMaxDamage(ci:CallbackInfoReturnable<Int>) {
        val max=(this as Any as ItemStack).tag?.getInt("temperandtang:max_damage") ?: return
        if (max>0) ci.returnValue=max
    }
    @Inject(method=["getHoverName"],at=[At("HEAD")],cancellable=true)
    private fun workshopName(ci:CallbackInfoReturnable<Component>) {
        val stack=this as Any as ItemStack
        if (!stack.hasCustomHoverName()) stack.get(DataComponents.ITEM_NAME)?.let {ci.returnValue=it}
    }
    @Inject(method=["getRarity"],at=[At("HEAD")],cancellable=true)
    private fun workshopRarity(ci:CallbackInfoReturnable<Rarity>) {
        val name=(this as Any as ItemStack).tag?.getString("temperandtang:rarity") ?: return
        Rarity.entries.firstOrNull {it.name==name}?.let {ci.returnValue=it}
    }
}

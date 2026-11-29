package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.client.WorkpieceAppearance
import net.minecraft.client.renderer.item.ItemModelResolver
import net.minecraft.world.item.ItemStack
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.ModifyVariable

@Mixin(ItemModelResolver::class)
abstract class WorkpieceRenderMixin {
    @ModifyVariable(method = ["appendItemLayers"], at = [At("HEAD")], argsOnly = true)
    private fun temperModel(stack: ItemStack): ItemStack = WorkpieceAppearance.shown(stack)
}

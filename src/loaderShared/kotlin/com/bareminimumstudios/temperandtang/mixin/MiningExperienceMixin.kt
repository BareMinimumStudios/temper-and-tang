package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.smithing.MiningEdge
import com.llamalad7.mixinextras.injector.ModifyReturnValue
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.enchantment.EnchantmentHelper
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At

@Mixin(EnchantmentHelper::class)
abstract class MiningExperienceMixin {
    private companion object {
        @JvmStatic
        @ModifyReturnValue(method = ["processBlockExperience"], at = [At("RETURN")])
        private fun preventRepeatedExperience(xp: Int, level: ServerLevel, tool: ItemStack): Int =
            if (xp > 0 && MiningEdge.active(tool) == MiningEdge.DELICATE) 0 else xp
    }
}

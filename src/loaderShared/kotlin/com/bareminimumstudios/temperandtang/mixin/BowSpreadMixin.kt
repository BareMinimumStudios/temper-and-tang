package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.smithing.BowCraft
import com.llamalad7.mixinextras.sugar.Local
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ProjectileWeaponItem
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef

/** The weapon's natural spread is scaled before individual projectiles are created. */
@Mixin(ProjectileWeaponItem::class)
abstract class BowSpreadMixin {
    @Inject(method = ["shoot"], at = [At("HEAD")])
    private fun temperSpread(ci: CallbackInfo, @Local(argsOnly = true) weapon: ItemStack,
                             @Local(argsOnly = true, ordinal = 1) spread: LocalFloatRef) {
        val amount = BowCraft.record(weapon)?.intOrZero("accuracy")?.coerceIn(0,32) ?: return
        spread.set(spread.get() * (1f - amount / 100f))
    }
}

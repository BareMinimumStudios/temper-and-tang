package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.smithing.BlueprintStudies
import com.llamalad7.mixinextras.injector.ModifyReturnValue
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ItemCombinerMenu
import net.minecraft.world.inventory.SmithingMenu
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At

/** A datapack reload can change the requirement while a smithing table is open. */
@Mixin(ItemCombinerMenu::class)
abstract class SmithingPickupMixin {
    @ModifyReturnValue(method = ["mayPickup"], at = [At("RETURN")])
    private fun checkPickup(allowed: Boolean, player: Player, hasItem: Boolean): Boolean {
        if (!allowed || !hasItem) return allowed
        val menu = this as? SmithingMenu ?: return allowed
        return BlueprintStudies.missingUpgrade(player, menu.getSlot(1).item, menu.getSlot(menu.resultSlot).item) == null
    }
}

package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.smithing.WorkshopEnchantments
import com.llamalad7.mixinextras.injector.ModifyReturnValue
import net.minecraft.core.RegistryAccess
import net.minecraft.world.Container
import net.minecraft.world.inventory.AnvilMenu
import net.minecraft.world.inventory.EnchantmentMenu
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.enchantment.EnchantmentInstance
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(EnchantmentMenu::class)
abstract class WorkshopEnchantingMixin {
    @ModifyReturnValue(method = ["getEnchantmentList"], at = [At("RETURN")])
    private fun workshopChoices(choices: List<EnchantmentInstance>, registry: RegistryAccess,
                                gear: ItemStack, slot: Int, cost: Int): List<EnchantmentInstance> {
        if (!WorkshopEnchantments.applies(gear)) return choices
        return choices.filterNot { WorkshopEnchantments.reservedFor(gear, it.enchantment) }
    }

    @Inject(method = ["slotsChanged"], at = [At("RETURN")])
    private fun disableEmptyChoices(container: Container, info: CallbackInfo) {
        val menu = this as EnchantmentMenu
        if (!WorkshopEnchantments.applies(menu.getSlot(0).item)) return
        for (i in menu.costs.indices) if (menu.enchantClue[i] == -1) menu.costs[i] = 0
    }
}

@Mixin(AnvilMenu::class)
abstract class WorkshopAnvilMixin {
    @Inject(method = ["createResult"], at = [At("RETURN")])
    private fun rejectConflictingBooks(info: CallbackInfo) {
        val menu = this as AnvilMenu
        val output = menu.getSlot(2)
        if (WorkshopEnchantments.increases(menu.getSlot(0).item, output.item)) output.set(ItemStack.EMPTY)
    }
}

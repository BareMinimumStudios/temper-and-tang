package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.platform.workshopMessage
import com.bareminimumstudios.temperandtang.smithing.BlueprintStudies
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ItemCombinerMenu
import net.minecraft.world.inventory.SmithingMenu
import net.minecraft.world.item.ItemStack
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.gen.Accessor
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(ItemCombinerMenu::class)
interface WorkshopSmithAccess {
    @Accessor("player")
    fun workshopSmith(): Player
}

@Mixin(SmithingMenu::class)
abstract class SmithingStudyMixin {
    @Inject(method = ["createResult"], at = [At("RETURN")])
    private fun requireUpgradeStudy(info: CallbackInfo) {
        val menu = this as SmithingMenu
        val result = menu.getSlot(menu.resultSlot)
        if (!result.hasItem()) return
        val smith = (menu as WorkshopSmithAccess).workshopSmith()
        val id = BlueprintStudies.missingUpgrade(smith, menu.getSlot(1).item, result.item) ?: return
        result.set(ItemStack.EMPTY)
        smith.workshopMessage(Component.translatable("temperandtang.study.need", BlueprintStudies.title(id)), true)
    }
}

package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.client.JewelerView
import com.bareminimumstudios.temperandtang.client.PatternPicker
import com.bareminimumstudios.temperandtang.client.QuenchGrip
import com.bareminimumstudios.temperandtang.client.WorkshopHands
import com.pockyl.diegesis.impl.client.focus.FocusScreen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

@Mixin(value = [FocusScreen::class], remap = false)
abstract class PatternInputMixin {
    @Inject(method = ["mouseClicked"], at = [At("HEAD")], cancellable = true)
    private fun temperDopPress(event: MouseButtonEvent, doubleClick: Boolean, result: CallbackInfoReturnable<Boolean>) {
        if (PatternPicker.active == null && (WorkshopHands.press(event.button(), event.x(), event.y()) || QuenchGrip.current?.press(event.button(), event.x(), event.y()) == true) || JewelerView.current?.press(event.button()) == true) result.returnValue = true
    }

    @Inject(method = ["mouseReleased"], at = [At("HEAD")], cancellable = true)
    private fun temperPatternRelease(event: MouseButtonEvent, result: CallbackInfoReturnable<Boolean>) {
        if ((WorkshopHands.release(event.button(), event.x(), event.y()) || QuenchGrip.current?.release(event.button(), event.x(), event.y()) == true) || JewelerView.current?.release(event.button()) == true || PatternPicker.consumeRelease(event.button())) result.returnValue = true
    }

    @Inject(method = ["keyPressed"], at = [At("HEAD")], cancellable = true)
    private fun temperPatternKey(event: KeyEvent, result: CallbackInfoReturnable<Boolean>) {
        if (PatternPicker.active?.key(event.key()) == true) result.returnValue = true
    }

    @Inject(method = ["charTyped"], at = [At("HEAD")], cancellable = true)
    private fun temperPatternChar(event: CharacterEvent, result: CallbackInfoReturnable<Boolean>) {
        val picker = PatternPicker.active ?: return
        if (event.codepointAsString().all(picker::type)) result.returnValue = true
    }
}

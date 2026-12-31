package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.client.JewelerView
import com.bareminimumstudios.temperandtang.client.BowyerView
import com.bareminimumstudios.temperandtang.client.PatternPicker
import com.bareminimumstudios.temperandtang.client.HandbookControl
import com.bareminimumstudios.temperandtang.client.QuenchGrip
import com.bareminimumstudios.temperandtang.client.WorkshopHands
import com.mojang.blaze3d.platform.InputConstants
import com.pockyl.diegesis.impl.client.focus.FocusScreen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.Unique
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

@Mixin(value = [FocusScreen::class], remap = false)
abstract class PatternInputMixin {
    @Unique private var temperBookButton = -1
    @Unique private var temperBookKey = -1

    // This injection runs before Diegesis translates SDL buttons to container buttons.
    // Match its overlay callbacks so a press and its release use the same identifier.
    @Unique
    private fun temperContainerButton(event: MouseButtonEvent): Int? = when (val raw = event.button()) {
        0, InputConstants.MOUSE_BUTTON_LEFT -> 0
        InputConstants.MOUSE_BUTTON_RIGHT -> 1
        InputConstants.MOUSE_BUTTON_MIDDLE -> 2
        else -> raw.takeIf { it > 0 }
    }

    @Inject(method = ["mouseClicked"], at = [At("HEAD")], cancellable = true)
    private fun temperDopPress(event: MouseButtonEvent, doubleClick: Boolean, result: CallbackInfoReturnable<Boolean>) {
        val button = temperContainerButton(event) ?: return
        if (PatternPicker.active != null) return
        if (HandbookControl.click(event.x(), event.y(), button, HandbookControl.binding.matchesMouse(event))) {
            temperBookButton = button
            result.returnValue = true
            return
        }
        if (BowyerView.current?.press(button,event.x(),event.y()) == true ||
            WorkshopHands.press(button, event.x(), event.y()) ||
            QuenchGrip.current?.press(button, event.x(), event.y()) == true ||
            JewelerView.current?.press(button, event.x()) == true
        ) result.returnValue = true
    }

    @Inject(method = ["mouseReleased"], at = [At("HEAD")], cancellable = true)
    private fun temperPatternRelease(event: MouseButtonEvent, result: CallbackInfoReturnable<Boolean>) {
        val button = temperContainerButton(event) ?: return
        if (button == temperBookButton) {
            temperBookButton = -1
            result.returnValue = true
            return
        }
        if (BowyerView.current?.release(button,event.x(),event.y()) == true ||
            WorkshopHands.release(button, event.x(), event.y()) ||
            QuenchGrip.current?.release(button, event.x(), event.y()) == true ||
            JewelerView.current?.release(button, event.x()) == true ||
            PatternPicker.consumeRelease(button)
        ) result.returnValue = true
    }

    @Inject(method = ["keyPressed"], at = [At("HEAD")], cancellable = true)
    private fun temperPatternKey(event: KeyEvent, result: CallbackInfoReturnable<Boolean>) {
        val key = event.key()
        val shortcut = HandbookControl.binding.matches(event)
        if (key == temperBookKey && key >= 0) { result.returnValue = true; return }
        val handled = PatternPicker.active?.key(key, shortcut) ?: (shortcut && HandbookControl.open())
        if (handled) {
            if (shortcut && PatternPicker.active?.searching != true) temperBookKey = key
            result.returnValue = true
        }
    }

    @Inject(method = ["keyReleased"], at = [At("HEAD")], cancellable = true)
    private fun temperKeyUp(event: KeyEvent, result: CallbackInfoReturnable<Boolean>) {
        if (event.key() == temperBookKey && temperBookKey >= 0) {
            temperBookKey = -1
            result.returnValue = true
        }
    }

    @Inject(method = ["charTyped"], at = [At("HEAD")], cancellable = true)
    private fun temperPatternChar(event: CharacterEvent, result: CallbackInfoReturnable<Boolean>) {
        val picker = PatternPicker.active ?: return
        if (event.codepointAsString().all(picker::type)) result.returnValue = true
    }
}

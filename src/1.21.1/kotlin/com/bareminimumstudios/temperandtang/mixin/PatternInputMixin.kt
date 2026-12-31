package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.client.BowyerView
import com.bareminimumstudios.temperandtang.client.PatternPicker
import com.bareminimumstudios.temperandtang.client.HandbookControl
import com.bareminimumstudios.temperandtang.client.JewelerView
import com.bareminimumstudios.temperandtang.client.QuenchGrip
import com.bareminimumstudios.temperandtang.client.WorkshopHands
import com.pockyl.diegesis.impl.client.focus.FocusScreen
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.Unique
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

/** Diegesis overlays block station keyboard callbacks. Capture input only for our own picker. */
@Mixin(value=[FocusScreen::class],remap=false)
abstract class PatternInputMixin {
    @Unique private var temperBookButton = -1
    @Unique private var temperBookKey = -1

    @Inject(method=["mouseClicked(DDI)Z","method_25402(DDI)Z"],at=[At("HEAD")],cancellable=true,remap=false)
    private fun dopDown(x:Double,y:Double,button:Int,cir:CallbackInfoReturnable<Boolean>) {
        if (PatternPicker.active != null) return
        if (HandbookControl.click(x, y, button, HandbookControl.binding.matchesMouse(button))) {
            temperBookButton = button
            cir.returnValue = true
            return
        }
        if (BowyerView.current?.press(button,x,y) == true || WorkshopHands.press(button, x, y) ||
            QuenchGrip.current?.press(button, x, y) == true || JewelerView.current?.press(button, x) == true) cir.returnValue = true
    }

    @Inject(method=["mouseReleased(DDI)Z","method_25406(DDI)Z"],at=[At("HEAD")],cancellable=true,remap=false)
    private fun temperPatternRelease(x:Double,y:Double,button:Int,cir:CallbackInfoReturnable<Boolean>) {
        if (button == temperBookButton) {
            temperBookButton = -1
            cir.returnValue = true
            return
        }
        if((BowyerView.current?.release(button,x,y) == true || WorkshopHands.release(button, x, y) || QuenchGrip.current?.release(button, x, y) == true) || JewelerView.current?.release(button, x)==true || PatternPicker.consumeRelease(button))cir.returnValue=true
    }

    // FocusScreen overrides Minecraft input methods: Mojmap on NeoForge, intermediary on Fabric.
    @Inject(method=["keyPressed(III)Z","method_25404(III)Z"],at=[At("HEAD")],cancellable=true,remap=false)
    private fun temperPatternKey(key:Int,scan:Int,modifiers:Int,cir:CallbackInfoReturnable<Boolean>) {
        val shortcut = HandbookControl.binding.matches(key, scan)
        if (key == temperBookKey && key >= 0) { cir.returnValue = true; return }
        val handled = PatternPicker.active?.key(key, shortcut) ?: (shortcut && HandbookControl.open())
        if (handled) {
            if (shortcut && PatternPicker.active?.searching != true) temperBookKey = key
            cir.returnValue = true
        }
    }

    @Inject(method=["keyReleased(III)Z","method_16803(III)Z"],at=[At("HEAD")],cancellable=true,remap=false)
    private fun temperKeyUp(key:Int,scan:Int,modifiers:Int,cir:CallbackInfoReturnable<Boolean>) {
        if (key == temperBookKey && key >= 0) {
            temperBookKey = -1
            cir.returnValue = true
        }
    }
    @Inject(method=["charTyped(CI)Z","method_25400(CI)Z"],at=[At("HEAD")],cancellable=true,remap=false)
    private fun temperPatternChar(character:Char,modifiers:Int,cir:CallbackInfoReturnable<Boolean>) {
        PatternPicker.active?.let {if(it.type(character))cir.returnValue=true}
    }
}

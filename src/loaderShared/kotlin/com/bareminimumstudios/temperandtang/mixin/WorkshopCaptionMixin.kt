package com.bareminimumstudios.temperandtang.mixin

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.pockyl.diegesis.api.scene.CaptionOptions
import com.pockyl.diegesis.impl.client.focus.FocusController
import com.pockyl.diegesis.impl.client.focus.FocusScreen
import net.minecraft.client.Minecraft
import com.bareminimumstudios.temperandtang.client.PatternPicker
import com.bareminimumstudios.temperandtang.client.WorkshopText
import com.bareminimumstudios.temperandtang.client.WorkshopGuidance
import net.minecraft.network.chat.Component
import com.bareminimumstudios.temperandtang.platform.WorkshopGraphics
import com.bareminimumstudios.temperandtang.platform.workshopText
import org.spongepowered.asm.mixin.Mixin

/** Keep this mod's workshop instructions readable at small window sizes and large GUI scales. */
@Mixin(value=[FocusScreen::class], remap=false)
abstract class WorkshopCaptionMixin {
    @WrapMethod(method=["renderCaption"], remap=false)
    private fun temperCaption(graphics: WorkshopGraphics, original: Operation<Void>) {
        val station=FocusController.get().station()
        if(station==null || station.type().id().namespace!="temperandtang") {original.call(graphics);return}
        val text=station.caption()?:return
        val look=station.scene()?.definition()?.captions()?:return
        val mc = Minecraft.getInstance()
        val font = mc.font
        val width = mc.window.guiScaledWidth
        val height = mc.window.guiScaledHeight
        val lines = font.split(text, (width - 26).coerceAtLeast(80))
        val leading = font.lineHeight + 4
        var y = if (look.edge() == CaptionOptions.Edge.TOP) 9 else height - 6 - lines.size * leading
        for (line in lines) {
            val span = font.width(line)
            val x = (width - span) / 2
            graphics.fill(x - 5, y - 2, x + span + 5, y + font.lineHeight + 1, WorkshopText.LEATHER)
            graphics.workshopText(font, line, x, y, WorkshopText.TEXT or -0x1000000, true)
            y += leading
        }
        if (PatternPicker.active != null || station.type().id().path in setOf("lapidary_bench", "bowyers_bench")) return
        val key = if (WorkshopGuidance.showingHelp()) "short.hide" else "short.help"
        val controls = Component.translatable("temperandtang.$key")
        val span = font.width(controls)
        if (span + 14 < width / 2 - 92) {
            graphics.fill(4, height - 17, span + 12, height - 4, WorkshopText.LEATHER)
            graphics.workshopText(font, controls, 8, height - 14, WorkshopText.STAGE)
        }
    }
}

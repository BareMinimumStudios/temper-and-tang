package com.bareminimumstudios.temperandtang.platform

import net.minecraft.client.Minecraft
import com.mojang.blaze3d.vertex.PoseStack
import org.joml.Quaternionf

import net.minecraft.client.gui.Font
import net.minecraft.network.chat.Component
import net.minecraft.util.FormattedCharSequence
import net.minecraft.world.item.ItemStack

typealias WorkshopGraphics = net.minecraft.client.gui.GuiGraphics

internal fun WorkshopGraphics.workshopText(font: Font, text: Component, x: Int, y: Int, color: Int) {
    drawString(font, text, x, y, color or 0xFF000000.toInt(), true)
}
internal fun WorkshopGraphics.workshopText(font: Font, text: String, x: Int, y: Int, color: Int) {
    drawString(font, text, x, y, color or 0xFF000000.toInt(), true)
}
internal fun WorkshopGraphics.workshopText(font: Font, text: FormattedCharSequence, x: Int, y: Int, color: Int, shadow: Boolean) {
    drawString(font, text, x, y, color, shadow)
}
internal fun WorkshopGraphics.workshopItem(stack: ItemStack, x: Int, y: Int) {
    renderItem(stack, x, y)
}

internal fun workshopPartialTick() = Minecraft.getInstance().timer.getGameTimeDeltaPartialTick(false)
internal fun PoseStack.rotateWorkshop(turn: Quaternionf) = mulPose(turn)

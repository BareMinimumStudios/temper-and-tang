package com.bareminimumstudios.temperandtang.platform

import net.minecraft.client.Minecraft
import com.mojang.blaze3d.vertex.PoseStack
import org.joml.Quaternionf

import org.joml.Matrix3x2f
import net.minecraft.client.gui.Font
import net.minecraft.network.chat.Component
import net.minecraft.util.FormattedCharSequence
import net.minecraft.world.item.ItemStack

typealias WorkshopGraphics = net.minecraft.client.gui.GuiGraphicsExtractor

internal fun WorkshopGraphics.workshopText(font: Font, text: Component, x: Int, y: Int, color: Int) {
    text(font, text, x, y, color or 0xFF000000.toInt(), true)
}
internal fun WorkshopGraphics.workshopText(font: Font, text: String, x: Int, y: Int, color: Int) {
    text(font, text, x, y, color or 0xFF000000.toInt(), true)
}
internal fun WorkshopGraphics.workshopText(font: Font, text: FormattedCharSequence, x: Int, y: Int, color: Int, shadow: Boolean) {
    text(font, text, x, y, color, shadow)
}
internal fun WorkshopGraphics.workshopItem(stack: ItemStack, x: Int, y: Int) {
    item(stack, x, y)
}

/** Project a hinged page into GUI coordinates. Transform its text, slots and item sprites together. */
internal inline fun WorkshopGraphics.bookLeaf(x: Int, y: Float, width: Float, rise: Float,
                                              turning: Boolean, draw: () -> Unit) {
    val matrix = pose()
    matrix.pushMatrix()
    try {
        matrix.translate(x.toFloat(), y)
        matrix.mul(Matrix3x2f(width, rise, 0f, 1f, 0f, 0f))
        matrix.translate(-109f, 0f)
        draw()
    } finally {
        matrix.popMatrix()
    }
}

internal fun workshopPartialTick() = Minecraft.getInstance().deltaTracker.getGameTimeDeltaPartialTick(false)
internal fun PoseStack.rotateWorkshop(turn: Quaternionf) = rotate(turn)

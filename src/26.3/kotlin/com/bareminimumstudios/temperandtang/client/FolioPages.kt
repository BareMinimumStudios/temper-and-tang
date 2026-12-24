package com.bareminimumstudios.temperandtang.client

import com.pockyl.diegesis.api.client.SceneBuffers

import net.minecraft.network.chat.Component
import com.bareminimumstudios.temperandtang.TemperAndTang
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.util.LightCoordsUtil
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.Identifier
import net.minecraft.util.FormattedCharSequence
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack

internal typealias BookBuffers = SceneBuffers
internal fun focalLength(h: Int): Float {
    val camera = Minecraft.getInstance().gameRenderer.mainCamera()
    return h / (2.0 * kotlin.math.tan(Math.toRadians(camera.fov.toDouble() * .5))).toFloat()
}
private fun SceneBuffers.text(pose: PoseStack, x: Float, y: Float, text: FormattedCharSequence, color: Int) {
    submits()?.submitText(pose, x, y, text, false, Font.DisplayMode.NORMAL, LightCoordsUtil.FULL_BRIGHT, color, 0, 0)
}
private fun SceneBuffers.item(stack: ItemStack, ctx: ItemDisplayContext, light: Int, overlay: Int, pose: PoseStack) {
    val game = Minecraft.getInstance()
    val item = net.minecraft.client.renderer.item.ItemStackRenderState()
    game.itemModelResolver.updateForTopItem(item, stack, ctx, game.level, null, 0)
    item.submit(pose, submits() ?: return, light, overlay, 0)
}

/** Local book coordinates in model pixels, with the origin at each page's top left. */
internal class FolioPages(private val pose: PoseStack, private val buffers: SceneBuffers) {
    private val game = Minecraft.getInstance()
    private val font = game.font

    fun rect(x: Int, y: Int, w: Int, h: Int, color: Int, depth: Float = 0.2f) {
        val out = buffers.getBuffer(surface)
        fun point(a: Int, b: Int) {
            out.addVertex(pose.last(), a.toFloat(), b.toFloat(), depth)
                .setColor(color or 0xff000000.toInt()).setUv(a / 200f, b / 140f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT)
                .setNormal(pose.last(), 0f, 0f, 1f)
        }
        point(x,y)
        point(x,y+h)
        point(x+w,y+h)
        point(x+w,y)
    }

    fun paper(left: Boolean) {
        val out = buffers.getBuffer(paperType)
        fun vertex(x: Float, y: Float) {
            val u = if (left) 90f - x else x
            out.addVertex(pose.last(), x, y, 0f).setColor(-1)
                .setUv(u / 160f, y / 160f).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose.last(), 0f, 0f, 1f)
        }
        vertex(0f,0f)
        vertex(0f,120f)
        vertex(90f,120f)
        vertex(90f,0f)
        rect(if (left) 87 else 0,0,3,120,0xe6d5b0)
    }

    fun ink(line: FormattedCharSequence, x: Int, y: Int, color: Int, raised: Boolean = false) {
        pose.pushPose()
        pose.translate(0f,0f,if (raised) 4f else 1f)
        buffers.text(pose, x.toFloat(), y.toFloat(), line, color or -0x1000000)
        pose.popPose()
    }

    fun icon(item: ItemStack, x: Int, y: Int, size: Float = 16f) {
        if (item.isEmpty) return
        pose.pushPose()
        pose.translate(x.toFloat(), y.toFloat(), 2f)
        pose.scale(size, -size, 1.5f)
        buffers.item(item, ItemDisplayContext.GUI, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose)
        pose.popPose()
    }

    companion object {
        private val paperType = RenderTypes.entityCutout(TemperAndTang.id("textures/entity/recipe_book_paper.png"))
        private val surface = RenderTypes.entityCutout(Identifier.withDefaultNamespace("textures/block/white_concrete.png"))
    }
}

internal fun bookRotation() = Minecraft.getInstance().gameRenderer.mainCamera().rotation()

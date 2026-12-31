package com.bareminimumstudios.temperandtang.client
import com.bareminimumstudios.temperandtang.legacy.*

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.renderer.LightTexture
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.Sheets
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.FormattedCharSequence
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack

internal typealias BookBuffers = MultiBufferSource
internal fun focalLength(h: Int) = h * com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix().m11() / 2f

/** Local book coordinates in model pixels, with the origin at each page's top left. */
internal class FolioPages(private val pose: PoseStack, private val buffers: MultiBufferSource) {
    private val game = Minecraft.getInstance()
    private val font = game.font
    // Only redirect standard atlas sprites. Keep glint and custom renderers intact.
    private val icons = MultiBufferSource { type ->
        when (type) {
            Sheets.solidBlockSheet(), Sheets.cutoutBlockSheet(), Sheets.translucentCullBlockSheet() ->
                buffers.getBuffer(atlas)
            else -> buffers.getBuffer(type)
        }
    }

    fun rect(x: Int, y: Int, w: Int, h: Int, color: Int, depth: Float = 0.2f) {
        val out = buffers.getBuffer(surface)
        fun point(a: Int, b: Int) {
            out.addVertex(pose.last(), a.toFloat(), b.toFloat(), depth)
                .setColor(color or 0xff000000.toInt()).setUv(a / 200f, b / 140f)
                .setLight(LightTexture.FULL_BRIGHT).endVertex()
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
                .setUv(u / 160f, y / 160f)
                .setLight(LightTexture.FULL_BRIGHT).endVertex()
        }
        vertex(0f,0f)
        vertex(0f,120f)
        vertex(90f,120f)
        vertex(90f,0f)
        rect(if (left) 87 else 0,0,3,120,0xe6d5b0)
    }

    fun ink(line: FormattedCharSequence, x: Int, y: Int, color: Int, raised: Boolean = false) {
        pose.pushPose()
        pose.translate(0f,0f,if (raised) 2.4f else .85f)
        font.drawInBatch(line, x.toFloat(), y.toFloat(), color or -0x1000000, false, pose.last().pose(), buffers,
            Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT)
        pose.popPose()
    }

    fun icon(item: ItemStack, x: Int, y: Int, size: Float = 16f) {
        if (item.isEmpty) return
        pose.pushPose()
        pose.translate(x.toFloat(), y.toFloat(), 1.25f)
        pose.scale(size, -size, .8f)
        game.itemRenderer.renderStatic(item, ItemDisplayContext.GUI, LightTexture.FULL_BRIGHT,
            OverlayTexture.NO_OVERLAY, pose, icons, game.level, 0)
        pose.popPose()
    }

    // Use the same depth-tested, unshaded pass as the ink. Full light alone
    // still leaves entity textures subject to directional world lighting.
    companion object {
        private val atlas = RenderType.text(InventoryMenu.BLOCK_ATLAS)
        private val paperType = RenderType.text(TemperAndTang.id("textures/entity/recipe_book_paper.png"))
        private val surface = RenderType.text(ResourceLocation("textures/block/white_concrete.png"))
    }
}

// In 1.20.1 the camera rotation lives on the world pose stack. PatternPicker
// clears that stack for camera-space drawing, so no inverse rotation is needed.
internal fun bookRotation() = org.joml.Quaternionf()

package com.bareminimumstudios.temperandtang.content

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.LightTexture
import net.minecraft.world.inventory.InventoryMenu

class DisplayItems(context: BlockEntityRendererProvider.Context) : BlockEntityRenderer<WorkshopSupply> {
    // Use the normal section pass. Opting into off-screen rendering also submits
    // visible workshop blocks a second time on Fabric, darkening translucent water.
    private val frame = WorkshopDisplay()

    override fun render(be: WorkshopSupply, partial: Float, ps: PoseStack, buf: MultiBufferSource, light: Int, overlay: Int) {
        val mc = Minecraft.getInstance()
        ps.pushPose()
        try {
            var aligned = false
            frame.sample(be, partial) { item, x, y, z, scale, twist, hot ->
                if (!aligned) { frame.align(ps); aligned = true }
                ps.pushPose()
                val hammer = item.item is SmithingHammerItem
                frame.itemPose(ps, x, y, z, scale, twist, hammer)
                mc.itemRenderer.renderStatic(item, if (hammer) ItemDisplayContext.NONE else ItemDisplayContext.FIXED, if (hot) LightTexture.FULL_BRIGHT else light, overlay, ps, buf, be.level, 0)
                ps.popPose()
            }
            if (!aligned && frame.visible) frame.align(ps)
            if (frame.visible && frame.rack)
                frame.drawRack(ps.last(), buf.getBuffer(RenderType.entityCutoutNoCull(WorkshopDisplay.rackBow)), light)
            if (frame.visible && frame.drawsMetal)
                frame.metal(ps.last(), buf.getBuffer(RenderType.entityCutout(WorkshopDisplay.white)))
            if (frame.visible && frame.drawsBellows) {
                frame.bellowsPose(ps)
                frame.bellows(ps.last(), buf.getBuffer(RenderType.entityCutoutNoCull(WorkshopDisplay.skin)), light, overlay, false)
                ps.mulPose(Axis.ZP.rotationDegrees(frame.fold))
                frame.bellows(ps.last(), buf.getBuffer(RenderType.entityCutoutNoCull(WorkshopDisplay.board)), light, overlay, true)
            }
        } finally { ps.popPose() }
        if (frame.water > 0) {
            val atlas = InventoryMenu.BLOCK_ATLAS
            val sprite = mc.getTextureAtlas(atlas).apply(WorkshopDisplay.stillWater)
            frame.surface(ps.last(), buf.getBuffer(RenderType.entityTranslucent(atlas)), light, overlay, sprite.u0, sprite.v0, sprite.u1, sprite.v1)
        }
    }
}

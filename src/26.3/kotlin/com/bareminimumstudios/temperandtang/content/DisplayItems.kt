package com.bareminimumstudios.temperandtang.content

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.data.AtlasIds
import net.minecraft.world.phys.Vec3

class DisplayItems(context: BlockEntityRendererProvider.Context) : BlockEntityRenderer<WorkshopSupply, DisplayItems.View> {
    class View : BlockEntityRenderState() {
        internal val frame = WorkshopDisplay()
        internal val pieces = mutableListOf<Piece>()
    }

    internal class Piece(val x: Float, val y: Float, val z: Float, val scale: Float, val twist: Float, val hot: Boolean, val hammer: Boolean) {
        val model = ItemStackRenderState()
    }

    override fun createRenderState() = View()
    override fun shouldRenderOffScreen() = true

    override fun extractRenderState(be: WorkshopSupply, view: View, partial: Float, camera: Vec3, damage: ModelFeatureRenderer.CrumblingOverlay?) {
        super.extractRenderState(be, view, partial, camera, damage)
        view.pieces.clear()
        view.frame.sample(be, partial) { stack, x, y, z, size, twist, hot ->
            val piece = Piece(x, y, z, size, twist, hot, stack.item is SmithingHammerItem)
            Minecraft.getInstance().itemModelResolver.updateForTopItem(piece.model, stack, if (piece.hammer) ItemDisplayContext.NONE else ItemDisplayContext.FIXED, be.level, null, 0)
            view.pieces.add(piece)
        }
    }

    override fun submit(view: View, ps: PoseStack, nodes: SubmitNodeCollector, camera: CameraRenderState) {
        val frame = view.frame
        val light = view.lightCoords
        val overlay = OverlayTexture.NO_OVERLAY
        if (frame.water > 0) {
            val atlas = Minecraft.getInstance().atlasManager.getAtlasOrThrow(AtlasIds.BLOCKS)
            val sprite = atlas.getSprite(WorkshopDisplay.stillWater)
            nodes.submitCustomGeometry(ps, RenderTypes.entityTranslucent(atlas.location())) { pose, buf ->
                frame.surface(pose, buf, light, overlay, sprite.u0, sprite.v0, sprite.u1, sprite.v1)
            }
        }
        if (!frame.visible) return
        ps.pushPose()
        frame.align(ps)
        for (piece in view.pieces) {
            ps.pushPose()
            frame.itemPose(ps, piece.x, piece.y, piece.z, piece.scale, piece.twist, piece.hammer)
            piece.model.submit(ps, nodes, if (piece.hot) 15728880 else light, overlay, 0)
            ps.popPose()
        }
        if (frame.rack)
            nodes.submitCustomGeometry(ps, RenderTypes.entityCutout(WorkshopDisplay.rackBow)) { pose, buf ->
                frame.drawRack(pose, buf, light)
            }
        if (frame.drawsMetal)
            nodes.submitCustomGeometry(ps, RenderTypes.entityCutout(WorkshopDisplay.white), frame::metal)
        if (frame.drawsBellows) {
            frame.bellowsPose(ps)
            nodes.submitCustomGeometry(ps, RenderTypes.entityCutout(WorkshopDisplay.skin)) { pose, buf ->
                frame.bellows(pose, buf, light, overlay, false)
            }
            ps.rotate(Axis.ZP.rotationDegrees(frame.fold))
            nodes.submitCustomGeometry(ps, RenderTypes.entityCutout(WorkshopDisplay.board)) { pose, buf ->
                frame.bellows(pose, buf, light, overlay, true)
            }
        }
        ps.popPose()
    }
}

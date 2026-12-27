package com.bareminimumstudios.temperandtang.mixin

import com.llamalad7.mixinextras.injector.ModifyExpressionValue
import net.minecraft.client.renderer.block.model.BlockElementFace
import net.minecraft.client.renderer.block.model.FaceBakery
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import org.joml.Vector3f
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At

/** Simply Swords builds its hammer from uncolored cuboids instead of generated item layers. */
@Mixin(FaceBakery::class)
abstract class GreathammerTintMixin {
    @ModifyExpressionValue(
        method = ["bakeQuad"],
        at = [At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/block/model/BlockElementFace;tintIndex()I")]
    )
    private fun temperHammerHead(index: Int, from: Vector3f, to: Vector3f, face: BlockElementFace, sprite: TextureAtlasSprite): Int {
        // Only the solid head needs the material tint. Leave thin wooden handle faces and pack tints alone.
        if (index >= 0 || to.z - from.z <= 2f) return index
        val id = sprite.contents().name()
        return if (id.namespace == "simplyswords" && id.path == "item/iron_greathammer") 0 else index
    }
}

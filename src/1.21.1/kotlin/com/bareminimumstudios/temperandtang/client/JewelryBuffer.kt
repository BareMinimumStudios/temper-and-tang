package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType

internal fun MultiBufferSource.jewelryBuffer(texture: ResourceLocation) = getBuffer(RenderType.entityCutoutNoCull(texture))

internal fun MultiBufferSource.lensBuffer(texture: ResourceLocation) = getBuffer(RenderType.entityTranslucentEmissive(texture))

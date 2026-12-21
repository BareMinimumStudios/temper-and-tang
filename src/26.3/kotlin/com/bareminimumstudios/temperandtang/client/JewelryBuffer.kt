package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.pockyl.diegesis.api.client.SceneBuffers
import net.minecraft.client.renderer.rendertype.RenderTypes

internal fun SceneBuffers.jewelryBuffer(texture: ResourceLocation) = getBuffer(RenderTypes.entityCutout(texture))

internal fun SceneBuffers.lensBuffer(texture: ResourceLocation) = getBuffer(RenderTypes.entityTranslucentEmissive(texture))

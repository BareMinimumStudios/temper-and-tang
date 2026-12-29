package com.bareminimumstudios.temperandtang.platform

import net.minecraft.client.resources.model.ModelManager

internal fun standaloneModel(manager: ModelManager, id: ResourceLocation) =
    (manager as net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager).getModel(id)

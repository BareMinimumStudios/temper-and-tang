package com.bareminimumstudios.temperandtang.platform

import net.minecraft.client.resources.model.ModelManager

internal fun standaloneModel(manager: ModelManager, id: ResourceLocation) =
    manager.getModel(net.minecraft.client.resources.model.ModelResourceLocation.standalone(id))

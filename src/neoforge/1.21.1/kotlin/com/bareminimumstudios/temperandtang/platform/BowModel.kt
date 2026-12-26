package com.bareminimumstudios.temperandtang.platform

import net.minecraft.client.resources.model.ModelManager

internal fun bowModel(manager: ModelManager, id: ResourceLocation) =
    manager.getModel(net.minecraft.client.resources.model.ModelResourceLocation.standalone(id))

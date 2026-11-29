package com.bareminimumstudios.temperandtang.platform

import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.Items

typealias ResourceLocation = net.minecraft.resources.ResourceLocation

internal fun itemById(id: ResourceLocation) = BuiltInRegistries.ITEM.getOptional(id).orElse(Items.AIR)

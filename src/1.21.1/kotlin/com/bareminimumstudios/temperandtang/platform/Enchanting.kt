package com.bareminimumstudios.temperandtang.platform

import net.minecraft.core.RegistryAccess
import net.minecraft.core.registries.Registries

internal fun RegistryAccess.enchantmentAt(id: Int) = registryOrThrow(Registries.ENCHANTMENT).getHolder(id).orElseThrow()

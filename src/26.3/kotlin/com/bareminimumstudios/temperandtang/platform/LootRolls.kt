package com.bareminimumstudios.temperandtang.platform

import net.minecraft.core.Holder
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue

internal fun oneLootRoll() = Holder.direct<ContextIntProvider>(ConstantValue(1))

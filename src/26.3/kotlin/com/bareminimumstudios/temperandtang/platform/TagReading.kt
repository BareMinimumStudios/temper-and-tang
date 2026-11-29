package com.bareminimumstudios.temperandtang.platform

import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag

internal fun CompoundTag.compoundOrEmpty(key: String) = getCompoundOrEmpty(key)
internal fun CompoundTag.stringOrEmpty(key: String) = getStringOr(key, "")
internal fun CompoundTag.intOrZero(key: String) = getIntOr(key, 0)
internal fun CompoundTag.longOrZero(key: String) = getLongOr(key, 0L)
internal fun CompoundTag.floatOrZero(key: String) = getFloatOr(key, 0f)
internal fun CompoundTag.doubleOrZero(key: String) = getDoubleOr(key, 0.0)
internal fun CompoundTag.booleanOrFalse(key: String) = getBooleanOr(key, false)
internal fun CompoundTag.keys() = keySet()

internal fun CompoundTag.listOrEmpty(key: String): ListTag = getListOrEmpty(key)

package com.bareminimumstudios.temperandtang.platform

import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag

internal fun CompoundTag.compoundOrEmpty(key: String) = getCompound(key)
internal fun CompoundTag.stringOrEmpty(key: String) = getString(key)
internal fun CompoundTag.intOrZero(key: String) = getInt(key)
internal fun CompoundTag.longOrZero(key: String) = getLong(key)
internal fun CompoundTag.floatOrZero(key: String) = getFloat(key)
internal fun CompoundTag.doubleOrZero(key: String) = getDouble(key)
internal fun CompoundTag.booleanOrFalse(key: String) = getBoolean(key)
internal fun CompoundTag.keys() = allKeys

internal fun CompoundTag.listOrEmpty(key: String): ListTag = getList(key, 10)

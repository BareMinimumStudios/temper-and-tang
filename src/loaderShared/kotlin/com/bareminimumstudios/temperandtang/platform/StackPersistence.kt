package com.bareminimumstudios.temperandtang.platform

import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtOps
import net.minecraft.nbt.Tag
import net.minecraft.resources.RegistryOps
import net.minecraft.world.item.ItemStack

internal fun ItemStack.encodeStack(registries: HolderLookup.Provider): Tag =
    ItemStack.CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE, registries), this).getOrThrow()

internal fun decodeStack(registries: HolderLookup.Provider, tag: CompoundTag): ItemStack =
    ItemStack.CODEC.parse(RegistryOps.create(NbtOps.INSTANCE, registries), tag).result().orElse(ItemStack.EMPTY)

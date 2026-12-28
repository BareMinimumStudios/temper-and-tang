package com.bareminimumstudios.temperandtang.platform

import com.mojang.authlib.GameProfile
import net.minecraft.commands.CommandSourceStack
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.entity.EntityType
import net.minecraft.world.level.Level

internal fun net.minecraft.server.level.ServerPlayer.keepsInventory() = serverLevel().gameRules.getBoolean(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY)
internal fun Player.workshopServer() = server
internal fun Player.workshopMessage(message: Component, overlay: Boolean) = displayClientMessage(message, overlay)
internal fun CommandSourceStack.canVerifyWorkshop() = hasPermission(2)
internal fun Inventory.storageItems() = items
internal fun ItemStack.repairableWith(other: ItemStack) = item.isValidRepairItem(this, other)
internal abstract class WorkshopFixturePlayer(level: Level, pos: BlockPos, profile: GameProfile) : Player(level, pos, 0f, profile)

internal fun createPailFixtureCow(level: Level) = checkNotNull(EntityType.COW.create(level))
internal fun createRangeHusk(level: Level) = checkNotNull(EntityType.HUSK.create(level))
internal fun simulateSmash(entity: net.minecraft.world.entity.LivingEntity) { entity.fallDistance = 3f }

internal fun chunkContaining(pos: BlockPos) = net.minecraft.world.level.ChunkPos(pos)
internal fun chunkAlreadyForced(level: net.minecraft.server.level.ServerLevel, chunk: net.minecraft.world.level.ChunkPos) =
    level.forcedChunks.contains(chunk.toLong())
internal fun blockDropsEnabled(level: net.minecraft.server.level.ServerLevel) =
    level.gameRules.getBoolean(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS)

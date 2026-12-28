package com.bareminimumstudios.temperandtang.platform

import com.mojang.authlib.GameProfile
import net.minecraft.commands.CommandSourceStack
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.entity.EntitySpawnReason
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.level.Level
import net.minecraft.server.permissions.Permissions
import net.minecraft.world.level.GameType

internal fun net.minecraft.server.level.ServerPlayer.keepsInventory() = level().gameRules.get(net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY)
internal fun Player.workshopServer() = (level() as? ServerLevel)?.server
internal fun Player.workshopMessage(message: Component, overlay: Boolean) {
    if (overlay) sendOverlayMessage(message) else sendSystemMessage(message)
}
internal fun CommandSourceStack.canVerifyWorkshop() = permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
internal fun Inventory.storageItems() = nonEquipmentItems
internal fun ItemStack.repairableWith(other: ItemStack) = isValidRepairItem(other)
internal abstract class WorkshopFixturePlayer(level: Level, pos: BlockPos, profile: GameProfile) : Player(level, profile) {
    init { setPos(pos.x.toDouble(), pos.y.toDouble(), pos.z.toDouble()) }
    override fun gameMode() = if (isCreative) GameType.CREATIVE else if (isSpectator) GameType.SPECTATOR else GameType.SURVIVAL
}

internal fun createPailFixtureCow(level: Level) = checkNotNull(BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse("minecraft:cow")).orElseThrow().create(level, EntitySpawnReason.COMMAND) as? LivingEntity)
internal fun createRangeHusk(level: Level) = checkNotNull(BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse("minecraft:husk")).orElseThrow().create(level, EntitySpawnReason.COMMAND) as? LivingEntity)
internal fun simulateSmash(entity: net.minecraft.world.entity.LivingEntity) { entity.fallDistance = 3.0 }

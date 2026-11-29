package com.bareminimumstudios.temperandtang.platform

import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.gamerules.GameRules
import com.mojang.blaze3d.platform.InputConstants

internal fun chunkContaining(pos: BlockPos) = ChunkPos.containing(pos)
internal fun chunkAlreadyForced(level: ServerLevel, chunk: ChunkPos) = level.forceLoadedChunks.contains(chunk.pack())
internal fun blockDropsEnabled(level: ServerLevel) = level.gameRules.get(GameRules.BLOCK_DROPS)
internal fun workshopShiftDown(): Boolean {
    return InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT)
}

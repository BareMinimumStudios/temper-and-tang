package com.bareminimumstudios.temperandtang.platform

import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.GameRules
import net.minecraft.client.gui.screens.Screen

internal fun chunkContaining(pos: BlockPos) = ChunkPos(pos)
internal fun chunkAlreadyForced(level: ServerLevel, chunk: ChunkPos) = level.forcedChunks.contains(chunk.toLong())
internal fun blockDropsEnabled(level: ServerLevel) = level.gameRules.getBoolean(GameRules.RULE_DOBLOCKDROPS)
internal fun workshopShiftDown() = Screen.hasShiftDown()

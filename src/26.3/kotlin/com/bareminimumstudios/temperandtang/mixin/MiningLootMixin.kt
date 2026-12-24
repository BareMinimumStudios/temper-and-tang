package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.smithing.MiningEdge
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import net.minecraft.core.BlockPos
import net.minecraft.world.entity.Entity
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.item.ItemInstance
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import org.spongepowered.asm.mixin.Mixin

@Mixin(Block::class)
abstract class MiningLootMixin {
    private companion object {
        @JvmStatic
        @WrapMethod(
            method = ["getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemInstance;)Ljava/util/List;"]
        )
        private fun miningDrops(
            state: BlockState, level: ServerLevel, pos: BlockPos, blockEntity: BlockEntity?,
            entity: Entity?, tool: ItemInstance, original: Operation<List<ItemStack>>
        ): List<ItemStack> {
            val contextTool = if (tool is ItemStack) MiningEdge.lootTool(level, state, tool) else tool
            return original.call(state, level, pos, blockEntity, entity, contextTool)
        }
    }
}

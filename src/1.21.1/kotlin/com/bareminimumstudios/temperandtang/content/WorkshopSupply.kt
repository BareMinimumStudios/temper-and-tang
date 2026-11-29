package com.bareminimumstudios.temperandtang.content

import com.pockyl.diegesis.api.state.SlotStorage
import net.minecraft.core.BlockPos
import net.minecraft.world.Containers
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag

class SupplyWorkshopBlock(properties: BlockBehaviour.Properties, kind: String) : WorkshopBlock(properties, kind), EntityBlock {
    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity? =
        if (state.getValue(PART) == 0) WorkshopSupply(pos, state) else null

    override fun onRemove(state: BlockState, level: Level, pos: BlockPos, next: BlockState, moving: Boolean) {
        if (!level.isClientSide && !next.`is`(this)) (level.getBlockEntity(pos) as? WorkshopSupply)?.drop()
        super.onRemove(state, level, pos, next, moving)
    }
}

class WorkshopSupply(pos: BlockPos, state: BlockState) : BlockEntity(TYPE, pos, state), SlotStorage {
    private var supply = ItemStack.EMPTY

    override fun size() = 1
    override fun get(slot: Int): ItemStack = supply
    override fun set(slot: Int, stack: ItemStack) {
        supply = stack.copy()
        setChanged()
    }

    fun drop() {
        val level = level ?: return
        if (supply.isEmpty) return
        val stack = supply
        set(0, ItemStack.EMPTY)
        Containers.dropItemStack(level, worldPosition.x + .5, worldPosition.y + .5, worldPosition.z + .5, stack)
    }

    override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.loadAdditional(tag, registries)
        supply = ItemStack.parseOptional(registries, tag.getCompound("supply"))
    }

    override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.saveAdditional(tag, registries)
        if (!supply.isEmpty) tag.put("supply", supply.save(registries))
    }

    companion object {
        lateinit var TYPE: BlockEntityType<WorkshopSupply>
            private set

        fun createType(): BlockEntityType<WorkshopSupply> {
            val blocks = listOf("charcoal_hearth", "alloy_forge", "nether_alloy_forge", "quenching_trough")
                .map(TemperContent::block).toSet()
            return BlockEntityType.Builder.of(::WorkshopSupply, *blocks.toTypedArray()).build(null).also { TYPE = it }
        }
    }
}

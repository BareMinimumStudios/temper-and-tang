package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.station.ThermalStations
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.pockyl.diegesis.api.Diegesis
import com.pockyl.diegesis.api.state.SlotStorage
import com.pockyl.diegesis.api.state.StationState
import com.pockyl.diegesis.api.station.StationContext
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.core.BlockPos
import net.minecraft.world.InteractionHand
import net.minecraft.world.ItemInteractionResult
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.Containers
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag

open class SupplyWorkshopBlock(properties: BlockBehaviour.Properties, private val kind: String) : WorkshopBlock(properties, kind), EntityBlock {
    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity? =
        if (state.getValue(PART) == 0) WorkshopSupply(pos, state) else null

    override fun <T : BlockEntity> getTicker(level: Level, state: BlockState, type: BlockEntityType<T>): BlockEntityTicker<T>? =
        if (level is ServerLevel && kind != "trough" && state.getValue(PART) == 0 && type == WorkshopSupply.TYPE)
            BlockEntityTicker { world, _, _, entity -> (entity as WorkshopSupply).tickHeating(world as ServerLevel) }
        else null

    override fun onRemove(state: BlockState, level: Level, pos: BlockPos, next: BlockState, moving: Boolean) {
        if (!level.isClientSide && !next.`is`(this)) (level.getBlockEntity(pos) as? WorkshopSupply)?.drop()
        super.onRemove(state, level, pos, next, moving)
    }
}

class QuenchingBarrelBlock(properties: BlockBehaviour.Properties) : SupplyWorkshopBlock(properties, "trough") {
    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        super.createBlockStateDefinition(builder)
        builder.add(BarrelWater.LEVEL)
    }

    override fun useItemOn(
        stack: ItemStack, state: BlockState, level: Level, pos: BlockPos, player: Player,
        hand: InteractionHand, hit: BlockHitResult
    ): ItemInteractionResult {
        if (BarrelWater.fill(level, pos, player, hand)) return ItemInteractionResult.SUCCESS
        return super.useItemOn(stack, state, level, pos, player, hand, hit)
    }
}

class WorkshopSupply(pos: BlockPos, state: BlockState) : BlockEntity(TYPE, pos, state), SlotStorage {
    private var supply = ItemStack.EMPTY
    private var stock = ItemStack.EMPTY
    private var additive = ItemStack.EMPTY
    internal val heating = ThermalStations.Hearth(::setChanged)
    private var offline: StationContext? = null

    private fun storage(read: () -> ItemStack, write: (ItemStack) -> Unit) = object : SlotStorage {
        override fun size() = 1
        override fun get(slot: Int) = read()
        override fun set(slot: Int, stack: ItemStack) {
            write(stack.copy())
            setChanged()
        }
    }

    internal fun bindHeatingSlots(state: StationState) {
        state.bindSlots("fuel", this)
        state.bindSlots("stock", storage({ stock }, { stock = it }))
        state.bindSlots("additive", storage({ additive }, { additive = it }))
    }

    internal fun tickHeating(world: ServerLevel) {
        if (stock.isEmpty || !heating.needsDetachedTick()) return
        val context = offline ?: run {
            val type = Diegesis.stationFor(blockState).orElse(null) ?: return
            val state = StationState(type.schema())
            bindHeatingSlots(state)
            object : StationContext {
                override fun type() = type
                override fun state() = state
                override fun level() = world
                override fun pos() = worldPosition
                override fun blockState() = this@WorkshopSupply.blockState
                override fun facing(): Direction = blockState().getValue(WorkshopBlock.FACING)
                override fun users() = emptyList<Player>()
                override fun effect(effect: ResourceLocation, node: String?, data: CompoundTag) = Unit
            }.also { offline = it }
        }
        context.state().pollStorages()
        heating.tick(context)
    }

    override fun size() = 1
    override fun get(slot: Int): ItemStack = supply
    override fun set(slot: Int, stack: ItemStack) {
        supply = stack.copy()
        setChanged()
    }

    fun drop() {
        val level = level ?: return
        val items = listOf(supply, stock, additive)
        supply = ItemStack.EMPTY
        stock = ItemStack.EMPTY
        additive = ItemStack.EMPTY
        for (stack in items) if (!stack.isEmpty)
            Containers.dropItemStack(level, worldPosition.x + .5, worldPosition.y + .5, worldPosition.z + .5, stack)
    }

    override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.loadAdditional(tag, registries)
        supply = ItemStack.parseOptional(registries, tag.getCompound("supply"))
        stock = ItemStack.parseOptional(registries, tag.getCompound("stock"))
        additive = ItemStack.parseOptional(registries, tag.getCompound("additive"))
        heating.loadBatch(tag.getCompound("batch"))
    }

    override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.saveAdditional(tag, registries)
        if (!supply.isEmpty) tag.put("supply", supply.save(registries))
        if (!stock.isEmpty) tag.put("stock", stock.save(registries))
        if (!additive.isEmpty) tag.put("additive", additive.save(registries))
        val batch = heating.saveBatch()
        if (!batch.isEmpty) tag.put("batch", batch)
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

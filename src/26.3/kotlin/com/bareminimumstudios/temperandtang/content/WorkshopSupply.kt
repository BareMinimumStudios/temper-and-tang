package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.station.ThermalStations
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.pockyl.diegesis.api.Diegesis
import com.pockyl.diegesis.api.state.SlotStorage
import com.pockyl.diegesis.api.state.StationState
import com.pockyl.diegesis.api.station.StationContext
import net.minecraft.core.Direction
import net.minecraft.util.RandomSource
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.world.Containers
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.util.Prediction
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import com.mojang.serialization.Codec
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket

internal fun Player.returnVessel(stack: ItemStack) = inventory.placeItemBackInInventory(stack, Prediction.SERVER_ONLY)

private val firedStations = setOf("hearth", "alloy_forge", "nether_alloy_forge")

internal fun bindWorkshopItems(context: StationContext) {
    if (context.isClientSide || context.blockState().block !is SupplyWorkshopBlock) return
    if (context.level().getBlockState(context.pos()).block != context.blockState().block) return
    val level = context.level()
    val state = level.getBlockState(context.pos())
    if (state.getValue(WorkshopBlock.PART) != 0) return
    val supply = level.getBlockEntity(context.pos()) as? WorkshopSupply
        ?: WorkshopSupply(context.pos(),state).also { level.setBlockEntity(it) }
    supply.bindBench(context)
}

open class SupplyWorkshopBlock(properties: BlockBehaviour.Properties, val kind: String) : WorkshopBlock(properties, kind), EntityBlock {
    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity? =
        if (state.getValue(PART) == 0) WorkshopSupply(pos, state) else null

    override fun <T : BlockEntity> getTicker(level: Level, state: BlockState, type: BlockEntityType<T>): BlockEntityTicker<T>? =
        if (level is ServerLevel && kind in firedStations && state.getValue(PART) == 0 && type == WorkshopSupply.TYPE)
            BlockEntityTicker { world, _, _, entity -> (entity as WorkshopSupply).tickHeating(world as ServerLevel) }
        else null

}

class HeatedWorkshop(properties: BlockBehaviour.Properties,kind:String): SupplyWorkshopBlock(properties,kind) {
    init { registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT,false)) }
    override fun createBlockStateDefinition(builder:StateDefinition.Builder<Block,BlockState>) {
        super.createBlockStateDefinition(builder)
        builder.add(BlockStateProperties.LIT)
    }
}

class QuenchingBarrelBlock(properties: BlockBehaviour.Properties) : SupplyWorkshopBlock(properties, "trough") {
    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        super.createBlockStateDefinition(builder)
        builder.add(BarrelWater.LEVEL)
    }

    override fun tick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
        val trough = level.getBlockEntity(pos) as? WorkshopSupply ?: return
        BarrelWater.resumeClosed(trough)
    }
}

class WorkshopSupply(pos: BlockPos, state: BlockState) : BlockEntity(TYPE, pos, state), SlotStorage {
    internal var supply = ItemStack.EMPTY
    internal var stock = ItemStack.EMPTY
    internal var additive = ItemStack.EMPTY
    internal val heating = ThermalStations.Hearth(::publish)
    private var offline: StationContext? = null

    // 0 is idle, -1 is ready, otherwise the tick when the paid quench completes.
    internal var quenchOpen = false
    // Negative once the single lift attempt has been used, including on a miss.
    internal var quenchSpan = 0
    internal var quenchUntil = 0L
        set(value) {
            if (field == value) return
            field = value
            setChanged()
        }
    internal var necklace = false
    internal var settingStyle = 0
    internal var hammerPause: CompoundTag? = null
        set(value) { if (field!=null || value!=null) { field=value; setChanged() } }
    internal var hammerSession: Any? = null
    internal var bowPause: CompoundTag? = null
        set(value) {
            if (field != value) {
                field = value
                setChanged()
            }
        }
    internal val bench = linkedMapOf<String, ItemStack>()
    internal var waterY=0f
    internal var waterFrame=-10L
    internal var glow=false
    internal var cast=false
    internal var working=false
    internal var synced=0L
    internal var workTicks=0
    internal var workDuration=1
    private var syncAt=Long.MIN_VALUE
    internal fun publish() {
        setChanged()
        val world=level as? ServerLevel ?: return
        val state=blockState
        val on=heating.burning
        if(glow!=on) {
            glow=on
            world.chunkSource.lightEngine.checkBlock(worldPosition)
        }
        // A chunk update is collected after the tick, including any subsequent slot changes.
        if(syncAt!=world.gameTime) {
            syncAt=world.gameTime
            world.sendBlockUpdated(worldPosition,state,state,Block.UPDATE_CLIENTS)
        }
    }
    override fun getUpdatePacket()=ClientboundBlockEntityDataPacket.create(this)
    override fun getUpdateTag(registries:HolderLookup.Provider):CompoundTag {
        val tag=saveWithoutMetadata(registries)
        tag.remove("batch")
        tag.remove("bowWork")
        tag.remove("hammerWork")
        tag.putBoolean("fired",heating.burning)
        tag.putBoolean("working",heating.busy)
        tag.putLong("synced",level?.gameTime?:0L)
        tag.putInt("ticks",heating.elapsed)
        tag.putInt("duration",heating.duration)
        tag.putBoolean("cast",heating.readyForPickup)
        return tag
    }
    internal fun bindBench(context:StationContext) {
        if((blockState.block as? SupplyWorkshopBlock)?.kind in firedStations) return
        for((name,group) in context.type().schema().slotGroups()) {
            if(name=="water" || context.state().isBound(name))continue
            val n=group.size()
            context.state().bindSlots(name,object:SlotStorage {
                override fun size()=n
                private fun key(i:Int)=if(n==1)name else name+i
                override fun get(slot:Int)=bench[key(slot)]?:ItemStack.EMPTY
                override fun set(slot:Int,stack:ItemStack) {
                    if (name == "stone") {
                        necklace = false
                        settingStyle = 0
                    }
                    bowPause = null
                    hammerPause = null
                    if(stack.isEmpty)bench.remove(key(slot)) else bench[key(slot)]=stack.copy()
                    publish()
                }
            })
        }
    }


    private fun storage(read: () -> ItemStack, write: (ItemStack) -> Unit) = object : SlotStorage {
        override fun size() = 1
        override fun get(slot: Int) = read()
        override fun set(slot: Int, stack: ItemStack) {
            write(stack.copy())
            publish()
        }
    }

    internal fun bindHeatingSlots(state: StationState) {
        state.bindSlots("fuel", this)
        state.bindSlots("stock", storage({ stock }, { stock = it }))
        state.bindSlots("additive", storage({ additive }, { additive = it }))
    }

    private fun detached(world: ServerLevel):StationContext? {
        val context = offline ?: run {
            val type = Diegesis.stationFor(blockState).orElse(null) ?: return null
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
        return context
    }
    private var residual=0
    private var footprintChecked = false
    internal fun tickHeating(world: ServerLevel) {
        if (!footprintChecked && (world.gameTime + worldPosition.asLong()) % 20L == 0L)
            footprintChecked = (blockState.block as WorkshopBlock).clearRetired(world, worldPosition, blockState)
        if(heating.burning)residual=64 else if(residual>0)residual--
        val lit=residual>0
        if(blockState.getValue(BlockStateProperties.LIT)!=lit)
            world.setBlock(worldPosition,blockState.setValue(BlockStateProperties.LIT,lit),Block.UPDATE_CLIENTS)
        if (lit) {
            val hearth = (blockState.block as SupplyWorkshopBlock).kind == "hearth"
            val age = world.gameTime + worldPosition.x * 3L + worldPosition.y + worldPosition.z * 5L
            if (age % (if (hearth || !heating.burning) 13L else 4L) == 0L) {
                val d = blockState.getValue(WorkshopBlock.FACING)
                val side = if (hearth) .18 else 0.0
                val back = if (hearth) .0575 else .705
                val x = worldPosition.x + .5 - d.stepZ * side - d.stepX * back
                val z = worldPosition.z + .5 + d.stepX * side - d.stepZ * back
                val y = worldPosition.y + if (hearth) .61 else 1.92
                if (!hearth && heating.burning) {
                    world.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 0, .006, .062, -.003, 1.0)
                    if (age % 16L == 0L)
                        world.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y, z, 0, .004, .055, 0.0, 1.0)
                } else world.sendParticles(if (hearth && heating.burning) ParticleTypes.SMALL_FLAME else ParticleTypes.SMOKE,
                    x, y, z, 1, .072, .016, .065, .006)
            }
        }
        if (stock.isEmpty || !heating.needsDetachedTick()) return
        detached(world)?.let(heating::tick)
    }
    override fun size() = 1
    override fun get(slot: Int): ItemStack = supply
    override fun set(slot: Int, stack: ItemStack) {
        supply = stack.copy()
        publish()
    }

    internal var beforeDrop: (() -> Unit)? = null

    internal fun drainForRemoval(): List<ItemStack> {
        // Removal may happen before Diegesis closes the view, including when
        // another player breaks the block under an active workstation.
        val settle = beforeDrop
        beforeDrop = null
        settle?.invoke()
        if (quenchUntil > 0L) BarrelWater.finishDue(this)
        com.bareminimumstudios.temperandtang.station.AnvilProgress.settleRefining(this)
        hammerSession=null
        val items = listOf(supply, stock, additive)+bench.values.toList()
        bowPause = null
        hammerPause = null
        bench.clear()
        supply = ItemStack.EMPTY
        stock = ItemStack.EMPTY
        additive = ItemStack.EMPTY
        return items
    }

    fun drop() {
        val level = level ?: return
        if (level is ServerLevel) com.bareminimumstudios.temperandtang.station.WorkshopRecovery.beforeRemoval(this)
        for (stack in drainForRemoval()) if (!stack.isEmpty)
            Containers.dropItemStack(level, worldPosition.x + .5, worldPosition.y + .5, worldPosition.z + .5, stack)
    }

    override fun loadAdditional(input: ValueInput) {
        super.loadAdditional(input)
        quenchSpan = input.getIntOr("quenchSpan",0)
        quenchUntil = input.getLongOr("quenchUntil", 0L)
        supply = input.read("supply", ItemStack.CODEC).orElse(ItemStack.EMPTY)
        stock = input.read("stock", ItemStack.CODEC).orElse(ItemStack.EMPTY)
        additive = input.read("additive", ItemStack.CODEC).orElse(ItemStack.EMPTY)
        heating.loadBatch(input.read("batch", CompoundTag.CODEC).orElseGet(::CompoundTag))
        bowPause = null
        hammerPause = null
        bench.clear()
        input.read("bench", itemsCodec).ifPresent { bench.putAll(it) }
        bowPause = input.read("bowWork", CompoundTag.CODEC).orElseGet(::CompoundTag).takeUnless { it.isEmpty }
        hammerPause = input.read("hammerWork", CompoundTag.CODEC).orElseGet(::CompoundTag).takeUnless { it.isEmpty }
        necklace = input.getBooleanOr("necklace", false)
        settingStyle = input.getIntOr("settingStyle", 0)
        glow = input.getBooleanOr("fired", false)
        cast = input.getBooleanOr("cast", false)
        working = input.getBooleanOr("working", false)
        synced = input.getLongOr("synced", 0L)
        workTicks = input.getIntOr("ticks", 0)
        workDuration = input.getIntOr("duration", 1)
    }

    override fun saveAdditional(output: ValueOutput) {
        super.saveAdditional(output)
        if (quenchUntil > 0L) output.putInt("quenchSpan",quenchSpan)
        if (quenchUntil != 0L) output.putLong("quenchUntil", quenchUntil)
        if (necklace) output.putBoolean("necklace", true)
        if (settingStyle != 0) output.putInt("settingStyle", settingStyle)
        if (!supply.isEmpty) output.store("supply", ItemStack.CODEC, supply)
        if (!stock.isEmpty) output.store("stock", ItemStack.CODEC, stock)
        if (!additive.isEmpty) output.store("additive", ItemStack.CODEC, additive)
        if (bench.isNotEmpty()) output.store("bench", itemsCodec, bench)
        bowPause?.let { output.store("bowWork",CompoundTag.CODEC,it.copy()) }
        hammerPause?.let { output.store("hammerWork",CompoundTag.CODEC,it.copy()) }
        val batch = heating.saveBatch()
        if (!batch.isEmpty) output.store("batch", CompoundTag.CODEC, batch)
    }

    override fun preRemoveSideEffects(pos: BlockPos, state: BlockState) {
        drop()
        super.preRemoveSideEffects(pos, state)
    }

    companion object {
        private val itemsCodec = Codec.unboundedMap(Codec.STRING, ItemStack.CODEC)
        lateinit var TYPE: BlockEntityType<WorkshopSupply>
            private set

        fun createType(): BlockEntityType<WorkshopSupply> {
            val blocks = listOf("charcoal_hearth", "alloy_forge", "nether_alloy_forge", "quenching_trough","lapidary_bench","bowyers_bench","shaping_anvil","finishing_anvil")
                .map(TemperContent::block).toSet()
            return BlockEntityType(::WorkshopSupply, blocks).also { TYPE = it }
        }
    }
}

package com.bareminimumstudios.temperandtang

import com.bareminimumstudios.temperandtang.platform.chunkContaining
import com.bareminimumstudios.temperandtang.platform.chunkAlreadyForced
import com.bareminimumstudios.temperandtang.platform.blockDropsEnabled

import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty

import com.bareminimumstudios.temperandtang.content.*
import com.bareminimumstudios.temperandtang.smithing.*
import com.bareminimumstudios.temperandtang.station.ThermalStations as T
import com.pockyl.diegesis.api.state.SlotRef
import com.pockyl.diegesis.api.Diegesis
import net.minecraft.commands.CommandSourceStack
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.chat.Component
import net.minecraft.server.MinecraftServer
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.*
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3

/** Explicit isolated workshop checks; run in a disposable verification world. */
object WorkshopVerification {
    private data class Case(val fixture:CraftVerification.Fixture,val expected:Item,val count:Int,val duration:Int,val fuel:ItemStack, val refill: Boolean)
    private data class Job(val source:CommandSourceStack,val started:Long,val cases:List<Case>, val unattended: BlockPos)
    private val jobs=mutableMapOf<MinecraftServer,Job>()
    private data class Region(val source: CommandSourceStack, val positions: List<BlockPos>,
                              val tickets: List<ChunkPos>, val deadline: Long)
    private val regions = mutableMapOf<MinecraftServer, Region>()
    private fun release(server: MinecraftServer) {
        val region = regions.remove(server) ?: return
        region.tickets.forEach { region.source.level.setChunkForced(it.x, it.z, false) }
    }

    fun start(source: CommandSourceStack) {
        check(source.server !in regions)
        val center = BlockPos.containing(source.position)
        val origin = center.offset(2048, 0, 2048).atY(280)
        val positions = (0..2).flatMap { n ->
            Direction.Plane.HORIZONTAL.map { f -> origin.offset(n * 12, 0, f.ordinal * 12) }
        } + center
        val tickets = positions.map { chunkContaining(it) }.distinct().filterNot { chunkAlreadyForced(source.level, it) }
        regions[source.server] = Region(source, positions, tickets, source.level.gameTime + 600)
        tickets.forEach { source.level.setChunkForced(it.x, it.z, true) }
    }
    private fun begin(source:CommandSourceStack) {
        check(source.server !in jobs){"Workshop verification already running"}
        val cases=mutableListOf<Case>()
        try {
            geometry(source)
            fun add(station:String,primary:ItemStack,additive:ItemStack,fuel:ItemStack,expected:Item,count:Int,duration:Int, refill: Boolean = false) {
                val f=CraftVerification.Fixture(source,station)
                cases+=Case(f,expected,count,duration,fuel.copy(),refill)
                check(f.type.schema().slotGroups().getValue("stock").rules().accepts().test(primary)){"Stock slot rejects valid $station input: $primary"}
                f.put(T.STOCK,primary);f.put(T.ADDITIVE,additive);f.put(T.FUEL,fuel);f.press("heat")
                check(f.state.data().stringOrEmpty("status")=="heating"){"$station rejected fuel/recipe: ${f.state.data()}"}
                val remaining=f.state.getItem(T.FUEL)
                val remainder=WorkshopFuel.remainder(fuel)
                check(if(remainder.isEmpty)remaining.count==fuel.count-1 else ItemStack.isSameItemSameComponents(remaining,remainder)){"Fuel count/container lost"}
                f.press("heat");check(ItemStack.matches(remaining,f.state.getItem(T.FUEL))){"Repeated start spent fuel twice"}
            }
            val tin=TemperContent.item("tin_ingot");val bronze=TemperContent.item("bronze_ingot");val steel=TemperContent.item("steel_ingot")
            val base = TemperAndTang.config.heatingTicks.get()
            for ((metal, percent) in listOf(
                tin to 50, Items.GOLD_INGOT to 60, TemperContent.item("silver_ingot") to 70,
                Items.COPPER_INGOT to 80, bronze to 90, Items.IRON_INGOT to 100, steel to 150,
                Items.DIAMOND to 200, Items.NETHERITE_INGOT to 250
            )) {
                val fuel = if (metal == Items.IRON_INGOT) ItemStack(Items.OAK_PLANKS, 2) else ItemStack(Items.COAL)
                add("charcoal_hearth", ItemStack(metal), ItemStack.EMPTY, fuel, metal, 1, base * percent / 100)
            }
            add("charcoal_hearth", ItemStack(steel, 2), ItemStack.EMPTY, ItemStack(Items.COAL), steel, 2, 2 * (base * 150 / 100))
            val stamped = CraftMaterials.stamp(ItemStack(Items.IRON_SWORD), ForgeMaterial.STEEL)
            val blank = ThermalState.airCooled(ThermalState.unquenched(stamped, source.level), source.level)
            val reheat = checkNotNull(WorkshopPlans.heating(blank, source.level))
            check(reheat.perItem == base * 150 / 100 && ItemStack.matches(reheat.output, blank))
            check(WorkshopPlans.heating(ItemStack(Items.GOLDEN_PICKAXE), source.level)?.perItem == base * 60 / 100)
            for((raw,ingot) in listOf(Items.RAW_IRON to Items.IRON_INGOT,TemperContent.item("raw_tin") to tin,TemperContent.item("raw_silver") to TemperContent.item("silver_ingot"),TemperContent.item("silver_ore") to TemperContent.item("silver_ingot"))) {
                val input=ItemStack(raw)
                val refill = raw == Items.RAW_IRON
                add("charcoal_hearth",input,ItemStack.EMPTY,ItemStack(if (refill) Items.STICK else Items.COAL),ingot,1,HearthProcesses.duration(checkNotNull(WorkshopPlans.heating(input,source.level)),1),refill=refill)
            }
            add("alloy_forge",ItemStack(Items.COPPER_INGOT,3),ItemStack(tin),ItemStack(Items.OAK_PLANKS,2),bronze,4,200)
            add("alloy_forge",ItemStack(Items.IRON_INGOT),ItemStack(Items.COAL),ItemStack(Items.STICK),steel,1,240,refill=true)
            add("alloy_forge",ItemStack(Items.IRON_INGOT),ItemStack(Items.CHARCOAL),ItemStack(Items.COAL_BLOCK),steel,1,240)
            add("nether_alloy_forge",ItemStack(Items.IRON_INGOT),ItemStack(Items.CHARCOAL),ItemStack(Items.LAVA_BUCKET),steel,1,240)
            add("nether_alloy_forge",ItemStack(Items.COPPER_INGOT,3),ItemStack(tin),ItemStack(Items.BLAZE_ROD),bronze,4,200)
            add("nether_alloy_forge",ItemStack(Items.NETHERITE_SCRAP,4),ItemStack(Items.GOLD_INGOT,4),ItemStack(Items.CHARCOAL),Items.NETHERITE_INGOT,1,1200)
            for ((name, slot, item) in listOf(
                Triple("charcoal_hearth", T.FUEL, Items.COAL),
                Triple("shaping_anvil", T.HAMMER, TemperContent.item("smithing_hammer")),
                Triple("finishing_anvil", SlotRef.of("weapon"), Items.IRON_SWORD),
                Triple("lapidary_bench", SlotRef.of("metal"), Items.GOLD_INGOT),
                Triple("quenching_trough", T.STOCK, Items.IRON_INGOT),
                Triple("alloy_forge", T.STOCK, Items.IRON_INGOT),
                Triple("nether_alloy_forge", T.ADDITIVE, Items.GOLD_INGOT),
            )) {
                val pos = BlockPos.containing(source.position).above(8)
                val level = source.level
                val original = level.getBlockState(pos)
                check(original.isAir)
                level.setBlock(pos, TemperContent.block(name).defaultBlockState(), 3)
                try {
                    val first = CraftVerification.Fixture(source, name, pos)
                    val supply = ItemStack(item)
                    first.put(slot, supply)
                    if (name == "lapidary_bench") {
                        first.put(SlotRef.of("stone"), Lapidary.finished("diamond", 5).stack())
                        first.press("necklace")
                    }
                    first.close()
                    check(first.count(item) == 0) { "Unused supply was returned instead of retained: $name" }
                    val state = level.getBlockState(pos)
                    val saved = checkNotNull(level.getBlockEntity(pos)).saveWithFullMetadata(level.registryAccess())
                    val restored = checkNotNull(BlockEntity.loadStatic(pos, state, saved, level.registryAccess()))
                    level.setBlockEntity(restored)
                    val reopened = CraftVerification.Fixture(source, name, pos)
                    try {
                        check(ItemStack.matches(reopened.state.getItem(slot), supply)) { "Unused supply disappeared on reopen: $name" }
                        if (name == "lapidary_bench") {
                            check(reopened.state.getControl("kind") == 1f)
                            reopened.put(SlotRef.of("stone"), ItemStack.EMPTY)
                            check(!(restored as WorkshopSupply).necklace)
                        }
                        reopened.put(slot, ItemStack.EMPTY)
                    } finally {
                        reopened.close()
                    }
                } finally {
                    level.setBlock(pos, original, 3)
                }
            }
            val reject=CraftVerification.Fixture(source,"alloy_forge")
            try {reject.put(T.STOCK,ItemStack(Items.NETHERITE_SCRAP,4));reject.put(T.ADDITIVE,ItemStack(Items.GOLD_INGOT,4));reject.put(T.FUEL,ItemStack(Items.COAL));reject.press("heat");check(reject.state.getControl("progress")==0f && reject.state.getItem(T.FUEL).count==1 && reject.take().isEmpty)}finally{reject.close()}
            val cancel=CraftVerification.Fixture(source,"alloy_forge")
            cancel.put(T.STOCK,ItemStack(Items.IRON_INGOT));cancel.put(T.ADDITIVE,ItemStack(Items.CHARCOAL));cancel.put(T.FUEL,ItemStack(Items.OAK_PLANKS));cancel.press("heat");cancel.close()
            // A detached test session without block storage must return its inputs exactly once.
            cancel.close()
            check(cancel.count(Items.IRON_INGOT) == 1 && cancel.count(Items.CHARCOAL) == 1)
            check(cancel.state.getItem(T.STOCK).isEmpty && cancel.state.getItem(T.ADDITIVE).isEmpty && cancel.take().isEmpty)
            val hearth=CraftVerification.Fixture(source,"charcoal_hearth")
            try {check(!hearth.type.schema().slotGroups().getValue("additive").rules().accepts().test(ItemStack(tin)))}finally{hearth.close()}
            val unattended = BlockPos.containing(source.position).above(10)
            check(source.level.getBlockState(unattended).isAir)
            source.level.setBlock(unattended, TemperContent.block("alloy_forge").defaultBlockState(), 3)
            val detached = CraftVerification.Fixture(source, "alloy_forge", unattended)
            detached.put(T.STOCK, ItemStack(Items.COPPER_INGOT, 3))
            detached.put(T.ADDITIVE, ItemStack(tin))
            detached.put(T.FUEL, ItemStack(Items.STICK))
            // Close before the normal four-tick auto-start delay, without pressing Heat.
            detached.close()
            check((detached.logic as T.Hearth).burning && detached.state.getItem(T.FUEL).isEmpty) {
                "Leaving immediately after loading fuel did not start the forge"
            }
            jobs[source.server]=Job(source,source.level.gameTime,cases,unattended)
            TemperAndTang.logger.info("WORKSHOP_VERIFY_STARTED: counted alloys, normal fuels, lava container, cancellation and occupied station geometry")
        }catch(e:Exception){release(source.server);cases.forEach {it.fixture.close()};TemperAndTang.logger.error("WORKSHOP_VERIFY_FAILED",e);source.sendFailure(Component.literal(e.message?:"Workshop verification failed"))}
    }
    fun tick(server:MinecraftServer) {
        if (server !in jobs) {
            val region = regions[server] ?: return
            val level = region.source.level
            // Newly generated chunks can accept block changes before item queries see drops.
            val waiting = region.positions.firstOrNull { !level.isPositionEntityTicking(it) }
            if (waiting != null) {
                if (level.gameTime >= region.deadline) {
                    release(server)
                    val message = "Workshop test chunk did not start ticking at $waiting"
                    TemperAndTang.logger.error("WORKSHOP_VERIFY_FAILED: $message")
                    region.source.sendFailure(Component.literal(message))
                }
                return
            }
            begin(region.source)
        }
        val job=jobs[server]?:return
        try {
            job.cases.forEach {it.fixture.tick()}
            val elapsed = job.source.level.gameTime - job.started
            for (case in job.cases) {
                if (case.refill || elapsed > case.duration) continue
                val ready = !case.fixture.state.getOutput("result").isEmpty
                val state = case.fixture.state
                check(state.data().intOrZero("seconds_left") == (case.duration - elapsed.toInt() + 19) / 20)
                if (ready) check(state.getControl("progress") == 100f && state.data().intOrZero("yield") == case.count)
                check(ready == (elapsed == case.duration.toLong())) {
                    "Unexpected completion time for ${case.expected} x${case.count} at tick $elapsed (expected ${case.duration})"
                }
            }
            if (elapsed == 160L) {
                val detached = CraftVerification.Fixture(job.source, "alloy_forge", job.unattended)
                check(detached.state.data().stringOrEmpty("status") == "fuel_paused" &&
                    detached.state.getControl("progress") == 50f) { "The closed forge did not pause as expected: ${detached.state.data()} at ${detached.state.getControl("progress")}%" }
                detached.close()
                val level = job.source.level
                val state = level.getBlockState(job.unattended)
                val saved = checkNotNull(level.getBlockEntity(job.unattended)).saveWithFullMetadata(level.registryAccess())
                level.setBlockEntity(checkNotNull(BlockEntity.loadStatic(job.unattended, state, saved, level.registryAccess())))
                val restored = CraftVerification.Fixture(job.source, "alloy_forge", job.unattended)
                check(restored.state.getControl("progress") == 50f)
                restored.put(T.FUEL, ItemStack(Items.STICK))
                restored.close()
                for (case in job.cases.filter { it.refill }) {
                    val fixture = case.fixture
                    val burn = WorkshopFuel.burnTime(case.fuel, fixture.context.level(), fixture.context.pos())
                    val pausedProgress = 100f * burn / case.duration
                    check(fixture.state.data().stringOrEmpty("status") == "fuel_paused")
                    check(fixture.state.getControl("progress") == pausedProgress && fixture.take().isEmpty)
                    fixture.put(T.FUEL, ItemStack(Items.STICK, 3))
                }
            }
            if (elapsed == 320L) {
                val completed = CraftVerification.Fixture(job.source, "alloy_forge", job.unattended)
                check(completed.state.getControl("progress") == 100f)
                check(completed.state.data().intOrZero("yield") == 4 && completed.state.data().intOrZero("seconds_left") == 0)
                val result = completed.take()
                check(result.item == TemperContent.item("bronze_ingot") && result.count == 4 && completed.take().isEmpty)
                completed.close()
                job.source.level.removeBlock(job.unattended, false)
            }
            if(elapsed<1202)return
            for(case in job.cases){val f=case.fixture;val result=f.take();check(result.item==case.expected && result.count==case.count){"Unexpected alloy result: $result"};check(f.take().isEmpty){"Output could be taken twice"};check(f.state.getItem(T.STOCK).isEmpty && f.state.getItem(T.ADDITIVE).isEmpty){"Alloy inputs not consumed exactly"}}
            jobs.remove(server);job.cases.forEach {it.fixture.close()}
            release(server)
            TemperAndTang.logger.info("WORKSHOP_VERIFY_PASSED: ${job.cases.size} timed batches including passive heating and raw iron/tin/silver and silver ore refining; both carbon types; wood/stick/block/blaze/lava fuels; bucket returned; direct netherite; no duplicate output; cancellation; four-facing multiblocks")
            job.source.sendSuccess({Component.literal("Workshop verification passed.")},false)
        }catch(e:Exception){jobs.remove(server);job.cases.forEach {it.fixture.close()};job.source.level.removeBlock(job.unattended, false);release(server);TemperAndTang.logger.error("WORKSHOP_VERIFY_FAILED",e)}
    }
    fun stop(server:MinecraftServer){release(server);jobs.remove(server)?.cases?.forEach {it.fixture.close()}}
    private fun geometry(source:CommandSourceStack){
        val level=source.level;val origin=BlockPos.containing(source.position).offset(2048,0,2048).atY(280)
        for((number,name)in listOf("charcoal_hearth","alloy_forge","nether_alloy_forge").withIndex())for(facing in Direction.Plane.HORIZONTAL){
            val block=TemperContent.block(name) as WorkshopBlock;val state=block.defaultBlockState().setValue(WorkshopBlock.FACING,facing);val root=origin.offset(number*12,0,facing.ordinal*12)
            val occupied=block.occupied(root,state);check(occupied.all {level.getBlockState(it).isAir}){"Diagnostic region occupied"}
            try {
                level.getEntitiesOfClass(ItemEntity::class.java,AABB(root).inflate(5.0)).forEach {it.discard()}
                val context = object : BlockPlaceContext(level, null, InteractionHand.MAIN_HAND, ItemStack(block),
                    BlockHitResult(Vec3.atCenterOf(root), Direction.UP, root, false)) {
                    override fun getHorizontalDirection() = facing.opposite
                }
                val blocked = occupied.last()
                level.setBlock(blocked, Blocks.STONE.defaultBlockState(), 3)
                check(block.getStateForPlacement(context) == null) { "Placement accepted a blocked station footprint" }
                level.removeBlock(blocked, false)
                check(block.getStateForPlacement(context) == state) { "Clear station footprint refused placement" }
                level.setBlock(root,state,3)
                level.setBlock(blocked,Blocks.STONE.defaultBlockState(),3)
                check(!WorkshopBlock.ensureSpace(level,root,state) && level.getBlockState(blocked).`is`(Blocks.STONE)){"Legacy assembly overwrote a neighbor"}
                level.removeBlock(blocked,false)
                check(WorkshopBlock.ensureSpace(level,root,state)){"Legacy root could not reserve clear space"}
                block.setPlacedBy(level,root,state,null,ItemStack(block))
                check(occupied.size==block.width*block.depth*block.height)
                val oldCells = if (name == "charcoal_hearth") listOf(2, 3) else listOf(1, 3, 5, 7)
                for (id in oldCells) {
                    val old = root.relative(facing.clockWise, id and 1)
                        .relative(facing.opposite, (id shr 1) and 1).above(id shr 2)
                    check(old !in occupied && level.getBlockState(old).isAir)
                    level.setBlock(old, state.setValue(WorkshopBlock.PART, id), 3)
                    check(block.clearRetired(level, root, state))
                    check(level.getBlockState(old).isAir && level.getBlockState(root) == state)
                    level.setBlock(old, Blocks.STONE.defaultBlockState(), 3)
                    check(block.clearRetired(level, root, state) && level.getBlockState(old).`is`(Blocks.STONE))
                    level.removeBlock(old, false)
                }
                for(pos in occupied){val part=level.getBlockState(pos);check(part.`is`(block) && block.root(pos,part)==root);val type=Diegesis.stationFor(part).orElseThrow();check(type.anchor().resolve(level,pos,part)==root);val shape=part.getShape(level,pos);if(!shape.isEmpty){val b=shape.bounds();check(b.minX>=0 && b.minY>=0 && b.minZ>=0 && b.maxX<=1 && b.maxY<=1 && b.maxZ<=1)}}
                val region=AABB(root).inflate(5.0);check(level.getEntitiesOfClass(ItemEntity::class.java,region).isEmpty())
                val loot=Block.getDrops(state,level,root,null)
                check(loot.sumOf {if(it.item==Item.byBlock(block))it.count else 0}==1){"Root loot invalid for $name: $loot table=${block.lootTable}"}
                val supply = level.getBlockEntity(root) as WorkshopSupply
                supply.set(0, ItemStack(Items.COAL, 2))
                level.destroyBlock(occupied.last(),true)
                check(occupied.all {level.getBlockState(it).isAir}){"Orphaned station part"}
                val drops=level.getEntitiesOfClass(ItemEntity::class.java,region);check(drops.sumOf {if(it.item.item==Item.byBlock(block))it.item.count else 0}==1){"Station did not drop exactly once: $name $facing drops=$drops tileDrops=${blockDropsEnabled(level)}"}
                check(drops.filter { it.item.`is`(Items.COAL) }.sumOf { it.item.count } == 2) { "Stored fuel was lost or duplicated on break: $name" }
                drops.forEach {it.discard()}
            }finally{occupied.forEach {if(level.getBlockState(it).`is`(block))level.removeBlock(it,false)}}
        }
    }
}

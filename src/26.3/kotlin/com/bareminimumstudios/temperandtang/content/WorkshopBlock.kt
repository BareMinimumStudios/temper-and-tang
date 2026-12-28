package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.platform.workshopMessage

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.block.*
import net.minecraft.world.level.block.state.*
import net.minecraft.world.level.block.state.properties.*
import net.minecraft.world.level.material.PushReaction
import net.minecraft.world.phys.shapes.*
import net.minecraft.world.phys.shapes.BooleanOp

/** A single owned station spanning real occupied cells; every part anchors to the same session. */
open class WorkshopBlock(properties:BlockBehaviour.Properties,kind:String):Block(properties.pushReaction(PushReaction.IMMOVEABLE)) {
    val width=if(kind=="hearth" || kind=="jeweler" || kind=="bowyer")2 else 1
    val depth=if(kind=="alloy_forge" || kind=="nether_alloy_forge")2 else 1
    val height=if(kind == "alloy_forge" || kind == "nether_alloy_forge")2 else 1
    // Preserve the original x + 2*z + 4*y part IDs when shrinking an existing workshop.
    private val cells = List(8) { id -> BlockPos(id and 1, id shr 2, (id shr 1) and 1) }
    private val activeParts = cells.indices.filter { id ->
        val cell = cells[id]
        cell.x < width && cell.y < height && cell.z < depth
    }
    private val retired = when (kind) {
        "hearth" -> listOf(2, 3)
        "alloy_forge", "nether_alloy_forge" -> listOf(1, 3, 5, 7)
        else -> emptyList()
    }

    internal fun clearRetired(level: Level, root: BlockPos, state: BlockState): Boolean {
        val facing = state.getValue(FACING)
        for (id in retired) {
            val pos = root.offset(offset(id, facing))
            if (!level.hasChunkAt(pos)) return false
            val old = level.getBlockState(pos)
            if (old.`is`(this) && old.getValue(PART) == id && old.getValue(FACING) == facing)
                level.removeBlock(pos, false)
        }
        return true
    }
    private val parts=WorkshopShapes.parts(kind)
    private fun turns(facing:Direction)=when(facing){Direction.EAST->1;Direction.SOUTH->2;Direction.WEST->3;else->0}
    private fun offset(index:Int,facing:Direction):BlockPos {var p=cells.getOrElse(index){BlockPos.ZERO};repeat(turns(facing)){p=BlockPos(-p.z,p.y,p.x)};return p}
    private val shapes=Direction.Plane.HORIZONTAL.associateWith {facing->cells.indices.map {index->
        if (index !in activeParts) return@map Shapes.empty()
        val off=offset(index,facing)
        parts.map {box->var b=box.copyOf();repeat(turns(facing)){b=doubleArrayOf(16-b[5],b[1],b[0],16-b[2],b[4],b[3])};
            Shapes.joinUnoptimized(Block.box(b[0]-off.x*16,b[1]-off.y*16,b[2]-off.z*16,b[3]-off.x*16,b[4]-off.y*16,b[5]-off.z*16),Shapes.block(),BooleanOp.AND)
        }.fold(Shapes.empty(),Shapes::or)
    }}
    init {registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(PART,0))}
    override fun createBlockStateDefinition(builder:StateDefinition.Builder<Block,BlockState>){builder.add(FACING,PART)}
    fun root(pos:BlockPos,state:BlockState)=pos.subtract(offset(state.getValue(PART),state.getValue(FACING)))
    fun occupied(pos:BlockPos,state:BlockState)=activeParts.map {pos.offset(offset(it,state.getValue(FACING)))}
    override fun getStateForPlacement(context:BlockPlaceContext):BlockState? {
        val state=defaultBlockState().setValue(FACING,context.horizontalDirection.opposite)
        val level = context.level
        for ((index, pos) in occupied(context.clickedPos, state).withIndex()) {
            if (!level.isInWorldBounds(pos) || !level.worldBorder.isWithinBounds(pos) ||
                !level.hasChunkAt(pos) || !level.getBlockState(pos).canBeReplaced(context)) return null
            if (index != 0 && !level.isUnobstructed(state.setValue(PART, activeParts[index]), pos, CollisionContext.empty())) return null
        }
        return state
    }
    override fun setPlacedBy(level:Level,pos:BlockPos,state:BlockState,placer:LivingEntity?,stack:ItemStack){
        super.setPlacedBy(level,pos,state,placer,stack)
        if(!level.isClientSide)for(i in activeParts.drop(1))level.setBlock(pos.offset(offset(i,state.getValue(FACING))),state.setValue(PART,i),3)
    }
    override fun affectNeighborsAfterRemoval(state:BlockState,level:ServerLevel,pos:BlockPos,moving:Boolean){
        if(!level.getBlockState(pos).`is`(this)){
            val root=root(pos,state)
            if(state.getValue(PART)==0){
                for(i in activeParts.drop(1) + retired){val p=root.offset(offset(i,state.getValue(FACING)));val s=level.getBlockState(p)
                    if(s.`is`(this) && s.getValue(FACING)==state.getValue(FACING) && s.getValue(PART)==i)level.removeBlock(p,false)
                }
            }else if(state.getValue(PART) in activeParts){val main=level.getBlockState(root);if(main.`is`(this) && main.getValue(PART)==0 && main.getValue(FACING)==state.getValue(FACING))level.destroyBlock(root,true)}
        }
        super.affectNeighborsAfterRemoval(state,level,pos,moving)
    }
    override fun playerWillDestroy(level:Level,pos:BlockPos,state:BlockState,player:Player):BlockState {
        // A secondary part normally destroys the root with drops in onRemove.
        // Apply the same harvesting requirement as breaking the root directly.
        if (!level.isClientSide && state.getValue(PART) != 0 && state.getValue(PART) in activeParts) {
            val posRoot = root(pos, state)
            val main = level.getBlockState(posRoot)
            if (main.`is`(this) && main.getValue(PART) == 0 && main.getValue(FACING) == state.getValue(FACING) &&
                (player.isCreative || !player.hasCorrectToolForDrops(main))) {
                level.destroyBlock(posRoot, false)
            }
        }
        return super.playerWillDestroy(level,pos,state,player)
    }
    override fun rotate(state:BlockState,rotation:Rotation)=state.setValue(FACING,rotation.rotate(state.getValue(FACING)))
    override fun mirror(state:BlockState,mirror:Mirror)=state.rotate(mirror.getRotation(state.getValue(FACING)))
    override fun getShape(state:BlockState,level:BlockGetter,pos:BlockPos,context:CollisionContext)=shapes.getValue(state.getValue(FACING)).getOrElse(state.getValue(PART)){Shapes.empty()}
    companion object {
        val FACING=BlockStateProperties.HORIZONTAL_FACING
        val PART=IntegerProperty.create("part",0,7)
        fun ensureSpace(level:Level,pos:BlockPos,state:BlockState,player:Player?=null):Boolean {
            val block=state.block as? WorkshopBlock?:return true
            val root=block.root(pos,state);val facing=state.getValue(FACING)
            val missing=block.activeParts.drop(1).filter {i->val p=root.offset(block.offset(i,facing));val current=level.getBlockState(p);!(current.`is`(block) && current.getValue(PART)==i && current.getValue(FACING)==facing)}
            if(missing.any {i->val p=root.offset(block.offset(i,facing));!level.isInWorldBounds(p) || !level.getBlockState(p).canBeReplaced()}){
                if(!level.isClientSide)player?.workshopMessage(Component.translatable("temperandtang.station.clear_space"),true)
                return false
            }
            if(!level.isClientSide)for(i in missing)level.setBlock(root.offset(block.offset(i,facing)),state.setValue(PART,i),3)
            return true
        }
        fun anchor(level:BlockGetter,pos:BlockPos,state:BlockState)= (state.block as? WorkshopBlock)?.root(pos,state)?:pos
        fun span(level:BlockGetter,pos:BlockPos):List<BlockPos>{val state=level.getBlockState(pos);return (state.block as? WorkshopBlock)?.occupied(pos,state)?.filter {it!=pos}?:emptyList()}
    }
}

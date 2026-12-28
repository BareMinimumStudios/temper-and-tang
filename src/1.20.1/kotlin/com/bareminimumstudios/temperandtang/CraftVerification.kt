package com.bareminimumstudios.temperandtang

import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.platform.*
import com.mojang.authlib.GameProfile
import com.pockyl.diegesis.api.Diegesis
import com.pockyl.diegesis.api.state.*
import com.pockyl.diegesis.api.station.StationContext
import com.pockyl.diegesis.impl.action.ActionHandler
import com.pockyl.diegesis.impl.action.StationAction
import net.minecraft.commands.CommandSourceStack
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import java.util.UUID

object CraftVerification {
    internal class Fixture(val source:CommandSourceStack,name:String, private val stationPos: BlockPos? = null, smithId:UUID=UUID.randomUUID()) {
        val type=Diegesis.stationType(TemperAndTang.id(name)).orElseThrow()
        val state=StationState(type.schema())
        var creativeMode = false
        val player=object:WorkshopFixturePlayer(source.level,BlockPos.ZERO,GameProfile(smithId,"SmithFixture")) {
            override fun isSpectator()=false
            override fun isCreative()=creativeMode
        }.also {
            it.experienceLevel=10
            if (name in setOf("charcoal_hearth","alloy_forge","nether_alloy_forge","shaping_anvil","quenching_trough"))
                it.setItemSlot(EquipmentSlot.OFFHAND, ItemStack(TemperContent.item("wooden_tongs")))
        }
        private val operators = mutableListOf(player)
        var sparks=0
        var patternList: CompoundTag? = null
        val context=object:StationContext {
            override fun type()=type
            override fun state()=state
            override fun level()=source.level
            override fun pos()=stationPos ?: BlockPos.containing(source.position)
            override fun blockState()=stationPos?.let(source.level::getBlockState) ?: TemperContent.block(name).defaultBlockState()
            override fun facing()=Direction.NORTH
            override fun users() = operators
            override fun effect(effect:ResourceLocation,node:String?,data:CompoundTag) {
                if (effect == TemperAndTang.id("hammer_strike")) sparks++
                if (effect == TemperAndTang.id("pattern_list")) patternList = data
            }
        }
        val logic=type.logic().create(context)
        init {logic.onOpen(context,player)}
        fun put(slot:SlotRef,stack:ItemStack) {state.setItem(slot,stack.copy());logic.onSlotChanged(context,slot);logic.updateOutputs(context)}
        fun press(key:String,custom:Boolean=true,data:CompoundTag=CompoundTag()) {ActionHandler.apply(context,logic,player,if(custom)StationAction.Custom(key,data)else StationAction.Press(key))}
        fun tick()=logic.tick(context)
        fun take()=logic.takeOutput(context,player,"result")
        fun close() {
            // Match ActiveStation.removeUser, including when the last user leaves.
            operators.clear()
            logic.onClose(context, player)
            ActionHandler.returnItems(context, logic, player, true)
        }
        fun count(item:Item)=player.inventory.storageItems().filter {it.item==item}.sumOf {it.count}
    }
}

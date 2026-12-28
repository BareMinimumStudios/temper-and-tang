package com.bareminimumstudios.temperandtang.legacy

import java.util.UUID
import net.fabric_extras.ranged_weapon.api.AttributeModifierIDs as RangedIds
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.entity.ai.attributes.AttributeModifier as Vanilla
import net.minecraft.world.entity.ai.attributes.Attributes as Native
import net.minecraft.world.entity.ai.attributes.RangedAttribute
import net.minecraft.world.item.ItemStack

typealias EquipmentSlotGroup = EquipmentSlot
internal object Attributes {
    val ARMOR = Native.ARMOR
    val ARMOR_TOUGHNESS = Native.ARMOR_TOUGHNESS
    val ATTACK_DAMAGE = Native.ATTACK_DAMAGE
    val ATTACK_KNOCKBACK = Native.ATTACK_KNOCKBACK
    val ATTACK_SPEED = Native.ATTACK_SPEED
    val KNOCKBACK_RESISTANCE = Native.KNOCKBACK_RESISTANCE
    val LUCK = Native.LUCK
    val MOVEMENT_SPEED = Native.MOVEMENT_SPEED
    val extra = mutableMapOf<String,Attribute>()
    private fun stat(key:String, base:Double = 0.0) = RangedAttribute("attribute.temperandtang.$key",base,-10.0,100.0)
        .setSyncable(true).also {extra[key]=it}
    val BLOCK_BREAK_SPEED = stat("block_break_speed",1.0)
    val MINING_EFFICIENCY = stat("mining_efficiency")
    val OXYGEN_BONUS = stat("oxygen_bonus")
    val SAFE_FALL_DISTANCE = stat("safe_fall_distance")
    val SNEAKING_SPEED = stat("sneaking_speed")
    val SUBMERGED_MINING_SPEED = stat("submerged_mining_speed")
    val SWEEPING_DAMAGE_RATIO = stat("sweeping_damage_ratio")
    val WATER_MOVEMENT_EFFICIENCY = stat("water_movement_efficiency")
}
data class AttributeModifier(val raw:Vanilla) {
    enum class Operation { ADD_VALUE, ADD_MULTIPLIED_BASE, ADD_MULTIPLIED_TOTAL }
    constructor(key:ResourceLocation,value:Double,op:Operation):this(
        Vanilla(if (key == RangedIds.WEAPON_DAMAGE_ID) RangedIds.WEAPON_DAMAGE_UUID else UUID.nameUUIDFromBytes(key.toString().toByteArray()),key.toString(),value,Vanilla.Operation.fromValue(op.ordinal)))
    fun operation()=Operation.entries[raw.operation.toValue()]
    fun amount()=raw.amount
    fun id():ResourceLocation = when(raw.id) {
        RangedIds.WEAPON_DAMAGE_UUID -> RangedIds.WEAPON_DAMAGE_ID
        RangedIds.WEAPON_PULL_TIME_UUID -> RangedIds.WEAPON_PULL_TIME_ID
        RangedIds.WEAPON_VELOCITY_UUID -> RangedIds.WEAPON_VELOCITY_ID
        else -> ResourceLocation.tryParse(raw.name) ?: ResourceLocation("legacy",raw.id.toString())
    }
}
class ItemAttributeModifiers(private val entries:List<Entry>) {
    data class Entry(private val attr:Attribute,private val mod:AttributeModifier,private val group:EquipmentSlot) {
        fun attribute()=attr
        fun modifier()=mod
        fun slot()=group
    }
    class Builder {
        private val elements=mutableListOf<Entry>()
        fun add(a:Attribute,m:AttributeModifier,slot:EquipmentSlot)=apply{elements.add(Entry(a,m,slot))}
        fun build()=ItemAttributeModifiers(elements.toList())
    }
    fun modifiers()=entries
    fun store(stack:ItemStack) {
        stack.removeTagKey("AttributeModifiers")
        for (e in entries) stack.addAttributeModifier(e.attribute(),e.modifier().raw,e.slot())
    }
    companion object {val EMPTY=ItemAttributeModifiers(emptyList());fun builder()=Builder()}
}

package com.bareminimumstudios.temperandtang.legacy

import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.StringTag
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Rarity
import net.minecraft.world.item.CrossbowItem
import com.bareminimumstudios.temperandtang.platform.workshopModifiers

// Preserve foreign NBT when a workshop operation updates custom data.
class CustomData private constructor(private val tag: CompoundTag) {
    fun copyTag() = tag.copy()
    companion object {
        val EMPTY = CustomData(CompoundTag())
        fun of(tag:CompoundTag) = CustomData(tag.copy())
        fun update(key:StackKey<CustomData>,stack:ItemStack,edit:(CompoundTag)->Unit) {
            stack.set(key,of(stack.getOrDefault(key,EMPTY).copyTag().also(edit)))
        }
    }
}
class ItemLore(private val text:List<Component>) {
    fun lines()=text
    companion object { val EMPTY=ItemLore(emptyList()) }
}
class StackKey<T>(val read:ItemStack.()->T?,val write:ItemStack.(T)->Unit)
private const val DATA="temperandtang:data"
internal object DataComponents {
    val CUSTOM_DATA=StackKey<CustomData>({
        tag?.takeIf { it.contains(DATA,10) }?.let { CustomData.of(it.getCompound(DATA)) }
    },{
        val nbt=it.copyTag()
        if(nbt.isEmpty) removeTagKey(DATA) else orCreateTag.put(DATA,nbt)
    })
    val CUSTOM_NAME=StackKey<Component>({if(hasCustomHoverName()) hoverName else null},{setHoverName(it)})
    val ITEM_NAME=StackKey<Component>({tag?.getString("temperandtang:name")?.takeIf(String::isNotEmpty)?.let { Component.Serializer.fromJson(it) }},{
        orCreateTag.putString("temperandtang:name",Component.Serializer.toJson(it))
    })
    val MAX_DAMAGE=StackKey<Int>({ maxDamage },{orCreateTag.putInt("temperandtang:max_damage",it)})
    val RARITY=StackKey<Rarity>({rarity},{orCreateTag.putString("temperandtang:rarity",it.name)})
    val LORE=StackKey<ItemLore>({
        getTagElement("display")?.getList("Lore",8)?.let { tags ->
            ItemLore(tags.mapNotNull { Component.Serializer.fromJson(it.asString) })
        }
    },{
        val list=ListTag()
        for (line in it.lines()) list.add(StringTag.valueOf(Component.Serializer.toJson(line)))
        getOrCreateTagElement("display").put("Lore",list)
    })
    val ATTRIBUTE_MODIFIERS=StackKey<ItemAttributeModifiers>({workshopModifiers()},{it.store(this)})
    val CHARGED_PROJECTILES=StackKey<Charge>({Charge(!CrossbowItem.isCharged(this))},{error("Read-only")})
    class Charge(val isEmpty:Boolean)
    val CUSTOM_MODEL_DATA=StackKey<Int>({tag?.takeIf { it.contains("CustomModelData") }?.getInt("CustomModelData")},{orCreateTag.putInt("CustomModelData",it)})
    val UNBREAKABLE=StackKey<Boolean>({tag?.getBoolean("Unbreakable")?.takeIf{it}},{orCreateTag.putBoolean("Unbreakable",it)})
}
internal fun <T> ItemStack.get(key:StackKey<T>)=key.read(this)
internal fun <T> ItemStack.has(key:StackKey<T>)=get(key)!=null
internal fun <T> ItemStack.getOrDefault(key:StackKey<T>,fallback:T)=get(key)?:fallback
internal fun <T> ItemStack.set(key:StackKey<T>,value:T)=key.write(this,value)
internal fun ItemStack.remove(key:StackKey<*>) {
    when(key){
        DataComponents.CUSTOM_DATA -> removeTagKey(DATA)
        DataComponents.ITEM_NAME -> removeTagKey("temperandtang:name")
        DataComponents.CUSTOM_NAME -> resetHoverName()
        else -> error("Unsupported workshop key")
    }
}
internal object LegacyTickRate {
    const val isFrozen=false
    fun tickrate()=20f
}

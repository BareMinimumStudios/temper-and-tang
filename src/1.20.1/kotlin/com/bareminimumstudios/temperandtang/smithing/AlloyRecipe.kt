package com.bareminimumstudios.temperandtang.smithing

import net.minecraft.core.NonNullList
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.*
import com.google.gson.JsonObject
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.world.inventory.CraftingContainer
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.core.RegistryAccess
import net.minecraft.world.level.Level

data class AlloyInput(val primary:ItemStack,val additive:ItemStack):SimpleContainer(primary, additive)

/** Counted common-tag ingredients; no item replacement or hard dependency on another content mod. */
class AlloyRecipe(private val key:ResourceLocation,val primary:Ingredient,val primaryCount:Int,val additive:Ingredient,val additiveCount:Int,val result:ItemStack,val cookingTime:Int,val requiresAdvanced:Boolean=false):Recipe<AlloyInput> {
    override fun getId()=key
    override fun matches(input:AlloyInput,level:Level)=primary.test(input.primary) && additive.test(input.additive) && input.primary.count>=primaryCount && input.additive.count>=additiveCount
    override fun assemble(input:AlloyInput,provider:RegistryAccess)=result.copy()
    override fun canCraftInDimensions(width:Int,height:Int)=width*height>=2
    override fun getResultItem(provider:RegistryAccess)=result
    override fun getIngredients()=NonNullList.of(Ingredient.EMPTY,primary,additive)
    override fun getSerializer()=AlloyRecipes.SERIALIZER
    override fun getType()=AlloyRecipes.TYPE
    override fun isSpecial()=true
}

object AlloyRecipes {
    val TYPE:RecipeType<AlloyRecipe> = object:RecipeType<AlloyRecipe>{override fun toString()="temperandtang:alloying"}
    val SERIALIZER:RecipeSerializer<AlloyRecipe> = object:RecipeSerializer<AlloyRecipe> {
        override fun fromJson(id:ResourceLocation,json:JsonObject) = AlloyRecipe(id,
            Ingredient.fromJson(json["primary"]), GsonHelper.getAsInt(json,"primary_count").also { require(it in 1..8) },
            Ingredient.fromJson(json["additive"]), GsonHelper.getAsInt(json,"additive_count").also { require(it in 1..8) },
            ShapedRecipe.itemStackFromJson(json.getAsJsonObject("result")),
            GsonHelper.getAsInt(json,"cookingtime",200).also { require(it in 1..12000) },
            GsonHelper.getAsBoolean(json,"requires_advanced_furnace",false))
        override fun fromNetwork(id:ResourceLocation,b:FriendlyByteBuf) = AlloyRecipe(id,
            Ingredient.fromNetwork(b),b.readVarInt(),Ingredient.fromNetwork(b),b.readVarInt(),
            b.readItem(),b.readVarInt(),b.readBoolean())
        override fun toNetwork(b:FriendlyByteBuf,r:AlloyRecipe) {
            r.primary.toNetwork(b)
            b.writeVarInt(r.primaryCount)
            r.additive.toNetwork(b)
            b.writeVarInt(r.additiveCount)
            b.writeItem(r.result)
            b.writeVarInt(r.cookingTime)
            b.writeBoolean(r.requiresAdvanced)
        }
    }
}

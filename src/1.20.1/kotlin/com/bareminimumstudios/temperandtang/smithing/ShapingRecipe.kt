package com.bareminimumstudios.temperandtang.smithing
import net.minecraft.world.item.crafting.*
import com.google.gson.JsonObject
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.world.inventory.CraftingContainer
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.core.RegistryAccess

open class ShapingRecipe(val base:CraftingRecipe):CraftingRecipe by base {
    val width get()=(base as? ShapedRecipe)?.width?:3
    val height get()=(base as? ShapedRecipe)?.height?:((base.ingredients.size+2)/3).coerceAtLeast(1)
    override fun getType():RecipeType<*> = ThermalRecipes.TYPE
    override fun getSerializer():RecipeSerializer<*> = if(base is ShapelessRecipe) ThermalRecipes.SHAPELESS else ThermalRecipes.SERIALIZER
    override fun isSpecial()=true
    override fun getIngredients()=base.ingredients
    override fun getGroup()=base.group
    override fun getRemainingItems(input:CraftingContainer)=base.getRemainingItems(input)
}
object ThermalRecipes {
    val TYPE:RecipeType<ShapingRecipe> = object:RecipeType<ShapingRecipe> {override fun toString()="temperandtang:shaping"}
    val SERIALIZER = wrap(RecipeSerializer.SHAPED_RECIPE)
    val SHAPELESS = wrap(RecipeSerializer.SHAPELESS_RECIPE)

    private fun <T:CraftingRecipe> wrap(serializer: RecipeSerializer<T>):RecipeSerializer<ShapingRecipe> =
        object:RecipeSerializer<ShapingRecipe> {
            override fun fromJson(id:ResourceLocation, json:JsonObject) = ShapingRecipe(serializer.fromJson(id,json))
            override fun fromNetwork(id:ResourceLocation, buf:FriendlyByteBuf) = ShapingRecipe(requireNotNull(serializer.fromNetwork(id,buf)))
            @Suppress("UNCHECKED_CAST")
            override fun toNetwork(buf:FriendlyByteBuf, recipe:ShapingRecipe) = serializer.toNetwork(buf,recipe.base as T)
        }
}

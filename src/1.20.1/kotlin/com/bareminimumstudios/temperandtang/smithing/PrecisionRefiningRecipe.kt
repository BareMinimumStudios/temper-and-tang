package com.bareminimumstudios.temperandtang.smithing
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

/** Counted, hot-stock refinement with explicit precision and recoverable failure output. */
class PrecisionRefiningRecipe(base:CraftingRecipe,val minimumAccuracy:Double,val failure:ItemStack,val strikes:Int):ShapingRecipe(base) {
    override fun getSerializer():RecipeSerializer<*> = PrecisionRefining.SERIALIZER
}
object PrecisionRefining {
    val SERIALIZER:RecipeSerializer<PrecisionRefiningRecipe> = object:RecipeSerializer<PrecisionRefiningRecipe> {
        override fun fromJson(id:ResourceLocation, json:JsonObject) = PrecisionRefiningRecipe(
            RecipeSerializer.SHAPED_RECIPE.fromJson(id,json),
            GsonHelper.getAsDouble(json,"minimum_accuracy").also { require(it in 0.0..1.0) },
            ShapedRecipe.itemStackFromJson(json.getAsJsonObject("failure_result")),
            GsonHelper.getAsInt(json,"strikes").also { require(it in 1..40) })
        override fun fromNetwork(id:ResourceLocation, b:FriendlyByteBuf) = PrecisionRefiningRecipe(
            requireNotNull(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id,b)), b.readDouble(), b.readItem(), b.readVarInt())
        override fun toNetwork(b:FriendlyByteBuf,r:PrecisionRefiningRecipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(b,r.base as ShapedRecipe)
            b.writeDouble(r.minimumAccuracy)
            b.writeItem(r.failure)
            b.writeVarInt(r.strikes)
        }
    }
}

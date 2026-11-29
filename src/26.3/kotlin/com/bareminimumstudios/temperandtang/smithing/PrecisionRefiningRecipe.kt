package com.bareminimumstudios.temperandtang.smithing
import com.mojang.serialization.Codec
import com.mojang.serialization.MapCodec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemStackTemplate
import net.minecraft.world.item.crafting.*

/** Counted, hot-stock refinement with explicit precision and recoverable failure output. */
class PrecisionRefiningRecipe(base:CraftingRecipe,val minimumAccuracy:Double,val failureTemplate:ItemStackTemplate,val strikes:Int):ShapingRecipe(base) {
    val failure: ItemStack get() = failureTemplate.create()
    override fun getSerializer():RecipeSerializer<out CraftingRecipe> = PrecisionRefining.SERIALIZER
}
object PrecisionRefining {
    val SERIALIZER = RecipeSerializer(
        RecordCodecBuilder.mapCodec {i->i.group(
            ShapedRecipe.MAP_CODEC.forGetter<PrecisionRefiningRecipe> {it.base as ShapedRecipe},
            Codec.doubleRange(0.0,1.0).fieldOf("minimum_accuracy").forGetter(PrecisionRefiningRecipe::minimumAccuracy),
            ItemStackTemplate.CODEC.fieldOf("failure_result").forGetter(PrecisionRefiningRecipe::failureTemplate),
            Codec.intRange(1,40).fieldOf("strikes").forGetter(PrecisionRefiningRecipe::strikes)
        ).apply(i,::PrecisionRefiningRecipe)},
        StreamCodec.of<RegistryFriendlyByteBuf, PrecisionRefiningRecipe>({buffer,recipe->
            ShapedRecipe.STREAM_CODEC.encode(buffer,recipe.base as ShapedRecipe)
            buffer.writeDouble(recipe.minimumAccuracy);ItemStackTemplate.STREAM_CODEC.encode(buffer,recipe.failureTemplate);buffer.writeVarInt(recipe.strikes)
        },{buffer->PrecisionRefiningRecipe(ShapedRecipe.STREAM_CODEC.decode(buffer),buffer.readDouble(),ItemStackTemplate.STREAM_CODEC.decode(buffer),buffer.readVarInt())})
    )
}

package com.bareminimumstudios.temperandtang.smithing
import com.mojang.serialization.MapCodec
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.world.item.crafting.*

open class ShapingRecipe(val base: CraftingRecipe) : CraftingRecipe by base {
    val width get() = (base as? ShapedRecipe)?.width ?: 3
    val height get() = (base as? ShapedRecipe)?.height ?: ((base.placementInfo().ingredients().size + 2) / 3).coerceAtLeast(1)
    val ingredients: List<Ingredient?> get() = when (base) {
        is ShapedRecipe -> base.ingredients.map { it.orElse(null) }
        else -> base.placementInfo().ingredients()
    }

    override fun getType(): RecipeType<CraftingRecipe> = ThermalRecipes.TYPE
    override fun getSerializer(): RecipeSerializer<out CraftingRecipe> =
        if (base is ShapelessRecipe) ThermalRecipes.SHAPELESS else ThermalRecipes.SERIALIZER
    override fun isSpecial() = true
}

object ThermalRecipes {
    val TYPE: RecipeType<CraftingRecipe> = object : RecipeType<CraftingRecipe> {
        override fun toString() = "temperandtang:shaping"
    }
    val SERIALIZER = RecipeSerializer(
        ShapedRecipe.MAP_CODEC.xmap(::ShapingRecipe) { it.base as ShapedRecipe },
        ShapedRecipe.STREAM_CODEC.map(::ShapingRecipe) { it.base as ShapedRecipe }
    )
    val SHAPELESS = RecipeSerializer(
        ShapelessRecipe.MAP_CODEC.xmap(::ShapingRecipe) { it.base as ShapelessRecipe },
        ShapelessRecipe.STREAM_CODEC.map(::ShapingRecipe) { it.base as ShapelessRecipe }
    )
}

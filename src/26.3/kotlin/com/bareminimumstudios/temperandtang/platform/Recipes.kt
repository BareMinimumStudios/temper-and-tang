package com.bareminimumstudios.temperandtang.platform

import com.bareminimumstudios.temperandtang.smithing.ShapingRecipe
import net.minecraft.core.HolderLookup
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.*
import net.minecraft.world.level.Level

import com.bareminimumstudios.temperandtang.smithing.AlloyRecipe
import com.bareminimumstudios.temperandtang.smithing.SteelUpgradeRecipe
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.context.ContextMap

internal var localServerRecipes: () -> RecipeManager? = { null }

internal fun Level.viewerRecipes(): RecipeManager? =
    (recipeAccess() as? RecipeManager) ?: localServerRecipes()

internal fun Level.serverRecipes() = checkNotNull(viewerRecipes()) { "Workshop recipes need a server recipe manager" }
internal fun RecipeHolder<*>.recipeId() = id().identifier()
internal fun RecipeManager.recipeById(id: ResourceLocation) = byKey(ResourceKey.create(Registries.RECIPE, id))

@Suppress("UNCHECKED_CAST")
internal fun <T : Recipe<*>> RecipeManager.recipesOfType(type: RecipeType<T>): List<RecipeHolder<T>> =
    recipes.filter { it.value().type === type }.map { it as RecipeHolder<T> }

@Suppress("UNUSED_PARAMETER")
internal fun Recipe<*>.workshopResult(registries: HolderLookup.Provider): ItemStack = when (this) {
    is AlloyRecipe -> result.copy()
    is ShapingRecipe -> base.assemble(CraftingInput.EMPTY)
    is SteelUpgradeRecipe -> base.workshopResult(registries)
    else -> display().firstOrNull()?.result()?.resolveForFirstStack(ContextMap.EMPTY) ?: ItemStack.EMPTY
}

@Suppress("UNUSED_PARAMETER")
internal fun <I : RecipeInput> Recipe<I>.assembleWorkshop(input: I, registries: HolderLookup.Provider) = assemble(input)

internal fun Ingredient.variants() = items().map { ItemStack(it.value()) }.toList()
internal fun CraftingRecipe.workshopIngredients(): List<Ingredient?> = when (this) {
    is ShapingRecipe -> ingredients
    is ShapedRecipe -> ingredients.map { it.orElse(null) }
    else -> placementInfo().ingredients()
}
internal fun AbstractCookingRecipe.workshopIngredient(): Ingredient = input()

internal fun AbstractCookingRecipe.workshopCookTime(): Int = cookingTime()

internal fun SmithingRecipe.acceptsWorkshopTemplate(stack: ItemStack) = templateIngredient().map { it.test(stack) }.orElse(false)

internal fun SmithingTransformRecipe.workshopBase() = baseIngredient()
internal fun SmithingTransformRecipe.workshopTemplate() = templateIngredient().orElseThrow()
internal fun SmithingTransformRecipe.workshopAddition() = additionIngredient().orElseThrow()

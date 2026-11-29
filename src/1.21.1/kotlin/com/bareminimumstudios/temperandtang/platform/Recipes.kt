package com.bareminimumstudios.temperandtang.platform

import com.bareminimumstudios.temperandtang.mixin.SmithingIngredientsAccess
import net.minecraft.core.HolderLookup
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.*
import net.minecraft.world.level.Level

internal fun Level.serverRecipes() = recipeManager
internal fun RecipeHolder<*>.recipeId() = id()
internal fun RecipeManager.recipeById(id: ResourceLocation) = byKey(id)
internal fun <I : RecipeInput, T : Recipe<I>> RecipeManager.recipesOfType(type: RecipeType<T>) = getAllRecipesFor(type)
internal fun Recipe<*>.workshopResult(registries: HolderLookup.Provider) = getResultItem(registries)
internal fun <I : RecipeInput> Recipe<I>.assembleWorkshop(input: I, registries: HolderLookup.Provider) = assemble(input, registries)
internal fun Ingredient.variants() = items.toList()
internal fun CraftingRecipe.workshopIngredients(): List<Ingredient?> =
    ingredients.map { it.takeUnless(Ingredient::isEmpty) }
internal fun AbstractCookingRecipe.workshopIngredient(): Ingredient = ingredients.first()

internal fun AbstractCookingRecipe.workshopCookTime(): Int = cookingTime

internal fun SmithingRecipe.acceptsWorkshopTemplate(stack: ItemStack) = isTemplateIngredient(stack)

internal fun SmithingTransformRecipe.workshopBase() = (this as SmithingIngredientsAccess).temperBase()
internal fun SmithingTransformRecipe.workshopTemplate() = (this as SmithingIngredientsAccess).temperTemplate()
internal fun SmithingTransformRecipe.workshopAddition() = (this as SmithingIngredientsAccess).temperAddition()

internal fun Level.viewerRecipes(): RecipeManager? = serverRecipes()

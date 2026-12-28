package com.bareminimumstudios.temperandtang.platform

import com.bareminimumstudios.temperandtang.mixin.SmithingIngredientsAccess
import net.minecraft.core.RegistryAccess
import net.minecraft.world.Container
import com.bareminimumstudios.temperandtang.legacy.*
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.*
import net.minecraft.world.level.Level

internal fun Level.serverRecipes() = recipeManager
internal fun Recipe<*>.recipeId() = id
internal fun RecipeManager.recipeById(id: ResourceLocation) = byKey(id)
internal fun <I : Container, T : Recipe<I>> RecipeManager.recipesOfType(type: RecipeType<T>) = getAllRecipesFor(type)
internal fun Recipe<*>.workshopResult(registries: RegistryAccess) = getResultItem(registries)
internal fun <I : Container> Recipe<I>.assembleWorkshop(input: I, registries: RegistryAccess) = assemble(input, registries)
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

package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.compat.WorkshopRecipes
import com.bareminimumstudios.temperandtang.compat.modernizeRecipe
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.google.gson.JsonElement
import com.mojang.serialization.JsonOps
import com.mojang.serialization.Lifecycle
import net.minecraft.core.HolderLookup
import net.minecraft.core.MappedRegistry
import net.minecraft.core.RegistrationInfo
import net.minecraft.core.registries.Registries
import net.minecraft.resources.RegistryOps
import net.minecraft.resources.ResourceKey
import net.minecraft.world.flag.FeatureFlagSet
import net.minecraft.world.item.crafting.Recipe
import net.minecraft.world.item.crafting.RecipeHolder
import net.minecraft.world.item.crafting.RecipeManager
import net.minecraft.world.item.crafting.RecipeMap
import org.spongepowered.asm.mixin.Final
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.Mutable
import org.spongepowered.asm.mixin.Shadow
import org.spongepowered.asm.mixin.Unique
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(RecipeManager::class)
abstract class RecipeRoutingMixin {
    @Shadow @Final @Mutable private lateinit var recipes: RecipeMap
    @Shadow @Final @Mutable private lateinit var learnableRecipes: Collection<RecipeHolder<*>>
    @Unique private lateinit var temperRegistries: HolderLookup.Provider

    @Inject(method = ["<init>"], at = [At("RETURN")])
    private fun temperKeepRegistries(registries: HolderLookup.Provider, callback: CallbackInfo) {
        temperRegistries = registries
    }

    @Inject(method = ["finalizeRecipeLoading"], at = [At("HEAD")])
    private fun temperRouteRecipes(features: FeatureFlagSet, callback: CallbackInfo) {
        val ops = RegistryOps.create(JsonOps.INSTANCE, temperRegistries)
        val loaded = recipes.values().associateBy { it.id().identifier() }
        val input = linkedMapOf<ResourceLocation, JsonElement>()
        for ((id, recipe) in loaded) {
            Recipe.DIRECT_CODEC.encodeStart(ops, recipe.value()).result().ifPresent { input[id] = it }
        }
        val routed = WorkshopRecipes.apply(input)
        if (routed == input) return
        val registry = MappedRegistry(Registries.RECIPE, Lifecycle.stable())
        for ((id, holder) in loaded) {
            if (id !in input) registry.register(holder.id(), holder.value(), RegistrationInfo.BUILT_IN)
        }
        for ((id, definition) in routed) {
            val previous = loaded[id]
            val parsed = if (definition == input[id]) previous?.value() else
                Recipe.DIRECT_CODEC.parse(ops, modernizeRecipe(definition)).resultOrPartial {
                    TemperAndTang.logger.warn("Could not route workshop recipe {}: {}", id, it)
                }.orElse(previous?.value())
            if (parsed != null) registry.register(ResourceKey.create(Registries.RECIPE, id), parsed, RegistrationInfo.BUILT_IN)
        }
        recipes = RecipeMap.create(registry.freeze())
        learnableRecipes = recipes.values().filterNot { it.value().isSpecial }
    }
}

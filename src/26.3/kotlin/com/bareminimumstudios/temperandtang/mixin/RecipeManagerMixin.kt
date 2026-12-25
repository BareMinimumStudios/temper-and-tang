package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.compat.modernizeRecipe
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.bareminimumstudios.temperandtang.compat.TemplateLoot
import com.google.gson.JsonParser
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import java.io.ByteArrayInputStream
import net.minecraft.resources.FileToIdConverter
import net.minecraft.resources.ResourceManagerRegistryLoadTask
import net.minecraft.server.packs.resources.Resource
import net.minecraft.server.packs.resources.ResourceManager
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At

@Mixin(ResourceManagerRegistryLoadTask::class)
abstract class RecipeManagerMixin {
    @WrapOperation(
        method = ["lambda\$load\$0"],
        at = [At(
            value = "INVOKE",
            target = "Lnet/minecraft/resources/FileToIdConverter;listMatchingResources(Lnet/minecraft/server/packs/resources/ResourceManager;)Ljava/util/Map;"
        )]
    )
    private fun routeRecipes(
        converter: FileToIdConverter,
        manager: ResourceManager,
        original: Operation<Map<ResourceLocation, Resource>>
    ): Map<ResourceLocation, Resource> {
        val resources = original.call(converter, manager)
        if (converter.idToFile(TemperAndTang.id("probe")).path != "recipe/probe.json") return resources
        val output = resources.toMutableMap()
        for ((file, source) in resources) {
            if (file.namespace != TemperAndTang.MOD_ID) continue
            if (!TemplateLoot.recipeEnabled(converter.fileToId(file))) {
                output.remove(file)
                continue
            }
            val originalJson = runCatching { source.openAsReader().use(JsonParser::parseReader) }.getOrNull() ?: continue
            val converted = modernizeRecipe(originalJson)
            if (converted == originalJson) continue
            val bytes = converted.toString().toByteArray(Charsets.UTF_8)
            output[file] = Resource(source.source(), { ByteArrayInputStream(bytes) }, source::metadata)
        }
        return output
    }

}

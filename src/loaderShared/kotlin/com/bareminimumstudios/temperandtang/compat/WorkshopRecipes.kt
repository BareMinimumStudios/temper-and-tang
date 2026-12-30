package com.bareminimumstudios.temperandtang.compat

import com.bareminimumstudios.temperandtang.platform.itemById
import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.smithing.GearSupport
import com.bareminimumstudios.temperandtang.smithing.SmithingExemptions
import com.bareminimumstudios.temperandtang.smithing.WorkshopPlans
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.world.item.ItemStack

/** Standalone recipe routing; item identities, authored patterns and load conditions remain with their owners. */
object WorkshopRecipes {
    fun apply(source:Map<ResourceLocation,JsonElement>):Map<ResourceLocation,JsonElement> {
        val result=source.filterNot {(id,element)-> id.namespace=="simplyswords" && element.isJsonObject &&
            element.asJsonObject.getAsJsonArray("fabric:load_conditions")?.any {raw->raw.isJsonObject && raw.asJsonObject.get("condition")?.asString=="fabric:all_mods_loaded" && raw.asJsonObject.getAsJsonArray("values")?.any {!TemperAndTang.modLoaded(it.asString)}==true}==true
        }.toMutableMap()
        if(!TemperAndTang.config.thermalEnabled.get() || !TemperAndTang.config.recipeIntegration.get())return result
        val exemptions = SmithingExemptions.parse(TemperAndTang.config.smithingExemptions.get()) {
            TemperAndTang.logger.warn("Ignoring invalid smithingExemptions entry '{}'. Use namespace:item or namespace:prefix*.", it)
        }
        // Only the unmodified native iron-to-steel shortcut is bridged. Removed or custom recipes remain authored by the pack.
        if (TemperAndTang.config.epicKnights.get() && "magistuarmory:steel_ingot" !in exemptions) {
            val id=ResourceLocation.fromNamespaceAndPath("magistuarmory","furnace/steel_ingot_blasting")
            val raw=result[id]?.takeIf {it.isJsonObject}?.asJsonObject
            val ingredient=raw?.get("ingredient")?.takeIf {it.isJsonObject}?.asJsonObject
            val output=raw?.get("result")?.takeIf {it.isJsonObject}?.asJsonObject
            if(raw?.get("type")?.asString=="minecraft:blasting" && (raw.get("cookingtime")?.asInt?:200)==40 && (raw.get("experience")?.asFloat?:0f)==.5f && raw.get("temperandtang:keep_native")?.asBoolean!=true && ingredient?.entrySet()?.size==1 && ingredient?.get("item")?.asString=="minecraft:iron_ingot" && output?.get("id")?.asString=="magistuarmory:steel_ingot" && (output?.get("count")?.asInt?:1)==1) {
                result[id]=raw.deepCopy().also {r->
                    r.addProperty("type","temperandtang:alloying");r.remove("ingredient")
                    r.add("primary",JsonObject().also {it.addProperty("tag","c:ingots/iron")});r.addProperty("primary_count",1)
                    r.add("additive",JsonObject().also {it.addProperty("tag","minecraft:coals")});r.addProperty("additive_count",1);r.addProperty("cookingtime",240)
                }
            }
        }
        EquipmentProgression.apply(result, exemptions)
        var count=0
        for((id,element) in result.toMap()) {
            if(!element.isJsonObject)continue
            val recipe=element.asJsonObject;val type=recipe.get("type")?.asString?:continue
            if(type !in listOf("minecraft:crafting_shaped","minecraft:crafting_shapeless"))continue
            val output=recipe.getAsJsonObject("result")?:continue
            val item=ResourceLocation.tryParse(output.get("id")?.asString?:continue)?:continue
            if (item.toString() in exemptions) continue
            val stack=ItemStack(itemById(item),output.get("count")?.asInt?:1)
            if(!GearSupport.supported(stack))continue
            val ingredients=if(recipe.has("key"))recipe.getAsJsonObject("key").entrySet().map {it.value} else recipe.getAsJsonArray("ingredients")?.toList()?:continue
            if(ingredients.none(::workable))continue
            result[id]=recipe.deepCopy().also {it.addProperty("type",if(type=="minecraft:crafting_shaped")"temperandtang:shaping" else "temperandtang:shaping_shapeless")};count++
        }
        TemperAndTang.logger.info("Routed {} equipment recipes through standalone shaping",count)
        return result
    }
    private fun workable(raw:JsonElement):Boolean {
        if(raw.isJsonArray)return raw.asJsonArray.any(::workable)
        val value=when {
            raw.isJsonPrimitive && raw.asJsonPrimitive.isString -> raw.asString
            raw.isJsonObject -> raw.asJsonObject.get("item")?.asString
                ?: raw.asJsonObject.get("tag")?.asString?.let { "#$it" }
            else -> null
        } ?: return false
        if (value.startsWith("#")) {
            // Keep the original ingredients. Older Fabric packs use flat common tags.
            val key = value.removePrefix("#")
            val tag = when {
                key.startsWith("forge:") -> "c:" + key.substringAfter(':')
                key == "c:diamonds" -> "c:gems/diamond"
                key.startsWith("c:") && key.endsWith("_ingots") -> "c:ingots/" + key.removePrefix("c:").removeSuffix("_ingots")
                else -> key
            }
            return tag.startsWith("c:ingots/") || tag.startsWith("c:plates/") || tag.startsWith("c:nuggets/") ||
                tag=="c:gems/diamond" || tag=="temperandtang:heatable_stock" ||
                tag in setOf("minecraft:copper_tool_materials","minecraft:iron_tool_materials","minecraft:gold_tool_materials","minecraft:diamond_tool_materials","minecraft:netherite_tool_materials","magistuarmory:small_plates/steel","magistuarmory:chains/steel","magistuarmory:chainmails/steel","magistuarmory:rings/steel","magistuarmory:lamellar_rows/steel")
        }
        val id=ResourceLocation.tryParse(value)?:return false
        val stack=ItemStack(itemById(id))
        return GearSupport.supported(stack) || WorkshopPlans.stock(stack) || id.toString() in setOf("minecraft:copper_ingot","minecraft:iron_ingot","minecraft:gold_ingot","minecraft:diamond","minecraft:netherite_ingot")
    }
}

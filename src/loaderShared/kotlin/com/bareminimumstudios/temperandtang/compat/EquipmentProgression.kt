package com.bareminimumstudios.temperandtang.compat

import com.bareminimumstudios.temperandtang.platform.itemById

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.smithing.GearSupport
import com.bareminimumstudios.temperandtang.smithing.SmithingExemptions
import com.google.gson.*
import net.minecraft.core.registries.BuiltInRegistries
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.world.item.ItemStack

/** Transform only recipes actually present after datapacks; never restore a removed native pattern. */
object EquipmentProgression {
    private fun ingredient(id:String)=JsonObject().also {it.addProperty("item",id)}
    private fun upgrade(base: String, output: JsonObject, netherite: Boolean = false) = JsonObject().also {
        it.addProperty("type", if (netherite) "minecraft:smithing_transform" else "temperandtang:steel_upgrade")
        it.add("template", ingredient(if (netherite) "minecraft:netherite_upgrade_smithing_template" else "temperandtang:diamond_upgrade_smithing_template"))
        it.add("base", ingredient(base))
        it.add("addition", ingredient(if (netherite) "minecraft:netherite_ingot" else "temperandtang:cut_diamond"))
        it.add("result", output.deepCopy())
    }
    fun apply(recipes: MutableMap<ResourceLocation, JsonElement>, exemptions: SmithingExemptions) {
        val upgrades = TemperAndTang.config.diamondUpgrades.get()
        for((id,raw) in recipes.toMap()) {
            val recipe=raw.takeIf {it.isJsonObject}?.asJsonObject?:continue
            if(recipe.get("type")?.asString !in listOf("minecraft:crafting_shaped","minecraft:crafting_shapeless","temperandtang:shaping","temperandtang:shaping_shapeless"))continue
            val output=recipe.get("result")?.takeIf {it.isJsonObject}?.asJsonObject?:continue
            val item=ResourceLocation.tryParse(output.get("id")?.asString?:continue)?:continue
            if(!upgrades && (item.namespace!="simplyswords" || !item.path.startsWith("iron_")))continue
            // Additional stamped variants never replace the original iron recipe. Keep them
            // available as steel bases for non-exempt diamond upgrades.
            val vanillaSpear = item.toString() == "minecraft:iron_spear"
            val count = output.get("count")?.asInt ?: 1
            if (count == 1 && (item.namespace != "minecraft" || vanillaSpear) &&
                item.path.startsWith("iron_") && enabled(item.namespace) && supported(item)) {
                val metals = if (item.namespace == "simplyswords") listOf("tin","bronze","silver","steel") else listOf("steel")
                for (metal in metals) {
                    val native = ResourceLocation.fromNamespaceAndPath(item.namespace, metal + "_" + item.path.removePrefix("iron_"))
                    if (BuiltInRegistries.ITEM.containsKey(native)) continue
                    addCore(id, item, recipe, metal, recipes)
                }
            }
            if (item.toString() in exemptions) continue
            if(item.toString()=="minecraft:netherite_ingot" && recipe.toString().contains("minecraft:netherite_scrap")) {recipes.remove(id);continue}
            if (count != 1) continue
            if(item.path.startsWith("netherite_") && supported(item) && enabled(item.namespace)) {
                val base=ResourceLocation.fromNamespaceAndPath(item.namespace,"diamond_"+item.path.removePrefix("netherite_"))
                if(BuiltInRegistries.ITEM.containsKey(base))recipes[id]=upgrade(base.toString(), output, netherite = true)
                continue
            }
            if(item.namespace=="minecraft" && item.path.startsWith("diamond_") &&
                GearSupport.supported(ItemStack(itemById(item))) &&
                BuiltInRegistries.ITEM.containsKey(TemperAndTang.id("steel_"+item.path.removePrefix("diamond_")))) {
                recipes[id]=upgrade("temperandtang:steel_"+item.path.removePrefix("diamond_"), output)
            } else if(item.path.startsWith("diamond_") && enabled(item.namespace) && supported(item)) {
                val base=ResourceLocation.fromNamespaceAndPath(item.namespace,(if(nativeSteel(item))"steel_"else"iron_")+item.path.removePrefix("diamond_"))
                if(BuiltInRegistries.ITEM.containsKey(base))recipes[id]=upgrade(base.toString(), output)
            }
        }
    }

    private fun addCore(id: ResourceLocation, item: ResourceLocation, recipe: JsonObject, metal: String,
                        recipes: MutableMap<ResourceLocation, JsonElement>) {
        val copy=recipe.deepCopy();var replaced=false
        fun substitute(e:JsonElement):JsonElement {
            if(e.isJsonArray)return JsonArray().also {out->e.asJsonArray.forEach {out.add(substitute(it))}}
            val o = e.takeIf(JsonElement::isJsonObject)?.asJsonObject
            val ingredient = e.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
            val ingredientItem=o?.get("item")?.asString ?: ingredient
            // The native spear uses an iron sword as its head instead of iron ingots.
            val epicFightSpearHead=id.toString()=="epicfight:iron_spear" &&
                item.toString()=="epicfight:iron_spear" && ingredientItem=="minecraft:iron_sword"
            return if(ingredientItem=="minecraft:iron_ingot" || o?.get("tag")?.asString in setOf("c:ingots/iron","forge:ingots/iron") || ingredient in setOf("#c:ingots/iron","#forge:ingots/iron","#minecraft:iron_tool_materials") || epicFightSpearHead) {
                replaced=true;JsonObject().also {it.addProperty("tag","c:ingots/$metal")}
            } else e.deepCopy()
        }
        copy.getAsJsonObject("key")?.let {key->for((name,value) in key.entrySet().toList())key.add(name,substitute(value))}
        copy.getAsJsonArray("ingredients")?.let {copy.add("ingredients",substitute(it))}
        if(replaced) {
            copy.addProperty("type",if(recipe.has("key"))"temperandtang:shaping" else "temperandtang:shaping_shapeless")
            recipes.putIfAbsent(TemperAndTang.id("${metal}_core/"+id.namespace+"/"+id.path),copy)
        }
    }
    private fun supported(id:ResourceLocation)=GearSupport.supported(ItemStack(itemById(id)))
    private fun nativeSteel(id:ResourceLocation)=BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(id.namespace,"steel_"+id.path.substringAfter('_')))
    private fun enabled(namespace:String)=when(namespace){"simplyswords"->TemperAndTang.config.simplySwords.get();"magistuarmory"->TemperAndTang.config.epicKnights.get();"simplymore"->TemperAndTang.config.simplyMore.get();else->true}
}

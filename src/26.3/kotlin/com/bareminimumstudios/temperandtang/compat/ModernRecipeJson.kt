package com.bareminimumstudios.temperandtang.compat

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonPrimitive

internal fun modernizeRecipe(element: JsonElement): JsonElement {
    if (!element.isJsonObject) return element
    val json = element.asJsonObject.deepCopy()
    fun ingredient(value: JsonElement): JsonElement = when {
        value.isJsonArray -> JsonArray().also { list -> value.asJsonArray.forEach { list.add(ingredient(it)) } }
        !value.isJsonObject -> value
        value.asJsonObject.has("item") -> value.asJsonObject.get("item")
        value.asJsonObject.has("tag") -> JsonPrimitive("#" + value.asJsonObject.get("tag").asString)
        else -> value
    }
    for (field in listOf("ingredient", "ingredients", "primary", "additive", "template", "base", "addition")) {
        json.get(field)?.let { json.add(field, ingredient(it)) }
    }
    json.getAsJsonObject("key")?.entrySet()?.toList()?.forEach { (key, value) ->
        json.getAsJsonObject("key").add(key, ingredient(value))
    }
    return json
}

package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.sounds.SoundEvents
import net.minecraft.tags.TagKey
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.CreativeModeTabs
import net.minecraft.world.item.Item
import net.minecraft.world.item.ShieldItem
import net.minecraft.world.item.ToolMaterial
import net.minecraft.world.item.equipment.ArmorMaterial
import net.minecraft.world.item.equipment.ArmorType
import net.minecraft.world.item.equipment.EquipmentAssets

object WorkshopCatalog {
    private fun repairTag(metal: String) =
        TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/$metal"))

    private val tin = ToolMaterial(ToolMaterial.STONE.incorrectBlocksForDrops(), 96, 3.5f, 0.5f, 5, repairTag("tin"))
    private val bronze = ToolMaterial(
        TagKey.create(Registries.BLOCK, TemperAndTang.id("incorrect_for_bronze_tool")), 220, 5f, 1f, 14, repairTag("bronze")
    )
    private val silver = ToolMaterial(ToolMaterial.IRON.incorrectBlocksForDrops(), 185, 7.5f, 1.5f, 14, repairTag("silver"))
    private val steel = ToolMaterial(ToolMaterial.IRON.incorrectBlocksForDrops(), 400, 7f, 2.5f, 14, repairTag("steel"))
    private val armorTypes = listOf(ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS)
    private val armor = mapOf(
        "tin" to armor("tin", 7, listOf(1, 3, 2, 1), 0f),
        "bronze" to armor("bronze", 13, listOf(2, 5, 4, 2), 0f),
        "silver" to armor("silver", 11, listOf(2, 6, 4, 2), 0f),
        "steel" to armor("steel", 20, listOf(3, 7, 5, 3), 1f)
    )

    private fun armor(metal: String, durability: Int, defense: List<Int>, toughness: Float) =
        ArmorMaterial(
            durability, armorTypes.zip(defense).toMap(), 9, SoundEvents.ARMOR_EQUIP_IRON,
            toughness, 0f, repairTag(metal), ResourceKey.create(EquipmentAssets.ROOT_ID, TemperAndTang.id(metal))
        )

    fun tab(item: Item) = when {
        item is BlockItem -> if (item.block is WorkshopBlock) CreativeModeTabs.FUNCTIONAL_BLOCKS else CreativeModeTabs.BUILDING_BLOCKS
        item is ShieldItem || item.defaultInstance.has(DataComponents.EQUIPPABLE) ||
            item.defaultInstance.get(DataComponents.ITEM_MODEL)?.path?.endsWith("_sword") == true -> CreativeModeTabs.COMBAT
        item.defaultInstance.has(DataComponents.TOOL) -> CreativeModeTabs.TOOLS_AND_UTILITIES
        else -> CreativeModeTabs.INGREDIENTS
    }

    val items: Map<String, () -> Item> = buildMap {
        for ((name, material) in mapOf("tin" to tin, "bronze" to bronze, "silver" to silver, "steel" to steel)) {
            put("${name}_sword") { Item(itemProperties("${name}_sword").sword(material, 3f, -2.4f)) }
            put("${name}_pickaxe") { Item(itemProperties("${name}_pickaxe").pickaxe(material, 1f, -2.8f)) }
            put("${name}_axe") { Item(itemProperties("${name}_axe").axe(material, 6f, -3.1f)) }
            put("${name}_shovel") { Item(itemProperties("${name}_shovel").shovel(material, 1.5f, -3f)) }
            put("${name}_hoe") { Item(itemProperties("${name}_hoe").hoe(material, -material.attackDamageBonus(), -1f)) }
            for (type in armorTypes) {
                val id = "${name}_${type.serializedName}"
                put(id) { Item(itemProperties(id).humanoidArmor(armor.getValue(name), type)) }
            }
        }
    }
}

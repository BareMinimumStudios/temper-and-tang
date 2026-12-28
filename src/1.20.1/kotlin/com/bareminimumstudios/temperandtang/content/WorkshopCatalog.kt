package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.TemperAndTang
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.sounds.SoundEvents
import net.minecraft.tags.TagKey
import net.minecraft.world.item.*
import net.minecraft.world.item.crafting.Ingredient

/** Soft alternative metal: usable equipment, below bronze in durability and protection. */
object TinTier : Tier by Tiers.STONE {
    override fun getUses()=96
    override fun getSpeed()=3.5f
    override fun getAttackDamageBonus()=0.5f
    override fun getRepairIngredient():Ingredient=Ingredient.of(TagKey.create(Registries.ITEM,ResourceLocation("c","ingots/tin")))
}

object SilverTier : Tier by Tiers.IRON {
    override fun getUses()=185
    override fun getSpeed()=7.5f
    override fun getAttackDamageBonus()=1.5f
    override fun getRepairIngredient():Ingredient=Ingredient.of(TagKey.create(Registries.ITEM,ResourceLocation("c","ingots/silver")))
}

object SteelTier : Tier by Tiers.IRON {
    override fun getUses()=400
    override fun getSpeed()=7f
    override fun getAttackDamageBonus()=2.5f
    override fun getRepairIngredient():Ingredient=Ingredient.of(TagKey.create(Registries.ITEM,ResourceLocation("c","ingots/steel")))
}

/** Familiar tool and plate families; optional weapon mods retain their own identities and statistics. */
object WorkshopCatalog {
    val armorMaterials:Map<String,()->ArmorMaterial> = linkedMapOf(
        "tin" to {armor("tin",listOf(1,3,2,1),0f)},
        "bronze" to {armor("bronze",listOf(2,5,4,2),0f)},
        "silver" to {armor("silver",listOf(2,6,4,2),0f)},
        "steel" to {armor("steel",listOf(3,7,5,3),1f)}
    )
    private fun armor(metal:String, values:List<Int>, toughness:Float) = object : ArmorMaterial {
        override fun getName() = "temperandtang:$metal"
        override fun getEnchantmentValue() = 9
        override fun getToughness() = toughness
        override fun getKnockbackResistance() = 0f
        override fun getEquipSound() = SoundEvents.ARMOR_EQUIP_IRON
        override fun getRepairIngredient() = Ingredient.of(TagKey.create(Registries.ITEM, ResourceLocation("c","ingots/$metal")))
        override fun getDefenseForType(type:ArmorItem.Type) = values[type.ordinal]
        override fun getDurabilityForType(type:ArmorItem.Type) =
            listOf(11,16,15,13)[type.ordinal] * when(metal) { "tin" -> 7; "silver" -> 11; "bronze" -> 13; else -> 20 }
    }
    private val materials by lazy { armorMaterials.mapValues { it.value() } }
    fun tab(item:Item)=when(item) {
        is DiggerItem -> CreativeModeTabs.TOOLS_AND_UTILITIES
        is SwordItem,is ArmorItem,is ShieldItem -> CreativeModeTabs.COMBAT
        is BlockItem -> if(item.block is WorkshopBlock)CreativeModeTabs.FUNCTIONAL_BLOCKS else CreativeModeTabs.BUILDING_BLOCKS
        else -> CreativeModeTabs.INGREDIENTS
    }
    val items:Map<String,()->Item> = buildMap {
        for((name,tier) in listOf("tin" to TinTier,"bronze" to BronzeTier,"silver" to SilverTier,"steel" to SteelTier)) {
            put("${name}_sword") {SwordItem(tier,3,-2.4f,Item.Properties())}
            put("${name}_pickaxe") {PickaxeItem(tier,1,-2.8f,Item.Properties())}
            put("${name}_axe") {AxeItem(tier,6f,-3.1f,Item.Properties())}
            put("${name}_shovel") {ShovelItem(tier,1.5f,-3f,Item.Properties())}
            put("${name}_hoe") {HoeItem(tier,-tier.attackDamageBonus.toInt(),-1f,Item.Properties())}
            for((part,type) in listOf("helmet" to ArmorItem.Type.HELMET,"chestplate" to ArmorItem.Type.CHESTPLATE,"leggings" to ArmorItem.Type.LEGGINGS,"boots" to ArmorItem.Type.BOOTS)) {
                put("${name}_$part") {ArmorItem(materials.getValue(name),type,Item.Properties())}
            }
        }
    }
}

package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.platform.armorSlot
import com.bareminimumstudios.temperandtang.platform.isStarterEquipment
import com.bareminimumstudios.temperandtang.platform.isTieredEquipment

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.api.TemperAndTangApi
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.item.*
import net.minecraft.world.item.component.ItemAttributeModifiers

object GearSupport {
    val INCLUDED=TagKey.create(Registries.ITEM,TemperAndTang.id("forgeable_equipment"))
    val EXCLUDED=TagKey.create(Registries.ITEM,TemperAndTang.id("excluded_equipment"))
    fun armor(stack:ItemStack)=stack.armorSlot()!=null
    fun ranged(stack:ItemStack)=stack.item is CrossbowItem && (BuiltInRegistries.ITEM.getKey(stack.item).toString()=="magistuarmory:heavy_crossbow" || stack.`is`(INCLUDED))
    fun weapon(stack:ItemStack)=ranged(stack) || stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY).modifiers().any {it.attribute()==Attributes.ATTACK_DAMAGE && it.modifier().amount()>0}
    private val softEquipment = setOf(
        "wood_chivalrylance", "wood_stylet", "wood_shortsword", "wood_morgenstern",
        "wood_lochaberaxe", "wood_heavymace", "wood_heavywarhammer", "wood_katzbalger",
        "wood_ahlspiess", "wood_lucernhammer", "wood_pike", "wood_concavehalberd",
        "wood_claymore", "wood_guisarme", "wood_ranseur", "wood_estoc", "wood_bastardsword",
        "wood_zweihander", "wood_flamebladedsword",
        "gambeson_chestplate", "gambeson_boots", "pantyhose",
        "flowercrown_decoration", "coif", "cuirassier_boots", "cuirassier_leggings", "chainmail_boots")

    fun supported(stack:ItemStack):Boolean {
        if(stack.isEmpty || stack.count!=1 || !stack.isDamageableItem || stack.`is`(EXCLUDED) || stack.`is`(TemperAndTangApi.EXCLUDED_WEAPONS))return false
        val id=BuiltInRegistries.ITEM.getKey(stack.item)
        if(id.namespace=="simplyswords" && !TemperAndTang.config.simplySwords.get() || id.namespace=="simplymore" && !TemperAndTang.config.simplyMore.get() || id.namespace=="magistuarmory" && !TemperAndTang.config.epicKnights.get())return false
        // Ordinary metal families only. Unique/runic identities keep their own acquisition and powers.
        if(id.namespace == "simplyswords" && !id.path.matches(Regex("(tin|bronze|silver|copper|steel|iron|gold|golden|diamond|netherite)_.+")))return false
        if(id.namespace == "simplymore" && !id.path.matches(Regex("(iron|gold|golden|diamond|netherite)_.+")))return false
        if(stack.`is`(INCLUDED))return true
        // These Epic Knights recipes use planks, fabric, leather or flowers, even the boots.
        if (id.namespace == "magistuarmory" && id.path in softEquipment) return false
        if (id.namespace == "farmersdelight" && id.path == "flint_knife") return false
        if(id.path.startsWith("wooden_") || id.path.startsWith("stone_"))return false
        val item=stack.item
        if(stack.isStarterEquipment())return false
        if(id.toString() in setOf("minecraft:turtle_helmet","minecraft:wolf_armor"))return false
        return ranged(stack) || stack.isTieredEquipment() || armor(stack) || weapon(stack) || item is ShieldItem || stack.`is`(TemperAndTangApi.FINISHABLE_WEAPONS) || TemperAndTangApi.acceptsCustom(stack)
    }
    fun steelCore(stack:ItemStack):Boolean {
        val id=BuiltInRegistries.ITEM.getKey(stack.item)
        return (id.namespace!="minecraft" || id.toString()=="minecraft:iron_spear") && id.path.startsWith("iron_") && supported(stack) &&
            !BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(id.namespace,"steel_"+id.path.removePrefix("iron_")))
    }
    fun blueprint(stack:ItemStack)=BuiltInRegistries.ITEM.getKey(stack.item).namespace=="magistuarmory"
    fun category(stack:ItemStack)=if(armor(stack)) 1 else if(stack.item is ShieldItem) 2 else 0
}

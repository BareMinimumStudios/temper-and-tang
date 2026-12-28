package com.bareminimumstudios.temperandtang.content
import net.minecraft.core.registries.Registries
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.tags.TagKey
import net.minecraft.world.item.Tier
import net.minecraft.world.item.Tiers
import net.minecraft.world.item.crafting.Ingredient

object BronzeTier : Tier by Tiers.IRON {
    override fun getLevel() = Tiers.IRON.level
    override fun getSpeed() = 5.0f
    override fun getUses() = 220
    override fun getAttackDamageBonus() = 1.0f
    override fun getRepairIngredient(): Ingredient = Ingredient.of(TagKey.create(Registries.ITEM,
        ResourceLocation("c", "ingots/bronze")))
}

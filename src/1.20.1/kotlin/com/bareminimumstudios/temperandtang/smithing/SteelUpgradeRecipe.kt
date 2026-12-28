package com.bareminimumstudios.temperandtang.smithing

import net.minecraft.world.item.crafting.*
import com.google.gson.JsonObject
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.world.inventory.CraftingContainer
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.core.RegistryAccess
import net.minecraft.world.level.Level

/** All diamond upgrades require steel gear or a steel-forged core and a completed cut. */
class SteelUpgradeRecipe(val base:SmithingTransformRecipe):SmithingRecipe by base {
    override fun matches(input:Container,level:Level)=base.matches(input,level) && DiamondCut.fromStone(input.getItem(2)) != null &&
        (CraftMaterials.recorded(input.getItem(1))==ForgeMaterial.STEEL || CraftMaterials.identify(input.getItem(1))==ForgeMaterial.STEEL)
    override fun getSerializer():RecipeSerializer<*> = SteelUpgrades.SERIALIZER
}
object SteelUpgrades {
    val SERIALIZER:RecipeSerializer<SteelUpgradeRecipe> = object:RecipeSerializer<SteelUpgradeRecipe> {
        override fun fromJson(id:ResourceLocation,json:JsonObject) = SteelUpgradeRecipe(RecipeSerializer.SMITHING_TRANSFORM.fromJson(id,json))
        override fun fromNetwork(id:ResourceLocation,b:FriendlyByteBuf) = SteelUpgradeRecipe(requireNotNull(RecipeSerializer.SMITHING_TRANSFORM.fromNetwork(id,b)))
        override fun toNetwork(b:FriendlyByteBuf,r:SteelUpgradeRecipe) = RecipeSerializer.SMITHING_TRANSFORM.toNetwork(b,r.base)
    }
}

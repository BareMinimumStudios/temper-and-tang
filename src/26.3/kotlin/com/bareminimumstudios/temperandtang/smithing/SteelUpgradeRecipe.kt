package com.bareminimumstudios.temperandtang.smithing

import net.minecraft.world.item.crafting.*
import net.minecraft.world.level.Level

/** All diamond upgrades require steel gear or a steel-forged core and a completed cut. */
class SteelUpgradeRecipe(val base:SmithingTransformRecipe):SmithingRecipe by base {
    override fun matches(input:SmithingRecipeInput,level:Level)=base.matches(input,level) && DiamondCut.fromStone(input.getItem(2)) != null &&
        (CraftMaterials.recorded(input.getItem(1))==ForgeMaterial.STEEL || CraftMaterials.identify(input.getItem(1))==ForgeMaterial.STEEL)
    override fun getSerializer():RecipeSerializer<out SmithingRecipe> = SteelUpgrades.SERIALIZER
}
object SteelUpgrades {
    val SERIALIZER = RecipeSerializer(
        SmithingTransformRecipe.MAP_CODEC.xmap(::SteelUpgradeRecipe) { it.base },
        SmithingTransformRecipe.STREAM_CODEC.map(::SteelUpgradeRecipe) { it.base }
    )
}

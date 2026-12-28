package com.bareminimumstudios.temperandtang.legacy

import com.bareminimumstudios.temperandtang.content.BronzeTier
import com.bareminimumstudios.temperandtang.content.TinTier
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.TagKey
import net.minecraft.world.item.DiggerItem
import net.minecraft.world.item.Tiers
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.item.ItemStack

// 1.20.1 has numeric harvest levels. Keep vanilla's checks and apply the
// extra exclusions from the same data pack tags as the newer targets.
internal object LegacyHarvest {
    private val stone = TagKey.create(Registries.BLOCK, ResourceLocation("minecraft", "incorrect_for_stone_tool"))
    private val bronze = TagKey.create(Registries.BLOCK, ResourceLocation("temperandtang", "incorrect_for_bronze_tool"))

    fun excluded(stack: ItemStack, state: BlockState): Boolean = when ((stack.item as? DiggerItem)?.tier) {
        Tiers.STONE, TinTier -> state.`is`(stone)
        BronzeTier -> state.`is`(bronze)
        else -> false
    }
}

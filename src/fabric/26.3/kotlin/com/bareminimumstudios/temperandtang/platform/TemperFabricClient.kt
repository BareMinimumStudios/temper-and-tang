package com.bareminimumstudios.temperandtang.platform
import com.bareminimumstudios.temperandtang.client.TemperClient
import com.bareminimumstudios.temperandtang.client.ThermalTooltips
import com.bareminimumstudios.temperandtang.content.TemperContent
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry
import net.minecraft.client.color.block.BlockTintSources
import net.fabricmc.api.ClientModInitializer
import net.minecraft.client.Minecraft
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback

object TemperFabricClient : ClientModInitializer {
    override fun onInitializeClient() {
        localServerRecipes = { Minecraft.getInstance().singleplayerServer?.recipeManager }
        TemperClient.initialize()
        BlockColorRegistry.register(listOf(BlockTintSources.water()), TemperContent.block("quenching_trough"))
        ItemTooltipCallback.EVENT.register { stack, _, _, lines ->
            ThermalTooltips.append(stack, lines)
        }
    }
}

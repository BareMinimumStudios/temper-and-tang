package com.bareminimumstudios.temperandtang.platform
import com.bareminimumstudios.temperandtang.client.TemperClient
import com.bareminimumstudios.temperandtang.client.ThermalTooltips
import net.fabricmc.api.ClientModInitializer
import net.minecraft.client.Minecraft
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback

object TemperFabricClient : ClientModInitializer {
    override fun onInitializeClient() {
        localServerRecipes = { Minecraft.getInstance().singleplayerServer?.recipeManager }
        TemperClient.initialize()
        ItemTooltipCallback.EVENT.register { stack, _, _, lines ->
            ThermalTooltips.append(stack, lines)
        }
    }
}

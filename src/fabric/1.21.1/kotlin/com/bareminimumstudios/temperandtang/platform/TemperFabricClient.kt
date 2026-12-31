package com.bareminimumstudios.temperandtang.platform
import com.bareminimumstudios.temperandtang.client.HandbookControl
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.KeyMapping
import com.bareminimumstudios.temperandtang.client.SwordFinish
import com.bareminimumstudios.temperandtang.client.TemperClient
import com.bareminimumstudios.temperandtang.client.ThermalTooltips
import com.bareminimumstudios.temperandtang.content.TemperContent
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry
import net.minecraft.client.renderer.BiomeColors
import net.fabricmc.api.ClientModInitializer
import com.bareminimumstudios.temperandtang.content.WorkshopSupply
import com.bareminimumstudios.temperandtang.content.DisplayItems
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback
import net.minecraft.client.renderer.RenderType

object TemperFabricClient : ClientModInitializer {
    override fun onInitializeClient() {
        net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin.register { context ->
            (com.bareminimumstudios.temperandtang.client.BowFinish.models +
                com.bareminimumstudios.temperandtang.compat.MeadowDairy.models.values).forEach { context.addModels(it) }
        }
        HandbookControl.binding = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(
            KeyMapping("key.temperandtang.handbook", InputConstants.KEY_G, "key.categories.inventory")
        )
        TemperClient.initialize()
        BlockEntityRendererRegistry.register(WorkshopSupply.TYPE, ::DisplayItems)
        val bases = SwordFinish.bases()
        if (bases.isNotEmpty()) ColorProviderRegistry.ITEM.register(SwordFinish::color, *bases)
        ColorProviderRegistry.BLOCK.register({ _, level, pos, _ ->
            if (level != null && pos != null) BiomeColors.getAverageWaterColor(level, pos) else 0x3F76E4
        }, TemperContent.block("quenching_trough"))
        val cutout = RenderType.cutout()
        for (name in listOf("bowyers_bench", "charcoal_hearth", "alloy_forge", "nether_alloy_forge")) {
            BlockRenderLayerMap.INSTANCE.putBlock(TemperContent.block(name), cutout)
        }
        ItemTooltipCallback.EVENT.register { stack, _, _, lines ->
            ThermalTooltips.append(stack, lines)
        }
    }
}

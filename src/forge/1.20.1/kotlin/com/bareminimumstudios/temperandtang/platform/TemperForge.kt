package com.bareminimumstudios.temperandtang.platform
import com.bareminimumstudios.temperandtang.client.HandbookControl
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.KeyMapping
import net.minecraftforge.client.event.RegisterKeyMappingsEvent
import net.minecraftforge.client.settings.KeyConflictContext
import com.bareminimumstudios.temperandtang.client.SwordFinish
import net.minecraft.world.level.storage.loot.entries.LootTableReference
import com.bareminimumstudios.temperandtang.legacy.Attributes
import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.WorkshopVerification
import com.bareminimumstudios.temperandtang.TemperCommands
import com.bareminimumstudios.temperandtang.client.TemperClient
import com.bareminimumstudios.temperandtang.client.ThermalTooltips
import com.bareminimumstudios.temperandtang.compat.TemplateLoot
import com.bareminimumstudios.temperandtang.content.OreGenerationFilter
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.content.WorkshopCatalog
import com.bareminimumstudios.temperandtang.smithing.AlloyRecipes
import com.bareminimumstudios.temperandtang.smithing.HotMetalHandling
import com.bareminimumstudios.temperandtang.smithing.PrecisionRefining
import com.bareminimumstudios.temperandtang.smithing.SteelUpgrades
import com.bareminimumstudios.temperandtang.smithing.ThermalRecipes
import com.bareminimumstudios.temperandtang.smithing.WorkshopFuel
import com.bareminimumstudios.temperandtang.station.WorkshopRecovery
import java.util.function.Supplier
import com.bareminimumstudios.temperandtang.content.WorkshopTab
import net.minecraft.core.registries.Registries
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.level.block.Block
import net.minecraftforge.eventbus.api.IEventBus
import net.minecraftforge.fml.ModList
import net.minecraftforge.fml.common.Mod
import net.minecraftforge.client.event.RegisterColorHandlersEvent
import net.minecraft.client.renderer.BiomeColors
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent
import net.minecraftforge.common.MinecraftForge
import net.minecraftforge.common.extensions.IForgeItemStack
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent
import net.minecraftforge.event.LootTableLoadEvent
import net.minecraftforge.event.RegisterCommandsEvent
import net.minecraftforge.event.entity.player.ItemTooltipEvent
import net.minecraftforge.event.server.ServerStoppedEvent
import net.minecraftforge.event.server.ServerStoppingEvent
import net.minecraftforge.event.TickEvent
import net.minecraftforge.registries.DeferredRegister

import com.bareminimumstudios.temperandtang.content.WorkshopSupply
import com.bareminimumstudios.temperandtang.content.DisplayItems
import net.minecraftforge.client.event.EntityRenderersEvent
@Mod(TemperAndTang.MOD_ID)
class TemperForge {
    private val bus=thedarkcolour.kotlinforforge.forge.MOD_BUS
    private val blocks = DeferredRegister.create(Registries.BLOCK, TemperAndTang.MOD_ID)
    private val items = DeferredRegister.create(Registries.ITEM, TemperAndTang.MOD_ID)
    private val recipeTypes = DeferredRegister.create(Registries.RECIPE_TYPE, TemperAndTang.MOD_ID)
    private val recipeSerializers = DeferredRegister.create(Registries.RECIPE_SERIALIZER, TemperAndTang.MOD_ID)
    init {
        val attributes = DeferredRegister.create(Registries.ATTRIBUTE,TemperAndTang.MOD_ID)
        Attributes.extra.forEach { (key,attr) -> attributes.register(key,Supplier {attr}) }
        attributes.register(bus)
        val placementModifiers = DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, TemperAndTang.MOD_ID)
        placementModifiers.register("tin_enabled", Supplier { OreGenerationFilter.TIN })
        placementModifiers.register("silver_enabled", Supplier { OreGenerationFilter.SILVER })
        placementModifiers.register(bus)
        WorkshopFuel.burnTime={ net.minecraftforge.common.ForgeHooks.getBurnTime(it, RecipeType.SMELTING) }
        WorkshopFuel.remainder={ (it as IForgeItemStack).craftingRemainingItem }

        recipeTypes.register("shaping", Supplier { ThermalRecipes.TYPE })
        recipeSerializers.register("shaping", Supplier { ThermalRecipes.SERIALIZER })
        recipeSerializers.register("shaping_shapeless", Supplier { ThermalRecipes.SHAPELESS })
        recipeTypes.register("alloying",Supplier {AlloyRecipes.TYPE})
        recipeSerializers.register("alloying",Supplier {AlloyRecipes.SERIALIZER})
        recipeSerializers.register("precision_refining",Supplier {PrecisionRefining.SERIALIZER})
        recipeSerializers.register("steel_upgrade",Supplier {SteelUpgrades.SERIALIZER})
        recipeTypes.register(bus)
        recipeSerializers.register(bus)
        TemperContent.blocks.forEach { (name, factory) ->
            val block = blocks.register(name, Supplier<Block> { factory() })
            items.register(name, Supplier<Item> { BlockItem(block.get(), Item.Properties()) })
        }
        val blockEntities = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TemperAndTang.MOD_ID)
        blockEntities.register("workshop_supply", Supplier { WorkshopSupply.createType() })
        blockEntities.register(bus)
        TemperContent.items.forEach { (name, factory) -> items.register(name, Supplier<Item> { factory() }) }
        MinecraftForge.EVENT_BUS.addListener { event: LootTableLoadEvent ->
            TemplateLoot.pools(event.name) {
                LootTableReference.lootTableReference(it)
            }.forEach { event.table.addPool(it.build()) }
        }
        MinecraftForge.EVENT_BUS.addListener { event: RegisterCommandsEvent -> TemperCommands.register(event.dispatcher) }
        MinecraftForge.EVENT_BUS.addListener { event: TickEvent.ServerTickEvent -> if(event.phase==TickEvent.Phase.END) { HotMetalHandling.tick(event.server); WorkshopVerification.tick(event.server) } }
        MinecraftForge.EVENT_BUS.addListener { event: ServerStoppingEvent -> WorkshopVerification.stop(event.server); WorkshopRecovery.stopping(event.server) }
        MinecraftForge.EVENT_BUS.addListener { event: ServerStoppedEvent -> WorkshopRecovery.clear(event.server); HotMetalHandling.clear() }
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient) ForgeClientEvents.register(bus)
        blocks.register(bus)
        val tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TemperAndTang.MOD_ID)
        tabs.register("main", Supplier { WorkshopTab.build(CreativeModeTab.builder()) })
        tabs.register(bus)
        items.register(bus)
        bus.addListener { event: FMLCommonSetupEvent -> event.enqueueWork { TemperAndTang.initialize { ModList.get().isLoaded(it) } } }
        bus.addListener { event: BuildCreativeModeTabContentsEvent ->
            TemperContent.populate(event.tabKey) { event.accept(it) }
        }
    }
}

private object ForgeClientEvents {
    fun register(bus: net.minecraftforge.eventbus.api.IEventBus) {
        bus.addListener { event: net.minecraftforge.client.event.ModelEvent.RegisterAdditional ->
            com.bareminimumstudios.temperandtang.client.BowFinish.models.forEach {
                event.register(it)
            }
        }
        bus.addListener { event: EntityRenderersEvent.RegisterRenderers ->
            event.registerBlockEntityRenderer(WorkshopSupply.TYPE, ::DisplayItems)
        }
        bus.addListener { event: RegisterColorHandlersEvent.Item ->
            val bases = SwordFinish.bases()
            if (bases.isNotEmpty()) event.register(SwordFinish::color, *bases)
        }
        bus.addListener { event: RegisterColorHandlersEvent.Block ->
            event.register({ _, level, pos, _ ->
                if (level != null && pos != null) BiomeColors.getAverageWaterColor(level, pos) else 0x3F76E4
            }, TemperContent.block("quenching_trough"))
        }
        bus.addListener { event: RegisterKeyMappingsEvent ->
            HandbookControl.binding = KeyMapping("key.temperandtang.handbook", KeyConflictContext.GUI,
                InputConstants.Type.KEYSYM, InputConstants.KEY_G, "key.categories.inventory")
            event.register(HandbookControl.binding)
        }
        bus.addListener { event: FMLClientSetupEvent -> event.enqueueWork { TemperClient.initialize(); MinecraftForge.EVENT_BUS.addListener { tooltip: ItemTooltipEvent -> ThermalTooltips.append(tooltip.itemStack,tooltip.toolTip) } } }
    }
}

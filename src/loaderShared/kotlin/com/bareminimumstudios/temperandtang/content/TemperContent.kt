package com.bareminimumstudios.temperandtang.content
import com.bareminimumstudios.temperandtang.compat.TemplateLoot
import com.bareminimumstudios.temperandtang.smithing.BlueprintStudies
import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.smithing.Finish
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceKey
import net.minecraft.world.item.*
import net.minecraft.world.level.block.*
import net.minecraft.world.level.block.state.properties.BlockStateProperties

object TemperContent {
    val blocks: Map<String, () -> Block> = linkedMapOf(
        "silver_ore" to { Block(blockProperties("silver_ore", Blocks.IRON_ORE)) },
        "deepslate_silver_ore" to { Block(blockProperties("deepslate_silver_ore", Blocks.DEEPSLATE_IRON_ORE)) },
        "silver_block" to { Block(blockProperties("silver_block", Blocks.IRON_BLOCK)) },
        "raw_silver_block" to { Block(blockProperties("raw_silver_block", Blocks.RAW_IRON_BLOCK)) },
        "tin_ore" to { Block(blockProperties("tin_ore", Blocks.IRON_ORE)) },
        "deepslate_tin_ore" to { Block(blockProperties("deepslate_tin_ore", Blocks.DEEPSLATE_IRON_ORE)) },
        "bowyers_bench" to { SupplyWorkshopBlock(blockProperties("bowyers_bench", Blocks.CRAFTING_TABLE).noOcclusion(), "bowyer") },
        "lapidary_bench" to { SupplyWorkshopBlock(blockProperties("lapidary_bench", Blocks.CRAFTING_TABLE).noOcclusion(), "jeweler") },
        "tin_block" to { Block(blockProperties("tin_block", Blocks.IRON_BLOCK)) },
        "bronze_block" to { Block(blockProperties("bronze_block", copperBlock())) },
        "steel_block" to { Block(blockProperties("steel_block", Blocks.IRON_BLOCK)) },
        "raw_tin_block" to { Block(blockProperties("raw_tin_block", Blocks.RAW_IRON_BLOCK)) },
        "alloy_forge" to { HeatedWorkshop(blockProperties("alloy_forge", Blocks.BLAST_FURNACE).lightLevel { if(it.getValue(BlockStateProperties.LIT)) 11 else 0 }.noOcclusion(),"alloy_forge") },
        "nether_alloy_forge" to { HeatedWorkshop(blockProperties("nether_alloy_forge", Blocks.BLAST_FURNACE).lightLevel { if(it.getValue(BlockStateProperties.LIT)) 11 else 0 }.noOcclusion(),"nether_alloy_forge") },
        "charcoal_hearth" to { HeatedWorkshop(blockProperties("charcoal_hearth", Blocks.FURNACE).lightLevel { if(it.getValue(BlockStateProperties.LIT)) 11 else 0 }.noOcclusion(),"hearth") },
        "shaping_anvil" to { SupplyWorkshopBlock(blockProperties("shaping_anvil", Blocks.ANVIL).noOcclusion(),"forge") },
        "quenching_trough" to { QuenchingBarrelBlock(blockProperties("quenching_trough", Blocks.OAK_PLANKS).noOcclusion()) },
        "finishing_anvil" to { SupplyWorkshopBlock(blockProperties("finishing_anvil", Blocks.ANVIL).noOcclusion(),"finishing") },
    )
    val items: Map<String, () -> Item> = linkedMapOf(
        "unrefined_netherite_alloy" to { Item(itemProperties("unrefined_netherite_alloy").fireResistant()) },
        "diamond_upgrade_smithing_template" to { DiamondUpgradeTemplateItem(itemProperties("diamond_upgrade_smithing_template")) },
        "unquenched_weapon" to { Item(itemProperties("unquenched_weapon").stacksTo(1)) },
        "raw_silver" to { Item(itemProperties("raw_silver")) },
        "silver_ingot" to { Item(itemProperties("silver_ingot")) },
        "silver_nugget" to { Item(itemProperties("silver_nugget")) },
        "raw_tin" to { Item(itemProperties("raw_tin")) },
        "silver_ring" to { Item(itemProperties("silver_ring").stacksTo(1)) },
        "gold_ring" to { Item(itemProperties("gold_ring").stacksTo(1)) },
        "rough_gem" to { Item(itemProperties("rough_gem").stacksTo(1)) },
        "cut_gem" to { Item(itemProperties("cut_gem").stacksTo(1)) },
        "tin_ingot" to { Item(itemProperties("tin_ingot")) },
        "tin_nugget" to { Item(itemProperties("tin_nugget")) },
        "steel_ingot" to { Item(itemProperties("steel_ingot")) },
        "steel_nugget" to { Item(itemProperties("steel_nugget")) },
        "bronze_ingot" to { Item(itemProperties("bronze_ingot")) },
        "bronze_blend" to { Item(itemProperties("bronze_blend")) },
        "bronze_nugget" to { Item(itemProperties("bronze_nugget")) },
        "smithing_flux" to { Item(itemProperties("smithing_flux")) },
        "blank_blueprint" to { Item(itemProperties("blank_blueprint")) },
        "smithing_blueprint" to { BlueprintItem(itemProperties("smithing_blueprint")) },
        "smithing_tongs" to { SmithingTongsItem(itemProperties("smithing_tongs").durability(256).stacksTo(1)) },
        "wooden_tongs" to { SmithingTongsItem(itemProperties("wooden_tongs").durability(24).stacksTo(1), wooden = true) },
        "wooden_pail" to { WoodenPailItem(itemProperties("wooden_pail").stacksTo(16)) },
        "water_pail" to { FilledPailItem(itemProperties("water_pail").stacksTo(1)) },
        "fluid_pail" to { FilledPailItem(itemProperties("fluid_pail").stacksTo(1)) },
        "powder_snow_pail" to { FilledPailItem(itemProperties("powder_snow_pail").stacksTo(1)) },
        "milk_pail" to { milkPail(itemProperties("milk_pail").stacksTo(1)) },
        "smithing_hammer" to { SmithingHammerItem(itemProperties("smithing_hammer").durability(384).stacksTo(1)) },
        "tempering_compound" to { FinishingMaterialItem(Finish.TEMPERED, itemProperties("tempering_compound")) },
        "honing_compound" to { FinishingMaterialItem(Finish.KEEN, itemProperties("honing_compound")) },
        "balance_weight" to { FinishingMaterialItem(Finish.WEIGHTED, itemProperties("balance_weight")) },
        "lightweight_grip" to { FinishingMaterialItem(Finish.LIGHTENED, itemProperties("lightweight_grip")) },
    ) + WorkshopCatalog.items + Lapidary.ids.associateWith { id ->
        { Item(itemProperties(id).stacksTo(if (id.startsWith("cut_")) 64 else 1)) }
    }
    // Keep legacy stacks and data holders loadable without offering them in Creative.
    private val hidden = setOf("bronze_blend", "unrefined_netherite_alloy", "silver_ring", "gold_ring", "rough_gem",
        "cut_gem", "unquenched_weapon", "fluid_pail", "smithing_blueprint")
    val creativeIds by lazy {
        val resin = "amber" in Lapidary.inputs
        blocks.keys + items.keys.filter { id ->
            id !in hidden && !id.startsWith("rough_") && !id.startsWith("cut_") &&
                (resin || "_amber_" !in id)
        }
    }

    fun populate(tab: ResourceKey<CreativeModeTab>, accept: (ItemStack) -> Unit) {
        for (id in creativeIds) {
            val item = item(id)
            if (WorkshopCatalog.tab(item) == tab) accept(item.defaultInstance)
        }
        if (tab == CreativeModeTabs.INGREDIENTS) {
            for (id in TemplateLoot.techniques) accept(BlueprintStudies.sheet(id))
        }
    }

    fun block(name: String): Block = BuiltInRegistries.BLOCK.getOptional(TemperAndTang.id(name)).orElse(Blocks.AIR)
    fun item(name: String): Item = BuiltInRegistries.ITEM.getOptional(TemperAndTang.id(name)).orElse(Items.AIR)
}

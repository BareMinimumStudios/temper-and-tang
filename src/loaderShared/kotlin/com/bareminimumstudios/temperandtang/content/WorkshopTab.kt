package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.compat.TemplateLoot
import com.bareminimumstudios.temperandtang.smithing.BlueprintStudies
import com.bareminimumstudios.temperandtang.smithing.BowPattern
import com.bareminimumstudios.temperandtang.smithing.ThermalState
import net.minecraft.core.HolderLookup
import net.minecraft.network.chat.Component
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.ItemStack

internal interface MilkPailVariants {
    fun variants(): List<ItemStack>
    fun dairyHint(stack: ItemStack): String?
}

internal object WorkshopTab {
    fun build(builder: CreativeModeTab.Builder): CreativeModeTab = builder
        .title(Component.translatable("itemGroup.temperandtang"))
        .icon { TemperContent.item("smithing_hammer").defaultInstance }
        .displayItems { params, output -> populate(params.holders()) { output.accept(it) } }
        .build()

    fun populate(registries: HolderLookup.Provider, accept: (ItemStack) -> Unit) {
        fun add(vararg ids: String) = ids.forEach { accept(TemperContent.item(it).defaultInstance) }
        add("charcoal_hearth", "alloy_forge", "shaping_anvil", "quenching_trough",
            "finishing_anvil", "nether_alloy_forge", "lapidary_bench", "bowyers_bench")
        add("smithing_hammer", "wooden_tongs", "smithing_tongs", "wooden_pail",
            "water_pail", "milk_pail")
        (TemperContent.item("milk_pail") as? MilkPailVariants)?.variants()?.forEach(accept)
        add("powder_snow_pail")
        for (metal in listOf("tin", "bronze", "silver", "steel")) {
            if (metal == "tin" || metal == "silver") {
                add("${metal}_ore", "deepslate_${metal}_ore", "raw_$metal", "raw_${metal}_block")
            }
            add("${metal}_ingot", "${metal}_nugget", "${metal}_block")
            WorkshopCatalog.items.keys.filter { it.startsWith("${metal}_") }.forEach { add(it) }
        }
        accept(ThermalState.workpiece(TemperContent.item("bronze_sword").defaultInstance, registries))
        add("unrefined_netherite_alloy")
        add("smithing_flux", "tempering_compound", "honing_compound", "balance_weight",
            "lightweight_grip", "diamond_upgrade_smithing_template", "blank_blueprint")
        TemplateLoot.techniques.forEach { accept(BlueprintStudies.sheet(it)) }

        accept(CreativeWorkshop.bow(null, false))
        accept(CreativeWorkshop.bow(null, true))
        for (frame in BowPattern.entries) accept(CreativeWorkshop.bow(frame, frame.crossbow))

        // Keep one ready-to-use example per technique. Lower ranks remain available by command.
        for ((key, rank) in CreativeWorkshop.techniques()) {
            val sample = CreativeWorkshop.sample(key, rank)
            if (!sample.isEmpty) accept(sample)
        }

        // Creative can supply finished amber even on versions without a resin source.
        for (stone in Lapidary.names) {
            accept(Lapidary.Cut(stone, seed = 0).stack())
            for (grade in 1..5) accept(Lapidary.finished(stone, grade).stack())
        }
        add("silver_ring", "gold_ring")
        for (style in Lapidary.styles) for (metal in Lapidary.metals) for (stone in Lapidary.names) {
            for (kind in listOf("ring", "necklace")) {
                accept(CreativeWorkshop.jewelry(stone, metal, kind, style, 5, "Creative"))
            }
        }
    }
}

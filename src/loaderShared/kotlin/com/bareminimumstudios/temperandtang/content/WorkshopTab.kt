package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.compat.TemplateLoot
import com.bareminimumstudios.temperandtang.smithing.BlueprintStudies
import net.minecraft.network.chat.Component
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.ItemStack

internal object WorkshopTab {
    fun build(builder: CreativeModeTab.Builder): CreativeModeTab = builder
        .title(Component.translatable("itemGroup.temperandtang"))
        .icon { TemperContent.item("smithing_hammer").defaultInstance }
        .displayItems { _, output -> populate { output.accept(it) } }
        .build()

    fun populate(accept: (ItemStack) -> Unit) {
        fun add(vararg ids: String) = ids.forEach { accept(TemperContent.item(it).defaultInstance) }
        add("charcoal_hearth", "alloy_forge", "shaping_anvil", "quenching_trough",
            "finishing_anvil", "nether_alloy_forge", "lapidary_bench")
        add("smithing_hammer", "wooden_tongs", "smithing_tongs", "wooden_pail",
            "water_pail", "milk_pail", "powder_snow_pail")
        for (metal in listOf("tin", "bronze", "silver", "steel")) {
            if (metal == "tin" || metal == "silver") {
                add("${metal}_ore", "deepslate_${metal}_ore", "raw_$metal", "raw_${metal}_block")
            }
            if (metal == "bronze") add("bronze_blend")
            add("${metal}_ingot", "${metal}_nugget", "${metal}_block")
            WorkshopCatalog.items.keys.filter { it.startsWith("${metal}_") }.forEach { add(it) }
        }
        add("smithing_flux", "tempering_compound", "honing_compound", "balance_weight",
            "lightweight_grip", "diamond_upgrade_smithing_template", "blank_blueprint")
        TemplateLoot.techniques.forEach { accept(BlueprintStudies.sheet(it)) }

        // Creative can supply finished amber even on versions without a resin source.
        for (stone in Lapidary.names) {
            accept(Lapidary.Cut(stone, seed = 0, step = 4, perfect = 4).stack())
        }
        for (style in Lapidary.styles) for (metal in Lapidary.metals) for (stone in Lapidary.names) {
            add("${style}_${metal}_${stone}_ring", "${style}_${metal}_${stone}_necklace")
        }
    }
}

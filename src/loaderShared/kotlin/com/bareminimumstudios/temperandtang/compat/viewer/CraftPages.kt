package com.bareminimumstudios.temperandtang.compat.viewer

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.content.CreativeWorkshop
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.bareminimumstudios.temperandtang.platform.itemById
import com.bareminimumstudios.temperandtang.smithing.BowCraft
import com.bareminimumstudios.temperandtang.smithing.BowPattern
import com.bareminimumstudios.temperandtang.station.BowyerStation
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

/** Examples only. The player performs each operation and earns the actual grade. */
internal fun craftPages(): List<WorkshopDisplay> = buildList {
    fun page(category: WorkshopCategory, path: String, inputs: List<List<ItemStack>>, output: ItemStack,
             note: String, detail: String) {
        add(WorkshopDisplay(TemperAndTang.id("viewer/${category.key}/$path"), category,
            inputs, output, emptyList(), note, detail))
    }

    for ((stone, raw) in Lapidary.inputs) {
        val cuts = (1..5).map { Lapidary.finished(stone, it).stack() }
        page(WorkshopCategory.CUTTING, stone, listOf(listOf(ItemStack(raw))), cuts[2],
            "Complete four passes. Grade varies.", "Inspect cloudy facets with the loupe. Each gets one attempt and a miss can lower the grade.")
        for ((metal, ingot) in Lapidary.metalSamples) {
            for ((index, style) in Lapidary.styles.withIndex()) {
                val level = listOf(1, 5, 10)[index]
                for (kind in listOf("ring", "necklace")) {
                    val example = Lapidary.jewel(Lapidary.finished(stone, 3), metal, kind, style, level, "")
                    page(WorkshopCategory.JEWELRY, "${style}_${metal}_${stone}_$kind",
                        listOf(cuts, listOf(ItemStack(ingot))), example, "Jewelry $level · Select $kind.",
                        "Choose $style and set the stone. Any cut grade works. Example shows grade 3.")
                }
            }
        }
    }

    if (!BowyerStation.enabled()) return@buildList
    fun archery(path: String, inputs: List<ItemStack>, output: ItemStack, note: String, detail: String) {
        page(WorkshopCategory.ARCHERY, path, inputs.map { listOf(it) }, output, note, detail)
    }
    for (frame in BowPattern.entries) {
        val ingredients = mutableListOf(ItemStack(Items.STICK, frame.sticks), ItemStack(Items.STRING, frame.thread),
            ItemStack(frame.material, frame.fittings))
        if (frame.crossbow) ingredients.add(ItemStack(Items.TRIPWIRE_HOOK))
        archery(frame.key, ingredients, CreativeWorkshop.bow(frame, frame.crossbow),
            "Bowyer ${frame.level} · ${frame.pullTicks} ticks", "Base draw time before upgrades. Performance depends on your work.")
    }
    for (crossbow in listOf(false, true)) {
        val path = if (crossbow) "crossbow" else "bow"
        val inputs = mutableListOf(ItemStack(Items.STICK, 3), ItemStack(Items.STRING, if (crossbow) 2 else 3))
        if (crossbow) inputs.addAll(listOf(ItemStack(Items.IRON_INGOT), ItemStack(Items.TRIPWIRE_HOOK)))
        val result = CreativeWorkshop.bow(null, crossbow)
        archery(path, inputs, result, if (crossbow) "Fit the lock and test tension." else "Balance both limbs and string.",
            "Bench example. Your timing determines quality.")
        val wax = itemById(ResourceLocation.fromNamespaceAndPath("rootandremedy", "beeswax"))
        for (waxed in listOf(false, true)) {
            if (waxed && wax == Items.AIR) continue
            val worn = result.copy().also { it.damageValue = it.maxDamage / 2 }
            val repaired = worn.copy()
            if (!BowCraft.restring(repaired, 100, 100, waxed)) continue
            val parts = mutableListOf(worn, ItemStack(Items.STRING))
            if (waxed) parts.add(ItemStack(wax))
            archery("restring_${path}_$waxed", parts, repaired, if (waxed) "Waxed restring · up to 45%" else "Restring · up to 35%",
                "Damaged bench gear only. Aim for 60% quality or higher. Put optional beeswax in the point slot.")
        }
    }
    if (TemperAndTang.config.bowyerArrows.get()) archery("arrows",
        listOf(ItemStack(Items.STICK), ItemStack(Items.FEATHER), ItemStack(Items.FLINT)),
        ItemStack(Items.ARROW, 4), "Fletch up to 16 sets.", "At 90% quality, earn one extra arrow per four sets, capped at 64.")
}

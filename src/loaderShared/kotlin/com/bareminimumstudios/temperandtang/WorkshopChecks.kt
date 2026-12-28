package com.bareminimumstudios.temperandtang

import com.bareminimumstudios.temperandtang.content.*
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import com.bareminimumstudios.temperandtang.station.Tiller
import com.bareminimumstudios.temperandtang.smithing.*
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.bareminimumstudios.temperandtang.platform.recipeById
import com.bareminimumstudios.temperandtang.platform.serverRecipes
import net.minecraft.commands.CommandSourceStack
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

internal object WorkshopChecks {
    fun verify(source: CommandSourceStack) {
        // Inspect the final server registry, including changes made by other datapacks.
        val recipes = source.level.serverRecipes()
        val routing = listOf("minecraft:iron_hoe", "minecraft:diamond_hoe", "temperandtang:tin_hoe",
            "minecraft:iron_pickaxe", "minecraft:diamond_pickaxe").joinToString { id ->
            val recipe = recipes.recipeById(requireNotNull(ResourceLocation.tryParse(id))).orElse(null)?.value()
            val route = when (recipe?.type) {
                null -> "absent"
                RecipeType.CRAFTING -> "crafting"
                ThermalRecipes.TYPE -> "shaping"
                RecipeType.SMITHING -> "smithing"
                else -> "custom"
            }
            "$id=$route"
        }
        TemperAndTang.logger.info("Workshop recipe routes: {}", routing)
        val tab = mutableListOf<ItemStack>()
        WorkshopTab.populate(source.registryAccess()) { tab.add(it) }
        val bows = tab.filter { BowCraft.record(it) != null && FinishProfile.read(Craftsmanship.root(it)).isEmpty() }
        check(bows.size == 6)
        // The tab must not consume random rolls or change when it is rebuilt.
        check(bows.none { requireNotNull(BowCraft.record(it)).contains("trait") })
        if (TemperAndTang.config.traitPower.get() == 1.0) {
            for (crossbow in listOf(false, true)) for ((roll, tier) in listOf(
                .001 to TraitTier.EXCEPTIONAL, .01 to TraitTier.RARE, .05 to TraitTier.UNCOMMON
            )) {
                val piece = ItemStack(if (crossbow) Items.CROSSBOW else Items.BOW)
                BowCraft.finish(piece, Tiller.sample(crossbow), 10, "Trial", traitRoll = roll)
                val fitted = CreativeWorkshop.fit(piece, BowFitting.NETHERITE)
                for (item in listOf(piece, fitted)) {
                    val record = requireNotNull(BowCraft.record(item))
                    check(record.stringOrEmpty("trait") == tier.key)
                    check(record.intOrZero("trait_haste") + record.intOrZero("trait_velocity") ==
                        when (tier) { TraitTier.EXCEPTIONAL -> 7; TraitTier.RARE -> 3; else -> 2 })
                }
            }
            TemperAndTang.logger.info("BOW_TRAITS_PASSED: three bands retained through netherite on both frames")
        }
        for (bow in bows) {
            val full = CreativeWorkshop.fit(bow, BowFitting.NETHERITE)
            check(!full.isEmpty && BowCraft.next(full) == null && BowCraft.next(bow) != null)
            check(CreativeWorkshop.fit(full, BowFitting.NETHERITE).isEmpty)
        }
        val jewelry = tab.filter { Craftsmanship.root(it).intOrZero("cut_grade") == 5 }
        check(jewelry.size == Lapidary.styles.size * Lapidary.metals.size * Lapidary.names.size * 2)
        for (piece in jewelry) {
            val lower = CreativeWorkshop.jewel(piece, 2, "Test")
            check(lower.item == piece.item && Craftsmanship.root(lower).intOrZero("cut_grade") == 2)
        }
        val sword = ItemStack(Items.IRON_SWORD)
        for (grade in CraftGrade.entries) check(Craftsmanship.grade(CreativeWorkshop.grade(sword, grade, "Test")) == grade)
        val graded = CreativeWorkshop.grade(sword, CraftGrade.MASTERWORK, "Test")
        check(CraftTraits.recorded(CreativeWorkshop.trait(graded, ForgeTrait.HONED)) == ForgeTrait.HONED)
        check(CreativeWorkshop.trait(graded, ForgeTrait.SUPPLE).isEmpty)
        val options = CreativeWorkshop.techniques()
        for (finish in Finish.entries) {
            val result = CreativeWorkshop.sample(finish.key, options.getValue(finish.key))
            check(FinishProfile.read(Craftsmanship.root(result)).singleOrNull()?.rank == finish.ranks) { "Missing $finish on sample" }
            check(CreativeWorkshop.technique(result, finish.key, finish.ranks).isEmpty)
            check(tab.any { it.item == result.item && FinishProfile.read(Craftsmanship.root(it)) == FinishProfile.read(Craftsmanship.root(result)) }) { "Creative tab missing $finish" }
        }
        check(tab.mapNotNull(MiningEdge::read).toSet() == setOf(MiningEdge.PRECISION_III, MiningEdge.DELICATE))
        val tool = CreativeWorkshop.grade(ItemStack(Items.IRON_PICKAXE), CraftGrade.MASTERWORK, "Test")
        val precision = CreativeWorkshop.technique(tool, "precision", 3)
        check(MiningEdge.read(precision) == MiningEdge.PRECISION_III)
        check(CreativeWorkshop.technique(precision, "delicate", 1).isEmpty)
        check(CreativeWorkshop.technique(precision, "optimized", 1).isEmpty)
        check(MiningEdge.read(CreativeWorkshop.technique(tool, "delicate", 1)) == MiningEdge.DELICATE)
        check(CreativeWorkshop.technique(graded, "insulated_soles", 1).isEmpty)
        check(CreativeWorkshop.technique(graded, "keen", 6).isEmpty)
        TemperAndTang.logger.info("CREATIVE_VERIFY_PASSED: ${options.size} techniques, grades, traits, conflicts, six frames and ${jewelry.size} jewels")
    }
}

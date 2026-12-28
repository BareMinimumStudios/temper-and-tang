package com.bareminimumstudios.temperandtang

import com.bareminimumstudios.temperandtang.content.*
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.smithing.*
import net.minecraft.commands.CommandSourceStack
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

internal object WorkshopChecks {
    fun verify(source: CommandSourceStack) {
        val tab = mutableListOf<ItemStack>()
        WorkshopTab.populate(source.registryAccess()) { tab.add(it) }
        val bows = tab.filter { BowCraft.record(it) != null && FinishProfile.read(Craftsmanship.root(it)).isEmpty() }
        check(bows.size == 6)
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

package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.platform.intOrZero
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.item.ItemStack

/** Stored independently of craftsmanship so reforging and changing metal cannot reroll the cut. */
enum class DiamondCut(val grade: Int) {
    ONE(1), TWO(2), THREE(3), FOUR(4), FIVE(5);

    val durabilityPercent = (grade - 3) * 5
    val performance = (grade - 3) * .025

    fun durability(maximum: Int) = ((maximum.toLong() * (100 + durabilityPercent) + 50) / 100)
        .coerceIn(1, Int.MAX_VALUE.toLong()).toInt()

    companion object {
        const val KEY = "diamond_cut"

        private fun of(grade: Int) = entries.firstOrNull { it.grade == grade }
        fun recorded(root: CompoundTag) = of(root.intOrZero(KEY))

        fun fromStone(stack: ItemStack): DiamondCut? {
            if (stack.item != TemperContent.item("cut_diamond")) return null
            val cut = Lapidary.read(stack) ?: return null
            return if (cut.done && cut.stone == "diamond") of(cut.grade) else null
        }
    }
}

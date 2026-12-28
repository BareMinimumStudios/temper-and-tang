package com.bareminimumstudios.temperandtang.smithing
import com.bareminimumstudios.temperandtang.legacy.*

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.isMiningTool
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import com.bareminimumstudios.temperandtang.legacy.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.item.ItemStack
import com.bareminimumstudios.temperandtang.legacy.CustomData
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.block.state.BlockState

/** A cutting edge is independent of the tool's temper. Only one profile fits at a time. */
enum class MiningEdge(val key: String, val gem: String, val tools: Int, val grade: Int, val accuracy: Int, val yieldLevel: Int) {
    PRECISION_I("precision_1", "quartz", 2, 3, 65, 1),
    PRECISION_II("precision_2", "quartz", 5, 4, 80, 2),
    PRECISION_III("precision_3", "quartz", 10, 5, 95, 3),
    DELICATE("delicate", "amethyst", 5, 4, 80, 0);

    val translation get() = "temperandtang.edge." + key

    fun qualifies(score: Double) = score.isFinite() && score in 0.0..1.0 && score >= accuracy / 100.0

    fun problem(tool: ItemStack, stone: ItemStack, mastery: Int): String? {
        if (!tool.isMiningTool() || !GearSupport.supported(tool) || Craftsmanship.grade(tool) == null ||
            ThermalState.pending(tool)) return "forged_tool"
        if (conflict(tool)) return "conflict"
        if (FinishProfile.read(Craftsmanship.root(tool)).any { it.finish.slot == FinishSlot.GEOMETRY }) return "occupied"
        val previous = read(tool)
        if (previous != null && (previous == DELICATE || this == DELICATE || previous.yieldLevel + 1 != yieldLevel))
            return "occupied"
        if (previous == null && yieldLevel > 1) return "previous"
        val cut = Lapidary.read(stone)
        if (cut == null || !cut.done || cut.stone != gem || cut.grade < grade) return "grade"
        if (mastery < tools) return "mastery"
        return null
    }

    fun apply(tool: ItemStack, stone: ItemStack, mastery: Int, score: Double): ItemStack {
        if (!qualifies(score) || problem(tool, stone, mastery) != null) return ItemStack.EMPTY
        val data = tool.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
        val mark = data.compoundOrEmpty("temperandtang")
        mark.putString("mining_edge", key)
        data.put("temperandtang", mark)
        return tool.copy().also { it.set(DataComponents.CUSTOM_DATA, CustomData.of(data)) }
    }

    companion object {
        fun read(tool: ItemStack): MiningEdge? {
            if (tool.isEmpty || !tool.has(DataComponents.CUSTOM_DATA)) return null
            val key = Craftsmanship.root(tool).stringOrEmpty("mining_edge")
            if (key.isEmpty()) return null
            return entries.firstOrNull { it.key == key }
        }

        fun accepts(stone: ItemStack) = Lapidary.read(stone)?.let {
            it.done && (it.stone == "amethyst" || it.stone == "quartz")
        } == true

        fun next(tool: ItemStack, stone: ItemStack): MiningEdge? {
            val cut = Lapidary.read(stone)?.takeIf { it.done } ?: return null
            return when (cut.stone) {
                "amethyst" -> DELICATE
                "quartz" -> when (read(tool)) {
                    PRECISION_I -> PRECISION_II
                    PRECISION_II, PRECISION_III -> PRECISION_III
                    else -> PRECISION_I
                }
                else -> null
            }
        }

        private fun conflict(stack:ItemStack) =
            net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(stack).keys.any {
                it==Enchantments.BLOCK_FORTUNE || it==Enchantments.SILK_TOUCH
            }

        fun active(tool: ItemStack): MiningEdge? {
            val edge = read(tool) ?: return null
            return edge.takeIf { TemperAndTang.config.enabled.get() && tool.isMiningTool() &&
                Craftsmanship.grade(tool) != null && !conflict(tool) }
        }

        // Let the block's loot table handle modded drops and exclusions in a single roll.
        // Only the temporary loot context sees this copy. The held tool never gains an enchantment.
        fun lootTool(level: ServerLevel, state: BlockState, tool: ItemStack): ItemStack {
            val edge = active(tool) ?: return tool
            if (state.requiresCorrectToolForDrops() && !tool.isCorrectToolForDrops(state)) return tool
            val rule = if (edge == DELICATE) Enchantments.SILK_TOUCH else Enchantments.BLOCK_FORTUNE
            return tool.copy().also { it.enchant(rule, edge.yieldLevel.coerceAtLeast(1)) }
        }
    }
}

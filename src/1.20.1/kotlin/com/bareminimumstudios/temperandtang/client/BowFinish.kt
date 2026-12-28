package com.bareminimumstudios.temperandtang.client
import com.bareminimumstudios.temperandtang.legacy.*

import com.bareminimumstudios.temperandtang.TemperAndTang
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.resources.model.BakedModel
import com.bareminimumstudios.temperandtang.platform.bowModel
import com.bareminimumstudios.temperandtang.legacy.DataComponents
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.Level

/** Resolve the vanilla use predicates against the actual held stack, including charged ammunition. */
object BowFinish {
    private val frames = com.bareminimumstudios.temperandtang.smithing.BowPattern.entries
    private val types = listOf("bow", "crossbow") + frames.map { it.key }
    private val fittings = com.bareminimumstudios.temperandtang.smithing.BowFitting.entries
    val models = (listOf("") + fittings.map { it.name.lowercase() + "/" }).flatMap { folder ->
        types.map { TemperAndTang.id("bowyer/$folder$it") }
    }
    fun resolve(stack: ItemStack, level: Level?, user: LivingEntity?, seed: Int): BakedModel? {
        val base = when (stack.item) {
            Items.BOW -> 0
            Items.CROSSBOW -> 1
            else -> return null
        }
        val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return null
        val rank = tag.getCompound("temperandtang:bowyer").getInt("fittings").takeIf { it in 1..fittings.size } ?: 0
        if (!tag.getBoolean("temperandtang:wrapped_grip") && (rank == 0 || stack.has(DataComponents.CUSTOM_MODEL_DATA))) return null
        val frame = frames.firstOrNull { it.key == tag.getString("temperandtang:frame") && it.crossbow == (base == 1) }
        val index = if (frame == null) base else 2 + frame.ordinal
        val manager = Minecraft.getInstance().modelManager
        val model = bowModel(manager, models[types.size*rank + index]) ?: return null
        if (model === manager.missingModel) return null
        return model.overrides.resolve(model, stack, level as? ClientLevel, user, seed) ?: model
    }
}

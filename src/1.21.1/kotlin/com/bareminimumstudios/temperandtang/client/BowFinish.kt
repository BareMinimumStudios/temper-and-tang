package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.TemperAndTang
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.resources.model.BakedModel
import com.bareminimumstudios.temperandtang.platform.bowModel
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.Level

/** Resolve the vanilla use predicates against the actual held stack, including charged ammunition. */
object BowFinish {
    val models = listOf("bow", "crossbow").map { TemperAndTang.id("bowyer/$it") }
    fun resolve(stack: ItemStack, level: Level?, user: LivingEntity?, seed: Int): BakedModel? {
        val index = when (stack.item) {
            Items.BOW -> 0
            Items.CROSSBOW -> 1
            else -> return null
        }
        if (stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getBoolean("temperandtang:wrapped_grip") != true) return null
        val manager = Minecraft.getInstance().modelManager
        val model = bowModel(manager, models[index])
        if (model === manager.missingModel) return null
        return model.overrides.resolve(model, stack, level as? ClientLevel, user, seed) ?: model
    }
}

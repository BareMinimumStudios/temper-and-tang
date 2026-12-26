package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.platform.applyBowFinish
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

/** Alternate frames remain ordinary bows/crossbows for ammunition, enchantments and mod compatibility. */
enum class BowPattern(val key: String, val level: Int, val sticks: Int, val metal: String,
                      val fittings: Int, val velocity: Int, val pullTicks: Int, val spread: Int,
                      val damageDelta: Int, val builtIn: BowFitting? = null) {
    SHORT("shortbow", 3, 3, "leather", 1, -6, 16, -3, -100),
    LONG("longbow", 5, 4, "bronze_ingot", 1, 8, 24, 5, 150, BowFitting.BRONZE),
    HEAVY("arbalest", 7, 4, "steel_ingot", 2, 12, 30, 3, 350, BowFitting.STEEL),
    RECURVE("recurve", 8, 3, "steel_ingot", 2, 4, 18, -4, -50, BowFitting.STEEL);

    val crossbow get() = this == HEAVY
    val material get() = if (this == SHORT) Items.LEATHER else TemperContent.item(metal)
    val thread get() = if (crossbow) 2 else 3
    val costs get() = listOf(sticks, thread, fittings, if (crossbow) 1 else 0)
    fun create(): ItemStack {
        val stack = ItemStack(if (crossbow) Items.CROSSBOW else Items.BOW)
        applyBowFinish(stack, crossbow, key)
        com.bareminimumstudios.temperandtang.platform.setFrameDuration(stack, pullTicks)
        stack.set(DataComponents.ITEM_NAME, Component.translatable("temperandtang.bowyer.$key"))
        return stack
    }
}

package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.platform.intOrZero
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.util.Mth
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData

internal object PailWear {
    const val USES = 5
    private const val KEY = "pail_wear"

    private fun wear(stack: ItemStack): Int =
        (stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.intOrZero(KEY) ?: 0).coerceIn(0, USES)

    fun copy(source: ItemStack, target: ItemStack): ItemStack = withWear(target, wear(source))

    fun emptyAfterUse(full: ItemStack): ItemStack {
        val worn = wear(full) + 1
        return if (worn >= USES) ItemStack.EMPTY else withWear(ItemStack(TemperContent.item("wooden_pail")), worn)
    }

    private fun withWear(stack: ItemStack, worn: Int): ItemStack {
        if (worn > 0) {
            val data = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: CompoundTag()
            data.putInt(KEY, worn)
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data))
        }
        return stack
    }

    fun remaining(stack: ItemStack) = USES - wear(stack)
    fun visible(stack: ItemStack): Boolean = wear(stack) > 0
    fun width(stack: ItemStack): Int = Mth.ceil(13f * remaining(stack) / USES)
    fun color(stack: ItemStack): Int = Mth.hsvToRgb(remaining(stack) / (3f * USES), 1f, 1f)
}

open class PailItem(properties: Properties) : Item(properties) {
    override fun isBarVisible(stack: ItemStack): Boolean = PailWear.visible(stack)
    override fun getBarWidth(stack: ItemStack): Int = PailWear.width(stack)
    override fun getBarColor(stack: ItemStack): Int = PailWear.color(stack)
}

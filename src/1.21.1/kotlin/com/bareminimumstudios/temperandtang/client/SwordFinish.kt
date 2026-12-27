package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.smithing.CraftMaterials
import com.bareminimumstudios.temperandtang.smithing.ForgeMaterial
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.ItemStack

/** Layer zero belongs to the installed weapon model. Leave native tiers and extra layers intact. */
internal object SwordFinish {
    fun bases() = BuiltInRegistries.ITEM.filter {
        val id = BuiltInRegistries.ITEM.getKey(it)
        id.namespace == "simplyswords" && id.path.startsWith("iron_")
    }.toTypedArray()

    fun color(stack: ItemStack, layer: Int): Int {
        if (layer != 0) return -1
        return when (CraftMaterials.recorded(stack)) {
            ForgeMaterial.BRONZE -> 0xFFFFA461.toInt()
            ForgeMaterial.TIN -> 0xFFAEDAD8.toInt()
            ForgeMaterial.SILVER -> 0xFFE8E6FF.toInt()
            ForgeMaterial.STEEL -> 0xFF909BB3.toInt()
            else -> -1
        }
    }
}

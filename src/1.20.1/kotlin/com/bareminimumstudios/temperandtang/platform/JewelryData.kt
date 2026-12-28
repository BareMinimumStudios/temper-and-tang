package com.bareminimumstudios.temperandtang.platform

import com.bareminimumstudios.temperandtang.legacy.AttributeModifier
import com.bareminimumstudios.temperandtang.content.JewelStat
import net.minecraft.world.item.ItemStack
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.entity.ai.attributes.AttributeModifier as Vanilla

internal fun applyJewelryStats(stack:ItemStack,kind:String,vararg stats:JewelStat) {
    stack.removeTagKey("temperandtang:jewel")
    val stat=stats.singleOrNull() ?: return
    val tag=stat.modifier.raw.save()
    tag.putString("attribute",BuiltInRegistries.ATTRIBUTE.getKey(stat.attribute).toString())
    stack.orCreateTag.put("temperandtang:jewel",tag)
}
internal fun jewelryModifiers(stack:ItemStack):List<AttributeModifier> {
    val data=stack.tag?.takeIf { it.contains("temperandtang:jewel") } ?: return emptyList()
    val mod=Vanilla.load(data.getCompound("temperandtang:jewel")) ?: return emptyList()
    return listOf(AttributeModifier(mod))
}

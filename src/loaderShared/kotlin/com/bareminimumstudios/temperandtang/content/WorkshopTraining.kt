package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.smithing.JewelryTraining
import net.minecraft.world.entity.player.Player

internal fun Player.workshopPoints(skill: String): Int {
    val prefix = "temperandtang.$skill."
    return jewelryTags().firstOrNull { it.startsWith(prefix) }
        ?.removePrefix(prefix)?.substringBefore('.')?.toIntOrNull()?.coerceIn(0,90) ?: 0
}

internal fun Player.jewelryTraining(): JewelryTraining {
    val prefix = "temperandtang.setting."
    return JewelryTraining.read(jewelryTags().firstOrNull { it.startsWith(prefix) }?.removePrefix(prefix))
}

internal fun Player.storePractice(skill: String, encoded: String) {
    if (isCreative) return
    val prefix = "temperandtang.$skill."
    val old = jewelryTags().firstOrNull { it.startsWith(prefix) }
    if (old == prefix + encoded) return
    if (old != null) removeTag(old)
    if (!addTag(prefix + encoded) && old != null) addTag(old)
}

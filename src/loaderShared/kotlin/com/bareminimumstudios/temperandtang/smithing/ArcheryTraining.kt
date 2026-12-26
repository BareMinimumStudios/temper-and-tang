package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.content.jewelryTags
import com.bareminimumstudios.temperandtang.platform.RangeArrow
import com.bareminimumstudios.temperandtang.platform.workshopMessage
import com.bareminimumstudios.temperandtang.station.BowyerStation
import net.minecraft.core.Direction.Axis
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3
import kotlin.math.abs

internal object ArcheryTraining {
    private const val xpKey = "temperandtang.bowyer."
    private const val milestone = "temperandtang.archery_trial_"

    fun hit(arrow: RangeArrow, start: Vec3, hit: BlockHitResult) {
        val player = arrow.owner as? Player ?: return
        if (!BowyerStation.enabled() || player.isSpectator || player.isCreative ||
            !arrow.level().getBlockState(hit.blockPos).`is`(Blocks.TARGET)) return
        val center = Vec3.atCenterOf(hit.blockPos)
        val p = hit.location.subtract(center)
        val axis = hit.direction.axis
        if (axis == Axis.Y || abs(p.y) > .09 || abs(if (axis == Axis.X) p.z else p.x) > .09) return
        // Measure the shot from launch, so walking away after shooting cannot extend the range.
        val distance = center.subtract(start).horizontalDistance()
        val tier = when {
            distance >= 35.5 -> 3
            distance >= 23.5 -> 2
            distance >= 11.5 -> 1
            else -> return
        }
        val tags = player.jewelryTags()
        val old = tags.firstOrNull { it.startsWith(xpKey) }
        val xp = old?.removePrefix(xpKey)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val reward = minOf(tier,BowyerProgress.MAX_XP-xp)
        if (reward <= 0 || !player.addTag(milestone+tier)) return
        if (old != null) player.removeTag(old)
        if (!player.addTag(xpKey+(xp+reward))) {
            player.removeTag(milestone+tier)
            if (old != null) player.addTag(old)
            return
        }
        if (player is net.minecraft.server.level.ServerPlayer) player.workshopMessage(Component.translatable("temperandtang.bowyer.bullseye",tier*12,reward),true)
    }
}

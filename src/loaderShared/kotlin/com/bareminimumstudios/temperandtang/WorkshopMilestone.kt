package com.bareminimumstudios.temperandtang

import com.bareminimumstudios.temperandtang.platform.workshopServer
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.player.Player

/** Award only after a station commits the work. A pack may remove the advancement. */
internal enum class WorkshopMilestone {
    SHAPE, QUENCH, FINISH, EDGE, STUDY, CUT, PERFECT, SET, MASTERWORK;

    private val id = TemperAndTang.id("workshop/" + name.lowercase())

    fun award(player: Player) {
        if (player !is ServerPlayer || player.isSpectator) return
        val milestone = player.workshopServer()?.advancements?.get(id) ?: return
        player.advancements.award(milestone, "completed")
    }
}

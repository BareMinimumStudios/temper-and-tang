package com.bareminimumstudios.temperandtang.mixin

import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import com.pockyl.diegesis.api.station.StationContext
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At

/** A disconnect during a send can remove the smith from the list still being traversed. */
@Mixin(targets = ["com.pockyl.diegesis.impl.server.ActiveStation"], remap = false)
abstract class WorkshopRecipientsMixin {
    // Optional for Diegesis versions that no longer iterate these lists directly.
    @WrapOperation(
        method = ["forEachRecipient"],
        at = [At(value = "INVOKE", target = "Ljava/util/List;iterator()Ljava/util/Iterator;")],
        require = 0, remap = false
    )
    private fun temperRecipients(players: List<*>, original: Operation<Iterator<*>>): Iterator<*> {
        val workshop = (this as StationContext).type().id().namespace == "temperandtang"
        return original.call(if (workshop && players.isNotEmpty()) players.toList() else players)
    }
}

package com.bareminimumstudios.temperandtang.compat

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.station.WorkshopRecovery
import com.bareminimumstudios.temperandtang.content.BarrelWater
import com.bareminimumstudios.temperandtang.content.SupplyWorkshopBlock
import com.bareminimumstudios.temperandtang.content.WorkshopBlock
import com.bareminimumstudios.temperandtang.content.WorkshopSupply
import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import snownee.jade.api.*
import snownee.jade.api.config.IPluginConfig

/** Only Jade discovers this class. Send a short status, never the saved job or its owner. */
@WailaPlugin
class TemperJadePlugin : IWailaPlugin {
    override fun register(registration: IWailaCommonRegistration) {
        registration.registerBlockDataProvider(Status, SupplyWorkshopBlock::class.java)
    }

    override fun registerClient(registration: IWailaClientRegistration) {
        registration.registerBlockComponent(Tooltip, SupplyWorkshopBlock::class.java)
    }

    private companion object {
        const val KEY = "temperandtang:workshop"
    }

    // Jade 26 requires distinct providers. Both sides use the same registration ID.
    object Status : IServerDataProvider<BlockAccessor> {
        override fun getUid() = TemperAndTang.id("workshop")

        override fun appendServerData(tag: CompoundTag, accessor: BlockAccessor) {
            val level = accessor.level
            val pos = WorkshopBlock.anchor(level, accessor.position, accessor.blockState)
            val supply = level.getBlockEntity(pos) as? WorkshopSupply ?: return
            val status = CompoundTag()
            when ((supply.blockState.block as? SupplyWorkshopBlock)?.kind) {
                "hearth", "alloy_forge", "nether_alloy_forge" -> {
                    val heat = supply.heating
                    when {
                        heat.readyForPickup -> status.putString("state", "ready")
                        heat.busy -> {
                            status.putString("state", if (heat.burning) "working" else "paused")
                            status.putInt("progress", (100L * heat.elapsed / heat.duration.coerceAtLeast(1)).toInt().coerceIn(0, 99))
                        }
                    }
                    status.putInt("fuel", supply.supply.count)
                }
                "trough" -> {
                    status.putInt("water", BarrelWater.charges(level, pos))
                    when {
                        supply.quenchUntil < 0 -> status.putString("state", "ready")
                        supply.quenchUntil > 0 -> status.putString("state", "quenching")
                    }
                }
                else -> {
                    // Checkpoints are also written during play. Only their owner can resume.
                    val saved = supply.bowPause ?: supply.hammerPause
                    when {
                        WorkshopRecovery.inUse(supply) -> status.putString("state", "busy")
                        saved != null && saved.stringOrEmpty("owner") == accessor.player.uuid.toString() ->
                            status.putString("state", "resume")
                    }
                }
            }
            if (!status.isEmpty) tag.put(KEY, status)
        }
    }

    object Tooltip : IBlockComponentProvider {
        override fun getUid() = TemperAndTang.id("workshop")

        override fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig) {
            val info = accessor.serverData.compoundOrEmpty(KEY)
            fun line(key: String, vararg args: Any) {
                tooltip.add(Component.translatable("temperandtang.jade.$key", *args))
            }
            when (val state = info.stringOrEmpty("state")) {
                "working", "paused" -> line(state, info.intOrZero("progress"))
                "ready", "busy", "resume", "quenching" -> line(state)
            }
            if (info.contains("fuel")) line("fuel", info.intOrZero("fuel"))
            if (info.contains("water")) line("water", info.intOrZero("water"), BarrelWater.CAPACITY)
        }
    }
}

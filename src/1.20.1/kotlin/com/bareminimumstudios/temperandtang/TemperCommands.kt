package com.bareminimumstudios.temperandtang

import com.bareminimumstudios.temperandtang.platform.canVerifyWorkshop
import com.bareminimumstudios.temperandtang.smithing.CraftRules
import com.bareminimumstudios.temperandtang.smithing.SmithingProgress
import com.bareminimumstudios.temperandtang.smithing.Specialty
import com.mojang.brigadier.CommandDispatcher
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.network.chat.Component

object TemperCommands {
    fun register(dispatcher: CommandDispatcher<CommandSourceStack>) {
        dispatcher.register(Commands.literal("temperandtang")
            .then(Commands.literal("verify_workshops").requires { it.canVerifyWorkshop() }.executes {
                try {
                    LegacyVerification.run(it.source)
                } catch (e: Exception) {
                    TemperAndTang.logger.error("LEGACY_VERIFY_FAILED", e)
                    throw e
                }
                WorkshopVerification.start(it.source)
                1
            })
            .then(Commands.literal("mastery").executes { context ->
                val player=context.source.playerOrException
                val data=SmithingProgress.get(context.source.server)
                val level=data.level(player.uuid)
                context.source.sendSuccess({if(level>=20) Component.translatable("temperandtang.craft.mastery_max",level,data.xp(player.uuid)) else Component.translatable("temperandtang.craft.mastery_status",level,data.xp(player.uuid),CraftRules.nextLevelXp(level))},false)
                context.source.sendSuccess({
                    Component.translatable("temperandtang.craft.specialties", *Specialty.entries.map {
                        data.specialties.level(player.uuid, it)
                    }.toTypedArray())
                }, false)
                1
            })
        )
    }
}

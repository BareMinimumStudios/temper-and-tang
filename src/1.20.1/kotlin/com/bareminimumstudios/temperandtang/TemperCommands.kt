package com.bareminimumstudios.temperandtang

import com.bareminimumstudios.temperandtang.platform.canVerifyWorkshop
import com.mojang.brigadier.CommandDispatcher
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.network.chat.Component

object TemperCommands {
    fun register(dispatcher: CommandDispatcher<CommandSourceStack>) {
        dispatcher.register(WorkshopCommands.attach(Commands.literal("temperandtang"))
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
        )
    }
}

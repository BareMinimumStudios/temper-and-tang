package com.bareminimumstudios.temperandtang

import net.minecraft.commands.CommandSourceStack

object ThermalVerification {
    fun start(source: CommandSourceStack) {
        try {
            CraftVerification.startThermal(source)
        } catch (failure: Exception) {
            TemperAndTang.logger.error("TEMPER_CRAFT_THERMAL_FAILED", failure)
            throw failure
        }
    }
}

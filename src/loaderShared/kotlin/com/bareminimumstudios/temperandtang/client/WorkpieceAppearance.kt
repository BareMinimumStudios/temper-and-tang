package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.decodeStack

import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.smithing.ThermalState
import com.bareminimumstudios.temperandtang.smithing.GearSupport
import net.minecraft.client.Minecraft
import net.minecraft.world.item.ItemStack

object WorkpieceAppearance {
    fun shown(stack:ItemStack):ItemStack {
        if(!ThermalState.blank(stack))return stack
        val level=Minecraft.getInstance().level?:return stack
        val gear=decodeStack(level.registryAccess(),ThermalState.data(stack).compoundOrEmpty("weapon"))
        return if(!gear.isEmpty && !ThermalState.blank(gear) && GearSupport.supported(gear))gear else stack
    }
}

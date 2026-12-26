package com.bareminimumstudios.temperandtang.smithing

import net.minecraft.core.component.DataComponents
import com.bareminimumstudios.temperandtang.platform.workshopMessage

import com.bareminimumstudios.temperandtang.platform.longOrZero

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.api.TemperAndTangApi
import net.minecraft.network.chat.Component
import net.minecraft.server.MinecraftServer
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.item.ItemStack
import java.util.WeakHashMap
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.platform.refreshWornJewelry
import com.bareminimumstudios.temperandtang.station.WorkshopRecovery

/** Owned heat is processed once per player, including the cursor, rather than once per hot stack. */
object HotMetalHandling {
    private class Exposure { var burn=Long.MIN_VALUE; var wear=Long.MIN_VALUE }
    private val exposures=WeakHashMap<Player,Exposure>()
    fun isTongs(stack:ItemStack)=!stack.isEmpty && stack.`is`(TemperAndTangApi.TONGS)
    fun equipped(player: Player) = isTongs(player.offhandItem)

    fun canLift(player: Player, stack: ItemStack): Boolean =
        stack.isEmpty || !stack.has(DataComponents.CUSTOM_DATA) || equipped(player) || !TemperAndTang.config.thermalEnabled.get() ||
            !ThermalState.hot(stack, player.level())

    fun requireTongs(player: Player): Boolean {
        if (equipped(player)) return true
        if (!player.level().isClientSide) player.workshopMessage(Component.translatable("temperandtang.short.equip_tongs"), true)
        return false
    }

    fun allowPickup(player: Player, stack: ItemStack) = canLift(player, stack) || requireTongs(player)

    fun tick(server:MinecraftServer) {
        server.playerList.players.forEach { player ->
            WorkshopRecovery.recoverCursor(player)
            if (player.level().gameTime % 10L == 0L) process(player)
            refreshWornJewelry(player, player.tickCount == 1 || player.tickCount % 100 == 0)
        }
    }
    fun process(player:Player) {
        val level=player.level()
        if(level.isClientSide) return
        val now=level.gameTime
        var exposed=false
        fun normalize(stack:ItemStack):ItemStack {
            if(stack.isEmpty) return stack
            if (!stack.has(DataComponents.CUSTOM_DATA)) return Lapidary.refreshLegacy(stack)
            val thermal = ThermalState.data(stack)
            if (thermal.longOrZero("hot_until") > now) exposed = true
            return Lapidary.refreshLegacy(ThermalState.normalize(stack, level, thermal))
        }
        for(i in 0 until player.inventory.containerSize) {
            val before=player.inventory.getItem(i)
            val after=normalize(before)
            if(after!==before) player.inventory.setItem(i,after)
        }
        fun checkCursor(menu: AbstractContainerMenu) {
            val before = menu.carried
            val after = normalize(before)
            if (after !== before) menu.setCarried(after)
        }
        checkCursor(player.inventoryMenu)
        if (player.containerMenu !== player.inventoryMenu) checkCursor(player.containerMenu)
        if(!exposed || player.isCreative || player.isSpectator || !player.isAlive ||
            !TemperAndTang.config.thermalEnabled.get() || !TemperAndTang.config.hotMetalHandling.get()) return
        val exposure=exposures.getOrPut(player) { Exposure() }
        if (equipped(player)) {
            if(HeatHandlingRules.due(now,exposure.wear,TemperAndTang.config.tongsWearTicks.get())) {
                exposure.wear=now
                player.offhandItem.hurtAndBreak(1,player,EquipmentSlot.OFFHAND)
            }
        } else if(!player.hasEffect(MobEffects.FIRE_RESISTANCE) && HeatHandlingRules.due(now,exposure.burn,TemperAndTang.config.burnIntervalTicks.get())) {
            exposure.burn=now
            val damage=TemperAndTang.config.hotMetalDamage.get().toFloat()
            if(damage>0f) player.hurt(player.damageSources().hotFloor(),damage)
            player.workshopMessage(Component.translatable("temperandtang.thermal.burn_warning"),true)
        }
    }
    fun clear() { exposures.clear() }
}

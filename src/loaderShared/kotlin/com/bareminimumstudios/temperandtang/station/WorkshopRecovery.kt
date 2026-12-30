package com.bareminimumstudios.temperandtang.station

import com.bareminimumstudios.temperandtang.content.WorkshopSupply
import com.bareminimumstudios.temperandtang.platform.keepsInventory
import com.bareminimumstudios.temperandtang.platform.workshopServer

import com.bareminimumstudios.temperandtang.mixin.PlayerListSaveAccess
import com.pockyl.diegesis.api.station.StationContext
import com.pockyl.diegesis.impl.server.StationManager
import java.lang.ref.WeakReference
import java.util.WeakHashMap
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

/** Close and block destruction can arrive in either order. Bind to the original
 * block entity so a delayed close cannot clear a replacement's handler. */
internal class BreakSettlement {
    private var supply: WorkshopSupply? = null
    private var action: (() -> Unit)? = null

    fun watch(s: StationContext, group: String, settle: () -> Unit) {
        clear()
        if (s.isClientSide || !s.state().isBound(group)) return
        val block = s.level().getBlockEntity(s.pos()) as? WorkshopSupply ?: return
        supply = block
        action = settle
        block.beforeDrop = settle
    }

    fun clear() {
        supply?.let { if (it.beforeDrop === action) it.beforeDrop = null }
        supply = null
        action = null
    }
}

internal fun StationContext.operatedBy(player: Player): Boolean =
    !isClientSide && player.isAlive && !player.isRemoved && !player.isSpectator &&
        player.level() === level() && users().any { it === player }

/** Return owned session items before library fallback, after station-specific cancellation settles its costs. */
object WorkshopRecovery {
    private val active = WeakHashMap<ServerPlayer, WeakReference<WorkshopSupply>?>()
    private val pending = WeakHashMap<ServerPlayer, ItemStack>()

    // The vanilla inventory save omits the cursor. Persist only the workshop
    // cursor, leaving the live menu and all block-bound slots untouched.
    fun savedCursor(player: ServerPlayer): ItemStack = pending[player]
        ?: if (player in active) player.inventoryMenu.carried else ItemStack.EMPTY

    fun loadCursor(player: ServerPlayer, item: ItemStack) {
        if (!item.isEmpty) pending[player] = item
    }

    fun recoverCursor(player: ServerPlayer) {
        val item = pending.remove(player) ?: return
        player.inventory.add(item)
        if (!item.isEmpty) {
            val overflow = ItemEntity(player.level(), player.x, player.y, player.z, item)
            overflow.setTarget(player.uuid)
            overflow.setUnlimitedLifetime()
            overflow.setDefaultPickUpDelay()
            player.level().addFreshEntity(overflow)
        }
    }

    fun opened(station:StationContext,player:Player) {
        if (!station.isClientSide && player is ServerPlayer) {
            recoverCursor(player)
            // Observers must resolve handedness and tongs from the smith, never their own player.
            val state = station.state()
            state.setData(state.data().copy().apply { putInt("operator", player.id) })
            active[player] = (station.level().getBlockEntity(station.pos()) as? WorkshopSupply)?.let { WeakReference(it) }
        }
    }
    internal fun inUse(supply: WorkshopSupply) = active.values.any { it?.get() === supply }

    // A replacement of the same block type can pass the next tick's position check.
    // Close only sessions bound to the removed storage, before its items are dropped.
    fun beforeRemoval(supply: WorkshopSupply) {
        supply.heating.cancelQueuedStart()
        val operators = active.entries.filter { it.value?.get() === supply }.map { it.key }
        for (player in operators) {
            val server = player.workshopServer() ?: continue
            StationManager.get(server).close(player, true)
        }
    }

    fun beforeDeath(player: ServerPlayer) {
        recoverCursor(player)
        if (player !in active || !player.keepsInventory()) return
        val server = player.workshopServer() ?: return
        StationManager.get(server).close(player, true)
    }
    fun beforeTravel(player: ServerPlayer) {
        if (!player.isAlive || active.keys.none { it === player }) return
        val server = player.workshopServer() ?: return
        StationManager.get(server).close(player, true)
    }
    fun stopping(server:MinecraftServer) {
        for(player in active.keys.filter {it.workshopServer()===server}.toList())
            StationManager.get(server).close(player,false)
    }
    fun clear(server:MinecraftServer) {
        active.keys.removeIf { it.workshopServer() === server }
        pending.keys.removeIf { it.workshopServer() === server }
    }
    fun closed(station:StationContext,player:Player) {
        val owner = player
        if (owner is ServerPlayer) active.remove(owner)
        if (station.isClientSide) return
        if (owner.isDeadOrDying && (owner !is ServerPlayer || !owner.keepsInventory())) return
        val items=mutableListOf<ItemStack>()
        val cursor=owner.inventoryMenu.carried
        if(!cursor.isEmpty){items.add(cursor.copy());owner.inventoryMenu.carried=ItemStack.EMPTY}
        for ((key, group) in station.type().schema().slotGroups()) {
            if (station.state().isBound(key)) continue
            for(i in 0 until group.size()) {
                val ref=group.ref(i);val stack=station.state().getItem(ref)
                if(!stack.isEmpty){items.add(stack.copy());station.state().setItem(ref,ItemStack.EMPTY)}
            }
        }
        if(items.isEmpty())return
        for(stack in items) {
            owner.inventory.add(stack)
            if(!stack.isEmpty) {
                val pos=station.pos()
                val overflow=ItemEntity(station.level(),pos.x+.5,pos.y+1.0,pos.z+.5,stack.copy())
                overflow.setTarget(owner.uuid);overflow.setUnlimitedLifetime();overflow.setDefaultPickUpDelay()
                station.level().addFreshEntity(overflow)
            }
        }
        // Logout callbacks may follow vanilla's normal save; persist the returned inventory explicitly.
        if(owner is ServerPlayer && owner.hasDisconnected())(owner.workshopServer()?.playerList as? PlayerListSaveAccess)?.temperSaveWorkshopOwner(owner)
    }
}

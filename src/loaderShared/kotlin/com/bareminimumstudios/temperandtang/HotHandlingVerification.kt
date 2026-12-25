package com.bareminimumstudios.temperandtang

import net.minecraft.world.entity.item.ItemEntity
import com.bareminimumstudios.temperandtang.platform.WorkshopFixturePlayer
import com.bareminimumstudios.temperandtang.platform.repairableWith

import com.bareminimumstudios.temperandtang.platform.decodeStack
import com.bareminimumstudios.temperandtang.platform.encodeStack

import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty

import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.station.FinishingStation
import com.bareminimumstudios.temperandtang.station.ThermalStations
import com.bareminimumstudios.temperandtang.smithing.*
import com.mojang.authlib.GameProfile
import net.minecraft.commands.CommandSourceStack
import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.inventory.ChestMenu
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.CustomData
import java.util.UUID

/** Inventories are isolated from connected players and never added to the world. */
object HotHandlingVerification {
    fun verify(source:CommandSourceStack) {
        if(!TemperAndTang.config.hotMetalHandling.get() || !TemperAndTang.config.thermalEnabled.get()) return
        val level=source.level
        fun player(creative:Boolean=false)=object:WorkshopFixturePlayer(level,BlockPos.ZERO,GameProfile(UUID.randomUUID(),"HandlingFixture")) {
            override fun isSpectator()=false
            override fun isCreative()=creative
        }.also { it.health=it.maxHealth }
        fun tongs()=ItemStack(TemperContent.item("smithing_tongs"))
        fun hot(count:Int=8)=ThermalState.heated(ItemStack(Items.IRON_INGOT,count),level)
        fun expired(stack:ItemStack):ItemStack=stack.copy().also {
            val all=it.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag()
            all.compoundOrEmpty("temperandtang").compoundOrEmpty("thermal").putLong("hot_until",(level.gameTime-1).coerceAtLeast(1))
            it.set(DataComponents.CUSTOM_DATA,CustomData.of(all))
        }
        check(HotMetalHandling.isTongs(tongs())) { "Own tongs tag is not bound" }
        val main = player()
        main.setItemSlot(EquipmentSlot.MAINHAND, tongs())
        check(!HotMetalHandling.equipped(main) && !HotMetalHandling.canLift(main,hot()))
        check(HotMetalHandling.canLift(main, ItemStack(Items.IRON_INGOT)))
        val dropped = ItemEntity(level, 0.0, 0.0, 0.0, hot(1))
        dropped.setNoPickUpDelay()
        dropped.playerTouch(main)
        check(!dropped.isRemoved && dropped.item.count == 1) { "Dropped metal bypassed the offhand requirement" }
        main.setItemSlot(EquipmentSlot.OFFHAND,tongs())
        dropped.playerTouch(main)
        check(dropped.isRemoved) { "Offhand tongs could not lift dropped metal" }
        run {
            val hand = EquipmentSlot.OFFHAND
            val p=player();p.inventory.setItem(1,hot());p.inventory.setItem(2,hot())
            p.setItemSlot(hand,tongs());val health=p.health
            HotMetalHandling.process(p)
            check(p.health==health && p.getItemBySlot(hand).damageValue==1) { "Tongs failed or wear multiplied by stacks" }
            repeat(5) { HotMetalHandling.process(p) }
            check(p.health==health && p.getItemBySlot(hand).damageValue==1) { "Repeated processing charged more wear" }
        }
        val cursor=player();cursor.setItemSlot(EquipmentSlot.OFFHAND,tongs());cursor.inventoryMenu.setCarried(hot())
        HotMetalHandling.process(cursor)
        check(cursor.health==cursor.maxHealth && cursor.offhandItem.damageValue==1 && cursor.inventoryMenu.carried.count==8) { "Cursor bypass or item loss" }
        val visitor = player()
        val chest = ChestMenu.threeRows(1, visitor.inventory)
        visitor.containerMenu = chest
        chest.setCarried(hot())
        HotMetalHandling.process(visitor)
        check(visitor.health == visitor.maxHealth - TemperAndTang.config.hotMetalDamage.get().toFloat())
        visitor.setItemSlot(EquipmentSlot.OFFHAND, tongs())
        HotMetalHandling.process(visitor)
        check(visitor.offhandItem.damageValue == 1 && visitor.inventoryMenu.carried.isEmpty)
        chest.setCarried(expired(chest.carried))
        HotMetalHandling.process(visitor)
        check(chest.carried.count == 8 && ItemStack.isSameItemSameComponents(chest.carried, ItemStack(Items.IRON_INGOT)))
        val bare=player();bare.inventory.setItem(1,hot());val before=bare.health
        HotMetalHandling.process(bare)
        check(bare.health==before-TemperAndTang.config.hotMetalDamage.get().toFloat()) { "Bare-hand contact did not burn once" }
        val after=bare.health;repeat(5) { HotMetalHandling.process(bare) }
        check(bare.health==after && !bare.isOnFire) { "Duplicate burns or persistent fire" }
        val immune=player();immune.addEffect(MobEffectInstance(MobEffects.FIRE_RESISTANCE,200));immune.inventory.setItem(1,hot())
        HotMetalHandling.process(immune);check(immune.health==immune.maxHealth)
        val creative=player(true);creative.inventory.setItem(1,hot());creative.setItemSlot(EquipmentSlot.OFFHAND,tongs())
        HotMetalHandling.process(creative);check(creative.health==creative.maxHealth && creative.offhandItem.damageValue==0)
        val cold=player();val named=ThermalState.heated(ItemStack(Items.IRON_SWORD).also {
            it.damageValue=7;it.set(DataComponents.CUSTOM_NAME,Component.literal("Cooling preservation"))
            it.set(DataComponents.CUSTOM_DATA,CustomData.of(CompoundTag().also {tag->tag.putString("foreign_mod","keep")}))
        },level)
        val anvil = CraftVerification.Fixture(source, "finishing_anvil")
        try {
            val slot = FinishingStation.WEAPON
            anvil.put(slot, named)
            anvil.player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY)
            check(!anvil.logic.mayTake(anvil.context, anvil.player, slot))
            anvil.player.setItemSlot(EquipmentSlot.OFFHAND, tongs())
            check(anvil.logic.mayTake(anvil.context, anvil.player, slot))
            anvil.player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY)
            anvil.put(slot, expired(named))
            anvil.tick()
            check(ItemStack.matches(anvil.state.getItem(slot), ThermalState.airCooled(named, level)))
            check(anvil.logic.mayTake(anvil.context, anvil.player, slot))
            anvil.put(slot, ItemStack.EMPTY)
        } finally {
            anvil.close()
        }
        cold.inventory.setItem(1,expired(named));cold.inventoryMenu.setCarried(expired(hot()))
        HotMetalHandling.process(cold)
        val result=cold.inventory.getItem(1)
        check(!ThermalState.hot(result,level) && !ThermalState.pending(result) && result.damageValue==7 && result.hoverName.string=="Cooling preservation")
        check(result.get(DataComponents.CUSTOM_DATA)?.copyTag()?.stringOrEmpty("foreign_mod")=="keep")
        check(cold.inventoryMenu.carried.count==8 && !ThermalState.hot(cold.inventoryMenu.carried,level) && cold.health==cold.maxHealth)
        check(ItemStack.isSameItemSameComponents(cold.inventoryMenu.carried, ItemStack(Items.IRON_INGOT))) {
            "Cooled iron cannot stack with furnace iron"
        }
        val legacy = ItemStack(Items.IRON_NUGGET).also { stack ->
            val thermal = CompoundTag().also { it.putString("stage", "cold") }
            val root = CompoundTag().also { it.put("thermal", thermal) }
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().also { it.put("temperandtang", root) }))
        }
        cold.inventory.setItem(2, legacy)
        HotMetalHandling.process(cold)
        check(ItemStack.isSameItemSameComponents(cold.inventory.getItem(2), ItemStack(Items.IRON_NUGGET))) {
            "Previously cooled nuggets still carry thermal metadata"
        }
        val blank=player();blank.inventory.setItem(1,expired(ThermalState.unquenched(ItemStack(Items.IRON_SWORD),level)))
        HotMetalHandling.process(blank)
        check(ThermalState.blank(blank.inventory.getItem(1)) && !ThermalState.hot(blank.inventory.getItem(1),level)) { "Air cooling bypassed standalone quenching" }
        val shaping = CraftVerification.Fixture(source, "shaping_anvil")
        try {
            val slot = ThermalStations.WORKPIECE
            val piece = ThermalState.unquenched(ItemStack(Items.IRON_PICKAXE), level)
            shaping.put(slot, expired(piece))
            shaping.tick()
            val cooled = shaping.state.getOutput("result")
            check(ThermalState.blank(cooled) && !ThermalState.data(cooled).contains("hot_until"))
            check(ThermalState.quenched(cooled, level).item == Items.IRON_PICKAXE)
            check(ItemStack.matches(shaping.take(), cooled) && shaping.take().isEmpty)
        } finally {
            shaping.close()
        }
        val breaking=player();breaking.inventory.setItem(1,hot());breaking.setItemSlot(EquipmentSlot.OFFHAND,tongs().also {it.damageValue=it.maxDamage-1})
        HotMetalHandling.process(breaking);check(breaking.offhandItem.isEmpty && breaking.health==breaking.maxHealth)
        val repaired=tongs();check(repaired.repairableWith(ItemStack(Items.IRON_INGOT)))
        val saved=decodeStack(level.registryAccess(),tongs().also {it.damageValue=17}.encodeStack(level.registryAccess()) as CompoundTag)
        check(saved.damageValue==17 && HotMetalHandling.isTongs(saved))
        TemperAndTang.logger.info("TEMPER_HANDLING_VERIFY_PASSED: offhand pickup gate, stack/cursor protection, bounded wear/burns, immunity, cooling, blank preservation, repair and persistence")
    }
}

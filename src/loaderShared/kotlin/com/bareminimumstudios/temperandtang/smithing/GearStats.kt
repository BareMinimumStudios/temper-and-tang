package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.platform.workshopModifiers
import com.bareminimumstudios.temperandtang.platform.buildLike
import com.bareminimumstudios.temperandtang.platform.keepEntry

import com.bareminimumstudios.temperandtang.platform.armorSlot
import com.bareminimumstudios.temperandtang.platform.isMiningTool

import com.bareminimumstudios.temperandtang.platform.intOrZero

import com.bareminimumstudios.temperandtang.TemperAndTang
import java.util.Locale
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.EquipmentSlotGroup
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ShieldItem
import net.minecraft.world.item.component.ItemAttributeModifiers

/** Rebuild owned bonuses from a raw durability baseline and untouched foreign attribute entries. */
object GearStats {
    fun rebuild(input:ItemStack):ItemStack {
        val result=input.copy();val root=Craftsmanship.root(result);val grade=Craftsmanship.grade(result)
        val finishes = FinishProfile.read(root)
        val base=(if(root.contains("origin_durability"))root.intOrZero("origin_durability") else if(root.contains("base_durability"))root.intOrZero("base_durability") else input.getOrDefault(DataComponents.MAX_DAMAGE,input.maxDamage)).coerceAtLeast(1)
        val scale=TemperAndTang.config.qualityPower.get()
        val material=CraftMaterials.recorded(input);val materialPower=CraftMaterials.power(input)
        val trait=CraftTraits.recorded(input);val traitPower=CraftTraits.power(input)
        val craftMax=(base*(1+(grade?.durability?:0.0)*scale+material.durability*materialPower+trait.durability*traitPower)).toLong().coerceIn(1,Int.MAX_VALUE.toLong()).toInt()
        val effect = FinishProfile.effect(finishes)
        val finishedMax = FinishRules.maximumDurability(craftMax, effect)
        val cut = DiamondCut.recorded(root)
        val maximum = cut?.durability(finishedMax) ?: finishedMax
        val performance = cut?.performance ?: 0.0
        val miningTool = input.isMiningTool()
        if(input.damageValue>=maximum)return ItemStack.EMPTY
        result.set(DataComponents.MAX_DAMAGE,maximum)
        val old=input.workshopModifiers()
        val original=old.modifiers().filterNot {it.modifier().id().namespace==TemperAndTang.MOD_ID && (it.modifier().id().path.startsWith("craft_") || it.modifier().id().path.startsWith("finish_"))}
        val builder=ItemAttributeModifiers.builder();original.forEach {builder.keepEntry(it)}
        if(grade!=null || material!=ForgeMaterial.NEUTRAL || trait!=ForgeTrait.NONE || performance != 0.0) {
            val grouped=original.filter {it.modifier().operation()==AttributeModifier.Operation.ADD_VALUE}.groupBy {it.attribute() to it.slot()}
            for((key,entries) in grouped) {
                val (attribute,slot)=key
                val boost=when(attribute) {Attributes.ATTACK_DAMAGE->(grade?.damage?:0.0);Attributes.ARMOR->(grade?.armor?:0.0);Attributes.ARMOR_TOUGHNESS->(grade?.toughness?:0.0);else->0.0}*scale + when(attribute) {Attributes.ATTACK_DAMAGE->material.damage;Attributes.ARMOR->material.armor;else->0.0}*materialPower + when(attribute) {Attributes.ATTACK_DAMAGE->trait.damage;Attributes.ARMOR->trait.armor;else->0.0}*traitPower
                // Scale only this piece's contribution. Armor must never multiply other worn pieces.
                val cutBoost = when (attribute) {
                    Attributes.ARMOR -> performance
                    Attributes.ATTACK_DAMAGE -> if (!miningTool && !GearSupport.ranged(input)) performance else 0.0
                    else -> 0.0
                }
                val amount = entries.sumOf { it.modifier().amount() } * (boost + (1 + boost) * cutBoost)
                if(amount!=0.0 && amount.isFinite())builder.add(attribute,AttributeModifier(TemperAndTang.id("craft_"+when(attribute) {Attributes.ATTACK_DAMAGE->"damage";Attributes.ARMOR->"armor";else->"toughness"}+"_"+slot.name.lowercase(Locale.ROOT)),amount,AttributeModifier.Operation.ADD_VALUE),slot)
            }
        }
        val handling=(grade?.speed?:0.0)*scale+material.speed*materialPower+trait.speed*traitPower
        if(GearSupport.weapon(input) && !GearSupport.ranged(input) && handling!=0.0)builder.add(Attributes.ATTACK_SPEED,AttributeModifier(TemperAndTang.id("craft_handling_speed"),handling,AttributeModifier.Operation.ADD_MULTIPLIED_BASE),EquipmentSlotGroup.MAINHAND)
        val miningBase = (grade?.mining ?: 0.0) * scale + material.speed * materialPower + trait.mining * traitPower
        val mining = miningBase + (1 + miningBase) * performance
        if(miningTool && mining!=0.0)builder.add(Attributes.BLOCK_BREAK_SPEED,AttributeModifier(TemperAndTang.id("craft_mining_speed"),mining,AttributeModifier.Operation.ADD_MULTIPLIED_BASE),EquipmentSlotGroup.MAINHAND)
        val movement=material.movement*materialPower+trait.movement*traitPower
        if(movement!=0.0 && (input.armorSlot()!=null || input.item is ShieldItem)) {
            val slot=if(input.item is ShieldItem)EquipmentSlotGroup.HAND else when(input.armorSlot()) {EquipmentSlot.HEAD->EquipmentSlotGroup.HEAD;EquipmentSlot.CHEST->EquipmentSlotGroup.CHEST;EquipmentSlot.LEGS->EquipmentSlotGroup.LEGS;else->EquipmentSlotGroup.FEET}
            builder.add(Attributes.MOVEMENT_SPEED,AttributeModifier(TemperAndTang.id("craft_movement_"+slot.name.lowercase(Locale.ROOT)),movement,AttributeModifier.Operation.ADD_MULTIPLIED_BASE),slot)
        }
        if(GearSupport.weapon(input) && !GearSupport.ranged(input)) {
            if(effect.damage!=0.0)builder.add(Attributes.ATTACK_DAMAGE,AttributeModifier(TemperAndTang.id("finish_damage"),effect.damage,AttributeModifier.Operation.ADD_MULTIPLIED_BASE),EquipmentSlotGroup.MAINHAND)
            if(effect.speed!=0.0)builder.add(Attributes.ATTACK_SPEED,AttributeModifier(TemperAndTang.id("finish_speed"),effect.speed,AttributeModifier.Operation.ADD_MULTIPLIED_BASE),EquipmentSlotGroup.MAINHAND)
        } else if (input.armorSlot() != null && finishes.any { it.finish == Finish.LIGHTENED }) {
            val strength = finishes.first { it.finish == Finish.LIGHTENED }.strength
            val slot=when(input.armorSlot()) {EquipmentSlot.HEAD->EquipmentSlotGroup.HEAD;EquipmentSlot.CHEST->EquipmentSlotGroup.CHEST;EquipmentSlot.LEGS->EquipmentSlotGroup.LEGS;else->EquipmentSlotGroup.FEET}
            builder.add(Attributes.MOVEMENT_SPEED,AttributeModifier(TemperAndTang.id("finish_movement_"+slot.name.lowercase(Locale.ROOT)),TemperAndTang.config.lightenedArmorSpeed.get()*strength,AttributeModifier.Operation.ADD_MULTIPLIED_BASE),slot)
        }
        for (entry in finishes) {
            val rank = entry.rank * entry.strength
            val id = TemperAndTang.id("finish_" + entry.finish.key)
            when (entry.finish) {
                Finish.BEVELED_EDGE -> builder.add(Attributes.SWEEPING_DAMAGE_RATIO,
                    AttributeModifier(id, entry.rank / (entry.rank + 1.0), AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                Finish.DIVING_APPARATUS -> builder.add(Attributes.OXYGEN_BONUS,
                    AttributeModifier(id, entry.rank.toDouble(), AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HEAD)
                Finish.DIVERS_VISOR -> builder.add(Attributes.SUBMERGED_MINING_SPEED,
                    AttributeModifier(id, 4.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), EquipmentSlotGroup.HEAD)
                Finish.HYDRODYNAMIC_FINS -> builder.add(Attributes.WATER_MOVEMENT_EFFICIENCY,
                    AttributeModifier(id, entry.rank / 3.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET)
                Finish.SILENT_STITCHING -> builder.add(Attributes.SNEAKING_SPEED,
                    AttributeModifier(id, .15 * entry.rank, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.LEGS)
                Finish.OPTIMIZED -> if (miningTool) builder.add(Attributes.MINING_EFFICIENCY,
                    AttributeModifier(id, (entry.rank * entry.rank + 1) * entry.strength, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                Finish.WEIGHTED -> if (!GearSupport.ranged(input)) builder.add(Attributes.ATTACK_KNOCKBACK,
                    AttributeModifier(id, .35 * rank, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                Finish.CUSHIONED -> if (input.armorSlot() == EquipmentSlot.FEET) builder.add(Attributes.SAFE_FALL_DISTANCE,
                    AttributeModifier(id, rank, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET)
                Finish.PLATED -> {
                    val slot = when (input.armorSlot()) {
                        EquipmentSlot.HEAD -> EquipmentSlotGroup.HEAD
                        EquipmentSlot.CHEST -> EquipmentSlotGroup.CHEST
                        EquipmentSlot.LEGS -> EquipmentSlotGroup.LEGS
                        EquipmentSlot.FEET -> EquipmentSlotGroup.FEET
                        else -> continue
                    }
                    val armorId = TemperAndTang.id("finish_plate_" + slot.name.lowercase(Locale.ROOT))
                    builder.add(Attributes.ARMOR, AttributeModifier(armorId, .25 * rank, AttributeModifier.Operation.ADD_VALUE), slot)
                }
                else -> Unit
            }
        }
        result.set(DataComponents.ATTRIBUTE_MODIFIERS,builder.buildLike(old))
        return result
    }
}

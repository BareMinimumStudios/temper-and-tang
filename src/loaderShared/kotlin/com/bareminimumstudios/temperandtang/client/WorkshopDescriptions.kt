package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.isMiningTool

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.smithing.*
import java.util.Locale
import kotlin.math.abs
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ShieldItem

object WorkshopDescriptions {
    fun score(accuracy: Double) = String.format(Locale.ROOT, "%.1f", kotlin.math.floor(accuracy * 1000) / 10).removeSuffix(".0")
    internal fun effects(values:List<Pair<String,Double>>):MutableComponent {
        val text=Component.empty()
        for((key,value) in values.filter {abs(it.second)>.000001}) {
            if(text.siblings.isNotEmpty())text.append(Component.literal(", "))
            text.append(Component.translatable("temperandtang.guide.stat",WorkshopText.style(Component.literal(String.format(Locale.ROOT,"%+.1f",value*100).removeSuffix(".0")+"%"),if(value>0)WorkshopText.BENEFIT else WorkshopText.COST),WorkshopText.style(Component.translatable("temperandtang.guide.stat_"+key),WorkshopText.MUTED)))
        }
        if(text.siblings.isEmpty())text.append(Component.translatable("temperandtang.guide.neutral"))
        return text
    }
    fun ranged(stack:ItemStack):Component = effects(listOf("projectile" to RangedCraftsmanship.damageMultiplier(stack)-1.0,"loading" to RangedCraftsmanship.loadingMultiplier(stack)-1.0))
    fun material(stack: ItemStack, preview: Boolean = false, inputs: List<ItemStack> = emptyList()): Component {
        val metal = if (preview) CraftMaterials.choose(stack, inputs) else CraftMaterials.recorded(stack)
        val name = Component.translatable("temperandtang.material.name." + metal.key).tint(WorkshopText.QUANTITY)
        return Component.translatable("temperandtang.guide.material", name, materialEffects(stack, metal, preview))
    }
    fun materialEffects(stack: ItemStack, material: ForgeMaterial, preview: Boolean = false): Component {
        val power=if(preview)TemperAndTang.config.materialPower.get() else CraftMaterials.power(stack)
        val values=mutableListOf("durability" to material.durability*power)
        if(GearSupport.armor(stack))values+=listOf("armor" to material.armor*power,"movement" to material.movement*power)
        else if(GearSupport.weapon(stack))values+=listOf("damage" to material.damage*power,"speed" to material.speed*power)
        if(stack.isMiningTool())values+="mining" to material.speed*power
        if(stack.item is ShieldItem)values+="movement" to material.movement*power
        return effects(if(GearSupport.ranged(stack))values.map {if(it.first=="speed")"loading" to it.second else if(it.first=="damage")"projectile" to it.second else it} else values)
    }
    fun traitEffects(stack: ItemStack, trait: ForgeTrait): Component {
        val power=CraftTraits.power(stack)
        val values=mutableListOf("durability" to trait.durability*power)
        when(CraftTraits.family(stack)) {
            ForgeFamily.ARMOR->values+=listOf("armor" to trait.armor*power,"movement" to trait.movement*power)
            ForgeFamily.SHIELD->values+="movement" to trait.movement*power
            else->{if(GearSupport.weapon(stack))values+=listOf("damage" to trait.damage*power,"speed" to trait.speed*power);if(stack.isMiningTool())values+="mining" to trait.mining*power}
        }
        return effects(if(GearSupport.ranged(stack))values.map {if(it.first=="speed")"loading" to it.second else if(it.first=="damage")"projectile" to it.second else it} else values)
    }
    fun finish(stack:ItemStack,finish:Finish,rework:Boolean=false):Component {
        val step = WeaponFinishes.step(stack, finish, rework) ?: return Component.translatable("temperandtang.short.finish_maxed")
        if (!finish.basic) return Component.translatable("temperandtang.finish_benefit." + finish.key)
        val effect = FinishProfile.effect(listOf(AppliedFinish(finish, 1.0, step.rank)))
        val values=mutableListOf("durability" to effect.durability)
        if(GearSupport.armor(stack)) {if(finish==Finish.LIGHTENED)values+="movement" to TemperAndTang.config.lightenedArmorSpeed.get()}
        else values+=listOf("damage" to effect.damage,"speed" to effect.speed)
        return Component.translatable("temperandtang.guide.finish_effect",effects(if(GearSupport.ranged(stack))values.map {if(it.first=="speed")"loading" to it.second else if(it.first=="damage")"projectile" to it.second else it} else values))
    }
}

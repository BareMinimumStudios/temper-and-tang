package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.platform.workshopServer

import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty

import com.bareminimumstudios.temperandtang.TemperAndTang
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Rarity
import net.minecraft.world.item.component.CustomData

object Craftsmanship {
    fun root(stack:ItemStack)=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().compoundOrEmpty("temperandtang")
    fun data(stack:ItemStack)=root(stack).compoundOrEmpty("craftsmanship")
    fun grade(stack:ItemStack)=CraftGrade.parse(data(stack).stringOrEmpty("grade"))
    fun apply(input:ItemStack,roll:CraftRoll,maker:String,recipe:String):ItemStack {
        if(!GearSupport.supported(input))return ItemStack.EMPTY
        val result=input.copy()
        val all=result.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();val root=all.compoundOrEmpty("temperandtang")
        if(!root.contains("origin_durability"))root.putInt("origin_durability",if(root.contains("base_durability")) root.intOrZero("base_durability") else input.getOrDefault(DataComponents.MAX_DAMAGE,input.maxDamage))
        val previous = root.compoundOrEmpty("craftsmanship")
        val original = previous.stringOrEmpty("maker").take(64)
        root.put("craftsmanship",CompoundTag().also {
            it.putInt("version",1);it.putString("grade",roll.grade.name);it.putInt("accuracy",(roll.accuracy*1000).toInt())
            it.putDouble("effective",roll.effective);it.putDouble("luck",roll.luck);it.putInt("mastery",roll.mastery)
            it.putString("maker", original.ifEmpty { maker.take(64) })
            if (original.isNotEmpty()) {
                it.putInt("original_mastery", previous.intOrZero(if (previous.contains("original_mastery")) "original_mastery" else "mastery"))
                it.putString("reforged_by", maker.take(64))
            }
            it.putString("pattern", recipe)
        })
        all.put("temperandtang",root);result.set(DataComponents.CUSTOM_DATA,CustomData.of(all))
        if(!root.contains("origin_rarity"))root.putString("origin_rarity",input.getOrDefault(DataComponents.RARITY,Rarity.COMMON).name)
        all.put("temperandtang",root);result.set(DataComponents.CUSTOM_DATA,CustomData.of(all))
        val origin=runCatching {Rarity.valueOf(root.stringOrEmpty("origin_rarity"))}.getOrDefault(Rarity.COMMON)
        val rarity=when(roll.grade) {CraftGrade.FINE->Rarity.UNCOMMON;CraftGrade.SUPERIOR->Rarity.RARE;CraftGrade.MASTERWORK->Rarity.EPIC;else->Rarity.COMMON}
        result.set(DataComponents.RARITY,if(rarity.ordinal>origin.ordinal)rarity else origin)
        return GearStats.rebuild(result)
    }
    fun forge(input:ItemStack,accuracy:Double,player:Player,recipe:String,inputs:List<ItemStack> = emptyList()):ItemStack {
        val progress = player.workshopServer()?.let { SmithingProgress.get(it) }
        val general = progress?.level(player.uuid) ?: 0
        val specialty = progress?.specialties?.level(player.uuid, Specialty.forGear(input)) ?: 0
        val level = (general + specialty / 5).coerceAtMost(20)
        val roll=CraftRules.roll(accuracy,level,ForgeRandom.nextDouble(),TemperAndTang.config.qualityLuck.get(),TemperAndTang.config.qualityMastery.get())
        val material=CraftMaterials.choose(input,inputs)
        val trait=if(TemperAndTang.config.traitPower.get()>0)ForgeTraitRules.roll(accuracy,material,CraftTraits.family(input),ForgeRandom.nextDouble())else ForgeTrait.NONE
        return apply(CraftTraits.stamp(CraftMaterials.stamp(input,material),trait),roll,player.scoreboardName,recipe)
    }
    fun canReforge(stack:ItemStack):Boolean {
        if(!GearSupport.supported(stack))return false
        return !apply(CraftTraits.stamp(CraftMaterials.stamp(stack,CraftMaterials.choose(stack,emptyList())),ForgeTrait.HONED),CraftRules.roll(0.0,0,0.0),"", "").isEmpty
    }
}

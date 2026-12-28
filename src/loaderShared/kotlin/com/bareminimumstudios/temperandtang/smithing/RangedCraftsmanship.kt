package com.bareminimumstudios.temperandtang.smithing


import com.bareminimumstudios.temperandtang.TemperAndTang
import net.minecraft.world.item.ItemStack

/** Crossbow quality uses projectile power and loading speed, never fictitious melee attributes. */
object RangedCraftsmanship {
    private fun boost(stack:ItemStack,damage:Boolean):Double {
        if(!GearSupport.ranged(stack) || !GearSupport.supported(stack))return 0.0
        val root=Craftsmanship.root(stack);val grade=Craftsmanship.grade(stack)
        val material=CraftMaterials.recorded(stack);val trait=CraftTraits.recorded(stack)
        val effect = FinishProfile.effect(FinishProfile.read(root))
        val boost = ((if(damage)grade?.damage?:0.0 else grade?.speed?:0.0)*TemperAndTang.config.qualityPower.get()+
            (if(damage)material.damage else material.speed)*CraftMaterials.power(stack)+
            (if(damage)trait.damage else trait.speed)*CraftTraits.power(stack)+
            (if (damage) effect.damage else effect.speed)).coerceIn(-.5,1.0)
        return if (damage) boost + (1 + boost) * (DiamondCut.recorded(root)?.performance ?: 0.0) else boost
    }
    fun loadingMultiplier(stack:ItemStack)=1.0+boost(stack,false)
    fun damageMultiplier(stack:ItemStack)=1.0+boost(stack,true)
    fun chargeReductionPercent(rank: Int) = 12 * rank
    fun chargingSeconds(seconds:Float,stack:ItemStack):Float {
        if(!seconds.isFinite() || seconds<=0f)return seconds
        val rank = WorkshopEnchantments.rank(stack, Finish.RATCHET_LOCK)
        return (seconds * (1.0 - chargeReductionPercent(rank) / 100.0) / loadingMultiplier(stack)).toFloat().coerceAtLeast(.05f)
    }
}

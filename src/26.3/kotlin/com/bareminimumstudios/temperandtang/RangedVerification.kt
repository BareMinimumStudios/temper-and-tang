package com.bareminimumstudios.temperandtang

import com.bareminimumstudios.temperandtang.platform.WorkshopFixturePlayer

import com.bareminimumstudios.temperandtang.platform.itemById

import com.bareminimumstudios.temperandtang.smithing.*
import com.mojang.authlib.GameProfile
import java.util.UUID
import kotlin.math.abs
import kotlin.math.floor
import net.minecraft.commands.CommandSourceStack
import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.world.entity.EntityTypes
import net.minecraft.world.level.storage.TagValueOutput
import net.minecraft.world.level.storage.TagValueInput
import net.minecraft.util.ProblemReporter
import com.bareminimumstudios.temperandtang.platform.doubleOrZero
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.arrow.Arrow
import net.minecraft.world.item.*
import net.minecraft.world.item.component.ItemAttributeModifiers
import net.minecraft.world.item.enchantment.Enchantments

/** Local unattached projectiles only; no connected player or world inventory is changed. */
object RangedVerification {
    fun run(source:CommandSourceStack) {
        val level=source.level
        val vanilla=ItemStack(Items.CROSSBOW)
        check(RangedCraftsmanship.damageMultiplier(vanilla)==1.0)
        check(RangedCraftsmanship.chargingSeconds(2f,vanilla)==2f)
        val id=ResourceLocation.fromNamespaceAndPath("magistuarmory","heavy_crossbow")
        if(!BuiltInRegistries.ITEM.containsKey(id) || !TemperAndTang.config.epicKnights.get())return
        val raw=ItemStack(itemById(id));check(GearSupport.supported(raw))
        check(!GearSupport.supported(ItemStack(itemById(ResourceLocation.fromNamespaceAndPath("magistuarmory","longbow")))))
        check(RangedCraftsmanship.damageMultiplier(raw)==1.0)
        val owner=object:WorkshopFixturePlayer(level,BlockPos(0,500,0),GameProfile(UUID.randomUUID(),"RangedFixture")) {
            override fun isSpectator()=false
            override fun isCreative()=false
        }
        val pull=raw.item.javaClass.getMethod("getPullTime",ItemStack::class.java,LivingEntity::class.java)
        val values=mutableListOf<Double>();val timings=mutableListOf<Int>()
        fun saveArrow(arrow: Arrow): CompoundTag {
            val output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess())
            arrow.saveWithoutId(output)
            return output.buildResult()
        }
        fun loadArrow(arrow: Arrow, tag: CompoundTag) =
            arrow.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag))
        for(grade in CraftGrade.entries) {
            val gear=Craftsmanship.apply(CraftMaterials.stamp(raw,ForgeMaterial.STEEL),CraftRoll(grade,.9,.85,.5,10),"RangedFixture","fixture")
            check(!gear.isEmpty && gear.item===raw.item)
            val mods=gear.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY).modifiers()
            check(mods.none {it.modifier().id().namespace==TemperAndTang.MOD_ID && it.attribute() in listOf(Attributes.ATTACK_DAMAGE,Attributes.ATTACK_SPEED)})
            val multiplier=RangedCraftsmanship.damageMultiplier(gear);values+=multiplier
            val duration=pull.invoke(raw.item,gear,owner) as Int;timings+=duration
            val original=pull.invoke(raw.item,raw,owner) as Int
            check(duration==floor(RangedCraftsmanship.chargingSeconds(original/20f,gear)*20).toInt())
            val enchanted=gear.copy();enchanted.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.QUICK_CHARGE),1)
            check((pull.invoke(raw.item,enchanted,owner) as Int)<duration)
            val arrow=Arrow(level,0.0,500.0,0.0,ItemStack(Items.ARROW),gear)
            arrow.setBaseDamage(3.0);arrow.isCritArrow=true
            val seed=saveArrow(arrow);seed.putByte("PierceLevel",2.toByte());loadArrow(arrow,seed)
            arrow.tick();check(abs(saveArrow(arrow).doubleOrZero("damage")-3.0*multiplier)<.000001)
            val once=saveArrow(arrow).doubleOrZero("damage");arrow.tick();check(saveArrow(arrow).doubleOrZero("damage")==once && arrow.pierceLevel.toInt()==2 && arrow.isCritArrow)
            val saved=saveArrow(arrow)
            val loaded=Arrow(EntityTypes.ARROW,level);loadArrow(loaded,saved);loaded.tick();check(saveArrow(loaded).doubleOrZero("damage")==once && loaded.pierceLevel.toInt()==2)
            // Saved-before-first-tick projectiles still receive exactly one quality adjustment.
            val pending=Arrow(level,0.0,500.0,0.0,ItemStack(Items.ARROW),gear);pending.setBaseDamage(3.0)
            val before=saveArrow(pending);val resumed=Arrow(EntityTypes.ARROW,level);loadArrow(resumed,before);resumed.tick();check(abs(saveArrow(resumed).doubleOrZero("damage")-3.0*multiplier)<.000001)
            val legacy=saved.copy();legacy.remove("temperandtang_power_applied");val old=Arrow(EntityTypes.ARROW,level);loadArrow(old,legacy);old.tick();check(saveArrow(old).doubleOrZero("damage")==once)
            for(finish in Finish.entries) {
                val finished=WeaponFinishes.preview(gear,finish);check(!finished.isEmpty)
                check(Craftsmanship.grade(finished)==grade)
            }
        }
        if(TemperAndTang.config.qualityPower.get()>0) {
            check(values.zipWithNext().all {(a,b)->a<b})
            check(timings.zipWithNext().all {(a,b)->a>=b} && timings.first()>timings.last())
        }
        TemperAndTang.logger.info("RANGED_QUALITY_PASSED: five heavy-crossbow grades, native loading and Quick Charge, all finishes, single arrow scaling, before/after-tick persistence, legacy safety and untouched vanilla; power={}, loading={}",values,timings)
    }
}

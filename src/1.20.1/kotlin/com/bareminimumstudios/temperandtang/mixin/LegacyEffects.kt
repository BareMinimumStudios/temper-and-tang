package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.legacy.Attributes
import com.bareminimumstudios.temperandtang.platform.MINING_METHOD
import com.bareminimumstudios.temperandtang.smithing.*
import com.bareminimumstudios.temperandtang.legacy.spreadFor
import com.llamalad7.mixinextras.injector.ModifyExpressionValue
import com.llamalad7.mixinextras.injector.ModifyReturnValue
import com.llamalad7.mixinextras.sugar.Local
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import net.minecraft.world.entity.projectile.AbstractArrow
import net.minecraft.world.entity.projectile.Projectile
import net.minecraft.tags.FluidTags
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.BowItem
import net.minecraft.world.item.CrossbowItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.item.enchantment.Enchantments
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.*
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(Player::class)
abstract class LegacyMiningMixin {
    @ModifyExpressionValue(method = [MINING_METHOD], at = [At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/player/Inventory;getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;)F")])
    private fun workshopMining(speed: Float): Float {
        val player = this as Any as Player
        val efficiency = if (speed > 1f) player.getAttributeValue(Attributes.MINING_EFFICIENCY) else 0.0
        return (speed + efficiency).toFloat()
    }

    @ModifyReturnValue(method = [MINING_METHOD], at = [At("RETURN")])
    private fun workshopSpeed(speed: Float): Float {
        val player = this as Any as Player
        val rate = player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED)
        val water = if (player.isEyeInFluid(FluidTags.WATER)) player.getAttributeValue(Attributes.SUBMERGED_MINING_SPEED) else 0.0
        return (speed * rate * (1.0 + water)).coerceAtLeast(0.0).toFloat()
    }
}

@Mixin(LivingEntity::class)
abstract class LegacyDefenseMixin {
    @WrapMethod(method = ["calculateFallDamage"])
    private fun workshopFall(distance: Float, scale: Float, original: Operation<Int>): Int {
        val wearer = this as Any as LivingEntity
        val reduction = wearer.getAttribute(Attributes.SAFE_FALL_DISTANCE)?.value ?: 0.0
        return original.call(distance - reduction.toFloat(), scale)
    }

    @WrapOperation(method = ["getDamageAfterArmorAbsorb"], at = [At(value = "INVOKE",
        target = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterAbsorb(FFF)F")])
    private fun workshopArmor(damage: Float, armor: Float, toughness: Float, original: Operation<Float>,  @Local(argsOnly = true) source: DamageSource): Float {
        val attacker = source.directEntity as? LivingEntity ?: return original.call(damage, armor, toughness)
        val rank = WorkshopEnchantments.rank(attacker.mainHandItem, Finish.HARDENED_POINT)
        return original.call(damage, armor * (1f - .15f * rank).coerceAtLeast(0f), toughness)
    }

    @ModifyReturnValue(method = ["decreaseAirSupply"], at = [At("RETURN")])
    private fun workshopAir(result: Int, air: Int): Int {
        val wearer = this as Any as LivingEntity
        if (result >= air) return result
        val bonus = wearer.getAttribute(Attributes.OXYGEN_BONUS)?.value ?: return result
        // Whole ranks already take effect via the respiration query.
        val fraction = bonus % 1.0
        return if (fraction > 0 && wearer.random.nextDouble() < fraction / (bonus + 1.0)) air else result
    }

    @ModifyReturnValue(method = ["getWaterSlowDown"], at = [At("RETURN")])
    private fun workshopSwim(drag: Float): Float {
        val wearer = this as Any as LivingEntity
        val bonus = wearer.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY)?.value ?: return drag
        val extra = bonus - (bonus * 3.0).toInt() / 3.0
        return drag + extra.toFloat() * (1f - drag)
    }
}

// 1.20.1 checks these through iteration instead of getItemEnchantmentLevel.
@Mixin(EnchantmentHelper::class)
abstract class LegacyArmorMixin {
    private companion object {
        @JvmStatic
        @ModifyReturnValue(method = ["getDamageProtection"], at = [At("RETURN")])
        private fun workshopProtection(value: Int, pieces: Iterable<ItemStack>, source: DamageSource): Int {
            var total = value
            for (piece in pieces) {
                total += Enchantments.FIRE_PROTECTION.getDamageProtection(WorkshopEnchantments.rank(piece, Finish.REFRACTORY_LINING), source)
                total += Enchantments.BLAST_PROTECTION.getDamageProtection(WorkshopEnchantments.rank(piece, Finish.SHOCK_PADDING), source)
                total += Enchantments.PROJECTILE_PROTECTION.getDamageProtection(WorkshopEnchantments.rank(piece, Finish.ANGLED_PLATING), source)
            }
            return total
        }

        @JvmStatic
        @Inject(method = ["doPostHurtEffects"], at = [At("RETURN")])
        private fun workshopSpikes(wearer: LivingEntity, attacker: Entity?, ci: CallbackInfo) {
            if (attacker == null) return
            for (piece in wearer.armorSlots) {
                val rank = WorkshopEnchantments.rank(piece, Finish.SPIKED_PLATING)
                if (rank > 0) Enchantments.THORNS.doPostHurt(wearer, attacker, rank)
            }
        }
    }
}

@Mixin(BowItem::class)
abstract class BowSpreadMixin {
    @WrapOperation(method = ["releaseUsing"], at = [At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;shootFromRotation(Lnet/minecraft/world/entity/Entity;FFFFF)V")])
    private fun bowSpread(arrow: AbstractArrow, shooter: Entity, pitch: Float, yaw: Float, roll: Float,
                          speed: Float, spread: Float, original: Operation<Void>, @Local(argsOnly = true) weapon: ItemStack) {
        original.call(arrow, shooter, pitch, yaw, roll, speed, spreadFor(weapon, spread))
    }
}

@Mixin(CrossbowItem::class)
abstract class CrossbowSpreadMixin {
    private companion object {
        @JvmStatic
        @WrapOperation(method = ["shootProjectile"], at = [At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/projectile/Projectile;shoot(DDDFF)V")])
        private fun crossbowSpread(projectile: Projectile, x: Double, y: Double, z: Double,
                                   speed: Float, spread: Float, original: Operation<Void>,
                                   @Local(argsOnly = true, ordinal = 0) weapon: ItemStack) {
            original.call(projectile, x, y, z, speed, spreadFor(weapon, spread))
        }
    }
}

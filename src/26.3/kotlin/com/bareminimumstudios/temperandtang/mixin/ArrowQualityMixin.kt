package com.bareminimumstudios.temperandtang.mixin


import com.bareminimumstudios.temperandtang.smithing.RangedCraftsmanship
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import org.spongepowered.asm.mixin.Shadow
import net.minecraft.world.entity.projectile.arrow.AbstractArrow
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.Unique
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(AbstractArrow::class)
abstract class ArrowQualityMixin {
    @Shadow private var baseDamage=0.0
    @Unique private var temperPowerApplied=false
    @Unique private var temperOrigin: net.minecraft.world.phys.Vec3? = null

    @Inject(method=["onHitBlock"],at=[At("HEAD")])
    private fun temperTrial(hit:net.minecraft.world.phys.BlockHitResult,ci:CallbackInfo) {
        val start = temperOrigin ?: return
        temperOrigin = null
        com.bareminimumstudios.temperandtang.smithing.ArcheryTraining.hit(this as Any as AbstractArrow,start,hit)
    }

    @Inject(method=["tick"],at=[At("HEAD")])
    private fun temperPower(ci:CallbackInfo) {
        val arrow=this as Any as AbstractArrow
        if(temperPowerApplied || arrow.level().isClientSide)return
        temperPowerApplied=true
        val weapon=arrow.weaponItem?:return
        if (arrow.owner is net.minecraft.world.entity.player.Player &&
            com.bareminimumstudios.temperandtang.smithing.BowCraft.record(weapon) != null)
            temperOrigin = arrow.position()
        val multiplier=RangedCraftsmanship.damageMultiplier(weapon)
        if(multiplier!=1.0 && baseDamage.isFinite())baseDamage=(baseDamage*multiplier).coerceAtLeast(0.0)
    }
    @Inject(method=["addAdditionalSaveData"],at=[At("TAIL")])
    private fun temperSave(tag:ValueOutput,ci:CallbackInfo) {tag.putBoolean("temperandtang_power_applied",temperPowerApplied)}
    @Inject(method=["readAdditionalSaveData"],at=[At("TAIL")])
    private fun temperLoad(tag:ValueInput,ci:CallbackInfo) {
        // Legacy projectiles already contain their final damage; never multiply a restored arrow again.
        temperPowerApplied=tag.getBooleanOr("temperandtang_power_applied", true)
    }
}

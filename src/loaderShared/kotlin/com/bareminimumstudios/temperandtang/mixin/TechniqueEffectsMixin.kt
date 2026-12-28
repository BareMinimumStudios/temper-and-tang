package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.smithing.Finish
import com.bareminimumstudios.temperandtang.smithing.WorkshopEnchantments
import com.llamalad7.mixinextras.injector.ModifyReturnValue
import com.llamalad7.mixinextras.injector.ModifyExpressionValue
import net.minecraft.core.Holder
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.item.enchantment.ItemEnchantments
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import net.minecraft.world.entity.EquipmentSlot

@Mixin(EnchantmentHelper::class)
abstract class TechniqueEffectsMixin {
    private companion object {
        @JvmStatic
        @ModifyReturnValue(method = ["getEnchantmentLevel"], at = [At("RETURN")])
        private fun dressedDrops(level: Int, effect: Holder<Enchantment>, entity: LivingEntity): Int =
            if (level == 0 && effect.`is`(Enchantments.LOOTING))
                WorkshopEnchantments.rank(entity.mainHandItem, Finish.PRECISION_DRESSING)
            else level

        @JvmStatic
        @ModifyReturnValue(method = ["modifyArmorEffectiveness"], at = [At("RETURN")])
        private fun hardenedPoint(value: Float, level: ServerLevel, weapon: ItemStack): Float {
            val rank = WorkshopEnchantments.rank(weapon, Finish.HARDENED_POINT)
            return if (rank == 0) value else (value - .15f * rank).coerceAtLeast(0f)
        }

        @JvmStatic
        @ModifyExpressionValue(
            method = ["runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper\$EnchantmentInSlotVisitor;)V"],
            at = [At("INVOKE", target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;")]
        )
        private fun treatedArmor(original: Any?, stack: ItemStack, slot: EquipmentSlot,
                                 wearer: LivingEntity): Any? =
            WorkshopEnchantments.equipmentEffects(original as ItemEnchantments?, stack, slot, wearer)

        // NeoForge replaces the component read with its own merged effect list.
        @JvmStatic
        @ModifyExpressionValue(
            method = ["runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper\$EnchantmentInSlotVisitor;)V"],
            at = [At("INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getAllEnchantments(Lnet/minecraft/core/HolderLookup\$RegistryLookup;)Lnet/minecraft/world/item/enchantment/ItemEnchantments;", remap = false)],
            require = 0
        )
        private fun mergedArmor(original: ItemEnchantments?, stack: ItemStack, slot: EquipmentSlot,
                                wearer: LivingEntity): ItemEnchantments? =
            WorkshopEnchantments.equipmentEffects(original, stack, slot, wearer)
    }
}

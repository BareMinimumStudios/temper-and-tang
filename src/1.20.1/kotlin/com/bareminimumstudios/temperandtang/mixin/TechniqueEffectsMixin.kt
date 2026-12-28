package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.legacy.*
import com.bareminimumstudios.temperandtang.smithing.*
import com.google.gson.JsonObject
import com.llamalad7.mixinextras.injector.ModifyReturnValue
import net.minecraft.world.entity.ai.attributes.AttributeSupplier
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.CrossbowItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.ShapedRecipe
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.EnchantmentHelper
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import kotlin.math.roundToInt

@Mixin(EnchantmentHelper::class)
abstract class TechniqueEffectsMixin {
    private companion object {
        @JvmStatic
        @ModifyReturnValue(method = ["getItemEnchantmentLevel"], at = [At("RETURN")])
        private fun techniqueLevel(level: Int, effect: Enchantment, stack: ItemStack): Int =
            if (level > 0) level else WorkshopEnchantments.techniqueLevel(effect, stack)
    }
}

@Mixin(Player::class)
abstract class LegacyAttributesMixin {
    private companion object {
        @JvmStatic
        @ModifyReturnValue(method = ["createAttributes"], at = [At("RETURN")])
        private fun workshopAttributes(builder: AttributeSupplier.Builder): AttributeSupplier.Builder {
            Attributes.extra.values.forEach { builder.add(it) }
            return builder
        }
    }
}

@Mixin(ShapedRecipe::class)
abstract class LegacyBlueprintMixin {
    private companion object {
        @JvmStatic
        @ModifyReturnValue(method = ["itemStackFromJson"], at = [At("RETURN")])
        private fun workshopStudy(stack: ItemStack, json: JsonObject): ItemStack {
            if (json.get("item")?.asString != "temperandtang:smithing_blueprint") return stack
            val study = json.getAsJsonObject("components")?.getAsJsonObject("minecraft:custom_data")
                ?.get("temperandtang_study")?.asString ?: return stack
            CustomData.update(DataComponents.CUSTOM_DATA, stack) { it.putString("temperandtang_study", study) }
            return stack
        }
    }
}

@Mixin(CrossbowItem::class)
abstract class CrossbowQualityMixin {
    private companion object {
        @JvmStatic
        @ModifyReturnValue(method=["getChargeDuration"],at=[At("RETURN")])
        private fun temperLoading(ticks:Int, stack:ItemStack):Int =
            (RangedCraftsmanship.chargingSeconds((ticks + (com.bareminimumstudios.temperandtang.platform.frameDuration(stack) ?: 25) - 25).coerceAtLeast(1) / 20f, stack) * 20).roundToInt().coerceAtLeast(1)
    }
}

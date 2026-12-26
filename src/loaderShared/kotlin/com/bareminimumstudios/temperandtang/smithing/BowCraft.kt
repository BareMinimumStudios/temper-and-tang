package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.platform.*
import com.bareminimumstudios.temperandtang.station.Tiller
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.EquipmentSlotGroup
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.item.*
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.item.component.ItemAttributeModifiers
import kotlin.math.roundToInt

internal object BowCraft {
    private val refinable = TagKey.create(Registries.ITEM, TemperAndTang.id("bowyer/refinable"))
    private const val KEY = "temperandtang:bowyer"
    fun record(stack: ItemStack): CompoundTag? {
        val data = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return null
        return if (data.contains(KEY)) data.compoundOrEmpty(KEY) else null
    }

    fun canRefine(stack: ItemStack): Boolean {
        if (stack.isEmpty || stack.item !is BowItem && stack.item !is CrossbowItem ||
            !stack.`is`(refinable) || !stack.isDamageableItem || stack.damageValue >= stack.maxDamage || record(stack) != null) return false
        // Do not rework a loaded or already improved weapon, including early preview gear.
        if (stack.get(DataComponents.CHARGED_PROJECTILES)?.isEmpty == false) return false
        return stack.workshopModifiers().modifiers().none {
            val id = it.modifier().id()
            id.namespace == TemperAndTang.MOD_ID && id.path.startsWith("bowyer_")
        }
    }

    fun finish(stack: ItemStack, board: Tiller, level: Int, maker: String) {
        check(record(stack) == null)
        val scale = BowyerProgress.power(level, board.refit)
        val quality = board.quality * scale
        val accuracy = (board.balance * scale * .22).roundToInt()
        val velocity = (board.tension * scale * .12).roundToInt()
        val haste = (quality * .08).roundToInt()
        val originalMax = stack.maxDamage
        val extra = (originalMax * .0008 * quality).roundToInt().coerceIn(0, minOf(512, Int.MAX_VALUE - originalMax))
        val old = stack.workshopModifiers()
        val builder = ItemAttributeModifiers.builder()
        old.modifiers().forEach { builder.keepEntry(it) }
        if (velocity > 0) builder.add(requireNotNull(bowVelocity()),
            AttributeModifier(TemperAndTang.id("bowyer_tension"), velocity/100.0, AttributeModifier.Operation.ADD_VALUE),
            EquipmentSlotGroup.MAINHAND)
        if (haste > 0) builder.add(requireNotNull(bowHaste()),
            AttributeModifier(TemperAndTang.id("bowyer_flex"), haste/100.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
            EquipmentSlotGroup.MAINHAND)
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, builder.buildLike(old))
        if (extra > 0) {
            // A refit improves the weapon's lifetime, not the condition of a worn drop.
            val maximum = originalMax + extra
            val wear = stack.damageValue.toDouble() / originalMax
            stack.set(DataComponents.MAX_DAMAGE, maximum)
            stack.damageValue = (wear * maximum).roundToInt().coerceIn(0, maximum - 1)
        }
        val tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
        tag.put(KEY, CompoundTag().apply {
            putString("maker", maker.take(64))
            putInt("level", level)
            putInt("quality", board.quality)
            if (board.refit) putInt("refit", 1)
            putInt("accuracy", accuracy)
            putInt("extra", extra)
        })
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
    }
}

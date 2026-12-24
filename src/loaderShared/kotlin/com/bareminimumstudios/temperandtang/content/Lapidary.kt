package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.bareminimumstudios.temperandtang.platform.itemById
import net.minecraft.core.registries.Registries
import net.minecraft.tags.TagKey
import net.minecraft.core.Holder
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import com.bareminimumstudios.temperandtang.platform.applyJewelryStats
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.CustomData
import kotlin.math.abs

internal data class JewelStat(val attribute: Holder<Attribute>, val modifier: AttributeModifier)

internal object Lapidary {
    // Resolve inputs after registration. Older worlds can still load amber without a resin provider.
    private val sources = linkedMapOf(
        "amethyst" to "amethyst_shard", "emerald" to "emerald", "lapis" to "lapis_lazuli",
        "quartz" to "quartz", "diamond" to "diamond", "ender_pearl" to "ender_pearl",
        "prismarine" to "prismarine_shard", "nacre" to "nautilus_shell",
        "coral" to "dead_fire_coral", "amber" to "resin_clump"
    )
    val names get() = sources.keys
    val inputs by lazy {
        sources.mapValues { (_, path) -> itemById(ResourceLocation.fromNamespaceAndPath("minecraft", path)) }
            .filterValues { it != Items.AIR }
    }
    private val stones by lazy { inputs.entries.associate { (stone, item) -> item to stone } }
    private val stages = listOf("chip", "facet", "facet", "polish")

    data class Cut(val stone: String, val seed: Int, val step: Int = 0, val misses: Int = 0,
        val grain:Int=0, val flaws:Int=0, val perfect:Int=0, val repaired:Boolean=false,
        val cloudyFace: Int = -1, val masterCut: Boolean = false) {
        val correcting get() = step==stages.size && flaws>0 && !repaired
        val done get() = step==stages.size && !correcting
        val target get() = if (correcting && cloudyFace >= 0) cloudyFace else (seed + step * (if (seed < 4) 1 else 3)) % 4
        // A cloudy facet costs one grade until polished. Only four precise passes earn five.
        val grade get() = when {
            perfect == 4 -> 5
            flaws > 0 && step == stages.size -> (step - misses).coerceAtLeast(1)
            else -> (1 + step - misses).coerceAtMost(4)
        }
        fun finishPass(percent:Int,delta:Int):Cut {
            require(!done)
            val onTime=abs(delta)<=DopRules.band(this)
            val excellent=onTime && percent>=95
            if(correcting) {
                val recover=if(excellent)1 else 0
                return copy(misses=misses-recover,flaws=flaws-recover,repaired=true, cloudyFace = if (recover == flaws) -1 else cloudyFace)
            }
            val ok=onTime && percent>=75
            return copy(step=step+1,misses=misses+if(ok)0 else 1,
                flaws=flaws+if(onTime && !ok)1 else 0,
                cloudyFace = if (onTime && !ok && cloudyFace < 0) target else cloudyFace,
                perfect=perfect+if(excellent)1 else 0)
        }

        fun description(): Component {
            val name = Component.translatable("temperandtang.gem.$stone")
            if (correcting) return Component.translatable("temperandtang.gem.correct", name)
            return if (done) Component.translatable("temperandtang.gem.finished", name, grade)
            else Component.translatable("temperandtang.gem.${stages[step]}", name)
        }

        fun stack(): ItemStack {
            val result = ItemStack(TemperContent.item(if (done) "cut_$stone" else "rough_$stone"))
            result.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
                putString("stone", stone)
                putInt("path", seed)
                putInt("step", step)
                putInt("misses", misses)
                putInt("grain",grain)
                putInt("flaws",flaws)
                putInt("perfect",perfect)
                putInt("repaired",if(repaired)1 else 0)
                if (cloudyFace >= 0) putInt("cloudyFace", cloudyFace + 1)
                if (done && masterCut) putInt("masterCut", 1)
            }))
            result.set(DataComponents.ITEM_NAME, description())
            return result
        }
    }

    fun read(stack: ItemStack): Cut? {
        val data = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return null
        val cut = Cut(data.stringOrEmpty("stone"), data.intOrZero("path"),
            data.intOrZero("step"), data.intOrZero("misses"),data.intOrZero("grain"),
            data.intOrZero("flaws"),// Older stones had no precision counter. Preserve their successful passes.
            if (data.contains("perfect")) data.intOrZero("perfect") else data.intOrZero("step") - data.intOrZero("misses"),
            data.intOrZero("repaired") == 1, data.intOrZero("cloudyFace") - 1,
            data.intOrZero("masterCut") == 1)
        return cut.takeIf { it.stone in names && it.seed in 0..7 &&
            it.step in 0..stages.size && it.misses in 0..it.step &&
            it.cloudyFace in -1..3 && (it.cloudyFace == -1 || it.flaws > 0) &&
            (!it.masterCut || it.done) && it.flaws in 0..it.misses && it.perfect in 0..(it.step-it.misses) &&
            it.grain in 0..32767 && (!it.repaired || it.step==4) &&
            (stack.item == TemperContent.item(if (it.done) "cut_${it.stone}" else "rough_${it.stone}") ||
                !it.done && stack.item == TemperContent.item("rough_gem") ||
                it.done && stack.item == TemperContent.item("cut_gem")) }
    }

    val metals = listOf("bronze", "gold", "silver", "iron", "netherite")
    val styles = listOf("solitaire", "inlaid", "masterwork")
    val ids = buildList {
        for (stone in names) {
            add("cut_$stone")
            add("rough_$stone")
            for (metal in metals) for (style in styles) for (kind in listOf("ring", "necklace"))
                add("${style}_${metal}_${stone}_$kind")
        }
    }
    private val tags = metals.associateWith {
        TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/$it"))
    }
    fun metal(stack: ItemStack): String? {
        if (stack.isEmpty || !ItemStack.isSameItemSameComponents(stack, ItemStack(stack.item))) return null
        return when (stack.item) {
            Items.GOLD_INGOT -> "gold"
            Items.IRON_INGOT -> "iron"
            Items.NETHERITE_INGOT -> "netherite"
            TemperContent.item("silver_ingot") -> "silver"
            TemperContent.item("bronze_ingot") -> "bronze"
            else -> tags.entries.firstOrNull { stack.`is`(it.value) }?.key
        }
    }
    fun raw(stack: ItemStack) = stones[stack.item]?.takeIf {
        ItemStack.isSameItemSameComponents(stack, ItemStack(stack.item))
    }

    fun jewel(cut: Cut, metal: String, kind: String, style: String, masterSetting: Boolean): ItemStack {
        require(cut.done)
        val result = ItemStack(TemperContent.item("${style}_${metal}_${cut.stone}_$kind"))

        val attribute = when (cut.stone) {
            "diamond" -> Attributes.ARMOR
            "emerald" -> Attributes.LUCK
            "lapis" -> Attributes.BLOCK_BREAK_SPEED
            "quartz" -> Attributes.ATTACK_SPEED
            "amethyst" -> Attributes.KNOCKBACK_RESISTANCE
            "ender_pearl" -> Attributes.SAFE_FALL_DISTANCE
            "prismarine" -> Attributes.WATER_MOVEMENT_EFFICIENCY
            "nacre" -> Attributes.OXYGEN_BONUS
            "coral" -> Attributes.MAX_HEALTH
            "amber" -> Attributes.MOVEMENT_SPEED
            else -> error("Unknown stone: ${cut.stone}")
        }
        val amount = when (cut.stone) {
            "diamond", "emerald" -> .2
            "lapis" -> .02
            "ender_pearl", "coral" -> .2
            "prismarine" -> .05
            "nacre" -> .1
            "amber" -> .005
            else -> .01
        } * cut.grade * (if (cut.masterCut) 1.05 else 1.0) * when (style) {
            "solitaire" -> 1.04
            "masterwork" -> 1.025
            else -> 1.0
        }
        val operation = if (cut.stone == "quartz" || cut.stone == "lapis" || cut.stone == "amber")
            AttributeModifier.Operation.ADD_MULTIPLIED_BASE else AttributeModifier.Operation.ADD_VALUE
        val bonus = when (metal) {
            "gold" -> Attributes.LUCK
            "bronze" -> Attributes.BLOCK_BREAK_SPEED
            "netherite" -> Attributes.ARMOR_TOUGHNESS
            "iron" -> Attributes.KNOCKBACK_RESISTANCE
            else -> Attributes.ARMOR
        }
        val base = (if (metal == "bronze" || metal == "iron") .02 else .5) * when (style) {
            "inlaid" -> 1.04
            "masterwork" -> 1.025
            else -> 1.0
        }
        val bandOperation = if (metal == "bronze") AttributeModifier.Operation.ADD_MULTIPLIED_BASE
            else AttributeModifier.Operation.ADD_VALUE
        applyJewelryStats(result, kind,
            JewelStat(attribute, AttributeModifier(TemperAndTang.id("$kind/gem"), amount, operation)),
            JewelStat(bonus, AttributeModifier(TemperAndTang.id("$kind/band"),
                base * if (masterSetting) 1.05 else 1.0, bandOperation))
        )
        result.set(DataComponents.ITEM_NAME, Component.translatable("temperandtang.jewel.grade", result.hoverName, cut.grade))
        return result
    }
}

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
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.contents.TranslatableContents
import com.bareminimumstudios.temperandtang.platform.jewelryModifiers
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.CustomData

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
        val cloudyFace: Int = -1, val masterCut: Boolean = false, private val finalGrade: Int? = null) {
        val correcting get() = step==stages.size && flaws>0 && !repaired
        val done get() = step==stages.size && !correcting
        val target get() = if (correcting && cloudyFace >= 0) cloudyFace else (seed + step * (if (seed < 4) 1 else 3)) % 4
        // A cloudy facet costs one grade until polished. Only four precise passes earn five.
        val grade get() = finalGrade ?: when {
            perfect == 4 -> 5
            flaws > 0 && step == stages.size -> (step - misses).coerceAtLeast(1)
            else -> (1 + step - misses).coerceAtMost(4)
        }
        enum class Pass { EARLY, OVERGROUND, CLOUDY, CLEAN, PRECISE }

        fun assess(percent: Int, delta: Int): Pass {
            val margin = DopRules.band(this)
            val rules = DopRules.stone(stone)
            return when {
                delta < -margin -> Pass.EARLY
                delta > margin -> Pass.OVERGROUND
                percent < rules.clean -> Pass.CLOUDY
                percent < rules.precise -> Pass.CLEAN
                else -> Pass.PRECISE
            }
        }

        fun succeeds(pass: Pass) = pass == Pass.PRECISE || (!correcting && pass == Pass.CLEAN)

        fun finishPass(percent: Int, delta: Int) = finishPass(assess(percent, delta))

        fun finishPass(pass: Pass): Cut {
            require(!done)
            if (correcting) {
                val recover = if (succeeds(pass)) 1 else 0
                return copy(misses=misses-recover,flaws=flaws-recover,repaired=true, cloudyFace = if (recover == flaws) -1 else cloudyFace)
            }
            val cloudy = pass == Pass.CLOUDY
            return copy(step = step + 1, misses = misses + if (succeeds(pass)) 0 else 1,
                flaws = flaws + if (cloudy) 1 else 0,
                cloudyFace = if (cloudy && cloudyFace < 0) target else cloudyFace,
                perfect = perfect + if (pass == Pass.PRECISE) 1 else 0)
        }

        fun description(): Component {
            val name = Component.translatable("temperandtang.gem.$stone")
            if (correcting) return Component.translatable("temperandtang.gem.correct", name)
            return if (done) Component.translatable("temperandtang.gem.finished", name, grade)
            else Component.translatable("temperandtang.gem.${stages[step]}", name)
        }

        // Only these attributes matter once the wheel stops. Keep the route on unfinished cuts.
        fun writeResult(data: CompoundTag) {
            check(done)
            data.putInt("grade", grade)
            data.putInt("flaws", flaws)
            if (masterCut) data.putInt("masterCut", 1)
        }

        fun stack(): ItemStack {
            val result = ItemStack(TemperContent.item(if (done) "cut_$stone" else "rough_$stone"))
            result.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
                putString("stone", stone)
                if (done) {
                    writeResult(this)
                    return@apply
                }
                putInt("path", seed)
                putInt("step", step)
                putInt("misses", misses)
                putInt("grain",grain)
                putInt("flaws",flaws)
                putInt("perfect",perfect)
                putInt("repaired",if(repaired)1 else 0)
                if (cloudyFace >= 0) putInt("cloudyFace", cloudyFace + 1)
            }))
            result.set(DataComponents.ITEM_NAME, description())
            return result
        }
    }

    fun finished(stone: String, grade: Int, flaws: Int = 0, master: Boolean = false): Cut {
        require(stone in names && grade in 1..5 && flaws in 0..4)
        return Cut(stone, 0, step = stages.size, flaws = flaws, repaired = flaws > 0,
            masterCut = master, finalGrade = grade)
    }

    fun read(stack: ItemStack): Cut? {
        val data = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return null
        if (data.contains("grade") && !data.contains("path")) {
            val stone = data.stringOrEmpty("stone")
            val grade = data.intOrZero("grade")
            val flaws = data.intOrZero("flaws")
            if (stone !in names || grade !in 1..5 || flaws !in 0..4 ||
                (flaws > 0 && grade > maxOf(1, stages.size - flaws))) return null
            if (stack.item != TemperContent.item("cut_$stone") && stack.item != TemperContent.item("cut_gem")) return null
            return finished(stone, grade, flaws, data.intOrZero("masterCut") == 1)
        }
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
    val metalSamples by lazy {
        mapOf("bronze" to TemperContent.item("bronze_ingot"), "iron" to Items.IRON_INGOT,
            "gold" to Items.GOLD_INGOT, "silver" to TemperContent.item("silver_ingot"), "netherite" to Items.NETHERITE_INGOT)
    }

    fun guideItem(stack: ItemStack) = when {
        raw(stack) != null -> stack.item
        read(stack)?.done == true -> stack.item
        else -> metal(stack)?.let { metalSamples[it] }
    }

    fun metal(stack: ItemStack): String? {
        if (stack.isEmpty || !ItemStack.isSameItemSameComponents(stack, ItemStack(stack.item))) return null
        return metalSamples.entries.firstOrNull { stack.item == it.value }?.key
            ?: tags.entries.firstOrNull { stack.`is`(it.value) }?.key
    }
    fun raw(stack: ItemStack) = stones[stack.item]?.takeIf {
        ItemStack.isSameItemSameComponents(stack, ItemStack(stack.item))
    }

    fun jewel(cut: Cut, metal: String, kind: String, style: String, level: Int, maker: String): ItemStack {
        require(cut.done && metal in metals && style in styles && kind in listOf("ring", "necklace"))
        val result = ItemStack(TemperContent.item("${style}_${metal}_${cut.stone}_$kind"))
        val mark = CompoundTag().apply {
            putString("jeweler", maker.take(64))
            putInt("jewelry_level", level.coerceIn(1, 10))
            putInt("cut_grade", cut.grade)
            putString("gem", cut.stone)
        }
        result.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply { put("temperandtang", mark) }))
        result.set(DataComponents.ITEM_NAME, Component.translatable("temperandtang.jewel.grade", result.hoverName, cut.grade))
        if (style != "masterwork" || level < 10 || cut.grade < 4) return result
        return setBonus(result, kind, cut.stone, cut.grade, cut.masterCut)
    }

    /** Old saves stored the grade in the translated name. Only replace our original pair of bonuses. */
    fun refreshLegacy(stack: ItemStack): ItemStack {
        val name = stack.get(DataComponents.ITEM_NAME)?.contents as? TranslatableContents ?: return stack
        if (name.key == "temperandtang.gem.finished") {
            val data = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return stack
            if (!data.contains("path")) return stack
            val cut = read(stack)?.takeIf { it.done } ?: return stack
            for (key in listOf("path", "step", "grain", "misses", "cloudyFace", "perfect", "repaired")) data.remove(key)
            cut.writeResult(data)
            return stack.copy().apply { set(DataComponents.CUSTOM_DATA, CustomData.of(data)) }
        }
        if (name.key != "temperandtang.jewel.grade") return stack
        val id = BuiltInRegistries.ITEM.getKey(stack.item)
        if (id.namespace != TemperAndTang.MOD_ID) return stack
        val mods = jewelryModifiers(stack)
        if (mods.size != 2) return stack
        val kind = id.path.substringAfterLast('_')
        if (kind != "ring" && kind != "necklace") return stack
        if (mods.none { it.id() == TemperAndTang.id("$kind/band") } ||
            mods.none { it.id() == TemperAndTang.id("$kind/gem") }) return stack
        val parts = id.path.split('_', limit = 3)
        if (parts.size != 3 || parts[0] !in styles || parts[1] !in metals) return stack
        val stone = parts[2].substringBeforeLast('_')
        if (stone !in names) return stack
        val arg = name.args.getOrNull(1)
        val grade = ((arg as? Component)?.string ?: arg.toString()).toIntOrNull() ?: return stack
        if (grade !in 1..5) return stack
        val copy = stack.copy()
        if (parts[0] == "masterwork" && grade >= 4) return setBonus(copy, kind, stone, grade, false)
        applyJewelryStats(copy, kind)
        return copy
    }

    private fun setBonus(result: ItemStack, kind: String, stone: String, grade: Int, masterCut: Boolean): ItemStack {
        val (attribute, ceiling) = when (stone) {
            "diamond" -> Attributes.ARMOR to .5
            "emerald" -> Attributes.LUCK to .5
            "lapis" -> Attributes.MINING_EFFICIENCY to .5
            "quartz" -> Attributes.ATTACK_SPEED to .015
            "amethyst" -> Attributes.KNOCKBACK_RESISTANCE to .025
            "ender_pearl" -> Attributes.SAFE_FALL_DISTANCE to .5
            "prismarine" -> Attributes.WATER_MOVEMENT_EFFICIENCY to .05
            "nacre" -> Attributes.OXYGEN_BONUS to .25
            "coral" -> Attributes.SUBMERGED_MINING_SPEED to .05
            "amber" -> Attributes.MOVEMENT_SPEED to .01
            else -> error("Unknown gem")
        }
        val operation = if (stone == "quartz" || stone == "amber")
            AttributeModifier.Operation.ADD_MULTIPLIED_BASE else AttributeModifier.Operation.ADD_VALUE
        val amount = ceiling * (if (grade == 5) 1.0 else .75) * (if (masterCut) 1.0 else .95)
        applyJewelryStats(result, kind, JewelStat(attribute,
            AttributeModifier(TemperAndTang.id("$kind/gem"), amount, operation)))
        return result
    }
}

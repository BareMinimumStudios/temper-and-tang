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
        val grain: Int = 0, val cloudyFaces: Int = 0, val perfect: Int = 0,
        val spentFaces: Int = 0, val repairFace: Int = -1, private val repairPenalty: Int = 0,
        val masterCut: Boolean = false, private val finalGrade: Int? = null) {
        // One bit per physical face, independent of the order in which it was cut.
        val flaws get() = cloudyFaces.countOneBits()
        val availableFaces get() = cloudyFaces and spentFaces.inv()
        val correcting get() = repairFace >= 0
        val reviewing get() = step == stages.size && availableFaces != 0 && !correcting
        val done get() = step == stages.size && availableFaces == 0
        val target get() = if (correcting) repairFace else faceAt(seed, step)
        fun cloudy(face: Int) = face in 0..3 && cloudyFaces and (1 shl face) != 0
        fun canSelect(face: Int) = reviewing && face in 0..3 && availableFaces and (1 shl face) != 0
        fun select(face: Int) = if (canSelect(face)) copy(repairFace = face) else null
        fun accept() = if (reviewing) copy(spentFaces = cloudyFaces) else null

        // Accepted faces also count as spent. Only failed attempts can cost a grade.
        // Keep this separate from cutting misses so a later repair still restores its own face.
        val grade get() = finalGrade ?: when {
            perfect == 4 -> 5
            flaws > 0 && step == stages.size -> (step - misses - repairPenalty).coerceAtLeast(1)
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
            require(!done && !reviewing)
            if (correcting) {
                val bit = 1 shl repairFace
                return if (succeeds(pass)) copy(misses = misses - 1,
                    cloudyFaces = cloudyFaces and bit.inv(), repairFace = -1)
                else copy(spentFaces = spentFaces or bit, repairFace = -1,
                    repairPenalty = if (grade > 1) repairPenalty + 1 else repairPenalty)
            }
            return copy(step = step + 1, misses = misses + if (succeeds(pass)) 0 else 1,
                cloudyFaces = if (pass == Pass.CLOUDY) cloudyFaces or (1 shl target) else cloudyFaces,
                perfect = perfect + if (pass == Pass.PRECISE) 1 else 0)
        }

        fun description(): Component {
            val name = Component.translatable("temperandtang.gem.$stone")
            if (reviewing) return Component.translatable("temperandtang.gem.review", name)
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
                putInt("cloudyFaces", cloudyFaces)
                putInt("spentFaces", spentFaces)
                if (repairPenalty > 0) putInt("repairPenalty", repairPenalty)
                if (correcting) putInt("repairFace", repairFace + 1)
            }))
            result.set(DataComponents.ITEM_NAME, description())
            return result
        }
    }

    private fun faceAt(seed: Int, step: Int) = (seed + step * (if (seed < 4) 1 else 3)) % 4

    fun finished(stone: String, grade: Int, flaws: Int = 0, master: Boolean = false): Cut {
        require(stone in names && grade in 1..5 && flaws in 0..4)
        val mask = (1 shl flaws) - 1
        return Cut(stone, 0, step = stages.size, cloudyFaces = mask, spentFaces = mask,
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
        val seed = data.intOrZero("path")
        val step = data.intOrZero("step")
        val misses = data.intOrZero("misses")
        val flaws = data.intOrZero("flaws")
        if (seed !in 0..7 || step !in 0..stages.size || misses !in 0..step || flaws !in 0..misses) return null
        val visited = (0 until step).fold(0) { mask, i -> mask or (1 shl faceAt(seed, i)) }
        val legacy = !data.contains("cloudyFaces")
        val cloudy = if (legacy) {
            // Older unfinished stones saved just the first cloudy face. Assign any
            // unrecorded ones deterministically along the original cutting route.
            val first = data.intOrZero("cloudyFace") - 1
            if (first !in -1..3) return null
            var mask = if (first < 0) 0 else 1 shl first
            for (i in 0 until step) {
                if (mask.countOneBits() >= flaws) break
                mask = mask or (1 shl faceAt(seed, i))
            }
            mask
        } else data.intOrZero("cloudyFaces")
        val spent = if (legacy && data.intOrZero("repaired") == 1) cloudy else data.intOrZero("spentFaces")
        val penalty = data.intOrZero("repairPenalty")
        if (penalty !in 0..spent.countOneBits()) return null
        val face = data.intOrZero("repairFace") - 1
        if (cloudy.countOneBits() != flaws || cloudy and visited != cloudy || spent and cloudy != spent ||
            (spent != 0 && step != stages.size) || face !in -1..3) return null
        val base = Cut(data.stringOrEmpty("stone"), seed, step, misses, data.intOrZero("grain"), cloudy,
            if (data.contains("perfect")) data.intOrZero("perfect") else step - misses,
            spent, repairPenalty = penalty, masterCut = data.intOrZero("masterCut") == 1)
        val cut = if (face == -1) base else base.select(face) ?: return null
        return cut.takeIf { it.stone in names && (!it.masterCut || it.done) &&
            it.perfect in 0..(step - misses) && it.grain in 0..32767 &&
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
            for (key in listOf("path", "step", "grain", "misses", "cloudyFace", "perfect", "repaired", "cloudyFaces", "spentFaces", "repairFace", "repairPenalty")) data.remove(key)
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

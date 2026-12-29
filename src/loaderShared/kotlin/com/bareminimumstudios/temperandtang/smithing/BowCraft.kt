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

enum class BowFitting(val level: Int, val skill: Int, val cap: Int) {
    COPPER(2,70,20), BRONZE(4,75,30), IRON(5,80,30), STEEL(6,85,40), DIAMOND(9,90,40), NETHERITE(10,92,40);

    // Hundredths of a point, calculated once for this fitting. A poor pass cannot erase earlier work.
    fun bonus(score: Int): Int {
        require(score in skill..100)
        return cap / 2 + (cap / 2.0 * (score - skill) / (100 - skill)).roundToInt()
    }
    val label get() = net.minecraft.network.chat.Component.translatable("temperandtang.bowyer.tier."+name.lowercase())
    val id get() = "fit." + name.lowercase()
    val material get() = when(this) {
        COPPER -> Items.COPPER_INGOT
        IRON -> Items.IRON_INGOT
        NETHERITE -> Items.NETHERITE_INGOT
        DIAMOND -> com.bareminimumstudios.temperandtang.content.TemperContent.item("cut_diamond")
        else -> com.bareminimumstudios.temperandtang.content.TemperContent.item(name.lowercase()+"_ingot")
    }
}

internal object BowCraft {
    fun next(stack: ItemStack): BowFitting? {
        if (stack.count != 1 || !stack.isDamageableItem || stack.damageValue >= stack.maxDamage ||
            stack.item !is BowItem && stack.item !is CrossbowItem ||
            stack.get(DataComponents.CHARGED_PROJECTILES)?.isEmpty == false) return null
        val data = record(stack) ?: return null
        if (!data.contains("quality") || !data.contains("level")) return null
        return BowFitting.entries.getOrNull(data.intOrZero("fittings"))
    }

    private val baseDamage = ResourceLocation.fromNamespaceAndPath("ranged_weapon","base_damage")
    private fun damageEntry(stack: ItemStack) = stack.workshopModifiers().modifiers().singleOrNull {
        it.modifier().id() == baseDamage && it.modifier().operation() == AttributeModifier.Operation.ADD_VALUE
    }
    fun points(value: Int) = java.math.BigDecimal.valueOf(value.toLong(), 2).stripTrailingZeros().toPlainString()

    // Keep the API's own damage entry and slot. Deltas are hundredths of a point.
    private fun adjustDamage(stack: ItemStack, delta: Int): Int? {
        val entry = damageEntry(stack) ?: return null
        val previous = stack.workshopModifiers()
        val next = (entry.modifier().amount()*100).roundToInt()+delta
        val builder = ItemAttributeModifiers.builder()
        for (e in previous.modifiers()) {
            if (e == entry) builder.keepEntry(e, AttributeModifier(baseDamage, next/100.0, e.modifier().operation()))
            else builder.keepEntry(e)
        }
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS,builder.buildLike(previous))
        return next
    }

    fun upgrade(stack: ItemStack, step: BowFitting, grade: Int, score: Int) {
        check(next(stack) == step)
        val bonus = step.bonus(score)
        val root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
        val tag = root.compoundOrEmpty(KEY)
        when (step) {
            BowFitting.COPPER, BowFitting.IRON, BowFitting.NETHERITE -> {
                val maximum = stack.maxDamage
                val percent = when (step) {
                    BowFitting.COPPER -> 5
                    BowFitting.IRON -> 8
                    else -> 20
                }
                val base = (maximum - tag.intOrZero("extra")).coerceAtLeast(1)
                val extra = (base * (percent / 100.0)).roundToInt().coerceIn(0,minOf(512,Int.MAX_VALUE - maximum))
                val wear = stack.damageValue.toDouble() / maximum
                stack.set(DataComponents.MAX_DAMAGE, maximum + extra)
                stack.damageValue = (wear * (maximum + extra)).roundToInt().coerceIn(0, maximum + extra - 1)
                tag.putInt("extra", tag.intOrZero("extra") + extra)
            }
            BowFitting.BRONZE -> {
                // Sub-tick haste increases disappear on fast bows. Shorten the actual pull.
                frameDuration(stack)?.let { ticks ->
                    val shorter = (ticks-2).coerceAtLeast(1)
                    if (shorter < ticks) setFrameDuration(stack, shorter)
                }
            }
            BowFitting.STEEL -> {
                val old = stack.workshopModifiers()
                val builder = ItemAttributeModifiers.builder()
                old.modifiers().forEach { builder.keepEntry(it) }
                val mod = AttributeModifier(TemperAndTang.id("bowyer_steel"), .04, AttributeModifier.Operation.ADD_VALUE)
                builder.add(requireNotNull(bowVelocity()), mod, EquipmentSlotGroup.MAINHAND)
                stack.set(DataComponents.ATTRIBUTE_MODIFIERS, builder.buildLike(old))
            }
            BowFitting.DIAMOND -> {
                check(grade in 1..5)
                tag.putInt("cut_grade", grade)
                tag.putInt("accuracy", (tag.intOrZero("accuracy") + grade).coerceIn(0,32))
            }
        }
        adjustDamage(stack, bonus)?.let { next ->
            tag.putInt("damage",next)
            tag.putInt("gain",bonus)
        }
        applyFittingLook(stack, tag.stringOrEmpty("frame"), step)
        tag.putInt("fit_score",score)
        tag.putInt("score_"+step.name.lowercase(),score)
        tag.putInt("fittings",step.ordinal + 1)
        root.put(KEY,tag)
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root))
    }

    fun serviceable(stack: ItemStack): Boolean {
        if (stack.count != 1 || !stack.isDamageableItem || stack.damageValue >= stack.maxDamage ||
            stack.item !is BowItem && stack.item !is CrossbowItem ||
            stack.get(DataComponents.CHARGED_PROJECTILES)?.isEmpty == false) return false
        val mark = record(stack) ?: return false
        return mark.contains("level") && mark.contains("quality") &&
            mark.intOrZero("fittings") in 0..BowFitting.entries.size
    }

    fun fittedScore(mark: CompoundTag, step: BowFitting): Int {
        val key = "score_"+step.name.lowercase()
        if (mark.contains(key)) return mark.intOrZero(key)
        // Older previews only recorded the last fitting. Never assume a missing score was zero.
        return if (step.ordinal+1 == mark.intOrZero("fittings")) mark.intOrZero("fit_score") else 0
    }

    fun weakest(mark: CompoundTag): BowFitting? =
        BowFitting.entries.take(mark.intOrZero("fittings").coerceIn(0,6))
            .filter { fittedScore(mark,it) in it.skill..99 && it.bonus(fittedScore(mark,it)) < it.cap }
            .maxByOrNull { it.cap - it.bonus(fittedScore(mark,it)) }

    fun improve(stack: ItemStack, step: BowFitting, score: Int): Boolean {
        val root = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return false
        val mark = root.compoundOrEmpty(KEY)
        if (weakest(mark) != step || !serviceable(stack)) return false
        val old = fittedScore(mark,step)
        if (score !in (old+1)..100) return false
        val gain = step.bonus(score) - step.bonus(old)
        if (gain <= 0) return false
        val damage = adjustDamage(stack,gain) ?: return false
        mark.putInt("score_"+step.name.lowercase(),score)
        if (mark.intOrZero("fittings")==step.ordinal+1) mark.putInt("fit_score",score)
        mark.putInt("damage",damage)
        mark.putInt("gain",gain)
        root.put(KEY,mark)
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root))
        return true
    }

    fun resetDiamond(stack: ItemStack, grade: Int): Boolean {
        val root = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return false
        val mark = root.compoundOrEmpty(KEY)
        val old = mark.intOrZero("cut_grade")
        if (!serviceable(stack) || mark.intOrZero("fittings") < 5 || old !in 1..4 || grade !in (old+1)..5) return false
        mark.putInt("cut_grade",grade)
        mark.putInt("accuracy",(mark.intOrZero("accuracy")+grade-old).coerceAtMost(32))
        root.put(KEY,mark)
        stack.set(DataComponents.CUSTOM_DATA,CustomData.of(root))
        return true
    }

    fun restring(stack: ItemStack, quality: Int, tension: Int, waxed: Boolean = false): Boolean {
        if (!serviceable(stack) || !stack.isDamaged || quality < 60) return false
        val fraction = .10 + (if (waxed) .35 else .25) * minOf(quality,tension).coerceIn(0,100) / 100.0
        stack.damageValue = (stack.damageValue - (stack.maxDamage*fraction).roundToInt().coerceAtLeast(1)).coerceAtLeast(0)
        return true
    }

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

    fun finish(stack: ItemStack, board: Tiller, level: Int, maker: String,
               frame: BowPattern? = null, traitRoll: Double? = null) {
        check(record(stack) == null)
        val integrated = frame?.builtIn
        require(integrated == null || board.quality >= integrated.skill)
        // A hand-fitted lock improves the opening shot. Leave third-party crossbows alone.
        val lock = if (stack.item == Items.CROSSBOW) 100 else 0
        if (frame != null || lock != 0) adjustDamage(stack, lock + (frame?.damageDelta ?: 0))
        // Only fresh builds roll. Refitting, maintenance and later upgrades preserve the original roll.
        val power = TemperAndTang.config.traitPower.get()
        val tier = if (board.refit || power <= 0 || traitRoll == null) TraitTier.STANDARD
            else ForgeTraitRules.tier(board.quality / 100.0, traitRoll)
        val flex = when (tier) {
            TraitTier.RARE -> 3
            TraitTier.EXCEPTIONAL -> 4
            else -> 0
        }
        val flight = when (tier) {
            TraitTier.UNCOMMON -> 2
            TraitTier.EXCEPTIONAL -> 3
            else -> 0
        }
        val bonusHaste = (flex * power).roundToInt()
        val bonusVelocity = (flight * power).roundToInt()
        val scale = BowyerProgress.power(level, board.refit)
        val quality = board.quality * scale
        val accuracy = (board.balance * scale * .22).roundToInt() + (frame?.spread ?: 0)
        val velocity = (board.tension * scale * .12).roundToInt() + (frame?.velocity ?: 0) + bonusVelocity
        // The frame sets the physical draw duration. Craft quality can only speed it up.
        // Negative haste can turn into a speed boost in some Ranged Weapon API versions.
        val haste = (quality * .08).roundToInt() + bonusHaste
        val originalMax = stack.maxDamage
        val extra = (originalMax * .0008 * quality).roundToInt().coerceIn(0, minOf(512, Int.MAX_VALUE - originalMax))
        val old = stack.workshopModifiers()
        val builder = ItemAttributeModifiers.builder()
        old.modifiers().forEach { builder.keepEntry(it) }
        if (velocity != 0) builder.add(requireNotNull(bowVelocity()),
            AttributeModifier(TemperAndTang.id("bowyer_tension"), velocity/100.0, AttributeModifier.Operation.ADD_VALUE),
            EquipmentSlotGroup.MAINHAND)
        if (haste != 0) builder.add(requireNotNull(bowHaste()),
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
            if (bonusHaste + bonusVelocity > 0) {
                putString("trait", tier.key)
                putInt("trait_haste", bonusHaste)
                putInt("trait_velocity", bonusVelocity)
            }
            if (board.refit) putInt("refit", 1)
            if (frame != null) putString("frame", frame.key)
            putInt("accuracy", accuracy.coerceIn(0, 27))
            putInt("extra", extra)
        })
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
        // One graded build using the frame's own metal. No separate XP or perfect scores for skipped work.
        if (integrated != null) {
            for (step in BowFitting.entries.take(integrated.ordinal+1)) {
                upgrade(stack, step, 0, board.quality)
            }
        }
    }
}

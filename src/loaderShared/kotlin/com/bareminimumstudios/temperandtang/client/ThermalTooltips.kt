package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.client.WorkshopText.BENEFIT
import com.bareminimumstudios.temperandtang.client.WorkshopText.COST
import com.bareminimumstudios.temperandtang.client.WorkshopText.EMBER
import com.bareminimumstudios.temperandtang.client.WorkshopText.MUTED
import com.bareminimumstudios.temperandtang.client.WorkshopText.QUANTITY
import com.bareminimumstudios.temperandtang.client.WorkshopText.STAGE
import com.bareminimumstudios.temperandtang.smithing.TraitTier
import com.bareminimumstudios.temperandtang.content.*
import com.bareminimumstudios.temperandtang.platform.*
import com.bareminimumstudios.temperandtang.smithing.*
import net.minecraft.client.Minecraft
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.TranslatableContents
import net.minecraft.world.item.ItemStack

/** Both loaders receive the vanilla tooltip here. Keep our lines together below the item name. */
object ThermalTooltips {
    fun append(stack: ItemStack, lines: MutableList<Component>, details: Boolean = workshopShiftDown()) {
        if (stack.isEmpty || lines.isEmpty()) return
        val id = BuiltInRegistries.ITEM.getKey(stack.item)
        val own = id.namespace == TemperAndTang.MOD_ID
        val marked = stack.has(DataComponents.CUSTOM_DATA)
        if (!own && !marked && !details) return

        val tip = Tip(details)
        if (own) tip.item(stack, id.path)
        if (marked || details) tip.equipment(stack)
        if (tip.rows.isEmpty()) return

        // Suppress only the translated finish lore we replace. Keep names, attributes and other mods' lore.
        if (tip.hasFinishes) lines.subList(1, lines.size).removeAll {
            (it.contents as? TranslatableContents)?.key?.startsWith("temperandtang.finish.") == true
        }
        if (tip.bowyer) {
            // Collapse the vanilla separators immediately before stat lines only.
            for (i in lines.lastIndex - 1 downTo 1) {
                if (lines[i] != Component.empty()) continue
                val next = lines[i+1]
                if ((listOf(next) + next.siblings).any { part ->
                    val key = (part.contents as? TranslatableContents)?.key.orEmpty()
                    key.startsWith("attribute.modifier.") || key.startsWith("item.modifiers.")
                }) lines.removeAt(i)
            }
        }
        lines.addAll(1, tip.rows)
    }

    private class Tip(val details: Boolean) {
        val rows = mutableListOf<Component>()
        var hasFinishes = false
        var bowyer = false
        private fun text(key: String, color: Int, vararg args: Any) =
            Component.translatable("temperandtang.$key", *args).tint(color)
        private fun line(key: String, color: Int = MUTED, vararg args: Any) {
            rows.add(text(key, color, *args))
        }
        private fun expand() {
            if (!details) line("short.shift", MUTED, Component.literal("Shift").tint(STAGE))
        }

        fun item(stack: ItemStack, path: String) {
            when (val item = stack.item) {
                is SmithingTongsItem -> {
                    line("tooltip.tongs", STAGE)
                    if (TemperAndTang.config.thermalEnabled.get() && TemperAndTang.config.hotMetalHandling.get()) {
                        if (details) line("tooltip.tongs_wear", MUTED,
                            Component.literal((TemperAndTang.config.tongsWearTicks.get() / 20.0).toString().removeSuffix(".0")).tint(QUANTITY))
                        expand()
                    }
                }
                is SmithingHammerItem -> {
                    line("tooltip.hammer", MUTED, Component.literal("Space").tint(STAGE))
                    if (details) line("tooltip.hammer_tip")
                    expand()
                }
                is FinishingMaterialItem -> compound(item.finish)
                else -> when {
                    path.endsWith("_pail") -> {
                        line("tooltip.pail", MUTED, WorkshopText.number(PailWear.remaining(stack)))
                        if (item is MilkPailVariants) item.dairyHint(stack)?.let { line(it) }
                        if (path == "water_pail") line("tooltip.water_pail")
                        if (path == "wooden_pail") line("tooltip.empty_pail")
                    }
                    path == "bronze_blend" -> line("tooltip.bronze_blend")
                    path == "smithing_flux" -> line("tooltip.flux")
                    Blueprints.blank(stack) -> {
                        line("tooltip.blank", STAGE)
                        line("tooltip.write_pattern")
                    }
                    Blueprints.filled(stack) -> blueprint(stack)
                    path.startsWith("rough_") || path.startsWith("cut_") -> stone(stack)
                    path.endsWith("_ring") || path.endsWith("_necklace") -> jewelry(stack, path)
                }
            }
        }

        private fun compound(finish: Finish) {
            line("short.treatment_" + finish.key, STAGE)
            val effect = FinishRules.effect(FinishStep(finish, 1), TemperAndTang.config.balance())
            for ((key, value) in listOf("damage" to effect.damage, "speed" to effect.speed,
                "durability" to effect.durability)) {
                if (value != 0.0) rows.add(WorkshopDescriptions.effects(listOf(key to value)))
            }
            if (finish == Finish.LIGHTENED) {
                val move = TemperAndTang.config.lightenedArmorSpeed.get()
                line("short.armor_bonus", MUTED, WorkshopDescriptions.effects(listOf("movement" to move)))
            }
        }

        private fun blueprint(stack: ItemStack) {
            val study = BlueprintStudies.id(stack)
            if (study.isEmpty()) {
                if (Blueprints.pattern(stack).isNotEmpty()) line("short.reusable", STAGE)
                return
            }
            val key = "blueprint." + study.replace(':','.').replace('/','.')
            rows.add(BlueprintStudies.title(study).tint(STAGE))
            line("study.use", BENEFIT)
            line("tooltip.study_cost")
            val hint = Component.translatableWithFallback("$key.tip", "")
            val source = com.bareminimumstudios.temperandtang.compat.TemplateLoot.description(study)
            if (hint.string.isEmpty() && source.string.isEmpty()) return
            if (details) {
                if (hint.string.isNotEmpty()) rows.add(hint.tint(QUANTITY))
                if (source.string.isNotEmpty()) line("study.found", MUTED, source)
            }
            expand()
        }

        private fun stone(stack: ItemStack) {
            val cut = Lapidary.read(stack) ?: return
            if (!cut.done) {
                line("tooltip.return_cut", STAGE)
                return
            }
            line("tooltip.clarity", if (cut.flaws == 0) BENEFIT else COST, cut.flaws)
            if (cut.masterCut) line("tooltip.master_cut", QUANTITY)
            val use = when (cut.stone) {
                "diamond", "amethyst", "quartz", "lapis", "emerald", "nacre", "coral", "prismarine" -> "tooltip.stone_" + cut.stone
                else -> "tooltip.cut_use"
            }
            line(use, MUTED)
            if (details) {
                line("tooltip.setting", MUTED, text("book.gem." + cut.stone, QUANTITY))
                line("tooltip.setting_rule")
                DiamondCut.fromStone(stack)?.let { cutStats(it, "performance") }
            }
            expand()
        }

        private fun jewelry(stack: ItemStack, path: String) {
            val kind = path.substringAfterLast('_')
            val mark = Craftsmanship.root(stack)
            val active = jewelryModifiers(stack).any { it.id() == TemperAndTang.id("$kind/gem") }
            if (!active) line("tooltip.no_bonus")
            val maker = mark.stringOrEmpty("jeweler")
            if (maker.isNotBlank()) line("jewel.maker", MUTED, Component.literal(maker).tint(QUANTITY))
            val level = mark.intOrZero("jewelry_level")
            if (details && level > 0) line("tooltip.jeweler_level", MUTED, WorkshopText.number(level))
            if (details && !active) line("tooltip.jewel_rule")
            if (!active || level > 0) expand()
        }

        fun equipment(stack: ItemStack) {
            BowCraft.record(stack)?.let { data ->
                bowyer = true
                val quality = data.intOrZero("quality")
                val fitted = com.bareminimumstudios.temperandtang.smithing.BowFitting.entries.getOrNull(data.intOrZero("fittings")-1)
                val refit = data.intOrZero("refit") == 1
                if (details) {
                    line(if (refit) "bowyer.refit_grade" else "bowyer.grade", STAGE, quality, data.intOrZero("level"))
                } else {
                    line(if (refit) "meter.refit" else "bowyer.summary", STAGE, quality, Component.literal("[Shift]").tint(MUTED))
                }
                val tier = TraitTier.entries.firstOrNull { it.key == data.stringOrEmpty("trait") }
                if (tier != null && tier != TraitTier.STANDARD) {
                    line("short.trait", MUTED, text("trait.band", tier.color,
                        text("tier." + tier.key, tier.color), text("bowtrait." + tier.key, tier.color)))
                    if (details) {
                        val haste = data.intOrZero("trait_haste")
                        val velocity = data.intOrZero("trait_velocity")
                        if (haste > 0) line("bowtrait.haste", BENEFIT, haste)
                        if (velocity > 0) line("bowtrait.velocity", BENEFIT, velocity)
                    }
                }
                if (fitted != null && data.contains("fit_score")) {
                    line("bowyer.fit_line", STAGE, fitted.label, data.intOrZero("fit_score"))
                }
                val maker = data.stringOrEmpty("maker")
                if (maker.isNotBlank()) line(if (refit) "meter.refitter" else "jewel.maker", MUTED, Component.literal(maker).tint(QUANTITY))
                if (details) {
                    if (data.contains("damage")) line("bowyer.damage_line",BENEFIT,BowCraft.points(data.intOrZero("damage")),
                        BowCraft.points(data.intOrZero("gain")))
                    BowCraft.next(stack)?.let { step ->
                        line("bowyer.next_fitting", STAGE, step.label, step.level, step.skill)
                    }
                    if (stack.isDamaged) line("bowyer.repair_tip",STAGE)
                    BowCraft.weakest(data)?.let { line("bowyer.rework_tip",STAGE,it.label,BowCraft.fittedScore(data,it)) }
                    if (data.contains("cut_grade")) line("bowyer.diamond_grade",STAGE,data.intOrZero("cut_grade"))
                    if (!data.contains("fit_score")) fitted?.let {
                        line("bowyer.fitted", STAGE, Component.translatable("temperandtang.bowyer.fit." + it.name.lowercase()))
                    }
                    line("bowyer.perks", BENEFIT, data.intOrZero("accuracy"), data.intOrZero("extra"))
                }
            }
            val level = Minecraft.getInstance().level ?: return
            val blank = ThermalState.blank(stack)
            val mark = Craftsmanship.root(stack)
            val thermal = mark.compoundOrEmpty("thermal")
            val ticks = thermal.longOrZero("hot_until") - level.gameTime
            if (ticks > 0) {
                line("short.hot_item", if (ticks <= 200) COST else EMBER, (ticks + 19) / 20)
                if (blank) line("short.unquenched", QUANTITY)
                if (TemperAndTang.config.thermalEnabled.get() && Minecraft.getInstance().player?.let { HotMetalHandling.equipped(it) } != true)
                    line("short.equip_tongs")
            } else if (blank) line("tooltip.cold", EMBER)
            val shown = if (blank) decodeStack(level.registryAccess(), thermal.compoundOrEmpty("weapon")) else stack
            if (shown.isEmpty) return
            if (blank) line("tooltip.workpiece", MUTED, shown.hoverName.copy().withStyle { it.withColor(QUANTITY) })
            val data = if (blank) Craftsmanship.root(shown) else mark
            val craft = data.compoundOrEmpty("craftsmanship")
            val grade = CraftGrade.parse(craft.stringOrEmpty("grade"))
            val material = ForgeMaterial.parse(data.stringOrEmpty("material"))
            val trait = ForgeTrait.parse(data.stringOrEmpty("trait"))
            val finishes = FinishProfile.read(data)
            val edge = if (data.contains("mining_edge")) MiningEdge.read(shown) else null
            val diamond = DiamondCut.recorded(data)
            hasFinishes = finishes.isNotEmpty()
            if (grade == null && material == ForgeMaterial.NEUTRAL && trait == ForgeTrait.NONE &&
                !hasFinishes && edge == null && diamond == null) {
                if (details && !blank && rows.isEmpty() && GearSupport.supported(stack)) line("craft.unworked")
                return
            }
            if (!details && blank) {
                val maker = craft.stringOrEmpty("maker")
                if (maker.isNotBlank()) line("jewel.maker", MUTED, Component.literal(maker).tint(QUANTITY))
                expand()
                return
            }
            if (grade != null) rows.add(WorkshopText.craftsmanship(grade))
            val metal = if (material != ForgeMaterial.NEUTRAL) text("material.name." + material.key, QUANTITY) else null
            val quality = when {
                trait == ForgeTrait.NONE -> null
                trait.tier == TraitTier.STANDARD -> text("trait." + trait.key, STAGE)
                else -> text("trait.band", trait.tier.color, text("tier." + trait.tier.key, trait.tier.color),
                    text("trait." + trait.key, trait.tier.color))
            }
            if (!details && metal != null && quality != null) line("tooltip.pair", MUTED, metal, quality)
            else {
                if (metal != null) {
                    line("short.material", MUTED, metal)
                    if (details && material != ForgeMaterial.IRON)
                        rows.add(WorkshopDescriptions.materialEffects(shown, material))
                }
                if (quality != null) {
                    line("short.trait", MUTED, quality)
                    if (details) rows.add(WorkshopDescriptions.traitEffects(shown, trait))
                }
            }
            for (entry in finishes) {
                val finish = entry.finish
                val name = text("finish_name." + finish.key, QUANTITY).append(FinishStep(finish, entry.rank).numeral)
                if (!details) rows.add(name)
                else {
                    line("tooltip.finish", MUTED, name, text("slot." + finish.slot.key, MUTED))
                    val benefit = when {
                        finish == Finish.LIGHTENED && GearSupport.armor(shown) -> "tooltip.armor_lightened"
                        finish == Finish.KEEN && entry.rank == 1 -> "book.starter_keen"
                        else -> "finish_benefit." + finish.key
                    }
                    line(benefit)
                    if (!finish.specialized) line("tooltip.finish_score", MUTED, WorkshopDescriptions.score(entry.accuracy))
                }
            }
            if (edge != null) {
                val label = Component.translatable(edge.translation)
                if (MiningEdge.active(shown) == null) line("edge.inactive", MUTED, label)
                else {
                    rows.add(label.tint(QUANTITY))
                    if (details) line(if (edge == MiningEdge.DELICATE) "edge.intact" else "edge.yield")
                }
            }
            if (diamond != null) {
                line("cut.grade", QUANTITY, diamond.grade)
                if (details) cutStats(diamond, when (CraftTraits.family(shown)) {
                    ForgeFamily.ARMOR -> "armor"
                    ForgeFamily.TOOL -> "mining"
                    else -> "damage"
                })
            }
            if (details && GearSupport.ranged(shown) && (grade != null || hasFinishes))
                rows.add(WorkshopDescriptions.ranged(shown))
            if (grade != null && !details) {
                val name = craft.stringOrEmpty("maker")
                if (name.isNotBlank()) line("jewel.maker", MUTED, Component.literal(name).tint(QUANTITY))
            }
            if (details && grade != null) {
                val maker = craft.stringOrEmpty("maker")
                val mastery = craft.intOrZero(if (craft.contains("original_mastery")) "original_mastery" else "mastery")
                if (craft.contains("accuracy")) line("craft.item_accuracy", MUTED, WorkshopText.number(craft.intOrZero("accuracy") / 10.0))
                if (maker.isNotBlank()) line("craft.maker", MUTED, Component.literal(maker).tint(QUANTITY), mastery)
                val reforger = craft.stringOrEmpty("reforged_by")
                if (reforger.isNotBlank()) line("craft.reforged_by", MUTED, Component.literal(reforger).tint(QUANTITY))
            }
            if (!bowyer) expand()
        }

        private fun cutStats(cut: DiamondCut, stat: String) {
            if (cut.grade == 3) {
                line("tooltip.diamond_neutral")
                return
            }
            val sign = if (cut.grade > 3) "+" else ""
            val performance = (cut.performance * 100).toString().removeSuffix(".0")
            line("cut.stats", if (cut.grade > 3) BENEFIT else COST, sign + cut.durabilityPercent,
                sign + performance, text("cut.$stat", MUTED))
        }
    }
}

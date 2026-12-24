package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.smithing.BlueprintStudies
import com.bareminimumstudios.temperandtang.platform.workshopShiftDown

import com.bareminimumstudios.temperandtang.platform.decodeStack

import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.longOrZero
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty

import com.bareminimumstudios.temperandtang.smithing.*
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.TranslatableContents
import net.minecraft.world.item.ItemStack

object ThermalTooltips {
    fun append(stack:ItemStack,lines:MutableList<Component>,details:Boolean=workshopShiftDown()) {
        // Replace only our legacy lore display; leave foreign lore and saved components intact.
        lines.removeAll {(it.contents as? TranslatableContents)?.key?.startsWith("temperandtang.finish.")==true}
        val level=Minecraft.getInstance().level?:return
        val hot = ThermalState.hot(stack,level)
        val blank = ThermalState.blank(stack)
        if (hot) {
            val seconds=((ThermalState.data(stack).longOrZero("hot_until")-level.gameTime+19)/20).coerceAtLeast(0)
            lines.add(WorkshopText.style(Component.translatable("temperandtang.short.hot_item",WorkshopText.number(seconds)),WorkshopText.STAGE))
        }
        if (blank) {
            val next = if (hot) "unquenched" else "reheat_blank"
            lines.add(Component.translatable("temperandtang.short.$next").tint(WorkshopText.QUANTITY))
        }
        if (hot) lines.add(Component.translatable("temperandtang.short.equip_tongs").tint(WorkshopText.MUTED))
        if(blank && !details){lines.add(WorkshopText.style(Component.translatable("temperandtang.short.shift",WorkshopText.style(Component.literal("SHIFT"),WorkshopText.STAGE)),WorkshopText.MUTED));return}
        val shown=if(blank)decodeStack(level.registryAccess(),ThermalState.data(stack).compoundOrEmpty("weapon"))else stack
        val grade=Craftsmanship.grade(shown)
        if(grade!=null) {
            lines.add(WorkshopText.craftsmanship(grade))
        }else if(GearSupport.supported(stack))lines.add(Component.translatable("temperandtang.craft.unworked").tint(WorkshopText.MUTED))
        val mark = Craftsmanship.root(shown)
        for (entry in FinishProfile.read(mark)) {
            val name = WorkshopText.style(Component.translatable("temperandtang.finish_name." + entry.finish.key).append(FinishStep(entry.finish, entry.rank).numeral), WorkshopText.QUANTITY)
            val description = if (details) Component.translatable("temperandtang.finish_benefit." + entry.finish.key)
                else Component.translatable("temperandtang.slot." + entry.finish.slot.key)
            lines.add(WorkshopText.style(Component.translatable("temperandtang.tooltip.finish", name, description), WorkshopText.MUTED))
        }
        val installed = DiamondCut.recorded(mark)
        val jeweler = mark.stringOrEmpty("jeweler")
        if (jeweler.isNotEmpty()) {
            lines.add(WorkshopText.style(Component.translatable("temperandtang.jewel.maker", jeweler), WorkshopText.MUTED))
        }
        val cut = installed ?: DiamondCut.fromStone(shown)
        if (cut != null) {
            val tone = when {
                cut.grade > 3 -> WorkshopText.BENEFIT
                cut.grade < 3 -> WorkshopText.COST
                else -> WorkshopText.QUANTITY
            }
            // Loose stones already show their grade in the item name.
            if (installed != null) lines.add(WorkshopText.style(
                Component.translatable("temperandtang.cut.grade", cut.grade), tone))
            if (details || installed == null) {
                val stat = if (installed == null) "performance" else when (CraftTraits.family(shown)) {
                    ForgeFamily.ARMOR -> "armor"
                    ForgeFamily.TOOL -> "mining"
                    else -> "damage"
                }
                val sign = if (cut.grade > 3) "+" else ""
                val performance = (cut.performance * 100).toString().removeSuffix(".0")
                lines.add(WorkshopText.style(Component.translatable("temperandtang.cut.stats",
                    sign + cut.durabilityPercent, sign + performance, Component.translatable("temperandtang.cut." + stat)), tone))
            }
        }
        MiningEdge.read(shown)?.let { edge ->
            val enabled = MiningEdge.active(shown) != null
            val label = Component.translatable(edge.translation)
            lines.add(WorkshopText.style(if (enabled) label else Component.translatable("temperandtang.edge.inactive", label),
                if (enabled) WorkshopText.QUANTITY else WorkshopText.MUTED))
            if (details && enabled) lines.add(WorkshopText.style(Component.translatable(
                "temperandtang.edge." + if (edge == MiningEdge.DELICATE) "intact" else "yield"), WorkshopText.MUTED))
        }
        val material=CraftMaterials.recorded(shown)
        if(material!=ForgeMaterial.NEUTRAL)lines.add(if(details)WorkshopDescriptions.material(shown)else WorkshopText.style(Component.translatable("temperandtang.short.material",WorkshopText.style(Component.translatable("temperandtang.material.name."+material.key),WorkshopText.QUANTITY)),WorkshopText.MUTED))
        val trait=CraftTraits.recorded(shown)
        if(trait!=ForgeTrait.NONE)lines.add(if(details)WorkshopDescriptions.trait(shown)else WorkshopText.style(Component.translatable("temperandtang.short.trait",WorkshopText.style(Component.translatable("temperandtang.trait."+trait.key),WorkshopText.STAGE)),WorkshopText.MUTED))
        if(details && GearSupport.ranged(shown) && (grade!=null || Craftsmanship.root(shown).contains("finish")))lines.add(WorkshopDescriptions.ranged(shown))
        if(details && grade!=null) {
            val craft=Craftsmanship.data(shown)
            lines.add(Component.translatable("temperandtang.craft.item_accuracy",craft.intOrZero("accuracy")/10).tint(WorkshopText.MUTED))
            lines.add(Component.translatable("temperandtang.craft.maker",craft.stringOrEmpty("maker"),craft.intOrZero(if (craft.contains("original_mastery")) "original_mastery" else "mastery")).tint(WorkshopText.MUTED))
            val reforger = craft.stringOrEmpty("reforged_by")
            if (reforger.isNotBlank()) lines.add(Component.translatable("temperandtang.craft.reforged_by", reforger).tint(WorkshopText.MUTED))
        }
        val study = BlueprintStudies.id(stack)
        if (study.isNotEmpty()) {
            val key = "blueprint." + study.replace(':','.').replace('/','.')
            lines.add(BlueprintStudies.title(study).tint(WorkshopText.STAGE))
            val hint = Component.translatableWithFallback("$key.tip", "")
            if (hint.string.isNotEmpty()) lines.add(hint.tint(WorkshopText.BENEFIT))
            lines.add(Component.translatable("temperandtang.study.use").tint(WorkshopText.MUTED))
            if (details) {
                val source = Component.translatableWithFallback("$key.source", "")
                if (source.string.isNotEmpty()) lines.add(Component.translatable("temperandtang.study.found", source).tint(WorkshopText.MUTED))
            }
            if (details && !study.startsWith("temperandtang:")) lines.add(Component.literal(study).tint(WorkshopText.MUTED))
        } else if(Blueprints.filled(stack)) {
            lines.add(Component.translatable("temperandtang.short.reusable").tint(WorkshopText.MUTED))
            if(details)lines.add(Component.literal(Blueprints.pattern(stack)).tint(WorkshopText.MUTED))
        }
        if(!details && (grade!=null || material!=ForgeMaterial.NEUTRAL || trait!=ForgeTrait.NONE))lines.add(WorkshopText.style(Component.translatable("temperandtang.short.shift",WorkshopText.style(Component.literal("SHIFT"),WorkshopText.STAGE)),WorkshopText.MUTED))
    }
}

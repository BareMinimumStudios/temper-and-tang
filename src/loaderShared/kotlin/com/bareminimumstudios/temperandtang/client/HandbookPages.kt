package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.smithing.BlueprintStudies
import com.bareminimumstudios.temperandtang.compat.TemplateLoot
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.bareminimumstudios.temperandtang.platform.booleanOrFalse
import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.decodeStack
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.itemById
import com.bareminimumstudios.temperandtang.platform.listOrEmpty
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import com.bareminimumstudios.temperandtang.smithing.PatternSearch
import com.bareminimumstudios.temperandtang.smithing.RangedCraftsmanship
import com.bareminimumstudios.temperandtang.smithing.Finish
import com.bareminimumstudios.temperandtang.smithing.Maintenance
import com.bareminimumstudios.temperandtang.smithing.ForgeMaterial
import com.bareminimumstudios.temperandtang.smithing.FinishStep
import com.bareminimumstudios.temperandtang.smithing.WeaponFinishes
import com.bareminimumstudios.temperandtang.smithing.MiningEdge
import com.bareminimumstudios.temperandtang.station.FinishingStation
import com.bareminimumstudios.temperandtang.station.JewelerStation
import com.bareminimumstudios.temperandtang.station.BowyerStation
import com.bareminimumstudios.temperandtang.station.ThermalStations
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.client.Minecraft
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import com.bareminimumstudios.temperandtang.smithing.BowFitting
import com.bareminimumstudios.temperandtang.smithing.BowCraft

internal fun phrase(key: String, vararg args: Any) =
    Component.translatable("temperandtang.$key", *args).string

internal data class BookInput(val items: List<Item>, val count: Int = 1, val minGrade: Int = 0, val fitting: BowFitting? = null) {
    constructor(item: Item, minGrade: Int = 0) : this(listOf(item), 1, minGrade)
}

/** Snapshot counts once per tick so both sides of a page turn use the same inventory. */
internal class BookStock {
    private val ready = mutableMapOf<Pair<Item,BowFitting>,Int>()
    fun addWeapon(stack: ItemStack, step: BowFitting) {
        val key = (if (stack.item is net.minecraft.world.item.CrossbowItem) Items.CROSSBOW else Items.BOW) to step
        ready[key] = (ready[key] ?: 0) + 1
    }
    private val totals = mutableMapOf<Item, Int>()
    private val grades = mutableMapOf<Item, IntArray>()

    fun add(stack: ItemStack, checkCut: Boolean, item: Item = stack.item) {
        if (stack.isEmpty) return
        totals[item] = (totals[item] ?: 0) + stack.count
        if (!checkCut || !stack.has(DataComponents.CUSTOM_DATA)) return
        val cut = Lapidary.read(stack)?.takeIf { it.done } ?: return
        val stone = TemperContent.item("cut_" + cut.stone)
        val counts = grades.getOrPut(stone) { IntArray(6) }
        for (grade in 1..cut.grade) counts[grade] += stack.count
    }

    fun count(item: Item, slot: BookInput): Int = slot.fitting?.let { ready[item to it] ?: 0 }
        ?: count(item,slot.minGrade)
    fun count(item: Item, minGrade: Int): Int =
        if (minGrade == 0) totals[item] ?: 0 else grades[item]?.get(minGrade) ?: 0
}

internal class BookPage(
    val id: String, val result: ItemStack, val inputs: List<BookInput?>,
    val hint: String, val note: String = "", val pattern: Boolean = false,
    val name: String = result.hoverName.string, val rank: Int = 0,
    val columns: Int = if (inputs.size == 9) 3 else inputs.size.coerceAtLeast(1),
    val technique: String = "", val study: String = "", val scribeLevel: Int? = null
) {
    val search = PatternSearch(name, id, inputs.filterNotNull().flatMap { it.items }
        .distinct().joinToString(" ") { it.defaultInstance.hoverName.string } + " " + note + " " + technique + " " + study)
}

internal object HandbookPages {
    fun stock(view: StationView, station: String): BookStock {
        val counts = BookStock()
        val checkCut = station == "bowyers_bench" || station == "finishing_anvil" || station == "lapidary_bench"
        fun add(stack: ItemStack) {
            if (stack.isEmpty) return
            if (station == "bowyers_bench") BowCraft.next(stack)?.let { counts.addWeapon(stack,it) }
            val icon = when (station) {
                "bowyers_bench" -> BowyerStation.guideItem(stack)
                "lapidary_bench" -> Lapidary.guideItem(stack)
                "finishing_anvil" -> Maintenance.stock(stack)?.let(Maintenance::sample)
                    ?: stack.item.takeIf { FinishingStation.acceptsMaterial(stack) }
                else -> stack.item
            }
            if (icon != null) counts.add(stack, checkCut, icon)
        }
        Minecraft.getInstance().player?.inventory?.let { inventory ->
            for (i in 0 until inventory.containerSize) add(inventory.getItem(i))
        }
        Minecraft.getInstance().player?.containerMenu?.carried?.let(::add)
        val state = view.state()
        when (station) {
            "shaping_anvil" -> for (i in 0..8) add(state.getItem(ThermalStations.grid(i)))
            "finishing_anvil" -> add(state.getItem(FinishingStation.MATERIAL))
            "bowyers_bench" -> BowyerStation.inputs.forEach { add(state.getItem(it)) }
            "lapidary_bench" -> {
                add(state.getItem(JewelerStation.stone))
                add(state.getItem(JewelerStation.ingot))
            }
            "quenching_trough" -> add(state.getItem(ThermalStations.STOCK))
            else -> {
                add(state.getItem(ThermalStations.STOCK))
                add(state.getItem(ThermalStations.ADDITIVE))
            }
        }
        return counts
    }

    fun read(view: StationView, data: CompoundTag): List<BookPage> = buildList {
        val station = view.type().id().path
        fun item(id: String) = TemperContent.item(id)
        fun discovery(id: String, hint: String): String {
            if (id.isEmpty()) return hint
            val source = TemplateLoot.description(id).string
            return phrase("study.need", BlueprintStudies.title(id)) + if (source.isEmpty()) "" else "\n" + source
        }
        fun page(id: String, icon: Item, inputs: List<Item>, text: String, note: String = "",
                 title: String = icon.defaultInstance.hoverName.string, rank: Int = 0, minGrade: Int = 0) {
            add(BookPage(id, ItemStack(icon), inputs.mapIndexed { i, input -> BookInput(input, if (i == 0) minGrade else 0) }, text, note, name = title, rank = rank))
        }
        when (station) {
            "charcoal_hearth" -> page("heat", Items.IRON_INGOT, listOf(Items.IRON_INGOT),
                phrase("book.heat"), title = phrase("book.metal"))
            "quenching_trough" -> {
                page("pail", item("water_pail"), listOf(item("water_pail")), phrase("book.pail"))
                page("bucket", Items.WATER_BUCKET, listOf(Items.WATER_BUCKET), phrase("book.bucket"))
                page("dip", item("unquenched_weapon"), listOf(item("unquenched_weapon")), phrase("book.dip"))
            }
            "finishing_anvil" -> {
                val state = view.state()
                val gear = state.getItem(FinishingStation.WEAPON)
                val locks = state.data().compoundOrEmpty("study_locks")
                val trade = if (gear.isEmpty) null else FinishingStation.levelKey(gear)
                val level = trade?.let { phrase("book.trade", phrase("trade.$it"), state.getControl(it).toInt()) }
                for (finish in Finish.entries) {
                    val supply = WeaponFinishes.supply(finish)
                    val rework = state.getControl("rework") > 0f && WeaponFinishes.ingredient(state.getItem(FinishingStation.MATERIAL)) == finish
                    val next = WeaponFinishes.step(gear, finish, rework)
                    val step = next ?: FinishStep(finish, finish.ranks)
                    val lock = locks.stringOrEmpty(finish.key)
                    val grade = step.quality
                    val slot = phrase("slot." + finish.slot.key)
                    val target = phrase("book.gear." + when (finish) {
                        Finish.TEMPERED -> "any"
                        Finish.KEEN, Finish.WEIGHTED -> "weapon"
                        Finish.LIGHTENED -> "grip"
                        Finish.OPTIMIZED -> "tool"
                        Finish.PLATED, Finish.REFRACTORY_LINING, Finish.SHOCK_PADDING,
                        Finish.ANGLED_PLATING, Finish.SPIKED_PLATING -> "armor"
                        Finish.CUSHIONED, Finish.HYDRODYNAMIC_FINS, Finish.INSULATED_SOLES,
                        Finish.REINFORCED_TREADS -> "boots"
                        Finish.PRECISION_DRESSING, Finish.HARDENED_POINT -> "melee"
                        Finish.BEVELED_EDGE -> "sword"
                        Finish.DIVING_APPARATUS, Finish.DIVERS_VISOR -> "helmet"
                        Finish.SILENT_STITCHING -> "leggings"
                        Finish.REBOUND_HEAD -> "mace"
                        Finish.RATCHET_LOCK -> "crossbow"
                    })
                    val minimum = when {
                        step.bowQuality > 0 && (gear.isEmpty || BowCraft.record(gear) != null || !WeaponFinishes.fits(gear, finish)) ->
                            phrase("book.lock_quality", step.bowQuality)
                        grade != null -> phrase("book.grade." + grade.key)
                        else -> null
                    }
                    val note = when {
                        next == null -> phrase("short.finish_maxed")
                        !gear.isEmpty && !WeaponFinishes.fits(gear, finish) -> phrase("book.unsuitable")
                        rework -> phrase("short.beat_score", target, WorkshopDescriptions.score(requireNotNull(WeaponFinishes.reworkable(gear, finish)).accuracy))
                        step.starter -> phrase("book.starter", target, step.accuracy)
                        else -> listOfNotNull(target, minimum?.let { phrase("book.rank", step.level, step.accuracy) },
                            minimum).joinToString("\n")
                    }
                    val hint = when {
                        finish == Finish.KEEN && step.starter -> phrase("book.starter_keen")
                        finish == Finish.INSULATED_SOLES || finish == Finish.REINFORCED_TREADS ||
                            finish == Finish.REBOUND_HEAD || finish == Finish.RATCHET_LOCK -> phrase("book.detail." + finish.key)
                        step.gemGrade > 0 && finish.specialized -> phrase("book.gem_rank", step.gemGrade, phrase("finish_benefit." + finish.key))
                        finish == Finish.OPTIMIZED -> phrase("book.lapis", step.rank)
                        finish == Finish.LIGHTENED && trade == "armor_level" -> phrase("book.light_armor")
                        else -> phrase("finish_benefit." + finish.key)
                    }
                    val effect = when {
                        finish == Finish.KEEN && step.starter -> phrase("book.starter_keen")
                        finish == Finish.RATCHET_LOCK -> phrase("book.effect.ratchet_lock", RangedCraftsmanship.chargeReductionPercent(step.rank))
                        finish == Finish.LIGHTENED && trade == "armor_level" -> phrase("book.effect.light_armor")
                        else -> phrase("book.effect." + finish.key)
                    }
                    val detail = listOfNotNull("$target · $slot", hint, level).joinToString("\n")
                    add(BookPage(finish.key, supply, listOf(BookInput(supply.item, step.gemGrade)), effect, note,
                        name = phrase("finish_name." + finish.key) + step.numeral, technique = detail,
                        study = discovery(lock, "")))
                }
                val material = Maintenance.material(gear).takeIf { it != ForgeMaterial.NEUTRAL } ?: ForgeMaterial.IRON
                val stock = Maintenance.sample(material)
                page("mend", stock, listOf(stock), phrase("book.mend_hint"), title = phrase("book.mend"))
                page("sharpen", Items.FLINT, listOf(Items.FLINT), phrase("book.sharpen_hint"), title = phrase("book.sharpen"))
                val oil = itemById(ResourceLocation.fromNamespaceAndPath("rootandremedy", "pressed_oil"))
                if (oil != Items.AIR) page("pressed_oil", oil, listOf(oil), phrase("book.oil_hint"))
                for (edge in MiningEdge.entries) {
                    val stone = item("cut_" + edge.gem)
                    val effect = phrase("edge." + if (edge == MiningEdge.DELICATE) "intact" else "yield")
                    add(BookPage(edge.key, ItemStack(stone), listOf(BookInput(stone, edge.grade)), effect,
                        phrase("edge.needs", edge.tools, edge.grade, edge.accuracy),
                        name = phrase("edge." + edge.key), rank = edge.yieldLevel,
                        technique = phrase("book.gear.tool") + " · " + phrase("slot.geometry") + "\n" + effect,
                        study = discovery(locks.stringOrEmpty(edge.key), "")))
                }
            }
            "bowyers_bench" -> {
                // Match the two pairs of pads as seen from the bench camera.
                val sticks = BookInput(listOf(Items.STICK), 3)
                add(BookPage("bow", ItemStack(Items.BOW),
                    listOf(sticks, null, BookInput(listOf(Items.STRING), 3), null),
                    phrase("bowyer.shape"), phrase("bowyer.reward"), columns = 2))
                add(BookPage("crossbow", ItemStack(Items.CROSSBOW),
                    listOf(sticks, BookInput(Items.IRON_INGOT), BookInput(listOf(Items.STRING), 2), BookInput(Items.TRIPWIRE_HOOK)),
                    phrase("bowyer.stock"), phrase("bowyer.assemble"), columns = 2))
                for (frame in com.bareminimumstudios.temperandtang.smithing.BowPattern.entries) {
                    add(BookPage(frame.key, frame.create(),
                        listOf(BookInput(listOf(Items.STICK),frame.sticks),BookInput(listOf(frame.material),frame.fittings),
                            BookInput(listOf(Items.STRING),frame.thread),if (frame.crossbow) BookInput(Items.TRIPWIRE_HOOK) else null),
                        phrase("bowyer.needs",frame.level), phrase("bowyer." + frame.key + "_use"), columns = 2))
                }
                for (step in BowFitting.entries) {
                    add(BookPage(step.id, ItemStack(step.material),
                        listOf(BookInput(listOf(Items.BOW,Items.CROSSBOW), fitting = step),
                            BookInput(step.material, if (step == BowFitting.DIAMOND) 1 else 0), BookInput(Items.STRING),null),
                        phrase("bowyer.fit_level", step.level, step.skill), phrase("bowyer." + step.id + "_use"),
                        name = phrase("bowyer." + step.id), columns = 2))
                }
                for ((id, material) in listOf("restring" to null, "improve" to Items.LEATHER, "recut" to BowFitting.DIAMOND.material)) {
                    add(BookPage(id, ItemStack(material ?: Items.STRING),
                        listOf(BookInput(listOf(Items.BOW, Items.CROSSBOW)), material?.let { BookInput(it, if (id=="recut") 2 else 0) },
                            BookInput(Items.STRING), null),
                        phrase("bowyer.info_" + id), phrase("bowyer.tip_" + id),
                        name = phrase("bowyer.title_" + id), columns = 2))
                }
                val wax = itemById(ResourceLocation.fromNamespaceAndPath("rootandremedy", "beeswax"))
                if (wax != Items.AIR) add(BookPage("waxed_restring", ItemStack(wax),
                    listOf(BookInput(listOf(Items.BOW, Items.CROSSBOW)), BookInput(wax), BookInput(Items.STRING), null),
                    phrase("bowyer.info_restring"), phrase("book.wax_hint"), name = phrase("book.wax"), columns = 2))
                add(BookPage("refine", ItemStack(Items.LEATHER),
                    listOf(BookInput(listOf(Items.BOW, Items.CROSSBOW)), BookInput(Items.LEATHER), BookInput(Items.STRING), null),
                    phrase("bowyer.rework"), phrase("bowyer.once"), name = phrase("bowyer.refit"), columns = 2))
                if (com.bareminimumstudios.temperandtang.TemperAndTang.config.bowyerArrows.get())
                    add(BookPage("arrows", ItemStack(Items.ARROW, 4),
                        listOf(BookInput(Items.STICK), BookInput(Items.FLINT), BookInput(Items.FEATHER), null),
                        phrase("bowyer.fletch"), phrase("bowyer.batch"), columns = 2))
            }
            "lapidary_bench" -> {
                val gems = Lapidary.inputs
                for ((gem, raw) in gems) {
                    val hint = when (gem) {
                        "coral", "amber", "nacre" -> phrase("book.prepare.$gem")
                        else -> phrase("book.stone")
                    }
                    page(gem, item("cut_$gem"), listOf(raw), hint, phrase("book.gem_perk", phrase("book.gem.$gem")))
                }
                val metals = Lapidary.metalSamples
                for ((style, level) in listOf("solitaire" to 1, "inlaid" to 5, "masterwork" to 10))
                    for (gem in gems.keys) for ((metal, ingot) in metals) for (kind in listOf("ring", "necklace")) {
                        val id = "${style}_${metal}_${gem}_$kind"
                        page(id, item(id), listOf(item("cut_$gem"), ingot), phrase("book.$style"), phrase("book.setting", level), minGrade = 1)
                    }
            }
            "shaping_anvil" -> if (data.isEmpty) page("repair", item("smithing_flux"), listOf(item("smithing_flux")),
                phrase("book.repair"), title = phrase("book.reforge"))
        }
        val shaping = station == "shaping_anvil"
        val scribeLevel = if (data.contains("scribe_level")) data.intOrZero("scribe_level")
            else com.bareminimumstudios.temperandtang.TemperAndTang.config.blueprintMastery.get()
        val selectable = shaping && !data.booleanOrFalse("read_only")
        val refining = mutableMapOf<Item, MutableList<Item>>()
        val ores = mutableMapOf<Item, BookPage>()
        for (value in data.listOrEmpty("patterns")) {
            val row = value as? CompoundTag ?: continue
            val output = decodeStack(view.level().registryAccess(), row.compoundOrEmpty("result"))
            if (output.isEmpty) continue
            val grid = row.stringOrEmpty("ingredients").split(' ').map { token ->
                if (token == "-") return@map null
                val count = token.substringBefore('*').toIntOrNull() ?: 1
                val options = token.substringAfter('*').split('|').mapNotNull(ResourceLocation::tryParse)
                    .map(::itemById).filterNot { it == Items.AIR }
                if (options.isEmpty()) null else BookInput(options, count)
            }
            val hint = when {
                row.booleanOrFalse("refining") -> "precision"
                shaping -> "shape"
                station == "charcoal_hearth" -> "refine"
                else -> "alloy"
            }
            val blueprint = shaping && row.booleanOrFalse("blueprint")
            val note = when {
                row.stringOrEmpty("study").isNotEmpty() -> phrase("study.locked")
                blueprint -> phrase("book.sheet_level", scribeLevel)
                shaping -> phrase("book.hits", row.intOrZero("hits"))
                else -> ""
            }
            val instruction = if (blueprint) phrase("book.sheet_use") else phrase("book.$hint")
            val entry = BookPage(row.stringOrEmpty("id"), output, grid,
                discovery(row.stringOrEmpty("study"), instruction), note, selectable,
                scribeLevel = if (blueprint) scribeLevel else null)
            if (station == "charcoal_hearth" && output.count == 1 && grid.size == 1 &&
                ItemStack.isSameItemSameComponents(output, output.item.defaultInstance)) {
                ores.putIfAbsent(output.item, entry)
                refining.getOrPut(output.item) { mutableListOf() }.addAll(grid.first()?.items.orEmpty())
            } else add(entry)
        }
        // Multiple ore variants can smelt into the same ingot. Show a single page with alternatives.
        for ((metal, entry) in ores) {
            val variants = refining.getValue(metal).distinct()
            if (variants.isNotEmpty()) add(BookPage("smelt:" + BuiltInRegistries.ITEM.getKey(metal), entry.result,
                listOf(BookInput(variants)), entry.hint))
        }
    }
}

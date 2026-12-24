package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.smithing.BlueprintStudies
import com.bareminimumstudios.temperandtang.TemperAndTang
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
import com.bareminimumstudios.temperandtang.smithing.Finish
import com.bareminimumstudios.temperandtang.smithing.Maintenance
import com.bareminimumstudios.temperandtang.smithing.ForgeMaterial
import com.bareminimumstudios.temperandtang.smithing.FinishStep
import com.bareminimumstudios.temperandtang.smithing.WeaponFinishes
import com.bareminimumstudios.temperandtang.smithing.MiningEdge
import com.bareminimumstudios.temperandtang.station.FinishingStation
import com.bareminimumstudios.temperandtang.station.JewelerStation
import com.bareminimumstudios.temperandtang.station.ThermalStations
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.client.Minecraft
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

internal fun phrase(key: String, vararg args: Any) =
    Component.translatable("temperandtang.$key", *args).string

internal data class BookInput(val items: List<Item>, val count: Int = 1) {
    constructor(item: Item) : this(listOf(item))
}

internal class BookPage(
    val id: String, val result: ItemStack, val inputs: List<BookInput?>,
    val hint: String, val note: String = "", val pattern: Boolean = false,
    val name: String = result.hoverName.string, val rank: Int = 0
) {
    val search = PatternSearch(name, id, inputs.filterNotNull().flatMap { it.items }
        .distinct().joinToString(" ") { it.defaultInstance.hoverName.string } + " " + note)
}

internal object HandbookPages {
    fun stock(view: StationView, station: String): Map<Item, Int> {
        val counts = mutableMapOf<Item, Int>()
        fun add(stack: ItemStack) {
            if (!stack.isEmpty) counts[stack.item] = counts.getOrDefault(stack.item, 0) + stack.count
        }
        Minecraft.getInstance().player?.inventory?.let { inventory ->
            for (i in 0 until inventory.containerSize) add(inventory.getItem(i))
        }
        val state = view.state()
        when (station) {
            "shaping_anvil" -> for (i in 0..8) add(state.getItem(ThermalStations.grid(i)))
            "finishing_anvil" -> add(state.getItem(FinishingStation.MATERIAL))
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
            val key = "blueprint." + id.replace(':','.').replace('/','.') + ".source"
            val source = Component.translatableWithFallback(key, "").string
            return phrase("study.need", BlueprintStudies.title(id)) + if (source.isEmpty()) "" else "\n" + source
        }
        fun page(id: String, icon: Item, inputs: List<Item>, text: String, note: String = "",
                 title: String = icon.defaultInstance.hoverName.string, rank: Int = 0) {
            add(BookPage(id, ItemStack(icon), inputs.map { BookInput(it) }, text, note, name = title, rank = rank))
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
                    val next = WeaponFinishes.step(gear, finish)
                    val step = next ?: FinishStep(finish, finish.ranks)
                    val grade = step.quality
                    val slot = phrase("slot." + finish.slot.key)
                    val note = when {
                        next == null -> phrase("short.finish_maxed")
                        !gear.isEmpty && !WeaponFinishes.fits(gear, finish) -> phrase("book.unsuitable")
                        grade == null -> listOfNotNull(slot, level).joinToString("\n")
                        else -> listOfNotNull(level ?: slot, phrase("book.rank", step.level, step.accuracy),
                            phrase("book.grade." + grade.key)).joinToString("\n")
                    }
                    val hint = when {
                        finish == Finish.OPTIMIZED -> phrase("book.lapis", step.rank)
                        finish == Finish.LIGHTENED && trade == "armor_level" -> phrase("book.light_armor")
                        else -> phrase("finish_benefit." + finish.key)
                    }
                    add(BookPage(finish.key, supply, listOf(BookInput(supply.item)), discovery(locks.stringOrEmpty(finish.key), hint), note,
                        name = phrase("finish_name." + finish.key) + step.numeral))
                }
                val material = Maintenance.material(gear).takeIf { it != ForgeMaterial.NEUTRAL } ?: ForgeMaterial.IRON
                val stock = Maintenance.sample(material)
                page("mend", stock, listOf(stock), phrase("book.mend_hint"), title = phrase("book.mend"))
                page("sharpen", Items.FLINT, listOf(Items.FLINT), phrase("book.sharpen_hint"), title = phrase("book.sharpen"))
                for (edge in MiningEdge.entries) {
                    val stone = item("cut_" + edge.gem)
                    page(edge.key, stone, listOf(stone),
                        discovery(locks.stringOrEmpty(edge.key), phrase("edge." + if (edge == MiningEdge.DELICATE) "intact" else "yield")),
                        phrase("edge.needs", edge.tools, edge.grade, edge.accuracy), phrase("edge." + edge.key), edge.yieldLevel)
                }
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
                val metals = mapOf("bronze" to item("bronze_ingot"), "iron" to Items.IRON_INGOT,
                    "gold" to Items.GOLD_INGOT, "silver" to item("silver_ingot"), "netherite" to Items.NETHERITE_INGOT)
                for ((style, level) in listOf("solitaire" to 1, "inlaid" to 5, "masterwork" to 10))
                    for (gem in gems.keys) for ((metal, ingot) in metals) for (kind in listOf("ring", "necklace")) {
                        val id = "${style}_${metal}_${gem}_$kind"
                        page(id, item(id), listOf(item("cut_$gem"), ingot), phrase("book.$style"), phrase("book.setting", level))
                    }
            }
            "shaping_anvil" -> if (data.isEmpty) page("repair", item("smithing_flux"), listOf(item("smithing_flux")),
                phrase("book.repair"), title = phrase("book.reforge"))
        }
        val shaping = station == "shaping_anvil"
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
            val note = when {
                row.stringOrEmpty("study").isNotEmpty() -> phrase("study.locked")
                row.booleanOrFalse("blueprint") -> phrase("book.blueprint")
                shaping -> phrase("book.hits", row.intOrZero("hits"))
                else -> ""
            }
            val entry = BookPage(row.stringOrEmpty("id"), output, grid, discovery(row.stringOrEmpty("study"), phrase("book.$hint")), note, shaping)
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

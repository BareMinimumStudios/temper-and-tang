package com.bareminimumstudios.temperandtang.client

import net.minecraft.client.gui.Font
import net.minecraft.network.chat.Component
import net.minecraft.world.item.Item

/** Both leaves use the same paper coordinates as the picker. */
internal class HandbookLeaf(
    private val g: FolioPages, private val font: Font,
    private val stock: BookStock, private val pinned: String?
) {
    private companion object {
        const val INK = 0x482916
        const val MUTED = 0x60432D
        const val RED = 0x943D2D
        const val GREEN = 0x396346
        const val PAGE = PatternPicker.PAGE
    }

    private fun box(x: Int, y: Int, w: Int, h: Int, color: Int) =
        g.rect(x, y, w, h, color, if (w >= 17 && h >= 10) .24f else .48f)

    private fun text(value: String, x: Int, y: Int, color: Int = INK) =
        g.ink(Component.literal(value).visualOrderText, x, y, color or -0x1000000, false)

    private fun center(value: String, x: Int, y: Int, color: Int = INK) =
        text(value, x - font.width(value) / 2, y, color)

    private fun lines(value: String, y: Int, count: Int, color: Int, span: Int = 84): Int {
        val wrapped = font.split(Component.literal(value), span).take(count)
        wrapped.forEachIndexed { i, line ->
            g.ink(line, 163 - font.width(line) / 2, y + i * 10, color or -0x1000000, false)
        }
        return y + wrapped.size * 10
    }

    fun index(plans: List<BookPage>, selected: Int, query: String, searching: Boolean, hovering: Boolean) {
        val input = if (!searching && query.isEmpty()) phrase("book.quick") else query + if (searching) "_" else ""
        if (searching) box(14, 15, 81, 15, 0xFFF6D9)
        box(16, 30, 77, 1, if (searching) RED else 0xCBA875)
        text(font.plainSubstrByWidth(input, 67, true), 18, 19, if (searching) INK else MUTED)
        if (query.isNotEmpty()) text("x", 86, 19, RED)
        val start = selected / PAGE * PAGE
        for (i in 0 until PAGE) {
            val entry = plans.getOrNull(start + i) ?: break
            val x = 12 + i % 4 * 21
            val y = 37 + i / 4 * 21
            val focus = start + i == selected
            box(x, y, 20, 20, when {
                focus && hovering -> 0xDEB86B
                focus -> 0xEBC883
                else -> 0xF2E4C4
            })
            box(x, y+19, 20, 1, if(focus) 0x9E582A else 0xCDB485)
            if (focus) box(x, y, 20, 2, 0x875122)
            val inset = if (entry.rank > 0) 2 else 0
            g.icon(entry.result, x + 10 - inset, y + 10 - inset, 16f - inset)
            if (entry.rank > 0) {
                val edge = x + 17 - entry.rank * 2
                g.rect(edge, y + 12, entry.rank * 2 + 2, 7, INK, 1.9f)
                repeat(entry.rank) { n -> g.rect(edge + 1 + n * 2, y + 13, 1, 5, 0xFFF2CE, 2.2f) }
            }
            if (pinned == entry.id) g.rect(x + 15, y, 4, 6, RED, 2.1f)
        }
        if (start > 0) arrow(21, -1)
        if (start + PAGE < plans.size) arrow(87, 1)
        center(((start / PAGE) + 1).toString() + "/" + ((plans.size + PAGE - 1) / PAGE).coerceAtLeast(1), 54, 126)
    }

    private fun arrow(x: Int, direction: Int) {
        for (i in 0..3) box(x + direction * (i - 2), 126 + i, 1, 7 - 2 * i, INK)
    }

    fun recipe(page: BookPage?, u: Int, v: Int): Component? {
        g.rect(195, 8, 11, 19, 0x6E2B22, .2f)
        g.rect(196, 8, 9, 18, 0xA33E30, .35f)
        box(198, 8, 1, 17, 0xC56044)
        text("x", 198, 13, 0xFFEDC4)
        if (page == null) {
            lines(phrase("patterns.empty"), 42, 3, RED)
            return null
        }
        val name = if (page.result.count > 1) page.result.count.toString() + " × " + page.name else page.name
        val grid = page.inputs.size == 9
        val title = font.split(Component.literal(name), 74)
        val end = 16 + title.size.coerceAtMost(if (grid) 2 else 3) * 10
        title.take(if (grid) 2 else 3).forEachIndexed { i, line ->
            val mid = if (i == 0) 157 else 162
            g.ink(line, mid - font.width(line) / 2, 16 + 10 * i, INK or -0x1000000, false)
        }
        val baseY = end + 3
        val columns = page.columns
        val used = mutableMapOf<Item, Int>()
        // Keep the benefit visible even before the blueprint has been learned.
        val study = page.study.isNotEmpty()
        if (study) center(phrase("book.locked"), 175, baseY + 5, RED)
        val detailEnd = if (page.technique.isEmpty()) end else 123
        var detail: Component? = if (u in 120..202 && v in 11..detailEnd) {
            val info = Component.literal(name)
            if (page.technique.isNotEmpty()) info.append("\n" + page.technique)
            if (study) info.append(Component.literal("\n" + page.study).tint(WorkshopText.COST))
            info
        } else null
        if (page.scribeLevel != null) {
            val blank = com.bareminimumstudios.temperandtang.content.TemperContent.item("blank_blueprint")
            box(184, baseY, 19, 18, 0xE8D4A9)
            g.icon(blank.defaultInstance, 193, baseY + 9)
            center("B", 193, baseY + 21, RED)
            // The printed instructions and the sheet both explain how to make a pattern.
            val belowGrid = baseY + ((page.inputs.size + columns - 1) / columns) * 19
            if ((u in 184..203 && v in baseY..(baseY + 31)) ||
                (u in 121..204 && v in belowGrid until 124))
                detail = Component.translatable("temperandtang.book.sheet_help", page.scribeLevel)
        }
        page.inputs.forEachIndexed { i, slot ->
            val x = (if (page.scribeLevel != null) 151 else if (study) 144 else 163) - columns * 10 + i % columns * 20
            val y = baseY + i / columns * 19
            if (slot == null) {
                box(x, y, 19, 18, 0xE8D4A9)
                return@forEachIndexed
            }
            val item = slot.items.maxBy { stock.count(it, slot) - (used[it] ?: 0) }
            val need = (used[item] ?: 0) + slot.count
            used[item] = need
            val available = stock.count(item, slot)
            val missing = need > available
            box(x, y, 19, 17, if (missing) 0xF2D2B3 else 0xD8E0B5)
            box(x + 1, y + 17, 17, 1, if (missing) RED else GREEN)
            g.icon(item.defaultInstance, x + 9, y + 9)
            if (u in x until x + 19 && v in y until y + 18) {
                val names = slot.items.joinToString(" / ") { it.defaultInstance.hoverName.string }
                val choices = when (slot.minGrade) {
                    0, 1 -> names
                    5 -> phrase("jewel.grade", names, 5)
                    else -> phrase("book.minimum_cut", names, slot.minGrade)
                }
                val required = page.inputs.filterNotNull().sumOf { if (it.items == slot.items) it.count else 0 }
                // Individual grid cells can mix equivalent items. A stack in a single
                // alloy slot must still be large enough on its own.
                val have = if (slot.count == 1) slot.items.sumOf { stock.count(it, slot) } else available
                val tint = if (have >= required) WorkshopText.BENEFIT else WorkshopText.COST
                detail = Component.translatable("temperandtang.book.have", choices, WorkshopText.number(have).tint(tint),
                    Component.literal(required.toString()).tint(tint))
            }
            if (slot.count > 1) g.ink(Component.literal(slot.count.toString()).visualOrderText, x + 12, y + 10, 0xFFFFFF, true)
        }
        var y = baseY + ((page.inputs.size + columns - 1) / columns) * 19 + 2
        if (page.note.isNotEmpty()) y = lines(page.note, y, if (grid) 1 else 3, if (grid) RED else GREEN) + 1
        lines(page.hint, y, ((124 - y) / 10).coerceAtLeast(0), MUTED)
        val label = phrase(if (pinned == page.id) "book.pinned" else "book.pin")
        center(label, if (page.pattern) 137 else 163, 126, RED)
        if (page.pattern) center(phrase("book.choose"), 181, 126)
        return detail
    }
}

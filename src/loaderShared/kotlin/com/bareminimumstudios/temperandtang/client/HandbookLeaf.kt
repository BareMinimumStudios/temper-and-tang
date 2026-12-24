package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.WorkshopGraphics
import com.bareminimumstudios.temperandtang.platform.workshopItem
import com.bareminimumstudios.temperandtang.platform.workshopText
import net.minecraft.client.gui.Font
import net.minecraft.network.chat.Component
import net.minecraft.world.item.Item

/** Both leaves use the same paper coordinates as the picker. */
internal class HandbookLeaf(
    private val g: WorkshopGraphics, private val font: Font,
    private val stock: Map<Item, Int>, private val pinned: String?
) {
    private companion object {
        const val INK = 0x482916
        const val MUTED = 0x765034
        const val RED = 0x943D2D
        const val GREEN = 0x396346
        const val PAGE = PatternPicker.PAGE
    }

    private fun box(x: Int, y: Int, w: Int, h: Int, color: Int) =
        g.fill(x, y, x + w, y + h, color or -0x1000000)

    private fun text(value: String, x: Int, y: Int, color: Int = INK) =
        g.workshopText(font, Component.literal(value).visualOrderText, x, y, color or -0x1000000, false)

    private fun center(value: String, x: Int, y: Int, color: Int = INK) =
        text(value, x - font.width(value) / 2, y, color)

    private fun lines(value: String, y: Int, count: Int, color: Int, span: Int = 84): Int {
        val wrapped = font.split(Component.literal(value), span).take(count)
        wrapped.forEachIndexed { i, line ->
            g.workshopText(font, line, 163 - font.width(line) / 2, y + i * 10, color or -0x1000000, false)
        }
        return y + wrapped.size * 10
    }

    fun cover(right: Boolean) {
        val x = if (right) 109 else 0
        box(x, 4, 109, 151, 0x301A12)
        box(x + 1, 2, 107, 150, 0x673F27)
        box(x + 2, 3, 105, 146, 0x94603A)
        box(x + 2, 5, 105, 142, 0x70432B)
        box(x + 3, 8, 103, 137, 0x4C2E1F)
        for (i in 0..8) {
            val p = x + 10 + i * 10
            box(p, 5, 6, 1, 0xAE7846)
            box(p + 3, 148, 5, 1, 0x855331)
        }
        val joint = if (right) 109 else 104
        box(joint, 3, 5, 151, 0x492A1E)
        box(joint + 1, 4, 3, 149, 0x704331)
        for (y in intArrayOf(4, 148)) {
            box(joint, y, 5, 3, 0xAF773D)
            box(joint, y, 5, 1, 0xF8CE7E)
        }
        val side = if (right) 202 else 0
        for (y in intArrayOf(1, 141)) {
            val end = if (right) side + 10 else side
            val strip = if (y == 1) y else y + 8
            box(side, strip, 16, 6, 0x8A5524)
            box(end, y, 6, 14, 0x865021)
            box(side + 1, strip, 14, 4, 0xD79D39)
            box(end + 1, y, 4, 12, 0xE5B550)
            box(side + 2, strip, 11, 2, 0xFFE19A)
            box(end + 2, y + 2, 2, 6, 0xFFF0B1)
        }
    }

    fun paper(right: Boolean, moving: Boolean) {
        // Draw from the gutter outwards so the shadows and deckled edges meet at the fold.
        fun stripe(offset: Int, y: Int, w: Int, h: Int, color: Int) =
            box(if (right) 109 + offset else 109 - offset - w, y, w, h, color)
        if (!moving) {
            stripe(0, 12, 103, 134, 0x805334)
            stripe(0, 11, 102, 133, 0xD0AE77)
            stripe(0, 10, 100, 132, 0xAE8A5D)
        }
        stripe(0, 8, 99, 132, 0xE7D1A4)
        stripe(0, 10, 98, 128, 0xEAD7B0)
        stripe(0, 11, 97, 126, 0xF0E2BF)
        stripe(3, 15, 92, 118, 0xF7ECCE)
        stripe(7, 19, 85, 110, 0xF8EFD8)
        stripe(0, 8, 1, 132, 0x947956)
        stripe(1, 9, 2, 131, if (right) 0xBFA779 else 0xCAB384)
        stripe(3, 10, 2, 129, 0xDECCA3)
        stripe(5, 13, 2, 122, 0xEDDEBB)
        for (i in 0..14) {
            val x = 6 + i * 6
            val n = (i * 7 + i * i + if (right) 2 else 0) % 5
            stripe(x, 8 + n, 6, 3, 0xEBDAB1)
            stripe(x, 12 + n, 6, 4, 0xF6EACB)
            stripe(x, 130 + n, 6, 3, 0xF3E6C5)
            stripe(x, 135 + n / 2, 5, 2, 0xE8D4A8)
            if (!moving && n == 0) stripe(x + 1, 141, 6, 1, 0xF5DFB5)
        }
        stripe(12, 26, 3, 2, 0xEDDFBB)
        stripe(15, 24, 2, 2, 0xEDDFBB)
        stripe(75, 111, 2, 3, 0xEFE1BE)
        stripe(78, 108, 3, 3, 0xEFE1BE)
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
                else -> 0xECE0C2
            })
            if (focus) box(x, y, 20, 2, 0x875122)
            g.workshopItem(entry.result, x + 2, y + 2)
            if (entry.rank > 0) {
                val edge = x + 17 - entry.rank * 2
                box(edge, y + 12, entry.rank * 2 + 2, 7, INK)
                repeat(entry.rank) { n -> box(edge + 1 + n * 2, y + 13, 1, 5, 0xFFF2CE) }
            }
            if (pinned == entry.id) box(x + 15, y, 4, 6, RED)
        }
        if (start > 0) arrow(21, -1)
        if (start + PAGE < plans.size) arrow(87, 1)
        center(((start / PAGE) + 1).toString() + "/" + ((plans.size + PAGE - 1) / PAGE).coerceAtLeast(1), 54, 126)
    }

    private fun arrow(x: Int, direction: Int) {
        for (i in 0..3) box(x + direction * (i - 2), 126 + i, 1, 7 - 2 * i, INK)
    }

    fun recipe(page: BookPage?, u: Int, v: Int): Component? {
        box(195, 8, 11, 19, 0x6E2B22)
        box(196, 8, 9, 18, 0xA33E30)
        box(198, 8, 1, 17, 0xC56044)
        text("x", 198, 13, 0xFFEDC4)
        if (page == null) {
            lines(phrase("patterns.empty"), 42, 3, RED)
            return null
        }
        val name = if (page.result.count > 1) page.result.count.toString() + " × " + page.name else page.name
        val grid = page.pattern
        val title = font.split(Component.literal(name), 74)
        val end = 16 + title.size.coerceAtMost(if (grid) 2 else 3) * 10
        title.take(if (grid) 2 else 3).forEachIndexed { i, line ->
            val mid = if (i == 0) 157 else 162
            g.workshopText(font, line, mid - font.width(line) / 2, 16 + 10 * i, INK or -0x1000000, false)
        }
        val baseY = end + 3
        val columns = if (grid) 3 else page.inputs.size
        val used = mutableMapOf<Item, Int>()
        var detail: Component? = if (u in 120..194 && v in 11..end) Component.literal(name) else null
        page.inputs.forEachIndexed { i, slot ->
            val x = 163 - columns * 10 + i % columns * 20
            val y = baseY + i / columns * 19
            box(x, y, 19, 18, 0xE8D8B4)
            if (slot == null) return@forEachIndexed
            val item = slot.items.maxBy { (stock[it] ?: 0) - (used[it] ?: 0) }
            val need = (used[item] ?: 0) + slot.count
            used[item] = need
            val missing = need > (stock[item] ?: 0)
            box(x, y, 19, 17, if (missing) 0xF2D2B3 else 0xD8E0B5)
            box(x + 1, y + 17, 17, 1, if (missing) RED else GREEN)
            g.workshopItem(item.defaultInstance, x + 1, y + 1)
            if (u in x until x + 19 && v in y until y + 18) {
                val choices = slot.items.joinToString(" / ") { it.defaultInstance.hoverName.string }
                val required = page.inputs.filterNotNull().sumOf { if (it.items == slot.items) it.count else 0 }
                val count = stock[item] ?: 0
                val tint = if (count >= required) WorkshopText.BENEFIT else WorkshopText.COST
                detail = Component.translatable("temperandtang.book.have", choices, WorkshopText.number(count).tint(tint),
                    Component.literal(required.toString()).tint(tint))
            }
            if (slot.count > 1) g.workshopText(font, slot.count.toString(), x + 12, y + 10, 0xFFFFFF)
        }
        var y = baseY + (if (grid) 3 else 1) * 19 + 2
        if (page.note.isNotEmpty()) y = lines(page.note, y, if (grid) 1 else 3, if (grid) RED else GREEN) + 1
        lines(page.hint, y, ((124 - y) / 10).coerceAtLeast(0), MUTED)
        val label = phrase(if (pinned == page.id) "book.pinned" else "book.pin")
        center(label, if (grid) 137 else 163, 126, RED)
        if (grid) center(phrase("book.choose"), 181, 126)
        return detail
    }
}

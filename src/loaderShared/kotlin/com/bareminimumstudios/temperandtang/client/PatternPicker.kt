package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.WorkshopGraphics
import com.bareminimumstudios.temperandtang.platform.workshopItem
import com.bareminimumstudios.temperandtang.platform.workshopText
import com.bareminimumstudios.temperandtang.smithing.PatternSearch
import com.mojang.blaze3d.platform.InputConstants
import com.pockyl.diegesis.api.client.ScreenOverlay
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.client.Minecraft
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import java.util.Properties
import com.bareminimumstudios.temperandtang.TemperAndTang
import net.minecraft.world.item.Item

/** A local reading surface. Only an explicit pattern selection sends a station action. */
class PatternPicker(private val view: StationView, data: CompoundTag, quick: Boolean) : ScreenOverlay {
    companion object {
        private const val W = 218
        private const val H = 148
        private const val INK = 0x49301F
        private const val MUTED = 0x805438
        private const val RED = 0x992D26
        private const val PAGE = 16
        private val file by lazy { Minecraft.getInstance().gameDirectory.resolve("config/temperandtang-handbook.properties") }
        private val marks by lazy { Properties().apply {
            if (file.isFile) runCatching { file.inputStream().use { load(it) } }
        } }
        var active: PatternPicker? = null
            private set
        private var pendingRelease = -1
        fun consumeRelease(button: Int): Boolean {
            val consume = active?.open == true || pendingRelease == button
            if (pendingRelease == button) pendingRelease = -1
            active?.drag = false
            return consume
        }
        fun show(view: StationView) = view.showOverlay(PatternPicker(view, CompoundTag(), false))
    }

    private val station = view.type().id().path
    private val plans = HandbookPages.read(view, data)
    private var filtered = plans
    private var selected = plans.indexOfFirst { it.id == marks.getProperty(station) }.coerceAtLeast(0)
    private var searching = quick
    private var openingKey = if (quick) 'f' else 'g'
    private var query = ""
    private var left = 10
    private var top = -1
    private var drag = false
    private var dx = 0
    private var dy = 0
    private var lastTick = Long.MIN_VALUE
    private var stock = HandbookPages.stock(view, station)
    var open = true
        private set
    init { active = this }

    private fun filter() {
        val terms = PatternSearch.tokens(query)
        filtered = if (terms.isEmpty()) plans else plans.mapNotNull { plan ->
            plan.search.rank(terms)?.let { it to plan }
        }.sortedBy { it.first }.map { it.second }
        selected = 0
    }

    private fun move(delta: Int) {
        selected = (selected + delta).coerceIn(0, filtered.lastIndex.coerceAtLeast(0))
    }

    private fun pin(page: BookPage) {
        if (marks.getProperty(station) == page.id) marks.remove(station) else marks.setProperty(station, page.id)
        runCatching {
            file.parentFile.mkdirs()
            file.outputStream().use { marks.store(it, "Smith's handbook") }
        }.onFailure { TemperAndTang.logger.warn("Cannot save handbook bookmark", it) }
    }

    private fun choose() {
        val plan = filtered.getOrNull(selected) ?: return
        if (!plan.pattern) { pin(plan); return }
        view.sendAction("select_pattern", CompoundTag().also { it.putString("pattern", plan.id) })
        close()
    }

    fun close() {
        if (!open) return
        onClosed()
        view.showOverlay(null)
    }

    override fun onClosed() {
        open = false
        drag = false
        if (active === this) active = null
    }

    fun type(c: Char): Boolean {
        if (!open) return false
        val first = openingKey
        openingKey = ' '
        if (first != ' ' && c.lowercaseChar() == first) return true
        if (searching && !c.isISOControl() && query.length < 80) { query += c; filter() }
        return true
    }

    fun key(key: Int): Boolean {
        if (!open) return false
        openingKey = ' '
        when (key) {
            InputConstants.KEY_ESCAPE -> close()
            InputConstants.KEY_G -> if (!searching) close()
            InputConstants.KEY_F -> if (!searching) { searching = true; openingKey = 'f' }
            InputConstants.KEY_BACKSPACE -> { query = query.dropLast(1); filter() }
            InputConstants.KEY_DOWN -> move(4)
            InputConstants.KEY_UP -> move(-4)
            InputConstants.KEY_RIGHT -> move(1)
            InputConstants.KEY_LEFT -> move(-1)
            InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> choose()
        }
        return true
    }

    override fun mouseScrolled(x: Double, y: Double, delta: Double) {
        if (delta != 0.0) turn(if (delta < 0) 1 else -1)
    }

    private fun turn(direction: Int) {
        val start = (selected / PAGE + direction) * PAGE
        if (start in filtered.indices) selected = start
    }

    private fun cell(x: Int, y: Int): Int {
        if (x !in 12..95 || y !in 37..120) return -1
        return selected / PAGE * PAGE + (y - 37) / 21 * 4 + (x - 12) / 21
    }

    override fun mouseClicked(x: Double, y: Double, button: Int): Boolean {
        if (!open) return false
        pendingRelease = button
        val u = x.toInt() - left
        val v = y.toInt() - top
        val hit = cell(u, v)
        if (button != 0) return true
        searching = false
        when {
            u !in 0 until W || v !in 0 until H || (u >= 199 && v < 23) -> close()
            u in 102..115 -> { drag = true; dx = u; dy = v }
            u in 10..98 && v in 15..33 -> {
                if (u >= 86) { query = ""; filter() }
                searching = true
            }
            hit in filtered.indices -> {
                selected = hit
                if (filtered[hit].pattern) choose()
            }
            v in 121..141 && u in 8..37 -> turn(-1)
            v in 121..141 && u in 72..100 -> turn(1)
            v in 121..141 && u in 118..209 -> {
                val page = filtered.getOrNull(selected) ?: return true
                if (page.pattern && u >= 157) choose() else pin(page)
            }
        }
        return true
    }

    override fun render(g: WorkshopGraphics, mouseX: Int, mouseY: Int, partial: Float) {
        if (!open) return
        val mc = Minecraft.getInstance()
        val font = mc.font
        val sw = mc.window.guiScaledWidth
        val sh = mc.window.guiScaledHeight
        if (top < 0) top = (sh - H) / 2
        if (drag) { left = mouseX - dx; top = mouseY - dy }
        left = left.coerceIn(1, (sw - W - 1).coerceAtLeast(1))
        top = top.coerceIn(1, (sh - H - 1).coerceAtLeast(1))
        if (view.level().gameTime != lastTick) {
            lastTick = view.level().gameTime
            stock = HandbookPages.stock(view, station)
        }
        fun box(x: Int,y: Int,w: Int,h: Int,color: Int) =
            g.fill(left+x,top+y,left+x+w,top+y+h,color or 0xFF000000.toInt())
        fun text(value: String,x: Int,y: Int,color: Int = INK) =
            g.workshopText(font, Component.literal(value).visualOrderText,left+x,top+y,color or 0xFF000000.toInt(),false)
        fun center(value: String,x: Int,y: Int,color: Int = INK) = text(value, x-font.width(value)/2,y,color)
        fun lines(value: String,y: Int,count: Int,color: Int): Int {
            val wrapped = font.split(Component.literal(value), if (y < 23) 76 else 85).take(count)
            wrapped.forEachIndexed { i,line -> g.workshopText(font,line,left+121,top+y+i*10,color or 0xFF000000.toInt(),false) }
            return y+wrapped.size*10
        }
        // Hide binding, layered page edges and brass corner guards.
        g.fill(left+3,top+5,left+W+3,top+H+4,0x64000000)
        box(0,2,W,H-4,0x311E19);box(2,0,W-4,H,0x311E19)
        box(2,2,W-4,H-4,0x79402C)
        for (x in listOf(5,111)) {
            box(x,8,102,135,0x945F37);box(x,6,102,134,0xC99863)
            box(x+1,5,100,133,0xE0BD81);box(x+3,6,96,130,0xF0D8A4)
            box(x+4,7,94,125,0xF5E3B6);box(x+5,8,92,1,0xFFF1CD)
            box(x+5,122,92,1,0xBC915D)
        }
        for(i in 0..3) {
            val shade = intArrayOf(0x6F432C,0xAA7746,0xC29661,0xE2C088)[i]
            box(108-i*2,6,2,131,shade);box(110+i*2,6,2,131,shade)
        }
        for(x in listOf(1,205)) for(y in listOf(1,135)) {
            box(x,y,12,4,0xB17B39);box(if(x==1)x else x+8,y,4,12,0xB17B39)
            box(x+1,y+1,10,2,0xF3CD78);box(if(x==1)x+1 else x+9,y+1,2,9,0xE1AF52)
        }
        box(198,1,13,21,0x792D23);box(200,2,9,18,0xA64332)
        text("x",202,7,0xFFF0C4)
        box(12,15,84,16,if(searching)0x96582A else 0xB18C59)
        box(13,16,82,14,if(searching)0xFFF2CE else 0xE7C997)
        val input = if (!searching && query.isEmpty()) phrase("book.quick") else query + if (searching) "_" else ""
        text(font.plainSubstrByWidth(input,67,true),16,19,if(searching) INK else MUTED)
        if (query.isNotEmpty()) text("x",87,19,MUTED)
        val hover = cell(mouseX-left,mouseY-top)
        val preview = if (hover in filtered.indices && !drag && !searching) hover else selected
        val start = selected / PAGE * PAGE
        repeat(PAGE) { i ->
            val x=12+i%4*21
            val y=37+i/4*21
            val page=filtered.getOrNull(start+i)
            val focus = page != null && start+i==preview
            box(x,y,20,20,if(focus)0x754125 else 0xD4B37A)
            box(x+1,y+1,18,18,if(focus)0xF1BA5B else 0xEBD3A1)
            if (page!=null) {
                g.workshopItem(page.result,left+x+2,top+y+2)
                if (page.rank > 0) {
                    // Keep the stone count separate from the technique's Roman numeral.
                    val leftEdge = x + 17 - page.rank * 2
                    box(leftEdge, y + 12, page.rank * 2 + 2, 7, 0x593921)
                    repeat(page.rank) { n -> box(leftEdge + 1 + n * 2, y + 13, 1, 5, 0xFFF2CE) }
                }
                if(marks.getProperty(station)==page.id)box(x+15,y,4,6,0xA33726)
            }
        }
        if (start > 0) text("<",15,126)
        if (start + PAGE < filtered.size) text(">",87,126)
        center("${start/PAGE+1} / ${((filtered.size+15)/16).coerceAtLeast(1)}",54,126,MUTED)
        val page=filtered.getOrNull(preview)
        if (page==null) { lines(phrase("patterns.empty"),42,3,RED);return }
        val name=if(page.result.count>1)"${page.result.count} × ${page.name}" else page.name
        val end=lines(name,12,if(page.pattern)2 else 3,INK)
        val grid=page.pattern
        val rows=if(grid)3 else 1
        val columns=if(grid)3 else page.inputs.size
        val baseY=end+3
        val used=mutableMapOf<Item, Int>()
        var detail: String? = if (mouseX-left in 120..197 && mouseY-top in 10..end) name else null
        page.inputs.forEachIndexed { i,slot ->
            val x=162-columns*10+i%columns*20
            val y=baseY+i/columns*19
            box(x,y,19,18,0xDDC18B)
            if(slot==null)return@forEachIndexed
            val item=slot.items.maxBy { (stock[it]?:0)-(used[it]?:0) }
            val need=(used[item]?:0)+slot.count
            used[item]=need
            val missing=need>(stock[item]?:0)
            box(x,y,19,18,if(missing)0xBA6651 else 0x708551)
            box(x+1,y+1,17,16,if(missing)0xE8B59B else 0xDEE0AD)
            g.workshopItem(item.defaultInstance,left+x+1,top+y+1)
            if (mouseX-left in x until x+19 && mouseY-top in y until y+18) {
                val choices = slot.items.joinToString(" / ") { it.defaultInstance.hoverName.string }
                val required = page.inputs.filterNotNull().sumOf { if (it.items == slot.items) it.count else 0 }
                detail = phrase("book.have", choices, stock[item] ?: 0, required)
            }
            if(slot.count>1)g.workshopText(font,slot.count.toString(),left+x+12,top+y+10,0xFFFFFF)
        }
        var y=baseY+rows*19+2
        if (page.note.isNotEmpty()) y=lines(page.note,y,if(grid)1 else 3,if (grid) RED else 0x515C32)+2
        lines(page.hint,y,((123-y)/10).coerceAtLeast(0),MUTED)
        val label=phrase(if(marks.getProperty(station)==page.id)"book.pinned" else "book.pin")
        center(label,if(grid)137 else 163,126,RED)
        if(grid)center(phrase("book.choose"),181,126)
        detail?.let { value ->
            val wrapped = font.split(Component.literal(value), minOf(sw - 16, 205))
            val width = wrapped.maxOfOrNull { font.width(it) } ?: return
            // Keep text clear of item sprites, which are composited above the page on 1.21.
            val h = 10 * wrapped.size + 6
            val xx = when {
                left + W + width + 14 < sw -> left + W + 4
                left > width + 14 -> left - width - 12
                else -> (mouseX + 7).coerceAtMost(sw - width - 10)
            }
            val yy = when {
                xx >= left + W || xx < left -> mouseY - h / 2
                top + H + h + 6 < sh -> top + H + 4
                else -> top - h - 4
            }.coerceIn(1, (sh - h - 1).coerceAtLeast(1))
            box(xx-left, yy-top, width+8, 10*wrapped.size+6, 0x31201B)
            wrapped.forEachIndexed { i, line ->
                g.workshopText(font, line, xx+4, yy+4+10*i, 0xFFFFEAC6.toInt(), false)
            }
        }
    }
}

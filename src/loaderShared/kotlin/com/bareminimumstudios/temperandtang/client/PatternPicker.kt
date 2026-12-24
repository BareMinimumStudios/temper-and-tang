package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.WorkshopGraphics
import com.bareminimumstudios.temperandtang.platform.workshopText
import com.bareminimumstudios.temperandtang.smithing.PatternSearch
import com.mojang.blaze3d.platform.InputConstants
import com.pockyl.diegesis.api.client.ScreenOverlay
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.client.Minecraft
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import java.util.Properties
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI
import kotlin.math.roundToInt
import com.bareminimumstudios.temperandtang.platform.bookLeaf
import net.minecraft.sounds.SoundEvents
import com.bareminimumstudios.temperandtang.TemperAndTang
import net.minecraft.world.item.Item

/** A local reading surface. Only an explicit pattern selection sends a station action. */
class PatternPicker(private val view: StationView, data: CompoundTag, quick: Boolean) : ScreenOverlay {
    companion object {
        private const val W = 218
        private const val H = 156
        internal const val PAGE = 16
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
    private var left = 12
    private var top = -1
    private var drag = false
    private var dx = 0
    private var dy = 0
    private val opened = System.nanoTime()
    private var flipped = 0L
    private var prior = 0
    private var lift = 0f
    private var motionTime = 0.0
    private var lastFrame = opened
    private var lastTick = Long.MIN_VALUE
    private var stock = HandbookPages.stock(view, station)
    var open = true
        private set
    init { active = this }

    private fun filter() {
        flipped = 0L
        val terms = PatternSearch.tokens(query)
        filtered = if (terms.isEmpty()) plans else plans.mapNotNull { plan ->
            plan.search.rank(terms)?.let { it to plan }
        }.sortedBy { it.first }.map { it.second }
        selected = 0
    }

    private fun move(delta: Int) {
        val target = (selected + delta).coerceIn(0, filtered.lastIndex.coerceAtLeast(0))
        if (target / PAGE != selected / PAGE) {
            prior = selected
            flipped = System.nanoTime()
            Minecraft.getInstance().player?.playSound(SoundEvents.BOOK_PAGE_TURN, .35f, 1f)
        }
        selected = target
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
        if (start in filtered.indices) move(start - selected)
    }

    private fun cell(x: Int, y: Int): Int {
        if (x !in 12..95 || y !in 37..120) return -1
        return selected / PAGE * PAGE + (y - 37) / 21 * 4 + (x - 12) / 21
    }

    override fun mouseClicked(x: Double, y: Double, button: Int): Boolean {
        if (!open) return false
        pendingRelease = button
        val u = x.toInt() - left
        val v = (y - top - lift).toInt()
        val now = System.nanoTime()
        if (opening(now) < .93f || !WorkshopCamera.steady && flipped != 0L && now - flipped < 315_000_000L && v < 121) return true
        val hit = cell(u, v)
        if (button != 0) return true
        searching = false
        when {
            u !in 0 until W || v !in 0 until H || (u in 194..209 && v in 5..28) -> close()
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

    private fun ease(t: Float): Float {
        val f = t.coerceIn(0f, 1f)
        return f * f * (3f - 2f * f)
    }

    private fun opening(now: Long) = if (WorkshopCamera.steady) 1f else ease((now - opened) / 315_000_000f)

    override fun render(g: WorkshopGraphics, mouseX: Int, mouseY: Int, partial: Float) {
        if (!open) return
        val mc = Minecraft.getInstance()
        val font = mc.font
        val sw = mc.window.guiScaledWidth
        val sh = mc.window.guiScaledHeight
        if (top < 0) top = (sh - H) / 2
        val now = System.nanoTime()
        val steady = WorkshopCamera.steady
        val inside = mouseX in left-4..left+W+4 && mouseY in top-6..top+H+6
        // Freeze the current pose while reading or dragging, and resume from the same phase.
        if (!steady && !inside && !drag && !searching) {
            motionTime += ((now - lastFrame) / 1e9).coerceIn(0.0, .075)
        }
        lastFrame = now
        lift = if (steady) 0f else (2.6 * sin(motionTime * PI * .8)).toFloat()
        if (drag) { left = mouseX - dx; top = mouseY - dy - lift.roundToInt() }
        left = left.coerceIn(1, (sw - W - 1).coerceAtLeast(1))
        top = top.coerceIn(4, (sh - H - 4).coerceAtLeast(4))
        if (view.level().gameTime != lastTick) {
            lastTick = view.level().gameTime
            stock = HandbookPages.stock(view, station)
        }
        val open = opening(now)
        val turn = if (steady || flipped == 0L) 1f else ease((now - flipped) / 370_000_000f)
        val pageY = top + lift + 2f
        val u = mouseX - left
        val v = (mouseY - top - lift).toInt()
        val hover = cell(u, v)
        if (hover in filtered.indices && !drag && !searching && turn == 1f && open == 1f &&
            (mouseX != lastX || mouseY != lastY)) selected = hover
        lastX = mouseX
        lastY = mouseY
        val spine = left + W / 2
        val spread = sin(open * PI.toFloat() / 2).coerceAtLeast(.01f)
        val forward = selected > prior
        var tip: Component? = null
        val page = HandbookLeaf(g, font, stock, marks.getProperty(station))
        fun renderLeaf(index: Int, right: Boolean, width: Float, lift: Float, turning: Boolean) {
            val live = !drag && !turning && turn == 1f && open == 1f
            // Let the leather and outer edges slope away from the spine. Keep printed lines level at rest.
            val side = if (right) -1f else 1f
            val slope = if (turning) lift else lift + side * .045f * open
            g.bookLeaf(spine, pageY, width, slope, turning) {
                if (!turning) page.cover(right)
                page.paper(right, turning)
            }
            if (width < .12f) return
            g.bookLeaf(spine, pageY - if (turning) 0f else 2f * open, width, lift, turning) {
                if (right) {
                    val detail = page.recipe(filtered.getOrNull(index), if (live) u else -1, v)
                    if (live) tip = detail
                } else page.index(filtered, index, query, searching, live && hover in filtered.indices)
            }
        }
        val rise = .15f * (1f - open)
        renderLeaf(if (turn < 1 && forward) prior else selected, false, spread, rise, false)
        renderLeaf(if (turn < 1 && !forward) prior else selected, true, spread, -rise, false)
        if (turn < 1f) {
            val radians = (if (forward) turn else 1f - turn) * PI.toFloat()
            val projection = cos(radians)
            val right = projection >= 0f
            val edge = sin(radians) * .19f
            renderLeaf(if (right == forward) prior else selected, right, abs(projection).coerceAtLeast(.015f),
                if (right) -edge else edge, true)
        }
        tip?.let { value ->
            val wrapped = font.split(value, minOf(sw - 20, 205))
            val width = wrapped.maxOfOrNull { font.width(it) } ?: return
            val h = 10 * wrapped.size + 8
            val x = (mouseX - width / 2).coerceIn(2, (sw - width - 14).coerceAtLeast(2))
            val y = (if (pageY + H + h + 8 < sh) pageY + H + 5 else pageY - h - 5).roundToInt().coerceAtLeast(1)
            g.fill(x, y, x + width + 12, y + h, WorkshopText.LEATHER)
            g.fill(x, y + 2, x + 1, y + h - 2, 0xFFCA975C.toInt())
            wrapped.forEachIndexed { i, line ->
                g.workshopText(font, line, x + 6, y + 4 + i * 10, WorkshopText.TEXT or -0x1000000, true)
            }
        }
    }

    private var lastX = Int.MIN_VALUE
    private var lastY = Int.MIN_VALUE
}

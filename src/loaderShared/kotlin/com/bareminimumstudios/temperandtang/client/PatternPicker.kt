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
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI
import kotlin.math.roundToInt
import com.bareminimumstudios.temperandtang.platform.rotateWorkshop
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.sounds.SoundEvents
import com.bareminimumstudios.temperandtang.TemperAndTang

/** A local reading surface. Only an explicit pattern selection sends a station action. */
class PatternPicker(internal val view: StationView, data: CompoundTag, quick: Boolean) : ScreenOverlay {
    companion object {
        private const val W = 218
        private const val H = 156
        private const val OPEN_ANGLE = 1.495f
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
        fun bookmark(station: String): String? = marks.getProperty(station)
        fun show(view: StationView) = view.showOverlay(PatternPicker(view, CompoundTag(), false))
    }

    private val station = view.type().id().path
    private val plans = HandbookPages.read(view, data)
    private var filtered = plans
    private var selected = plans.indexOfFirst { it.id == marks.getProperty(station) }.coerceAtLeast(0)
    internal var searching = quick
        private set
    private var openingKey = if (quick) 'f' else ' '
    private var query = ""
    private var left = 0
    private var positioned = false
    private var top = 0
    private var drag = false
    private var dx = 0
    private var dy = 0
    private val opened = System.nanoTime()
    private var flipped = 0L
    private var prior = 0
    private var queuedTurns = 0
    private fun turnProgress(now: Long) =
        if (WorkshopCamera.steady || flipped == 0L) 1f else ease((now - flipped) / 415_000_000f)
    private var lift = 0f
    private var motionTime = 0.0
    private var lastFrame = opened
    private var lastTick = Long.MIN_VALUE
    private var stock = HandbookPages.stock(view, station)
    var open = true
        private set
    init {
        active = this
        view.node("folio").ifPresent { node ->
            node.setPainter { pose, buffers, _ -> if (active === this && view.isFocused) paint(pose,buffers) }
        }
    }

    private fun filter() {
        flipped = 0L
        queuedTurns = 0
        val terms = PatternSearch.tokens(query)
        filtered = if (terms.isEmpty()) plans else plans.mapNotNull { plan ->
            plan.search.rank(terms)?.let { it to plan }
        }.sortedBy { it.first }.map { it.second }
        selected = 0
    }

    private fun move(delta: Int) {
        if (turnProgress(System.nanoTime()) < 1f) return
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
        if (station == "bowyers_bench") BowyerView.current?.showRecipe(view, bookmark(station))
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

    fun key(key: Int, shortcut: Boolean): Boolean {
        if (!open) return false
        openingKey = ' '
        if (shortcut && !searching) { close(); return true }
        when (key) {
            InputConstants.KEY_ESCAPE -> close()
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
        if (turnProgress(System.nanoTime()) < 1f) {
            queuedTurns = (queuedTurns + direction).coerceIn(-2, 2)
            return
        }
        val start = (selected / PAGE + direction) * PAGE
        if (start in filtered.indices) move(start - selected)
    }

    // Invert the resting leaf projection so tooltips and selections follow the painted page.
    private val model by lazy { RecipeBookModel() }
    private var focal = 0f
    private var zoom = 1f
    private var midX = 0f
    private var midY = 0f
    private var tip: Component? = null
    private var hovered = -1
    private var pointerX = -1
    private var pointerY = -1
    private val spineX get() = left + W*.5f
    private val spineY get() = top + lift + H * .5f
    private val slope get() = cos(OPEN_ANGLE)
    private fun localX(x: Double): Int {
        val offset = (x - spineX).toFloat()
        val signed = if (offset < 0) -1 else 1
        val projected = sin(OPEN_ANGLE) + signed * (x-midX).toFloat()*slope/focal.coerceAtLeast(1f)
        return (109f + offset / (zoom * projected)).toInt()
    }
    private fun leafY(x: Int, y: Double): Int {
        val k = abs(x-109) * slope / focal.coerceAtLeast(1f)
        return (74f + (y-spineY)/zoom - k*(y-midY)).toInt()
    }
    private fun cell(x: Int, y: Int): Int {
        if (x !in 12..95 || y !in 37..119) return -1
        return selected / PAGE * PAGE + (y - 37) / 21 * 4 + (x - 12) / 21
    }

    override fun mouseClicked(x: Double, y: Double, button: Int): Boolean {
        if (!open) return false
        pendingRelease = button
        val u = localX(x)
        val v = leafY(u, y)
        val now = System.nanoTime()
        if (opening(now) < .93f || turnProgress(now) < 1f && (v !in 120..141 || u >= 109)) return true
        val hit = cell(u, v)
        if (button != 0) return true
        searching = false
        when {
            u !in 0 until W || v !in 0 until H || (u in 194..209 && v in 5..28) -> close()
            u in 102..115 -> { drag = true; dx = x.toInt()-left; dy = (y-top-lift).roundToInt() }
            u in 10..98 && v in 15..33 -> {
                if (u >= 86) { query = ""; filter() }
                searching = true
            }
            hit in filtered.indices -> {
                selected = hit
                // Preview only. Select or Enter commits the pattern after the player has read it.
            }
            v in 120..141 && u in 8..37 -> turn(-1)
            v in 120..141 && u in 72..100 -> turn(1)
            v in 120..141 && u in 118..209 -> {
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
        if (focal <= 0f) focal = focalLength(sh)
        val now = System.nanoTime()
        val steady = WorkshopCamera.steady
        if (!steady && !drag) motionTime += ((now-lastFrame)/1e9).coerceIn(0.0, .075)
        lastFrame = now
        lift = if (steady) 0f else 2.95f * sin(motionTime * PI * .8).toFloat()
        midX = sw*.5f
        midY = sh*.5f
        // Keep a clear gutter beside the station. Clamp the book by its projected
        // cover, not the unscaled 218 x 156 input grid, including at high GUI scales.
        zoom = minOf(1f, (sh - 54) / 190f, (sw - 20) / 260f, (sw / 560f).coerceAtLeast(.82f))
            .coerceAtLeast(.25f)
        val halfWidth = (123f * zoom + 6f).roundToInt()
        val halfHeight = (92f * zoom + 8f).roundToInt()
        if (!positioned) {
            left = maxOf(halfWidth, (sw * .21f).roundToInt()) - W / 2
            top = (sh - H) / 2
        }
        if (drag) {
            positioned = true
            left = mouseX - dx
            top = mouseY - dy - lift.roundToInt()
        }
        left = (left + W / 2).coerceIn(halfWidth, maxOf(halfWidth, sw - halfWidth)) - W / 2
        top = (top + H / 2).coerceIn(halfHeight, maxOf(halfHeight, sh - halfHeight)) - H / 2
        if (view.level().gameTime != lastTick) {
            lastTick = view.level().gameTime
            stock = HandbookPages.stock(view, station)
        }
        val open = opening(now)
        if (queuedTurns != 0 && turnProgress(now) == 1f) {
            val direction = queuedTurns.coerceIn(-1, 1)
            queuedTurns -= direction
            turn(direction)
        }
        val turn = turnProgress(now)
        val pageY = top + lift
        val u = localX(mouseX.toDouble())
        val v = leafY(u, mouseY.toDouble())
        val hover = cell(u, v)
        if (station != "shaping_anvil" && hover in filtered.indices && !drag && !searching && turn == 1f && open == 1f &&
            (mouseX != lastX || mouseY != lastY)) selected = hover
        lastX = mouseX
        lastY = mouseY
        pointerX = u
        pointerY = v
        hovered = hover
        tip?.let { value ->
            val wrapped = font.split(value, minOf(sw - 20, 205))
            val width = wrapped.maxOfOrNull { font.width(it) } ?: return
            val h = 10 * wrapped.size + 8
            val x = (mouseX - width / 2).coerceIn(2, (sw - width - 14).coerceAtLeast(2))
            val y = (if (pageY + H + h + 19 < sh) pageY + H + 16 else pageY - h - 22).roundToInt().coerceAtLeast(1)
            g.fill(x, y, x + width + 12, y + h, WorkshopText.LEATHER)
            g.fill(x, y + 2, x + 1, y + h - 2, 0xFFCA975C.toInt())
            wrapped.forEachIndexed { i, line ->
                g.workshopText(font, line, x + 6, y + 4 + i * 10, WorkshopText.TEXT or -0x1000000, true)
            }
        }
    }

    private fun paint(pose: PoseStack, buffers: BookBuffers) {
        if (!open || midX <= 0f) return
        val mc = Minecraft.getInstance()
        val now = System.nanoTime()
        val angle = OPEN_ANGLE * opening(now)
        val turn = turnProgress(now)
        val forward = selected > prior
        focal = focalLength(mc.window.guiScaledHeight)
        if (focal<=0f) return
        // Map the handbook grid onto the physical 90 by 120 page. The cursor uses
        // the inverse projection above, including the depth change across the spine.
        val scale = zoom*103f/90f
        val pixel = .74f/focal
        val hinge = (sin(angle)+.09f)*15f
        pose.pushPose()
        pose.setIdentity()
        pose.rotateWorkshop(bookRotation())
        pose.translate((spineX-midX)*pixel, (midY-spineY)*pixel, -.74f - hinge*scale*pixel)
        pose.scale(scale*pixel,scale*pixel,scale*pixel)
        model.render(pose,buffers,angle)
        val canvas = FolioPages(pose,buffers)
        val page = HandbookLeaf(canvas,mc.font,stock,marks.getProperty(station))
        val tilt = PI.toFloat()/2 - angle
        tip = null
        fun sheet(left: Boolean, rotation: Float, index: Int, turning: Boolean, width: Float = 1f) {
            pose.pushPose()
            pose.translate(0f,0f,hinge + if (turning) .48f else 0f)
            pose.rotateWorkshop(Axis.YP.rotation(rotation))
            // Keep the ink just above its own paper, including at the spine.
            pose.scale(width, 1f, .14f)
            pose.translate(if(left) -90f else 0f,60f,0f)
            pose.scale(1f,-1f,1f)
            canvas.paper(left)
            pose.scale(90f/103f,120f/139f,1f)
            pose.translate(if(left) -6f else -109f,-4f,0f)
            val live = !turning && !drag && turn==1f && angle==OPEN_ANGLE
            if (left) page.index(filtered,index,query,searching,live && hovered in filtered.indices)
            else {
                val detail = page.recipe(filtered.getOrNull(index),if(live) pointerX else -1,pointerY)
                if(live) tip = detail
            }
            pose.popPose()
        }
        if (angle>.19f) {
            sheet(true,tilt,if (turn<1f && forward) prior else selected,false)
            sheet(false,-tilt,if (turn<1f && !forward) prior else selected,false)
            if(turn<1f) {
                // The binding sits off-centre. Flip faces when the edge crosses the
                // camera ray through the spine, rather than at a fixed 90 degrees.
                val phase = PI.toFloat() * (if (forward) turn else 1f - turn)
                val run = cos(tilt) * cos(phase)
                val rise = sin(tilt) + .215f * sin(phase)
                val rotation = -atan2(rise, run)
                val back = run + (spineX - midX) * rise / focal < 0f
                sheet(back, if (back) rotation + PI.toFloat() else rotation,
                    if (back == forward) selected else prior, true, hypot(run, rise))
            }
        }
        pose.popPose()
    }


    private var lastX = Int.MIN_VALUE
    private var lastY = Int.MIN_VALUE
}

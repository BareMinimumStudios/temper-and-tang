package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.*
import com.pockyl.diegesis.api.client.DiegesisClient
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.item.ItemStack
import java.util.WeakHashMap

/** One layout for painting and clicking. The grid and the hammer remain accessible. */
internal object AnvilPrompt {
    private data class Card(val item: ItemStack, val title: Component, val detail: Component?,
                            val color: Int, val confirm: String?, val cancel: Boolean)
    private val cards = WeakHashMap<StationView, Card>()
    private data class Press(val card: Card, val confirm: Boolean, val view: StationView)
    private var down: Press? = null

    fun update(view: StationView, item: ItemStack, title: Component, detail: Component?,
               color: Int, confirm: String?, cancel: Boolean) {
        if (detail == null && confirm == null && !cancel) cards.remove(view)
        else cards[view] = Card(item, title, detail, color, confirm, cancel)
    }

    fun clear() { down = null }

    fun press(view: StationView, x: Double, y: Double): Boolean {
        down = layout(view, null, x, y)
        return down != null
    }

    fun release(view: StationView, x: Double, y: Double): Boolean {
        val held = down ?: return false
        down = null
        if (held.view !== view) return true
        val hit = layout(view, null, x, y) ?: return true
        if (hit.confirm != held.confirm || hit.card.confirm != held.card.confirm ||
            hit.card.item.item != held.card.item.item || hit.card.title != held.card.title) return true
        if (Minecraft.getInstance().player?.containerMenu?.carried?.isEmpty != true) return true
        if (hit.confirm) {
            val id = hit.card.confirm ?: return true
            val data = view.state().data()
            if (data.stringOrEmpty("status") == "preview" && data.stringOrEmpty("pattern_id") == id)
                view.sendAction("select_pattern", CompoundTag().apply { putString("pattern", id) })
        } else view.sendAction("clear_pattern", CompoundTag())
        return true
    }

    fun draw(g: WorkshopGraphics) {
        val view = DiegesisClient.focusedStation().orElse(null) ?: return
        val mc = Minecraft.getInstance()
        val w = mc.window
        layout(view, g, mc.mouseHandler.xpos()*w.guiScaledWidth/w.screenWidth.coerceAtLeast(1),
            mc.mouseHandler.ypos()*w.guiScaledHeight/w.screenHeight.coerceAtLeast(1))
    }

    private fun layout(view: StationView, g: WorkshopGraphics?, x: Double, y: Double): Press? {
        val card = cards[view] ?: return null
        if (!view.isFocused || PatternPicker.active != null || WorkshopGuidance.showingHelp() ||
            WorkshopHands.active(view)) return null
        val mc = Minecraft.getInstance()
        val font = mc.font
        val screen = mc.window.guiScaledWidth
        val height = mc.window.guiScaledHeight
        val maximum = (screen / 2 - height * 32 / 100 - 10).coerceIn(96, 160)
        val icon = !card.item.isEmpty
        val gutter = if (icon) 21 else 0
        val carried = mc.player?.containerMenu?.carried?.isEmpty == false
        val blocked = carried && view.state().data().stringOrEmpty("status") == "work"
        val title = if (blocked) Component.translatable("temperandtang.station.empty_cursor") else card.title
        val detail = if (blocked) null else card.detail
        val tint = if (blocked) WorkshopText.COST else card.color
        val actions = !carried && card.cancel
        if (carried && title.string.isEmpty()) return null
        val confirm = Component.translatable("temperandtang.anvil.confirm")
        val cancel = Component.translatable("temperandtang.anvil.cancel")
        val okWidth = font.width("[Enter] ") + font.width(confirm) + 6
        val cancelWidth = font.width("[X] ") + font.width(cancel) + 6
        val both = actions && card.confirm != null
        val stack = both && okWidth + cancelWidth + 4 > maximum - 12
        val buttons = if (both && !stack) okWidth + cancelWidth + 4 else if (stack) maxOf(okWidth, cancelWidth) else cancelWidth
        val width = minOf(maximum, maxOf(font.width(title) + gutter, detail?.let { font.width(it) } ?: 0,
            if (actions) buttons else 0) + 16)
        val heading = if (title.string.isEmpty()) emptyList() else font.split(title, width - gutter - 14)
        val body = detail?.let { font.split(it, width - 14) }.orEmpty()
        val line = font.lineHeight + 2
        val head = maxOf(if (icon) 16 else 0, heading.size * line)
        val content = head + if (body.isEmpty()) 0 else 3 + body.size * line
        val gap = if (content > 0 && actions) 6 else 0
        val rows = if (!actions) 0 else if (stack) 2 else 1
        val size = 10 + content + gap + rows * 16
        val left = (screen / 2 - height * 34 / 100 - width).coerceAtLeast(4)
        val right = left + width
        val top = (height * 44 / 100 - size / 2).coerceAtLeast(38)
        val row = top + 5 + content + gap
        if (g != null) {
            g.workshopBackdrop(left, top, right, top + size, WorkshopText.LEATHER)
            if (icon) g.workshopItem(card.item, left + 6, top + 5 + (head - 16) / 2)
            for ((i, text) in heading.withIndex()) g.workshopText(font, text, left + 7 + gutter,
                top + 6 + (head - heading.size * line) / 2 + i * line, tint or -0x1000000, true)
            for ((i, text) in body.withIndex()) g.workshopText(font, text, left + 7, top + 9 + head + i * line,
                WorkshopText.TEXT or -0x1000000, true)
            if (gap > 0) g.fill(left + 7, row - 4, right - 7, row - 3, 0x537C684F)
        }
        if (!actions) return null
        var hit: Press? = null
        fun button(yes: Boolean, x0: Int, y0: Int, span: Int, key: String, label: Component, color: Int) {
            val over = x >= x0 && x < x0 + span && y >= y0 && y < y0 + 16
            if (over) hit = Press(card, yes, view)
            if (g == null) return
            if (over) g.workshopBackdrop(x0, y0, x0 + span, y0 + 16, 0x684D4134)
            val start = x0 + (span - font.width(key) - font.width(label)) / 2
            g.workshopText(font, key, start, y0 + 4, if (over) WorkshopText.TEXT else WorkshopText.MUTED)
            g.workshopText(font, label, start + font.width(key), y0 + 4, color)
        }
        val start = left + (width - buttons) / 2
        if (both) button(true, start, row, if (stack) buttons else okWidth, "[Enter] ", confirm, WorkshopText.BENEFIT)
        button(false, if (both && !stack) start + okWidth + 4 else start, if (stack) row + 16 else row,
            if (stack) buttons else cancelWidth, "[X] ", cancel, WorkshopText.COST)
        return hit
    }
}

/** Same stepped corners for station captions, anvil prompts and hover highlights. */
internal fun WorkshopGraphics.workshopBackdrop(left: Int, top: Int, right: Int, bottom: Int, shade: Int) {
    fill(left + 3, top, right - 3, top + 1, shade)
    fill(left + 1, top + 1, right - 1, top + 3, shade)
    fill(left, top + 3, right, bottom - 3, shade)
    fill(left + 1, bottom - 3, right - 1, bottom - 1, shade)
    fill(left + 3, bottom - 1, right - 3, bottom, shade)
}

package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.WorkshopGraphics
import com.bareminimumstudios.temperandtang.platform.booleanOrFalse
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import com.bareminimumstudios.temperandtang.platform.workshopItem
import com.bareminimumstudios.temperandtang.platform.workshopText
import com.pockyl.diegesis.api.client.DiegesisClient
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

/** Only the focused workshop owns this shortcut. Browsing never moves the cursor stack. */
internal object HandbookControl {
    lateinit var binding: KeyMapping
    private val icon by lazy { ItemStack(Items.BOOK) }
    private const val LEFT = 5
    private const val SIZE = 22
    private const val BOTTOM = 5
    private const val TIMEOUT = 5_000_000_000L
    private data class Request(val owner: StationView, val search: Boolean, val start: Long)
    private var pending: Request? = null
    private var notice: Component? = null
    private var noticeUntil = 0L

    private fun message(key: String) = Component.translatable("temperandtang.handbook.$key")
    private fun focused() = DiegesisClient.focusedStation().orElse(null)
        ?.takeIf { it.isFocused && it.type().id().namespace == "temperandtang" }

    private fun blocked(view: StationView): String? = when {
        WorkshopHands.active(view) -> "release"
        view.type().id().path == "bowyers_bench" && view.state().getControl("phase") > 0f -> "bow"
        view.type().id().path == "lapidary_bench" -> JewelerView.current?.bookBlock(view)
        view.type().id().path == "quenching_trough" &&
            (QuenchGrip.current?.occupied == true || view.state().data().stringOrEmpty("status") == "quenching") -> "trough"
        else -> null
    }

    private fun warn(reason: String) {
        notice = message(reason)
        noticeUntil = System.nanoTime() + 2_500_000_000L
    }

    fun open(search: Boolean = false): Boolean {
        val view = focused() ?: return false
        blocked(view)?.let { warn(it); return true }
        val id = view.type().id().path
        val shaping = id == "shaping_anvil" && !view.state().data().booleanOrFalse("reforging")
        notice = null
        if (shaping || id == "charcoal_hearth" || id == "alloy_forge" || id == "nether_alloy_forge") {
            val now = System.nanoTime()
            val prior = pending
            if (prior?.owner === view && now - prior.start < TIMEOUT) return true
            pending = Request(view, search, now)
            view.sendAction("list_patterns", CompoundTag())
        } else {
            PatternPicker.show(view)
        }
        return true
    }

    fun received(view: StationView, data: CompoundTag) {
        val request = pending ?: return
        if (request.owner !== view) return
        pending = null
        if (!view.isFocused || PatternPicker.active != null) return
        blocked(view)?.let { warn(it); return }
        if (Minecraft.getInstance().player?.containerMenu?.carried?.isEmpty == false)
            data.putBoolean("read_only", true)
        view.showOverlay(PatternPicker(view, data, request.search))
    }

    fun leave(view: StationView) {
        if (pending?.owner === view) pending = null
        if (PatternPicker.active?.view === view) PatternPicker.active?.close()
        notice = null
    }

    private fun hit(x: Double, y: Double, height: Int) =
        x >= LEFT && x < LEFT + SIZE && y >= height - BOTTOM - SIZE && y < height - BOTTOM

    fun click(x: Double, y: Double, button: Int, mapped: Boolean): Boolean {
        if (PatternPicker.active != null) return false
        if (!mapped && (button != 0 || !hit(x,y,Minecraft.getInstance().window.guiScaledHeight))) return false
        return open()
    }

    fun draw(g: WorkshopGraphics, view: StationView) {
        if (PatternPicker.active != null || !view.isFocused) return
        val mc = Minecraft.getInstance()
        val window = mc.window
        val width = window.guiScaledWidth
        val height = window.guiScaledHeight
        val y = height - BOTTOM - SIZE
        val hover = hit(mc.mouseHandler.xpos() * width / window.screenWidth.coerceAtLeast(1),
            mc.mouseHandler.ypos() * height / window.screenHeight.coerceAtLeast(1), height)
        val now = System.nanoTime()
        val request = pending?.takeIf { it.owner === view }
        if (request != null && now - request.start >= TIMEOUT) {
            pending = null
            warn("retry")
        }
        val blocked = blocked(view)
        val font = mc.font
        val key = if (binding.isUnbound) Component.empty() else binding.translatedKeyMessage
        val help = when (view.type().id().path) {
            "bowyers_bench", "lapidary_bench" -> Component.empty()
            else -> Component.translatable(if (WorkshopGuidance.showingHelp()) "temperandtang.short.hide" else "temperandtang.short.help")
        }
        val space = width / 2 - 96 - LEFT - SIZE
        val keyWidth = if (!binding.isUnbound && font.width(key) + 7 <= space) font.width(key) + 7 else 0
        val helpWidth = if (font.width(help) > 0 && font.width(help) + keyWidth + 8 <= space) font.width(help) + 8 else 0
        g.workshopBackdrop(LEFT, y, LEFT + SIZE + keyWidth + helpWidth, y + SIZE, WorkshopText.LEATHER)
        if (hover) g.workshopBackdrop(LEFT, y, LEFT + SIZE, y + SIZE, 0x6ECB914A)
        g.workshopItem(icon, LEFT + 3, y + 3)
        if (keyWidth > 0) g.workshopText(font, key, LEFT + SIZE + 1, y + 7, WorkshopText.STAGE)
        if (helpWidth > 0) g.workshopText(font, help, LEFT + SIZE + keyWidth + 2, y + 7, WorkshopText.TEXT)
        val hint = when {
            pending?.owner === view -> message("loading")
            now < noticeUntil && notice != null -> notice
            hover && blocked != null -> message(blocked)
            hover -> Component.translatable("key.temperandtang.handbook")
            else -> null
        } ?: return
        val lines = font.split(hint, (width - 20).coerceAtLeast(60))
        val top = y - 10 - lines.size * 11
        g.workshopBackdrop(LEFT, top, LEFT + (lines.maxOfOrNull { font.width(it) } ?: 0) + 10, y - 3, WorkshopText.LEATHER)
        lines.forEachIndexed { i, line ->
            g.workshopText(font, line, LEFT + 5, top + 4 + i * 11, 0xFFFFF1D8.toInt(), true)
        }
    }
}

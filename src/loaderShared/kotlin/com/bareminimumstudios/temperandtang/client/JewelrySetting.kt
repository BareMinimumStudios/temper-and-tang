package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.client.Minecraft
import net.minecraft.sounds.SoundEvents
import org.joml.Vector4f
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import kotlin.math.*

/** Bench coordinates are in model units. Sprite rows run towards the player. */
internal class JewelrySetting private constructor(
    val cut: Lapidary.Cut, val metal: String, val tier: Int, val ring: Boolean,
    val texture: ResourceLocation, pixels: BufferedImage, contrast: BufferedImage
) {
    companion object {
        private const val UNIT = 6f / 16
        private const val FLOOR = 17.22f

        private fun read(id: ResourceLocation): BufferedImage =
            Minecraft.getInstance().resourceManager.getResource(id).orElseThrow().open().use {
                requireNotNull(ImageIO.read(it)).also { image -> require(image.width == 16 && image.height == 16) }
            }

        // A resource pack may supply a different resolution or a single shared design.
        // In that case keep the normal station transaction available.
        fun load(cut: Lapidary.Cut, metal: String, tier: Int, ring: Boolean): JewelrySetting? = runCatching {
            val kind = if (ring) "ring" else "necklace"
            fun id(gem: String) = TemperAndTang.id("textures/item/${Lapidary.styles[tier]}_${metal}_${gem}_$kind.png")
            val texture = id(cut.stone)
            val other = id(if (cut.stone == "emerald") "amethyst" else "emerald")
            JewelrySetting(cut, metal, tier, ring, texture, read(texture), read(other))
        }.getOrNull()
    }

    private fun x(i: Int) = 8.5f + (i % 16 - 8) * UNIT
    private fun z(i: Int) = 5f + (8 - i / 16) * UNIT
    private val solid = (0..255).filter { pixels.getRGB(it % 16, it / 16) ushr 24 != 0 }
    // Compare two cuts on the same band, leaving mixed-metal accents intact.
    private val stone = BooleanArray(256) { i ->
        val col = i % 16
        val row = i / 16
        i in solid && (if (ring) col <= 9 && row <= 9 else row >= 7) &&
            pixels.getRGB(col, row) != contrast.getRGB(col, row)
    }
    private val gem = solid.filter { stone[it] }
    private val band = solid.filterNot { stone[it] }.sortedBy {
        val color = pixels.getRGB(it % 16, it / 16)
        ((color shr 16) and 255) * 3 + ((color shr 8) and 255) * 6 + (color and 255)
    }
    init { require(gem.isNotEmpty() && band.isNotEmpty()) }

    private val dark = band[band.size / 5]
    private val mid = band[band.size * 3 / 5]
    private val bright = band[band.size * 4 / 5]
    private val highlight = band[band.size * 19 / 20]
    private val left = gem.minOf(::x)
    private val right = gem.maxOf(::x) + UNIT
    private val back = gem.maxOf(::z)
    val seatX = gem.sumOf { x(it).toDouble() }.toFloat() / gem.size + UNIT / 2
    val seatZ = gem.sumOf { z(it).toDouble() }.toFloat() / gem.size - UNIT / 2
    private val socket = IntArray(256) { i ->
        if (!stone[i]) i else band.minBy { hypot(x(i) - x(it), z(i) - z(it)) }
    }
    private fun has(col: Int, row: Int) = col in 0..15 && row in 0..15 && stone[row * 16 + col]
    private data class Point(val x: Float, val z: Float)
    private data class Edge(val x: Float, val z: Float, val dx: Int, val dz: Int, val corner: Int)

    private val edges = buildList {
        for (i in gem) for ((dx, dz) in listOf(0 to 1, 1 to 0, 0 to -1, -1 to 0)) {
            val col = i % 16
            val row = i / 16
            if (has(col + dx, row - dz)) continue
            val corner = if (dz == 0) 0 else listOf(-1, 1).firstOrNull {
                !has(col + it, row) && !has(col + it, row - dz)
            } ?: 0
            add(Edge(x(i) + UNIT / 2, z(i) - UNIT / 2, dx, dz, corner))
        }
    }
    private val path = edges.map { Point(it.x + it.dx * .264f, it.z + it.dz * .264f) }
        .sortedBy { (atan2(it.x - seatX, it.z - seatZ) + 2 * PI) % (2 * PI) }
    private val shoulders = band.filter { has(it % 16 - 1, it / 16) || has(it % 16, it / 16 - 1) }
    private val bail = gem.filter { z(it) == back }.let { (x(it.first()) + x(it.last()) + UNIT) / 2 }
    private val anchors = buildList {
        val bottom = gem.maxOf { it / 16 }
        for (j in 0..3) {
            val dx = if (j == 0 || j == 3) -1 else 1
            val dz = if (j < 2) 1 else -1
            val col = if (dx < 0) gem.minOf { it % 16 } else gem.maxOf { it % 16 }
            val row = if (dz > 0) gem.first() / 16 else bottom
            val i = gem.minBy {
                val a = it % 16 - col
                val b = it / 16 - row
                a * a + b * b
            }
            add(Point(x(i) + if (dx > 0) UNIT else 0f, z(i) - if (dz < 0) UNIT else 0f))
        }
        if (tier == 2) for (side in listOf(left - .29f, right + .29f))
            for (offset in listOf(.24f, -.24f)) add(Point(side, seatZ + offset))
    }

    private val period = if (tier == 2) .355f else .465f
    private val toolEnd = 3 + period * anchors.size
    val duration = toolEnd + 1.31f
    var time = 0f
    fun caption(age: Float) = when {
        age < 1.4f -> if (ring) "band" else "chain"
        age < 2.87f -> "seat"
        age >= toolEnd + .14f -> "polish"
        tier == 1 -> "burnish"
        tier == 2 && age > 3 + 4 * period -> "engrave"
        else -> "prongs"
    }

    private var lastContact = -1
    private var seated = false
    private var polished = false

    private fun contactSound(view: StationView, age: Float, phase: Float) {
        if (!seated && age >= 2.47f) {
            view.playSound(SoundEvents.AMETHYST_BLOCK_HIT, "bezel", .27f, 1.65f)
            seated = true
        }
        val index = floor(phase - .24f).toInt()
        if (index in anchors.indices && index > lastContact && age < toolEnd) {
            if (tier == 1 || index >= 4) {
                view.playSound(SoundEvents.BRUSH_GENERIC, "bezel", .10f, 1.48f)
            } else {
                view.playSound(SoundEvents.AMETHYST_BLOCK_HIT, "bezel", .16f, 1.25f + index * .07f)
            }
            lastContact = index
        }
        if (!polished && age >= toolEnd + .28f) {
            view.playSound(SoundEvents.BRUSH_GENERIC, "bezel", .13f, 1.34f)
            polished = true
        }
    }

    fun showTool(view: StationView, age: Float) {
        val phase = (age - 3) / period
        contactSound(view, age, phase)
        val size = ease((age - 2.75) / .32) * ease((toolEnd + .21 - age) / .30)
        if (size <= 0) {
            view.node("setter").ifPresent { it.setVisible(false) }
            return
        }
        if (tier == 1) {
            // Follow the contour, inclining the handle away from the stone.
            val progress = (phase / 4).coerceIn(0f, 1f)
            val f = progress * path.size
            val i = f.toInt()
            val a = path[i % path.size]
            val b = path[(i + 1) % path.size]
            val angle = progress * 2 * PI.toFloat()
            val push = ease(phase / .23) * ease((4 - phase) / .19)
            view.tool("setter", a.x + (b.x - a.x) * (f - i), 17.343f + .62f * (1 - push) + .018f * sin(angle * 4),
                a.z + (b.z - a.z) * (f - i), -14 + 54 * cos(angle), -52 * sin(angle), size)
            return
        }
        val index = phase.toInt().coerceIn(anchors.indices)
        val u = (phase - index).coerceIn(0f, 1f)
        val move = ease((u - .65) / .35)
        val force = ease((u - .02) / .28) * ease((.82 - u) / .26)
        val a = anchors[index]
        val b = anchors[minOf(index + 1, anchors.lastIndex)]
        val x = a.x + (b.x - a.x) * move
        val z = a.z + (b.z - a.z) * move
        val out = (1 - force) * .13f
        view.tool("setter", x + (x - seatX) * out, 17.49f + .57f * (1 - force) + 1.2f * (1 - size),
            z + (z - seatZ) * out, 27 + 6 * force, ((seatX - x) * 21).coerceIn(-28f, 28f), size)
    }

    fun draw(pose: PoseStack.Pose, buffer: VertexConsumer, light: Int) {
        // After the transaction Diegesis draws the result. Only its bench fittings remain.
        val mesh = SettingMesh(pose, buffer, light)
        if (time < duration) form(mesh)
        if (time > 1.31f) fit(mesh)
    }

    private fun form(mesh: SettingMesh) {
        val lay = ease(time / .59)
        val bend = ease((time - .3) / 1.04)
        val lock = ease((time - 2.48) / .64)
        val radius = if (ring) 4.55f else 5.25f
        val start = if (ring) .78f else PI.toFloat()
        val k = max(.002f, bend)
        val ca = cos(start * bend)
        val sa = sin(start * bend)
        val size = UNIT + .09f * (1 - bend)
        for (i in solid) {
            // Unroll the original sprite around its opening, then curl back into the exact inventory outline.
            val x = i % 16 - 7.5f
            val z = 7.5f - i / 16
            val dx = x - if (ring) 1f else -.5f
            val dz = z + if (ring) 1f else -.65f
            val angle = atan2(dx, dz) - start
            val theta = atan2(sin(angle), cos(angle))
            val r = radius / k + hypot(dx, dz) - radius
            val u = r * sin(k * theta) * (.64f + .36f * bend)
            val v = r * cos(k * theta) - radius / k + radius * bend
            val xx = 11 - 2.5f * lay + UNIT * (u * ca + v * sa + (x - dx) * bend)
            val zz = 12.75f - 7.75f * lay + UNIT * (v * ca - u * sa + (z - dz) * bend)
            val socketOnly = stone[i] && time < 2.48f
            val offset = when {
                socketOnly -> -.105f * ease((time - 1.2) / .25)
                stone[i] -> .21f * (1 - lock)
                else -> 0f
            }
            val h = 17.45f + sin(lay * PI.toFloat()) * 1.65f - .215f * lay + .00012f * i * (1 - bend) + offset
            mesh.box(xx, zz, size, size, h, if (socketOnly) socket[i] else i, if (socketOnly) 117 else 255, h - .35f)
        }
    }

    private fun closed(index: Int) = ease(((time - 3) / period - index - .22) / .33)

    private fun fit(mesh: SettingMesh) = with(mesh) {
        val rise = ease((time - 1.31) / .32)
        val lock = ease((time - 3) / 1.8)
        val lip = rise * when (tier) {
            1 -> .188f - .036f * lock
            2 -> .102f
            else -> .059f
        }
        val height = FLOOR + rise * when (tier) {
            1 -> .181f - .045f * lock
            2 -> .10f
            else -> .052f
        }
        for ((cx, cz, dx, dz, corner) in edges) {
            val step = UNIT / 2 + lip / 2
            val x = cx + step * dx
            val z = cz + step * dz
            val h = height + .003f * (if (dx == 1) 1 else if (dz == -1) 2 else if (dx == -1) 3 else 0)
            val color = if (tier == 0) dark else if (dz > 0 || dx > 0) bright else mid
            box(x, z, if (dx == 0) UNIT else lip, if (dz == 0) UNIT else lip, h, color, if (tier == 0) 170 else 247)
            if (tier == 1 && corner != 0) box(cx + corner * step, z, lip, lip, h + .005f, color, 235)
            if (tier != 0) {
                val edge = .054f * rise
                box(cx + (UNIT + edge) * dx / 2, cz + (UNIT + edge) * dz / 2,
                    if (dx == 0) UNIT else edge, if (dz == 0) UNIT else edge, h + .012f, dark, 182)
            }
        }
        if (ring) {
            val h = FLOOR + rise * if (tier == 2) .143f else .102f
            for (i in shoulders) box(x(i) + UNIT / 2, z(i) - UNIT / 2, UNIT, UNIT, h, i, 235)
        } else {
            val h = FLOOR + .21f * rise
            val w = if (tier == 2) .34f else .26f
            box(bail, back + .31f, .37f, .41f, h - .116f, dark, 145)
            box(bail - w, back + .29f, .17f, .59f, h, mid, 247)
            box(bail + w, back + .29f, .17f, .59f, h, bright, 247)
            box(bail, back + .56f, w * 2 + .16f, .164f, h + .014f, bright, 249)
            box(bail, back + .065f, w * 2 + .14f, .166f, h + .023f, mid, 235)
        }
        if (tier == 1) return@with
        for ((i, point) in anchors.withIndex()) {
            val (x, z) = point
            val p = closed(i)
            if (i < 4) {
                val dx = if (i == 0 || i == 3) -1 else 1
                val dz = if (i < 2) 1 else -1
                val w = if (tier == 0) .22f else .245f
                val h = FLOOR + rise * (.316f - .114f * p)
                box(x + dx * .05f, z + dz * .05f, w + .046f, w + .046f, h - .081f, mid, 225)
                box(x + dx * (.041f - .082f * p), z + dz * (.041f - .082f * p), w, w, h, bright)
                box(x + dx * (.03f - .101f * p), z + dz * (.03f - .101f * p), w * .62f, w * .62f, h + .03f, highlight)
            } else {
                val side = if (i < 6) -1 else 1
                val h = FLOOR + .182f * rise
                box(x, z, .42f, .48f, h, mid, 234)
                box(x + side * .18f, z + if (i % 2 == 0) -.099f else .099f, .20f, .28f, h + .01f, bright, 232)
                if (p > 0) {
                    box(x, z, .24f * p, .24f * p, h + .019f, dark, 141)
                    box(x, z, .118f * p, .118f * p, h + .038f, highlight)
                }
            }
        }
    }
}

/** Sample texel centers from the selected item's texture without resampling its facets. */
private class SettingMesh(private val pose: PoseStack.Pose, private val buffer: VertexConsumer, private val light: Int) {
    private val scale = 1f / (16 * pose.pose().getColumn(0, Vector4f()).length())
    private var u = 0f
    private var v = 0f

    private fun point(x: Float, y: Float, z: Float, shade: Int) {
        buffer.addVertex(pose, x * scale, y * scale, z * scale).setColor(shade, shade, shade, 255)
            .setUv(u, v).setUv1(0, 10).setLight(light).setNormal(pose, 0f, 1f, 0f)
    }

    fun box(cx: Float, cz: Float, width: Float, depth: Float, h: Float, pixel: Int, shade: Int = 255, base: Float = 16.995f) {
        u = (pixel % 16 + .5f) / 16
        v = (pixel / 16 + .5f) / 16
        val l = cx - width / 2
        val r = cx + width / 2
        val f = cz - depth / 2
        val b = cz + depth / 2
        point(l, h, f, shade); point(l, h, b, shade); point(r, h, b, shade); point(r, h, f, shade)
        val front = shade * 6 / 10
        point(l, h, f, front); point(r, h, f, front); point(r, base, f, front); point(l, base, f, front)
        val side = shade * 7 / 10
        point(l, h, f, side); point(l, base, f, side); point(l, base, b, side); point(l, h, b, side)
        point(r, h, f, side); point(r, h, b, side); point(r, base, b, side); point(r, base, f, side)
    }
}

package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.WorkshopGraphics
import com.bareminimumstudios.temperandtang.platform.workshopText
import com.pockyl.diegesis.impl.client.focus.FocusScreen
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import kotlin.math.roundToInt

internal val detailedWorkshopFeedback: Boolean
    get() = com.bareminimumstudios.temperandtang.TemperAndTang.config.run {
        detailedWorkshopHud.get()
    }

/** Draw all workshop feedback on one GUI pixel grid, independent of world perspective. */
internal class WorkshopMeter {
    val detailed get() = detailedWorkshopFeedback
    var gauge = false
    var left: Component? = null
    var right: Component? = null
    var total = 1
    var done = 0
    var partial = 0
    var ready = false
    var warning = false
    var word: Component? = null
    var ink = WorkshopText.STAGE
    var direction = 0
    var cueHeight = .30f
    var age = 0.0
    var duration = 0.0
    var hold = 0
    private var finishedAt = 0L
    private val config get() = com.bareminimumstudios.temperandtang.TemperAndTang.config
    fun finish(success:Boolean) { finishedAt = if (success) System.nanoTime() else 0L }
    private var shine = -1.0
    var smooth = false
    private var previousFrame = 0L
    private var fillPercent = 0.0

    // Keep the leading edge within one percentage point of measured progress.
    // Precision prompts and discrete steps never use this path.
    private fun fill():Double {
        val now = System.nanoTime()
        val goal = partial.coerceIn(0,100).toDouble()
        val dt = (now-previousFrame)*1e-9
        previousFrame = now
        fillPercent = if (!smooth || config.reducedStationMotion.get() || dt>.12 || goal<=fillPercent) goal
            else (goal-(goal-fillPercent)*kotlin.math.exp(-dt*30)).coerceAtLeast(goal-1)
        return fillPercent
    }

    // Use the vanilla font grid. The one-pixel stroke keeps small labels legible over
    // grass, fire and pale work surfaces without painting rectangles over the model.
    private fun lettering(g:WorkshopGraphics, font:net.minecraft.client.gui.Font,
                          text:Component, x:Int, y:Int, rgb:Int, opacity:Int=255) {
        if (opacity<8) return
        val shape = Component.literal(text.string).visualOrderText
        val shade = (opacity*9/10 shl 24) or 0x181412
        g.workshopText(font,shape,x-1,y,shade,false)
        g.workshopText(font,shape,x+1,y,shade,false)
        g.workshopText(font,shape,x,y-1,shade,false)
        g.workshopText(font,shape,x,y+1,shade,false)
        g.workshopText(font,text.visualOrderText,x,y,(opacity shl 24) or rgb,false)
    }

    private fun track(g:WorkshopGraphics, x:Int, y:Int, span:Int) {
        // One dark groove. A moving stroke only previews the current step.
        val divisions = if (total <= span/5) total else 1
        val count = if (shine>=0) total else done.coerceIn(0,total)
        val full = (span.toLong()*count/total).toInt()
        val stop = if (partial<=0) full else (span*(count + fill()/100.0)/total).roundToInt().coerceIn(full,span)
        val dark = 0xF51A1412.toInt()
        g.fill(x-1,y-2,x+span+1,y+3,dark)
        g.fill(x,y-1,x+span,y+2,0xFF52443B.toInt())
        g.fill(x,y-1,x+span,y,0xFF382E29.toInt())
        fun inlay(start:Int, end:Int, edge:Int, face:Int, base:Int) {
            if (end<=start) return
            g.fill(x+start,y-1,x+end,y,edge or -0x1000000)
            g.fill(x+start,y,x+end,y+1,face or -0x1000000)
            g.fill(x+start,y+1,x+end,y+2,base or -0x1000000)
        }
        inlay(0,full,0xE9C68B,0xCC9853,0x966331)
        when {
            warning -> inlay(full,stop,0xEAB395,0xCF7D58,0x934638)
            ready -> inlay(full,stop,0xB2E6C3,0x75BD9B,0x437865)
            else -> inlay(full,stop,0xFFE1A1,0xEAB566,0xBB803C)
        }
        if (shine>=0 && !config.reducedStationMotion.get()) {
            val n = (shine*(span-3)).roundToInt()
            inlay(n,n+3,0xFFF3BA,0xFFDB91,0xCB904F)
        }
        for (i in 1 until divisions) {
            val at = x+i*span/divisions
            g.fill(at,y-1,at+1,y+2,dark)
        }
        for (a in intArrayOf(x-3,x+span+1)) {
            g.fill(a-1,y-2,a+3,y+3,dark)
            g.fill(a,y-3,a+2,y+4,dark)
            g.fill(a,y-2,a+2,y+3,0xFF9A734A.toInt())
            g.fill(a,y-2,a+2,y-1,0xFFDFBB82.toInt())
        }
    }

    fun draw(g:WorkshopGraphics, headerEnd:Int) {
        val mc = Minecraft.getInstance()
        val font = mc.font
        val width = mc.window.guiScaledWidth
        val height = mc.window.guiScaledHeight
        if (left!=null && done<total) finishedAt=0L
        val t = (System.nanoTime()-finishedAt)*1e-9
        shine = if (finishedAt!=0L && t in 0.0..0.32) t/.32 else -1.0
        val empty = if (shine>=0) Component.empty() else null
        val title = (left ?: empty)?.let { if (config.minimalWorkshopHud.get() && !warning) Component.empty() else it }
        val value = right ?: empty
        var ceiling = headerEnd+4
        if ((detailed || gauge) && title!=null && value!=null && total>0) {
            var top = height
            for (slot in 0 until 36) {
                val center = FocusScreen.slotCenter(slot)
                if (center[0]>=0 && center[1] in 1..height) top = minOf(top,center[1]-13)
            }
            // Keep the axis stationary when the count, time or quality changes.
            val padding = maxOf(72,font.width(title),font.width(value))+15
            val span = if (detailed) minOf(84,width-padding*2) else minOf(64,width-24)
            val stack = detailed && span<48
            val bar = if (stack) minOf(width-24,84) else span
            val x = (width-bar)/2
            // Diegesis can still show the carried slot with the inventory collapsed.
            val lower = minOf((height*.86f).roundToInt(),height-44,top-9)
            val upper = lower < height*.74f
            val y = if (upper) headerEnd+10+(if (stack) 11 else 0) else lower
            val ty = y-4-(if (stack) 11 else 0)
            if (upper) ceiling = y+10
            if (bar>=16 && y+6<top) {
                track(g,x,y,bar)
                if (detailed) {
                    val a = if (stack) (width-font.width(title)-font.width(value)-12)/2 else x-10-font.width(title)
                    val b = if (stack) a+font.width(title)+12 else x+bar+10
                    lettering(g,font,title,a,ty,0xFFF0D6)
                    lettering(g,font,value,b,ty,if (warning) WorkshopText.COST else 0xDEE1CE)
                }
            }
        }
        val message = word ?: return
        val span = font.width(message)
        val x = ((width-span)/2 + direction*(height*.115f).roundToInt()).coerceIn(5,maxOf(5,width-span-5))
        // Immediate prompts stay solid. Only a completed action lifts and fades.
        val lift = if (duration>0 && !config.reducedStationMotion.get()) (4*(age/.28).coerceIn(0.0,1.0)).roundToInt() else 0
        val opacity = if (duration>0) (255*((duration-age)/.14).coerceIn(0.0,1.0)).roundToInt() else 255
        val y = maxOf(ceiling,(height*cueHeight).roundToInt()-lift)
        lettering(g,font,message,x,y,ink,opacity)
        if (hold>0) {
            g.fill(x-1,y+10,x+span+1,y+13,0xD51D1814.toInt())
            g.fill(x,y+11,x+span*hold.coerceAtMost(100)/100,y+12,0xFFB3D9BC.toInt())
        }
    }
}

package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.client.Minecraft
import net.minecraft.nbt.CompoundTag
import org.joml.Vector3f
import kotlin.math.abs

/** A single pointer capture for the focused workshop. Inventory drags stay with Diegesis. */
internal object WorkshopHands {
    enum class Tool { HAMMER, BELLOWS, HATCH, STONE }
    private var view: StationView? = null
    private var tool: Tool? = null
    private var origin = 0f
    private var initial = 0f
    private var startY = 0f
    private var forge = false
    private var hammer = false
    private var armed = false
    private var craft: JewelerView? = null
    private var stove: FirePresentation? = null
    private var travel = 0f
    private var lift = 0f
    private var side = 0
    private var raised=false
    private var waitingUntil=0L
    private var compressed = false
    private var lastZ=0f
    fun contact(v:StationView):Boolean {
        if (view!==v || waitingUntil==0L) return false
        val pending = System.nanoTime()<waitingUntil
        waitingUntil=0L
        return pending
    }
    private fun empty() = Minecraft.getInstance().player?.containerMenu?.carried?.isEmpty == true
    fun open(v: StationView, fire: FirePresentation? = null, bench: JewelerView? = null) {
        clear()
        view = v
        stove = fire
        craft = bench
        forge = v.node("furnace_body").isPresent
        hammer = fire == null && bench == null
    }
    fun close(v: StationView) { if (v === view) clear() }
    private fun clear() {
        view = null
        tool = null
        craft = null
        stove = null
        armed = false
        waitingUntil=0L
        raised=false
        travel = 0f
        lift = 0f
        side = 0
    }
    fun active(v: StationView) = view === v && tool != null
    fun on(v:StationView, what:Tool) = view === v && tool == what
    fun height(v:StationView, working:Boolean): Float {
        if (view !== v) return 0f
        armed = working
        if (!working) {
            lift=0f
            if (tool==Tool.HAMMER) tool=null
        }
        return lift
    }
    fun aim(v:StationView) = if (on(v,Tool.HAMMER)) side else 0
    fun compression(v:StationView) = if (on(v,Tool.BELLOWS)) travel else 0f
    fun press(button:Int, x:Double, y:Double):Boolean {
        val v = view ?: return false
        if (button!=0 || !v.isFocused || PatternPicker.active!=null || !empty() || Minecraft.getInstance().player?.isShiftKeyDown == true) return false
        if (tool!=null) return true
        val window=Minecraft.getInstance().window
        origin=x.toFloat()/window.guiScaledWidth
        startY=y.toFloat()/window.guiScaledHeight
        fun at(h:Float) = v.screenOn(origin,startY,h).orElse(null)
        travel = 0f
        compressed = false
        side = 0
        tool = when {
            hammer && armed -> {
                val p=at(13.5f) ?: return false
                if (p.x !in -.5f..16.5f || p.z !in 3f..18f) return false
                lastZ=p.z
                raised=p.z>=12.0f
                lift=((p.z-9.7f)/4.5f).coerceIn(0f,1f)
                Tool.HAMMER
            }
            stove!=null -> {
                val fire=stove ?: return false
                val p=at(if(forge) 14.1f else 3.5f) ?: return false
                val top=at(11.1f)
                initial=fire.doorAngle
                val cx=if (forge) 8f else 10.84f
                val doorX=cx - (if (forge) 10.8f else 7.2f)*initial
                val reach = if (initial > .5f) 3.1f else if(forge) 6.7f else 3.6f
                when {
                    !forge && top!=null && top.x in 20f..32.7f && top.z in 4.5f..14.5f -> Tool.BELLOWS
                    abs(p.x-doorX) < reach &&
                        abs(p.z-(if(forge) 8.2f else .6f)+(if(forge)4f else 2.7f)*initial) < 4f -> Tool.HATCH
                    else -> return false
                }
            }
            craft!=null -> {
                val p=at(18.8f) ?: return false
                if (abs(p.x-23f)>3f || abs(p.z-8f)>3f || craft?.takeStone()!=true) return false
                Tool.STONE
            }
            else -> return false
        }
        return true
    }

    private fun steer(v:StationView,x:Float,y:Float):Vector3f? {
        val h = when(tool) {
            Tool.HATCH -> {
                travel = (x-origin)*8.5f
                stove?.dragDoor((initial+travel).coerceIn(0f,1f))
                return null
            }
            Tool.BELLOWS -> {
                travel = ((y-startY)*10f).coerceIn(0f,1f)
                if (travel < .2f) compressed = false
                if (!compressed && travel >= .72f && y < .86f && abs(x-origin) < .15f) {
                    compressed = true
                    if (v.state().data().stringOrEmpty("status")=="heating") v.sendAction("pump",CompoundTag())
                }
                return null
            }
            Tool.HAMMER -> 13.5f
            Tool.STONE -> 18.8f
            null -> return null
        }
        val p = v.screenOn(x,y,h).orElse(null) ?: return null
        if(tool==Tool.HAMMER) {
            // Looking down on the anvil, screen-down crosses towards lower local Z.
            val over=p.x in 3f..13f && p.z in 2f..21f
            val now=System.nanoTime()
            if (p.z>=12f && over) raised=true
            side=when {
            p.x > 8.55f -> -1
            p.x < 7.45f -> 1
            else -> 0
        }
            lift=((p.z-9.7f)/4.5f).coerceIn(0f,1f)
            if (armed && raised && lastZ>9.7f && p.z<=9.7f) {
                raised=false
                if (over && now>=waitingUntil) {
                    if (side!=0 && v.state().data().intOrZero("hammer_face")!=0)
                        v.sendAction(if(side<0) "left_face" else "right_face",CompoundTag())
                    waitingUntil=now+400_000_000L
                    v.sendAction("strike",CompoundTag())
                }
            }
            lastZ=p.z
        }
        if(tool==Tool.STONE) craft?.followStone(p.x,p.z)
        return p
    }
    fun frame(v:StationView) {
        if(view!==v) return
        if (tool!=null) {
            if (!v.isFocused || !empty() || PatternPicker.active!=null) {
                cancel()
            } else {
                val mc=Minecraft.getInstance()
                steer(v,(mc.mouseHandler.xpos()/mc.window.screenWidth.coerceAtLeast(1)).toFloat(),
                    (mc.mouseHandler.ypos()/mc.window.screenHeight.coerceAtLeast(1)).toFloat())
            }
        }
        if (tool!=Tool.HAMMER) lift=0f
    }
    private fun cancel() {
        if(tool==Tool.HATCH) stove?.endDrag(initial>.5f)
        if(tool==Tool.STONE) craft?.dropStone(false)
        tool=null
    }
    fun release(button:Int,x:Double,y:Double):Boolean {
        if(button!=0) return false
        val heldTool=tool ?: return false
        val v=view ?: return false
        if(!v.isFocused || !empty() || PatternPicker.active!=null) { cancel(); return true }
        val w=Minecraft.getInstance().window
        val u=x.toFloat()/w.guiScaledWidth
        val t=y.toFloat()/w.guiScaledHeight
        // A quick downstroke can cross the face between the last frame and mouse-up.
        // Sample the final position; releasing above the work still does nothing.
        val p=steer(v,u,t)
        when(heldTool) {
            Tool.HATCH -> stove?.endDrag(if(abs(travel)<.09f) initial<.5f else initial+travel>.5f)
            Tool.BELLOWS -> Unit
            Tool.HAMMER -> raised=false
            Tool.STONE -> craft?.dropStone(p!=null && p.x in 4.75f..12.25f && p.z in 1.25f..8.75f)
        }
        tool=null
        return true
    }
}

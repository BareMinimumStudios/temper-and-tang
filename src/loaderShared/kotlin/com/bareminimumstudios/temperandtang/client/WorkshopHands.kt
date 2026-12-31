package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import com.bareminimumstudios.temperandtang.content.WorkshopBlock
import com.pockyl.diegesis.api.client.DiegesisClient
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.core.BlockPos
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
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
    private var pointerSide = 0
    private var lastPointerFace: Int? = null
    fun selectFace(v: StationView, face: Int) {
        if (on(v, Tool.HAMMER)) side = face
    }
    private var raised=false
    private var waitingUntil=0L
    private var compressed = false
    private var pumpedOnDrag = false
    private var tapStart = 0L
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
    private val redraws = mutableMapOf<BlockPos, Any>()
    fun close(v: StationView) {
        HandbookControl.leave(v)
        if (v === view) clear()
        // A section built while the station was hidden can finish after Diegesis
        // restores it. Rebuild just the occupied blocks after the camera settles.
        val mc = Minecraft.getInstance()
        val level = mc.level ?: return
        val pos = v.pos().immutable()
        val request = Any()
        redraws[pos] = request
        CompletableFuture.delayedExecutor(750, TimeUnit.MILLISECONDS, mc).execute {
            if (!redraws.remove(pos, request) || mc.level !== level || !level.hasChunkAt(pos)) return@execute
            val scene = DiegesisClient.station(pos).orElse(null)
            if (scene != null && (scene.isFocused || scene.isBlockHidden)) return@execute
            if (level.getBlockState(pos).block !is WorkshopBlock) return@execute
            for (part in WorkshopBlock.span(level, pos) + pos) {
                val state = level.getBlockState(part)
                level.sendBlockUpdated(part, state, state, 8)
            }
        }
    }
    private fun clear() {
        AnvilPrompt.clear()
        view = null
        lastPointerFace = null
        tapStart = 0L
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
    fun releaseHammer(v: StationView) {
        if (on(v, Tool.HAMMER)) {
            lift = 0f
            cancel()
        }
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
    fun currentFace(v: StationView): Int =
        if (on(v, Tool.HAMMER) && side != 0) side else v.state().data().intOrZero("hammer_aim")
    fun compression(v: StationView): Float {
        if (view !== v) return 0f
        val drag = if (tool == Tool.BELLOWS) travel else 0f
        if (tapStart == 0L) return drag
        val phase = (System.nanoTime() - tapStart) / 480_000_000f
        if (phase >= 1f) {
            tapStart = 0L
            return drag
        }
        val stroke = if (phase < .35f) phase / .35f else (1f - phase) / .65f
        return maxOf(drag, stroke * stroke * (3f - 2f * stroke))
    }
    private fun pump(v: StationView) {
        if (v.state().data().stringOrEmpty("status") == "heating") v.sendAction("pump", CompoundTag())
    }
    fun press(button:Int, x:Double, y:Double):Boolean {
        val v = view ?: return false
        if (button!=0 || !v.isFocused || PatternPicker.active!=null || !empty() || Minecraft.getInstance().player?.isShiftKeyDown == true) return false
        if (tool!=null) return true
        if (AnvilPrompt.press(v, x, y)) return true
        val window=Minecraft.getInstance().window
        origin=x.toFloat()/window.guiScaledWidth
        startY=y.toFloat()/window.guiScaledHeight
        fun at(h:Float) = v.screenOn(origin,startY,h).orElse(null)
        travel = 0f
        compressed = false
        pumpedOnDrag = false
        side = 0
        pointerSide = 0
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
                    pumpedOnDrag = true
                    pump(v)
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
            // A/D can change the face mid-drag. Vertical travel must not undo it.
            val nextSide = when {
                p.x > 8.55f -> -1
                p.x < 7.45f -> 1
                else -> 0
            }
            if (nextSide != pointerSide) {
                pointerSide = nextSide
                side = nextSide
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
    /** Refresh the side hint only on a change of pointer aim or input method. */
    fun frame(v:StationView): Boolean {
        if(view!==v) return false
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
        val face = if (tool == Tool.HAMMER && v.state().data().intOrZero("hammer_face") != 0) currentFace(v) else null
        if (face == lastPointerFace) return false
        lastPointerFace = face
        return true
    }
    private fun cancel() {
        if(tool==Tool.HATCH) stove?.endDrag(initial>.5f)
        if(tool==Tool.STONE) craft?.dropStone(false)
        tool=null
    }
    fun release(button:Int,x:Double,y:Double):Boolean {
        if(button!=0) return false
        if (view?.let { AnvilPrompt.release(it, x, y) } == true) return true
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
            Tool.BELLOWS -> if (!pumpedOnDrag && abs(u - origin) < .08f && abs(t - startY) < .05f) {
                tapStart = System.nanoTime()
                pump(v)
            }
            Tool.HAMMER -> raised=false
            Tool.STONE -> craft?.dropStone(p!=null && p.x in 4.75f..12.25f && p.z in 1.25f..8.75f)
        }
        tool=null
        return true
    }
}

package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.content.WorkshopDisplay
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.bareminimumstudios.temperandtang.station.Tiller
import com.bareminimumstudios.temperandtang.station.Tiller.Stage
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.pockyl.diegesis.api.client.StationView
import org.joml.Vector4f
import kotlin.math.*

/** Small textured planes in the bench's own coordinate system. No screen-space meter. */
internal class BowyerBoard {
    private val limb = skin("limb")
    private val stock = skin("stock")
    private val prod = skin("prod")
    private val lock = skin("lock")
    private val trigger = skin("trigger")
    private var crossbow = false
    private var refit = false
    private val radius get() = if (crossbow) 5.8f else 7.2f
    private val knife = skin("knife")
    private val point = skin("head")
    private val feather = skin("vane")
    private fun skin(name: String) = TemperAndTang.id("textures/block/bowyer_$name.png")
    private var stage = Stage.IDLE
    private var side = 0
    private var left = 0f
    private var right = 0f
    private var lift = 0f
    private var grain = 0
    var belowGoal = false
    private var rank = 0
    private var steady = 0
    private var pressure = 0f
    private var x = 0f
    private var y = 0f
    private var held = false
    private var phaseStart = 0.0
    private var last = 0.0
    private var time = 0f
    private var flash = false
    private var cuts = 0
    private var actions = 0
    private var stroke = 0
    private var flakeStart = -10.0
    private var flakeSide = 0
    var canRelease = false
        private set

    private var seatingUntil = 0.0
    private var bindingStart = 0.0
    private var arrowUntil = 0L

    fun clear() {
        stage = Stage.IDLE
        held = false
        canRelease = false
        flakeStart = -10.0
        arrowUntil = 0L
        seatingUntil = 0.0
    }

    // Only show a joined arrow after the server has produced a real stack.
    fun revealArrow(): Boolean {
        if (stage == Stage.FEATHER) {
            bindingStart = System.nanoTime()*1e-9
            arrowUntil = System.nanoTime() + 720_000_000L
            stage = Stage.DONE
        }
        return stage == Stage.DONE && System.nanoTime() < arrowUntil
    }
    fun update(v: StationView, now: Stage, px: Int, py: Int, grab: Boolean) {
        val state = v.state()
        grain = state.getControl("grain").toInt()
        rank = state.getControl("fit_rank").toInt()
        steady = state.getControl("steady").toInt()
        val shaft = state.getItem(com.bareminimumstudios.temperandtang.station.BowyerStation.inputs.first())
        refit = shaft.item is net.minecraft.world.item.CrossbowItem
        crossbow = refit || !state.getItem(com.bareminimumstudios.temperandtang.station.BowyerStation.inputs.last()).isEmpty
        val t = System.nanoTime()*1e-9
        val blend = (1.0-exp(-16.0*(t-last).coerceIn(0.0,.1))).toFloat()
        val n = state.getControl("shavings").toInt()
        if (stage == Stage.IDLE) {
            phaseStart = t
            left = 0f
            right = 0f
            lift = 0f
            pressure = 0f
        } else if (n > cuts && (stage == Stage.SHAPE || stage == Stage.BALANCE)) {
            flakeStart = t
            flakeSide = side
        }
        last = t
        cuts = n
        actions = state.getControl("actions").toInt()
        stroke = state.getControl("stroke").toInt().coerceIn(0,95)
        time = (t-phaseStart).toFloat()
        if (stage != now) {
            bindingStart = t
            seatingUntil = 0.0
        } else if (held && !grab && canRelease && (stage == Stage.POINT || stage == Stage.FEATHER || Tiller.Fit.forStage(stage) != null) &&
            Tiller.endpointHint(stage, side, px, py, 0, 0) == Tiller.Hint.NONE) {
            // Keep the fitting in place while the server acknowledges release.
            seatingUntil = t + .25
        }
        stage = now
        side = state.getControl("side").toInt()
        left += (state.getControl("left") - left)*blend
        right += (state.getControl("right") - right)*blend
        lift += ((if (now == Stage.SHAPE || now == Stage.MOUNT || now == Stage.STOCK) 0f else 1f)-lift)*blend
        x = px*.1f
        y = py*.1f
        held = grab
        flash = state.getControl("hint") > 0f
        canRelease = held && !flash && state.getControl("path_ready") > 0f &&
            Tiller.endpointHint(stage, side, px, py, state.getControl("left").toInt(),
                state.getControl("right").toInt(),crossbow,rank,grain) == Tiller.Hint.NONE &&
            Tiller.centered(stage,side,px,py,rank,grain)
        val draw = if (held && !flash && (now == Stage.STRING || now == Stage.TEST)) (y-1.2f).coerceIn(0f,4.2f) else 0f
        pressure = if (held && !flash) draw else pressure * (1f-blend)
    }

    private class Board(val pose: PoseStack.Pose, val buffer: (ResourceLocation)->VertexConsumer) {
        private val unit = 1f/(16f*pose.pose().getColumn(1,Vector4f()).length())
        private var tex = buffer(WorkshopDisplay.white)
        fun use(texture: ResourceLocation = WorkshopDisplay.white) { tex = buffer(texture) }
        private fun vertex(x:Float, y:Float, h:Float, u:Float, v:Float, rgb:Int) {
            tex.addVertex(pose,-x*unit,h*unit,-y*unit)
                .setColor(rgb shr 16 and 255,rgb shr 8 and 255,rgb and 255,255)
                .setUv(u,v).setUv1(0,10).setLight(15728880).setNormal(pose,0f,1f,0f)
        }
        fun strip(a: Float, b: Float, ya: Float, yb: Float, width: Float, h: Float, rgb: Int, u:Float=0f, end:Float=1f, flip:Boolean=false) {
            val top = if (flip) 1f else 0f
            vertex(a,ya-width,h,u,top,rgb)
            vertex(a,ya+width,h,u,1f-top,rgb)
            vertex(b,yb+width,h,end,1f-top,rgb)
            vertex(b,yb-width,h,end,top,rgb)
        }
        fun rect(x:Float,y:Float,w:Float,d:Float,h:Float,c:Int) = strip(x-w,x+w,y,y,d,h,c)
        // Three-pixel inlays share the same shape in every step.
        fun mark(x:Float,y:Float,c:Int) {
            rect(x,y,.59f,.30f,.26f,0x342821)
            rect(x,y,.30f,.59f,.27f,0x342821)
            rect(x,y,.31f,.31f,.30f,c)
        }
        fun arrow(x:Float,y:Float,dx:Float,dy:Float,c:Int) {
            for (i in -1..1) {
                val along = if (i == 0) .14f else -.11f
                val a = x + along*dx - i*.32f*dy
                val b = y + along*dy + i*.32f*dx
                rect(a,b,.29f,.29f,.22f,0x382B23)
                rect(a,b,.215f,.18f,.25f,c)
            }
        }
    }

    private fun curve(at:Float):Float {
        val t = (abs(at)/radius).coerceAtMost(1f)
        val stiff = if (at < 0) left else right
        return -1.7f + pressure*.07f +
            ((if (crossbow) lift*(2.9f-Tiller.spring(grain)*.1f*stiff) else .8f+lift*(2.1f-Tiller.spring(grain)*.1f*stiff))+pressure*.17f)*t*t
    }

    // Ease between pixel rows as the limb flexes, without snapping the tool.
    private fun lerpPixel(y: Float): Float {
        val row = y/.36f
        return (row - .13f*sin(2f*PI.toFloat()*row))*.36f
    }

    private fun drawArrow(p: Board, gold: Int, mint: Int) {
        val unit = .22f
        val seat = Tiller.SEAM*.1f
        val active = stage != Stage.DONE
        val dragging = active && held && !flash
        val now = System.nanoTime()*1e-9
        val ready = !flash && (now < seatingUntil || canRelease)
        val along = when {
            !active || ready -> seat
            dragging -> (x*side).coerceIn(seat-.8f,7.2f)
            else -> 6.8f
        }
        val dy = if (dragging && !ready && abs(y) > .1f) y.coerceIn(-2.5f,2.5f) else 0f
        if (active && now >= seatingUntil) {
            val c = if (canRelease) mint else gold
            p.rect(side*seat,1.1f,.45f,.24f,.1f,0x3D2E24)
            p.rect(side*seat,1.1f,.29f,.13f,.14f,c)
            if (!dragging) p.arrow(side*5.65f,1.1f,-side.toFloat(),0f,gold)
        }

        // One capped shaft stays on the runner, including the wood under the fletching.
        val center = 3*unit
        val half = seat + center
        p.rect(center,0f,half,2*unit,.38f,0x3D2E24)
        p.rect(center,-unit*.5f,half-unit,unit*.5f,.39f,0xE2BE80)
        p.rect(center,unit*.5f,half-unit,unit*.5f,.39f,0x905C34)
        p.rect(seat+4*unit,0f,unit,unit,.4f,0x76412C)
        val fitting = stage == Stage.POINT
        p.use(point)
        p.rect(if (fitting) -along else -seat,if (fitting) dy else 0f,unit*8,unit*8,.41f,0xFFFFFF)
        if (fitting) return

        // The two vanes fan out from a loose pair and tuck behind the same shaft.
        val spread = ((6.8f-along)/2.6f).coerceIn(0f,1f)
        val offset = (1f+2.5f*spread)*unit
        p.use(feather)
        p.strip(along-8*unit,along+8*unit,dy+offset,dy+offset,8*unit,.35f,0xFFFFFF,flip=true)
        p.rect(along,dy-offset,8*unit,8*unit,.36f,0xFFFFFF)
        p.use()
        val turns = ((now-bindingStart)/.08).toInt().coerceIn(0,2)
        fun bind(at: Float, count: Int) {
            for (i in 0 until count) {
                val x = at + unit*i
                p.rect(x,0f,unit*.5f,unit*2,.43f,if (i==0) 0x563528 else 0x895333)
                p.rect(x,-unit*.5f,unit*.5f,unit,.44f,if (i==0) 0xC28948 else 0xF1CD89)
            }
        }
        bind(-seat+4.5f*unit,if (active) turns else 2)
        if (!active) bind(seat-5.5f*unit,turns)
    }

    // The stock and the guides use the same local plane as the server strokes.
    private fun assembly(p: Board, gold: Int, mint: Int, bob: Float) {
        val part = Tiller.Fit.forStage(stage)
        val dragging = held && !flash
        val distance = if (part == null) 0f else when {
            last < seatingUntil -> part.length*.1f
            dragging -> part.travel((x*10).roundToInt(),(y*10).roundToInt()).coerceIn(0,part.length)*.1f
            else -> 0f
        }
        val ready = canRelease || last < seatingUntil
        val c = if (ready) mint else gold
        val stockTop = -3.5f
        // Plane off the two rough edges behind the knife.
        if (stage == Stage.STOCK) {
            val start = ((distance+.7f)/.56f).toInt()
            for (row in start..15) {
                val y0 = stockTop + (row+.5f)*.56f
                p.rect(0f,y0,1.67f,.28f,.012f,0x39251D)
                p.rect(0f,y0,1.44f,.28f,.019f,if (row%4 == 0) 0x905335 else 0xA66B3D)
            }
        }
        p.use(stock)
        p.rect(0f,stockTop+4.48f,4.48f,4.48f,.04f,0xFFFFFF)
        p.use()
        if (part != null) {
            val sx = part.x*.1f
            val sy = part.y*.1f
            val tx = sx+part.dx*part.length*.1f
            val ty = sy+part.dy*part.length*.1f
            val dx = part.dx.toFloat()
            val dy = part.dy.toFloat()
            for (i in -1..1 step 2) {
                val a = tx+i*dy*1.54f
                val b = ty+i*dx*1.54f
                p.rect(a,b,.31f,.32f,.26f,0x32251C)
                p.rect(a,b,.18f,.20f,.29f,c)
            }
            if (!dragging && !ready) {
                val along = part.length*.058f+bob
                p.arrow(sx+dx*along,sy+dy*along,dx,dy,gold)
            }
        }
        if (stage == Stage.STOCK) {
            val blade = -2.6f + distance
            if (dragging && !ready) for (i in 0..3) {
                val f = (time*2.4f+i*.25f)%1f
                p.rect((if (i%2==0) 1 else -1)*(1.22f+f*.95f),blade-f*1.35f,.15f,.11f,.6f,if (i<2) 0xC18649 else 0xE5AF67)
            }
            p.use(knife)
            p.rect(0f,blade,1.95f,1.95f,.46f,0xFFFFFF)
            p.use()
            return
        }
        if (stage == Stage.MOUNT) {
            p.use(prod)
            p.rect(0f,-4.6f+distance,5.8f,.62f,.29f,0xFFFFFF)
            p.use()
            return
        }
        val secured = stage == Stage.STRING || stage == Stage.TEST || refit
        if (stage == Stage.LOCK || stage == Stage.TRIGGER || secured) {
            p.use(lock)
            p.rect(if (stage == Stage.LOCK) -7.5f+distance else 0f,.8f,1.44f,1.44f,.18f,0xFFFFFF)
            p.use()
        }
        if (stage == Stage.TRIGGER) {
            p.use(trigger)
            p.rect(5.5f-distance,3.2f,1.65f,1.65f,.135f,0xFFFFFF)
            p.use()
        }
    }

    // Jig origin is (16,17,7). This strip sits on the recessed face of the wooden rule.
    private fun rule(p:Board, gold:Int, mint:Int) {
        if (actions<=0 || stage==Stage.IDLE || stage==Stage.DONE) return
        val span = 9.36f
        val step = span / actions
        val y = -6.45f
        for (i in 0 until actions) {
            val x = -span/2+step*(i+.5f)
            val half = step*.43f
            val fraction = when {
                i<cuts -> 1f
                i!=cuts || flash -> 0f
                canRelease -> 1f
                held -> stroke*.01f
                else -> 0f
            }
            p.rect(x,y,half,.32f,-.16f,0x503825)
            if (fraction>0f) {
                val color = if (i<cuts) 0xDCAB67 else if (canRelease) mint else gold
                p.rect(x-half*(1f-fraction),y,half*fraction,.22f,-.13f,color)
            }
        }
    }

    fun draw(pose: PoseStack.Pose, buffer: (ResourceLocation)->VertexConsumer) {
        val p = Board(pose,buffer)
        val bob = .10f*sin(time*5f)
        val gold = if (flash) 0xF48B5E else 0xF5C16D
        val mint = 0x96DC9E
        rule(p,gold,mint)
        if (stage == Stage.POINT || stage == Stage.FEATHER || stage == Stage.DONE) {
            drawArrow(p, gold, mint)
            return
        }

        if (crossbow) {
            assembly(p,gold,mint,bob)
            if (stage == Stage.STOCK || stage == Stage.MOUNT) return
        }
        val entry = if (crossbow) 1f else ((time-.02f)/.55f).coerceIn(0f,1f)
        val carry = 1f - entry*entry*(3f-2f*entry)
        val tip = radius - pressure*.16f
        val drawing = stage == Stage.STRING || stage == Stage.TEST
        if (stage == Stage.BALANCE) {
            // Brass pins show how far each limb must bend to match its partner.
            for (end in listOf(-1,1)) {
                val h = curve(end*radius)
                val c = if (end == side) gold else mint
                val peg = end*(radius+.65f)
                p.rect(peg,.34f,.32f,1.57f,.04f,0x402F26)
                p.rect(peg,.34f,.16f,1.32f,.07f,0x805738)
                p.rect(peg,1.2f,.38f,.21f,.09f,mint)
                p.rect(peg,h,.41f,.19f,.13f,c)
            }
            val n = max(left,right).roundToInt()
            for (i in 0 until n) {
                val at = if (crossbow) side*(2.4f+i*.97f) else (i-(n-1)*.5f)*1.12f
                p.rect(at,2.84f,.44f,.44f,.09f,0x3A3023)
                p.rect(at,2.84f,.26f,.26f,.12f,gold)
            }
        }
        // Sample each column as a unit. The end caps sit square on the pins,
        // even while the two limbs have different stiffness.
        val width = tip+carry*2.2f
        val height = (if (crossbow) .15f else .12f)+carry*2.3f+sin(entry*Math.PI.toFloat())*1.5f
        p.use(if (crossbow) prod else limb)
        for (i in 0..31) {
            val f = (i-15.5f)/16f
            val endCap = i < 2 || i > 29
            val at = (f/.90625f).coerceIn(-1f,1f)
            val y0 = curve(at*radius) - carry*(4.8f-2.1f*at*at)
            val y1 = if (endCap) y0 else lerpPixel(y0)
            val u = (i+.5f)/32f
            val half = if (crossbow) .62f else if (endCap) .57f else .69f
            p.strip((i-16)*width/16f,(i-15)*width/16f,y1,y1,half,height,0xFFFFFF,u,u)
        }
        p.use()
        if (entry < .95f || stage == Stage.LOCK || stage == Stage.TRIGGER) return
        if (drawing) {
            val center = 1.2f+pressure
            val goal = Tiller.drawGoal(stage,grain)*.1f
            val color = if (!held || flash) gold else if (canRelease && belowGoal) 0xF37552 else when (Tiller.drawHint(stage, (x*10).roundToInt(), (y*10).roundToInt(),rank,grain)) {
                Tiller.Hint.NONE -> if (canRelease) mint else gold
                Tiller.Hint.LIGHT -> gold
                else -> 0xF37552
            }
            for (end in listOf(-1,1)) {
                val nock = tip * .926f
                val a = if (end < 0) -nock else 0f
                val b = if (end < 0) 0f else nock
                val y0 = if (end < 0) curve(-7.2f) else center
                val y1 = if (end < 0) center else curve(7.2f)
                for (i in 0 until 16) {
                    val dy = y0+(y1-y0)*(i+.5f)/16f
                    val h = (dy + lerpPixel(dy))*.5f
                    val x0 = a + (b-a)*i/16f
                    val x1 = a + (b-a)*(i+1)/16f
                    p.strip(x0,x1,h,h,.22f,.16f,0x49382C)
                    p.strip(x0,x1,h-.06f,h-.06f,.13f,.19f,0xE3CEA1)
                }
                val span = Tiller.window(rank)*.1f
                val pin = end*((if (crossbow) 1.62f else 1.27f)-rank*.062f)
                p.rect(pin,goal,.35f,span+.13f,.21f,0x35281F)
                p.rect(pin,goal,.21f,span,.24f,if (canRelease && belowGoal) 0xF37552 else if (rank<2 || canRelease) mint else gold)
                for (i in 0 until Tiller.settle(rank)/2) {
                    val dot = pin + end*(.62f+i*.45f)
                    p.rect(dot,goal,.23f,.22f,.21f,0x35281F)
                    p.rect(dot,goal,.13f,.13f,.24f,if (steady >= 2*i+2) mint else 0x997148)
                }
            }
            if (!held) p.arrow(0f,goal+bob,0f,1f,gold)
            if (crossbow) {
                p.rect(0f,center,.48f,.32f,.27f,0x362219)
                p.rect(0f,center,.33f,.16f,.30f,color)
                return
            }
            p.rect(0f,center,.74f,.45f,.27f,0x362219)
            p.rect(0f,center,.48f,.24f,.30f,color)
            return
        }
        val sign = side.toFloat()
        val contact = if (held && !flash) (x*sign).coerceIn(.6f,radius-.2f) else 1.25f
        val c = if (held && !flash && abs(y-curve(x))<=Tiller.lane(rank)*.1f) mint else gold
        for (i in 0..1) {
            val mark = sign*((if (crossbow) 2.7f+i*1.5f else 3.25f+i*1.9f)+bob)
            if (abs(mark)>contact+.60f) p.arrow(mark,curve(mark),sign,0f,c)
        }
        // The five brass marks follow the active limb. Leave a cut trail behind the blade.
        for (i in 0..4) {
            val at = sign*(1.55f + (radius-2.1f)*i/4f)
            val done = held && !flash && (abs(at) <= contact || canRelease)
            val edge = curve(at)+1.05f
            p.rect(at,edge,.235f,.19f,.22f,0x34251B)
            p.rect(at,edge,.15f,.105f,.25f,when {
                done && c == mint -> mint
                done -> 0xFF9265
                else -> 0xB18B52
            })
        }
        p.mark(sign*(radius-.42f),curve(sign*(radius-.42f)),if (canRelease) mint else gold)
        val elapsed = (last-flakeStart).toFloat()
        if (elapsed in 0f.. .64f) for (i in 0..3) {
            val a = flakeSide*(2.2f+i*.98f+elapsed*1.3f)
            val b = curve(a)+.55f+elapsed*(1.5f+(i%3)*.65f)
            p.rect(a,b,.22f,.16f,.48f+elapsed*(1.3f-2f*elapsed),if (i%2==0) 0xE4BC7A else 0xB17340)
        }
        p.use(knife)
        p.rect(sign*contact,curve(sign*contact),2.06f,2.06f,.45f,0xFFFFFF)
    }
}

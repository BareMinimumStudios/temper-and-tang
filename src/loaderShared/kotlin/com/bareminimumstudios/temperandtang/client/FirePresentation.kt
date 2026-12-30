package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.workshopPartialTick
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.station.ThermalStations
import com.bareminimumstudios.temperandtang.smithing.WorkshopMotion as Motion
import com.pockyl.diegesis.api.client.StationView
import com.pockyl.diegesis.api.scene.Visual
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.content.WorkshopDisplay
import net.minecraft.world.item.Items
import net.minecraft.client.renderer.BiomeColors
import org.joml.Vector3f
import net.minecraft.core.registries.BuiltInRegistries
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import org.joml.Vector4f
import net.minecraft.sounds.SoundEvents
import kotlin.math.*
import net.minecraft.client.Minecraft
import com.bareminimumstudios.temperandtang.content.WorkshopSupply
import com.bareminimumstudios.temperandtang.smithing.WorkshopFuel
import com.bareminimumstudios.temperandtang.smithing.WorkshopPlans
import com.bareminimumstudios.temperandtang.api.TemperAndTangApi

private fun Float.ramp(start:Float, end:Float) = Motion.ease((this-start)/(end-start))
private fun StationView.paint(id:String, color:Int, alpha:Int=255) {
    node(id).ifPresent {it.setTint((alpha shl 24) or color)}
}
private fun mix(a:Int,b:Int,x:Float):Int {
    fun channel(n:Int):Int {
        val base=(a shr n) and 255
        return (base+(((b shr n) and 255)-base)*x).roundToInt().coerceIn(0,255) shl n
    }
    return channel(0) or channel(8) or channel(16)
}

class FirePresentation {
    private var clock=0f
    private var p=0f
    private var active=false
    private val melt=MoltenCharge()
    private val camera = WorkshopCamera()
    private var latched = false
    private var swing = 0f
    private var linger = 0f
    private var drag:Float?=null
    val doorAngle get()=swing
    internal var remoteDoor = 0f
    fun dragDoor(fraction:Float) { drag=fraction }
    fun endDrag(open:Boolean) {
        drag=null
        latched=open
        linger=0f
    }
    fun toggle() { latched = !latched; linger = 0f }
    fun open(v:StationView) {
        drag=null
        latched=false
        swing=0f
        linger=0f
        active = false
        p = 0f
        clock = 0f
        melt.active = false
        melt.flame = false
        melt.open(v)
        // Diegesis reuses model nodes, even for a batch that finished while away.
        if (v.node("hearth_body").isPresent) {
            clearHearth(v)
            v.node("stock").ifPresent {
                it.scaleTo(1f, 0f)
                it.setTint(Motion.heatTint(0f, 0f))
            }
        }
    }

    private fun clearHearth(v: StationView) {
        for (id in hearthEffects) v.node(id).ifPresent { it.setVisible(false) }
    }
    private fun door(v: StationView, dt:Float, forge:Boolean, run:Boolean, paused:Boolean) {
        val hand = Minecraft.getInstance().player?.containerMenu?.carried
        val loading = v.isFocused && hand != null && !hand.isEmpty &&
            (WorkshopFuel.accepts(hand) || forge && !run && (WorkshopPlans.stock(hand) || hand.`is`(TemperAndTangApi.ALLOY_ADDITIVES)))
        if (run != active) { latched=false; linger=0f }
        linger=if (loading) 1.15f else max(0f,linger-dt)
        val open = v.isInUse && (latched || linger>0f || paused)
        val pull=drag
        if (!v.isFocused) swing += (remoteDoor - swing) * (1f - exp(-dt * 24f))
        else if (pull!=null && WorkshopHands.on(v, WorkshopHands.Tool.HATCH))
            swing+=(pull-swing)*(1f-exp(-dt*24f))
        else swing=(swing+(if(open) 1f else -1f)*dt*3.15f).coerceIn(0f,1f)
        val turn = swing.ramp(0f,1f)
        v.node("door").ifPresent {
            it.setVisible(v.isBlockHidden)
            it.rotateTo(0f,turn*139f,0f,0f)
        }
        v.node("hatch").ifPresent {
            it.moveTo(if(swing>.45f) -5.6f else 0f,0f,if(swing>.45f) -2.05f else 0f,0f)
            it.scaleTo(if(swing>.45f) .74f else 1f,0f)
        }
        val accessible = swing > .49f && v.isFocused
        if (!forge) {
            v.node("fuel").ifPresent { it.setVisible(accessible) }
            return
        }

        // The hatch controls access. Loaded slots stay visible through the bars.
        val state = v.state()
        val ready = !state.getOutput("result").isEmpty
        val solid = !run || state.getControl("progress") * .01f < MoltenCharge.POUR_START
        fun slot(id: String, loaded: Boolean, enabled: Boolean) {
            v.node(id).ifPresent {
                it.setEnabled(enabled)
                it.setVisible(loaded || enabled)
            }
        }
        v.node("result").ifPresent { it.setVisible(ready) }
        slot("fuel", !state.getItem(ThermalStations.FUEL).isEmpty, accessible)
        slot("stock", !ready && solid && !state.getItem(ThermalStations.STOCK).isEmpty, accessible && !ready && !run)
        slot("additive", solid && !state.getItem(ThermalStations.ADDITIVE).isEmpty, accessible && !ready && !run)
        v.node("firelight").ifPresent { it.setVisible(false) }
    }
    // Diegesis retains the last session after close. Keep only the replacement shell
    // and shut door until the world mesh returns, never the last frame of the pour.
    fun leave(v: StationView) {
        active = false
        melt.active = false
        melt.flame = false
        swing = 0f
        v.node("door").ifPresent {
            it.setVisible(v.isBlockHidden)
            it.rotateTo(0f, 0f, 0f, 0f)
        }
        for (id in contents) v.node(id).ifPresent { it.setVisible(false) }
        if (v.node("hearth_body").isPresent) clearHearth(v)
    }

    private companion object {
        val hearthEffects = listOf("hot0", "hot1", "coa0", "coa1", "coa2", "coa3", "coa4", "coa5")
        val contents = listOf("stock", "fuel", "additive", "result", "spark0", "spark1", "spark2", "spark3", "spark4")
    }

    fun frame(v:StationView,dt:Float,pressure:Float=0f) {
        val state=v.state()
        val status=state.data().stringOrEmpty("status")
        val run=status=="heating" || status=="fuel_paused"
        val forge=v.node("furnace_body").isPresent
        if (!v.isInUse) {
            if (v.isBlockHidden || active || melt.flame) leave(v)
            return
        }
        door(v,dt,forge,run,status=="fuel_paused")
        val ember = forge && !run && WorkshopDisplay.lit(v.level().getBlockState(v.pos()))
        // The active scene owns the fire even while the chunk is changing meshes.
        melt.flame = status=="heating" || ember
        melt.hearth = !forge
        melt.vent = (1f - swing.ramp(.1f,.6f)) * if (ember) WorkshopDisplay.AFTERGLOW else 1f
        melt.fireTime = WorkshopDisplay.fireTime(v.level().gameTime, v.pos(), workshopPartialTick())
        val focus = when {
            status != "heating" -> 0f
            forge -> 0f
            else -> p.ramp(.01f, .22f) * (1f - p.ramp(.84f, 1f))
        }
        // Keep the chimney and mould together in frame.
        if (!forge) camera.follow(v, dt, focus, 2.2f, -1.35f)
        if(!run && !active) return
        active=run
        if(status=="heating")clock+=dt
        val actual=if (run) state.getControl("progress")*.01f else 0f
        p=if (!run || abs(actual-p)>.18f) actual else p+(actual-p)*(1f-exp(-dt*18f))
        val stock=state.getItem(ThermalStations.STOCK)
        val id=BuiltInRegistries.ITEM.getKey(stock.item).path
        if(forge) {
            melt.active=run
            melt.p=p
            melt.time=clock
            melt.nether=id.contains("netherite")
            melt.copper=id.contains("copper")
            melt.flowing=status=="heating"
            val stream=if (melt.flowing) p.ramp(.40f,.47f)*(1f-p.ramp(.70f,.75f)) else 0f
            repeat(5) { i ->
                val u=(clock*1.65f+i*.21f)%1f
                v.tool("spark"+i,8f+cos(i*3.6f)*u*1.24f,2.45f+u*(.9f+i*.14f),4.2f+sin(i*3.6f)*u*.42f,0f,u*120f,.075f*stream*(1-u))
                v.paint("spark"+i,mix(0xFFF381,0xEE4C11,u))
            }
        } else {
            val ingot=id.endsWith("_ingot")
            val smelt = if (ingot) 0f else p.ramp(.32f, .60f)
            val spread = if (ingot) p.ramp(0f, .10f) else smelt
            val size = if (run) spread else 0f
            val pulse = pressure
            val base=when {
                id.contains("gold")->0xFFCA54
                id.contains("copper")->0xEB8756
                id.contains("bronze")->0xE59C55
                id.contains("steel")->0x9197AA
                id.contains("netherite")->0x615061
                else->0xCCCFD3
            }
            val tone=mix(mix(base,0xFF5318,p.ramp(.08f,.64f)),0xFFDA76,p.ramp(.55f,1f)*.87f+pulse*.13f)
            v.node("stock").ifPresent {
                it.setVisible(if(run) spread < .78f else state.getOutput("result").isEmpty)
                it.scaleTo(1f-spread*.88f,0f)
                it.setTint(Motion.heatTint(if (run) p.ramp(.08f,.47f) else 0f, pulse * smelt))
            }
            repeat(2) {i->
                val d=if(i==1)1f else -1f
                val turn = p.ramp(.36f + i*.086f, .44f + i*.086f)
                val rock = sin(turn * PI.toFloat())
                val split = if (stock.count>1) d*1.37f*size else 0f
                // Roll the bars over their long edges. Keep the underside on the grate at rest.
                val roll = if (ingot) turn else 0f
                v.tool("hot"+i,8f,7f + max(0f,-1.08f*cos(roll*PI.toFloat())) + (if (ingot) rock*1.22f else 0f),
                    8f+split,180f*roll,0f,if(i<stock.count)size else 0f,d*(6f - 10f*turn))
                v.paint("hot"+i,mix(tone,0xFFEF90,(.16f+.11f*i)*pulse*p.ramp(.14f,.52f)))
            }
            repeat(6){i->
                val u=(clock*1.35f+i*.172f)%1f
                v.tool("coa"+i,10f+cos(i*3.71f)*2f-4.2f*u,7.18f+u*(2.5f+1.9f*pulse),8f+sin(i*3.71f)*2f,0f,u*180f,if(run).175f*(1-u)*(.16f+pulse*.84f) else 0f)
                v.paint("coa"+i,mix(0xFFE774,0xFF6718,u))
            }
        }
    }
}

/** A visual response to an accepted transfer. The vessel and the charge are exchanged only on the server. */
internal class TroughPour {
    private var elapsed = -1f
    private var from = 0f
    private var to = 0f
    private var wooden = false
    private var stage = -1
    private var low = 0f
    private var high = 0f
    private var width = 0f
    private var color = 0
    val active get() = elapsed >= 0f

    fun reset() {
        elapsed = -1f
        width = 0f
        stage = -1
    }

    fun open(v:StationView) {
        reset()
        color = Minecraft.getInstance().level?.let { BiomeColors.getAverageWaterColor(it, v.pos()) } ?: 0x3F76E4
        v.node("pour_stream").ifPresent { node ->
            node.setPainter { pose,buffers,_ ->
                if (active && width > 0f && high > low) {
                    val m = MetalSurface(pose.last(), buffers.jewelryBuffer(WorkshopDisplay.white))
                    m.box(4f,low*.5f,4f,width,(high-low)*.5f,width,color)
                    val shine = mix(color,0xDDFAFF,.48f)
                    m.box(4f+width*.45f,low*.5f,4f-width,width*.2f,(high-low)*.5f,.012f,shine)
                }
            }
        }
    }

    fun start(before:Int, after:Int) {
        reset()
        wooden = after-before == 1
        from = if (before==0) 1.04f else 11.49f
        to = if (after==2) 13.99f else 11.49f
        elapsed = 0f
    }

    fun frame(v:StationView, dt:Float) {
        val duration = if (wooden) 1.12f else 1.38f
        val u = (elapsed/duration).coerceAtMost(1f)
        val tilt = u.ramp(.08f,.34f) * (1f-u.ramp(.72f,.94f))
        val show = u.ramp(0f,.15f)*(1f-u.ramp(.85f,1f))
        val amount = u.ramp(.28f,.83f)
        val surface = from + (to-from)*amount
        val barrel = v.level().getBlockEntity(v.pos()) as? WorkshopSupply
        if (barrel != null) {
            barrel.waterY = surface
            barrel.waterFrame = v.level().gameTime
        }
        v.node("pouring_vessel").ifPresent { node ->
            val next = if (u < .72f) 0 else 1
            if (stage != next) {
                stage = next
                val item = if (wooden) TemperContent.item(if (next==0) "water_pail" else "wooden_pail")
                    else if (next==0) Items.WATER_BUCKET else Items.BUCKET
                node.setVisual(Visual.ofItem(item).withAnchor(Vector3f(8f,8f,8f)))
            }
            node.setVisible(u<1f)
            node.moveTo(12.1f-(if (wooden) 2.92f else 2.55f)*tilt,18.7f+2.3f*tilt,8.0f,0f)
            node.rotateTo(-60f,180f,-106f*tilt,0f)
            node.scaleTo(show,0f)
        }
        val flow = u.ramp(.2f,.29f)*(1f-u.ramp(.70f,.82f))
        val lip = 20.22f
        low = lip - (lip-surface)*u.ramp(.20f,.30f)
        high = lip - (lip-surface)*u.ramp(.71f,.82f)
        width = (if(wooden) .145f else .205f)*sqrt(flow)
        repeat(2) { i ->
            val age = (u-.31f-i*.23f)/.35f
            val size = if (age>0f && age<1f) .14f + .74f*age else 0f
            v.tool("ring"+i,8f,surface+.12f+i*.05f,8f,0f,0f,size)
            v.paint("ring"+i,0xBAE3FF,(164*(1-age)).toInt().coerceIn(0,170))
        }
        if (u >= 1f) reset() else elapsed += dt.coerceIn(0f,.05f)
    }
}

class WaterResponse {
    private var height=0f
    private var motion=false
    private var time=-1f
    private var initial=0
    private var previous=0
    fun reset() { motion=false; time=-1f; initial=0; previous=0 }
    fun frame(v:StationView,dt:Float,active:Boolean,u:Float):Float {
        val remaining=v.state().data().intOrZero("water_charges")
        if(active && !motion) {
            initial=if(previous>0)previous else (remaining+1).coerceAtMost(2)
        }
        if(active)time=u
        else if(time>=0) time+=dt*.78f
        motion=active
        previous=remaining
        if (time < 0f) {
            v.node("water_surface").ifPresent { it.setVisible(false) }
            return 0f
        }
        val lower=if(initial<2)2.5f else 0f
        val drain=time.ramp(.81f,1.16f)
        val dip=time.ramp(.425f,.59f)*(1-time.ramp(.74f,.857f))
        val wave=(time-.506f).coerceAtLeast(0f)
        val fall = if(initial==1) 10.45f else 2.5f
        height=-.42f-lower-fall*drain+.18f*dip+.085f*sin(36f*wave)*exp(-5f*wave)
        val barrel=v.level().getBlockEntity(v.pos()) as? WorkshopSupply
        if(barrel!=null) {
            barrel.waterY=14.41f+height
            barrel.waterFrame=if(time<1.158f) v.level().gameTime else -10L
        }
        v.node("water_surface").ifPresent {it.moveTo(0f,height,0f,0f)}
        v.node("steam").ifPresent {it.moveTo(0f,height,0f,0f)}
        repeat(3){i->
            val a=(time-when(i){0->.502f;1->.589f;else->.906f})/.29f
            val s=if(a>0 && a<1) .22f+1.44f*(1-(1-a)*(1-a)) else 0f
            v.tool("ring"+i,8f,14.53f+height+i*.045f,8f,0f,0f,s)
            v.paint("ring"+i,0xA5E7FF,(148*(1-a)).toInt().coerceIn(0,175))
        }
        repeat(8){i->
            val lift=i>=5
            val release = .828f + .019f*(i-5)
            val a = if (lift) (time-release)/.143f else (time-.511f-.009f*i)/.16f
            val s=if(a>0 && a<1f)(if(lift).105f else .166f)*(1f-a*a) else 0f
            val r=if(lift).68f else 1f+2.4f*a
            val h=if(lift)(Motion.quenchPiece(release).y - 14.55f - height)*(1f-a*a) else 8.5f*a*(1-a)
            v.tool("drop"+i,(if(lift) Motion.quenchPiece(release).x else 8f)+r*sin(i*4f),14.55f+height+h,8f+r*cos(i*4f),0f,45f*a,s)
            v.paint("drop"+i,if(i%2==0)0x8ACCFA else 0xB8EFFF)
        }
        if(time>=1.16f)time=-1f
        return (lower+.42f)*dip
    }
}

class FinalPass {
    private val filings = Array(4) { "filing$it" }
    private var age=4f
    private var type=""
    private var terminal=false
    private var heard=false
    private var visibleLastFrame=true
    fun frame(v:StationView,dt:Float,working:Boolean,ready:Boolean,landing:Boolean,material:String?,last:Boolean) {
        if(working && material!=null)type=material
        if(!ready) terminal=false
        age+=dt
        if(landing) {
            terminal=last && ready
            heard=false
            age=0f
        }

        val finishing=terminal && ready && age<1.90f
        if (!finishing && !visibleLastFrame) return
        visibleLastFrame=finishing
        val hone = type == "keen" || type == "optimized"
        if(finishing && hone && !heard && age>=.55f) {
            v.playSound(SoundEvents.GRINDSTONE_USE,"impact",.29f,1.14f)
            heard=true
        }
        val weighted = type == "weighted" || type == "plated" || type == "cushioned"
        val arrival = age.ramp(.24f,.58f)
        val contact = age.ramp(.49f,.65f) * (1f - age.ramp(1.36f,1.58f))
        val travel = age.ramp(.57f,1.43f)
        val lift = age.ramp(1.41f,1.78f)
        val weight = if (finishing) age.ramp(.24f,.48f)*(1f-age.ramp(1.6f,1.82f)) else 0f
        // Honing draws along the edge. Burnishing overlaps small circles under pressure.
        // A weighted treatment seats at the heel with two firm presses.
        val phase = (age-.55f)*16f
        val orbit = if (!hone && !weighted) contact * .32f else 0f
        val path = when (type) {
            "plated" -> .22f + .56f * age.ramp(.82f, 1.04f)
            "cushioned" -> .68f + .15f * travel
            "weighted" -> .37f + .15f * travel
            else -> travel
        }
        val x = 8.64f - 3.17f*path + 1.75f*(1f-arrival) - .95f*lift + orbit*cos(phase)
        val z = 8.36f + 3.17f*path + 1.45f*(1f-arrival) + .78f*lift + orbit*sin(phase)
        val tamp = if (weighted) .44f * contact * (1f + cos(phase)) else 0f
        val y = 13.57f + 1.84f*(1f-arrival) + 1.79f*lift + tamp
        val roll = 19f*(1-arrival) - 13f*lift - 3f + 11f*orbit*sin(phase-.6f)
        v.tool("stone",x,y,z,-2f,roll,if(hone)weight else 0f,-45f)
        v.tool("rub",x,y,z,0f,roll,if(!hone)weight else 0f,-45f+19f*orbit*cos(phase))
        val gleam = if (finishing) age.ramp(.65f,.8f)*(1-age.ramp(1.67f,1.85f)) else 0f
        repeat(4) { i ->
            val u=(age-.66f-.149f*i)/.275f
            val visible=if(hone && finishing && u in 0f..1f) .079f*sin(u*PI.toFloat()) else 0f
            val id=filings[i]
            v.tool(id,x+.23f+.85f*u,13.61f+.96f*u*(1-u),z-.12f+.83f*u,0f,80f*u,visible)
            if (visible > 0f) v.paint(id,if(i%2==0)0xE8E4DB else 0xB5CCD4)
        }
        val sweep = age.ramp(.77f,1.75f)
        val gleamX = 8.73f - 3.1f*sweep
        val gleamZ = 8.27f + 3.1f*sweep
        v.tool("shine",gleamX,13.67f,gleamZ,0f,0f,gleam*(.36f+.24f*travel),-25f)
        v.paint("shine",if(hone)0xBBE5FF else 0xFFE9BD)
        v.tool("sheen",gleamX,13.71f,gleamZ,0f,45f,gleam*.125f)
        v.paint("sheen",0xFFFFF3)
    }
}

internal class MoltenCharge {
    companion object {
        const val POUR_START = .36f
    }

    var active=false
    var p=0f
    var time=0f
    var flowing=false
    var copper=false
    var flame=false
    var hearth=false
    var vent=1f
    var fireTime=0f
    var nether=false
    private val white=ResourceLocation.fromNamespaceAndPath("minecraft","textures/block/white_concrete.png")
    fun open(v:StationView) {
        v.node("liquid").ifPresent { node ->
            node.setPainter {pose,buffers,_ ->
                if (active || flame) {
                    val surface = MetalSurface(pose.last(),buffers.jewelryBuffer(white))
                    if(flame && vent>.001f) surface.fire(hearth,fireTime,vent)
                    if(active && !hearth) render(surface)
                }
            }
        }
    }
    fun render(m:MetalSurface, finished: Boolean = false) {
        if (p <= POUR_START) return
        val hot = if (nether) 0xFF8222 else 0xFFAF2C
        val metal = if (copper) 0xD89560 else if (nether) 0x867184 else 0xA5B8CE
        val stream = if (flowing) p.ramp(POUR_START,.409f)*(1f-p.ramp(.728f,.768f)) else 0f
        val fill = ((p-.402f)/.371f).coerceIn(0f,1f)
        val cooling = p.ramp(.777f,.96f)
        // The front rim is 2.75 high. Leave a solid bar visible above it after the pour.
        val surface = if (finished) 2.99f else 2.257f + .427f * fill
        if (stream > .0001f) {
            val width = .275f*sqrt(stream)
            val reach = p.ramp(.372f,.402f)
            m.box(8f,3.505f,4.94f,width,.125f*stream,.51f,hot)
            if (reach>0f) m.ribbon(3.62f,surface,width,reach,hot, time)
        }
        if (fill>0f) {
            val spread = min(1f,sqrt(fill/.164f))
            val color = mix(hot,metal,cooling)
            val center = mix(color,0xFFF290,(1f-cooling)*(.47f+.19f*stream+.044f*sin(time*9f)))
            m.pool(surface,spread,cooling,color,center)
            if (finished) m.box(8f, surface, 4.5f, 1.31f, .09f, .49f, mix(metal, 0xFFFFFF, .16f))
        }
    }
}

internal class MetalSurface(private val pose: PoseStack.Pose,private val buffer: VertexConsumer, units:Float=2f) {
    private val scale=units/(16f*pose.pose().getColumn(1,Vector4f()).length())
    private fun pt(x:Float,y:Float,z:Float,rgb:Int,shade:Int) {
        buffer.addVertex(pose,x*scale,y*scale,z*scale)
            .setColor(((rgb shr 16) and 255)*shade/255,((rgb shr 8) and 255)*shade/255,(rgb and 255)*shade/255,255)
            .setUv(.5f,.5f).setUv1(0,10).setLight(15728880).setNormal(pose,0f,1f,0f)
    }
    fun fire(hearth:Boolean,time:Float,openness:Float=1f) {
        val mid=if(hearth) 5.42f else 8f
        val pitch=if(hearth) .337f else .62f
        val floor=if(hearth) 1.0f else 5.85f
        val span=if(hearth) 1.37f else 2.8f
        val z=if(hearth)3.566f else 6.94f
        // A steady bed of coals and shifting pockets of radiant heat behind the iron bars.
        val rush=.5f+.5f*sin(time*4.712389f-1.7f)
        for(i in 0..9) {
            val x=mid+pitch*(i-4.5f)
            val flutter=.14f*sin(9.425f*time+i*1.71f)+.107f*sin(6.283185f*time+i*.94f)
            val level=(.53f+.19f*rush+flutter*1.25f).coerceIn(.27f,.95f)
            val heat=mix(0xFF7617,0xFFF095,(level-.37f)*1.62f)
            val coal=(.14f+.09f*rush+flutter*.28f)*span
            val crest=span*level
            fun band(y:Float,h:Float,rgb:Int) {
                box(x,floor+y,z,pitch*.5001f,h,.025f,mix(0x3E2421,rgb,openness))
            }
            band(0f,coal,heat)
            band(coal,crest-coal,mix(0xD1350C,0xFFC330,level))
            band(crest,span-crest,mix(0x511F18,0x9A3212,rush))
        }
    }
    // One level surface across the cavity. Adjacent quads share corners, never overlap.
    fun pool(y:Float, spread:Float, cool:Float, color:Int, center:Int) {
        val x=8f
        val z=4.5f
        val w=(1.51f-.055f*cool)*spread
        val d=(.66f-.035f*cool)*spread
        // Blackened seating and a narrow rim leave room for the tongs.
        box(x,2.251f,z,1.65f,.003f,.78f,0x18151A)
        val edge=mix(color,0xE45614,(1f-cool)*.32f)
        val floor=2.255f
        for (iz in -1..0) for (ix in -1..0) {
            fun vertex(i:Int,j:Int) {
                val tint=when(kotlin.math.abs(i)+kotlin.math.abs(j)){0->center;1->color;else->edge}
                pt(x+i*w,y,z+j*d,tint,if(j>0) 247 else 255)
            }
            vertex(ix,iz);vertex(ix,iz+1);vertex(ix+1,iz+1);vertex(ix+1,iz)
        }
        if (spread>=1f) {
            val lip=mix(0xFFCA66,0xDBE3E9,cool)
            box(x,y+.002f,z-d+.049f,w-.09f,.012f,.047f,lip)
        }
        for (sign in intArrayOf(-1,1)) {
            val side=x+w*sign
            val end=z+d*sign
            pt(side,y,z-d,edge,238);pt(side,y,z+d,edge,238)
            pt(side,floor,z+d,edge,198);pt(side,floor,z-d,edge,198)
            pt(x-w,y,end,edge,238);pt(x+w,y,end,edge,238)
            pt(x+w,floor,end,edge,198);pt(x-w,floor,end,edge,198)
        }
    }
    fun ribbon(y:Float,surface:Float,w:Float,reach:Float,hot:Int,time:Float) {
        val low=y-(y-surface+.035f)*reach
        val f=4.405f
        val end=f-.04f*reach
        val core=mix(hot,0xFFF1A2,.55f+.12f*sin(time*11f))
        for (side in intArrayOf(-1,1)) {
            val a=8f+w*side
            val b=8f+w*.69f*side
            pt(8f,y,f,core,255);pt(a,y,f,hot,239)
            pt(b,low,end,hot,248);pt(8f,low,end,core,255)
            pt(a,y,f,hot,239);pt(a,y,f+.19f,hot,218)
            pt(b,low,end+.23f,hot,218);pt(b,low,end,hot,248)
        }
        pt(8f-w,y,f,hot,255);pt(8f+w,y,f,hot,255)
        pt(8f+w,y,f+.044f,hot,255);pt(8f-w,y,f+.044f,hot,255)
    }
    fun box(x:Float,y:Float,z:Float,w:Float,h:Float,d:Float,rgb:Int) {
        val l=x-w;val r=x+w;val f=z-d;val b=z+d;val t=y+h
        pt(l,t,f,rgb,255);pt(l,t,b,rgb,255);pt(r,t,b,rgb,255);pt(r,t,f,rgb,255)
        pt(l,t,f,rgb,218);pt(r,t,f,rgb,218);pt(r,y,f,rgb,218);pt(l,y,f,rgb,218)
        pt(l,t,f,rgb,190);pt(l,y,f,rgb,190);pt(l,y,b,rgb,190);pt(l,t,b,rgb,190)
        pt(r,t,f,rgb,190);pt(r,t,b,rgb,190);pt(r,y,b,rgb,190);pt(r,y,f,rgb,190)
    }
}

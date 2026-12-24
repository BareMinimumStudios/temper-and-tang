package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.station.ThermalStations
import com.bareminimumstudios.temperandtang.smithing.WorkshopMotion as Motion
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.core.registries.BuiltInRegistries
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import org.joml.Vector4f
import net.minecraft.sounds.SoundEvents
import kotlin.math.*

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
    fun open(v:StationView)=melt.open(v)
    fun frame(v:StationView,dt:Float,pressure:Float=0f) {
        val state=v.state()
        val status=state.data().stringOrEmpty("status")
        val run=status=="heating" || status=="fuel_paused"
        val forge=v.node("furnace_body").isPresent
        val focus = when {
            status != "heating" -> 0f
            forge -> p.ramp(.02f, .16f) * (1f - p.ramp(.85f, .995f))
            else -> p.ramp(.01f, .22f) * (1f - p.ramp(.84f, 1f))
        }
        // Stay just above the rim, then follow the stream down into the mould.
        if (forge) {
            val pour = p.ramp(.46f, .64f) * (1f - p.ramp(.81f, .95f))
            camera.follow(v, dt, focus, 11f + 5f * pour, -1.25f - 3.4f * pour, 1.5f - 3.2f * pour)
        } else {
            val draw = p.ramp(.17f, .74f)
            camera.follow(v, dt, focus, 12f + 3.6f * draw, -10f - 2.6f * draw, -1.2f + 1.6f * draw)
        }
        if(!run && !active) return
        active=run
        if(status=="heating")clock+=dt
        val actual=if (run) state.getControl("progress")*.01f else 0f
        p=if (!run || abs(actual-p)>.18f) actual else p+(actual-p)*(1f-exp(-dt*18f))
        val stock=state.getItem(ThermalStations.STOCK)
        val id=BuiltInRegistries.ITEM.getKey(stock.item).path
        if(forge) {
            val nether=v.node("nether_fire").isPresent
            val enter=if(run)p.ramp(0f,.055f) else 0f
            val rise = p.ramp(.465f,.56f)
            val across = p.ramp(.499f,.595f)
            val tip = (.10f*p.ramp(.531f,.601f)+.90f*p.ramp(.593f,.79f))*(1-p.ramp(.817f,.896f))
            val back = p.ramp(.846f,.933f)
            val leave = p.ramp(.936f,.993f)
            val size = enter * (1f - leave)
            val y=10.28f
            val z=4.83f
            val x = 8.1f - 1.83f * (across - back) + 1.85f * (1f - enter + leave)
            val h = y + 1.95f + 1.06f * (rise - p.ramp(.884f,.94f)) +
                .22f * sin(across * PI.toFloat()) + 1.8f * (1f - enter + leave)
            v.tool("cup",x,h,z,0f,tip*86f,size)
            val slide = p.ramp(.095f,.22f)
            val mx=6.22f+1.78f*p.ramp(.903f,.997f) - 2.15f*(1f-slide)
            v.tool("cast",mx,y,z,0f,0f,enter*p.ramp(.095f,.146f)*(1-p.ramp(.946f,1f)))
            val flow=p.ramp(.593f,.634f)*(1-p.ramp(.768f,.801f))
            melt.active=run
            melt.p=p
            melt.lip=x
            melt.height=h
            melt.angle=tip*86f
            melt.time=clock
            melt.nether=nether
            melt.copper=id.contains("copper")
            melt.mold=mx
            for(i in 0..1) {
                val toss=p.ramp(.048f+.066f*i,.165f+.067f*i)
                v.node(if(i==0)"stock" else "additive").ifPresent {
                    it.setVisible(if(run)toss<1f else if(i==0)state.getOutput("result").isEmpty else true)
                    if(run) {
                        it.moveTo(if(i==0)3.62f*toss else -.32f*toss,2.04f*toss+1.51f*sin(toss*PI.toFloat()),0f,0f)
                        it.rotateTo(-38f * toss, (if (i==0) 42f else -28f) * toss, 0f, 0f)
                        it.scaleTo(1f-toss*.4f-.6f*toss.ramp(.72f,1f),0f)
                    } else {
                        it.rotateTo(0f,0f,0f,0f)
                        it.moveTo(0f,0f,0f,0f)
                        it.scaleTo(1f,0f)
                    }
                }
            }
            repeat(5) {i->
                val u=(clock*1.8f+i*.21f)%1f
                val source=if(flow>.1f)mx else x+1.46f
                v.tool("spark"+i,source+cos(i*3.6f)*u*1.1f,(if(flow>.1f)y+.58f else h)+u*(1.68f+i*.2f),z+sin(i*3.6f)*u,0f,u*120f,.124f*size*(1-u)*p.ramp(.2f,.34f)*(1-back))
                v.paint("spark"+i,mix(0xFFF381,0xEE4C11,u))
            }
        } else {
            val ingot=id.endsWith("_ingot")
            val smelt = if (ingot) 0f else p.ramp(.32f, .60f)
            val spread = if (ingot) p.ramp(0f, .10f) else smelt
            val size = if (run) spread * (1f - p.ramp(.96f, 1f)) else 0f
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

class WaterResponse {
    private var height=0f
    private var motion=false
    private var time=-1f
    private var initial=0
    private var previous=0
    fun frame(v:StationView,dt:Float,active:Boolean,u:Float):Float {
        val remaining=v.state().data().intOrZero("water_charges")
        if(active && !motion) {
            initial=if(previous>0)previous else (remaining+1).coerceAtMost(2)
        }
        if(active)time=u
        else if(time>=0) time+=dt*.5f
        motion=active
        previous=remaining
        if(time<0f) return 0f
        val lower=if(initial<2)2.5f else 0f
        val drain=time.ramp(.81f,1.16f)
        val dip=time.ramp(.425f,.59f)*(1-time.ramp(.74f,.857f))
        val wave=(time-.506f).coerceAtLeast(0f)
        height=-lower-2.5f*drain+.29f*dip+.145f*sin(36f*wave)*exp(-5f*wave)
        v.node("water_surface").ifPresent {
            it.setVisible(v.isFocused && (remaining>0 || drain<1f))
            it.moveTo(0f,height,0f,0f)
        }
        v.node("steam").ifPresent {it.moveTo(0f,height,0f,0f)}
        repeat(3){i->
            val a=(time-when(i){0->.502f;1->.589f;else->.906f})/.29f
            val s=if(a>0 && a<1) .22f+1.44f*(1-(1-a)*(1-a)) else 0f
            v.tool("ring"+i,8f,14.47f+height+i*.009f,8f,0f,0f,s)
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
        return lower*dip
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

private class MoltenCharge {
    var active=false
    var p=0f
    var time=0f
    var lip=0f
    var height=0f
    var angle=0f
    var mold=0f
    var copper=false
    var nether=false
    private val white=ResourceLocation.fromNamespaceAndPath("minecraft","textures/block/white_concrete.png")
    fun open(v:StationView) {
        v.node("liquid").ifPresent { node ->
            node.setPainter {pose,buffers,_ ->
                if(active) render(MetalSurface(pose.last(),buffers.jewelryBuffer(white)))
            }
        }
    }
    fun render(m:MetalSurface) {
        val z=4.83f
        val a=angle*PI.toFloat()/180f
        val c=cos(a)
        val s=sin(a)
        val heat=p.ramp(.17f,.51f)
        val color=mix(0xC74218,if(nether)0xFF8D32 else 0xFFBF40,heat)
        val hot=mix(color,0xFFF1AB,.54f+.19f*sin(time*5f))
        val level=p.ramp(.19f,.485f)
        // The near wall hides the bottom, so keep the incoming solids proud of the rim.
        val floor=height-1.42f
        val normal=floor+1.18f*level
        val left=.56f
        val right=2.84f
        val surface=min(height+(normal-height)*c+1.70f*s,height+left*s-.175f*c)
        val low=(surface-height-left*s)/c
        val x1=lip+left*c-low*s
        val x2=lip+min(right,(surface-height+1.42f*c)/max(.0001f,s))*c+1.42f*s
        val xmax=min(x2,lip+right*c-((surface-height-right*s)/c)*s)
        val width=xmax-x1
        val flow=p.ramp(.593f,.634f)*(1-p.ramp(.768f,.801f))
        if(level>0 && width>.001f && p<.797f) {
            val mid=(x1+xmax)*.5f
            val spread=p.ramp(.19f,.32f)
            val remaining=1f-p.ramp(.755f,.797f)
            val half=width*.5f*remaining*spread
            val front=.922f*spread
            val top=surface-.05f*(1f-remaining)
            val edge=mix(color,0xB22D12,.63f)
            // Clip the underside to both the sloping floor and the pouring wall.
            val l=mid-half
            val r=mid+half
            fun bottom(x:Float):Float {
                val floorY=height+((x-lip)*s-1.42f)/c
                val wallY=height+((x-lip)*c-left)/max(.0001f,s)
                return max(floorY,wallY).coerceAtMost(top)
            }
            val corner=(lip+left*c+1.42f*s).coerceIn(l,r)
            m.pool(l,corner,bottom(l),bottom(corner),top,z,front,edge)
            m.pool(corner,r,bottom(corner),bottom(r),top,z,front,edge)
            m.box(mid,top,z,half*.93f,.012f,front*.88f,color)
            repeat(4){i->
                val t=time*(1.2f+.22f*i)+i*2.43f
                val glint=half*(.13f+.062f*sin(t))
                m.box(mid+half*.55f*cos(t),top+.013f+i*.002f,z+front*.58f*sin(t),glint,.005f,front*.094f,hot)
            }
            // Flow across the notch. The pool stays level as the crucible tilts.
            if(flow>0) {
                val outlet=lip+.17f*s
                val head=height-.17f*c
                val length=x1-outlet
                repeat(6) { i->
                    val u=(i+.5f)/6
                    val y=head+(top-head)*u
                    m.box(outlet+length*u,y-.07f,z,max(.019f,length/11f),.15f+abs(top-head)/6,.17f*flow,hot)
                }
                val end=10.53f+.36f*p.ramp(.59f,.81f)
                val fall=(head-end)*p.ramp(.593f,.623f)
                val tail=p.ramp(.762f,.80f)
                val start=head-(head-end)*tail
                val depth=(start-(head-fall)).coerceAtLeast(0f)
                if(depth>.001f)repeat(12){i->
                    val u=(i+.5f)/12
                    val dx=outlet-.18f*sin(u*1.9f)
                    val w=(.131f-.04f*u+.014f*sin(time*18-10*u))*sqrt(flow)
                    val y=start-depth*u
                    m.box(dx,y-depth/22,z,w,depth/11,w,mix(color,hot,.44f+.37f*sin(time*13f-u*8)))
                    m.box(dx+.02f,y-depth/22,z-w,w*.37f,depth/11,.012f,0xFFEF92)
                }
            }
        }
        // Little beads of metal kick away from the stream and fall back inside the mould.
        if (flow > .01f) repeat(5) { i ->
            val phase = (time * 2.5f + i * .2f) % 1f
            val r = .07f * flow * (1f - phase * phase)
            val side = if (i % 2 == 0) 1f else -1f
            m.box(mold + side * (.08f + phase * .94f), 10.95f + phase * (1f - phase) * (1.3f + i * .45f),
                z + sin(i * 2f) * phase * .58f, r, r * 1.65f, r, mix(hot, color, phase))
        }
        if(p<.47f) {
            repeat(3){i->
                val arrive=p.ramp(.133f+.036f*i,.175f+.036f*i)
                val cool=1-p.ramp(.27f+.029f*i,.424f+.029f*i)
                val size=arrive*sqrt(cool)
                if(size>0) {
                    val base=when(i) {
                        2->if(copper)0xB4C9D6 else if(nether)0xFFDB54 else 0x383035
                        else->if(copper)0xDA804F else if(nether)0x764441 else 0xC9D9E5
                    }
                    val x=lip+1.68f+when(i){0->-.51f;1->.51f;else->.02f}
                    val dz=if(i==2)-.385f else .332f
                    val h=max(normal-.08f,height+.16f+.09f*i-(1-cool)*1.22f)
                    val tone=mix(mix(base,0xFF5922,p.ramp(.213f,.35f)),hot,p.ramp(.338f,.448f))
                    m.box(x,h-.58f*size,z+dz,(if(i==2).72f else .45f)*size,.58f*size,.347f*size,tone)
                    m.box(x,h,z+dz-.06f,.32f*size,.045f*size,.18f*size,mix(tone,0xFFF6CF,.32f))
                }
            }
        }
        val volume=p.ramp(.612f,.809f)
        if(volume>0) {
            val cold=if(copper)0xEDA25D else if(nether)0x685268 else 0xBDC7D2
            val solid=p.ramp(.80f,.966f)
            val fill=mix(hot,cold,solid)
            val y=10.486f+.21f*p.ramp(.913f,.99f)
            val top=.416f*sqrt(volume)
            val length=1.365f*p.ramp(.612f,.715f)
            val breadth=.73f*p.ramp(.612f,.667f)
            m.box(mold,y,z,length,top,breadth,fill)
            // The ends freeze first. Keep a live seam down the centre until the cast releases.
            val core = mix(hot, cold, p.ramp(.871f, .969f))
            val coreWidth = length * (.91f - .54f * sin(PI.toFloat() * solid))
            m.box(mold,y+top,z,coreWidth,.13f*volume,breadth*.85f,mix(core,0xFFFDE2,.21f))
            m.box(mold,y+top+.13f*volume,z-breadth*.65f,length*.84f,.02f*volume,.043f,mix(fill,0xFFFFD9,.55f))
        }
    }
}

private class MetalSurface(private val pose: PoseStack.Pose,private val buffer: VertexConsumer) {
    private val scale=2f/(16f*pose.pose().getColumn(0,Vector4f()).length())
    private fun pt(x:Float,y:Float,z:Float,rgb:Int,shade:Int) {
        buffer.addVertex(pose,x*scale,y*scale,z*scale)
            .setColor(((rgb shr 16) and 255)*shade/255,((rgb shr 8) and 255)*shade/255,(rgb and 255)*shade/255,255)
            .setUv(.5f,.5f).setUv1(0,10).setLight(15728880).setNormal(pose,0f,1f,0f)
    }
    fun pool(l:Float,r:Float,yl:Float,yr:Float,t:Float,z:Float,d:Float,rgb:Int) {
        if(r-l<.0001f)return
        val f=z-d
        val b=z+d
        pt(l,t,f,rgb,255);pt(l,t,b,rgb,255);pt(r,t,b,rgb,255);pt(r,t,f,rgb,255)
        pt(l,t,f,rgb,228);pt(r,t,f,rgb,228);pt(r,yr,f,rgb,185);pt(l,yl,f,rgb,185)
        pt(l,t,b,rgb,228);pt(l,yl,b,rgb,185);pt(r,yr,b,rgb,185);pt(r,t,b,rgb,228)
    }
    fun box(x:Float,y:Float,z:Float,w:Float,h:Float,d:Float,rgb:Int) {
        val l=x-w;val r=x+w;val f=z-d;val b=z+d;val t=y+h
        pt(l,t,f,rgb,255);pt(l,t,b,rgb,255);pt(r,t,b,rgb,255);pt(r,t,f,rgb,255)
        pt(l,t,f,rgb,218);pt(r,t,f,rgb,218);pt(r,y,f,rgb,218);pt(l,y,f,rgb,218)
        pt(l,t,f,rgb,190);pt(l,y,f,rgb,190);pt(l,y,b,rgb,190);pt(l,t,b,rgb,190)
        pt(r,t,f,rgb,190);pt(r,t,b,rgb,190);pt(r,y,b,rgb,190);pt(r,y,f,rgb,190)
    }
}

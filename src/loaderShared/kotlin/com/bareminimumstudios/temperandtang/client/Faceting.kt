package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.content.Lapidary
import com.pockyl.diegesis.api.client.StationView
import com.bareminimumstudios.temperandtang.content.DopRules
import kotlin.math.*

internal class Faceting {
    companion object {
        fun depth(v:StationView):Float {
            val sampled=v.state().getControl("pass")
            return if (sampled<=0f) 0f else (sampled+v.state().getControl("lead")).coerceAtMost(DopRules.TOTAL.toFloat())
        }
    }
    private val gauge=DopGauge()
    fun atWheel(t:Double)=attached && (!done || t-clock<.45)
    fun open(v:StationView)=gauge.open(v)
    private var elapsedTicks=0f
    private var prior: Lapidary.Cut?=null
    private var clock=0.0
    private var startTurn=0f
    private var endTurn=0f
    private var startBank=0f
    private var endBank=0f
    private var success=false
    private var hit=-1
    private var done=false
    private var entry=0.0
    private var angle=0f
    private var bank=0f
    private var attached=false

    fun update(stone: Lapidary.Cut?, now: Double, score: Int = -1, depthError: Int = 0) {
        val before=prior
        if(stone==before)return
        prior=stone
        if(stone==null || (stone.done && (before == null || score < 0))) {
            attached=false
            hit=-1
            return
        }
        val sameCut = before != null && !before.done && before.stone == stone.stone && (stone.done || before.seed == stone.seed)
        if (sameCut && (stone.step > before.step || before.correcting && !stone.correcting)) {
            hit = stone.step - 1
            success = score >= 0 && before.succeeds(before.assess(score, depthError))
        } else {
            // Choosing a face keeps the dop mounted without replaying the entry animation.
            if (!sameCut || !stone.correcting) {
                entry = now
                angle = 0f
                bank = 0f
            }
            hit = -1
            success = false
        }
        clock=now
        done=stone.done
        attached=true
        startTurn=angle
        startBank=bank
        val section=if(done)0 else stone.target
        val desired=if(done)0f else 90f*section
        endTurn=angle+((desired-angle+900f)%360f-180f)
        endBank=if(done)0f else when(section){0->-22f;1->-9f;2->21f;else->8f}
    }

    fun frame(v:StationView,now:Double,setting:Boolean,manual:Float,dt:Float,inspection:Float) {
        if(setting) attached=false
        val t=(now-clock).toFloat()
        val elapsed=(now-entry).toFloat()
        fun smooth(a:Float):Float {val w=a.coerceIn(0f,1f);return w*w*(3-2*w)}
        if(done && t>1.17f) attached=false
        gauge.show=false
        if(!attached) {
            v.node("stone").ifPresent {it.rotateTo(0f,0f,0f,0f)}
            v.node("dop").ifPresent {it.setVisible(false)}
            v.node("facet_shine").ifPresent {it.setVisible(false)}
            repeat(5){i->v.node("grit"+i).ifPresent {it.setVisible(false)}}
            return
        }
        gauge.level=v.state().getControl("cutting").toInt()
        gauge.steady=v.state().getControl("steady")
        val depth=depth(v)
        elapsedTicks=if(depth<=0f)0f else (elapsedTicks+dt*v.level().tickRateManager().tickrate()).coerceIn(depth,depth+.49f)
        val pass=if(depth>0f)smooth(elapsedTicks/4f) else if(hit>=0)1f-smooth(t/.26f) else 0f
        val turning=if(hit<0)smooth((t-.15f)/.46f) else smooth((t-.47f)/.37f)
        angle=startTurn+(endTurn-startTurn)*turning
        bank=startBank+(endBank-startBank)*turning
        val leave=if(done)smooth((t-.68f)/.49f) else 0f
        val hold=smooth((elapsed-.14f)/.57f)*(1f-leave)*(1f-inspection)
        val pressure=if(prior?.step==3 || prior?.correcting==true).65f else 1f
        val drift = sin(elapsed * 4f) * pass * .24f
        val x=23f+hold*(-2.42f+drift)
        val z=8f+hold*(-.84f-.22f*pass)
        val y=18.8f+hold*(.53f-1.35f*pass)+1.02f*hold*(1-hold)
        val tilt=(if(hit==3)12f else 19f)*hold+7f*pass*pressure
        val roll=manual*hold*.64f
        v.node("stone").ifPresent {
            it.moveTo(x-23f,y-18.8f,z-8f,0f)
            it.scaleTo(1f-.26f*hold,0f)
            it.rotateTo(tilt,angle*(1f-inspection),roll,0f)
        }
        val close=smooth(elapsed/.24f)*(1-smooth((t-.815f)/.33f)*(if(done)1f else 0f))
        val lift=1f-close+inspection
        v.tool("dop",x-.05f,y+.08f+lift*1.5f,z+.06f,38f + 1.6f * drift,manual*hold,close*.985f*(1f-inspection))
        gauge.x=x;gauge.y=y;gauge.z=z;gauge.arc=!done;gauge.show=v.isFocused && inspection<.01f && elapsed>.40f && leave<.93f
        gauge.tilt=manual;gauge.ticks=elapsedTicks;gauge.cut=prior
        val shine=if(hit>=0 && success)smooth((t-.23f)/.105f)*(1-smooth((t-.355f)/.2f)) else 0f
        v.tool("facet_shine",x+.73f,y+.18f,z-.6f,0f,0f,shine*.65f)
        val aligned = prior?.let { DopRules.aligned(it, elapsedTicks, manual, gauge.level) } == true
        repeat(5){i->
            val u=(elapsed*2.9f+i*.2f)%1f
            val size=if(pass>.8f).149f*(1-u) else 0f
            val a = .56f + .21f*i + .14f*sin(elapsed*7f)
            v.tool("grit"+i,x+cos(a)*(1.02f+1.95f*u),17.73f+3.2f*u*(1-u),z+sin(a)*(1.02f+1.95f*u),0f,u*72f,size)
            v.node("grit"+i).ifPresent {it.setTint(if(aligned)0xFFBEEBFA.toInt() else 0xFFECAD73.toInt())}
        }
    }
}

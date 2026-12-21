package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.stringOrEmpty

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.pockyl.diegesis.api.client.*
import org.joml.Vector3f
import kotlin.math.*

/** A hinged lid and six flexible leather folds, rather than a scaled solid box. */
class BellowsPresentation {
    private val fire=FirePresentation()
    fun open(v:StationView)=fire.open(v)
    private var time=0f
    private var opening=3f
    private var gust=0f
    private var drive=0f
    fun frame(view:StationView,dt:Float) {
        view.node("hearth_body").ifPresent {it.setVisible(view.isBlockHidden)}
        time+=dt
        val heating=view.state().data().stringOrEmpty("status")=="heating"
        // These furnished fireboxes have their own animated fire, logs and interior atlas.
        // Do not add loose flames or metal sparks in front of their doors.
        if(view.node("furnace_body").isPresent) {
            fire.frame(view,dt)
            view.node("furnace_body").ifPresent {it.setVisible(view.isBlockHidden)}
            return
        }
        drive+=((if(heating)1f else 0f)-drive)*(1-exp(-dt*7f))
        val target=3f+drive*(.9f+1.9f*sin(time*5f))
        val previousOpening=opening
        opening+=(target-opening)*(1-exp(-dt*15f))
        if (view.node("workshop_six_bellows_base").isPresent) WorkshopSixBellows.frame(view, opening)
        val compression=(previousOpening-opening)/dt.coerceAtLeast(.0001f)
        val pressure=if(heating)((compression/9.5f-.45f)/.55f).coerceIn(0f,1f) else 0f
        fire.frame(view,dt,pressure)
        view.node("fire").ifPresent {it.setEmitRate(6f+20f*pressure)}
        val r=(216+39*pressure).toInt();val g=(183+72*pressure).toInt();val b=(158+97*pressure).toInt()
        view.node("embers").ifPresent {it.setTint((0xFF000000L or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()).toInt())}
        // Keep distinct compression bursts, but retain sub-frame time instead of resetting the clock per puff.
        gust=if(pressure>0f)gust+dt.coerceIn(0f,.1f) else .065f
        var emitted=0
        while(pressure>0f && gust>=.065f && emitted++<3) {
            gust-=.065f
            val age=gust.coerceIn(0f,.1f)
            val mouth=SceneCoordinates.point(view,"bellows_nozzle_tip",0f,0f,0f)
            val coal=SceneCoordinates.point(view,"hearth_scene",8.5f,7.25f,8f)
            val air=Vector3f(coal).sub(mouth).normalize().mul(15f)
            view.spawnParticles(TemperAndTang.id("bellows_air"),Vector3f(mouth).fma(age,air),air,.10f,3,0)
            SceneCoordinates.burst(view,"hearth_scene",DiegesisParticles.FLAME,Vector3f(8.5f,7.25f,8f),Vector3f(0f,5f,0f),.45f,2,0)
            SceneCoordinates.burst(view,"hearth_scene",TemperAndTang.id("forge_spark"),Vector3f(8f,7.25f,8f),Vector3f(0f,7f,0f),.5f,1,0xFFFFB85C.toInt())
        }
    }
}

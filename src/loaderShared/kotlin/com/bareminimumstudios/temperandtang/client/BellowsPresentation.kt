package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import com.bareminimumstudios.temperandtang.platform.booleanOrFalse

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.pockyl.diegesis.api.client.*
import org.joml.Vector3f
import kotlin.math.*

/** A hinged lid and six flexible leather folds, rather than a scaled solid box. */
class BellowsPresentation {
    internal val gesture = WorkshopGesture()
    internal val fire=FirePresentation()
    fun toggle() = fire.toggle()
    fun open(v:StationView)=fire.open(v)
    private var opening=3f
    private var returnStroke=0f
    private var board=WorkshopSixBellows.REST
    private var gust=0f
    private var blast=0f
    fun frame(view:StationView,dt:Float) {
        view.node("hearth_body").ifPresent {it.setVisible(view.isBlockHidden)}

        val local = WorkshopHands.compression(view)
        val door = fire.doorAngle
        gesture.share(view, if (local > .01f || door > .01f) 1 else 0,
            (local * 100).roundToInt(), (door * 100).roundToInt())
        val watching = gesture.current(view) == 1
        fire.remoteDoor = if (watching) gesture.y.coerceIn(0, 100) * .01f else 0f
        val pressureInput = if (watching) gesture.x.coerceIn(0, 100) * .01f else local
        val heating=view.isInUse && view.state().data().stringOrEmpty("status")=="heating"
        // These furnished fireboxes have their own animated fire, logs and interior atlas.
        // Do not add loose flames or metal sparks in front of their doors.
        if(view.node("furnace_body").isPresent) {
            fire.frame(view,dt)
            view.node("furnace_body").ifPresent {it.setVisible(view.isBlockHidden)}
            return
        }
        val boosted = heating && view.state().data().booleanOrFalse("boosted")
        if (view.isFocused) WorkshopSignals.forView(view).bellows(boosted)
        val previousOpening=opening
        // The server marks a 12 tick draft followed by 12 ticks of recovery.
        // Use its state for the release pose. Never delay the next input locally.
        val recovering = heating && view.state().data().booleanOrFalse("recovering")
        returnStroke = when {
            !recovering -> 0f
            boosted -> .66f
            else -> (returnStroke-dt*view.level().tickRateManager().tickrate()*.055f).coerceAtLeast(.06f)
        }
        val target = WorkshopSixBellows.REST - 14.5f * maxOf(returnStroke, pressureInput)
        board+=(target-board)*(1f-exp(-dt*31f))
        val angle=if(view.isInUse) board else WorkshopSixBellows.REST
        view.node("pump_hand").ifPresent { it.setVisible(view.isInUse && (recovering || pressureInput > .01f)) }
        opening=2f+(angle-8f)/4.2f
        view.node("heat").ifPresent {it.setVisible(view.isInUse || view.isBlockHidden)}
        if (view.isInUse || view.isBlockHidden) WorkshopSixBellows.frame(view,angle)
        val compression=(previousOpening-opening)/dt.coerceAtLeast(.0001f)
        val push = if (boosted) (compression / 10f).coerceIn(.52f, 1f) else 0f
        blast += (push - blast) * (1f - exp(-dt * if (push > blast) 24f else 7f))
        val pressure = blast
        fire.frame(view,dt,pressure)
        view.node("fire").ifPresent {it.setEmitRate(6f+20f*pressure)}
        val r=(216+39*pressure).toInt();val g=(183+72*pressure).toInt();val b=(158+97*pressure).toInt()
        view.node("embers").ifPresent {it.setVisible(view.isBlockHidden && heating);it.setTint((0xFF000000L or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()).toInt())}
        // Keep distinct compression bursts, but retain sub-frame time instead of resetting the clock per puff.
        gust=if(pressure>.29f)gust+dt.coerceIn(0f,.1f) else .065f
        var emitted=0
        while(pressure>.29f && gust>=.065f && emitted++<3) {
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

package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.content.WorkshopDisplay
import com.pockyl.diegesis.api.client.StationView
import com.bareminimumstudios.temperandtang.platform.intOrZero
import kotlin.math.abs

/** The goal stays fixed on the near edge. Only its width depends on the recipe. */
internal class AnvilBeat {
    private var installed = false
    private var face = 0
    private var aligned = false
    private var ticks = 0f
    private var perfect = 1f
    private var gap = 0f
    private var following = 0
    private var flash = 0f
    private var score = 0f
    private var count = 0
    private var hits = 0
    fun frame(v:StationView, show:Boolean, until:Float, pulse:Float, grade:Float) {
        val rail = v.node("timing_rail").orElse(null) ?: return
        rail.setVisible(v.isFocused && show)
        if (!v.isFocused || !show) return
        face = v.state().data().intOrZero("hammer_face")
        aligned = face != 0 && face == WorkshopHands.currentFace(v)
        val window=v.state().getControl("perfect_window").coerceAtLeast(1f)
        WorkshopSignals.forView(v).rhythm(until, face == 0 || aligned, window)
        val signals = WorkshopSignals.forView(v)
        count = signals.requiredHits
        hits = signals.completedHits.coerceIn(0,count)
        ticks=until
        perfect=window
        gap=v.state().getControl("next_gap")
        following=(v.state().getControl("phrase_size")-v.state().getControl("phrase_step")).toInt().coerceIn(0,2)
        flash=pulse
        score=grade
        if (installed) return
        installed=true
        rail.setPainter { pose,buffers,_ ->
            val m=MetalSurface(pose.last(),buffers.jewelryBuffer(WorkshopDisplay.white),1f)
            paint(m)
        }
    }
    // A single key at the requested end stays outside the moving timing track.
    private fun faceKey(m: MetalSurface) {
        val x = -face * 8.72f
        val ink = if (aligned) WorkshopText.BENEFIT else WorkshopText.STAGE
        m.box(x,0f,0f,1.17f,.15f,1.14f,0x201D22)
        m.box(x,.155f,0f,1.05f,.06f,1.02f,ink)
        m.box(x,.22f,0f,.94f,.05f,.91f,if (aligned) 0x17513F else 0x392E27)
        // Pixel lettering faces the player. Positive local X points left.
        val glyph = if (face < 0) 0b0110_1001_1001_1111_1001_1001 else 0b1110_1001_1001_1001_1001_1110
        for (row in 0..5) for (col in 0..3) {
            if (glyph and (1 shl (23 - row*4 - col)) != 0)
                m.box(x+(1.5f-col)*.28f,.275f,(2.5f-row)*.26f,.14f,.02f,.13f,ink)
        }
    }
    private fun paint(m:MetalSurface) {
        if (face != 0) faceKey(m)
        // Set the strike inlays into the player-facing edge, clear of all moving notes.
        if (count>0) {
            val cells = count.coerceAtMost(16)
            val span = minOf(10f, cells*1.22f)
            val width = span/cells
            m.box(0f,0f,-1.48f,span/2+.14f,.16f,.39f,0x201D22)
            for (i in 0 until cells) {
                val center = (cells-1-2*i)*width*.5f
                val filled = (i+1)*count <= hits*cells
                m.box(center,.175f,-1.48f,width*.43f,.045f,.27f,if (filled) 0xE2A655 else 0x574D46)
                m.box(center,.225f,-1.30f,width*.43f,.025f,.069f,if (filled) 0xFFE2A1 else 0x8C7864)
            }
        }
        val speed=.43f
        val goal=3.55f
        val half=(perfect+.5f)*speed
        val on=abs(ticks)<perfect+.5f && (face==0 || aligned)
        val near=abs(ticks)<perfect+2.4f
        m.box(0f,0f,0f,7.45f,.15f,1.14f,0x201D22)
        m.box(0f,.155f,0f,7.29f,.07f,1.02f,0x827465)
        m.box(0f,.23f,0f,7.15f,.052f,.86f,0x28262B)
        for (i in -6..6) if (abs(i-goal)>half+.16f) {
            m.box(i.toFloat(),.29f,0f,.048f,.015f,if (i%2==0) .36f else .19f,0x887965)
        }
        val assisted = com.bareminimumstudios.temperandtang.TemperAndTang.config.distinctCues.get()
        val edge=if (on) 0xF1FFF0 else if(near) 0x9AEEC0 else 0x71CE97
        m.box(goal,.31f,0f,half,.05f,.86f,if(assisted) (if(on) 0xA3EDFF else 0x2786AE) else if(on) 0x6DF29A else 0x24935D)
        for (sign in -1..1 step 2) {
            m.box(goal+sign*(half+.078f),.32f,0f,.074f,.11f,1.04f,edge)
            m.box(goal,.38f,sign*.93f,half,.13f,.102f,edge)
            m.box(goal,.38f,sign*1.21f,.32f,.12f,.165f,edge)
        }
        if (assisted && on) for (dir in -1..1 step 2) {
            m.box(goal,.58f,dir*1.51f,.16f,.05f,.13f,0xFFF4CF)
        }
        if(flash>.25f) m.box(0f,.31f,-.95f,7.13f,.03f,.05f,if(score>=.75f) 0xABFFD4 else 0xEC8652)
        for(i in following downTo 0) {
            if (i!=0 && gap<=0f) continue
            val x=goal-(ticks+i*gap)*speed
            if(abs(x)>6.94f) continue
            val z=if(i==0) 1.06f else .67f
            m.box(x,.54f,0f,.234f,.065f,z,0x382521)
            m.box(x,.61f,0f,.14f,.07f,z-.03f,if(i>0)0xE7AE55 else if(on)0xFFFFFF else 0xFFD05A)
            if(i==0) m.box(x,.69f,0f,.21f,.035f,.19f,0xFFFCE2)
        }
    }
}

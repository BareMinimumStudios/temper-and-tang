package com.bareminimumstudios.temperandtang.client

import com.pockyl.diegesis.api.client.MeshShape
import com.pockyl.diegesis.api.client.StationView
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import kotlin.math.*

/** Split Workshop Six bellows: fixed stand/nozzle, hinged boards, flexible textured leather. */
object WorkshopSixBellows {
    // Subpixel leather poses are shared between stations and reused across pump cycles.
    private val meshes=arrayOfNulls<MeshShape>(257)
    private val texture=ResourceLocation.fromNamespaceAndPath("temperandtang","block/workshop_six/blacksmith_bellows")
    fun angle(tick:Long,partial:Float,firing:Boolean):Float {
        if (!firing) return 12.2f
        val phase=((tick%500 + partial)*.038f)%1f
        fun ease(t:Float):Float { val u=t.coerceIn(0f,1f);return u*u*(3f-2f*u) }
        return 8.35f+14.5f*(ease(phase/.56f)-ease((phase-.55f)/.32f))
    }

    fun frame(view:StationView,angle:Float) {
        view.node("workshop_six_bellows_top").ifPresent {it.rotateTo(0f,0f,angle,0f)}
        val key=((angle-8f)*16f).roundToInt().coerceIn(0,256)
        val leather=meshes[key] ?: build(8f+key/16f).also {meshes[key]=it}
        view.node("workshop_six_bellows_leather").ifPresent {it.setShape(leather,texture)}
    }

    private fun build(angle:Float):MeshShape {
        val mesh=MeshShape.builder()
        fold(angle){ x,y,z,u,v,nx,ny,nz -> mesh.corner(x,y,z,u,v,nx,ny,nz) }
        return mesh.build()
    }

    // Both renderers meet the same rotating board at its underside.
    inline fun fold(angle:Float,emit:(Float,Float,Float,Float,Float,Float,Float,Float)->Unit) {
        val slope=tan(angle*PI.toFloat()/180f)
        val inner=-3.60f; val outer=9.89f; val base=-1.99f
        val near=inner*slope-.15f;val far=outer*slope-.15f
        for(side in 0..3) {
            val from=if(side==0 || side==3)inner else outer
            val to=if(side==0 || side==2)outer else inner
            val z0=if(side==0 || side==2)4.4f else -4.4f
            val z1=if(side==0 || side==3)4.4f else -4.4f
            val y0=if(from==inner)near else far
            val y1=if(to==inner)near else far
            val nx=if(side==2)1f else if(side==3)-1f else 0f
            val nz=if(side==0)1f else if(side==1)-1f else 0f
            val u=when(side){0->6.375f;1->4.25f;2->0f;else->1.375f}/16f
            val v=if(side<2)3.25f/16f else 4.625f/16f
            val right=when(side){0->4.25f;1->6.375f;2->1.375f;else->2.75f}/16f
            val bottom=v+1.125f/16f
            emit(from,y0,z0,u,v,nx,0f,nz)
            emit(from,base,z0,u,bottom,nx,0f,nz)
            emit(to,base,z1,right,bottom,nx,0f,nz)
            emit(to,y1,z1,right,v,nx,0f,nz)
        }
    }
}

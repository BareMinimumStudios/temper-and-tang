package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.content.DopRules
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.pockyl.diegesis.api.client.StationView
import org.joml.Vector4f
import kotlin.math.*
import com.bareminimumstudios.temperandtang.smithing.DopMotion

internal class DopGauge {
    var cut:Lapidary.Cut?=null
    var x=0f
    var y=0f
    var z=0f
    var tilt=0f
    var ticks=0f
    var show=false
    var arc=true
    var level=1
    var steady=0f
    private val white=ResourceLocation.fromNamespaceAndPath("minecraft","textures/block/white_concrete.png")
    fun open(view:StationView) {
        view.node("angle_guide").ifPresent {
            it.setPainter {pose,buffers,_ ->
                val stone=cut
                if(show && stone!=null)draw(stone,Ink(pose.last(),buffers.jewelryBuffer(white)))
            }
        }
    }
    private inner class Ink(val pose:PoseStack.Pose,val buffer:VertexConsumer) {
        val scale=1f/(16f*pose.pose().getColumn(0,Vector4f()).length())
        private fun vertex(u:Float,v:Float,d:Float,color:Int) {
            if(d<1f)buffer.addVertex(pose,(23f-u)*scale,(17.515f+d)*scale,(8f+v)*scale)
            else buffer.addVertex(pose,(x-u)*scale,(y+.68f*v+.733f*(d-1f))*scale,(z+.733f*v-.68f*(d-1f))*scale)
            buffer
                .setColor((color shr 16) and 255,(color shr 8) and 255,color and 255,255)
                .setUv(.5f,.5f).setUv1(0,10).setLight(15728880).setNormal(pose,0f,1f,0f)
        }
        fun bar(u:Float,v:Float,w:Float,h:Float,d:Float,color:Int,angle:Float=0f) {
            val sx=cos(angle)*w*.5f;val sy=-sin(angle)*w*.5f
            val rx=sin(angle)*h*.5f;val ry=cos(angle)*h*.5f
            vertex(u-sx-rx,v-sy-ry,d,color);vertex(u+sx-rx,v+sy-ry,d,color)
            vertex(u+sx+rx,v+sy+ry,d,color);vertex(u-sx+rx,v-sy+ry,d,color)
        }


        fun run(left:Int,right:Int,row:Int,color:Int) {
            val l=(left-.5f)*GRID
            val r=(right+.5f)*GRID
            val bottom=(row-.5f)*GRID
            val top=(row+.5f)*GRID
            vertex(l,bottom,.024f,color);vertex(r,bottom,.024f,color)
            vertex(r,top,.024f,color);vertex(l,top,.024f,color)
        }
        fun stamp(u:Float,v:Float,shape:Array<String>,palette:IntArray) {
            for(row in shape.indices) {
                val pixels=shape[row]
                var col=0
                while(col<pixels.length) {
                    val start=col
                    val index=pixels[col++]-'0'
                    while(col<pixels.length && pixels[col]==pixels[start]) col++
                    if(index>0)bar(u+(start+col-pixels.length)*PIX*.5f,
                        v+((shape.size-1)*.5f-row)*PIX,(col-start)*PIX,PIX,.062f,palette[index])
                }
            }
        }

        fun marker(degrees:Float,aligned:Boolean) {
            val r=DopMotion.RADIUS
            val a=degrees*.017453293f
            val u=sin(a)*r
            val v=cos(a)*r
            bar(u,v,.426f,1.01f,.115f,DARK,a)
            bar(u,v,.257f,.826f,.13f,if(aligned)0xFFF9DA else 0xFFB846,a)
            bar(u-.314f*sin(a),v-.314f*cos(a),.257f,.19f,.146f,if(aligned)0xD5B98B else 0xD48033,a)
        }
    }
    private class Cell(val x:Int,val degrees:Float,val edge:Int,val lip:Boolean,val mark:Int)
    private class Row(val y:Int,val cells:List<Cell>)
    private companion object {
        const val DENSITY=22
        const val GRID=1f/DENSITY
        const val PIX=.048f
        const val DARK=0x2A1F1D
        val stone=arrayOf(
            "000000111000000",
            "000001111100000",
            "000011444110000",
            "000114444411000",
            "001144333441100",
            "011443333344110",
            "114433323334411",
            "114433222334411",
            "114433323334411",
            "011443333344110",
            "001144333441100",
            "000114444411000",
            "000011444110000",
            "000001111100000",
            "000000111000000"
        )
        val empty=intArrayOf(0,DARK,0x4A372B,0x574138,0xB18B5F)
        val filled=intArrayOf(0,DARK,0x2296B7,0x49DAEE,0xCCF5EF)
        val cloudy=intArrayOf(0,DARK,0xAF682B,0xEBA44E,0xFFDD87)
        val lost=intArrayOf(0,DARK,0x823B2C,0xBB5942,0xFC986A)
        val xPos=intArrayOf(-30,-33,-34,-33,-30)
        val yPos=intArrayOf(-17,-9,0,9,17)
        // A single pixel grid for the tracks. Retain subpixel travel on the two sliding markers.
        val rows=buildList {
            val radius=5*DENSITY
            for(y in -radius..radius) {
                val line=ArrayList<Cell>()
                for(x in -radius..radius) {
                    val r2=((x*x+y*y)*100f*GRID*GRID).roundToInt()
                    if(r2 !in 1738..2372) continue
                    val raw=atan2(x.toFloat(),y.toFloat())*57.29578f
                    val a=if(y<0 && raw<0)raw+360 else raw
                    val cap=if(y>0)abs(a)-66f else abs(a-176f)-63.5f
                    if(cap>1.7f)continue
                    val edge=if(cap>0 || r2 !in 1832..2265)DARK else 0
                    val index=(a/8f).roundToInt()
                    val mark=when {
                        y<=0->0
                        index%2==0 && abs(a-index*8f)<=1.2f ->0xDBA755
                        abs(a-index*8f)<.72f && r2>=2043 ->0xA07B50
                        else ->0
                    }
                    line+=Cell(x,a,edge,r2<1945,mark)
                }
                if(line.isNotEmpty())add(Row(y,line))
            }
        }
    }

    private fun draw(c:Lapidary.Cut,m:Ink) {
        val stop=DopRules.depth(c)
        if(arc && !c.done) {
            val goal=DopRules.goal(c,ticks)
            val tol=DopRules.tolerance(c,level)
            val aligned=abs(tilt-goal)<=tol
            val progress=(ticks-DopRules.LEAD).coerceAtLeast(0f)
            val limit=stop+7
            val span=122f/limit
            val start=237f-(stop+DopRules.band(c)+.5f)*span
            val end=237f-(stop-DopRules.band(c)-.5f)*span
            val cursor=237f-span*progress.coerceAtMost(limit.toFloat())
            val targetAngle = goal * DopMotion.SCALE
            val angleBand = tol * DopMotion.SCALE
            for(row in rows) {
                var left=0
                var prev=0
                var last=0
                for(cell in row.cells) {
                    val a=cell.degrees
                    val bright=cell.lip
                    val color=when {
                        cell.edge!=0->cell.edge
                        row.y>0 && abs(a-targetAngle)<=angleBand ->if(bright)0x32B769 else 0x55ED93
                        row.y>0 && abs(a-targetAngle)<=angleBand+1.1f ->DARK
                        cell.mark!=0->cell.mark
                        row.y<0 && abs(a-start)<.68f ->DARK
                        row.y<0 && abs(a-end)<.68f ->DARK
                        row.y<0 && a<start ->if(bright)0xDF744A else 0xAD4932
                        row.y<0 && a<=end ->if(bright)0xA3F9FF else 0x44DBEF
                        row.y<0 && a>=cursor ->if(bright)0xFFDA80 else 0xE8A849
                        bright ->0x72543B
                        else->0x503D33
                    }
                    if(color!=last || cell.x!=prev+1) {
                        if(last!=0)m.run(left,prev,row.y,last)
                        left=cell.x
                        last=color
                    }
                    prev=cell.x
                }
                m.run(left,prev,row.y,last)
            }
            m.marker(tilt*DopMotion.SCALE,aligned)
            m.marker(cursor,true)
        }
        for(i in 0..4) {
            val palette=when {
                i<c.grade->filled
                i<c.grade+c.flaws->cloudy
                i<=c.step->lost
                else->empty
            }
            m.stamp(xPos[i]*.1f,yPos[i]*.1f,stone,palette)
        }
        // Dull, stepped patches at the edge of the gem clear as the last polish advances.
        if(c.flaws>0) {
            val fade=if(c.correcting)(steady/stop).coerceIn(0f,1f) else 0f
            for(i in 0 until c.flaws) {
                val side=if(i%2==0)1 else -1
                val h=if(i<2)-.35f else .22f
                val t=if(i==0)1f-fade else 1f
                if(t>.03f) {
                    m.bar(.48f*side,h,.58f*t,.31f*t,1.79f,0x595557,-.42f*side)
                    m.bar(.46f*side,h+.046f,.46f*t,.23f*t,1.84f,0xB9B4A2,-.42f*side)
                    m.bar(.36f*side,h+.11f,.19f*t,.14f*t,1.9f,0xFFE4AD)
                }
            }
        }
    }
}

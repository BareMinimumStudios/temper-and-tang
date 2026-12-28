package com.bareminimumstudios.temperandtang.legacy

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer

internal fun VertexConsumer.addVertex(p:PoseStack.Pose,x:Float,y:Float,z:Float)=vertex(p.pose(),x,y,z)
internal fun VertexConsumer.setColor(r:Int,g:Int,b:Int,a:Int)=color(r,g,b,a)
internal fun VertexConsumer.setColor(c:Int)=color(c)
internal fun VertexConsumer.setUv(u:Float,v:Float)=uv(u,v)
internal fun VertexConsumer.setLight(light:Int)=uv2(light)
internal fun VertexConsumer.setOverlay(overlay:Int)=overlayCoords(overlay)
internal fun VertexConsumer.setUv1(u:Int,v:Int)=overlayCoords(u,v)
internal fun VertexConsumer.setNormal(p:PoseStack.Pose,x:Float,y:Float,z:Float) {
    normal(p.normal(),x,y,z)
    endVertex()
}

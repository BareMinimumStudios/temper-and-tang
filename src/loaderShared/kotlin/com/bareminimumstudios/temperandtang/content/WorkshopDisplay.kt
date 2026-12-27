package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.client.MetalSurface
import com.bareminimumstudios.temperandtang.client.MoltenCharge
import com.bareminimumstudios.temperandtang.client.WorkshopSixBellows
import com.bareminimumstudios.temperandtang.smithing.ThermalState
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.math.Axis
import com.pockyl.diegesis.api.client.DiegesisClient
import net.minecraft.client.renderer.BiomeColors
import net.minecraft.client.multiplayer.ClientLevel
import com.bareminimumstudios.temperandtang.platform.rotateWorkshop
import net.minecraft.core.Direction
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BlockStateProperties

/** Frame data only. No reference to the world or to the station escapes extraction. */
internal class WorkshopDisplay {
    var angle = 0f
    var fold = 0f
    var water = 0f
    var tint = 0
    var rack = false
    var hearth = false
    var alloy = false
    var visible = false
    var hotBars = false
    var split = false
    var glow = false
    var casting = false
    private var finishedBar = false
    var drawsBellows = false
    private var ember = false
    val drawsMetal get() = casting || finishedBar || glow || ember
    val charge = MoltenCharge()
    private var dipPitch = 0f

    fun sample(be: WorkshopSupply, partial: Float, emit: (ItemStack, Float, Float, Float, Float, Float, Boolean) -> Unit) {
        visible = false
        water = 0f
        dipPitch = 0f
        var remaining = 0f
        val level = be.level as? ClientLevel ?: return
        val b = be.blockState.block as? SupplyWorkshopBlock ?: return
        hearth = b.kind == "hearth"
        alloy = b.kind.endsWith("alloy_forge")
        if (b.kind == "trough") {
            val amount = be.blockState.getValue(BarrelWater.LEVEL)
            // The charge is paid at the start. Show it until the blade leaves the bath.
            if (be.quenchUntil > level.gameTime && be.bench["stock"]?.isEmpty == false)
                remaining = be.quenchUntil - level.gameTime - partial
            val moving = level.gameTime - be.waterFrame in 0L..2L && DiegesisClient.station(be.blockPos).map { it.isInUse }.orElse(false)
            water = when {
                moving -> be.waterY
                remaining > 0f -> {
                    val depth = (remaining / 5f).coerceAtMost(1f)
                    if (amount == 0) 1.04f + 10.45f * depth else 11.49f + 2.5f * depth
                }
                amount == 2 -> 13.99f
                amount == 1 -> 11.49f
                else -> 0f
            } / 16f
            if (water > 0) tint = BiomeColors.getAverageWaterColor(level, be.blockPos)
        }
        // The chimney continues smoking briefly after a pour. Keep a dim bed of
        // coals until LIT clears, without extending the batch or consuming fuel.
        ember = alloy && !be.working && !be.glow && lit(be.blockState)
        rack = b.kind == "bowyer" && be.bench["shaft"]?.item !is net.minecraft.world.item.ProjectileWeaponItem && be.bench["finished"].let {
            it == null || it.isEmpty || it.item == Items.ARROW
        }
        if (!rack && !hearth && !ember && !be.glow && be.bench.isEmpty() && be.stock.isEmpty && be.supply.isEmpty && be.additive.isEmpty) return
        // While the shell is still hidden the scene supplies the physical bellows.
        // As soon as focus ends only the live block may draw the metal and fire.
        val scene = DiegesisClient.station(be.blockPos).orElse(null)
        if (scene?.isFocused == true || b.kind == "bowyer" && scene?.isBlockHidden == true) return
        drawsBellows = hearth && scene?.isBlockHidden != true
        visible = true
        glow = be.glow
        casting = alloy && be.working
        finishedBar = alloy && be.cast && !casting && !be.stock.isEmpty
        angle = when (be.blockState.getValue(WorkshopBlock.FACING)) {
            Direction.SOUTH -> 180f
            Direction.WEST -> 90f
            Direction.EAST -> -90f
            else -> 0f
        }
        if (hearth) fold = WorkshopSixBellows.REST
        split = be.stock.count > 1
        hotBars = hearth && glow && BuiltInRegistries.ITEM.getKey(be.stock.item).path.endsWith("_ingot")
        charge.time = fireTime(level.gameTime, be.blockPos, partial)
        if (finishedBar) {
            charge.p = 1f
            charge.copper = be.stock.item == TemperContent.item("bronze_ingot")
            charge.nether = be.stock.item == Items.NETHERITE_INGOT
            charge.flowing = false
        } else if (casting || hearth && glow) {
            val elapsed = if (glow) (level.gameTime - be.synced + partial).coerceIn(0f, 21f) else 0f
            charge.p = ((be.workTicks + elapsed) / be.workDuration.coerceAtLeast(1)).coerceIn(0f, 1f)
            charge.copper = be.stock.item == Items.COPPER_INGOT
            charge.nether = be.stock.item == Items.NETHERITE_SCRAP
            charge.flowing = glow
        }
        fun show(item: ItemStack?, x: Float, y: Float, z: Float, size: Float, twist: Float = 0f) {
            if (item == null || item.isEmpty) return
            val cube = item.item is BlockItem
            val scale = if (cube) size * .8f else size
            emit(item, x, y + scale * (if (cube) .25f else .021f) + .03f, z, scale, twist, glow || ThermalState.hot(item, level))
        }
        val items=be.bench
        // The bench hammer is a solid model. Use its actual head radius, not sprite thickness.
        fun hammer(x: Float, yaw: Float) {
            val tool = items["hammer"] ?: return
            if (tool.isEmpty) return
            if (tool.item is SmithingHammerItem) {
                emit(tool, x, 13.25f + .8f + .025f, 8f, 6.4f, yaw, false)
            } else show(tool, x, 13.30f, 8f, 6.4f, 45f + yaw)
        }
        when(b.kind){
            "finishing"->{
                show(items["weapon"]?:items["finished"],8.3f,13.33f,7.55f,8.55f,84f)
                show(items["material"],13.3f,13.32f,10.85f,3.8f)
                hammer(2.65f, 13f)
            }
            "forge"->{
                val work = items["workpiece"]?.takeUnless { it.isEmpty } ?: items["gear"]
                if (work != null && !work.isEmpty) show(work,7.6f,13.33f,7.6f,8.25f,84f)
                else for (i in 0..8) show(items["grid"+i],12f-3.55f*(i%3),13.30f,11.5f-3.5f*(i/3),3.75f)
                hammer(1.85f, 0f)
                show(items["blueprint"],15f,13.35f,9f,5.3f)
                show(items["flux"],12.25f,13.32f,10.85f,3.1f)
            }
            "bowyer" -> {
                show(items["shaft"],27f,16.5f,9f,4f)
                show(items["binding"],27f,16.5f,3.5f,4f)
                show(items["point"],5f,16.5f,9f,4f)
                show(items["catch"],5f,16.5f,3.5f,4f)
                show(items["finished"],16f,16.85f,7f,8f)
            }
            "jeweler"->{
                show(items["stone"],23f,18.43f,8f,6.6f)
                show(items["metal"],10.75f,16.68f,12.75f,5.55f)
                show(items["finished"],8.5f,16.57f,5f,8f)
            }
            "trough" -> {
                // Lift clear of the hoop before sliding back onto the two wooden rests.
                val overBath = (remaining / 4f).coerceIn(0f, 1f)
                val immersed = ((remaining - 4f) / 5f).coerceIn(0f, 1f)
                dipPitch = 51f * immersed
                val y = 15.88f + .65f * overBath - (if (water > .8f) 1.88f else 3.65f) * immersed
                show(items["stock"],12.75f - 4.15f * overBath,y,8f + .55f * immersed,4.8f,135f)
            }
            "hearth" -> if (!hotBars) {
                show(be.stock, 10.84f, 9.44f, if (split) 12.85f else 16f, if (split) 6.5f else 10.5f, 1f)
                if (split) show(be.stock, 10.84f, 9.44f, 19.15f, 6.5f, -4f)
            }
            else -> {
                // Match the focused firebox. The door ends at Z 8.90 and the fire starts at 13.83.
                show(be.supply, 20.1f, 13.38f, 11.24f, 3.44f)
                if (!casting || charge.p < MoltenCharge.POUR_START) {
                    if (!finishedBar) show(be.stock, 11.9f, 13.38f, 11.24f, 3.44f)
                    show(be.additive, 16f, 13.38f, 11.24f, 3.44f)
                }
            }
        }
    }

    fun drawRack(pose: PoseStack.Pose, buf: VertexConsumer, light: Int) {
        fun vertex(x: Float, y: Float, u: Float, v: Float) {
            buf.addVertex(pose, x, y, 13.5f).setColor(255,255,255,255).setUv(u,v)
                .setUv1(0,10).setLight(light).setNormal(pose,0f,0f,-1f)
        }
        vertex(6.5f,15.6f,1f,.75f)
        vertex(6.5f,22.1f,1f,.0625f)
        vertex(25.5f,22.1f,0f,.0625f)
        vertex(25.5f,15.6f,0f,.75f)
    }

    fun align(ps: PoseStack) {
        ps.translate(.5,0.0,.5)
        ps.rotateWorkshop(Axis.YP.rotationDegrees(angle))
        ps.translate(-.5,0.0,-.5)
        ps.scale(.0625f,.0625f,.0625f)
        if (hearth) {
            ps.translate(0.0,0.0,-4.76)
            ps.scale(1f,1f,.855f)
        } else if(alloy) {
            ps.translate(-7.68,0.0,0.0)
            ps.scale(.98f,1f,1f)
        }
    }

    fun itemPose(ps: PoseStack, x: Float, y: Float, z: Float, size: Float, twist: Float, hammer: Boolean) {
        ps.translate(x, y, z)
        if (dipPitch != 0f) {
            ps.rotateWorkshop(Axis.YP.rotationDegrees(-2f * dipPitch))
            ps.rotateWorkshop(Axis.XP.rotationDegrees(dipPitch))
        }
        ps.rotateWorkshop(Axis.YP.rotationDegrees(twist))
        if (hammer) {
            // Local Y=5 is the centre of the head, and the shaft already runs along Z.
            ps.rotateWorkshop(Axis.ZP.rotationDegrees(90f))
            ps.scale(size, size, size)
            ps.translate(0f, 3f / 16f, 0f)
        } else {
            ps.rotateWorkshop(Axis.XP.rotationDegrees(-90f))
            ps.scale(size, size, size)
        }
    }

    fun metal(pose: PoseStack.Pose, buf: VertexConsumer) {
        val metal = MetalSurface(pose, buf)
        if (glow || ember) metal.fire(hearth, charge.time, if (ember) AFTERGLOW else 1f)
        if (casting || finishedBar) charge.render(metal, finishedBar)
        if (hotBars) {
            val fraction = charge.p
            val heat=0xFF0000 or ((82+107*fraction).toInt() shl 8) or (32+66*fraction).toInt()
            fun bar(z:Float) {
                metal.box(5.41f,4.71f,z,1.82f,.46f,.76f,heat)
                metal.box(5.41f,5.17f,z,1.56f,.08f,.61f,heat+0x001808)
            }
            bar(if(split)6.91f else 8f)
            if(split)bar(9.09f)
        }
    }

    fun bellowsPose(ps: PoseStack) {
        ps.translate(23.7168,10.24,16.0)
        ps.scale(.48f,.48f,.48f)
    }

    fun bellows(pose: PoseStack.Pose, buf: VertexConsumer, light: Int, overlay: Int, wood: Boolean) {
        fun point(x:Float,y:Float,z:Float,u:Float,v:Float,nx:Float,ny:Float,nz:Float) {
            buf.addVertex(pose,x,y,z).setColor(255,255,255,255).setUv(u,v).setOverlay(overlay)
                .setLight(light).setNormal(pose,nx,ny,nz)
        }
        if (!wood) {
            WorkshopSixBellows.fold(fold, ::point)
            return
        }
        point(11.311752f,1.349472f,-5.2f,0.0703125f,0.73046875f,0f,0f,-1f)
        point(11.311752f,-0.250528f,-5.2f,0.0703125f,0.73828125f,0f,0f,-1f)
        point(-3.888248f,-0.250528f,-5.2f,0.12890625f,0.73828125f,0f,0f,-1f)
        point(-3.888248f,1.349472f,-5.2f,0.12890625f,0.73046875f,0f,0f,-1f)
        point(16.90136f,1.3438f,-0.8f,0.5234375f,0.73046875f,0f,0f,-1f)
        point(16.90136f,-0.2562f,-0.8f,0.5234375f,0.73828125f,0f,0f,-1f)
        point(11.30136f,-0.2562f,-0.8f,0.54296875f,0.73828125f,0f,0f,-1f)
        point(11.30136f,1.3438f,-0.8f,0.54296875f,0.73046875f,0f,0f,-1f)
        point(-3.888248f,1.349472f,5.2f,0.0703125f,0.73046875f,0f,0f,1f)
        point(-3.888248f,-0.250528f,5.2f,0.0703125f,0.73828125f,0f,0f,1f)
        point(11.311752f,-0.250528f,5.2f,0.12890625f,0.73828125f,0f,0f,1f)
        point(11.311752f,1.349472f,5.2f,0.12890625f,0.73046875f,0f,0f,1f)
        point(11.30136f,1.3438f,0.8f,0.5234375f,0.73046875f,0f,0f,1f)
        point(11.30136f,-0.2562f,0.8f,0.5234375f,0.73828125f,0f,0f,1f)
        point(16.90136f,-0.2562f,0.8f,0.54296875f,0.73828125f,0f,0f,1f)
        point(16.90136f,1.3438f,0.8f,0.54296875f,0.73046875f,0f,0f,1f)
        point(-3.888248f,1.349472f,-5.2f,0.13671875f,0.73046875f,-1f,0f,0f)
        point(-3.888248f,-0.250528f,-5.2f,0.13671875f,0.73828125f,-1f,0f,0f)
        point(-3.888248f,-0.250528f,5.2f,0.17578125f,0.73828125f,-1f,0f,0f)
        point(-3.888248f,1.349472f,5.2f,0.17578125f,0.73046875f,-1f,0f,0f)
        point(11.30136f,1.3438f,-0.8f,0.83203125f,0.63671875f,-1f,0f,0f)
        point(11.30136f,-0.2562f,-0.8f,0.83203125f,0.64453125f,-1f,0f,0f)
        point(11.30136f,-0.2562f,0.8f,0.83984375f,0.64453125f,-1f,0f,0f)
        point(11.30136f,1.3438f,0.8f,0.83984375f,0.63671875f,-1f,0f,0f)
        point(11.311752f,1.349472f,5.2f,0.13671875f,0.73046875f,1f,0f,0f)
        point(11.311752f,-0.250528f,5.2f,0.13671875f,0.73828125f,1f,0f,0f)
        point(11.311752f,-0.250528f,-5.2f,0.17578125f,0.73828125f,1f,0f,0f)
        point(11.311752f,1.349472f,-5.2f,0.17578125f,0.73046875f,1f,0f,0f)
        point(16.90136f,1.3438f,0.8f,0.83203125f,0.63671875f,1f,0f,0f)
        point(16.90136f,-0.2562f,0.8f,0.83203125f,0.64453125f,1f,0f,0f)
        point(16.90136f,-0.2562f,-0.8f,0.83984375f,0.64453125f,1f,0f,0f)
        point(16.90136f,1.3438f,-0.8f,0.83984375f,0.63671875f,1f,0f,0f)
        point(-3.888248f,1.349472f,-5.2f,0.42578125f,0.73046875f,0f,1f,0f)
        point(-3.888248f,1.349472f,5.2f,0.42578125f,0.76953125f,0f,1f,0f)
        point(11.311752f,1.349472f,5.2f,0.484375f,0.76953125f,0f,1f,0f)
        point(11.311752f,1.349472f,-5.2f,0.484375f,0.73046875f,0f,1f,0f)
        point(11.30136f,1.3438f,-0.8f,0.5234375f,0.73046875f,0f,1f,0f)
        point(11.30136f,1.3438f,0.8f,0.5234375f,0.73828125f,0f,1f,0f)
        point(16.90136f,1.3438f,0.8f,0.54296875f,0.73828125f,0f,1f,0f)
        point(16.90136f,1.3438f,-0.8f,0.54296875f,0.73046875f,0f,1f,0f)
        point(-3.888248f,-0.250528f,5.2f,0.18359375f,0.73046875f,0f,-1f,0f)
        point(-3.888248f,-0.250528f,-5.2f,0.18359375f,0.76953125f,0f,-1f,0f)
        point(11.311752f,-0.250528f,-5.2f,0.2421875f,0.76953125f,0f,-1f,0f)
        point(11.311752f,-0.250528f,5.2f,0.2421875f,0.73046875f,0f,-1f,0f)
        point(11.30136f,-0.2562f,0.8f,0.5234375f,0.73046875f,0f,-1f,0f)
        point(11.30136f,-0.2562f,-0.8f,0.5234375f,0.73828125f,0f,-1f,0f)
        point(16.90136f,-0.2562f,-0.8f,0.54296875f,0.73828125f,0f,-1f,0f)
        point(16.90136f,-0.2562f,0.8f,0.54296875f,0.73046875f,0f,-1f,0f)
    }

    fun surface(pose: PoseStack.Pose, buf: VertexConsumer, light: Int, overlay: Int, u0: Float, v0: Float, u1: Float, v1: Float) {
        fun point(x:Float,z:Float,u:Float,v:Float) {
            buf.addVertex(pose,x,water,z).setColor(tint shr 16 and 255,tint shr 8 and 255,tint and 255,215)
                .setUv(u,v).setOverlay(overlay).setLight(light).setNormal(pose,0f,1f,0f)
        }
        point(.25f,.25f,u0,v0)
        point(.25f,.75f,u0,v1)
        point(.75f,.75f,u1,v1)
        point(.75f,.25f,u1,v0)
    }

    companion object {
        const val AFTERGLOW = .46f
        // Give neighbors independent flicker, continuous across focused and world rendering.
        fun fireTime(tick: Long, pos: net.minecraft.core.BlockPos, partial: Float): Float =
            ((tick % 2400) + partial + ((pos.x * 13 + pos.z * 7) and 31)) * .05f

        fun lit(state: BlockState) = state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT)

        val skin = ResourceLocation.fromNamespaceAndPath("temperandtang","textures/block/workshop_six/blacksmith_bellows.png")
        val board = ResourceLocation.fromNamespaceAndPath("temperandtang","textures/block/wrought1.png")
        val rackBow = ResourceLocation.fromNamespaceAndPath("temperandtang","textures/block/bowyer_recurve.png")
        val white = ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png")
        val stillWater = ResourceLocation.withDefaultNamespace("block/water_still")
    }
}

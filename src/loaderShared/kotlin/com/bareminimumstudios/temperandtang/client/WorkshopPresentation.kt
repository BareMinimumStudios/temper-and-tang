package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.booleanOrFalse
import com.bareminimumstudios.temperandtang.platform.floatOrZero
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.itemById
import com.bareminimumstudios.temperandtang.platform.longOrZero
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.smithing.CraftMaterials
import com.bareminimumstudios.temperandtang.smithing.ForgeMaterial
import com.bareminimumstudios.temperandtang.smithing.HotMetalHandling
import com.bareminimumstudios.temperandtang.smithing.RhythmLatency
import com.bareminimumstudios.temperandtang.smithing.RhythmTrack
import com.bareminimumstudios.temperandtang.smithing.ThermalState
import com.bareminimumstudios.temperandtang.smithing.WeaponFinishes
import com.bareminimumstudios.temperandtang.smithing.WorkshopMotion as Motion
import com.bareminimumstudios.temperandtang.smithing.WorkshopPlans
import com.bareminimumstudios.temperandtang.station.FinishingStation
import com.bareminimumstudios.temperandtang.station.ThermalStations
import com.pockyl.diegesis.api.client.*
import com.pockyl.diegesis.api.scene.Visual
import kotlin.math.*
import net.minecraft.client.Minecraft
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.entity.HumanoidArm
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import org.joml.Vector3f

/** One accepted server event drives the contact pose, particles and local sound together. */
class HammerPresentation(private val finishing:Boolean) {
    private val polish = FinalPass()
    private val camera = WorkshopCamera()
    private var reveal = 0f
    private data class Strike(val pitch:Float,val sparks:Boolean,val accuracy:Float)
    private val pending=ArrayDeque<Strike>()
    private var strike:Strike?=null
    private var elapsed=0f
    private var impacted=false
    private val draw = DrawingStroke()
    private var workMaterial=ForgeMaterial.NEUTRAL
    private var colorTarget=""
    private val metalIndices = IntArray(9)
    private val stock = ArrayList<ItemStack>(9)
    private fun heatDeadline(stack: ItemStack): Long =
        if (stack.isEmpty || !stack.has(DataComponents.CUSTOM_DATA)) 0L
        else ThermalState.data(stack).longOrZero("hot_until")
    private var lastTarget=""
    private var cachedItem=""
    val busy get()=strike!=null || pending.isNotEmpty()
    private var anchor=0f
    private var sinceSync=0f
    private var marker=0f
    private var noteId=0L
    private var initialized=false
    private var glow=0f
    private var glowScore=0f
    private var pulseTime=0f
    private var wasWorking=false
    private var beatArmed=false
    private fun surface(view:StationView):Float=if(finishing)14.4f else if(view.level().getBlockState(view.pos()).`is`(TemperContent.block("shaping_anvil")))13.4f else 16.4f
    private var lastTimingProbe=0
    private fun acknowledgeTiming(view:StationView) {
        val nonce=view.state().data().intOrZero("timing_probe")
        if(view.isFocused && nonce!=0 && nonce!=lastTimingProbe) {
            lastTimingProbe=nonce
            view.sendAction("timing_ack",CompoundTag().also {it.putInt("nonce",nonce)})
        }
    }
    fun sync(view:StationView) {
        acknowledgeTiming(view)
        val state=view.state()
        val period=state.getControl("period").coerceAtLeast(1f)
        val rawUntil=state.getControl("target").takeIf {it>0f}?:((.5f-state.getControl("phase"))*period)
        val mc=Minecraft.getInstance()
        val ping=if(state.data().contains("rhythm_ping"))state.data().intOrZero("rhythm_ping")else mc.player?.uuid?.let {mc.connection?.getPlayerInfo(it)?.latency}?:0
        val until=rawUntil-RhythmLatency.ticks(ping,TemperAndTang.config.latencyCompensationTicks.get())
        if(state.getControl("target")>0f || state.getControl("phase")>0f)beatArmed=true
        val id=state.data().longOrZero("rhythm_target")
        if(!initialized){marker=until;initialized=true}
        else if(id!=0L && noteId!=0L && id!=noteId)marker+=(id-noteId).toFloat()
        noteId=id
        anchor=until;sinceSync=0f
    }

    fun effect(effect:ResourceLocation,data:CompoundTag) {
        if(effect!=TemperAndTang.id("hammer_strike"))return
        if(pending.size<40)pending.addLast(Strike(data.floatOrZero("pitch"),data.booleanOrFalse("sparks"),data.floatOrZero("accuracy")))
    }
    fun frame(view:StationView,dt:Float) {
        acknowledgeTiming(view)
        val state=view.state();val ready=!state.getOutput("result").isEmpty
        val input=if(finishing)state.getItem(FinishingStation.WEAPON) else state.getItem(ThermalStations.GEAR)
        val working=if(finishing)!input.isEmpty && !state.getItem(FinishingStation.HAMMER).isEmpty && WeaponFinishes.ingredient(state.getItem(FinishingStation.MATERIAL))!=null else state.data().stringOrEmpty("status")=="work"
        if(working && !wasWorking){initialized=false;sync(view)}
        if(!working){marker=0f;initialized=false;beatArmed=false}
        wasWorking=working
        val shaping = !finishing && !state.data().booleanOrFalse("reforging") && !state.data().booleanOrFalse("precision_refining")
        if(strike==null && pending.isNotEmpty()){
            strike=pending.removeFirst();elapsed=0f;impacted=false
            if(shaping) draw.start()
        }
        val advance = if (shaping) dt.coerceAtMost(.065f) * (if (pending.isNotEmpty()) 1.38f else .94f) else dt*1.35f
        val landing = strike!=null && !impacted && elapsed<Motion.IMPACT && elapsed+advance>=Motion.IMPACT
        // No camera motion while a strike still needs timing.
        if (landing && ready && pending.isEmpty()) reveal = if (finishing) 1.38f else .66f
        if (!ready || working && !finishing) reveal = 0f
        reveal = (reveal - dt).coerceAtLeast(0f)
        camera.follow(view, dt, (reveal * 3f).coerceAtMost(1f), if (finishing) 1.8f else 1.25f)
        if (shaping) {
            draw.frame(dt, working, ready, busy, elapsed)
            if (landing) draw.contact(ready && pending.isEmpty())
        }
        val linger = shaping && ready && draw.hold
        val sweep = if (shaping) draw.sideOffset else 0f
        val show=working || busy || linger
        if(!finishing) {
            view.node("blueprint").ifPresent { it.setVisible(!show && !ready && !state.data().booleanOrFalse("reforging")) }
            view.node("hammer").ifPresent { it.scaleTo(if(shaping && ready && draw.lastStrike) Motion.ease((draw.sinceImpact-.33f)/.21f) else 1f,0f) }
        }
        stock.clear()
        var until = heatDeadline(input)
        if (!finishing) {
            for (slot in 0..8) {
                val stack = state.getItem(ThermalStations.grid(slot))
                if (input.isEmpty) until = maxOf(until, heatDeadline(stack))
                metalIndices[slot] = if (WorkshopPlans.metal(stack)) stock.size.also { stock.add(stack) } else -1
            }
        }
        val heatTicks = until - view.level().gameTime
        val remaining = (heatTicks.toFloat() / TemperAndTang.config.workingHeatTicks.get().coerceAtLeast(1)).coerceIn(0f, 1f)
        if (working && shaping) draw.heldHeat = remaining
        val heat = if(shaping && ready && show)draw.heldHeat else remaining
        val hot = heat > 0f
        val glowing = hot || glow > 0f
        var workpieceVisible = false
        val refining=!finishing && state.data().booleanOrFalse("precision_refining")
        val refiningBed=if(view.level().getBlockState(view.pos()).`is`(TemperContent.block("shaping_anvil")))13.25f else 16f
        val contactY=if(refining)refiningBed+3f*.42f else surface(view) + (if (shaping) .10f else 0f)
        val workpieceY=if(refining)refiningBed+.42f else contactY-.15f
        val side=if(Minecraft.getInstance().player?.mainArm==HumanoidArm.LEFT)-1 else 1
        val pose=view.node("strike_pose")
        val grip=if(pose.isPresent)Motion.sideHammerGrip(contactY,side)else Motion.hammerGrip(contactY)
        val withdraw = if (finishing && ready && impacted && pending.isEmpty()) Motion.ease((elapsed-Motion.IMPACT)/.23f) else if (shaping && ready && draw.lastStrike) Motion.ease((draw.sinceImpact-.055f)/.32f) else 0f
        val lift = if (shaping) (1f-draw.travel)*1.3f + withdraw*.5f else 0f
        pose.ifPresent {it.moveTo(grip.x-8f+sweep-side*withdraw*.7f,grip.y+lift,grip.z+5.2f*withdraw,0f);it.rotateTo(0f,90f*side,0f,0f)}
        view.node("strike").ifPresent {
            it.setVisible(show && withdraw < .999f)
            it.scaleTo(1f - withdraw*.78f,0f)
            if(pose.isPresent)it.moveTo(0f,0f,0f,0f)else it.moveTo(grip.x-8f,grip.y,grip.z,0f)
            val angle = if (shaping) draw.angle(elapsed, strike!=null) else if(strike!=null) draw.angle(elapsed,true) else -42f
            it.rotateTo(angle,0f,0f,0f);it.setTint(0xFFFFFFFF.toInt())
        }
        // Keep the physical tool identical to the held item; no disembodied glove geometry.
        view.node("smith_hand").ifPresent {it.setVisible(false)}
        view.node("hammer").ifPresent {it.setVisible(!show || withdraw>=.95f)}
        view.node("impact").ifPresent {it.moveTo(0f,contactY,0f,0f)}
        run {
            val reforging=state.data().booleanOrFalse("reforging")
            val progress=if(shaping && ready && show) draw.heldCount else state.getControl("progress").toInt()
            val visibleHits=(progress-pending.size-if(strike!=null && !impacted && !(shaping && landing))1 else 0).coerceAtLeast(0)
            val existing=finishing || reforging
            val id=if(existing && !input.isEmpty)BuiltInRegistries.ITEM.getKey(input.item).toString() else if(finishing)cachedItem else if(shaping && ready && draw.heldTarget.isNotEmpty())draw.heldTarget else state.data().stringOrEmpty("target")
            if(id.isNotEmpty())cachedItem=id
            val targetItem=ResourceLocation.tryParse(id)?.let {itemById(it)}?:Items.AIR
            val required=if(finishing)TemperAndTang.config.requiredStrikes.get()else if(shaping && ready)draw.heldCount else state.getControl("required").toInt().coerceAtLeast(1)
            if(shaping && working) {
                draw.heldCount=required
                draw.heldProgress=visibleHits
                if (id.isNotEmpty()) draw.heldTarget=id
            }
            val stage = when {
                existing -> id
                refining -> "refining_billet"
                else -> when (Motion.formingStage(visibleHits, required)) {
                    0 -> "shaping_billet"
                    1 -> if (WorkpieceForms.plate(targetItem)) "armor_plate" else "drawn_stock"
                    else -> WorkpieceForms.model(targetItem)
                }
            }
            if (existing && !input.isEmpty && strike != null && !impacted) {
                workMaterial = CraftMaterials.recorded(input).takeUnless { it == ForgeMaterial.NEUTRAL }
                    ?: CraftMaterials.identify(input)
            }
            if(!existing) {
                if(stock.isNotEmpty())workMaterial=CraftMaterials.choose(ItemStack(targetItem),stock)
                else if(colorTarget!=id)workMaterial=CraftMaterials.identify(ItemStack(targetItem))
                colorTarget=id
            }
            val key=(if(existing)"item:" else "stock:"+workMaterial.key+":")+stage+":"+glowing
            if(key!=lastTarget){
                val visual=if(existing)ResourceLocation.tryParse(id)?.let {Visual.ofItem(itemById(it))}
                else Visual.ofModel(TemperAndTang.id("diegesis/materials/"+workMaterial.key+"/"+stage))
                visual?.let { v ->
                    val lit = if (glowing) v.asEmissive() else v
                    view.node("workpiece_display").ifPresent {
                        it.setVisual(lit.withAnchor(Vector3f(8f,8f,8f)))
                        it.rotateTo(if(finishing)0f else if(existing)90f else 0f,0f,0f,0f)
                    }
                }
                lastTarget=key
            }
            workpieceVisible = show && (existing || visibleHits>0) && (!ready || pending.isNotEmpty() || !impacted || linger)
            view.node("workpiece_display").ifPresent {
                it.setVisible(workpieceVisible)
                it.moveTo(if(shaping) .45f*draw.reveal else 0f,workpieceY,if(shaping) .46f*draw.reveal else 0f,0f)
                if (shaping) {
                    it.rotateTo(0f,-90f - 45f*draw.reveal,0f,0f)
                    val size = when(stage) {
                        "shaping_billet" -> .90f
                        "drawn_stock", "armor_plate" -> .95f
                        else -> 1f
                    }
                    it.scaleTo(size+.055f*draw.press-.02f*draw.reveal,0f)
                } else if(!finishing) it.scaleTo(1f,0f)
            }
            if(!finishing)view.node("pattern_board").ifPresent {it.setVisible(view.isFocused && (!show || (shaping && draw.setDown<.52f)) && !ready && !reforging)
                it.moveTo(0f,refiningBed - (if (show && shaping) 1.45f*Motion.ease(draw.setDown/.52f) else 0f),0f,0f)}
            if(!finishing) {
                val columns=stock.size.coerceIn(1,3);val rows=(stock.size+columns-1)/columns
                for(i in 0..8)view.node("grid_$i").ifPresent {
                    val index=metalIndices[i]
                    it.setVisible(!ready && !reforging && (!show || visibleHits==0 && index>=0))
                    if(show && index>=0) {
                        val x=8f+(index%columns-(columns-1)/2f)*(if (shaping) 1.7f else 1.25f)
                        val z=9f+(index/columns-(rows-1)/2f)*1.2f
                        val t = if(shaping) draw.travel else 1f
                        it.moveTo((x-(12f-4f*(i%3)))*t,(contactY+.1f-14.0f)*t + (if(shaping)draw.arc*.84f else 0f),(z-(12f-4f*(i/3)))*t,0f)
                        it.scaleTo(if (shaping) 1f-.37f*t else .45f,0f)
                        it.setTint(if (shaping) Motion.heatTint(heat*t,0f) else 0xFFFFFFFF.toInt())
                    } else {it.setTint(0xFFFFFFFF.toInt());it.moveTo(0f,contactY-13.4f,0f,0f);it.scaleTo(1f,0f)}
                }
            }
            if(!finishing)view.node("gear").ifPresent {it.setVisible(!show && !ready && reforging)}
        }
        view.node("result").ifPresent {it.setVisible(ready && !linger && pending.isEmpty() && (!busy || impacted))}
        if(finishing)view.node("weapon").ifPresent {it.setVisible(!ready && !show)}
        pulseTime+=dt
        glow=(glow-dt*5f).coerceAtLeast(0f)
        sinceSync+=dt
        val predicted=anchor-sinceSync*20f
        marker=if(!working || !beatArmed)anchor else RhythmTrack.advance(marker,predicted,dt)
        val x=RhythmTrack.position(marker)
        view.node("timing_marker").ifPresent {it.moveTo(x,0f,0f,0f);it.setVisible(working && !ready && beatArmed && RhythmTrack.visible(x))}
        for(id in listOf("timing_rail","timing_band"))view.node(id).ifPresent {it.setVisible(working && !ready)}
        view.node("timing_band").ifPresent {it.moveTo(RhythmTrack.TARGET,0f,0f,0f)}
        val proximity=(1f-abs(marker)/8f).coerceIn(0f,1f)
        val pulse=.5f+.5f*sin(pulseTime*9f)
        val light=(120+proximity*100+pulse*25).toInt().coerceIn(0,255)
        view.node("timing_band").ifPresent {it.setTint((0xFF000000L or (65L shl 16) or (light.toLong() shl 8) or 95L).toInt())}
        view.node("timing_marker").ifPresent {it.scaleTo(1f+proximity*.07f+glow*.06f,0f)}
        view.node("timing_marker").ifPresent {it.setTint(if(glow>0f)if(glowScore>=.75f)0xFFE8FFD5.toInt()else 0xFFFFAF79.toInt()else if(proximity>.65f)0xFFFFF3C2.toInt()else 0xFFFFCF62.toInt())}
        view.node("impact_flash").ifPresent {
            it.setVisible(!shaping && glow>0f && show)
            it.moveTo(sweep,contactY+.08f,0f,0f)
            it.scaleTo(1f+(1f-glow)*.65f,0f)
            it.setTint(((glow*180).toLong().coerceIn(0,255) shl 24 or 0xFFD68AL).toInt())
        }
        val count=state.getControl("phrase_size").toInt().coerceIn(1,3)
        val step=state.getControl("phrase_step").toInt().coerceIn(1,3)
        val gap=state.getControl("next_gap")
        for(i in 1..3)view.node("rhythm_note_$i").ifPresent {
            val upcoming=RhythmTrack.position(marker+gap*i)
            it.setVisible(working && !ready && beatArmed && i<=count-step && gap>0f && RhythmTrack.visible(upcoming))
            it.moveTo(upcoming,0f,0f,0f)
            it.setTint(0xFFFFC66B.toInt())
        }
        strike?.let {event->
            val before=elapsed;elapsed+=advance
            if(!impacted && before<Motion.IMPACT && elapsed>=Motion.IMPACT) {
                // Render exactly one contact frame before rebounding, even after a slow frame.
                view.node("strike").ifPresent {it.rotateTo(0f,0f,0f,0f)}

                impacted=true;glow=1f;glowScore=event.accuracy
                view.node("impact_flash").ifPresent {it.setVisible(!shaping);it.moveTo(sweep,contactY+.08f,0f,0f);it.scaleTo(1f,0f);it.setTint(0xB4FFD68A.toInt())}
                view.playSound(SoundEvent.createVariableRangeEvent(TemperAndTang.id("forge_impact")),"impact",.72f,event.pitch * Motion.ring(workMaterial))
                if(event.sparks) {
                    val random=view.level().random
                    repeat(if(shaping) (9+12*event.accuracy).roundToInt() else if(event.accuracy>=.99f)18 else if(event.accuracy>=.75f)12 else 5) {
                        val a=random.nextFloat()*PI.toFloat()*2
                        val speed=9f+random.nextFloat()*10f
                        view.spawnParticles(TemperAndTang.id("forge_spark"),Vector3f(8f+sweep,contactY+.15f,9f),Vector3f(cos(a)*speed,7f+random.nextFloat()*8f,sin(a)*speed),.18f,1,0xFFFFD38A.toInt())
                    }
                }
            }
            if(elapsed>=Motion.SWING)strike=null
        }
        val warmth = if (shaping) draw.bloom else glow
        view.node("workpiece_display").ifPresent { it.setTint(Motion.heatTint(heat*(if(shaping) 1f-.85f*draw.reveal else 1f), warmth)) }
        view.node("workpiece_heat").ifPresent {
            val reflectHeat = show && (!ready || linger) && (hot || warmth > 0f) && (workpieceVisible || !finishing)
            it.setVisible(reflectHeat)
            if (reflectHeat) {
                it.moveTo(sweep*.32f, (if (refining) refiningBed else surface(view)-.15f)+.027f, 0f, 0f)
                it.scaleTo(if (refining) 1.08f else if(shaping) .64f + .41f*warmth else .93f, 0f)
                val alpha = ((if (shaping) 28f else 42f) * heat + 99f * warmth).roundToInt()
                it.setTint((alpha shl 24) or 0xFF9A52)
            }
        }
        if(finishing) {
            view.node("result").ifPresent {it.rotateTo(0f,-90f,0f,0f)}
            view.node("weapon").ifPresent {it.rotateTo(0f,-90f,0f,0f)}
        }
        if(finishing)polish.frame(view,dt,working,ready,landing,WeaponFinishes.ingredient(state.getItem(FinishingStation.MATERIAL))?.key,pending.isEmpty())
    }
}

class QuenchPresentation {
    private val water=WaterResponse()
    private val camera = WorkshopCamera()
    private var displayedWooden: Boolean? = null

    fun resetTongs() {
        displayedWooden = null
    }

    private fun updateTongs(view: StationView) {
        val player = Minecraft.getInstance().player
        val held = player?.let {
            if (HotMetalHandling.isTongs(it.mainHandItem)) it.mainHandItem else it.offhandItem
        }
        val wooden = held?.item == TemperContent.item("wooden_tongs")
        if (displayedWooden == wooden) return
        displayedWooden = wooden
        val prefix = if (wooden) "wooden_tong_" else "tong_"
        for (side in listOf("left", "right")) {
            val visual = Visual.ofModel(TemperAndTang.id("diegesis/" + prefix + side)).withAnchor(Vector3f())
            view.node("tong_" + side).ifPresent { it.setVisual(visual) }
        }
    }

    private var elapsed=-1f
    private var duration=2f
    private var hiss=false
    val busy get()=elapsed>=0f && elapsed<duration
    fun effect(effect:ResourceLocation,data:CompoundTag) {
        if(effect!=TemperAndTang.id("quench_started"))return
        elapsed=0f;duration=(data.intOrZero("ticks")/20f).coerceAtLeast(.5f);hiss=false
    }
    fun frame(view:StationView,dt:Float) {
        val status=view.state().data().stringOrEmpty("status")
        if(busy && status !in listOf("quenching","ready"))elapsed=-1f
        if(elapsed>=0f)elapsed=(elapsed+dt).coerceAtMost(duration)
        val u=if(busy)(elapsed/duration).coerceIn(0f,1f) else 0f
        val down=water.frame(view,dt,busy,u)
        camera.follow(view, dt, down, 1.6f, -.42f)
        val grip=Motion.tongGrip(u)
        val piece=Motion.quenchPiece(u)
        view.node("quench").ifPresent {
            it.setVisible(view.isFocused)
            it.moveTo(grip.point.x-2.15f,grip.point.y-16.5f-down,grip.point.z-2.6f,0f)
            it.rotateTo(grip.angle,0f,0f,0f)
        }
        if (view.isFocused) updateTongs(view)
        val closure=when {u<.08f->0f;u<.18f->Motion.ease((u-.08f)/.10f);u<.95f->1f;else->1f-Motion.ease((u-.95f)/.05f)}
        val open=6f*(1f-closure)
        view.node("tong_left").ifPresent {it.rotateTo(0f,-open,0f,0f)}
        view.node("tong_right").ifPresent {it.rotateTo(0f,open,0f,0f)}
        view.node("quench_hand").ifPresent {it.setVisible(false)}
        val ready=!view.state().getOutput("result").isEmpty
        val cool=Motion.ease((u-.5f)/.245f)
        view.node("stock").ifPresent {
            it.setVisible(!ready || busy)
            it.moveTo(piece.x-12.5f,piece.y-16.15f-down,piece.z-8f,0f)
            val heat=if(busy) (1f-cool)*Motion.ease(u/.20f) else 0f
            it.setTint(0xFFFF0000.toInt() or ((255-80*heat).toInt() shl 8) or (255-160*heat).toInt())
        }
        view.node("result").ifPresent {it.setVisible(ready && !busy)}
        view.node("steam").ifPresent {it.setEmitting(busy && u>.52f && u<.763f)}
        if(busy && !hiss && u>=.52f) {
            hiss=true;view.playSound(SoundEvents.FIRE_EXTINGUISH,"water_surface",.65f,1.25f)
            view.spawnParticles(DiegesisParticles.SPLASH,Vector3f(8f,14.45f-down,8f),Vector3f(0f,6f,0f),1f,7,0xAA88BBE8.toInt())
            view.spawnParticles(DiegesisParticles.STEAM,Vector3f(8f,14.5f-down,8f),Vector3f(0f,6f,0f),.66f,10,0)
        }
    }
}

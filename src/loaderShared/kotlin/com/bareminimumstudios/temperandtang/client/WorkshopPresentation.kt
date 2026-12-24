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
import com.bareminimumstudios.temperandtang.smithing.MiningEdge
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
    private val gripTongs = WorkshopTongs("grip_")
    private var bite = 0f
    private val camera = WorkshopCamera()
    private var reveal = 0f
    private var gripLoad = 0f
    private var aimOffset = 0f
    private var recovery = 1f
    private var strength = 0f
    private var swingStart = 0f
    private data class Strike(val pitch:Float,val sparks:Boolean,val accuracy:Float,val side:Int)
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
    private fun surface(view:StationView):Float=if (finishing || view.level().getBlockState(view.pos()).`is`(TemperContent.block("shaping_anvil")))13.4f else 16.4f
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
        if(pending.size<40)pending.addLast(Strike(data.floatOrZero("pitch"),data.booleanOrFalse("sparks"),data.floatOrZero("accuracy"),data.intOrZero("aim")))
    }
    fun frame(view:StationView,dt:Float) {
        acknowledgeTiming(view)
        val state=view.state();val ready=!state.getOutput("result").isEmpty
        val input=if(finishing)state.getItem(FinishingStation.WEAPON) else state.getItem(ThermalStations.GEAR)
        val working = if (finishing) state.getControl("window") > 0f else state.data().stringOrEmpty("status") == "work"
        if(working && !wasWorking){
            initialized=false
            bite=0f
            gripTongs.reset()
            sync(view)
        }
        if(!working){marker=0f;initialized=false;beatArmed=false}
        wasWorking=working
        val shaping = !finishing && !state.data().booleanOrFalse("reforging") && !state.data().booleanOrFalse("precision_refining")
        if(strike==null && pending.isNotEmpty()){
            strike=pending.removeFirst();elapsed=0f;impacted=false
            swingStart = gripLoad
            strength = strike?.accuracy ?: 0f
            if(shaping) draw.start()
        }
        val advance = dt.coerceIn(0f, .067f) * (if (pending.isNotEmpty()) 1.4f else if (finishing) 1.14f else 1f)
        val landing = strike!=null && !impacted && elapsed<Motion.IMPACT && elapsed+advance>=Motion.IMPACT
        // No camera motion while a strike still needs timing.
        if (landing && ready && pending.isEmpty()) reveal = if (finishing) 2.1f else 1.21f
        if (!ready || working && !finishing) reveal = 0f
        reveal = (reveal - dt).coerceAtLeast(0f)
        val focus = Motion.ease(reveal / .52f)
        camera.follow(view, dt, focus, if (finishing) 3.2f else 2.8f, -1.25f)
        // Anticipate a beat with the wrist. Only confirmed hits can make contact.
        recovery = if (landing) 0f else (recovery + dt).coerceAtMost(1f)
        val raised = if (working && !busy && beatArmed) Motion.ease((8f - marker) / 7f) else 0f
        gripLoad += (raised - gripLoad) * (1f - exp(-dt * 16f))
        val load = if (landing) 0f else if (busy) swingStart * (1f - Motion.ease(elapsed / Motion.IMPACT)) else gripLoad
        val kick = (1f - Motion.ease(recovery / .31f)) * sin(recovery * 22f) * (.3f + .7f * strength)
        if (shaping) {
            draw.frame(dt, working, ready, busy, elapsed)
            if (landing) draw.contact(ready && pending.isEmpty())
        }
        val linger = shaping && ready && draw.hold
        val sideTarget = (strike?.side ?: state.data().intOrZero("hammer_aim")) * .68f
        aimOffset += (sideTarget - aimOffset) * if (landing) 1f else (1f - exp(-dt * 17f))
        val sweep = if (shaping) draw.sideOffset + aimOffset else aimOffset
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
        val approach = if (shaping) 1f - draw.travel else 0f
        val lift = if (landing) 0f else approach*1.3f + withdraw*.5f + .46f*load + .31f*kick
        pose.ifPresent {it.moveTo(grip.x-8f+sweep-side*(withdraw*.7f + .44f*load),grip.y+lift,grip.z+5.2f*withdraw - .45f*load,0f);it.rotateTo(0f,90f*side,0f,0f)}
        view.node("strike").ifPresent {
            it.setVisible(show && withdraw < .999f)
            it.scaleTo(1f - withdraw*.78f,0f)
            if(pose.isPresent)it.moveTo(0f,0f,0f,0f)else it.moveTo(grip.x-8f,grip.y,grip.z,0f)
            val angle = if (shaping) draw.angle(elapsed, strike!=null) else if(strike!=null) draw.angle(elapsed,true) else -42f
            it.rotateTo(angle - 9f*load - 6f*kick,0f,0f,0f);it.setTint(0xFFFFFFFF.toInt())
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
            if (shaping && show) {
                val length = when (stage) {
                    "shaping_billet" -> 1.27f
                    "drawn_stock" -> 2.08f
                    "blade_blank", "spear_blank" -> 2.55f
                    "armor_plate" -> 1.76f
                    else -> 1.96f
                }
                // Follow the newly drawn end, keeping the jaws clear of the hammer face.
                bite += (length - bite) * (1f - exp(-dt * 20f))
                val enter = Motion.ease((draw.travel-.22f)/.78f)
                val leave = if (ready && draw.lastStrike) Motion.ease((draw.sinceImpact-.035f)/.32f) else 0f
                val reach = enter * (1f-leave)
                val release = 1f - reach
                view.node("stock_grip").ifPresent { tool ->
                    val held = gripTongs.held()
                    tool.setVisible(held != null && reach > .002f)
                    if (held != null && reach > .002f) {
                        gripTongs.show(view, held, 7f*release + 1.45f*kick)
                        val handle = 2.24f + bite + 2.3f*release
                        tool.moveTo(8f + side*handle, workpieceY + .24f + .11f*draw.press + 1.8f*release, 9f - 1.9f*release, 0f)
                        tool.rotateTo(0f, side*(-90f + 20f*release), 0f, 0f)
                        tool.scaleTo(Motion.ease(reach*2f), 0f)
                    }
                }
            } else if (!finishing) view.node("stock_grip").ifPresent { it.setVisible(false) }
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
                val hop = if (shaping) draw.press else 0f
                it.moveTo(if(shaping) .45f*draw.reveal else 0f,workpieceY + hop*.10f,if(shaping) .46f*draw.reveal else 0f,0f)
                if (shaping) {
                    it.rotateTo(hop * sweep * 2.2f,-90f - 45f*draw.reveal + hop * sweep * 3.2f,0f,0f)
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
        view.node("impact_flash").ifPresent { it.setVisible(false) }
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
                view.playSound(SoundEvent.createVariableRangeEvent(TemperAndTang.id("forge_impact")),"impact",.72f,event.pitch * Motion.ring(workMaterial))
                if(event.sparks) {
                    val random=view.level().random
                    repeat(if(shaping) (9+12*event.accuracy).roundToInt() else if(event.accuracy>=.99f)18 else if(event.accuracy>=.75f)12 else 5) {
                        val a=random.nextFloat()*PI.toFloat()*2
                        val speed=6f+random.nextFloat()*(8f+9f*event.accuracy)
                        view.spawnParticles(TemperAndTang.id("forge_spark"),Vector3f(8f+sweep,contactY+.15f,9f),Vector3f(cos(a)*speed + 2.4f*sweep,4f+random.nextFloat()*11f,sin(a)*speed),.18f,1,
                            if (it % 3 == 0) 0xFFFF8A31.toInt() else 0xFFFFE7A4.toInt())
                    }
                }
            }
            if(elapsed>=Motion.SWING)strike=null
        }
        val warmth = (if (shaping) draw.bloom else glow) * (.52f + .48f * strength)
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
        if(finishing)polish.frame(view,dt,working,ready,landing,WeaponFinishes.ingredient(state.getItem(FinishingStation.MATERIAL))?.key ?:
            if (state.getItem(FinishingStation.MATERIAL).item == Items.FLINT || MiningEdge.accepts(state.getItem(FinishingStation.MATERIAL))) "keen" else "repair",pending.isEmpty())
    }
}

private class WorkshopTongs(private val prefix: String) {
    private var displayedWooden: Boolean? = null
    fun reset() { displayedWooden = null }

    fun held(): ItemStack? {
        val player = Minecraft.getInstance().player ?: return null
        if (HotMetalHandling.isTongs(player.mainHandItem)) return player.mainHandItem
        return player.offhandItem.takeIf { HotMetalHandling.isTongs(it) }
    }

    fun show(view: StationView, held: ItemStack?, gap: Float) {
        val wooden = held?.item == TemperContent.item("wooden_tongs")
        val left = view.node(prefix + "tong_left")
        val right = view.node(prefix + "tong_right")
        if (displayedWooden != wooden) {
            val material = if (wooden) "wooden_tong_" else "tong_"
            fun arm(side: String) = Visual.ofModel(TemperAndTang.id("diegesis/" + material + side)).withAnchor(Vector3f())
            left.ifPresent { it.setVisual(arm("left")) }
            right.ifPresent { it.setVisual(arm("right")) }
            displayedWooden = wooden
        }
        left.ifPresent { it.rotateTo(0f, -gap, 0f, 0f) }
        right.ifPresent { it.rotateTo(0f, gap, 0f, 0f) }
    }
}

class QuenchPresentation {
    val dragging get() = grab.occupied || pour.active
    val prompt get() = if (!grab.held) 0 else if (grab.overWater) 2 else 1
    private val grab = QuenchGrip()
    private var showingPiece = false
    private var startPhase = 0f
    private val pour = TroughPour()
    fun close(view: StationView) {
        grab.close()
        pour.reset()
        for (id in listOf("stock","result","quench","quench_blank","water","pouring_vessel"))
            view.node(id).ifPresent { it.setVisible(false) }
        showingPiece = false
        elapsed = -1f
    }
    private val water=WaterResponse()
    private val camera = WorkshopCamera()
    private val tongs = WorkshopTongs("")
    fun open(view: StationView) {
        tongs.reset()
        water.reset()
        pour.open(view)
    }

    private var elapsed=-1f
    private var duration=2f
    private var hiss=false
    val busy get()=elapsed>=0f && elapsed<duration
    fun effect(effect:ResourceLocation,data:CompoundTag) {
        if (effect == TemperAndTang.id("trough_pour")) {
            pour.start(data.intOrZero("from"), data.intOrZero("to"))
            return
        }
        if(effect!=TemperAndTang.id("quench_started"))return
        pour.reset()
        startPhase = grab.started()
        elapsed=0f;duration=(data.intOrZero("ticks")/20f).coerceAtLeast(.5f);hiss=false
    }
    fun frame(view:StationView,dt:Float) {
        val status=view.state().data().stringOrEmpty("status")
        if (busy && status != "quenching" && status != "ready" && elapsed > .15f) elapsed = -1f
        if(elapsed>=0f)elapsed=(elapsed+dt).coerceAtMost(duration+.36f)
        if (!view.isFocused) {
            if (QuenchGrip.current === grab) grab.close()
            return
        }
        if (pour.active) {
            water.reset()
            pour.frame(view, dt)
        }
        val heldPhase = grab.frame(view,dt,pour.active)
        if (grab.occupied && !busy) elapsed = -1f
        val u = if (busy) startPhase + (1f-startPhase)*(elapsed/duration).coerceIn(0f,1f) else heldPhase
        view.node("water").ifPresent {
            it.setVisible(!dragging && !busy && status != "quenching" && view.state().data().intOrZero("water_charges") < 2)
        }
        val down = if (pour.active) 0f else water.frame(view,dt,busy,u)
        val reach = Motion.ease(u / .33f) * (1f - Motion.ease((u-.79f)/.21f))
        camera.follow(view, dt, if (busy) reach else 0f, 1.4f, -1f - down * .16f)
        val rest = if (elapsed < 0f) 0f else (elapsed-duration).coerceAtLeast(0f)
        val grip = Motion.tongGrip(if (busy || grab.occupied) minOf(u,.95f) else if (elapsed >= duration) .95f+.05f*Motion.ease(rest/.36f) else 0f)
        val piece=Motion.quenchPiece(u)
        // Keep the handle in the mouth of the trough as the long end goes under.
        val immersed = Motion.ease((u-.42f)/.16f) * (1f-Motion.ease((u-.74f)/.12f))
        val x = piece.x + 1.05f*immersed
        val y = piece.y - down + .72f*immersed
        val z = piece.z + grab.depth + 1.38f*immersed
        // Swing around the jaw contact, independently of the downward pitch.
        val engage = Motion.ease((u-.04f)/.125f) * (1f-Motion.ease((u-.93f)/.07f))
        val turn = engage * (48f + 18f * Motion.ease((u-.30f)/.19f) * (1f-Motion.ease((u-.745f)/.198f)))
        view.node("quench_sweep").ifPresent {
            it.moveTo(x - 1.72f*engage,y+.13f*engage,z-1.68f*engage,0f)
            it.scaleTo(.66f - .045f*engage,0f)
            it.rotateTo(0f,turn,0f,0f)
        }
        view.node("quench").ifPresent {
            it.setVisible(view.isFocused)
            it.moveTo(grip.point.x-2.15f-piece.x,grip.point.y-16.5f-piece.y,grip.point.z-2.6f-piece.z,0f)
            it.rotateTo(grip.angle,0f,0f,0f)
        }
        val closure = Motion.ease((u-.165f)/.06f) * (1f-Motion.ease((u-.95f)/.05f))
        val open=11f - 10.5f*closure
        if (view.isFocused) tongs.show(view, tongs.held(), open)
        val ready=!view.state().getOutput("result").isEmpty
        val cool=Motion.ease((u-.5f)/.245f)
        val carrying = busy || grab.occupied
        view.node("quench_blank").ifPresent { node ->
            if (carrying && !showingPiece) {
                val gear = WorkpieceAppearance.shown(view.state().getItem(ThermalStations.STOCK))
                node.setVisual(Visual.ofItem(gear.item).withAnchor(Vector3f(8f,8f,8f)))
            }
            showingPiece = carrying
            node.setVisible(carrying)
            if (carrying) {
                node.moveTo(x,y,z,0f)
                node.rotateTo(-90f,180f,0f,0f)
                node.setTint(Motion.heatTint((1f-cool)*Motion.ease(u/.24f),0f))
            }
        }
        view.node("stock").ifPresent { it.setVisible(!ready && !carrying) }
        view.node("result").ifPresent {it.setVisible(ready && !busy)}
        view.node("steam").ifPresent {
            it.setEmitting(busy && u>.52f && u<.83f)
            it.setEmitRate(5f + 22f * (1f - Motion.ease((u-.55f)/.25f)))
        }
        if(busy && !hiss && u>=.52f) {
            hiss=true;view.playSound(SoundEvents.FIRE_EXTINGUISH,"water_surface",.65f,1.25f)
            view.spawnParticles(DiegesisParticles.SPLASH,Vector3f(8f,14.45f-down,8f),Vector3f(0f,6f,0f),1f,7,0xAA88BBE8.toInt())
            view.spawnParticles(DiegesisParticles.STEAM,Vector3f(8f,14.5f-down,8f),Vector3f(0f,6f,0f),.66f,10,0)
        }
    }
}

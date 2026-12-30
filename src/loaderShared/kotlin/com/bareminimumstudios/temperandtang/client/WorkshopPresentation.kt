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
import net.minecraft.world.entity.player.Player
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import org.joml.Vector3f

/** One accepted server event drives the contact pose, particles and local sound together. */
class HammerPresentation(private val finishing:Boolean) {
    private val polish = FinalPass()
    private var shownSupply: ItemStack = ItemStack.EMPTY
    private fun supply(view: StationView, stack: ItemStack) {
        view.node("supply_display").ifPresent { node ->
            node.setVisible(!stack.isEmpty)
            if (shownSupply.item == stack.item) return@ifPresent
            shownSupply = stack.copy()
            if (stack.isEmpty) return@ifPresent
            val paste = stack.item == TemperContent.item("tempering_compound")
            val visual = if (paste) Visual.ofModel(TemperAndTang.id("diegesis/temper_dish"))
                .withAnchor(Vector3f(8f,0f,8f))
            else Visual.ofItem(stack.item).withAnchor(Vector3f(8f,8f,8f))
            node.setVisual(visual)
            node.moveTo(13f, if (paste) 13.43f else 13.50f, 10.5f, 0f)
            node.rotateTo(if (paste) 0f else 90f, 0f, 0f, 0f)
            node.scaleTo(if (paste) .16f else .15f, 0f)
        }
    }
    private val gripTongs = WorkshopTongs("grip_")
    private var bite = 0f
    private val camera = WorkshopCamera()
    private var reveal = 0f
    private var gripLoad = 0f
    private var resting = 1f
    private var aimOffset = 0f
    private var recovery = 1f
    private var strength = 0f
    private var swingStart = 0f
    private val beat = AnvilBeat()
    private data class Strike(val pitch:Float,val sparks:Boolean,val accuracy:Float,val side:Int,val report:CompoundTag)
    private val pending=ArrayDeque<Strike>()
    private var strike:Strike?=null
    private var elapsed=0f
    private var wrist = -42f
    private var swingPitch = -42f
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
        val until=rawUntil-RhythmLatency.ticks(ping,TemperAndTang.config.latencyCompensationTicks.get(),view.level().tickRateManager().tickrate())
        if(state.getControl("target")>0f || state.getControl("phase")>0f)beatArmed=true
        val id=state.data().longOrZero("rhythm_target")
        if(!initialized){marker=until;initialized=true}
        else if(id!=0L && noteId!=0L && id!=noteId)marker+=(id-noteId).toFloat()
        noteId=id
        anchor=until;sinceSync=0f
        if (view.isFocused) {
            val face=state.data().intOrZero("hammer_face")
            WorkshopSignals.forView(view).rhythm(until,face==0 || face==WorkshopHands.currentFace(view),
                state.getControl("perfect_window").coerceAtLeast(1f))
        }
    }

    private val gesture = WorkshopGesture()

    fun effect(view:StationView,effect:ResourceLocation,data:CompoundTag) {
        gesture.receive(view, effect, data)
        if(effect!=TemperAndTang.id("hammer_strike"))return
        if(pending.size<40)pending.addLast(Strike(data.floatOrZero("pitch"),data.booleanOrFalse("sparks"),data.floatOrZero("accuracy"),data.intOrZero("aim"),data.copy()))
    }
    // An observer can lose the session without receiving the operator's onClose.
    // Discard unfinished swings so they cannot land during somebody else's turn.
    fun idle() {
        pending.clear()
        strike = null
        wasWorking = false
        beatArmed = false
        gripLoad = 0f
        resting = 1f
        reveal = 0f
        glow = 0f
        draw.frame(0f, false, false, false, 0f)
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
            strike=pending.removeFirst()
            swingPitch = if (WorkshopHands.contact(view)) wrist.coerceAtMost(-12f) else -42f
            elapsed = 0f
            impacted=false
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
        val localLift = WorkshopHands.height(view, working && !ready)
        val holding = WorkshopHands.on(view,WorkshopHands.Tool.HAMMER)
        gesture.share(view, if (holding) 1 else 0, (localLift * 100).roundToInt(), WorkshopHands.currentFace(view))
        val watching = gesture.current(view) == 1
        val manualLift = if (watching) gesture.x.coerceIn(0, 100) * .01f else localLift
        val gripped = holding || watching
        view.node("hammer_hand").ifPresent { it.setVisible(gripped || working || busy) }
        val raised = if (gripped) manualLift else if (working && !busy && beatArmed) Motion.ease((8f - marker) / 7f) else 0f
        gripLoad += (raised - gripLoad) * (1f - exp(-dt * 16f))
        val load = if (landing) 0f else if (busy) swingStart * (1f - Motion.ease(elapsed / Motion.IMPACT)) else gripLoad
        val kick = (1f - Motion.ease(recovery / .31f)) * sin(recovery * 22f) * (.3f + .7f * strength)
        if (shaping) {
            draw.frame(dt, working, ready, busy, elapsed)
            if (landing) draw.contact(ready && pending.isEmpty())
        }
        val linger = shaping && ready && draw.hold
        // Screen-left points toward positive local X in both anvil cameras.
        val aim = if (watching) gesture.y.coerceIn(-1, 1) else WorkshopHands.currentFace(view)
        val sideTarget = (strike?.side ?: aim) * -1.05f
        aimOffset += (sideTarget - aimOffset) * if (landing) 1f else (1f - exp(-dt * 17f))
        val sweep = if (shaping) draw.sideOffset + aimOffset else aimOffset
        val show=working || busy || linger
        if(!finishing) {
            view.node("blueprint").ifPresent { it.setVisible(!show && !ready && !state.data().booleanOrFalse("reforging")) }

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
        val side=if(view.operator()?.mainArm==HumanoidArm.LEFT)-1 else 1
        val pose=view.node("strike_pose")
        val grip=if(pose.isPresent)Motion.sideHammerGrip(contactY,side)else Motion.hammerGrip(contactY)
        // Carry one tool through contact, rebound and set-down. Keep its hit area on the tool.
        val hammer = state.getItem(if (finishing) FinishingStation.HAMMER else ThermalStations.HAMMER)
        val slot = view.node("hammer")
        val returning = ready && impacted && pending.isEmpty() && recovery > .035f
        val parked = !show || returning
        if (landing || busy && !impacted) resting = 0f
        else resting = (resting + dt * (if (parked) 2.35f else -4.8f)).coerceIn(0f, 1f)
        val rest = Motion.ease(resting)
        val arc = 4f * rest * (1f-rest)
        // Park alongside the pattern so the empty silhouette and the real tool share a hit area.
        val homeX = if (finishing) 2.65f else 1.85f
        val homeZ = 8f
        val approach = if (shaping) 1f - draw.travel else 0f
        val lift = if (landing) 0f else approach*1.3f + .46f*load + .31f*kick
        val heldX = grip.x+sweep-side*.44f*load
        val heldY = grip.y+lift
        val heldZ = grip.z-.45f*load
        val homeYaw = if (finishing) 13f else 0f
        val homeY = surface(view) + .675f
        val rotation = homeYaw * (PI.toFloat()/180f)
        val homeGripX = homeX - sin(rotation)*1.8f
        val homeGripZ = homeZ - cos(rotation)*1.8f
        pose.ifPresent {
            it.moveTo(heldX + (homeGripX-heldX)*rest - 8f, heldY + (homeY-heldY)*rest + 1.95f*arc,
                heldZ + (homeGripZ-heldZ)*rest,0f)
            it.rotateTo(0f,90f*side*(1f-rest)+homeYaw*rest,0f,0f)
        }
        view.node("strike").ifPresent {
            val hint = hammer.isEmpty && !show && !ready && view.isFocused
            // A pickup can be predicted locally before the station gets its next server update.
            val lifting = ready && view.isFocused && Minecraft.getInstance().player?.containerMenu?.carried?.let {
                FinishingStation.isHammer(it)
            } == true
            it.setVisible(!lifting && (hint || !hammer.isEmpty || busy && !impacted))
            it.setOutlined(hint && !finishing && !lifting)
            val restPitch = when {
                gripped -> -8f - 34f * gripLoad
                shaping -> draw.angle(elapsed, false)
                else -> -42f
            }
            wrist = if (strike != null) draw.angle(elapsed, true, swingPitch, restPitch)
                else wrist + (restPitch - wrist) * (1f - exp(-dt * 23f))
            val angle = if (landing) 0f else wrist
            it.rotateTo((angle - 9f*load - 6f*kick)*(1f-rest),0f,90f*rest,0f)
            it.setTint(when {
                !hint -> 0xFFFFFFFF.toInt()
                // An empty rest is a placement hint, never a second solid hammer.
                else -> 0x48FFFFFF
            })
        }
        view.node("smith_hand").ifPresent {it.setVisible(false)}
        slot.ifPresent {
            it.setVisible(!show || rest>.95f)
            if (finishing) it.moveTo(homeX-1.8f, .55f, homeZ-10.7f,0f)
        }
        view.node("impact").ifPresent {it.moveTo(0f,contactY,0f,0f)}
        run {
            val reforging=state.data().booleanOrFalse("reforging")
            val progress=if(shaping && ready && show) draw.heldCount else state.getControl("progress").toInt()
            val visibleHits=(progress-pending.size-if(strike!=null && !impacted && !(shaping && landing))1 else 0).coerceAtLeast(0)
            val existing=finishing || reforging
            val id=if(existing && !input.isEmpty)BuiltInRegistries.ITEM.getKey(input.item).toString() else if(finishing)cachedItem else if(shaping && ready && draw.heldTarget.isNotEmpty())draw.heldTarget else state.data().stringOrEmpty("target")
            if(id.isNotEmpty())cachedItem=id
            val targetItem=ResourceLocation.tryParse(id)?.let {itemById(it)}?:Items.AIR
            val required=if(shaping && ready)draw.heldCount else state.getControl("required").toInt().coerceAtLeast(1)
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
                    val held = gripTongs.held(view)
                    tool.setVisible(held != null && reach > .002f)
                    if (held != null && reach > .002f) {
                        gripTongs.show(view, held, 7f*release + 1.45f*kick)
                        // Rotate about the bite point so lifting the reins never pries the jaws off the billet.
                        val pitch = 26f + 7f*release + 1.8f*kick
                        val yaw = side*(-98f + 16f*release)
                        val scale = Motion.ease(reach*2f)
                        val radius = 2.24f * scale
                        val radians = PI.toFloat()/180f
                        val reachZ = cos(pitch*radians)*radius
                        val jawY = workpieceY + .24f + .11f*draw.press + 1.8f*release
                        tool.moveTo(8f + side*(bite + 2.3f*release) - sin(yaw*radians)*reachZ,
                            jawY + sin(pitch*radians)*radius, 9f - 1.9f*release - cos(yaw*radians)*reachZ, 0f)
                        tool.rotateTo(0f, yaw, 0f, 0f)
                        view.node("stock_pitch").ifPresent { it.rotateTo(pitch,0f,0f,0f) }
                        tool.scaleTo(scale, 0f)
                    }
                }
            } else if (!finishing) view.node("stock_grip").ifPresent { it.setVisible(false) }
            if (existing && !input.isEmpty && strike != null && !impacted) {
                workMaterial = CraftMaterials.recorded(input).takeUnless { it == ForgeMaterial.NEUTRAL }
                    ?: CraftMaterials.identify(input)
            }
            if(!existing) {
                val core = ForgeMaterial.parse(state.data().stringOrEmpty("pattern_metal"))
                if(core != ForgeMaterial.NEUTRAL) workMaterial=core
                else if(stock.isNotEmpty())workMaterial=CraftMaterials.choose(ItemStack(targetItem),stock)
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
        val rate=view.level().tickRateManager()
        val clockStep=if (rate.isFrozen) 0f else dt*rate.tickrate()/20f
        val predicted=anchor-sinceSync*20f
        sinceSync+=clockStep
        marker=if(!working || !beatArmed)anchor else
            RhythmTrack.advance(marker,predicted,clockStep).coerceIn(predicted-.35f,predicted+.35f)
        strike?.let {event->
            val before=elapsed;elapsed+=advance
            if(!impacted && before<Motion.IMPACT && elapsed>=Motion.IMPACT) {
                // Render exactly one contact frame before rebounding, even after a slow frame.
                view.node("strike").ifPresent {it.rotateTo(0f,0f,0f,0f)}

                impacted=true;glow=1f;glowScore=event.accuracy
                if (view.isFocused) WorkshopSignals.forView(view).impact(event.report,event.accuracy,rate.tickrate())
                view.playSound(SoundEvent.createVariableRangeEvent(TemperAndTang.id("forge_impact")),"impact",.72f,event.pitch * Motion.ring(workMaterial))
                if(event.sparks) {
                    val random=view.level().random
                    repeat(when { event.accuracy>=.99f -> 10; event.accuracy>=.75f -> 6; else -> 2 }) {
                        val a=random.nextFloat()*PI.toFloat()*2
                        val speed=6f+random.nextFloat()*(8f+9f*event.accuracy)
                        view.spawnParticles(TemperAndTang.id("forge_spark"),Vector3f(8f+sweep,contactY+.15f,9f),Vector3f(cos(a)*speed + 2.4f*sweep,4f+random.nextFloat()*11f,sin(a)*speed),.18f,1,
                            if (it % 3 == 0) 0xFFFF8A31.toInt() else 0xFFFFE7A4.toInt())
                    }
                }
            }
            if(elapsed>=Motion.SWING)strike=null
        }
        beat.frame(view,working && !ready && beatArmed,marker,glow,glowScore)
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
        if (finishing) supply(view, state.getItem(FinishingStation.MATERIAL))
        if(finishing)polish.frame(view,dt,working,ready,landing,WeaponFinishes.ingredient(state.getItem(FinishingStation.MATERIAL))?.key ?:
            if (state.getItem(FinishingStation.MATERIAL).item == Items.FLINT || MiningEdge.accepts(state.getItem(FinishingStation.MATERIAL))) "keen" else "repair",pending.isEmpty())
    }
}

private class WorkshopTongs(private val prefix: String) {
    private var displayedWooden: Boolean? = null
    fun reset() { displayedWooden = null }

    fun held(view: StationView): ItemStack? {
        val player = view.operator() ?: return null
        return player.offhandItem.takeIf { HotMetalHandling.isTongs(it) }
    }

    fun show(view: StationView, held: ItemStack, gap: Float) {
        val wooden = held.item == TemperContent.item("wooden_tongs")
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
    private var preview = 0f
    private var showingPiece = false
    private var startPhase = 0f
    private val pour = TroughPour()
    fun close(view: StationView) {
        grab.close()
        preview = 0f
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
    private val gesture = WorkshopGesture()

    fun effect(view:StationView,effect:ResourceLocation,data:CompoundTag) {
        gesture.receive(view, effect, data)
        if (effect == TemperAndTang.id("trough_pour")) {
            pour.start(data.intOrZero("from"), data.intOrZero("to"))
            return
        }
        if(effect!=TemperAndTang.id("quench_started"))return
        pour.reset()
        startPhase = if (view.isFocused) grab.started() else preview
        elapsed=0f;duration=(data.intOrZero("ticks")/20f).coerceAtLeast(.5f);hiss=false
    }
    fun frame(view:StationView,dt:Float) {
        val status=view.state().data().stringOrEmpty("status")
        // Reopening an active trough restores the paid dip without replaying the splash.
        if (elapsed < 0f && status == "quenching" && view.isInUse) {
            val progress = view.state().getControl("progress") * .01f
            if (progress > 0f) {
                startPhase = .42f
                duration = (view.state().data().intOrZero("quench_ticks") / 20f).coerceAtLeast(.5f)
                elapsed = progress * duration
                hiss = startPhase + (1f - startPhase) * progress >= .52f
            }
        }
        if (busy && status != "quenching" && status != "ready" && elapsed > .15f) elapsed = -1f
        if (elapsed >= 0f) {
            if (status == "quenching") {
                val progress = view.state().getControl("progress") * .01f * duration
                // Interpolate up to one tick ahead without putting the workpiece back early.
                elapsed = (elapsed + dt).coerceIn(progress, progress + .05f).coerceAtMost(duration - .001f)
            } else elapsed = (elapsed + dt).coerceAtMost(duration + .36f)
        }
        if (!view.isFocused && QuenchGrip.current === grab) grab.close()
        if (pour.active) {
            water.reset()
            pour.frame(view, dt)
        }
        val heldPhase = if (view.isFocused) grab.frame(view,dt,pour.active) else 0f
        gesture.share(view, if (grab.occupied) 1 else 0, (heldPhase * 100).roundToInt(), (grab.depth * 100).roundToInt())
        val watching = !busy && gesture.current(view) == 1
        val target = if (watching) gesture.x.coerceIn(0, 42) * .01f else 0f
        preview += (target - preview) * (1f - exp(-dt * 22f))
        val occupied = grab.occupied || !busy && preview > .005f
        if (occupied && !busy) elapsed = -1f
        val u = if (busy) startPhase + (1f-startPhase)*(elapsed/duration).coerceIn(0f,1f) else if (view.isFocused) heldPhase else preview
        view.node("water").ifPresent {
            it.setVisible(view.isFocused && !dragging && !busy && status != "quenching" && view.state().data().intOrZero("water_charges") < 2)
        }
        val down = if (pour.active) 0f else water.frame(view,dt,busy,u)
        val reach = Motion.ease(u / .33f) * (1f - Motion.ease((u-.79f)/.21f))
        camera.follow(view, dt, if (busy) reach else 0f, 1.4f, -1f - down * .16f)
        val rest = if (elapsed < 0f) 0f else (elapsed-duration).coerceAtLeast(0f)
        val grip = Motion.tongGrip(if (busy || occupied) minOf(u,.95f) else if (elapsed >= duration) .95f+.05f*Motion.ease(rest/.36f) else 0f)
        val piece=Motion.quenchPiece(u)
        // Keep the handle in the mouth of the trough as the long end goes under.
        val immersed = Motion.ease((u-.42f)/.16f) * (1f-Motion.ease((u-.74f)/.12f))
        val x = piece.x + 1.05f*immersed
        val y = piece.y - down + .72f*immersed
        val depth = if (watching) gesture.y.coerceIn(-230, 230) * .01f else grab.depth
        val z = piece.z + depth + 1.38f*immersed
        // Swing around the jaw contact, independently of the downward pitch.
        val engage = Motion.ease((u-.04f)/.125f) * (1f-Motion.ease((u-.93f)/.07f))
        val turn = engage * (48f + 18f * Motion.ease((u-.30f)/.19f) * (1f-Motion.ease((u-.745f)/.198f)))
        view.node("quench_sweep").ifPresent {
            it.moveTo(x - 1.72f*engage,y+.13f*engage,z-1.68f*engage,0f)
            it.scaleTo(.66f - .045f*engage,0f)
            it.rotateTo(0f,turn,0f,0f)
        }
        val offhand = tongs.held(view)
        view.node("quench").ifPresent {
            it.setVisible(offhand != null)
            it.moveTo(grip.point.x-2.15f-piece.x,grip.point.y-16.5f-piece.y,grip.point.z-2.6f-piece.z,0f)
            it.rotateTo(grip.angle,0f,0f,0f)
        }
        val closure = Motion.ease((u-.165f)/.06f) * (1f-Motion.ease((u-.95f)/.05f))
        val open=11f - 10.5f*closure
        if (offhand != null) tongs.show(view, offhand, open)
        val ready=!view.state().getOutput("result").isEmpty
        val cool=Motion.ease((u-.5f)/.245f)
        val carrying = busy || occupied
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
            if (view.isFocused) WorkshopSignals.forView(view).pulse("hiss")
            hiss=true;view.playSound(SoundEvents.FIRE_EXTINGUISH,"water_surface",.65f,1.25f)
            view.spawnParticles(DiegesisParticles.SPLASH,Vector3f(8f,14.45f-down,8f),Vector3f(0f,6f,0f),1f,7,0xAA88BBE8.toInt())
            view.spawnParticles(DiegesisParticles.STEAM,Vector3f(8f,14.5f-down,8f),Vector3f(0f,6f,0f),.66f,10,0)
        }
    }
}

private fun StationView.operator(): Player? = if (isFocused) Minecraft.getInstance().player
    else level().getEntity(state().data().intOrZero("operator")) as? Player

// Idle scenes can outlive a session. Return inventory rendering to the block when it ends.
internal fun StationView.showWorkshop(active: Boolean) {
    node("workshop_session").ifPresent { it.setVisible(active) }
}

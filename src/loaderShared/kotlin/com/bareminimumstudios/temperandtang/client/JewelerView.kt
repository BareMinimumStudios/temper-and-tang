package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.mojang.blaze3d.platform.InputConstants
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.station.JewelerStation
import com.pockyl.diegesis.api.client.StationBehavior
import com.pockyl.diegesis.api.client.StationView
import com.bareminimumstudios.temperandtang.content.DopRules
import kotlin.math.roundToInt
import com.bareminimumstudios.temperandtang.smithing.DopMotion
import net.minecraft.client.Minecraft
import net.minecraft.util.RandomSource
import net.minecraft.nbt.CompoundTag
import com.bareminimumstudios.temperandtang.platform.intOrZero
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import kotlin.math.exp
import kotlin.math.cos
import kotlin.math.sin

internal class JewelerView : StationBehavior {
    private val faceting=Faceting()
    private val loupe = JewelerLoupe()
    private var previous: Component? = null
    private var animation: JewelrySetting? = null
    private var start = 0.0
    private var finish = Double.NEGATIVE_INFINITY
    private var rotation = 0f
    private var speed = 119f
    private var lastStroke = Double.NEGATIVE_INFINITY
    private var shortPassUntil = Double.NEGATIVE_INFINITY
    private var lastFrame = 0.0
    private var wheelFocus=0.0
    private val now get() = System.nanoTime() / 1e9

    // The animated shell and the player's controls have different lifetimes.
    // Diegesis can keep the block hidden while the world mesh is being rebuilt.
    private fun syncShell(view: StationView) {
        view.node("bench_shell").ifPresent { it.setVisible(view.isBlockHidden) }
    }

    private val gesture = WorkshopGesture()

    override fun onEffect(view: StationView, effect: ResourceLocation, node: String?, data: CompoundTag) {
        gesture.receive(view, effect, data)
    }

    override fun onSceneReady(view: StationView) {
        view.node("bezel").ifPresent { node ->
            node.setPainter { pose, buffers, light ->
                (placing ?: animation)?.let { it.draw(pose.last(), buffers.jewelryBuffer(it.texture), light) }
            }
        }
    }

    override fun onOpen(view: StationView) {
        // A viewer may become the operator without having received onClose.
        placing = null
        animation = null
        finish = Double.NEGATIVE_INFINITY
        probe = 0
        syncShell(view)
        view.showWorkshop(true)
        view.setInventoryFilter { Lapidary.raw(it) != null || Lapidary.read(it) != null || Lapidary.metal(it) != null }
        view.node("stone").ifPresent { it.setGhostItems(listOf(ItemStack(Items.EMERALD))) }
        view.node("metal").ifPresent { it.setGhostItems(listOf(ItemStack(Items.GOLD_INGOT))) }
        loupe.open(view)
        wheelFocus=0.0
        lastFrame = now
        held = null
        lastSent = Int.MIN_VALUE
        faceting.update(null, now)
        faceting.open(view)
        WorkshopHands.open(view,bench=this)
        current=this
        station=view
    }

    override fun onClose(view: StationView) {
        WorkshopSignals.close(view)
        view.showWorkshop(false)
        syncShell(view)
        WorkshopHands.close(view)
        placing = null
        prepared = null
        handSet=false
        stopContact()
        loupe.reset()
        if(current===this)current=null
        held=null
        station=null
        animation=null
        previous=null
        finish = Double.NEGATIVE_INFINITY
        lastStroke = finish
        waitingForStone = false
        mountUntil = 0.0
        shortPassUntil = finish
        view.moveCamera(0f, 0f, 0f)
    }

    override fun onItemClick(view: StationView, id: String, stack: ItemStack, button: Int, shift: Boolean) = busy || loupe.active || view.state().getControl("pass")>0f
    override fun onInventoryShiftClick(view: StationView, slot: Int, stack: ItemStack) = busy || loupe.active || view.state().getControl("pass")>0f

    companion object {
        var current: JewelerView? = null
            private set
    }
    private var station:StationView?=null
    private var held:Lapidary.Cut?=null
    private var stroke: GrindingStroke? = null
    private val random = RandomSource.create()
    private var nextStroke = 0f

    private fun soundContact(view: StationView, cut: Lapidary.Cut, depth: Float) {
        if (depth < nextStroke) return
        val next = GrindingStroke(view.pos(), random, cut.step, cut.correcting || cut.step == 3)
        Minecraft.getInstance().soundManager.play(next)
        stroke?.fadeOut()
        stroke = next
        nextStroke = depth + next.handoffTicks()
    }

    private fun stopContact() {
        stroke?.fadeOut()
        stroke = null
        nextStroke = 0f
    }

    private var placing:JewelrySetting?=null
    private var prepared:JewelrySetting?=null
    private var pointerX=23f
    private var pointerZ=8f
    private var handSet=false
    private var liftStart=0.0
    private var handX=23f
    private var handZ=8f
    private var fromX=23f
    private var fromZ=8f

    fun takeStone():Boolean {
        val state=station?.state() ?: return false
        if (loupe.active || busy || held!=null || wheelFocus>.1 || !state.getOutput("result").isEmpty) return false
        val cut=Lapidary.read(state.getItem(JewelerStation.stone))?.takeIf { it.done } ?: return false
        val metal=Lapidary.metal(state.getItem(JewelerStation.ingot)) ?: return false
        placing=prepared?.takeIf { it.cut==cut && it.metal==metal && it.tier==state.getControl("style").toInt() &&
            it.ring==(state.getControl("kind")==0f) } ?: return false
        pointerX=23f
        pointerZ=8f
        liftStart=now
        handX=23f
        handZ=8f
        return true
    }
    fun followStone(x:Float,z:Float) {
        pointerX=x.coerceIn(3f,29f)
        pointerZ=z.coerceIn(.8f,15f)
    }
    fun dropStone(onPad:Boolean) {
        val piece=placing ?: return
        placing=null
        if (!onPad) return
        prepared=null
        handSet=true
        animation=piece
        fromX=handX
        fromZ=handZ
        start=now-1.28
        finish=Double.NEGATIVE_INFINITY
    }

    fun press(button:Int, mouseX:Double):Boolean {
        val v=station?:return false
        if(button!=0 || PatternPicker.active!=null || !v.isFocused || busy || Minecraft.getInstance().player?.containerMenu?.carried?.isEmpty!=true)return false
        if (loupe.active) return true
        val input = v.state().getItem(JewelerStation.stone)
        val cut = Lapidary.read(input)
        if (cut == null) {
            // A player can press down before the server acknowledges Space.
            waitingForStone = now < mountUntil && Lapidary.raw(input) != null
            return waitingForStone
        }
        waitingForStone = false
        if(cut.done)return false
        if (cut.reviewing) return true
        if (v.state().getControl("pass") == 0f && held == null) {
            held=cut
            shortPassUntil = Double.NEGATIVE_INFINITY
            lastStroke=now
            v.sendAction((cut.target+1).toString(),tilt(cut, eventTilt(mouseX)))
        }
        return true
    }
    fun release(button:Int, mouseX:Double):Boolean {
        if(button!=0)return false
        if (waitingForStone) {
            waitingForStone = false
            return true
        }
        val cut=held?:return false
        held=null
        stopContact()
        if (now - lastStroke < (DopRules.LEAD + 2) / 20.0) shortPassUntil = now + 1.6
        station?.sendAction("lift",tilt(cut, eventTilt(mouseX)))
        return true
    }
    private fun pointerPosition(): Double {
        val mc = Minecraft.getInstance()
        return mc.mouseHandler.xpos() * mc.window.guiScaledWidth / mc.window.screenWidth.coerceAtLeast(1)
    }
    private fun eventTilt(mouseX: Double) =
        steering((mouseX / Minecraft.getInstance().window.guiScaledWidth.coerceAtLeast(1)).toFloat())

    private fun angle(): Float {
        val mc = Minecraft.getInstance()
        return steering((mc.mouseHandler.xpos() / mc.window.screenWidth.coerceAtLeast(1)).toFloat()) * .1f
    }

    private fun steering(x: Float): Int {
        val view = station ?: return 0
        val a = view.screenOn(x, .30f, 17.515f).orElse(null) ?: return 0
        val b = view.screenOn(x, .60f, 17.515f).orElse(null) ?: return 0
        val dz = b.z - a.z
        if (kotlin.math.abs(dz) < .0001f) return 0
        val degrees = DopMotion.steering(23f - a.x, a.z - 8f, (a.x - b.x) / dz)
        return (degrees * 10).roundToInt()
    }

    private fun tilt(c:Lapidary.Cut, value:Int)=CompoundTag().also {
        it.putInt("step",c.step)
        if (c.correcting) it.putInt("face", c.repairFace + 1)
        it.putInt("tilt",value)
    }
    private var mountUntil = 0.0
    private var waitingForStone = false
    private var lastSent=Int.MIN_VALUE
    private var probe = 0
    private val busy get() = animation != null && !finish.isFinite()

    internal fun bookBlock(view: StationView): String? = when {
        loupe.active -> "loupe"
        busy || placing != null || held != null || view.state().getControl("pass") != 0f -> "stone"
        else -> null
    }

    override fun onKey(view: StationView, keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if (!view.isFocused || keyCode == InputConstants.KEY_ESCAPE ||
            Minecraft.getInstance().player?.containerMenu?.carried?.isEmpty != true) return false
        if (busy || placing!=null) return true
        val state = view.state()
        if (!state.getOutput("result").isEmpty) return false
        val input = state.getItem(JewelerStation.stone)
        val cut = Lapidary.read(input)
        if (held == null && state.getControl("pass") == 0f &&
            (cut != null || Lapidary.raw(input) != null) && loupe.key(keyCode, cut) { face ->
                view.sendAction("select_facet", CompoundTag().apply { putInt("face", face + 1) })
            }) return true
        if (cut != null && !cut.done && !loupe.active) {
            when (keyCode) {
                InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> if (cut.reviewing) {
                    view.sendAction("accept_cut", CompoundTag())
                    return true
                }
                InputConstants.KEY_R -> {
                    if (held == null && state.getControl("pass") == 0f) view.sendAction("retrieve", CompoundTag())
                    return true
                }
                InputConstants.KEY_C -> {
                    val x = pointerPosition()
                    return if (held == null) press(0, x) else release(0, x)
                }
            }
        }
        val action = when (keyCode) {
            InputConstants.KEY_SPACE -> "work"
            InputConstants.KEY_R -> "ring"
            InputConstants.KEY_N -> "necklace"
            InputConstants.KEY_T -> "style"
            else -> return false
        }
        if (action == "work" && cut?.done == true) {
            val metal = Lapidary.metal(state.getItem(JewelerStation.ingot)) ?: return true
            val style = state.getControl("style").toInt()
            val ring = state.getControl("kind") == 0f
            handSet=false
            fromX=23f
            fromZ=8f
            animation = JewelrySetting.load(cut, metal, style, ring)
            if (animation != null) {
                start = now
                finish = Double.NEGATIVE_INFINITY
                return true
            }
        }
        if(cut!=null && !cut.done) {
            return true
        }
        if (action == "work" && Lapidary.raw(input) != null) mountUntil = now + 1.0
        view.sendAction(action, CompoundTag())
        return true
    }

    override fun tick(view: StationView) {
        if (!view.isFocused) {
            stopContact()
            return
        }
        val state = view.state()
        val nonce = state.data().intOrZero("timing_probe")
        if (nonce!=0 && nonce!=probe) {
            probe=nonce
            view.sendAction("timing_ack",CompoundTag().also {it.putInt("nonce",nonce)})
        }
        val ready = !state.getOutput("result").isEmpty
        val stack = state.getItem(JewelerStation.stone)
        val cut = Lapidary.read(stack)
        val gem = cut?.stone ?: Lapidary.raw(stack)
        if (waitingForStone && (now >= mountUntil || ready || gem == null || loupe.active)) waitingForStone = false
        if (cut != null) {
            mountUntil = 0.0
            if (waitingForStone) {
                waitingForStone = false
                press(0, pointerPosition())
            }
        }
        if (gem == null || ready || busy || state.getControl("pass") > 0f) loupe.reset()
        // Recover from an unacknowledged start or a lost release.
        if (cut != held || (state.getControl("pass") == 0f && now - lastStroke > .75)) held = null
        val score = state.getControl("score").toInt()
        val diff = state.getControl("depth_error").toInt()
        faceting.update(cut, now, score, diff)
        val measured = state.getControl("pass")
        val depth = Faceting.depth(view)
        val contact = depth > 0f
        if (depth >= DopRules.LEAD && cut != null && held == cut && !cut.done && !ready && !busy) {
            soundContact(view, cut, depth)
        } else {
            stopContact()
        }
        if(contact && cut!=null && held == cut && !cut.done){
            val value=(angle()*10).roundToInt()
            if(lastSent!=value)view.sendAction("angle",tilt(cut, value))
            lastSent=value
        }else lastSent=Int.MIN_VALUE
        val ring = state.getControl("kind") == 0f
        val tier = state.getControl("style").toInt()
        val metal = Lapidary.metal(state.getItem(JewelerStation.ingot))
        // Decode the sprite pair when the recipe changes, never on mouse-down.
        if (busy || ready || cut==null || !cut.done || metal==null) prepared=null
        else if (prepared?.let { it.cut==cut && it.metal==metal && it.tier==tier && it.ring==ring }!=true)
            prepared=JewelrySetting.load(cut,metal,tier,ring)
        val piece = animation
        placing?.let {
            if (ready || it.cut!=cut || it.metal!=metal || it.ring!=ring || it.tier!=tier) placing=null
        }
        if (busy && piece != null) {
            if (ready || piece.cut != cut || piece.metal != metal || piece.tier != tier || piece.ring != ring) {
                animation = null
            } else if (now - start >= piece.duration) {
                // Keep both inputs in the station until the normal server transaction.
                finish = now
                view.sendAction("work", CompoundTag())
            }
        } else if (!ready && now - finish > .85) animation = null

        view.node("result").ifPresent { it.setVisible(ready) }
        val kind = if (ring) "ring" else "necklace"
        val style = Lapidary.styles[tier]
        val hint = when {
            placing!=null -> "seat"
            busy && piece != null -> piece.caption((now - start).toFloat())
            ready -> "result"
            stack.isEmpty -> "raw"
            cut == null -> "begin"
            metal == null -> "metal"
            else -> "set"
        }
        WorkshopSignals.forView(view).jewelry(cut,depth.toInt(),measured.toInt(),state.getControl("steady").toInt(),score,diff,ready,loupe.active,hint,
            if (busy && piece!=null) ((now-start)*100/piece.duration).toInt() else null)
        if (loupe.active && gem != null) {
            val caption = loupe.caption(gem, cut)
            if (previous != caption) {
                view.showCaption(caption, 0f)
                previous = caption
            }
            return
        }
        val caption = if (gem != null && cut?.done != true && !ready &&
            Minecraft.getInstance().player?.containerMenu?.carried?.isEmpty == false) {
            Component.translatable("temperandtang.station.empty_cursor").tint(WorkshopText.QUANTITY)
        } else if (cut?.reviewing == true && !ready) {
            Component.translatable("temperandtang.jewel.review", cut.grade, cut.availableFaces.countOneBits())
                .tint(WorkshopText.STAGE).append("\n")
                .append(Component.translatable("temperandtang.jewel.decide").tint(WorkshopText.TEXT))
        } else if(cut!=null && !cut.done && !ready) {
            val stage = when (cut.step) { 0 -> "chip"; 3 -> "polish_pass"; 4 -> "correct"; else -> "facet" }
            val stone = DopRules.stone(cut.stone)
            val detail = detailedWorkshopFeedback
            val primary = when {
                !contact -> "cut"
                detail -> "track"
                else -> "steer"
            }
            Component.translatable("temperandtang.jewel.$stage").tint(WorkshopText.STAGE)
                .append("  ").append(Component.translatable("temperandtang.jewel.$primary").tint(WorkshopText.TEXT))

                .apply {
                    if (!detail && !contact && cut.step > 0) {
                        append("  ").append(Component.translatable("temperandtang.meter.grade", cut.grade)
                            .tint(WorkshopText.QUANTITY))
                    }
                    if (detail && !contact) append(Component.literal("  ${angle().roundToInt()}°").tint(WorkshopText.MUTED))
                }
                .apply {
                    if (!contact && now < shortPassUntil) {
                        append("\n").append(Component.translatable("temperandtang.jewel.short_pass").tint(WorkshopText.EMBER))
                    } else if (detail && contact && !cut.correcting) {
                        append("\n").append(Component.translatable("temperandtang.jewel.target",stone.clean,stone.precise).tint(WorkshopText.MUTED))
                    } else if (cut.correcting) {
                        append("\n").append(Component.translatable("temperandtang.jewel.correction", cut.repairFace + 1, stone.precise).tint(WorkshopText.EMBER))
                    } else if (detail && !contact && cut.step == 0) {
                        append("\n").append(Component.translatable("temperandtang.jewel.target", stone.clean, stone.precise)
                            .tint(WorkshopText.MUTED))
                    } else if (detail && !contact && cut.step > 0 && score >= 0) {
                        append("\n").append(Component.translatable("temperandtang.meter.last",score).tint(WorkshopText.MUTED))
                    }
                }
        } else if (ready) state.getOutput("result").hoverName.copy().tint(WorkshopText.STAGE)
            .append("\n").append(Component.translatable("temperandtang.jewel.result").tint(WorkshopText.TEXT))
        else if (busy) Component.translatable("temperandtang.jewel.$hint").tint(WorkshopText.STAGE)
        else Component.translatable("temperandtang.jewel.level", state.getControl("cutting").toInt(),
            state.getControl("setting").toInt(), Component.translatable("temperandtang.jewel.$kind",
                Component.translatable("temperandtang.jewel.$style"))).tint(WorkshopText.STAGE)
            .append("\n").append(Component.translatable("temperandtang.jewel.$hint").tint(WorkshopText.TEXT))
        if (placing==null && !busy && !ready && cut != null && cut.done && metal != null) {
            val points = state.getControl("setting_xp").toInt()
            val rings = state.getControl("ring_xp").toInt()
            val message = when {
                points in 40..69 -> Component.translatable("temperandtang.train.inlay")
                points in 70..89 -> Component.translatable("temperandtang.train.pair", rings, points - 70 - rings)
                points < 40 && cut.grade < 2 -> Component.translatable("temperandtang.train.first")
                style != "masterwork" -> Component.translatable("temperandtang.jewel.decorative")
                cut.grade < 4 -> Component.translatable("temperandtang.jewel.low_cut")
                else -> Component.translatable("temperandtang.book.gem." + cut.stone)
            }
            val training = points in 40..89 || points < 40 && cut.grade < 2
            caption.append("\n").append(WorkshopText.style(message,
                if (training) WorkshopText.STAGE else WorkshopText.QUANTITY, training))
        }
        if (!busy && !ready && cut!=null && metal==null && cut.done) {
            val grade=cut.grade
            caption.append("\n").append(Component.translatable("temperandtang.jewel.quality").tint(WorkshopText.MUTED))
                .append(Component.literal(" $grade/5").tint(if (grade == 5) WorkshopText.QUANTITY else WorkshopText.EMBER))
            caption.append(Component.translatable("temperandtang.jewel.clarity", cut.flaws).tint(WorkshopText.MUTED))
        }
        if (previous != caption) {
            view.showCaption(caption, 0f)
            previous = caption
        }
    }

    override fun frame(view: StationView, partialTick: Float) {
        syncShell(view)
        view.showWorkshop(view.isInUse || view.isBlockHidden)
        if (!view.isInUse) return
        val t = now
        if (view.isFocused) {
            when {
                placing != null -> gesture.share(view, 1, (handX * 10).roundToInt(), (handZ * 10).roundToInt())
                busy -> gesture.share(view, 2, ((t - start) * 100).roundToInt(), 0)
                held != null -> gesture.share(view, 3, (angle() * 10).roundToInt(), 0)
                else -> gesture.share(view, 0, 0, 0)
            }
        } else {
            val state = view.state()
            val cut = Lapidary.read(state.getItem(JewelerStation.stone))
            val metal = Lapidary.metal(state.getItem(JewelerStation.ingot))
            val ready = !state.getOutput("result").isEmpty
            view.node("result").ifPresent { it.setVisible(ready) }
            faceting.update(cut, t, state.getControl("score").toInt(), state.getControl("depth_error").toInt())
            val action = gesture.current(view)
            if (action !in 1..2 || ready || cut == null || !cut.done || metal == null) {
                placing = null
                animation = null
            } else {
                val piece = placing ?: animation ?: JewelrySetting.load(cut, metal,
                    state.getControl("style").toInt(), state.getControl("kind") == 0f)
                if (action == 1) {
                    if (placing == null) liftStart = t
                    placing = piece
                    animation = null
                    followStone(gesture.x * .1f, gesture.y * .1f)
                } else {
                    if (animation == null) {
                        fromX = if (placing != null) handX else 23f
                        fromZ = if (placing != null) handZ else 8f
                    }
                    placing = null
                    animation = piece
                    start = t - gesture.x.coerceIn(0, 1000) * .01
                    finish = Double.NEGATIVE_INFINITY
                }
            }
        }
        val delta = (t - lastFrame).coerceIn(0.0, .1)
        lastFrame = t
        WorkshopHands.frame(view)
        // The stone loads the flywheel. Its crank shares that momentum through each pass.
        val cutting = view.state().getControl("pass") > 0f
        val desired = if (cutting) 97f else 119f
        speed += (desired - speed) * (1f - exp(-delta.toFloat() * if (cutting) 7f else 3.5f))
        rotation = (rotation + speed*delta.toFloat()) % 360f
        view.node("wheel").ifPresent { it.rotateTo(0f, rotation * 2, 0f, 0f) }
        view.node("spindle").ifPresent { it.rotateTo(-rotation, 0f, 0f, 0f) }
        view.node("result").ifPresent { it.rotateTo(0f, 8.4f, 0f, 0f) }
        val ready = !view.state().getOutput("result").isEmpty
        val piece = animation
        val age = if (busy) (t - start).toFloat() else 0f
        val bench = if (busy) ease((age - if(handSet) 1.28 else 0.0) / .8) else ease(1.75 - (t - finish) / .93)
        val focus = if (busy) ease((age - 1.48) / 1.12) else bench
        loupe.advance(delta)
        val atLap = faceting.atWheel(t) && !busy && !ready
        wheelFocus=(wheelFocus + delta * (if(atLap) 1.38 else -1.55)).coerceIn(0.0,1.0)
        val zoom = loupe.focus
        val lap = ease(wheelFocus) * (1f - zoom)
        if (view.isFocused && WorkshopCamera.steady) {
            val close = if (zoom > .5f) 1f else 0f
            view.moveCamera(-7.5f * close, -10.65f * close, 22.73f * close)
        } else if (view.isFocused) view.moveCamera(-8 * bench - 1.5f * focus + 5f*lap - 7.5f*zoom,
            -4 * bench - 11 * focus - 12.3f*lap - 10.65f*zoom,
            4 * bench + 11 * focus + 15.65f*lap + 22.73f*zoom)
        val pick = ease((age - 1.28) / 1.24)
        val carrying = placing!=null
        if(carrying) {
            // Follow the cursor every rendered frame in one plane, including both jaws.
            val blend=1f-exp(-delta.toFloat()*40f)
            handX+=(pointerX-handX)*blend
            handZ+=(pointerZ-handZ)*blend
        }
        val x = if(carrying) handX else if(busy && piece!=null) fromX+(piece.seatX-fromX)*pick else 23f
        val y = 18.8f - 1.46f * pick + (if(fromX<15f) 2.6f else 10.8f) * pick * (1 - pick)
        val carry = 4f * pick * (1f - pick)
        val cant = -9f * carry
        val z = if(carrying) handZ else if(busy && piece!=null) fromZ+(piece.seatZ-fromZ)*pick else 8f
        view.node("stone").ifPresent {
            it.setEnabled(!busy && !carrying && !atLap && wheelFocus<.1 && !loupe.active)
            it.setVisible(!ready && age < 2.48f)
            it.moveTo(x - 23f, y - 18.8f, z - 8f, 0f)
            it.scaleTo(1f - .42f * pick, 0f)
        }
        faceting.frame(view,t,busy || ready,if (atLap && view.isFocused) angle() else if (gesture.current(view) == 3) gesture.x.coerceIn(-300,300) * .1f else 0f,delta.toFloat(),loupe.release)
        if (busy) view.node("stone").ifPresent { it.rotateTo(cant, -12f * carry, 0f, 0f) }
        if (loupe.ready) loupe.draw(view)
        view.node("metal").ifPresent { it.setVisible(!ready && !busy && !carrying && !loupe.active) }
        placing?.time=1.55f
        view.node("bezel").ifPresent { it.setVisible(busy || carrying) }
        for (i in 0..1) {
            val sign = if (i == 0) 1 else -1
            val size = if(carrying) ease((t-liftStart)/.115) else ease((age - 1) / .23) * ease((2.89 - age) / .24)
            view.tool("tweezer$i", x + sign * (1.25f - .45f * pick + .45f * (1f-size)),
                y + .04f + 1.6f * ease((age - 2.5) / .65), z, 30f + cant, sign * (14 - 5 * pick), size)
        }
        if (piece == null) {
            for (id in listOf("setter", "cloth", "glint")) view.node(id).ifPresent { it.setVisible(false) }
            return
        }
        piece.time = if (busy) age else piece.duration
        piece.showTool(view, age)
        val clean = ease((age - piece.duration + 1.12) / .24) * ease((piece.duration - age) / .22)
        view.tool("cloth", piece.seatX + sin(age * 13) * 1.2f, 17.59f, piece.seatZ + cos(age * 12) * .42f, 0f, 0f, clean, 15f)
        val shine = ease((t - finish) / .25) * ease((finish + .75 - t) / .45)
        view.tool("glint", piece.seatX - .55f + (t - finish).coerceIn(0.0, 1.0).toFloat() * 1.6f, 17.64f, piece.seatZ, 0f, 0f, shine * .72f, 14f)
    }
}

internal fun ease(value: Double): Float {
    val t = value.coerceIn(0.0, 1.0).toFloat()
    return t * t * (3 - 2 * t)
}

internal fun StationView.tool(id: String, x: Float, y: Float, z: Float, pitch: Float, roll: Float, size: Float, yaw: Float = 0f) {
    node(id).ifPresent {
        it.setVisible(size > 0f)
        if (size > 0f) {
            it.moveTo(x, y, z, 0f)
            it.rotateTo(pitch, yaw, roll, 0f)
            it.scaleTo(size, 0f)
        }
    }
}

package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.content.DopRules
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.platform.WorkshopGraphics
import com.bareminimumstudios.temperandtang.platform.booleanOrFalse
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.network.chat.Component
import java.util.WeakHashMap
import kotlin.math.abs

/** Cues live for one focus session. Progress always comes from the workshop's own state. */
internal class WorkshopSignals private constructor() {
    companion object {
        private val sessions = WeakHashMap<StationView,WorkshopSignals>()
        fun forView(v:StationView) = sessions.getOrPut(v) { WorkshopSignals() }
        fun close(v:StationView) { sessions.remove(v) }
        fun draw(g:WorkshopGraphics, headerEnd:Int) {
            sessions.entries.firstOrNull { it.key.isFocused }?.value?.paint(g,headerEnd)
        }
    }

    private val meter = WorkshopMeter()
    private var previous = ""
    private var hits = 0
    private var misses = 0
    private var finalFailed = false
    private var displayed = 0
    private var displayedScore = 0
    private var urgent = false

    // Called in the same render frame as the impact pose, sound and particles.
    fun impact(report:net.minecraft.nbt.CompoundTag, score:Float, rate:Float) {
        val offset = report.intOrZero("offset")
        val count = report.intOrZero("count")
        val total = report.intOrZero("total")
        val last = count==total && count>0
        val wrong = report.booleanOrFalse("wrong")
        if (last && (finalFailed || report.booleanOrFalse("failed"))) {
            pulse("failed",WorkshopText.COST)
            return
        }
        if (count>0 && (striking || last)) {
            displayed = count
            displayedScore = report.intOrZero("average")
            hitMeter(total)
            if (last) meter.finish(true)
        }
        val key = when {
            wrong -> "side"
            score>=1f -> "wham"
            score>=.75f && meter.detailed -> "clang"
            offset<0 -> "early"
            else -> "late"
        }
        pulse(key, if (score>=1f) WorkshopText.BENEFIT else if(score>=.4f) WorkshopText.STAGE else WorkshopText.COST)
        if (meter.detailed && !wrong && score<1f) event = label(if (offset<0) "before" else "after", com.bareminimumstudios.temperandtang.smithing.RhythmLatency.millis(kotlin.math.abs(offset),rate))
    }

    private fun hitMeter(count:Int) {
        meter.total = count
        meter.done = displayed
        meter.partial = 0
        meter.left = label("hits",displayed,count)
        meter.right = if (displayed>0) label("accuracy",displayedScore) else label("start")
    }
    private var pass: Lapidary.Cut? = null
    val completedHits get() = displayed
    val requiredHits get() = if (striking) meter.total.coerceAtLeast(0) else 0
    private var keyboard = true
    private var eventSide = 0
    private var cutting = false
    private var compressed = false
    private var event: Component? = null
    private var at = 0L
    private var color = 0
    private var guide: Component? = null
    private var striking = false
    private fun label(key:String,vararg args:Any) = Component.translatable("temperandtang.meter."+key,*args)

    fun pulse(key:String, ink:Int=WorkshopText.BENEFIT) {
        eventSide = if (key=="whoosh") -2 else 0
        event = label(key)
        at = System.nanoTime()
        color = ink
    }

    private fun begin() {
        meter.gauge = false
        meter.hold = 0
        cutting = false
        meter.smooth = false
        urgent = false
        meter.left = null
        meter.right = null
        meter.total = 1
        meter.done = 0
        meter.partial = 0
        meter.ready = false
        meter.warning = false
        guide = null
    }

    fun bellows(down:Boolean) {
        if (down && !compressed) pulse("whoosh",WorkshopText.STAGE)
        compressed = down
    }

    // Use the exact interpolated, latency-adjusted marker that the player sees on the anvil.
    fun rhythm(until:Float, aligned:Boolean, perfect:Float) {
        if (!striking) return
        meter.ready = aligned && abs(until)<perfect+.5f
        urgent = !aligned && until<=4f
        if (displayed==0) meter.right = label(if (aligned) "start" else "align").tint(
            if (aligned) WorkshopText.BENEFIT else WorkshopText.STAGE)
        guide = when {
            !aligned -> label("flip")
            meter.ready -> label("strike")
            until > 0f && until <= 5f -> label("prepare")
            keyboard && displayed==0 && !meter.detailed -> label("key_hint")
            else -> null
        }
    }

    fun update(v:StationView, action:String, process:String, status:String, working:Boolean,
               required:Int, result:Boolean, release:Boolean) {
        val state = v.state()
        val data = state.data()
        fun read(key:String) = state.getControl(key).toInt()
        val progress = read("progress")
        val complete = status=="ready" || status=="ready_cold" || result
        val old = previous
        previous = if (complete) "complete" else status
        keyboard = !WorkshopHands.on(v, WorkshopHands.Tool.HAMMER)
        val wasStriking = striking
        meter.cueHeight = when {
            working -> .255f
            action=="quench" -> .30f
            process=="alloy" -> .655f
            else -> .422f
        }
        striking = working && !complete && required>0
        begin()
        when {
            complete -> {
                finalFailed = data.booleanOrFalse("refining_failed")
                if (old=="heating" || old=="quenching") {
                    meter.finish(true)
                    if (data.booleanOrFalse("refining_failed")) pulse("failed",WorkshopText.COST)
                    else pulse(when {
                        old=="quenching" -> "quenched"
                        old=="heating" -> if (process=="heat") "hot" else "cast"
                        else -> "done"
                    })
                }
            }
            striking -> {
                val skipped = data.intOrZero("hammer_misses")
                if (!wasStriking || progress<hits) {
                    displayed = progress
                    displayedScore = read("accuracy")
                    finalFailed = false
                    event = null
                } else if (skipped>misses) {
                    displayedScore = read("accuracy")
                    pulse("skipped",WorkshopText.COST)
                } else if (progress==displayed) displayedScore = read("accuracy")
                misses = skipped
                hitMeter(required)
            }
            status=="heating" || status=="fuel_paused" || status=="quenching" -> {
                val quench = status=="quenching"
                val paused = status=="fuel_paused"
                if (quench && data.intOrZero("lift_phase")>0) {
                    meter.ready = data.intOrZero("lift_phase")==2
                    guide = label(if(meter.ready)"lift_now" else "soak")
                    meter.hold = data.intOrZero("lift_fill")
                }
                meter.left = label(if (quench) "quench" else process,progress)
                meter.gauge = !quench && process!="alloy"
                meter.smooth = !paused
                meter.partial = progress
                meter.warning = paused
                meter.right = when {
                    paused -> label("fuel")
                    quench -> label("cooling")
                    data.booleanOrFalse("boosted") -> label("boost")
                    data.booleanOrFalse("recovering") -> label("rest")
                    else -> label("seconds",data.intOrZero("seconds_left"))
                }
                if (old.isNotEmpty() && old!=status) {
                    if (meter.detailed && !quench && !paused && old!="fuel_paused") pulse("ignite",WorkshopText.STAGE)
                }
            }
            action=="quench" && QuenchGrip.current?.held==true -> {
                guide = label(if (release) "release" else "dip")
                meter.ready = release
            }
            else -> if (old=="complete" || wasStriking) event=null
        }
        hits = progress
    }

    fun jewelry(cut:Lapidary.Cut?, depth:Int, measured:Int, steady:Int, score:Int, error:Int, ready:Boolean, loupe:Boolean,
                hint:String, assembly:Int?) {
        meter.cueHeight = if (cut!=null && !cut.done) .24f else .30f
        val prior = pass
        pass = cut
        val old = previous
        previous = hint
        begin()
        if (loupe) { event=null; return }
        if (ready) {
            if (old=="polish") { meter.finish(true); pulse("done") }
            return
        }
        if (cut==null) { event=null; return }
        if (assembly!=null) {
            meter.smooth = true
            meter.left = label("setting")
            meter.right = label("percent",assembly.coerceIn(0,99))
            meter.partial = assembly.coerceIn(0,99)
            return
        }
        if (prior!=null && prior.stone==cut.stone && !prior.done && (prior.step<cut.step || prior.correcting && !cut.correcting) && score>=0) {
            val rating = prior.assess(score,error)
            if (prior.succeeds(rating)) pulse(if (prior.step==0) "chip" else if (cut.done) "polished" else "clean")
            else {
                pulse(if (prior.correcting && rating==Lapidary.Cut.Pass.CLEAN) "short" else rating.name.lowercase(),WorkshopText.COST)
                if (prior.correcting && cut.grade < prior.grade) {
                    event = label("grade_loss", event ?: Component.empty())
                }
            }
        }
        if (cut.reviewing) return
        if (cut.done) {
            if (score >= 0 && prior!=null && !prior.done && prior.stone==cut.stone && prior.succeeds(prior.assess(score,error))) meter.finish(true)
            return
        }
        cutting = true
        meter.cueHeight = if (meter.detailed) .24f else .825f
        val goal = DopRules.depth(cut)
        val band = DopRules.band(cut)
        val delta = depth-DopRules.LEAD-goal
        meter.left = if (cut.correcting) label("repair") else label("passes",cut.step,4)
        val samples = measured-DopRules.LEAD
        val stone = DopRules.stone(cut.stone)
        val target = if (cut.correcting) stone.precise else stone.clean
        val accuracy = DopRules.percent(steady,samples).coerceIn(0,100)
        meter.right = if (samples>0) label("tracking",accuracy).tint(
            if (accuracy>=target) WorkshopText.BENEFIT else WorkshopText.COST
        ) else if (cut.step == 0) Component.empty() else label("grade",cut.grade)
        meter.total = if (cut.correcting) 1 else 4
        meter.done = if (cut.correcting) 0 else cut.step
        meter.partial = (100*(depth-DopRules.LEAD)/goal).coerceIn(0,100)
        meter.ready = abs(delta)<=band
        meter.warning = delta>band
        guide = when {
            meter.ready -> label("release")
            meter.warning -> label("late")
            delta >= -5 -> label("steady_lift")
            else -> null
        }
    }

    private fun paint(g:WorkshopGraphics, headerEnd:Int) {
        val age = (System.nanoTime()-at)*1e-9
        val show = (guide==null || !meter.warning) && event!=null && age < (if (striking) .36 else .65) && !meter.ready && !urgent
        meter.word = if (show) event else guide
        meter.direction = when {
            cutting -> 2
            show -> eventSide
            else -> 0
        }
        meter.age = age
        meter.duration = if (!show) 0.0 else if (striking) .36 else .65
        meter.ink = when {
            show -> color
            meter.warning -> WorkshopText.COST
            meter.ready -> WorkshopText.BENEFIT
            else -> WorkshopText.STAGE
        }
        meter.draw(g,headerEnd)
    }
}

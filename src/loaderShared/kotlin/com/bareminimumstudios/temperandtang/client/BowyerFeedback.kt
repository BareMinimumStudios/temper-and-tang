package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.platform.WorkshopGraphics

import com.bareminimumstudios.temperandtang.station.BowyerStation.Plan
import com.bareminimumstudios.temperandtang.station.Tiller
import com.bareminimumstudios.temperandtang.station.Tiller.Stage
import com.bareminimumstudios.temperandtang.station.Tiller.Hint
import com.pockyl.diegesis.api.client.StationView


import net.minecraft.network.chat.Component
import kotlin.math.abs


/** Mouse position drives guidance. Only an accepted server action can light a segment. */
internal class BowyerFeedback {
    private var stage = Stage.IDLE
    private var total = 0
    private var done = 0
    private var grain = 0
    private var rank = 0
    private var side = 0
    private var stroke = 0
    private var score = 0
    private var projected = 0
    val belowGoal get() = projected < need
    private var cross = false
    private var stiffness = 0
    private var need = 0
    private var steady = 0
    private var hint = Hint.NONE
    private var event = ""
    private var eventAt = 0L
    private var eventSide = 0
    private var delta = 0
    private var guide = ""
    private var held = false
    private var ready = false

    private fun label(id:String, vararg args:Any) = Component.translatable("temperandtang.bowyer.cue." + id,*args)

    fun reset() {
        stage = Stage.IDLE
        event = ""
        guide = ""
        held = false
        ready = false
        total = 0
        done = 0
        hint = Hint.NONE
    }

    fun difficulty(job:Plan?):Component {
        val r = (job?.target?.ordinal ?: -1)+1
        val key = when {
            r >= 6 -> "master"
            r >= 4 -> "expert"
            r == 3 -> "hard"
            r > 0 || (job?.need ?: 0) > 0 -> "fine"
            else -> "standard"
        }
        return label("difficulty",label(key)).tint(if (r>=4) WorkshopText.EMBER else WorkshopText.STAGE)
    }

    fun heading(job:Plan?):Component {
        val name = when (stage) {
            Stage.SHAPE,Stage.BALANCE -> stage.name.lowercase() + if (side<0) "_left" else "_right"
            else -> stage.name.lowercase()
        }
        val text = label(name).append(difficulty(job))
        if (job?.job == com.bareminimumstudios.temperandtang.smithing.BowyerProgress.Work.ARROWS &&
            job.costs.first() in 4..15) {
            text.append(label("bonus",projected).tint(if(projected>=90) WorkshopText.QUANTITY else WorkshopText.STAGE))
        }
        if (need>0) {
            val goal = if (detailedWorkshopFeedback) label("minimum",need) else label("goal",projected,need)
            text.append(goal.tint(if (belowGoal) WorkshopText.COST else WorkshopText.QUANTITY))
        }
        return text
    }

    fun update(view:StationView, next:Stage, job:Plan?, error:Hint, output:Boolean) {
        val state = view.state()
        fun read(key:String) = state.getControl(key).toInt()
        val count = read("shavings")
        val quality = read("quality")
        val failed = error == Hint.FIT
        val finished = next == Stage.IDLE && output
        if (stage != Stage.IDLE && (finished || failed || count>done)) {
            if (finished && !failed) meter.finish(true)
            event = when {
                failed -> "retry"
                stage == Stage.BALANCE && next != stage -> "balanced"
                else -> "hit_" + stage.name.lowercase()
            }
            eventSide = side
            eventAt = System.nanoTime()
            delta = if (next == Stage.IDLE) 0 else quality-score
        }
        if (next == Stage.IDLE) {
            if (!failed && !finished) reset()
            stage = next
            return
        }
        if (stage == Stage.IDLE) reset()
        if (error != Hint.NONE && (hint != error || quality!=score)) {
            event = "miss_" + error.name.lowercase()
            eventSide = side
            eventAt = System.nanoTime()
            delta = quality-score
        }
        stage = next
        hint = error
        side = read("side")
        stiffness = read(if (side<0) "left" else "right")
        cross = state.getItem(com.bareminimumstudios.temperandtang.station.BowyerStation.inputs.first()).item is net.minecraft.world.item.CrossbowItem ||
            !state.getItem(com.bareminimumstudios.temperandtang.station.BowyerStation.inputs.last()).isEmpty
        grain = read("grain")
        rank = read("fit_rank")
        total = read("actions")
        done = count
        stroke = read("stroke")
        score = quality
        projected = read("projected")
        need = job?.need ?: 0
        steady = read("steady")
    }

    fun pointer(x:Int,y:Int,grab:Boolean,canRelease:Boolean) {
        held = grab
        ready = canRelease && !belowGoal
        val pull = stage == Stage.STRING || stage == Stage.TEST
        val part = Tiller.Fit.forStage(stage)
        guide = when {
            !grab || hint != Hint.NONE -> ""
            canRelease && belowGoal -> "retry"
            ready -> "release"
            pull && rank>=2 && abs(x)>Tiller.centerRoom(rank) -> "center"
            pull && rank>=2 && y>Tiller.drawGoal(stage,grain)+1 -> "ease"
            pull && rank>=2 && y<Tiller.drawGoal(stage,grain)-1 -> "pull"
            pull && abs(x)>Tiller.lane(rank) -> "center"
            pull && y>Tiller.drawGoal(stage,grain)+Tiller.window(rank) -> "ease"
            pull && y>=Tiller.drawGoal(stage,grain)-Tiller.window(rank) -> "hold"
            pull -> "pull"
            part!=null && part.offset(x,y)>8 -> "align"
            stage==Stage.POINT || stage==Stage.FEATHER -> when {
                abs(y)>1 -> "align"
                x*side>Tiller.SEAM+1 -> "slide"
                x*side<Tiller.SEAM-1 -> "back"
                else -> "steady"
            }
            (stage==Stage.BALANCE || stage==Stage.SHAPE) &&
                abs(y-Tiller.edge(stage,x,stiffness,stiffness,cross,grain))>Tiller.lane(rank) -> "align"
            stroke>=95 -> "steady"
            else -> ""
        }
    }

    private val meter = WorkshopMeter()
    fun draw(g:WorkshopGraphics, headerEnd:Int) {
        val now = System.nanoTime()
        val age = (now-eventAt)*1e-9
        val active = stage != Stage.IDLE
        val result = event.isNotEmpty() && age < (if (active) .68 else 1.0) && (!active || !held || hint!=Hint.NONE)
        if (!active && !result) return
        val mint = WorkshopText.BENEFIT
        val brass = WorkshopText.STAGE
        val red = WorkshopText.COST
        meter.left = if (active) label("step",done+1,total) else null
        meter.right = if (active) label("quality",projected) else null
        meter.total = total
        meter.done = done
        meter.partial = if (hint!=Hint.NONE) 0 else if (ready) 100 else stroke.coerceAtMost(95)
        meter.ready = ready
        meter.warning = hint!=Hint.NONE || belowGoal
        meter.cueHeight = .216f
        meter.word = null
        meter.hold = 0
        if (result || active && guide.isNotEmpty()) {
            val id = if (result) event else guide
            val warning = id.startsWith("miss_") || id in listOf("retry","center","ease","align")
            val word = label(id)
            if (result && delta<0) word.append(label("lost",-delta).tint(red))
            meter.ink = if (warning) red else if (result || ready) mint else brass
            meter.direction = if (result) eventSide else side
            meter.age = age
            meter.duration = if (!result) 0.0 else if (active) .68 else 1.0
            meter.word = word
            if (!result && id=="hold" && Tiller.settle(rank)>0) meter.hold = 100*steady/Tiller.settle(rank)
        }
        meter.draw(g,headerEnd)
    }
}

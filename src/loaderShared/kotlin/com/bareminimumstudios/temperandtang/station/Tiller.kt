package com.bareminimumstudios.temperandtang.station

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** Board coordinates in tenths of a model pixel. X increases right, Y towards the player. */
internal class Tiller(arrows: Boolean, stiffSide: Int, shavings: Int, val crossbow: Boolean = false, val refit: Boolean = false, val rank: Int = 0, val grain:Int = 0) {
    enum class Stage { IDLE, SHAPE, BALANCE, STRING, TEST, POINT, FEATHER, DONE, STOCK, MOUNT, LOCK, TRIGGER }
    // Travel and endpoint are shared by the jig, cursor feedback and server validation.
    enum class Fit(val stage: Stage, val x: Int, val y: Int, val dx: Int, val dy: Int, val length: Int) {
        STOCK(Stage.STOCK, 0, -26, 0, 1, 71),
        MOUNT(Stage.MOUNT, 0, -46, 0, 1, 29),
        LOCK(Stage.LOCK, -75, 8, 1, 0, 75),
        TRIGGER(Stage.TRIGGER, 55, 32, -1, 0, 55);
        fun travel(px: Int, py: Int) = (px-x)*dx + (py-y)*dy
        fun offset(px: Int, py: Int) = abs((px-x)*dy - (py-y)*dx)
        fun endpoint(px: Int, py: Int) = when {
            offset(px,py) > 8 -> Hint.FOLLOW
            abs(length-travel(px,py)) > 8 -> Hint.SHORT
            else -> Hint.NONE
        }
        companion object { fun forStage(stage: Stage) = entries.firstOrNull { it.stage == stage } }
    }
    enum class Hint { NONE, START, FOLLOW, SHORT, RUSHED, OVER, LIGHT, WRONG, FIT, STEADY, CORRECT }
    var stage = when {
        arrows -> Stage.POINT
        !crossbow -> Stage.SHAPE
        refit -> Stage.BALANCE
        else -> Stage.STOCK
    }
        private set
    var side = if (crossbow && refit) stiffSide else -1
        private set
    var left = if (stiffSide < 0) shavings else 0
        private set
    var right = if (stiffSide > 0) shavings else 0
        private set
    var hint = Hint.NONE
        private set
    var cuts = 0
        private set
    var stroke = 0
        private set
    var pressure = 0
        private set
    var steady = 0
        private set
    var quality = 100
        private set
    var tension = 0
        private set
    var balance = 100
        private set

    private var down = false
    // Count the actual remaining actions. A refit skips lock assembly and a restring
    // starts directly at STRING, so the denominator is stable even for these jobs.
    val actionCount: Int get() {
        val balance = abs(left-right)
        return cuts + when (stage) {
            Stage.SHAPE -> (if (side < 0) 2 else 1) + balance + 2
            Stage.STOCK -> 6 + balance
            Stage.MOUNT -> 5 + balance
            Stage.BALANCE -> balance + (if (crossbow && !refit) 4 else 2)
            Stage.LOCK -> 4
            Stage.TRIGGER -> 3
            Stage.STRING, Stage.POINT -> 2
            Stage.TEST, Stage.FEATHER -> 1
            Stage.IDLE, Stage.DONE -> 0
        }
    }

    private var age = 0
    private var x = 0
    private var y = 0
    private var peak = 0
    private var backwards = 0
    private var deviations = 0
    private var samples = 0
    private var visited = 0
    private var skipped = false
    private var error = 0
    private val fit get() = Fit.forStage(stage)
    private val drawing get() = stage == Stage.STRING || stage == Stage.TEST
    private val fletching get() = stage == Stage.POINT || stage == Stage.FEATHER

    companion object {
        fun sample(crossbow: Boolean) = Tiller(false, 1, 1, crossbow).apply { tension = 100 }

        const val REST = 12
        const val SEAM = 42
        fun centerRoom(rank:Int) = if(rank>=5) 1 else 2
        fun centered(stage:Stage,side:Int,x:Int,y:Int,rank:Int,grain:Int) = when(stage) {
            Stage.POINT, Stage.FEATHER -> abs(side*x-SEAM)<=1 && abs(y)<=1
            Stage.STRING, Stage.TEST -> rank<2 || abs(x)<=centerRoom(rank) && abs(y-drawGoal(stage,grain))<=1
            else -> true
        }
        const val SEAT = 26
        const val FULL = 41
        // Stiffer stock flexes less with each pass. The marked test draw is
        // shorter on those limbs. Keep one calibration for the whole job.
        fun drawGoal(stage: Stage, grain:Int = 0) = if (stage == Stage.STRING) SEAT - grain/2 else FULL - grain
        fun spring(grain:Int) = 5f + grain*.25f
        fun window(rank: Int) = 5 - rank/2
        fun settle(rank: Int) = (rank - 3).coerceAtLeast(0)*2
        fun lane(rank: Int) = 13 - rank
        fun drawHint(stage: Stage, x: Int, y: Int, rank: Int = 0, grain:Int = 0): Hint = when {
            abs(x) > lane(rank) -> Hint.FOLLOW
            y > drawGoal(stage,grain) + window(rank) -> Hint.OVER
            y < drawGoal(stage,grain) - window(rank) -> Hint.LIGHT
            else -> Hint.NONE
        }
        fun endpointHint(stage: Stage, side: Int, x: Int, y: Int, left: Int, right: Int, crossbow: Boolean = false, rank: Int = 0, grain:Int = 0): Hint = when (stage) {
            Stage.STOCK, Stage.MOUNT, Stage.LOCK, Stage.TRIGGER -> Fit.forStage(stage)!!.endpoint(x,y)
            Stage.STRING, Stage.TEST -> drawHint(stage, x, y, rank,grain)
            Stage.POINT, Stage.FEATHER -> if (abs(x*side-SEAM) <= 10 && abs(y) <= 7) Hint.NONE else Hint.SHORT
            Stage.SHAPE, Stage.BALANCE -> when {
                x*side < (if (crossbow) 47 else 59) -> Hint.SHORT
                abs(y-edge(stage,x,left,right,crossbow,grain)) > lane(rank) -> Hint.FOLLOW
                else -> Hint.NONE
            }
            else -> Hint.START
        }
        fun edge(stage: Stage, x: Int, left: Int, right: Int, crossbow: Boolean = false, grain:Int = 0): Int {
            if (stage == Stage.POINT || stage == Stage.FEATHER) return 0
            val stiffness = if (x < 0) left else right
            val bend = if (stage == Stage.SHAPE) 8f else 29f - stiffness*spring(grain)
            val t = (abs(x)/(if (crossbow) 58f else 72f)).coerceAtMost(1f)
            return -17 + (bend*t*t).roundToInt()
        }
    }

    fun startService(stringOnly: Boolean) {
        check(refit && cuts==0 && !down)
        stage = if (stringOnly) Stage.STRING else Stage.BALANCE
        side = if (stringOnly) 0 else if (left > right) -1 else 1
        left = if (side == -1) 1 else 0
        right = if (side == 1) 1 else 0
    }

    private var corrected = false

    private fun miss(reason: Hint) {
        if (!corrected && stage == Stage.BALANCE && !skipped && samples >= 4 && backwards <= 14 &&
            (reason == Hint.SHORT || reason == Hint.FOLLOW)) {
            corrected = true
            steady = 0
            hint = Hint.CORRECT
            down = false
            stroke = 0
            pressure = 0
            return
        }
        steady = 0
        hint = reason
        down = false
        stroke = 0
        pressure = 0
        if (reason != Hint.START && reason != Hint.WRONG) quality = (quality-4).coerceAtLeast(0)
    }

    // Save completed work only. A tool that was held must be picked up again.
    fun snapshot() = listOf(stage.ordinal,side,left,right,cuts,quality,tension,balance,if (corrected) 1 else 0)

    fun restore(values:List<Int>):Boolean {
        if (values.size!=9 || cuts!=0 || down) return false
        val next = Stage.entries.getOrNull(values[0]) ?: return false
        val dir = values[1]
        val l = values[2]
        val r = values[3]
        val count = values[4]
        if (l !in 0..5 || r !in 0..5 || minOf(l,r)!=0 || dir !in -1..1 ||
            count !in 1..11 || values.slice(5..7).any { it !in 0..100 } || values[8] !in 0..1) return false
        val base = when (stage) {
            Stage.POINT,Stage.STRING -> 0
            Stage.SHAPE,Stage.STOCK -> 2
            else -> 0
        }
        val lockSteps = if (crossbow && !refit) 2 else 0
        val initial = left + right
        val remaining = l+r
        val expected = when (next) {
            Stage.FEATHER -> if (stage==Stage.POINT && dir==1) 1 else return false
            Stage.SHAPE -> if (stage==Stage.SHAPE && dir==1 && remaining==initial) 1 else return false
            Stage.MOUNT -> if (stage==Stage.STOCK && remaining==initial && dir == -1) 1 else return false
            Stage.BALANCE -> if (stage!=Stage.POINT && remaining in 1..initial &&
                dir==(if (l>r) -1 else 1)) base+initial-remaining else return false
            Stage.LOCK,Stage.TRIGGER -> if (lockSteps==2 && remaining==0 && dir==0)
                base+initial+(if (next==Stage.TRIGGER) 1 else 0) else return false
            Stage.STRING, Stage.TEST -> if (stage!=Stage.POINT && remaining==0 && dir==0)
                base+initial+lockSteps+(if (next==Stage.TEST) 1 else 0) else return false
            else -> return false
        }
        if (count!=expected || next!=Stage.TEST && values[6]!=0) return false
        stage=next;side=dir;left=l;right=r;cuts=count;quality=values[5];tension=values[6];balance=values[7];corrected=values[8]==1
        return true
    }

    val initial = shavings

    fun grab(px: Int, py: Int) {
        if (down || stage == Stage.DONE) return
        val part = fit
        val valid = when {
            part != null -> abs(part.travel(px,py)) <= 10 && part.offset(px,py) <= 10
            drawing -> abs(px) <= 14 && abs(py-REST) <= 8
            fletching -> abs(px*side-68) <= 14 && abs(py) <= 15
            else -> px*side in -5..23 && abs(py-edge(stage, px, left, right, crossbow,grain)) <= 13
        }
        if (!valid) return miss(if (part == null && !drawing && !fletching && px*side < -6) Hint.WRONG else Hint.START)
        down = true
        steady = 0
        age = 0
        peak = 0
        backwards = 0
        deviations = 0
        samples = 0
        visited = 0
        skipped = false
        error = 0
        hint = Hint.NONE
        move(px,py)
    }

    fun move(px: Int, py: Int) {
        if (!down) return
        x = px.coerceIn(-95,95)
        y = py.coerceIn(-60,65)
    }

    // One sample per server tick, independent of packet frequency or mouse polling rate.
    fun tick() {
        if (!down) return
        age++
        val part = fit
        val travel = when {
            part != null -> part.travel(x,y)
            drawing -> y - REST
            fletching -> 68 - x*side
            else -> x*side - 10
        }
        val distance = when {
            part != null -> part.length
            drawing -> drawGoal(stage,grain) - REST
            fletching -> 26
            crossbow -> 43
            else -> 55
        }
        if (stage != Stage.TEST) backwards = max(backwards, peak - travel)
        // Only forward progress contributes to accuracy. Waiting at the tip or
        // retracing a clean section must not erase a mistake earlier in the pass.
        // Allow irregular sampling, but not a single jump over half of the guide.
        // Ignore the part of a pull beyond the mark when measuring coverage.
        if (travel.coerceAtMost(distance) - peak > (distance + 1) / 2) skipped = true
        // Extra movement past the end cannot dilute earlier errors.
        val advancing = travel.coerceAtMost(distance) > peak
        peak = max(peak, travel)
        val offset = when {
            part != null -> part.offset(x,y)
            drawing -> abs(x)
            fletching -> abs(y)
            else -> abs(y - edge(stage,x,left,right,crossbow,grain))
        }
        if (advancing && travel > 2) {
            samples++
            // An endpoint click followed by a long hold is not a stroke.
            visited = visited or (1 shl (travel * 6 / distance).coerceIn(0,5))
            val allowance = when {
                fletching -> 1
                rank >= 4 -> 2
                else -> 3
            }
            error += (offset-allowance).coerceAtLeast(0)
            if (offset > lane(rank)) deviations++
        }
        stroke = (travel * 100 / distance).coerceIn(0,100)
        if (drawing) pressure = travel.coerceIn(0,42)
        if (drawing) steady = if (drawHint(stage,x,y,rank,grain) == Hint.NONE)
            (steady+1).coerceAtMost(settle(rank)) else 0
        if (age > 400) miss(Hint.START)
    }

    // The client can predict the endpoint, but only the server has a history of the stroke.
    private fun pathHint(): Hint {
        if (drawing && peak * 3 < (drawGoal(stage,grain) - REST) * 2) return Hint.RUSHED
        val coverage = (if (drawing || fletching) 3 else 4) + if (rank >= 3) 1 else 0
        if (skipped || age < (if (fletching) 3 else 5) || visited.countOneBits() < coverage) return Hint.RUSHED
        if (drawing && steady < settle(rank)) return Hint.STEADY
        if (deviations > samples/3 || backwards > 14) return Hint.FOLLOW
        if (fletching && stroke < 60 || !drawing && !fletching && stroke < 85) return Hint.SHORT
        return Hint.NONE
    }

    val pathReady get() = down && pathHint() == Hint.NONE

    // Only project a valid endpoint. Invalid strokes still use the original
    // retry rules. Neither hovering nor pausing commits the projected score.
    val projectedQuality: Int get() {
        if (!pathReady || endpointHint(stage,side,x,y,left,right,crossbow,rank,grain)!=Hint.NONE) return quality
        val test = if (stage == Stage.TEST) abs(y-drawGoal(stage,grain))*3 else 0
        return (quality-loss(x,y)-test).coerceAtLeast(0)
    }

    private fun loss(px: Int, py: Int): Int {
        // Score the working stroke separately from the final seating. Holding
        // at the mark cannot dilute crooked travel or erase an overshoot.
        val travelLoss = when {
            fletching -> (error*3+samples/2)/samples
            rank >= 6 -> (error*3+samples/2)/samples
            rank == 4 && fit!=null -> (error+samples/2)/samples
            rank == 4 -> (error*3+samples)/(samples*2)
            rank >= 2 -> (error*2+samples/2)/samples
            else -> error*2/samples
        }
        val seat = when {
            fletching -> (abs(px*side-SEAM)-1).coerceAtLeast(0) +
                (abs(py)-1).coerceAtLeast(0) + (peak-27).coerceAtLeast(0)
            drawing && rank>=2 -> (abs(px)-centerRoom(rank)).coerceAtLeast(0) +
                (peak-(drawGoal(stage,grain)-REST)-window(rank)).coerceAtLeast(0)
            else -> 0
        }
        return (travelLoss+seat+(backwards-4).coerceAtLeast(0)).coerceAtMost(16)
    }

    fun release(px: Int, py: Int) {
        if (!down) return
        down = false
        val endpoint = endpointHint(stage, side, px, py, left, right, crossbow,rank,grain)
        if (drawing && endpoint != Hint.NONE) return miss(endpoint)
        val path = pathHint()
        if (path != Hint.NONE) return miss(path)
        if (endpoint != Hint.NONE) return miss(endpoint)
        steady = 0
        cuts++
        val penalty = loss(px,py)
        quality = (quality - penalty).coerceAtLeast(0)
        when (stage) {
            Stage.STOCK -> stage = Stage.MOUNT
            Stage.MOUNT -> {
                side = if (left > right) -1 else 1
                stage = Stage.BALANCE
            }
            Stage.LOCK -> stage = Stage.TRIGGER
            Stage.TRIGGER -> stage = Stage.STRING
            Stage.SHAPE -> if (side == -1) side = 1 else {
                stage = Stage.BALANCE
                side = if (left > right) -1 else 1
            }
            Stage.BALANCE -> {
                if (side < 0) left-- else right--
                if (left == right) {
                    balance = quality
                    stage = if (crossbow && !refit) Stage.LOCK else Stage.STRING
                    side = 0
                }
            }
            Stage.STRING -> {
                tension = (100-abs(py-drawGoal(stage,grain))*9-penalty).coerceAtLeast(0)
                stage = Stage.TEST
            }
            Stage.TEST -> {
                quality = (quality-abs(py-drawGoal(stage,grain))*3).coerceAtLeast(0)
                stage = Stage.DONE
            }
            Stage.POINT -> { stage = Stage.FEATHER; side = 1 }
            Stage.FEATHER -> stage = Stage.DONE
            else -> return
        }
        pressure = 0
        stroke = 0
        hint = Hint.NONE
    }
}

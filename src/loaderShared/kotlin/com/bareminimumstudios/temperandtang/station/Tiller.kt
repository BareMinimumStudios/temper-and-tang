package com.bareminimumstudios.temperandtang.station

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** Board coordinates in tenths of a model pixel. X increases right, Y towards the player. */
internal class Tiller(arrows: Boolean, stiffSide: Int, shavings: Int, val crossbow: Boolean = false, val refit: Boolean = false) {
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
    enum class Hint { NONE, START, FOLLOW, SHORT, RUSHED, OVER, LIGHT, WRONG }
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
    var quality = 100
        private set
    var tension = 0
        private set
    var balance = 100
        private set

    private var down = false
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
        const val REST = 12
        const val SEAT = 26
        const val FULL = 41
        fun drawGoal(stage: Stage) = if (stage == Stage.STRING) SEAT else FULL
        fun drawHint(stage: Stage, x: Int, y: Int): Hint = when {
            abs(x) > 13 -> Hint.FOLLOW
            y > drawGoal(stage) + 5 -> Hint.OVER
            y < drawGoal(stage) - 5 -> Hint.LIGHT
            else -> Hint.NONE
        }
        fun endpointHint(stage: Stage, side: Int, x: Int, y: Int, left: Int, right: Int, crossbow: Boolean = false): Hint = when (stage) {
            Stage.STOCK, Stage.MOUNT, Stage.LOCK, Stage.TRIGGER -> Fit.forStage(stage)!!.endpoint(x,y)
            Stage.STRING, Stage.TEST -> drawHint(stage, x, y)
            Stage.POINT, Stage.FEATHER -> if (abs(x*side-42) <= 10 && abs(y) <= 7) Hint.NONE else Hint.SHORT
            Stage.SHAPE, Stage.BALANCE -> when {
                x*side < (if (crossbow) 47 else 59) -> Hint.SHORT
                abs(y-edge(stage,x,left,right,crossbow)) > 13 -> Hint.FOLLOW
                else -> Hint.NONE
            }
            else -> Hint.START
        }
        fun edge(stage: Stage, x: Int, left: Int, right: Int, crossbow: Boolean = false): Int {
            if (stage == Stage.POINT || stage == Stage.FEATHER) return 0
            val stiffness = if (x < 0) left else right
            val bend = if (stage == Stage.SHAPE) 8 else 29 - stiffness*5
            val t = (abs(x)/(if (crossbow) 58f else 72f)).coerceAtMost(1f)
            return -17 + (bend*t*t).roundToInt()
        }
    }

    private fun miss(reason: Hint) {
        hint = reason
        down = false
        stroke = 0
        pressure = 0
        if (reason != Hint.START && reason != Hint.WRONG) quality = (quality-4).coerceAtLeast(0)
    }

    fun grab(px: Int, py: Int) {
        if (down || stage == Stage.DONE) return
        val part = fit
        val valid = when {
            part != null -> abs(part.travel(px,py)) <= 10 && part.offset(px,py) <= 10
            drawing -> abs(px) <= 14 && abs(py-REST) <= 8
            fletching -> abs(px*side-68) <= 14 && abs(py) <= 15
            else -> px*side in -5..23 && abs(py-edge(stage, px, left, right, crossbow)) <= 13
        }
        if (!valid) return miss(if (part == null && !drawing && !fletching && px*side < -6) Hint.WRONG else Hint.START)
        down = true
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
            drawing -> drawGoal(stage) - REST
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
            else -> abs(y - edge(stage,x,left,right,crossbow))
        }
        if (advancing && travel > 2) {
            samples++
            // An endpoint click followed by a long hold is not a stroke.
            visited = visited or (1 shl (travel * 6 / distance).coerceIn(0,5))
            error += (offset-3).coerceAtLeast(0)
            if (offset > 13) deviations++
        }
        stroke = (travel * 100 / distance).coerceIn(0,100)
        if (drawing) pressure = travel.coerceIn(0,42)
        if (age > 400) miss(Hint.START)
    }

    // The client can predict the endpoint, but only the server has a history of the stroke.
    private fun pathHint(): Hint {
        if (drawing && peak * 3 < (drawGoal(stage) - REST) * 2) return Hint.RUSHED
        val coverage = if (drawing || fletching) 3 else 4
        if (skipped || age < (if (fletching) 3 else 5) || visited.countOneBits() < coverage) return Hint.RUSHED
        if (deviations > samples/3 || backwards > 14) return Hint.FOLLOW
        if (fletching && stroke < 60 || !drawing && !fletching && stroke < 85) return Hint.SHORT
        return Hint.NONE
    }

    val pathReady get() = down && pathHint() == Hint.NONE

    fun release(px: Int, py: Int) {
        if (!down) return
        down = false
        val endpoint = endpointHint(stage, side, px, py, left, right, crossbow)
        if (drawing && endpoint != Hint.NONE) return miss(endpoint)
        val path = pathHint()
        if (path != Hint.NONE) return miss(path)
        if (endpoint != Hint.NONE) return miss(endpoint)
        cuts++
        val penalty = ((error*2/samples) + (backwards-4).coerceAtLeast(0)).coerceAtMost(16)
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
                tension = (100-abs(py-SEAT)*9-penalty).coerceAtLeast(0)
                stage = Stage.TEST
            }
            Stage.TEST -> {
                quality = (quality-abs(py-FULL)*3).coerceAtLeast(0)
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

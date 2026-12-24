package com.bareminimumstudios.temperandtang.client

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.pow
import com.bareminimumstudios.temperandtang.smithing.WorkshopMotion as Motion

/** Coordinates are relative to the anvil. Only the tool travels during a beat. */
internal class DrawingStroke {
    var setDown = 0f
    var sinceImpact = 10f
    var reveal = 0f
    var heldProgress = 0
    var heldCount = 6
    var heldTarget = ""
    var heldHeat = 0f
    var travel = 0f
    var arc = 0f
    var lastStrike = false
    private var active = false
    var sideOffset = 0f
    private var from = 0f
    private var to = 0f
    fun start() {
        from = sideOffset
        // The smith works out from the center on alternating passes.
        val span = when (heldProgress) {
            0 -> 0f
            1 -> .54f
            else -> 1.05f
        }
        to = if (heldProgress % 2 == 0) -span else span
    }
    fun frame(dt: Float, working: Boolean, ready: Boolean, swinging: Boolean, clock: Float) {
        if (!working && !ready && !swinging) {
            setDown = 0f
            heldHeat = 0f
            sinceImpact = 10f
            heldProgress = 0
            heldTarget = ""
            sideOffset = 0f
            active = false
            lastStrike = false
        }
        if (working || swinging) active = true
        if (active) setDown = (setDown + dt / .32f).coerceAtMost(1f)
        if (swinging) {
            sideOffset = from + (to - from) * Motion.ease(clock/.13f)
            if (clock < Motion.IMPACT) setDown = max(setDown, Motion.ease(clock/.135f))
        }
        sinceImpact += dt
        if (!ready) lastStrike = false
        reveal = if (ready && lastStrike) Motion.ease((sinceImpact - .21f) / .36f) else 0f
        travel = Motion.ease(setDown)
        arc = 4f * travel * (1f - travel)
    }
    fun contact(terminal: Boolean) {
        sinceImpact = 0f
        lastStrike = terminal
        reveal = 0f
    }
    val hold get() = lastStrike && sinceImpact < .58f
    val bloom get() = 1f - Motion.ease(sinceImpact / .46f)
    val press get() = sin(PI.toFloat() * (sinceImpact / .14f).coerceIn(0f,1f))
    fun angle(seconds: Float, striking: Boolean, start: Float = -42f, rest: Float = -42f): Float {
        if (!striking) return -42f - (1f-travel)*24f
        return when {
            seconds < .046f -> start - 12f * Motion.ease(seconds/.046f)
            seconds < Motion.IMPACT -> {
                val t = (seconds - .046f) / (Motion.IMPACT - .046f)
                (start - 12f) * (1f - t*t*(1.55f-.55f*t))
            }
            seconds < .165f -> 0f
            else -> {
                val t = ((seconds - .165f)/(Motion.SWING - .165f)).coerceIn(0f,1f)
                val pull = 1f - (1f-t).pow(3)
                rest*pull - 8f*sin(PI.toFloat()*t).pow(2)
            }
        }
    }
}

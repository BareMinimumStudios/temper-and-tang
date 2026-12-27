package com.bareminimumstudios.temperandtang.smithing

import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.sqrt

/** Both the cursor and the painted marker use the same circular scale. */
object DopMotion {
    const val RADIUS = 4.465f
    const val SCALE = 1.6f
    const val LIMIT = 38f

    // A vertical screen line crosses the tilted wheel in a straight line u = b + m*v.
    // Intersect it with the upper arc so steering only depends on horizontal mouse travel.
    fun steering(u: Float, v: Float, m: Float): Float {
        val b = (u - m * v) / RADIUS
        val angle = atan(m) + asin((b / sqrt(1f + m * m)).coerceIn(-1f, 1f))
        return (angle * (180f / 3.1415927f) / SCALE).coerceIn(-LIMIT, LIMIT)
    }

    private fun ease(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    fun goal(section: Int, step: Int, grain: Int, resistance: Int, progress: Float): Float {
        val start = when (section) { 0 -> -26f; 1 -> -9f; 2 -> 11f; else -> 25f }
        val travel = (if (section == 0 || section == 2) 1 else -1) * (13f + 1.4f * step)
        val profile = (grain shr (step * 3)) and 7
        // A slow sweep, one short change of pressure, then a steady exit for lifting.
        val center = .34f + (profile and 3) * .092f
        val width = .215f - resistance * .008f
        val strength = (2.2f + .52f * resistance + .16f * step) * (if (profile < 4) 1 else -1)
        val burst = ease((progress - center + width) / width) - ease((progress - center) / width)
        // Change the pace, not the endpoint. The two sides of this ease have zero
        // slope at their joins. Always leave the last 14% quiet for the lift.
        val t = ((progress - .06f) / .80f).coerceIn(0f,1f)
        val weight = resistance.coerceIn(0,4) / 4f
        val catch = if ((profile and 1)==0) .29f else .68f
        val pressure = ease((t-catch+.21f)/.21f) - ease((t-catch)/.21f)
        val change = if (profile and 2 == 0) 1f else -1f
        val sweep = t + change * weight * .041f * pressure
        return start + travel * ease(sweep) + strength * burst
    }
}

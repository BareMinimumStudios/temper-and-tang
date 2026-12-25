package com.bareminimumstudios.temperandtang.smithing

import kotlin.math.*
import kotlin.test.*

class WorkshopMovementTest {
    @Test fun cursorIntersectsPaintedArcAcrossCameraAngles() {
        for (degree in -38..38) for (slope in listOf(-.3f, 0f, .3f)) {
            val radians = degree * DopMotion.SCALE * PI.toFloat() / 180f
            val x = DopMotion.RADIUS * sin(radians)
            val y = DopMotion.RADIUS * cos(radians)
            for (offset in listOf(-2f, 0f, 3f)) {
                assertEquals(degree.toFloat(), DopMotion.steering(x + slope * offset, y + offset, slope), .001f)
            }
        }
    }

    @Test fun cutsStayReachableWithTimeToLift() {
        for (face in 0..3) for (step in 0..3) for (hardness in 0..4) {
            val midpoints = mutableSetOf<Float>()
            for (profile in 0..7) {
                fun at(t: Float) = DopMotion.goal(face, step, profile shl (3 * step), hardness, t)
                assertEquals(at(0f), at(.05f))
                assertEquals(at(1f), at(.87f))
                midpoints.add(at(.5f))
                val ticks = 29 + 2 * hardness - 2 * step
                var fastest = 0f
                for (tick in 1..ticks) {
                    val angle = at(tick.toFloat() / ticks)
                    assertTrue(abs(angle) <= DopMotion.LIMIT)
                    fastest = maxOf(fastest, abs(angle - at((tick - 1f) / ticks)))
                }
                assertTrue(fastest < 2.6f)
            }
            assertTrue(midpoints.size >= 4)
        }
    }

    @Test fun burstsHaveARecoveryBeatThenCanReturn() {
        val work = HammerWork(9, 16, 3, 5) { 0 }.configureRhythm(100, 100, 10, 1, 8)
        work.arm(0)
        assertEquals(3, work.phraseSize)
        repeat(2) { work.strike(work.target) }
        val last = work.target
        work.strike(last)
        assertEquals(1, work.phraseSize)
        assertTrue(work.target - last >= 19)
        work.strike(work.target)
        assertEquals(3, work.phraseSize)
    }
}

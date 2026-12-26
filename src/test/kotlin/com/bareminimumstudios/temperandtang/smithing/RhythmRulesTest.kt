package com.bareminimumstudios.temperandtang.smithing
import kotlin.test.*
class RhythmRulesTest {
    @Test fun armorReforgeNeverCostsMoreThanTheStrikeLimit() {
        assertEquals(6, CraftRules.reforgeStrikes(6, false))
        assertEquals(8, CraftRules.reforgeStrikes(6, true))
        for (base in 38..40) assertEquals(40, CraftRules.reforgeStrikes(base, true))
    }

    @Test fun oneTapSelectsTheFaceUntilThePlayerSwitches() {
        val job = HammerWork(3, 22, 3, 0) { 0 }.withFaces(true)
        job.arm(0)
        job.aimAt(-1)
        // Aiming before green does not spend a blow or require a held key.
        job.tick(job.target - 2)
        assertEquals(0, job.hits)
        assertEquals(1.0, job.strike(job.target))
        assertEquals(1, job.face)
        assertEquals(-1, job.aim)
        job.aimAt(1)
        job.tick(job.target - 2)
        assertEquals(1.0, job.strike(job.target))
    }

    @Test fun wrongSideCannotImproveAPoorlyTimedStrike() {
        val work = HammerWork(2, 22, 3, 0) { 0 }.withFaces(true)
        work.arm(0)
        work.aimAt(-work.face)
        assertEquals(.10, work.strike(work.target - 7))
    }

    @Test fun directionalBurst() {
        val work = HammerWork(4, 22, 3, 0) { 0 }.withFaces(true).configureRhythm(100, 100, 12, 1, 8)
        work.arm(0)
        assertEquals(-1, work.face)
        work.aimAt(1)
        assertEquals(.25, work.strike(work.target))
        work.aimAt(-1)
        repeat(2) { assertEquals(1.0, work.strike(work.target)) }
        assertEquals(1, work.face)
        work.aimAt(1)
        assertEquals(1.0, work.strike(work.target))
        assertTrue(work.ready && work.accuracy < .95)
    }

    @Test fun `hard materials demand tighter faster strikes`() {
        val bronze=RhythmRules.profile(ForgeMaterial.BRONZE,20,3,3)
        val iron=RhythmRules.profile(ForgeMaterial.IRON,20,3,3)
        val steel=RhythmRules.profile(ForgeMaterial.STEEL,20,3,3)
        val diamond=RhythmRules.profile(ForgeMaterial.DIAMOND,20,3,3)
        assertTrue(bronze.period>iron.period && iron.period>steel.period && steel.period>diamond.period)
        assertTrue(bronze.perfect>iron.perfect && diamond.window<=iron.window)
        assertTrue(bronze.doubles<steel.doubles && steel.doubles<diamond.doubles)
        assertEquals(24f*iron.perfect/iron.period,RhythmRules.bandWidth(iron.period,iron.perfect))
    }
    @Test fun `double and triple notes remain fixed after early input`() {
        val work=HammerWork(6,24,3,0){0}.configureRhythm(100,100,12,1,8)
        work.arm(100)
        assertEquals(3,work.phraseSize)
        val first=work.target
        work.strike(first-1)
        assertEquals(first+12,work.target)
        assertEquals(2,work.phraseStep)
        assertNull(work.strike(first+6))
        work.strike(first+12)
        assertEquals(first+24,work.target)
        assertEquals(2,work.combo)
        work.strike(first+24)
        assertTrue(work.target>=first+48)
    }
    @Test fun `expired burst notes recover and preparation has no penalty`() {
        val work=HammerWork(5,20,3,0){0}.configureRhythm(100,100,12,1,8)
        work.arm(0);work.tick(1000)
        assertEquals(0,work.misses)
        work.strike(work.target)
        val target=work.target
        work.tick(target+7)
        assertEquals(1,work.misses)
        assertEquals(0,work.combo)
        assertEquals(target+12,work.target)
        assertEquals(1.0,work.strike(work.target))
    }
}

package com.bareminimumstudios.temperandtang.smithing
import java.util.Random
import kotlin.test.*
class CraftRulesTest {
    @Test fun interruptedBurstPreservesScorePenaltiesSidesAndBothCooldowns() {
        fun start(now:Long,count:Int=8)=HammerWork(count,24,4,3){0}.withFaces(true)
            .configureRhythm(100,100,10,2,8).also { it.arm(now) }
        val first=start(100)
        first.aimAt(first.face)
        val hit=first.target
        assertEquals(1.0,first.strike(hit,8,hit+2))
        val saved=first.pause(hit+3)
        val second=start(900)
        assertTrue(second.resume(saved,900))
        assertEquals(saved,second.pause(904))
        assertEquals(2,second.phraseStep)
        assertEquals(3,second.phraseSize)
        assertNull(second.strike(911,8,915))
        assertNull(second.strike(916,8,920))
        assertNull(second.strike(917,8,918))
        second.aimAt(-second.face)
        assertEquals(.25,second.strike(second.target))
        assertTrue(second.tick(second.target+18))
        val late=second.pause(second.target+4)
        assertTrue(late.misses>0)
        val third=start(1500)
        assertTrue(third.resume(late,1500))
        assertEquals(late,third.pause(1512))
        assertEquals(second.accuracy,third.accuracy)
        assertEquals(1508L,third.target)
        assertFalse(third.resume(saved,1500))
        assertFalse(start(0,9).resume(saved,0))
        assertFalse(start(0).resume(saved.copy(points=Double.NaN),0))
        assertFalse(start(0).resume(saved.copy(index=3),0))
    }

    @Test fun `quality is randomized but accuracy and mastery dominate its distribution`() {
        val rng=Random(144L)
        var poor=0.0;var good=0.0;var master=0.0;var masterworks=0
        repeat(20000) {
            val roll=rng.nextDouble()
            val p=CraftRules.roll(0.1,0,roll);val g=CraftRules.roll(0.95,0,roll);val m=CraftRules.roll(0.95,20,roll)
            assertTrue(p.grade.ordinal<=1);assertTrue(g.grade.ordinal<=m.grade.ordinal)
            poor+=p.grade.ordinal;good+=g.grade.ordinal;master+=m.grade.ordinal
            if(m.grade==CraftGrade.MASTERWORK)masterworks++
        }
        assertTrue(poor<good && good<master);assertTrue(masterworks in 100..10000)
        assertEquals(CraftGrade.ROUGH,CraftRules.roll(Double.NaN,0,Double.NaN).grade)
    }
    @Test fun `five ordered grades keep rough usable and masterwork requires strong workmanship`() {
        assertEquals(5,CraftGrade.entries.size)
        assertEquals(CraftGrade.MASTERWORK,CraftGrade.parse("EXCEPTIONAL"))
        assertNull(CraftGrade.parse("unknown"))
        for((low,high) in CraftGrade.entries.zipWithNext()) {
            assertTrue(low.durability<high.durability && low.damage<high.damage)
            assertTrue(low.speed<high.speed && low.mining<high.mining)
        }
        assertTrue(CraftGrade.ROUGH.durability>=-.25 && CraftGrade.ROUGH.damage>=-.15)
        repeat(101) {i->assertTrue(CraftRules.roll(.70,20,i/100.0).grade!=CraftGrade.MASTERWORK)}
        assertTrue(CraftRules.roll(1.0,20,.99).grade==CraftGrade.MASTERWORK)
    }
    @Test fun `missed and spammed strikes cannot produce free progress or perfect quality`() {
        val work=HammerWork(3,20,3,4){0}
        work.arm(100);val first=work.target
        assertEquals(1.0,work.strike(first));assertNull(work.strike(first));assertNull(work.strike(first-1))
        assertTrue(work.tick(work.target+30));assertEquals(1,work.hits);assertEquals(1,work.misses)
        assertEquals(1.0,work.strike(work.target));assertEquals(1.0,work.strike(work.target))
        assertTrue(work.ready);assertEquals(0.75,work.accuracy);assertNull(work.strike(work.target+100))
    }
    @Test fun `waiting before the first blow is free and custom cooldowns leave reachable targets`() {
        val work=HammerWork(3,16,3,0){0}
        work.arm(100)
        repeat(4) {work.tick(work.target+30)}
        assertEquals(0,work.misses)
        val first=work.target
        assertEquals(1.0,work.strike(first,40))
        assertTrue(work.target-first>=40)
        assertNull(work.strike(first+39,40))
        assertEquals(1.0,work.strike(work.target,40))
    }
    @Test fun `mastery grows with successful work and reforging gives less experience`() {
        assertEquals(0,CraftRules.level(0));assertEquals(1,CraftRules.level(25));assertEquals(20,CraftRules.level(Long.MAX_VALUE))
        assertTrue(CraftRules.earnedXp(1.0,false)>CraftRules.earnedXp(1.0,true))
    }
    @Test fun `training and luck respect skill floors and ceilings even at config limits`() {
        for (luck in listOf(0.0, 0.5, 1.0)) for (level in 0..20) {
            var previous = CraftGrade.ROUGH
            for (percent in 0..100) {
                val grade = CraftRules.roll(percent / 100.0, level, luck, .35, .20).grade
                assertTrue(grade >= previous)
                if (percent < 30) assertEquals(CraftGrade.ROUGH, grade)
                if (percent < 92) assertTrue(grade < CraftGrade.MASTERWORK)
                if (percent >= 95) assertTrue(grade >= CraftGrade.SUPERIOR)
                previous = grade
            }
        }
        assertEquals(CraftGrade.ROUGH, CraftRules.roll(.1, 20, 1.0, Double.NaN, Double.NaN).grade)
        assertEquals(CraftGrade.MASTERWORK, CraftRules.roll(1.0, 0, .0, .0, .0).grade)
    }

    @Test fun `masterwork odds grow with training and accuracy without rewarding spam`() {
        fun count(skill: Double, level: Int) = (0 until 1000).count {
            CraftRules.roll(skill, level, (it + .5) / 1000).grade == CraftGrade.MASTERWORK
        }
        assertEquals(100, count(1.0, 0))
        assertEquals(350, count(.95, 20))
        assertEquals(600, count(1.0, 20))
        assertEquals(0, count(6.0 / 7.0, 20))
        assertEquals(0, CraftRules.earnedXp(0.0, false))
        assertEquals(1, CraftRules.earnedXp(.10, false))
        assertEquals(0, CraftRules.earnedXp(.10, true))
        assertEquals(30, CraftRules.earnedXp(1.0, false))
        assertEquals(5, CraftRules.earnedXp(1.0, true))
    }
}

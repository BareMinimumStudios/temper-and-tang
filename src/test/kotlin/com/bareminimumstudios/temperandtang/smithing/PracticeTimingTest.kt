package com.bareminimumstudios.temperandtang.smithing

import kotlin.test.*
import java.util.Random

class PracticeTimingTest {
    @Test fun materialCuesHaveRoomForImperfectInputs() {
        for(material in ForgeMaterial.entries) {
            val p=RhythmRules.profile(material,20,3,6)
            val random=Random(943)
            var repeats=0
            var changes=0
            var clears=0
            repeat(300) {
                val work=HammerWork(6+p.extraStrikes,p.period,p.window,p.jitter,random::nextInt)
                    .withFaces(true).configureRhythm(p.doubles,p.triples,p.gap,p.perfect,8)
                work.arm(200)
                var last=200L
                var side=0
                while(!work.ready) {
                    val target=work.target
                    if(work.face!=side) {
                        assertTrue(target-last>=16)
                        changes++
                    } else if(work.phraseStep==1) repeats++
                    else assertTrue(target-last>=9)
                    side=work.face
                    work.aimAt(side)
                    // Vary the tap by up to two ticks. Round trip is 100ms.
                    val offset=random.nextInt(3)-random.nextInt(3)
                    val arrival=target+offset+RhythmLatency.ticks(100,3,20f)
                    val score=work.strike(RhythmLatency.evaluationTick(arrival,100,3,20f),8,arrival)
                    if(score==null) {
                        assertNotNull(work.strike(arrival+2,8,arrival+4))
                    }
                    last=if(score==null)arrival+2 else target+offset
                }
                if(work.accuracy>=.95)clears++
            }
            assertTrue(changes>0 && repeats>0)
            assertTrue(clears>10)
            println("PRACTICE $material $clears/300 at 95%")
        }
    }

    @Test fun windowLeavesTimeToLift() {
        for(metal in ForgeMaterial.entries) {
            val profile=QuenchTiming.forMetal(metal,40,true)
            assertTrue(profile.lift.count()>=8 && profile.duration-profile.lift.last>=8)
            assertEquals(40,QuenchTiming.forMetal(metal,40,false).duration)
            assertTrue(QuenchTiming.forMetal(metal,10,true).lift.isEmpty())
        }
    }
}

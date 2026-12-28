package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.smithing.BowyerProgress.Work
import kotlin.test.*

class BowyerProgressTest {
    @Test fun fittingRewardsStayNearTheTrainingLevel() {
        fun earn(level: Int, xp: Int, quality: Int = 100, creative: Boolean = false) =
            BowyerProgress.fittingAward(level, quality, xp, creative)
        assertEquals(0, earn(2,9))
        assertEquals(1, earn(2,10,70))
        assertEquals(2, earn(2,10))
        assertEquals(1, earn(2,20))
        assertEquals(0, earn(2,30))
        assertEquals(0, earn(9,80,100,true))
        assertEquals(1, earn(9,89))
        assertEquals(0, earn(10,90))
    }

    @Test fun trainingStopsAtItsCap() {
        fun earn(job: Work, xp: Int, sets: Int = 4, grade: Int = 85) =
            BowyerProgress.award(job, grade, xp, sets, false)
        assertEquals(0, earn(Work.ARROWS, 0, 3))
        assertEquals(1, earn(Work.ARROWS, 19, 16))
        assertEquals(0, earn(Work.ARROWS, 20))
        assertEquals(1, earn(Work.REFINE, 39))
        assertEquals(0, earn(Work.REFINE, 40))
        assertEquals(0, earn(Work.BOW, 40, grade = 84))
        assertEquals(1, earn(Work.BOW, 40))
        assertEquals(0, earn(Work.CROSSBOW, 60))
        assertEquals(0, earn(Work.BOW, 60))
        assertEquals(1, BowyerProgress.award(Work.BOW, 85, 60, 4, false, 5))
        assertEquals(2, BowyerProgress.award(Work.CROSSBOW, 95, 60, 4, false, 7))
        assertEquals(1, BowyerProgress.award(Work.BOW, 100, 59, 4, false, 3))
        assertEquals(1, BowyerProgress.award(Work.CROSSBOW, 100, 89, 4, false, 7))
        for (job in Work.entries) {
            assertEquals(0, earn(job, 90))
            assertEquals(0, earn(job, 0, grade = 59))
            assertEquals(0, BowyerProgress.award(job, 100, 0, 16, true))
        }
    }

    @Test fun skillAndBuildQualityAreSeparate() {
        assertEquals(1, BowyerProgress.level(0))
        assertEquals(10, BowyerProgress.level(90))
        assertEquals(.4, BowyerProgress.power(1, false))
        assertEquals(1.0, BowyerProgress.power(10, false))
        for (level in 1..10) {
            assertTrue(BowyerProgress.power(level, true) < BowyerProgress.power(level, false))
        }
    }
}

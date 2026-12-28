package com.bareminimumstudios.temperandtang.smithing

import kotlin.test.*

class JewelryTrainingTest {
    @Test fun basicRingsCannotUnlockMasterwork() {
        var p = JewelryTraining.read(null)
        repeat(500) { p = p.set(5, 0, true) }
        assertEquals(40, p.xp)
        repeat(500) { p = p.set(5, 1, true) }
        assertEquals(80, p.xp)
        assertEquals(p, JewelryTraining.read(p.encoded))
        repeat(10) { p = p.set(3, 1, false) }
        assertEquals(80, p.xp)
        repeat(10) { p = JewelryTraining.read(p.set(4, 1, false).encoded) }
        assertEquals(10, p.level)
        assertEquals(p, p.set(5, 2, true))
    }

    @Test fun oldProgressIsCreditedAndAdvancedSharesPersist() {
        for (xp in 0..90) {
            val p = JewelryTraining.read(xp.toString())
            assertEquals(xp, p.xp)
            assertEquals(p, JewelryTraining.read(p.encoded))
        }
        assertEquals(5, JewelryTraining.read("80").necklaces)
        assertEquals(0, JewelryTraining.read("80.10").necklaces)
        assertEquals(9, JewelryTraining.read("89.0").rings)
        var p = JewelryTraining.read(null)
        repeat(55) { i ->
            assertTrue(p.level < 10)
            p = p.set(5, if (p.level < 5) 0 else 1, i >= 45)
        }
        assertEquals(10, p.level)
    }

    @Test fun cuttingRequiresMoreDifficultWork() {
        assertEquals(0, JewelryTraining.cuttingGain(0, 1, 4))
        assertEquals(1, JewelryTraining.cuttingGain(39, 5, 4))
        assertEquals(0, JewelryTraining.cuttingGain(40, 5, 0))
        assertEquals(0, JewelryTraining.cuttingGain(70, 5, 1))
        assertEquals(0, JewelryTraining.cuttingGain(70, 3, 4))
        assertEquals(1, JewelryTraining.cuttingGain(70, 4, 2))
        assertEquals(3, JewelryTraining.cuttingGain(70, 5, 4))
        assertEquals(1, JewelryTraining.cuttingGain(89, 5, 4))
        assertEquals(0, JewelryTraining.cuttingGain(90, 5, 4))
    }

    @Test fun tradeTrainingRequiresSkilledWork() {
        assertEquals(0, CraftRules.trainingXp(5, 1.0, 5, true))
        assertEquals(0, CraftRules.trainingXp(12, .49, 5))
        assertEquals(9, CraftRules.trainingXp(12, .50, 5))
        assertEquals(0, CraftRules.trainingXp(20, .69, 10))
        assertEquals(15, CraftRules.trainingXp(20, .70, 10))
        assertEquals(30, CraftRules.trainingXp(30, 1.0, 20))
    }
}

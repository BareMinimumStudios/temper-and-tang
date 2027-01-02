package com.bareminimumstudios.temperandtang.smithing
import kotlin.test.*
class FinishRulesTest {
    @Test fun starterRequirementsAndRework() {
        val starters = Finish.entries.map { FinishStep(it, 1) }.filter { it.starter }
        assertEquals(setOf(Finish.TEMPERED, Finish.KEEN, Finish.WEIGHTED, Finish.LIGHTENED,
            Finish.PLATED, Finish.CUSHIONED), starters.map { it.finish }.toSet())
        for (step in starters) {
            assertEquals(0, step.level)
            assertNull(step.quality)
            assertFalse(step.beats(.449, null))
            assertTrue(step.beats(.45, null))
            assertFalse(step.beats(.7, .7))
            assertFalse(step.beats(.6, .7))
            assertFalse(step.beats(Double.NaN, .7))
            assertTrue(step.beats(.701, .7))
            if (step.finish.ranks > 1) {
                val next = FinishStep(step.finish, 2)
                assertFalse(next.starter)
                assertTrue(next.level > 0 && next.accuracy > step.accuracy)
            }
        }
    }

    @Test fun starterBonuses() {
        fun first(finish: Finish) = FinishRules.effect(FinishStep(finish, 1))
        assertEquals(.08, first(Finish.TEMPERED).durability, .00001)
        assertEquals(FinishEffect(damage = .03), first(Finish.KEEN))
        assertEquals(FinishEffect(damage = .05, speed = -.03), first(Finish.WEIGHTED))
        assertEquals(.04, first(Finish.LIGHTENED).speed, .00001)
        assertEquals(0.0, first(Finish.LIGHTENED).durability, .00001)
        assertEquals(.06, FinishRules.effect(FinishStep(Finish.KEEN, 1), FinishBalance(keenDamage = .1)).damage)
    }

    @Test fun `advanced fittings require progressively better work`() {
        for (finish in listOf(Finish.INSULATED_SOLES, Finish.REINFORCED_TREADS, Finish.REBOUND_HEAD, Finish.RATCHET_LOCK)) {
            assertTrue(finish.specialized)
            assertEquals(FinishSlot.FITTINGS, finish.slot)
            val steps = (1..finish.ranks).map { FinishStep(finish, it) }
            assertEquals(if (finish == Finish.INSULATED_SOLES) listOf(5, 10) else listOf(2, 5, 10), steps.map { it.level })
            assertEquals(if (finish == Finish.INSULATED_SOLES) listOf(80, 95) else listOf(65, 80, 95), steps.map { it.accuracy })
            if (finish == Finish.RATCHET_LOCK) assertEquals(listOf(60, 75, 90), steps.map { it.bowQuality })
        }
    }

    @Test fun `finishes are sidegrades with bounded durability`() {
        assertEquals(115, FinishRules.maximumDurability(100, FinishRules.effect(Finish.TEMPERED)))
        val keen = FinishRules.effect(Finish.KEEN)
        assertTrue(keen.damage > 0.0 && keen.durability < 0.0)
        assertEquals(90, FinishRules.maximumDurability(100, keen))
        assertEquals(1, FinishRules.maximumDurability(0, FinishEffect(durability = -10.0)))
    }
    @Test fun `nonfinite and excessive settings cannot create infinite stats`() {
        val e = FinishRules.effect(Finish.KEEN, FinishBalance(keenDamage = Double.NaN, keenDurabilityCost = 8.0))
        assertEquals(0.0, e.damage)
        assertEquals(-1.0, e.durability)
        assertEquals(1, FinishRules.maximumDurability(10, e))
    }
    @Test fun `unknown serialized finishes do not silently become a valid finish`() {
        assertNull(Finish.fromKey("unknown"))
        Finish.entries.forEach { assertEquals(it, Finish.fromKey(it.key)) }
    }
}

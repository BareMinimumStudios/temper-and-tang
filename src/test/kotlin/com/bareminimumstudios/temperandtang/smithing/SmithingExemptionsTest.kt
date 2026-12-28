package com.bareminimumstudios.temperandtang.smithing

import kotlin.test.*

class SmithingExemptionsTest {
    @Test fun emptyByDefaultAndExactByOutput() {
        val pick = "minecraft:iron_pickaxe"
        assertFalse(pick in SmithingExemptions.parse(" , "))
        val rules = SmithingExemptions.parse(" $pick, tools:gear/blade, $pick, ")
        assertTrue(pick in rules)
        assertTrue("tools:gear/blade" in rules)
        assertFalse("minecraft:iron_pickaxe_head" in rules)
        assertFalse("other:iron_pickaxe" in rules)
        assertFalse("minecraft:iron_axe" in rules)
    }

    @Test fun wildcardsAreScopedToOneNamespace() {
        val rules = SmithingExemptions.parse("minecraft:copper_*, tools:*")
        assertTrue("minecraft:copper_sword" in rules)
        assertFalse("minecraft:copper" in rules)
        assertFalse("other:copper_sword" in rules)
        assertTrue("tools:gear/pick" in rules)
        assertFalse("tools_extra:gear/pick" in rules)
    }

    @Test fun typosCannotEnableBroadBypasses() {
        val bad = mutableListOf<String>()
        val rules = SmithingExemptions.parse("*, *:*, :*, minecraft:, iron_pickaxe, mod:**, foo:*_axe, Bad:id, good:axe") {
            bad.add(it)
        }
        assertEquals(8, bad.size)
        assertFalse("minecraft:iron_pickaxe" in rules)
        assertFalse("mod:sword" in rules)
        assertFalse("foo:iron_axe" in rules)
        assertTrue("good:axe" in rules)
    }
}

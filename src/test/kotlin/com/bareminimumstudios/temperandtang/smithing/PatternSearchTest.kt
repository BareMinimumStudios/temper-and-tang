package com.bareminimumstudios.temperandtang.smithing

import kotlin.test.*

class PatternSearchTest {
    private val sword = PatternSearch("Iron Sword", "minecraft:iron_sword", "2 × Iron Ingot · Stick")

    @Test fun exactNamesWin() {
        val query = PatternSearch.tokens(" SWORD_iron iron ")
        assertEquals(0, sword.rank(query))
        assertEquals(1, PatternSearch("Iron Sword Hilt", "mod:hilt", "").rank(query))
    }

    @Test fun mixedSourcesAndMisses() {
        assertEquals(2, sword.rank(PatternSearch.tokens("Minecraft sword")))
        assertEquals(3, sword.rank(PatternSearch.tokens("stick sword")))
        assertNull(sword.rank(PatternSearch.tokens("diamond sword")))
        assertTrue(PatternSearch.tokens("  ").isEmpty())
    }
}

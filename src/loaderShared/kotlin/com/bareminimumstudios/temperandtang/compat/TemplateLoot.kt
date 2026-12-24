package com.bareminimumstudios.temperandtang.compat

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.bareminimumstudios.temperandtang.platform.oneLootRoll
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.world.level.storage.loot.LootPool
import net.minecraft.world.level.storage.loot.LootTable
import net.minecraft.world.level.storage.loot.entries.LootItem
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition

object TemplateLoot {
    val rare=setOf("stronghold_corridor","stronghold_crossing","stronghold_library","desert_pyramid","shipwreck_treasure","woodland_mansion","jungle_temple","ancient_city","pillager_outpost","buried_treasure")
    val common=setOf("abandoned_mineshaft","simple_dungeon")
    private val discoveries = mapOf(
        "village/village_weaponsmith" to ("advanced_tempering" to .35f),
        "village/village_toolsmith" to ("advanced_tempering" to .35f),
        "abandoned_mineshaft" to ("precision_cutting" to .18f),
        "ancient_city" to ("delicate_extraction" to .22f),
        "stronghold_corridor" to ("reinforced_plate" to .35f),
        "stronghold_crossing" to ("reinforced_plate" to .35f),
        "stronghold_library" to ("reinforced_plate" to .65f),
        "bastion_treasure" to ("nether_forging" to .80f),
        "bastion_other" to ("nether_forging" to .25f)
    )

    val techniques = discoveries.values.map { TemperAndTang.id(it.first).toString() }.distinct()

    fun pools(
        id: ResourceLocation,
        reference: (ResourceKey<LootTable>) -> LootPoolEntryContainer.Builder<*>
    ): List<LootPool.Builder> = buildList {
        pool(id)?.let { add(it) }
        if (id.namespace != "minecraft" || !id.path.startsWith("chests/")) return@buildList
        val (study, chance) = discoveries[id.path.removePrefix("chests/")] ?: return@buildList
        if (!TemperAndTang.config.enabled.get()) return@buildList
        val table = ResourceKey.create(Registries.LOOT_TABLE, TemperAndTang.id("blueprints/$study"))
        add(LootPool.lootPool().setRolls(oneLootRoll())
            .`when`(LootItemRandomChanceCondition.randomChance(chance))
            .add(reference(table)))
    }

    fun pool(id:ResourceLocation):LootPool.Builder? {
        if(!TemperAndTang.config.diamondUpgrades.get() || id.namespace!="minecraft" || !id.path.startsWith("chests/"))return null
        val chance=when(id.path.removePrefix("chests/")){in rare->.5f;in common->.15f;else->return null}
        return LootPool.lootPool().setRolls(oneLootRoll()).`when`(LootItemRandomChanceCondition.randomChance(chance))
            .add(LootItem.lootTableItem(TemperContent.item("diamond_upgrade_smithing_template")))
    }
}

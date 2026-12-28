package com.bareminimumstudios.temperandtang.compat

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.BlueprintSource
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.bareminimumstudios.temperandtang.platform.oneLootRoll
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceKey
import net.minecraft.world.level.storage.loot.LootPool
import net.minecraft.world.level.storage.loot.LootTable
import net.minecraft.world.level.storage.loot.entries.LootItem
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition

object TemplateLoot {
    val rare=setOf("stronghold_corridor","stronghold_crossing","stronghold_library","desert_pyramid","shipwreck_treasure","woodland_mansion","jungle_temple","ancient_city","pillager_outpost","buried_treasure")
    val common=setOf("abandoned_mineshaft","simple_dungeon")
    private data class Discovery(val sheet: String, val chest: String, val chance: Float)
    private val discoveries = listOf(
        Discovery("advanced_tempering", "village/village_weaponsmith", 0.35f),
        Discovery("advanced_tempering", "village/village_toolsmith", 0.35f),
        Discovery("precision_cutting", "abandoned_mineshaft", 0.18f),
        Discovery("delicate_extraction", "ancient_city", 0.22f),
        Discovery("reinforced_plate", "stronghold_corridor", 0.35f),
        Discovery("reinforced_plate", "stronghold_crossing", 0.35f),
        Discovery("reinforced_plate", "stronghold_library", 0.65f),
        Discovery("nether_forging", "bastion_treasure", 0.80f),
        Discovery("nether_forging", "bastion_other", 0.25f),
        Discovery("honing", "village/village_weaponsmith", 0.40f),
        Discovery("balancing", "pillager_outpost", 0.35f),
        Discovery("optimization", "abandoned_mineshaft", 0.22f),
        Discovery("cushioning", "village/village_tannery", 0.45f),
        Discovery("precision_dressing", "woodland_mansion", 0.40f),
        Discovery("beveled_edge", "village/village_weaponsmith", 0.32f),
        Discovery("hardened_point", "trial_chambers/reward", 0.20f),
        Discovery("hardened_point", "trial_chambers/reward_ominous", 0.45f),
        Discovery("refractory_lining", "nether_bridge", 0.32f),
        Discovery("shock_padding", "desert_pyramid", 0.26f),
        Discovery("angled_plating", "pillager_outpost", 0.42f),
        Discovery("spiked_plating", "woodland_mansion", 0.35f),
        Discovery("diving_apparatus", "shipwreck_supply", 0.35f),
        Discovery("divers_visor", "underwater_ruin_big", 0.40f),
        Discovery("divers_visor", "underwater_ruin_small", 0.20f),
        Discovery("hydrodynamic_fins", "buried_treasure", 0.40f),
        Discovery("silent_stitching", "ancient_city", 0.24f),
        Discovery("insulated_soles", "village/village_snowy_house", 0.22f),
        Discovery("reinforced_treads", "bastion_bridge", 0.35f),
        Discovery("rebound_head", "trial_chambers/reward_ominous", 0.35f),
        Discovery("ratchet_lock", "pillager_outpost", 0.35f)
    )
    val techniques = discoveries.map { TemperAndTang.id(it.sheet).toString() }.distinct()
    private data class Overrides(val modes: String, val locations: String) {
        private fun entries(text: String) = text.split(',').mapNotNull { part ->
            if (part.isBlank()) return@mapNotNull null
            val key = part.substringBefore('=').trim().removePrefix("temperandtang:")
            if ("temperandtang:$key" in techniques) key to part.substringAfter('=', "").trim()
            else {
                TemperAndTang.logger.warn("Unknown blueprint override: {}", part)
                null
            }
        }
        val sources = entries(modes).mapNotNull { (key, mode) ->
            val value = BlueprintSource.entries.find { it.name.equals(mode, true) }
            if (value == null) TemperAndTang.logger.warn("Invalid blueprint source for {}: {}", key, mode)
            value?.let { key to it }
        }.toMap()
        private val changed = entries(locations).mapNotNull { (key, spec) ->
            val chest = spec.substringBefore('@').removePrefix("chests/")
            val chance = spec.substringAfter('@', "").toFloatOrNull()
            if (chest.isEmpty() || chance == null || chance !in 0f..1f || ResourceLocation.tryParse("minecraft:$chest") == null) {
                TemperAndTang.logger.warn("Invalid chest override for {}: {}", key, spec)
                null
            } else Discovery(key, chest, chance)
        }
        val byChest = (discoveries.filterNot { old -> changed.any { it.sheet == old.sheet } } + changed).groupBy { it.chest }
    }
    @Volatile private var cached: Overrides? = null
    private fun settings(): Overrides {
        val config = TemperAndTang.config
        val modes = config.blueprintOverrides.get()
        val locations = config.blueprintChests.get()
        return cached?.takeIf { it.modes == modes && it.locations == locations }
            ?: Overrides(modes, locations).also { cached = it }
    }
    fun source(path: String) = settings().sources[path] ?: TemperAndTang.config.blueprintSource.get()
    fun description(id: String): Component {
        val name = id.substringAfter(':')
        val label = Component.translatableWithFallback("blueprint." + id.replace(':', '.').replace('/', '.') + ".source", "")
        if (id !in techniques) return label
        val locations = settings().byChest.values.flatten().filter { it.sheet == name }
        val location = if (locations.toSet() == discoveries.filter { it.sheet == name }.toSet()) label else
            Component.literal(locations.joinToString(", ") { it.chest.replace('_', ' ') })
        return when (source(name)) {
            BlueprintSource.FOUND -> location
            BlueprintSource.CRAFTED -> Component.translatable("temperandtang.study.crafting")
            BlueprintSource.BOTH -> Component.translatable("temperandtang.study.both", location)
            BlueprintSource.DISABLED -> Component.translatable("temperandtang.study.unlocked")
        }
    }

    fun studyEnabled(id: String) = id !in techniques || source(id.substringAfter(':')) != BlueprintSource.DISABLED
    fun recipeEnabled(id: ResourceLocation): Boolean {
        if (id.namespace != TemperAndTang.MOD_ID || !id.path.startsWith("blueprints/")) return true
        val path = id.path.removePrefix("blueprints/")
        return "temperandtang:$path" !in techniques || (TemperAndTang.config.enabled.get() && source(path).craft)
    }

    fun pools(
        id: ResourceLocation,
        reference: (ResourceKey<LootTable>) -> LootPoolEntryContainer.Builder<*>
    ): List<LootPool.Builder> = buildList {
        pool(id)?.let { add(it) }
        if (id.namespace != "minecraft" || !id.path.startsWith("chests/")) return@buildList
        if (!TemperAndTang.config.enabled.get()) return@buildList
        for ((study, _, chance) in settings().byChest[id.path.removePrefix("chests/")].orEmpty()) {
            if (chance <= 0f || !source(study).loot) continue
            val table = ResourceKey.create(Registries.LOOT_TABLE, TemperAndTang.id("blueprints/$study"))
            add(LootPool.lootPool().setRolls(oneLootRoll())
                .`when`(LootItemRandomChanceCondition.randomChance(chance))
                .add(reference(table)))
        }
    }

    fun pool(id:ResourceLocation):LootPool.Builder? {
        if(!TemperAndTang.config.diamondUpgrades.get() || id.namespace!="minecraft" || !id.path.startsWith("chests/"))return null
        val chance=when(id.path.removePrefix("chests/")){in rare->.5f;in common->.15f;else->return null}
        return LootPool.lootPool().setRolls(oneLootRoll()).`when`(LootItemRandomChanceCondition.randomChance(chance))
            .add(LootItem.lootTableItem(TemperContent.item("diamond_upgrade_smithing_template")))
    }
}

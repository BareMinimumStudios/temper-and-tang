package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.WorkshopMilestone
import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.bareminimumstudios.temperandtang.platform.booleanOrFalse
import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.keys
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import com.bareminimumstudios.temperandtang.platform.workshopMessage
import com.bareminimumstudios.temperandtang.platform.workshopServer
import com.google.gson.JsonObject
import com.bareminimumstudios.temperandtang.compat.TemplateLoot
import com.google.gson.JsonParser
import java.util.UUID
import java.util.WeakHashMap
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.MinecraftServer
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData

/** Discovery is per smith, per save. Retain unknown IDs while a pack is absent. */
class BlueprintJournal {
    private val learned = mutableMapOf<UUID, MutableSet<String>>()
    fun knows(smith: UUID, id: String) = learned[smith]?.contains(id) == true
    fun learn(smith: UUID, id: String) = learned.getOrPut(smith) { mutableSetOf() }.add(id)
    fun forget(smith: UUID) { learned.remove(smith) }

    fun save(root: CompoundTag) {
        val players = CompoundTag()
        for ((player, ids) in learned) {
            val data = CompoundTag()
            for (id in ids) data.putBoolean(id, true)
            players.put(player.toString(), data)
        }
        root.put("blueprints", players)
    }

    fun load(root: CompoundTag) {
        learned.clear()
        val players = root.compoundOrEmpty("blueprints")
        for (key in players.keys()) {
            val uuid = runCatching { UUID.fromString(key) }.getOrNull() ?: continue
            val entries = players.compoundOrEmpty(key)
            for (id in entries.keys()) {
                if (entries.booleanOrFalse(id) && ResourceLocation.tryParse(id)?.toString() == id) learn(uuid, id)
            }
        }
    }
}

/** A plan can cover several ranks. Multiple matching plans are cumulative. */
internal data class BlueprintStudy(
    val id: String, val edges: Set<String>, val finishes: Map<String, Int>,
    val netheriteOnly: Boolean, val patterns: Set<String>
) {
    fun covers(step: FinishStep, netherite: Boolean) =
        (!netheriteOnly || netherite) && step.rank >= (finishes[step.finish.key] ?: Int.MAX_VALUE)

    companion object {
        fun parse(id: String, json: JsonObject): BlueprintStudy? {
            require(json.keySet().all { it in setOf("enabled","edges","finishes","netherite_only","patterns") })
            fun flag(name: String, fallback: Boolean) = json.get(name)?.let {
                require(it.asJsonPrimitive.isBoolean)
                it.asBoolean
            } ?: fallback
            if (!flag("enabled", true)) return null
            fun strings(key: String) = json.get(key)?.asJsonArray?.map {
                require(it.asJsonPrimitive.isString)
                it.asString
            }?.toSet().orEmpty()
            val edges = strings("edges")
            require(edges.all { key -> MiningEdge.entries.any { it.key == key } }) { "Unknown mining edge" }
            val finishes = json.get("finishes")?.asJsonObject?.entrySet()?.associate { (key,value) ->
                val finish = requireNotNull(Finish.fromKey(key)) { "Unknown finish: $key" }
                require(value.asJsonPrimitive.isNumber)
                val minimum = value.asBigDecimal.intValueExact()
                require(minimum in 1..finish.ranks) { "Invalid rank for $key" }
                key to minimum
            }.orEmpty()
            val patterns = strings("patterns")
            require(patterns.all { ResourceLocation.tryParse(it)?.toString() == it }) { "Expected namespaced pattern IDs" }
            require(edges.isNotEmpty() || finishes.isNotEmpty() || patterns.isNotEmpty()) { "Empty study" }
            val nether = flag("netherite_only", false)
            require(!nether || (patterns.isEmpty() && edges.isEmpty())) { "netherite_only applies to finishes" }
            return BlueprintStudy(id, edges, finishes, nether, patterns)
        }
    }
}

object BlueprintStudies {
    const val KEY = "temperandtang_study"
    private const val ROOT = "smithing_blueprint"
    // Each successful /reload supplies a fresh resource manager. Values never hold the manager.
    private val catalogs = WeakHashMap<ResourceManager, List<BlueprintStudy>>()

    internal fun catalog(server: MinecraftServer): List<BlueprintStudy> {
        val manager = server.resourceManager
        return catalogs.getOrPut(manager) {
            manager.listResources(ROOT) { it.path.endsWith(".json") }.mapNotNull { (path, resource) ->
                val id = path.namespace + ":" + path.path.removePrefix("$ROOT/").removeSuffix(".json")
                if (!TemplateLoot.studyEnabled(id)) return@mapNotNull null
                try {
                    require(id.length <= 200)
                    resource.openAsReader().use { BlueprintStudy.parse(id, JsonParser.parseReader(it).asJsonObject) }
                } catch (e: Exception) {
                    TemperAndTang.logger.error("Skipping invalid smithing blueprint {}: {}", path, e.message)
                    null
                }
            }.sortedBy { it.id }
        }
    }

    fun sheet(id: String) = ItemStack(TemperContent.item("smithing_blueprint")).also { stack ->
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().also { it.putString(KEY, id) }))
    }

    fun id(stack: ItemStack): String {
        if (!Blueprints.filled(stack)) return ""
        return stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.stringOrEmpty(KEY).orEmpty()
    }

    fun title(id: String) = Component.translatableWithFallback("blueprint." + id.replace(':','.').replace('/','.'),
        id.substringAfter(':').replace('_',' ').replaceFirstChar { it.uppercase() })

    fun study(player: Player, stack: ItemStack): Boolean {
        val server = player.workshopServer() ?: return false
        if (player.isSpectator || stack.isEmpty || !TemperAndTang.config.enabled.get()) return false
        val id = id(stack)
        if (catalog(server).none { it.id == id }) {
            player.workshopMessage(Component.translatable("temperandtang.study.unknown"), true)
            return false
        }
        val data = SmithingProgress.get(server)
        val learned = data.journal.learn(player.uuid, id)
        if (learned) {
            WorkshopMilestone.STUDY.award(player)
            data.setDirty()
            if (!player.isCreative) stack.shrink(1)
        }
        val key = if (learned) "learned" else "known"
        player.workshopMessage(Component.translatable("temperandtang.study.$key", title(id)), true)
        return learned
    }

    fun missingPattern(player: Player, recipe: String): String? {
        val server = player.workshopServer() ?: return null
        val journal = SmithingProgress.get(server).journal
        return catalog(server).firstOrNull { recipe in it.patterns && !journal.knows(player.uuid, it.id) }?.id
    }

    private fun netherite(gear: ItemStack) = !gear.isEmpty &&
        (CraftMaterials.recorded(gear) == ForgeMaterial.NETHERITE || CraftMaterials.identify(gear) == ForgeMaterial.NETHERITE)

    /** Recheck imported finishes when the smithing table changes the base material. */
    fun missingUpgrade(player: Player, base: ItemStack, output: ItemStack): String? {
        if (!TemperAndTang.config.enabled.get() || output.isEmpty || base.isEmpty || base.item == output.item ||
            !output.has(DataComponents.CUSTOM_DATA) || !netherite(output) || netherite(base)) return null
        val server = player.workshopServer() ?: return null
        val finishes = FinishProfile.read(Craftsmanship.root(output))
        if (finishes.isEmpty()) return null
        val journal = SmithingProgress.get(server).journal
        return catalog(server).firstOrNull { study ->
            study.netheriteOnly && !journal.knows(player.uuid, study.id) &&
                finishes.any { study.covers(FinishStep(it.finish, it.rank), true) }
        }?.id
    }

    fun missing(player: Player, edge: MiningEdge?, step: FinishStep?, gear: ItemStack): String? {
        if (step == null && edge == null) return null
        val server = player.workshopServer() ?: return null
        val nether = step != null && catalog(server).any { it.netheriteOnly && it.covers(step, true) } && netherite(gear)
        val journal = SmithingProgress.get(server).journal
        return catalog(server).firstOrNull {
            ((edge != null && edge.key in it.edges) || (step != null && it.covers(step, nether))) &&
                !journal.knows(player.uuid, it.id)
        }?.id
    }
}

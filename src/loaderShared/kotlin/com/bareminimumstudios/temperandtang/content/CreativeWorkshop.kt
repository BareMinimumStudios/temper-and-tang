package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.platform.*
import com.bareminimumstudios.temperandtang.smithing.*
import com.bareminimumstudios.temperandtang.station.Tiller
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

internal fun Player.workshopPoints(skill: String): Int {
    val prefix = "temperandtang.$skill."
    return jewelryTags().firstOrNull { it.startsWith(prefix) }
        ?.removePrefix(prefix)?.toIntOrNull()?.coerceIn(0,90) ?: 0
}

/** Produce the same item records as the workshop without consuming ingredients or awarding progress. */
internal object CreativeWorkshop {
    fun techniques() = buildMap {
        for (finish in Finish.entries) {
            put(finish.key, finish.ranks)
        }
        put("precision", 3)
        put("delicate", 1)
    }

    fun sample(key: String, rank: Int): ItemStack {
        val finish = Finish.fromKey(key)
        val item = when (finish) {
            null, Finish.OPTIMIZED -> Items.IRON_PICKAXE
            Finish.PLATED, Finish.REFRACTORY_LINING, Finish.SHOCK_PADDING, Finish.ANGLED_PLATING, Finish.SPIKED_PLATING -> Items.IRON_CHESTPLATE
            Finish.DIVING_APPARATUS, Finish.DIVERS_VISOR -> Items.IRON_HELMET
            Finish.HYDRODYNAMIC_FINS, Finish.INSULATED_SOLES, Finish.REINFORCED_TREADS, Finish.CUSHIONED -> Items.IRON_BOOTS
            Finish.REBOUND_HEAD -> itemById(ResourceLocation.fromNamespaceAndPath("minecraft", "mace"))
            Finish.RATCHET_LOCK -> Items.CROSSBOW
            Finish.SILENT_STITCHING -> Items.IRON_LEGGINGS
            else -> Items.IRON_SWORD
        }
        val base = if (item == Items.CROSSBOW) bow(null, true)
            else grade(ItemStack(item), CraftGrade.MASTERWORK, "Creative")
        if (base.isEmpty) return ItemStack.EMPTY
        return technique(base, key, rank)
    }

    fun technique(input: ItemStack, key: String, rank: Int): ItemStack {
        if (input.count != 1 || ThermalState.pending(input)) return ItemStack.EMPTY
        val finish = Finish.fromKey(key)
        var result = input.copy()
        if (finish == null) {
            if (key != "precision" && key != "delicate") return ItemStack.EMPTY
            if (rank !in 1..(if (key == "precision") 3 else 1)) return ItemStack.EMPTY
            val current = MiningEdge.read(input)
            if (current == MiningEdge.DELICATE || current != null && key == "delicate") return ItemStack.EMPTY
            val from = current?.yieldLevel ?: 0
            if (rank <= from) return ItemStack.EMPTY
            for (n in from+1..rank) {
                val edge = if (key == "delicate") MiningEdge.DELICATE else MiningEdge.entries.first { it.yieldLevel == n }
                result = edge.apply(result, Lapidary.finished(edge.gem, 5).stack(), 20, 1.0)
                if (result.isEmpty) return ItemStack.EMPTY
            }
            return result
        }
        if (rank !in 1..finish.ranks || WorkshopEnchantments.conflicts(input, finish)) return ItemStack.EMPTY
        val prior = FinishProfile.read(Craftsmanship.root(input)).firstOrNull { it.finish.slot == finish.slot }
        if (prior != null && (prior.finish != finish || prior.rank >= rank)) return ItemStack.EMPTY
        for (n in (prior?.rank ?: 0)+1..rank) {
            result = WeaponFinishes.apply(result, WeaponFinishes.supply(finish), 20, 1.0)
            if (result.isEmpty) return ItemStack.EMPTY
        }
        return result
    }

    fun grade(stack: ItemStack, grade: CraftGrade, maker: String): ItemStack {
        if (!GearSupport.supported(stack) || BowCraft.record(stack) != null) return ItemStack.EMPTY
        val score = grade.ordinal / 4.0
        val base = if (Craftsmanship.grade(stack) == null)
            CraftMaterials.stamp(stack, CraftMaterials.choose(stack, emptyList())) else stack
        val pattern = Craftsmanship.data(stack).stringOrEmpty("pattern").ifEmpty { "creative" }
        return Craftsmanship.apply(base, CraftRoll(grade, score, score, 0.0, 20), maker, pattern)
    }

    fun trait(stack: ItemStack, trait: ForgeTrait): ItemStack {
        if (!GearSupport.supported(stack) || Craftsmanship.grade(stack) == null) return ItemStack.EMPTY
        if (trait != ForgeTrait.NONE && trait !in ForgeTraitRules.pool(CraftMaterials.recorded(stack), CraftTraits.family(stack)))
            return ItemStack.EMPTY
        return GearStats.rebuild(CraftTraits.stamp(stack, trait))
    }

    fun bow(frame: BowPattern?, crossbow: Boolean): ItemStack {
        val stack = frame?.create() ?: ItemStack(if (crossbow) Items.CROSSBOW else Items.BOW).also {
            applyBowFinish(it, crossbow)
        }
        BowCraft.finish(stack, Tiller.sample(crossbow), 10, "Creative", frame)
        return stack
    }

    fun fit(input: ItemStack, target: BowFitting): ItemStack {
        if (!BowCraft.serviceable(input)) return ItemStack.EMPTY
        val next = BowCraft.next(input) ?: return ItemStack.EMPTY
        if (next.ordinal > target.ordinal) return ItemStack.EMPTY
        val result = input.copy()
        for (step in BowFitting.entries.subList(next.ordinal, target.ordinal+1)) {
            BowCraft.upgrade(result, step, if (step == BowFitting.DIAMOND) 5 else 0, 100)
        }
        return result
    }

    fun jewel(input: ItemStack, grade: Int, maker: String): ItemStack {
        val id = BuiltInRegistries.ITEM.getKey(input.item)
        if (id.namespace != "temperandtang" || grade !in 1..5) return ItemStack.EMPTY
        val style = id.path.substringBefore('_')
        val metal = id.path.substringAfter('_').substringBefore('_')
        val kind = id.path.substringAfterLast('_')
        val gem = id.path.removePrefix("${style}_${metal}_").removeSuffix("_$kind")
        if (style !in Lapidary.styles || metal !in Lapidary.metals ||
            kind !in listOf("ring", "necklace") || gem !in Lapidary.names) return ItemStack.EMPTY
        return jewelry(gem, metal, kind, style, grade, maker)
    }

    fun jewelry(gem: String, metal: String, kind: String, style: String, grade: Int, maker: String) =
        Lapidary.jewel(Lapidary.finished(gem, grade, master = grade == 5), metal, kind, style, 10, maker)
}

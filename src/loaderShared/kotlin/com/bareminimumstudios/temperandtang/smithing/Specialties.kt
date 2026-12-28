package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.keys
import com.bareminimumstudios.temperandtang.platform.longOrZero
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.item.ItemStack
import java.util.UUID

enum class Specialty {
    WEAPONS, ARMOR, TOOLS, METALLURGY;

    companion object {
        fun forGear(stack: ItemStack) = when (CraftTraits.family(stack)) {
            ForgeFamily.ARMOR, ForgeFamily.SHIELD -> ARMOR
            ForgeFamily.TOOL -> TOOLS
            ForgeFamily.WEAPON -> WEAPONS
        }
    }
}

class Specialties {
    private val scores = mutableMapOf<UUID, LongArray>()

    fun xp(id: UUID, trade: Specialty) = scores[id]?.get(trade.ordinal) ?: 0L
    fun level(id: UUID, trade: Specialty) = CraftRules.level(xp(id, trade))

    fun award(id: UUID, trade: Specialty, amount: Int) {
        val row = scores.getOrPut(id) { LongArray(Specialty.entries.size) }
        row[trade.ordinal] = (row[trade.ordinal] + amount.coerceIn(0, 1000)).coerceAtMost(1_000_000_000L)
    }

    fun forget(id: UUID) { scores.remove(id) }

    fun save(tag: CompoundTag) {
        val records = CompoundTag()
        for ((id, row) in scores) {
            val record = CompoundTag()
            for (trade in Specialty.entries) {
                val xp = row[trade.ordinal]
                if (xp > 0) record.putLong(trade.name, xp)
            }
            records.put(id.toString(), record)
        }
        tag.put("specialties", records)
    }

    fun load(tag: CompoundTag) {
        scores.clear()
        val records = tag.compoundOrEmpty("specialties")
        for (key in records.keys()) {
            val id = runCatching { UUID.fromString(key) }.getOrNull() ?: continue
            val record = records.compoundOrEmpty(key)
            scores[id] = LongArray(Specialty.entries.size) {
                record.longOrZero(Specialty.entries[it].name).coerceIn(0L, 1_000_000_000L)
            }
        }
    }
}

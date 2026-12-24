package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.doubleOrZero
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import net.minecraft.nbt.CompoundTag

data class AppliedFinish(val finish: Finish, val accuracy: Double, val rank: Int = 1) {
    val strength get() = .5 + accuracy * .5
}

/** One entry per slot, in canonical order. Reading a legacy item never edits its components. */
object FinishProfile {
    private const val KEY = "finishes"

    fun read(root: CompoundTag): List<AppliedFinish> {
        if (!root.contains(KEY)) {
            val old = Finish.fromKey(root.stringOrEmpty("finish")) ?: return emptyList()
            return listOf(AppliedFinish(old, accuracy(root, "finish_accuracy")))
        }
        val data = root.compoundOrEmpty(KEY)
        return FinishSlot.entries.mapNotNull { slot ->
            val record = data.compoundOrEmpty(slot.key)
            val finish = Finish.fromKey(record.stringOrEmpty("id")) ?: return@mapNotNull null
            if (finish.slot != slot) return@mapNotNull null
            AppliedFinish(finish, accuracy(record, "accuracy"), record.intOrZero("rank").coerceIn(1, finish.ranks))
        }
    }

    private fun accuracy(record: CompoundTag, key: String) = if (!record.contains(key)) 1.0
        else record.doubleOrZero(key).takeIf { it.isFinite() }?.coerceIn(0.0, 1.0) ?: 0.0

    fun write(root: CompoundTag, applied: AppliedFinish) {
        val data = CompoundTag()
        for (entry in read(root) + applied) {
            val record = CompoundTag()
            record.putString("id", entry.finish.key)
            record.putDouble("accuracy", entry.accuracy)
            record.putInt("rank", entry.rank)
            data.put(entry.finish.slot.key, record)
        }
        root.put(KEY, data)
        // The public legacy fields describe the last operation, never a second bonus.
        root.putString("finish", applied.finish.key)
        root.putDouble("finish_accuracy", applied.accuracy)
    }

    fun effect(entries: List<AppliedFinish>): FinishEffect {
        val balance = TemperAndTang.config.balance()
        return entries.fold(FinishEffect()) { total, entry ->
            val bonus = FinishRules.effect(entry.finish, balance)
            val extra = entry.rank - 1
            val damage = if (entry.finish == Finish.KEEN) extra * .3 else 0.0
            val durability = if (entry.finish == Finish.TEMPERED) extra * 1.2 else 0.0
            FinishEffect(total.damage + bonus.damage * (entry.strength + damage),
                total.speed + bonus.speed * entry.strength,
                total.durability + bonus.durability * (entry.strength + durability))
        }
    }
}

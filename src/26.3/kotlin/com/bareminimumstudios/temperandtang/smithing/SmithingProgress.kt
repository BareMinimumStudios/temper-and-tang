package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.keys
import com.bareminimumstudios.temperandtang.platform.longOrZero

import net.minecraft.core.HolderLookup
import net.minecraft.world.level.saveddata.SavedDataType
import net.minecraft.util.datafix.DataFixTypes
import com.bareminimumstudios.temperandtang.TemperAndTang
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.saveddata.SavedData
import java.util.UUID

class SmithingProgress : SavedData() {
    val specialties = Specialties()
    val journal = BlueprintJournal()
    private val experience=mutableMapOf<UUID,Long>()
    internal fun forgetFixture(id:UUID) {journal.forget(id);specialties.forget(id);experience.remove(id);setDirty()}
    fun xp(id:UUID)=experience[id]?:0L
    fun level(id:UUID)=CraftRules.level(xp(id))
    fun award(id:UUID,amount:Int,trade:Specialty?=null) {
        if (trade != null) specialties.award(id, trade, amount)
        experience[id]=(xp(id)+amount.coerceIn(0,1000)).coerceAtMost(1_000_000_000L);setDirty() }
    fun save(tag:CompoundTag,provider:HolderLookup.Provider):CompoundTag {
        specialties.save(tag)
        journal.save(tag)
        val entries=CompoundTag();experience.forEach {(id,xp)->entries.putLong(id.toString(),xp)}
        tag.put("experience",entries);tag.putInt("version",1);return tag
    }
    companion object {
        fun load(tag:CompoundTag,provider:HolderLookup.Provider)=SmithingProgress().also {data->
            data.specialties.load(tag)
            data.journal.load(tag)
            val entries=tag.compoundOrEmpty("experience")
            entries.keys().forEach {key->runCatching {UUID.fromString(key)}.getOrNull()?.let {data.experience[it]=entries.longOrZero(key).coerceIn(0,1_000_000_000L)}}
        }
        private val type = SavedDataType(
            TemperAndTang.id("smithing"),
            ::SmithingProgress,
            CompoundTag.CODEC.xmap({load(it, HolderLookup.Provider.create(java.util.stream.Stream.empty()))},
                {it.save(CompoundTag(), HolderLookup.Provider.create(java.util.stream.Stream.empty()))}),
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
        )
        fun get(server:MinecraftServer):SmithingProgress=server.overworld().dataStorage.computeIfAbsent(type)
    }
}

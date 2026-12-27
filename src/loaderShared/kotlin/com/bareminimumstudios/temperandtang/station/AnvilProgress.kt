package com.bareminimumstudios.temperandtang.station

import com.bareminimumstudios.temperandtang.content.WorkshopSupply
import com.bareminimumstudios.temperandtang.platform.*
import com.bareminimumstudios.temperandtang.smithing.HammerWork
import com.pockyl.diegesis.api.station.StationContext
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

/** Server-only. Never restore an inventory, a reward or a client-supplied score. */
internal class AnvilProgress {
    private var block: WorkshopSupply? = null
    private val token = Any()
    private var owner = ""
    private var closed = false
    private var saved: CompoundTag? = null
    private var active: HammerWork? = null

    fun open(s:StationContext, player:Player):String? {
        closed=false
        owner=player.uuid.toString()
        if (s.isClientSide || !s.state().isBound("hammer")) return null
        val supply=s.level().getBlockEntity(s.pos()) as? WorkshopSupply ?: return null
        block=supply
        supply.hammerSession=token
        val tag=supply.hammerPause ?: return null
        if (tag.compoundOrEmpty("inputs") != inputs(supply)) {
            supply.hammerPause=null
            return null
        }
        if (tag.stringOrEmpty("owner") != owner) return null
        saved=tag
        return tag.stringOrEmpty("pattern")
    }

    fun current(s:StationContext):Boolean {
        val b=block ?: return !closed
        return !closed && b.hammerSession === token && !b.isRemoved && s.level().getBlockEntity(s.pos()) === b
    }
    fun reserved() = block?.hammerPause?.let { it.booleanOrFalse("precision") && it.stringOrEmpty("owner") != owner } == true

    fun restore(s:StationContext, job:HammerWork?, pattern:String, result:ItemStack = ItemStack.EMPTY,
                penalty:CompoundTag? = null):Boolean {
        val tag=saved ?: return false
        saved=null
        val b=block ?: return false
        if (!current(s) || b.hammerPause !== tag) return false
        val output = if (result.isEmpty) CompoundTag() else result.encodeStack(s.level().registryAccess())
        if (job != null && pattern==tag.stringOrEmpty("pattern") && output==tag.compoundOrEmpty("result") &&
            (penalty!=null)==tag.booleanOrFalse("precision") && (penalty==null || penalty==tag.compoundOrEmpty("penalty")) &&
            job.resume(read(tag),s.level().gameTime)) {
            active=job
            return true
        }
        if (settleRefining(b)) {
            s.state().pollStorages()
            b.publish()
        }
        b.hammerPause=null
        return false
    }

    fun save(s:StationContext,job:HammerWork?,pattern:String="",result:ItemStack=ItemStack.EMPTY,
             penalty:CompoundTag?=null):Boolean {
        val b=block ?: return false
        if (!current(s) || job==null || job.hits==0 || reserved()) return false
        val tag=if (active===job) b.hammerPause ?: return false else CompoundTag().apply {
            putString("owner",owner)
            putString("pattern",pattern)
            put("inputs",inputs(b))
            if (!result.isEmpty) put("result",result.encodeStack(s.level().registryAccess()))
            if (penalty!=null) { putBoolean("precision",true); put("penalty",penalty) }
        }
        active=job
        write(tag,job.pause(s.level().gameTime))
        b.hammerPause=tag
        return true
    }

    fun discard(s:StationContext) {
        if (active!=null && current(s)) block?.hammerPause=null
        active=null
    }

    fun close(s:StationContext, job:HammerWork?):Boolean {
        val kept=active===job && save(s,job)
        if (current(s)) block?.hammerSession=null
        active=null
        closed=true
        return kept
    }

    companion object {
        private fun inputs(b:WorkshopSupply) = CompoundTag().apply {
            val registries=requireNotNull(b.level).registryAccess()
            for ((key,item) in b.bench) if (!item.isEmpty) put(key,item.encodeStack(registries))
        }

        // A precision recipe already committed its materials on the first hit.
        // Breaking a paused anvil must settle that cost once, just like a live one.
        fun settleRefining(b:WorkshopSupply):Boolean {
            val tag=b.hammerPause ?: return false
            if (!tag.booleanOrFalse("precision") || inputs(b)!=tag.compoundOrEmpty("inputs")) return false
            val registry=requireNotNull(b.level).registryAccess()
            val penalty=tag.compoundOrEmpty("penalty")
            val hammer=b.bench["hammer"]?.copy() ?: return false
            hammer.damageValue+=tag.intOrZero("hits").coerceIn(1,40)
            b.hammerPause=null
            for (i in 0..8) b.bench.remove("grid"+i)
            for (key in penalty.keys()) if (key=="workpiece" || key in (0..8).map { "grid"+it }) {
                val stack=decodeStack(registry,penalty.compoundOrEmpty(key))
                if (!stack.isEmpty) b.bench[key]=stack
            }
            if (hammer.damageValue>=hammer.maxDamage) b.bench.remove("hammer") else b.bench["hammer"]=hammer
            return true
        }

        private fun write(tag:CompoundTag,p:HammerWork.Pause) = with(tag) {
            putString("rules",p.rules)
            putInt("hits",p.hits); putInt("misses",p.misses); putInt("perfect",p.perfect); putInt("combo",p.combo)
            putDouble("points",p.points); putDouble("score",p.score); putInt("offset",p.offset); putBoolean("wrong",p.wrong)
            putLong("remaining",p.remaining); putInt("window",p.window); putInt("size",p.size); putInt("index",p.index)
            putInt("spacing",p.spacing); putInt("face",p.face); putInt("aim",p.aim)
            putLong("hitAge",p.hitAge); putLong("arrivalAge",p.arrivalAge); putBoolean("repeated",p.repeated)
        }

        private fun read(t:CompoundTag) = with(t) {
            HammerWork.Pause(stringOrEmpty("rules"),intOrZero("hits"),intOrZero("misses"),intOrZero("perfect"),
                intOrZero("combo"),doubleOrZero("points"),doubleOrZero("score"),intOrZero("offset"),booleanOrFalse("wrong"),
                longOrZero("remaining"),intOrZero("window"),intOrZero("size"),intOrZero("index"),intOrZero("spacing"),
                intOrZero("face"),intOrZero("aim"),longOrZero("hitAge"),longOrZero("arrivalAge"),booleanOrFalse("repeated"))
        }
    }
}

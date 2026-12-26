package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.platform.intOrZero

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.pockyl.diegesis.api.state.StationState
import com.pockyl.diegesis.api.station.StationContext
import java.util.WeakHashMap
import com.bareminimumstudios.temperandtang.station.operatedBy
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

object WorkshopRhythm {
    private data class TimingSample(val milliseconds:Int,val measuredAt:Long)
    private val timings=WeakHashMap<ServerPlayer,TimingSample>()
    private fun roundTrip(player:Player?):Int {
        val serverPlayer=player as? ServerPlayer?:return 0
        if (serverPlayer.level().server?.isPublished == false) return 0
        val sample=timings[serverPlayer]
        return if(sample!=null && System.nanoTime()-sample.measuredAt<120_000_000_000L)sample.milliseconds else serverPlayer.connection.latency()
    }
    /** Three server-owned round trips avoid the initially-zero, slowly averaged vanilla ping. */
    class Measurement {
        private var nonce=0;private var sent=0L;private var samples=0;private var best=Int.MAX_VALUE
        fun begin(s:StationContext) {
            if(s.isClientSide)return
            nonce=0
            if (s.level().server?.isPublished == false) {
                val state=s.state().data().copy()
                state.putInt("rhythm_ping",0)
                state.remove("timing_probe")
                s.state().setData(state)
                return
            }
            samples=0;best=Int.MAX_VALUE;challenge(s)
        }
        private fun challenge(s:StationContext) {
            nonce=ForgeRandom.nextInt(Int.MAX_VALUE-1)+1;sent=System.nanoTime()
            val data=s.state().data().copy();data.putInt("timing_probe",nonce)
            data.putInt("rhythm_ping",roundTrip(s.users().firstOrNull()));s.state().setData(data)
        }
        fun acknowledge(s:StationContext,player:Player,data:CompoundTag) {
            val owner=player as? ServerPlayer?:return
            if(!s.operatedBy(owner) || nonce==0 || data.intOrZero("nonce")!=nonce)return
            val measured=((System.nanoTime()-sent)/1_000_000L).coerceIn(0,5000).toInt()
            best=minOf(best,measured);timings[owner]=TimingSample(best,System.nanoTime());samples++;nonce=0
            val state=s.state().data().copy();state.putInt("rhythm_ping",best);s.state().setData(state)
            if(samples<3)challenge(s)
        }
    }

    fun evaluationTick(now:Long,player:Player?):Long {
        val ping=roundTrip(player)
        return RhythmLatency.evaluationTick(now,ping,TemperAndTang.config.latencyCompensationTicks.get(),
            player?.level()?.tickRateManager()?.tickrate() ?: 20f)
    }
    fun steeringLead(player:Player):Int {
        return RhythmLatency.contactLead(roundTrip(player),TemperAndTang.config.latencyCompensationTicks.get(),
            player.level().tickRateManager().tickrate())
    }

    fun material(gear:ItemStack,inputs:List<ItemStack> = emptyList())=CraftMaterials.recorded(gear).takeUnless {it==ForgeMaterial.NEUTRAL}?:CraftMaterials.choose(gear,inputs)
    fun profile(gear:ItemStack,inputs:List<ItemStack> = emptyList()):WorkRhythm {
        val c=TemperAndTang.config
        return RhythmRules.profile(material(gear,inputs),c.shapingBeatTicks.get(),c.shapingWindowTicks.get(),c.timingJitter.get(),c.materialDifficulty.get())
    }
    fun aim(s: StationContext, player: Player, action: String, job: HammerWork?, enabled: Boolean = TemperAndTang.config.enabled.get()): Boolean {
        if (action != "left_face" && action != "right_face") return false
        if (enabled && job != null && job.face != 0 && s.operatedBy(player) && player.inventoryMenu.carried.isEmpty) {
            job.aimAt(if (action == "left_face") -1 else 1)
            val data = s.state().data().copy()
            data.putInt("hammer_aim", job.aim)
            if (data != s.state().data()) s.state().setData(data)
        }
        return true
    }
    fun create(required:Int,profile:WorkRhythm,now:Long,advanced:Boolean=false):HammerWork {
        val c=TemperAndTang.config
        return HammerWork(required,profile.period,profile.window,profile.jitter,ForgeRandom::nextInt)
            .withFaces(c.directionalStrikes.get() && (advanced || profile.key == "demanding" || profile.key == "expert"))
            .configureRhythm(if(c.rhythmPhrases.get())profile.doubles else 0,profile.triples,profile.gap,profile.perfect,c.strikeIntervalTicks.get()).also {it.arm(now)}
    }
    fun sync(state:StationState,job:HammerWork?,profile:WorkRhythm) {
        val data=state.data().copy()
        data.putBoolean("hammer_wrong",job?.lastWrongFace==true && job.lastScore>0)
        data.putInt("hammer_misses",job?.misses ?: 0)
        data.putInt("hammer_ceiling",job?.let { (it.bestPossible*100).toInt().coerceIn(0,100) } ?: 100)
        data.putInt("hammer_face", job?.face ?: 0)
        data.putInt("hammer_aim", job?.aim ?: 0)
        data.putLong("rhythm_target",job?.target?:0L)
        if(data!=state.data())state.setData(data)
        state.setControl("period",(job?.tempo?:profile.period).toFloat())
        state.setControl("perfect_window",(job?.perfectWindow?:profile.perfect).toFloat())
        state.setControl("phrase_size",(job?.phraseSize?:1).toFloat())
        state.setControl("phrase_step",(job?.phraseStep?:1).toFloat())
        state.setControl("next_gap",(job?.nextGap?:0).toFloat())
        state.setControl("combo",(job?.combo?:0).toFloat())
    }
}

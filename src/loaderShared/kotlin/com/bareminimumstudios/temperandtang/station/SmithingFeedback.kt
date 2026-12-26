package com.bareminimumstudios.temperandtang.station

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.pockyl.diegesis.api.station.StationContext
import net.minecraft.nbt.CompoundTag

object SmithingFeedback {
    fun strike(station:StationContext,node:String,accuracy:Double,job:com.bareminimumstudios.temperandtang.smithing.HammerWork,failed:Boolean=false) {
        if(station.isClientSide)return
        station.effect(TemperAndTang.id("hammer_strike"),node,CompoundTag().also {
            it.putInt("aim", station.state().data().intOrZero("hammer_aim"))
            it.putFloat("accuracy",accuracy.toFloat())
            it.putBoolean("failed",failed)
            it.putInt("offset",job.lastOffset)
            it.putBoolean("wrong",job.lastWrongFace)
            it.putInt("count",job.hits)
            it.putInt("total",job.requiredBlows)
            it.putInt("average",(job.accuracy*100).toInt())
            it.putFloat("pitch",.96f+station.level().random.nextFloat()*.12f)
            it.putBoolean("sparks",TemperAndTang.config.sparks.get())
        })
    }
}

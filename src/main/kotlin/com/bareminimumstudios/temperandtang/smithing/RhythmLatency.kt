package com.bareminimumstudios.temperandtang.smithing
import kotlin.math.roundToInt

/** A bounded one-way estimate from server-measured round-trip ping, never a client-supplied strike time. */
object RhythmLatency {
    fun ticks(roundTripMillis:Int,maximum:Int=3,rate:Float=20f) =
        (roundTripMillis.coerceAtLeast(0)*rate/2000.0).roundToInt().coerceIn(0,maximum.coerceIn(0,6))
    // A contact sample travels to the player, then their steering response returns.
    // Predict the display only. The server still scores every real sample.
    fun contactLead(ping:Int,maximum:Int,rate:Float) =
        ((ping.coerceAtLeast(0)*rate/1000.0).roundToInt()-1).coerceIn(0,maximum.coerceIn(0,6)*2)
    fun millis(ticks:Int,rate:Float)=(ticks*1000.0/rate.coerceAtLeast(1f)).roundToInt()
    fun evaluationTick(arrivalTick:Long,roundTripMillis:Int,maximum:Int=3,rate:Float=20f)=(arrivalTick-ticks(roundTripMillis,maximum,rate)).coerceAtLeast(0)
}

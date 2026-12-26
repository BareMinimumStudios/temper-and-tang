package com.bareminimumstudios.temperandtang.smithing

import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

enum class CraftGrade(val durability:Double,val damage:Double,val armor:Double,val toughness:Double,val speed:Double,val mining:Double) {
    ROUGH(-0.20,-0.10,-0.10,0.0,-0.04,-0.12), SERVICEABLE(0.0,0.0,0.0,0.0,0.0,0.0),
    FINE(0.15,0.06,0.05,0.0,0.02,0.08), SUPERIOR(0.30,0.12,0.10,0.08,0.04,0.16),
    MASTERWORK(0.50,0.20,0.16,0.15,0.06,0.25);
    val key get()=name.lowercase(Locale.ROOT)
    companion object {
        /** Existing exceptional pieces migrate to the highest of the five grades. */
        fun parse(value:String)=if(value=="EXCEPTIONAL") MASTERWORK else entries.firstOrNull {it.name==value}
    }
}

data class CraftRoll(val grade:CraftGrade,val accuracy:Double,val effective:Double,val luck:Double,val mastery:Int)
object CraftRules {
    fun reforgeStrikes(base: Int, armor: Boolean) =
        (base.coerceIn(1, 40) + if (armor) 2 else 0).coerceAtMost(40)

    private fun fraction(value: Double) = if (value.isFinite()) value.coerceIn(0.0, 1.0) else 0.0

    /** Accuracy sets hard limits. Luck and training can decide a close result only. */
    fun roll(
        accuracy: Double, mastery: Int, random: Double,
        luckWeight: Double = 0.20, masteryWeight: Double = 0.10, maxLevel: Int = 20
    ): CraftRoll {
        val skill = fraction(accuracy)
        val luck = fraction(random)
        val range = fraction(luckWeight).coerceAtMost(0.35)
        val training = fraction(masteryWeight).coerceAtMost(0.20)
        val cap = maxLevel.coerceAtLeast(1)
        val level = mastery.coerceIn(0, cap)
        val effective = fraction(skill + (luck - 0.5) * range + (level.toDouble() / cap - 0.8) * training)
        val grade = when {
            skill >= 0.92 && effective >= 1.0 -> CraftGrade.MASTERWORK
            skill >= 0.95 || (skill >= 0.76 && effective >= 0.76) -> CraftGrade.SUPERIOR
            skill >= 0.80 || (skill >= 0.55 && effective >= 0.52) -> CraftGrade.FINE
            skill >= 0.55 || (skill >= 0.30 && effective >= 0.25) -> CraftGrade.SERVICEABLE
            else -> CraftGrade.ROUGH
        }
        return CraftRoll(grade, skill, effective, luck, level)
    }
    fun level(xp:Long,maxLevel:Int=20)=sqrt(xp.coerceAtLeast(0).toDouble()/25.0).toInt().coerceIn(0,maxLevel.coerceAtLeast(1))
    fun nextLevelXp(level:Int)=25L*(level.coerceAtLeast(0)+1)*(level.coerceAtLeast(0)+1)
    fun earnedXp(accuracy: Double, reforge: Boolean): Int {
        val skill = fraction(accuracy)
        val maximum = if (reforge) 5 else 30
        return (maximum * skill * (0.5 + skill * 0.5)).toInt()
    }
}

/** Server-timed rhythm phrases. Future notes stay fixed even if a preceding strike is early or late. */
class HammerWork(private val required:Int,private val period:Int,private val baseWindow:Int,private val jitter:Int,private val random:(Int)->Int) {
    val requiredBlows get()=required.coerceIn(1,40)
    var target=0L;private set
    var window=3;private set
    private var precision=0
    val perfectWindow get()=if(precision>0)precision else ((window+1)/2).coerceAtLeast(1)
    var hits=0;private set
    var misses=0;private set
    var perfect=0;private set
    var combo=0;private set
    var lastScore=0.0;private set
    var lastOffset=0;private set
    var lastWrongFace=false;private set
    val bestPossible get() = (points + (requiredBlows-hits)) / (requiredBlows+misses).coerceAtLeast(1)
    private var points=0.0
    private var lastHit=Long.MIN_VALUE
    private var lastArrival=Long.MIN_VALUE
    private var minimumGap=8
    private var phraseChance=0
    private var tripleChance=0
    private var burstGap=12
    private var notes=longArrayOf()
    private var noteIndex=0
    private var spacing=12
    val phraseSize get()=notes.size.coerceAtLeast(1)
    val phraseStep get()=noteIndex+1
    val nextGap get()=if(noteIndex+1<notes.size)(notes[noteIndex+1]-target).toInt()else 0
    val tempo get()=if(noteIndex>0)spacing else period.coerceIn(12,80)
    private var directional = false
    var face = 0
        private set
    var aim = 0
        private set
    fun withFaces(enabled: Boolean): HammerWork {
        check(!armed)
        directional = enabled
        return this
    }
    fun aimAt(side: Int) {
        if (directional && armed && !ready && (side == -1 || side == 1)) aim = side
    }
    var armed=false;private set
    val ready get()=hits>=requiredBlows
    val accuracy get()=(points/(hits+misses).coerceAtLeast(1)).coerceIn(0.0,1.0)
    fun configureRhythm(chance:Int,triples:Int,gap:Int,perfectTicks:Int,minGap:Int):HammerWork {
        check(!armed)
        phraseChance=chance.coerceIn(0,100);tripleChance=triples.coerceIn(0,100);burstGap=gap.coerceIn(6,80)
        precision=perfectTicks.coerceIn(1,4);minimumGap=minGap.coerceIn(1,40)
        return this
    }
    fun arm(now:Long) {if(!armed && !ready){armed=true;newPhrase(now)}}
    private fun newPhrase(now:Long) {
        // A burst works one face throughout. Change the requested side only between phrases.
        if (directional) face = if (face == 0) (if (random(2) == 0) -1 else 1) else -face
        val remaining=(requiredBlows-hits).coerceAtLeast(1)
        val recover = notes.size > 1
        val size=if(!recover && remaining>=2 && phraseChance>0 && random(100)<phraseChance) {if(remaining>=3 && tripleChance>0 && random(100)<tripleChance)3 else 2}else 1
        val span=jitter.coerceIn(0,12)
        window=(baseWindow+random(3)-1).coerceIn(perfectWindow.coerceAtMost(8),8)
        spacing=maxOf(burstGap,minimumGap+perfectWindow*2)
        // Give the player a full beat to lift and move to the next face after a burst.
        val variation = random(span * 2 + 1) - span
        val interval = period.coerceIn(12, 80)
        val lead = if (recover) maxOf(interval + 3, spacing + 5) + variation.coerceAtLeast(0)
            else (interval + variation).coerceAtLeast(maxOf(12, minimumGap + perfectWindow * 2))
        notes=LongArray(size){now+lead+it*spacing};noteIndex=0;target=notes[0]
    }
    private fun advance(now:Long) {
        if(noteIndex+1<notes.size){noteIndex++;target=notes[noteIndex]}else newPhrase(now)
    }
    fun tick(now:Long):Boolean {
        if(!armed || ready)return false
        var changed=false
        // At most one short phrase can expire before a fresh, readable lead-in is scheduled.
        repeat(4) {
            val lateLimit=if(noteIndex+1<notes.size)minOf(window*3L,spacing/2L)else window*3L
            if(now<=target+lateLimit)return changed
            if(hits>0)misses=(misses+1).coerceAtMost(10000)
            lastScore=0.0;combo=0;advance(now);changed=true
        }
        return changed
    }
    @JvmOverloads fun strike(now:Long,minGap:Int=8,arrivalTick:Long=now):Double? {
        if(!armed || ready || now<0 || lastHit!=Long.MIN_VALUE && (now<lastHit || now-lastHit<minGap.coerceAtLeast(1)))return null
        if(arrivalTick<0 || lastArrival!=Long.MIN_VALUE && (arrivalTick<lastArrival || arrivalTick-lastArrival<minGap.coerceAtLeast(1)))return null
        tick(now)
        val delta=abs(now-target)
        val timing = when {
            delta <= perfectWindow.toLong() -> 1.0
            delta <= window -> .75
            delta <= window * 2L -> .40
            else -> .10
        }
        lastWrongFace = face != aim
        val score = if (lastWrongFace) minOf(timing, .25) else timing
        lastOffset=(now-target).coerceIn(-120,120).toInt()
        minimumGap=minGap.coerceIn(1,40)
        lastHit=now;lastArrival=arrivalTick;lastScore=score;hits++;points+=score;if(score==1.0)perfect++
        combo=if(score>=.75)combo+1 else 0
        if (!ready) {
            advance(now)
            // A late swing must never put the next perfect window inside recovery.
            // Move the remaining burst together, preserving its cadence.
            val delay = now + minimumGap + perfectWindow - target
            if (delay>0) {
                for (i in noteIndex until notes.size) notes[i] += delay
                target = notes[noteIndex]
            }
        }
        return score
    }
    fun phase(now:Long):Float=((now-target).toFloat()/tempo+.5f).coerceIn(0f,1f)
}

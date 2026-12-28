package com.bareminimumstudios.temperandtang.smithing

import java.util.Locale


enum class TraitTier(val minScore: Double, val chance: Double, val color: Int) {
    STANDARD(0.0, 0.0, 0xFFD38A),
    UNCOMMON(.75, .08, 0x95EDC0),
    RARE(.90, .02, 0x99C8FF),
    EXCEPTIONAL(.95, .0025, 0xE9AEFF);

    val key get() = name.lowercase(Locale.ROOT)
}

enum class ForgeTrait(val durability:Double,val damage:Double,val speed:Double,val armor:Double,val movement:Double,val mining:Double,val tier:TraitTier = TraitTier.STANDARD) {
    NONE(0.0,0.0,0.0,0.0,0.0,0.0),
    STURDY(.10,-.02,-.01,0.0,-.001,-.02),
    HONED(-.06,.04,0.0,0.0,0.0,0.0),
    BALANCED(-.03,-.01,.03,0.0,0.0,.02),
    REINFORCED(.04,0.0,0.0,.035,-.003,0.0),
    SUPPLE(-.05,0.0,0.0,0.0,.004,0.0),
    INDUSTRIOUS(-.06,0.0,-.01,0.0,0.0,.06),
    NIMBLE(-.03,.025,.02,0.0,0.0,0.0,TraitTier.UNCOMMON),
    HEAVY(.05,.07,-.04,0.0,0.0,0.0,TraitTier.RARE),
    PEERLESS(.05,.055,.025,0.0,0.0,0.0,TraitTier.EXCEPTIONAL),
    WELL_MADE(.06,0.0,0.0,0.0,0.0,.015,TraitTier.UNCOMMON),
    TIRELESS(.09,0.0,0.0,0.0,0.0,.04,TraitTier.RARE),
    EARTHSHAPER(.10,0.0,0.0,0.0,0.0,.085,TraitTier.EXCEPTIONAL),
    RIVETED(.07,0.0,0.0,.02,-.001,0.0,TraitTier.UNCOMMON),
    FEATHERLIGHT(0.0,0.0,0.0,.015,.005,0.0,TraitTier.RARE),
    ADAMANT(.09,0.0,0.0,.045,.002,0.0,TraitTier.EXCEPTIONAL),
    BANDED(.12,0.0,0.0,0.0,-.001,0.0,TraitTier.UNCOMMON),
    STAUNCH(.14,0.0,0.0,0.0,0.0,0.0,TraitTier.RARE),
    BULWARK(.18,0.0,0.0,0.0,.002,0.0,TraitTier.EXCEPTIONAL);
    val key get()=name.lowercase(Locale.ROOT)
    companion object {fun parse(key:String)=entries.firstOrNull {it.key==key}?:NONE}
}
enum class ForgeFamily {WEAPON,TOOL,ARMOR,SHIELD}
object ForgeTraitRules {
    fun chance(accuracy:Double):Double {
        val skill=accuracy.takeIf {it.isFinite()}?.coerceIn(0.0,1.0)?:0.0
        return if(skill<.4)0.0 else .25+.55*skill
    }
    fun roll(accuracy:Double,material:ForgeMaterial,family:ForgeFamily,random:Double):ForgeTrait {
        val chance=chance(accuracy)
        val r=random.takeIf {it.isFinite()}?.coerceIn(0.0,Math.nextDown(1.0))?:1.0
        if(chance<=0 || r>=chance)return ForgeTrait.NONE
        val tier = tier(accuracy, r)
        if (tier != TraitTier.STANDARD) return special.getValue(family).single { it.tier == tier }
        // Preserve material weighting inside the remaining portion of the original trait chance.
        val reserved = reserved(accuracy)
        val pool = standard(material, family)
        return pool[((r - reserved) / (chance - reserved) * pool.size).toInt().coerceIn(pool.indices)]
    }

    // One roll per item. The special bands replace standard outcomes and never stack.
    private val bands = listOf(TraitTier.EXCEPTIONAL, TraitTier.RARE, TraitTier.UNCOMMON)
    private fun reserved(score: Double) = bands.sumOf { if (score >= it.minScore) it.chance else 0.0 }
    fun tier(score: Double, roll: Double): TraitTier {
        if (!score.isFinite() || !roll.isFinite() || roll < 0) return TraitTier.STANDARD
        var end = 0.0
        for (tier in bands) if (score >= tier.minScore) {
            end += tier.chance
            if (roll < end) return tier
        }
        return TraitTier.STANDARD
    }

    private val special = mapOf(
        ForgeFamily.WEAPON to listOf(ForgeTrait.NIMBLE, ForgeTrait.HEAVY, ForgeTrait.PEERLESS),
        ForgeFamily.TOOL to listOf(ForgeTrait.WELL_MADE, ForgeTrait.TIRELESS, ForgeTrait.EARTHSHAPER),
        ForgeFamily.ARMOR to listOf(ForgeTrait.RIVETED, ForgeTrait.FEATHERLIGHT, ForgeTrait.ADAMANT),
        ForgeFamily.SHIELD to listOf(ForgeTrait.BANDED, ForgeTrait.STAUNCH, ForgeTrait.BULWARK)
    )
    fun pool(material: ForgeMaterial, family: ForgeFamily) = standard(material, family) + special.getValue(family)

    private fun standard(material: ForgeMaterial, family: ForgeFamily) = when(family) {
        ForgeFamily.SHIELD->listOf(ForgeTrait.STURDY)
        ForgeFamily.ARMOR->listOf(ForgeTrait.STURDY,ForgeTrait.REINFORCED,ForgeTrait.SUPPLE,if(material==ForgeMaterial.GOLD)ForgeTrait.SUPPLE else ForgeTrait.REINFORCED)
        ForgeFamily.TOOL->listOf(ForgeTrait.STURDY,ForgeTrait.INDUSTRIOUS,ForgeTrait.BALANCED,if(material==ForgeMaterial.GOLD)ForgeTrait.BALANCED else ForgeTrait.STURDY)
        ForgeFamily.WEAPON->listOf(ForgeTrait.STURDY,ForgeTrait.HONED,ForgeTrait.BALANCED,when(material){ForgeMaterial.STEEL->ForgeTrait.HONED;ForgeMaterial.GOLD,ForgeMaterial.COPPER,ForgeMaterial.TIN->ForgeTrait.BALANCED;else->ForgeTrait.STURDY})
    }
}

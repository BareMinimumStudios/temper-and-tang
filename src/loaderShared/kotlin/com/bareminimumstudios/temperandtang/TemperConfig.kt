package com.bareminimumstudios.temperandtang
import me.fzzyhmstrs.fzzy_config.annotations.RootConfig
import me.fzzyhmstrs.fzzy_config.annotations.NonSync
import me.fzzyhmstrs.fzzy_config.annotations.Version
import me.fzzyhmstrs.fzzy_config.api.FileType
import me.fzzyhmstrs.fzzy_config.config.Config
import me.fzzyhmstrs.fzzy_config.config.ConfigGroup
import me.fzzyhmstrs.fzzy_config.util.Translatable
import me.fzzyhmstrs.fzzy_config.validation.misc.ValidatedBoolean
import me.fzzyhmstrs.fzzy_config.validation.misc.ValidatedEnum
import me.fzzyhmstrs.fzzy_config.validation.misc.ValidatedString
import me.fzzyhmstrs.fzzy_config.validation.number.ValidatedDouble
import me.fzzyhmstrs.fzzy_config.validation.number.ValidatedInt
import com.bareminimumstudios.temperandtang.smithing.FinishBalance

enum class BlueprintSource(val loot: Boolean, val craft: Boolean) {
    FOUND(true, false), CRAFTED(false, true), BOTH(true, true), DISABLED(false, false)
}

@RootConfig
@Version(2)
@Translatable.Name("Temper & Tang")
@Translatable.Desc("Medieval smithing and deliberate weapon finishes. Server settings apply to every player.")
class TemperConfig : Config(TemperAndTang.id("config")) {
    val station = ConfigGroup("station", false)
    var enabled = ValidatedBoolean(true)
    @Translatable.Name("Enable bowyer's bench")
    var bowyerEnabled = ValidatedBoolean(true)
    @Translatable.Name("Allow arrow batches at the bowyer's bench")
    var bowyerArrows = ValidatedBoolean(true)
    @NonSync
    @Translatable.Name("Reduced workstation motion")
    @Translatable.Desc("Keep the camera still during automatic workshop actions. Inspection uses a fixed close-up.")
    var reducedStationMotion = ValidatedBoolean(false)

    @NonSync
    @Translatable.Name("Compact workshop feedback")
    @Translatable.Desc("Hide the left meter label. Keep timing, accuracy, and warnings.")
    var minimalWorkshopHud = ValidatedBoolean(false)

    @NonSync
    @Translatable.Name("Detailed workshop feedback")
    @Translatable.Desc("Show exact timing offsets, progress and accuracy for practice.")
    var detailedWorkshopHud = ValidatedBoolean(false)

    @NonSync
    @Translatable.Name("High contrast strike cues")
    @Translatable.Desc("Use blue timing bands and extra marks when the hammer is lined up.")
    var distinctCues = ValidatedBoolean(false)
    @Translatable.Name("Charge vanilla levels")
    @Translatable.Desc("Optional extra cost for finishing. Workshop mastery is never spent.")
    var chargeVanillaLevels = ValidatedBoolean(false)
    var experienceLevels = ValidatedInt(2, 30, 0)
    fun finishCost() = if (chargeVanillaLevels.get()) experienceLevels.get() else 0
    @Translatable.Name("Reserve workshop techniques")
    @Translatable.Desc("Keep overlapping enchantments off supported gear at enchanting tables and anvils. Existing enchantments are preserved.")
    var reserveTechniques = ValidatedBoolean(true)
    var requiredStrikes = ValidatedInt(6, 40, 1)
    var strikeIntervalTicks = ValidatedInt(8, 40, 1)
    @Translatable.Desc("Allow changing an occupied finish slot. Other slots are preserved.")
    @ConfigGroup.Pop var allowRefinishing = ValidatedBoolean(false)
    val discoveries = ConfigGroup("discoveries", true)
    @Translatable.Name("Blueprint acquisition")
    @Translatable.Desc("Found in structures by default. Disabled removes study requirements. Restart after changing.")
    var blueprintSource = ValidatedEnum(BlueprintSource.FOUND)
    @Translatable.Name("Individual blueprint sources")
    @Translatable.Desc("Comma-separated overrides, e.g. precision_cutting=BOTH,diving_apparatus=CRAFTED.")
    var blueprintOverrides = ValidatedString("")
    @Translatable.Name("Blueprint chest overrides")
    @Translatable.Desc("Replace a sheet's chests with comma-separated study=chest@chance entries. See the blueprint guide.")
    @ConfigGroup.Pop var blueprintChests = ValidatedString("")
    val integration = ConfigGroup("integration", true)
    var simplySwords = ValidatedBoolean(true)
    var simplyMore = ValidatedBoolean(true)
    var epicKnights = ValidatedBoolean(true)
    var recipeIntegration = ValidatedBoolean(true)
    @Translatable.Name("Smithing exemptions")
    @Translatable.Desc("Keep original recipes for these outputs. Separate item IDs with commas. Use minecraft:iron_pickaxe, minecraft:copper_* or examplemod:*. Restart after editing.")
    var smithingExemptions = ValidatedString("")
    @Translatable.Desc("Diamond equipment requires steel gear, a cut diamond and a structure-found upgrade template.")
    @ConfigGroup.Pop var diamondUpgrades = ValidatedBoolean(true)
    val thermal = ConfigGroup("thermal", true)
    var thermalEnabled = ValidatedBoolean(true)
    @Translatable.Desc("Ticks to heat one iron ingot without bellows. Other materials scale from this time.")
    var heatingTicks = ValidatedInt(100, 1200, 20)
    var workingHeatTicks = ValidatedInt(1200, 12000, 200)
    var shapingStrikes = ValidatedInt(6, 40, 1)
    @Translatable.Desc("Harder materials require faster and more precise strikes.")
    var materialDifficulty = ValidatedBoolean(true)
    @Translatable.Desc("Show occasional fixed-beat double and triple strike phrases.")
    var rhythmPhrases = ValidatedBoolean(true)
    @Translatable.Name("Directional hammering")
    @Translatable.Desc("Aim with A and D between bursts on harder metals and advanced techniques.")
    var directionalStrikes = ValidatedBoolean(true)
    var shapingBeatTicks = ValidatedInt(20, 60, 16)
    var shapingWindowTicks = ValidatedInt(3, 4, 1)
    var quenchingTicks = ValidatedInt(40, 200, 10)
    @Translatable.Desc("Burns from carrying hot metal without tongs. Cooling still runs when disabled.")
    var hotMetalHandling = ValidatedBoolean(true)
    var hotMetalDamage = ValidatedDouble(1.0, 4.0, 0.0)
    var burnIntervalTicks = ValidatedInt(40, 200, 20)
    @Translatable.Desc("One durability charge per player interval while handling hot stock; stack count never multiplies wear.")
    @ConfigGroup.Pop var tongsWearTicks = ValidatedInt(200, 1200, 20)
    val craftsmanship = ConfigGroup("craftsmanship", true)
    var qualityLuck = ValidatedDouble(0.20,0.35,0.0)
    var qualityMastery = ValidatedDouble(0.10,0.20,0.0)
    var qualityPower = ValidatedDouble(1.0,2.0,0.0)
    var timingJitter = ValidatedInt(6,12,0)
    @Translatable.Desc("Maximum one-way ping allowance for server-graded strikes; raw click cooldowns still apply. 0 disables it.")
    var latencyCompensationTicks = ValidatedInt(3,6,0)
    var sparks = ValidatedBoolean(true)
    var vanillaAnvilWorkshop = ValidatedBoolean(true)
    @ConfigGroup.Pop var blueprintMastery = ValidatedInt(1,20,0)
    @Translatable.Desc("Strength of stamped workshop material trade-offs; 0 disables them. Existing unstamped gear is unchanged.")
    var materialPower = ValidatedDouble(1.0,1.0,0.0)
    @Translatable.Desc("Strength of the single bounded trait rolled at forging completion. 0 disables traits on new work; finishing never rerolls them.")
    var traitPower = ValidatedDouble(1.0,1.0,0.0)
    val worldGeneration = ConfigGroup("worldGeneration", true)
    @Translatable.Desc("Generate Temper & Tang tin ore in new Overworld chunks.")
    var generateTinOre = ValidatedBoolean(true)
    @Translatable.Desc("Generate Temper & Tang silver ore in new Overworld chunks.")
    @ConfigGroup.Pop var generateSilverOre = ValidatedBoolean(true)
    val finishes = ConfigGroup("finishes", true)
    var temperedDurability = ValidatedDouble(0.15, 1.0, 0.0)
    var keenDamage = ValidatedDouble(0.05, 0.5, 0.0)
    var keenDurabilityCost = ValidatedDouble(0.10, 0.5, 0.0)
    var weightedDamage = ValidatedDouble(0.10, 0.5, 0.0)
    var weightedSpeedCost = ValidatedDouble(0.05, 0.5, 0.0)
    var lightenedSpeed = ValidatedDouble(0.05, 0.5, 0.0)
    var lightenedArmorSpeed = ValidatedDouble(0.01,0.03,0.0)
    @ConfigGroup.Pop var lightenedDurabilityCost = ValidatedDouble(0.10, 0.5, 0.0)
    override fun fileType() = FileType.JSON5
    fun balance() = FinishBalance(temperedDurability.get(), keenDamage.get(), keenDurabilityCost.get(),
        weightedDamage.get(), weightedSpeedCost.get(), lightenedSpeed.get(), lightenedDurabilityCost.get())
}

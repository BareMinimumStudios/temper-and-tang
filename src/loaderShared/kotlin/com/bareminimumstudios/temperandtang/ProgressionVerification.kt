package com.bareminimumstudios.temperandtang

import com.bareminimumstudios.temperandtang.platform.workshopAddition

import com.bareminimumstudios.temperandtang.platform.workshopBase

import com.bareminimumstudios.temperandtang.platform.workshopTemplate

import com.bareminimumstudios.temperandtang.platform.assembleWorkshop
import com.bareminimumstudios.temperandtang.platform.recipeById
import com.bareminimumstudios.temperandtang.platform.acceptsWorkshopTemplate
import com.bareminimumstudios.temperandtang.platform.recipeId
import com.bareminimumstudios.temperandtang.platform.recipesOfType
import com.bareminimumstudios.temperandtang.platform.serverRecipes
import com.bareminimumstudios.temperandtang.platform.variants
import com.bareminimumstudios.temperandtang.platform.workshopResult

import com.bareminimumstudios.temperandtang.platform.decodeStack
import com.bareminimumstudios.temperandtang.platform.encodeStack

import com.bareminimumstudios.temperandtang.platform.doubleOrZero
import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty

import com.bareminimumstudios.temperandtang.compat.TemplateLoot
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.platform.isMiningTool
import com.bareminimumstudios.temperandtang.platform.workshopModifiers
import net.minecraft.core.registries.Registries
import net.minecraft.world.item.enchantment.Enchantments
import kotlin.math.roundToInt
import com.bareminimumstudios.temperandtang.smithing.*
import kotlin.math.abs
import net.minecraft.commands.CommandSourceStack
import net.minecraft.world.inventory.SmithingMenu
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.item.*
import net.minecraft.world.item.component.ItemAttributeModifiers
import net.minecraft.world.item.crafting.*
import net.minecraft.world.level.block.Blocks

/** Read-only recipe/quality checks; all stacks are local and no player inventory or world clock is modified. */
object ProgressionVerification {
    private fun verifyCutSeries(series: List<ItemStack>, material: ForgeMaterial) {
        val neutral = series[2]
        fun performance(stack: ItemStack): Double {
            val attribute = when {
                GearSupport.armor(stack) -> Attributes.ARMOR
                stack.isMiningTool() -> Attributes.BLOCK_BREAK_SPEED
                else -> Attributes.ATTACK_DAMAGE
            }
            val total = stack.workshopModifiers().modifiers().filter { it.attribute() == attribute }
                .sumOf { it.modifier().amount() }
            return if (attribute == Attributes.BLOCK_BREAK_SPEED) 1.0 + total else total
        }
        for ((index, gear) in series.withIndex()) {
            val mark = Craftsmanship.root(gear)
            check(DiamondCut.recorded(mark)?.grade == index + 1)
            check(CraftMaterials.recorded(gear) == material && Craftsmanship.grade(gear) == CraftGrade.SUPERIOR)
            check(Craftsmanship.data(gear).stringOrEmpty("maker") == "UpgradeFixture")
            check(CraftTraits.recorded(gear) == ForgeTrait.STURDY && mark.stringOrEmpty("finish") == "tempered")
            check(gear.damageValue == 7 && gear.get(DataComponents.CUSTOM_NAME)?.string == "Preserved steel core")
            check(abs(mark.doubleOrZero("finish_accuracy") - .9) < 1e-6)
            check(gear.isEnchanted && mark.intOrZero("origin_durability") == gear.item.defaultInstance.maxDamage)
            val pct = 90 + index * 5
            check(gear.maxDamage == (neutral.maxDamage * pct / 100.0).roundToInt()) { "Wrong durability: $gear cut ${index + 1}" }
            if (BuiltInRegistries.ITEM.getKey(gear.item).namespace == "minecraft") {
                val expected = performance(neutral) * (0.95 + index * .025)
                check(expected > 0 && abs(performance(gear) - expected) < 1e-6) { "Wrong performance: $gear cut ${index + 1}" }
                if (gear.isMiningTool()) check(MiningEdge.read(gear) == MiningEdge.PRECISION_I)
            }
            val rebuilt = GearStats.rebuild(gear)
            check(rebuilt.maxDamage == gear.maxDamage && rebuilt.workshopModifiers() == gear.workshopModifiers())
        }
    }

    private fun verifySmithingStudy(source: CommandSourceStack, sword: ItemStack) {
        val smith = CraftVerification.Fixture(source, "finishing_anvil").player
        val menu = SmithingMenu(1, smith.inventory)
        val output = menu.getSlot(menu.resultSlot)
        menu.getSlot(0).set(ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE))
        menu.getSlot(1).set(sword.copy())
        menu.getSlot(2).set(ItemStack(Items.NETHERITE_INGOT))
        menu.createResult()
        check(output.item.item == Items.NETHERITE_SWORD) { "Ordinary upgrade blocked" }
        var ranked = sword.copy()
        for (rank in 1..Finish.KEEN.ranks) ranked = WeaponFinishes.preview(ranked, Finish.KEEN, 1.0, rank)
        check(!ranked.isEmpty)
        menu.getSlot(1).set(ranked)
        val expected = BlueprintStudies.catalog(source.server).filter { it.netheriteOnly && Finish.KEEN.key in it.finishes }
        try {
            for (study in expected) {
                menu.createResult()
                check(!output.hasItem() && (0..2).all { menu.getSlot(it).item.count == 1 })
                check(BlueprintStudies.study(smith, BlueprintStudies.sheet(study.id)))
            }
            menu.createResult()
            check(output.item.item == Items.NETHERITE_SWORD && output.mayPickup(smith))
            check(FinishProfile.read(Craftsmanship.root(output.item)) == FinishProfile.read(Craftsmanship.root(ranked)))
            TemperAndTang.logger.info("BLUEPRINT_UPGRADE_PASSED: ordinary upgrade, locked inputs, study and retained ranks")
        } finally {
            SmithingProgress.get(source.server).forgetFixture(smith.uuid)
        }
    }

    fun run(source:CommandSourceStack) {
        val level=source.level;val registry=level.registryAccess();val manager=level.serverRecipes()
        check(CraftGrade.entries.size==5)
        check(CraftGrade.parse("EXCEPTIONAL")==CraftGrade.MASTERWORK)
        val stone=ItemStack(Items.STONE_PICKAXE);val bronze=ItemStack(TemperContent.item("bronze_pickaxe"))
        check(!stone.isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState()))
        check(bronze.isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState()))
        check(!bronze.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()))
        val exemptions = SmithingExemptions.parse(TemperAndTang.config.smithingExemptions.get())
        val families = listOf("sword","pickaxe","axe","shovel","hoe","helmet","chestplate","leggings","boots")
        val expectedDiamonds = families.map { "minecraft:diamond_$it" }.filterNot { it in exemptions }
        val diamondCraft=manager.recipesOfType(RecipeType.CRAFTING).filter {holder->
            val id=BuiltInRegistries.ITEM.getKey(holder.value().workshopResult(registry).item)
            id.toString() !in exemptions && id.path.startsWith("diamond_") && GearSupport.supported(holder.value().workshopResult(registry))
        }
        check(diamondCraft.isEmpty()){ "Diamond crafting shortcut remains: ${diamondCraft.map {it.recipeId()}}" }
        val plans=WorkshopPlans.forming(level)
        check(plans.none {BuiltInRegistries.ITEM.getKey(it.recipe.workshopResult(registry).item).path.startsWith("diamond_")}) {"Diamond shaping shortcuts: "+plans.filter {BuiltInRegistries.ITEM.getKey(it.recipe.workshopResult(registry).item).path.startsWith("diamond_")}.map {it.id to it.recipe.workshopResult(registry)}}
        val shortcuts = manager.recipesOfType(RecipeType.CRAFTING).filter { holder ->
            val stack = holder.value().workshopResult(registry)
            val id = BuiltInRegistries.ITEM.getKey(stack.item)
            id.namespace == "minecraft" && id.toString() !in exemptions && id.path.startsWith("copper_") && GearSupport.supported(stack)
        }
        check(shortcuts.isEmpty()) { "Copper crafting shortcut: ${shortcuts.map { it.recipeId() }}" }
        for (metal in listOf(ForgeMaterial.TIN, ForgeMaterial.SILVER)) for(part in families) {
            val item=TemperContent.item(metal.key+"_"+part);val stack=ItemStack(item)
            check(GearSupport.supported(stack) && CraftMaterials.identify(stack)==metal)
            if (BuiltInRegistries.ITEM.getKey(item).toString() in exemptions) {
                check(manager.recipesOfType(RecipeType.CRAFTING).any { it.value().workshopResult(registry).item == item }) {
                    "Missing exempt crafting recipe for $item"
                }
            } else check(plans.any {it.recipe.workshopResult(registry).item==item}) {"Missing ${metal.key} shaping recipe: $part"}
            val refined=Craftsmanship.apply(CraftMaterials.stamp(stack,metal),CraftRoll(CraftGrade.FINE,.8,.8,.5,10),"MetalFixture","temperandtang:${metal.key}_"+part)
            check(!refined.isEmpty && Craftsmanship.grade(refined)==CraftGrade.FINE)
            val restored=decodeStack(registry,refined.encodeStack(registry) as CompoundTag)
            check(CraftMaterials.recorded(restored)==metal && restored.maxDamage==refined.maxDamage)
        }
        val tinPick=ItemStack(TemperContent.item("tin_pickaxe"))
        check(tinPick.isCorrectToolForDrops(TemperContent.block("tin_ore").defaultBlockState()))
        check(!tinPick.isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState())) {"Tin bypasses bronze mining progression"}
        TemperAndTang.logger.info("TIN_CATALOG_PASSED: all nine native recipes, forging, saved material/quality and lower-tier mining restrictions")
        val silver=ItemStack(TemperContent.item("silver_ingot"))
        check(WorkshopPlans.stock(silver) && CraftMaterials.identify(silver)==ForgeMaterial.SILVER){"Silver tag mismatch: stock=${WorkshopPlans.stock(silver)} material=${CraftMaterials.identify(silver)}"}
        for(name in listOf("raw_silver","silver_ore","deepslate_silver_ore")) {
            val refining=checkNotNull(WorkshopPlans.heating(ItemStack(TemperContent.item(name)),level)){"Silver cannot be refined: $name"}
            check(refining.output.item==silver.item && refining.output.count==1)
        }
        check(ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(TemperContent.block("silver_ore").defaultBlockState()))
        check(!bronze.isCorrectToolForDrops(TemperContent.block("silver_ore").defaultBlockState()))
        val silverPlans=plans.filter {BuiltInRegistries.ITEM.getKey(it.recipe.workshopResult(registry).item).let {id->id.namespace=="magistuarmory" && id.path.startsWith("silver_")}}
        if ("magistuarmory:silver_" !in exemptions && BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath("magistuarmory","iron_shortsword"))) check(silverPlans.isNotEmpty()){ "Epic Knights silver recipes did not resolve common silver ingots" }
        for(p in silverPlans) {
            check(p.requiresBlueprint)
            check(CraftMaterials.choose(p.recipe.workshopResult(registry),p.ghosts)==ForgeMaterial.SILVER)
        }
        TemperAndTang.logger.info("SILVER_ROUTE_PASSED: ore/raw refinement, iron mining gate, common silver stock, {} Epic Knights blueprint patterns",silverPlans.size)
        val template=ItemStack(TemperContent.item("diamond_upgrade_smithing_template"))
        check(manager.recipes.none {it.value().workshopResult(registry).item==template.item}) {"Structure-only diamond template has a manufacturing recipe"}
        if(TemperAndTang.modLoaded("cataclysm")) {
            val outputs=listOf("ignitium_chestplate","cursium_chestplate","monstrous_helm")
            for(output in outputs) {
                val id=ResourceLocation.parse("cataclysm:smithing/$output")
                val recipe=manager.recipeById(id).orElseThrow().value() as SmithingTransformRecipe
                val ingredients=recipe
                val original=ingredients.workshopBase().variants().first()
                val base=Craftsmanship.apply(
                    CraftMaterials.stamp(original,ForgeMaterial.NETHERITE),
                    CraftRoll(CraftGrade.SUPERIOR,.9,.85,.5,10),"UpgradeFixture","fixture"
                )
                val finished=WeaponFinishes.preview(base,Finish.TEMPERED)
                check(!finished.isEmpty)
                finished.damageValue=7
                finished.set(DataComponents.CUSTOM_NAME,Component.literal("Forged armor"))
                val input=SmithingRecipeInput(ingredients.workshopTemplate().variants().first(),finished,ingredients.workshopAddition().variants().first())
                check(recipe.matches(input,level)) {"Cataclysm's native upgrade no longer matches: $id"}
                val upgraded=recipe.assembleWorkshop(input,registry)
                check(BuiltInRegistries.ITEM.getKey(upgraded.item).toString()=="cataclysm:$output")
                check(Craftsmanship.grade(upgraded)==CraftGrade.SUPERIOR &&
                    Craftsmanship.root(upgraded).stringOrEmpty("finish")==Finish.TEMPERED.key &&
                    upgraded.damageValue==7 && upgraded.get(DataComponents.CUSTOM_NAME)==finished.get(DataComponents.CUSTOM_NAME)) {
                    "Cataclysm's native upgrade lost craftsmanship, finish, wear, or name: $id"
                }
                val defaults=upgraded.item.defaultInstance
                check(Craftsmanship.root(upgraded).intOrZero("origin_durability")==defaults.maxDamage) {"Wrong durability baseline: $id"}
                check(upgraded.get(DataComponents.UNBREAKABLE)==defaults.get(DataComponents.UNBREAKABLE)) {"Unbreakability changed: $id"}
                val modifiers=upgraded.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY)
                check(modifiers.modifiers().any {it.attribute()==Attributes.ARMOR &&
                    it.modifier().id().namespace==TemperAndTang.MOD_ID && it.modifier().id().path.startsWith("craft_armor_")}) {
                    "Cataclysm's upgraded armor has no craftsmanship armor bonus: $id"
                }
            }
            TemperAndTang.logger.info("CATACLYSM_SMITHING_PASSED: {} native upgrades retained quality, finish, wear, name and unbreakability; armor bonuses rebuilt",outputs.size)
        }
        val diamondSeries = mutableMapOf<Item, List<ItemStack>>()
        val cuts = (1..5).map { grade ->
            Lapidary.Cut("diamond", 0, step = 4, misses = 5 - grade, perfect = if (grade == 5) 4 else 0).stack()
        }
        val rejected = listOf(ItemStack(Items.DIAMOND), ItemStack(TemperContent.item("cut_diamond")),
            Lapidary.Cut("diamond", 0, step = 2).stack(), Lapidary.Cut("emerald", 0, step = 4).stack())
        fun reload(stack: ItemStack) = decodeStack(registry, stack.encodeStack(registry) as CompoundTag)
        var upgrades=0;var native=0
        var finishedSword: ItemStack? = null
        for(holder in manager.recipesOfType(RecipeType.SMITHING)) {
            val recipe=holder.value();val output=recipe.workshopResult(registry);val id=BuiltInRegistries.ITEM.getKey(output.item)
            if(!id.path.startsWith("diamond_") || !GearSupport.supported(output) || !recipe.acceptsWorkshopTemplate(template))continue
            check(recipe is SteelUpgradeRecipe) { "Missing cut validation: ${holder.recipeId()}" }
            val base = recipe.base.workshopBase().variants().first()
            if (id.namespace != "minecraft") native++
            val stamped = CraftTraits.stamp(CraftMaterials.stamp(base, ForgeMaterial.STEEL), ForgeTrait.STURDY)
            val forged = Craftsmanship.apply(stamped, CraftRoll(CraftGrade.SUPERIOR,.9,.85,.5,10),"UpgradeFixture","fixture")
            val tool = if (id.namespace == "minecraft" && forged.isMiningTool())
                MiningEdge.PRECISION_I.apply(forged, Lapidary.Cut("quartz", 0, 4, perfect = 4).stack(), 2, 1.0)
            else forged
            val marked = WeaponFinishes.preview(tool, Finish.TEMPERED, .9)
            check(!marked.isEmpty)
            marked.damageValue = 7
            marked.set(DataComponents.CUSTOM_NAME, Component.literal("Preserved steel core"))
            marked.enchant(registry.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING), 2)
            for (stone in rejected) {
                val invalid = SmithingRecipeInput(template, marked, stone)
                check(!recipe.matches(invalid, level)) { "Invalid stone accepted: $stone" }
                check(recipe.assembleWorkshop(invalid, registry).isEmpty) { "Invalid upgrade produced gear" }
            }
            check(!recipe.matches(SmithingRecipeInput(ItemStack(Items.PAPER), marked, cuts.first()), level))
            if (GearSupport.steelCore(base)) {
                check(!recipe.matches(SmithingRecipeInput(template, base, cuts.first()), level)) { "Unforged iron bypasses steel" }
                check(plans.any { plan -> plan.recipe.workshopResult(registry).item == base.item &&
                    plan.ghosts.any { CraftMaterials.identify(it) == ForgeMaterial.STEEL } }) { "Missing steel core: $id" }
            }
            if (CraftMaterials.identify(base) == ForgeMaterial.STEEL) {
                // Native steel has an item ID. It does not need a synthetic steel-core mark.
                val plain = SmithingRecipeInput(template, base, cuts[2])
                check(recipe.matches(plain, level))
                val plainResult = recipe.assembleWorkshop(plain, registry)
                check(plainResult.maxDamage == output.item.defaultInstance.maxDamage)
                check(DiamondCut.recorded(Craftsmanship.root(plainResult)) == DiamondCut.THREE)
            }
            if (output.item == Items.DIAMOND_SWORD) {
                val edged = WeaponFinishes.preview(WeaponFinishes.preview(forged, Finish.KEEN), Finish.KEEN, .95, 2)
                val fitted = WeaponFinishes.preview(edged, Finish.LIGHTENED)
                val steel = WeaponFinishes.preview(fitted, Finish.TEMPERED, .9)
                val profile = FinishProfile.read(Craftsmanship.root(steel))
                check(profile.size == 3 && profile.any { it.finish == Finish.KEEN && it.rank == 2 })
                val input = SmithingRecipeInput(template, reload(steel), cuts.last())
                check(recipe.matches(input, level))
                val upgraded = reload(recipe.assembleWorkshop(input, registry))
                check(FinishProfile.read(Craftsmanship.root(upgraded)) == profile)
                finishedSword = upgraded
            }
            val series = cuts.map { stone ->
                val input = SmithingRecipeInput(template, marked, stone)
                check(recipe.matches(input, level)) { "No steel-to-diamond match: ${holder.recipeId()}" }
                val result = recipe.assembleWorkshop(input, registry)
                check(result.item == output.item)
                check(result.get(DataComponents.ENCHANTMENTS) == marked.get(DataComponents.ENCHANTMENTS))
                reload(result)
            }
            check(DiamondCut.recorded(Craftsmanship.root(marked)) == null)
            verifyCutSeries(series, ForgeMaterial.DIAMOND)
            diamondSeries[output.item] = series
            upgrades++
        }
        val upgraded = diamondSeries.keys.map { BuiltInRegistries.ITEM.getKey(it).toString() }.toSet()
        check(upgraded.containsAll(expectedDiamonds)) { "Missing diamond upgrades: ${expectedDiamonds - upgraded}" }
        if(TemperAndTang.modLoaded("simplyswords") && "simplyswords:diamond_" !in exemptions)check(native>0){"Missing native weapon upgrade recipes"}
        for(item in BuiltInRegistries.ITEM) {
            val stack=ItemStack(item);val id=BuiltInRegistries.ITEM.getKey(item)
            if(id.namespace in setOf("simplyswords","simplymore") && !id.path.matches(Regex("(iron|gold|golden|diamond|netherite)_.+")))check(!GearSupport.supported(stack)){"Unique/runic item accepted: $id"}
        }
        check(manager.recipesOfType(RecipeType.CRAFTING).none {
            val stack = it.value().workshopResult(registry)
            val id = BuiltInRegistries.ITEM.getKey(stack.item)
            id.toString() !in exemptions && id.path.startsWith("netherite_") && GearSupport.supported(stack)
        }) {"Netherite crafting shortcut remains"}
        check(plans.none {!it.polishing && BuiltInRegistries.ITEM.getKey(it.recipe.workshopResult(registry).item).path.startsWith("netherite_")}) {"Netherite equipment shaping shortcut remains"}
        var netheriteUpgrades=0
        var chained = 0
        val netheriteTemplate=ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)
        for(holder in manager.recipesOfType(RecipeType.SMITHING)) {
            val recipe=holder.value();val output=recipe.workshopResult(registry)
            if(!BuiltInRegistries.ITEM.getKey(output.item).path.startsWith("netherite_") || !GearSupport.supported(output) || !recipe.acceptsWorkshopTemplate(netheriteTemplate))continue
            val transform=recipe as? SmithingTransformRecipe?:continue
            val base=transform.workshopBase().variants().firstOrNull()?.copy()?:error("Empty netherite base: ${holder.recipeId()}")
            check(BuiltInRegistries.ITEM.getKey(base.item).path.startsWith("diamond_")){"Netherite skips diamond: ${holder.recipeId()}"}
            val marked=Craftsmanship.apply(CraftMaterials.stamp(base,ForgeMaterial.DIAMOND),CraftRoll(CraftGrade.SUPERIOR,.9,.85,.5,10),"NetheriteFixture","fixture")
            marked.damageValue=7;marked.set(DataComponents.CUSTOM_NAME,Component.literal("Preserved diamond core"))
            val input=SmithingRecipeInput(netheriteTemplate,marked,ItemStack(Items.NETHERITE_INGOT))
            check(recipe.matches(input,level)){"Unreachable netherite upgrade: ${holder.recipeId()}"}
            val result=recipe.assembleWorkshop(input,registry)
            check(result.item==output.item && result.damageValue==7 && Craftsmanship.grade(result)==CraftGrade.SUPERIOR && CraftMaterials.recorded(result)==ForgeMaterial.NETHERITE)
            check(result.get(DataComponents.CUSTOM_NAME)==marked.get(DataComponents.CUSTOM_NAME))
            check(Craftsmanship.root(result).intOrZero("origin_durability")==output.item.defaultInstance.maxDamage)
            check(DiamondCut.recorded(Craftsmanship.root(result)) == null)
            if (output.item == Items.NETHERITE_SWORD) {
                verifySmithingStudy(source, marked)
                if ("minecraft:diamond_sword" in exemptions) {
                    netheriteUpgrades++
                    continue
                }
                val diamond = checkNotNull(finishedSword)
                val swordInput = SmithingRecipeInput(netheriteTemplate, diamond, ItemStack(Items.NETHERITE_INGOT))
                check(recipe.matches(swordInput, level))
                val sword = reload(recipe.assembleWorkshop(swordInput, registry))
                check(FinishProfile.read(Craftsmanship.root(sword)) == FinishProfile.read(Craftsmanship.root(diamond)))
                check(GearStats.rebuild(sword).workshopModifiers() == sword.workshopModifiers())
                TemperAndTang.logger.info("RANKED_UPGRADE_PASSED: three slots, rank and precision survived both upgrades")
            }
            diamondSeries[base.item]?.let { series ->
                val netherite = series.map { diamond ->
                    val upgrade = SmithingRecipeInput(netheriteTemplate, diamond, ItemStack(Items.NETHERITE_INGOT))
                    check(recipe.matches(upgrade, level))
                    val finalGear = recipe.assembleWorkshop(upgrade, registry)
                    check(finalGear.item == output.item)
                    check(finalGear.get(DataComponents.ENCHANTMENTS) == diamond.get(DataComponents.ENCHANTMENTS))
                    check(Craftsmanship.data(finalGear) == Craftsmanship.data(diamond))
                    reload(finalGear)
                }
                verifyCutSeries(netherite, ForgeMaterial.NETHERITE)
                chained++
            }
            netheriteUpgrades++
        }
        check(chained >= expectedDiamonds.size) { "Missing full steel-to-netherite upgrade paths" }
        TemperAndTang.logger.info("DIAMOND_CUT_PASSED: {} full upgrade paths x five grades, saved stats, finish, edge, trait and maker", chained)
        check(netheriteUpgrades>=9){"Missing diamond-to-netherite upgrade families"}
        TemperAndTang.logger.info("NETHERITE_UPGRADES_PASSED: {} diamond bases, required vanilla templates, preserved quality/name/wear, no crafting or shaping shortcuts",netheriteUpgrades)
        val primary=ItemStack(Items.NETHERITE_SCRAP,4);val gold=ItemStack(Items.GOLD_INGOT,4)
        check(WorkshopPlans.heating(primary,level,gold)==null){"Regular hearth allows netherite alloy"}
        val plan=checkNotNull(WorkshopPlans.heating(primary,level,gold,true))
        check(plan.output.item==Items.NETHERITE_INGOT && plan.output.count==1 && plan.additiveCost==4)
        check(HearthProcesses.duration(plan,4)==1200)
        check(WorkshopPlans.heating(primary.copyWithCount(3),level,gold,true)==null)
        check(WorkshopPlans.heating(primary,level,gold.copyWithCount(3),true)==null)
        check(plans.none {it.id==TemperAndTang.id("netherite_refining")}) {"Obsolete billet refinement remains mandatory"}
        check(TemplateLoot.pool(ResourceLocation.withDefaultNamespace("chests/desert_pyramid"))!=null)
        check(TemplateLoot.pool(ResourceLocation.withDefaultNamespace("chests/abandoned_mineshaft"))!=null)
        check(TemplateLoot.pool(ResourceLocation.withDefaultNamespace("blocks/stone"))==null)
        val sample=ItemStack(Items.IRON_PICKAXE)
        val values=CraftGrade.entries.map {grade->Craftsmanship.apply(CraftMaterials.stamp(sample,ForgeMaterial.IRON),CraftRoll(grade,.9,.8,.5,10),"QualityFixture","fixture")}
        check(values.zipWithNext().all {(lo,hi)->lo.maxDamage<hi.maxDamage})
        for((grade,gear) in CraftGrade.entries.zip(values)) {
            val mods=gear.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY).modifiers()
            val mining=mods.firstOrNull {it.modifier().id()==TemperAndTang.id("craft_mining_speed")}?.modifier()?.amount()?:0.0
            check(abs(mining-(grade.mining*TemperAndTang.config.qualityPower.get()+ForgeMaterial.IRON.speed*TemperAndTang.config.materialPower.get()))<.00001)
            val saved=gear.encodeStack(registry);val loaded=decodeStack(registry,saved as CompoundTag)
            check(Craftsmanship.grade(loaded)==grade && loaded.maxDamage==gear.maxDamage)
        }
        TemperAndTang.logger.info("PROGRESSION_VERIFY_PASSED: five grades, bronze mining, {} diamond upgrades ({} native), preserved steel quality, excluded unique/runic gear, counted furnace alloy and direct netherite output",upgrades,native)
    }
}

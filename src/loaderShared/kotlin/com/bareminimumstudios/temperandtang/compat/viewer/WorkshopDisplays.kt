package com.bareminimumstudios.temperandtang.compat.viewer

import com.bareminimumstudios.temperandtang.compat.TemplateLoot
import com.bareminimumstudios.temperandtang.content.Lapidary

import com.bareminimumstudios.temperandtang.platform.workshopBase

import com.bareminimumstudios.temperandtang.platform.workshopTemplate

import com.bareminimumstudios.temperandtang.platform.workshopCookTime
import com.bareminimumstudios.temperandtang.platform.recipeId
import com.bareminimumstudios.temperandtang.platform.recipesOfType
import com.bareminimumstudios.temperandtang.platform.viewerRecipes
import com.bareminimumstudios.temperandtang.platform.variants
import com.bareminimumstudios.temperandtang.platform.workshopIngredient
import com.bareminimumstudios.temperandtang.platform.workshopIngredients
import com.bareminimumstudios.temperandtang.platform.workshopResult

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.smithing.*
import java.util.Locale
import net.minecraft.core.registries.BuiltInRegistries
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.network.chat.Component
import net.minecraft.world.item.*
import net.minecraft.world.item.crafting.*
import net.minecraft.world.level.Level

enum class WorkshopCategory(val station:String) { REFINING("minecraft:furnace"),ALLOYING("alloy_forge"),FORGING("shaping_anvil"),FINISHING("finishing_anvil"),UPGRADING("minecraft:smithing_table"),BLUEPRINTS("shaping_anvil"),
    CUTTING("lapidary_bench"), JEWELRY("lapidary_bench"), ARCHERY("bowyers_bench"), QUENCHING("quenching_trough");
    val key get()=name.lowercase(Locale.ROOT)
    fun icon()=if(station.contains(':'))ItemStack(if(station=="minecraft:furnace")Items.FURNACE else Items.SMITHING_TABLE)else ItemStack(TemperContent.item(station))
}
data class WorkshopDisplay(val id:ResourceLocation,val category:WorkshopCategory,val inputs:List<List<ItemStack>>,val output:ItemStack,val catalysts:List<ItemStack>,val note:String,val detail:String="",val grid:Boolean=false) {
    fun location(index:Int)=if(grid && index<9)(4+index%3*18) to (18+index/3*18)else (if(grid)76 else 4+index*24) to (if(grid)18+(index-9)*20 else 36)
}
/** Shared, read-only projection of the synchronized server recipe graph; viewers never mint outputs or transfer items. */
object WorkshopDisplays {
    // Static viewer pages document the defaults. The handbook shows the current server's locks.
    internal fun studyPages(): List<WorkshopDisplay> = buildList {
        val hammer = ItemStack(TemperContent.item("smithing_hammer"))
        fun page(name: String, gear: ItemStack, supply: ItemStack, result: ItemStack,
                 studies: List<String>, note: String, detail: String) {
            if (result.isEmpty) return
            add(WorkshopDisplay(TemperAndTang.id("viewer/technique/$name"), WorkshopCategory.FINISHING,
                listOf(listOf(gear), listOf(supply)), result, listOf(hammer) + studies.map(BlueprintStudies::sheet),
                note, detail))
        }
        fun sample(item: Item) = Craftsmanship.apply(ItemStack(item),
            CraftRoll(CraftGrade.SUPERIOR, 1.0, 1.0, .5, 10), "", "viewer")
        for (id in TemplateLoot.techniques) {
            if (!TemplateLoot.studyEnabled(id)) continue
            val path = id.substringAfter(':')
            val key = "blueprint.temperandtang.$path"
            val source = TemplateLoot.description(id)
            add(WorkshopDisplay(TemperAndTang.id("viewer/discovery/$path"), WorkshopCategory.BLUEPRINTS,
                emptyList(), BlueprintStudies.sheet(id), buildList {
                    val mode = TemplateLoot.source(path)
                    if (mode.loot) add(ItemStack(Items.CHEST))
                    if (mode.craft) add(ItemStack(Items.CRAFTING_TABLE))
                },
                Component.translatable("temperandtang.study.found", source).string,
                Component.translatable("$key.tip").string + ". Check G for server rules."))
        }
        var pick = sample(Items.IRON_PICKAXE)
        for (edge in MiningEdge.entries) {
            val base = if (edge == MiningEdge.DELICATE) sample(Items.IRON_PICKAXE) else pick
            val stone = Lapidary.Cut(edge.gem, 0, step = 4, misses = 5 - edge.grade,
                perfect = if (edge.grade == 5) 4 else 0).stack()
            val result = edge.apply(base, stone, edge.tools, 1.0)
            val study = if (edge == MiningEdge.DELICATE) "delicate_extraction" else "precision_cutting"
            val required = listOf("temperandtang:$study").filter(TemplateLoot::studyEnabled)
            page(edge.key, base, stone, result, required,
                "${BlueprintStudies.title("temperandtang:$study").string} / Tools ${edge.tools}",
                "Cut ${edge.grade}/5 or better. Aim for ${edge.accuracy}%." + if (required.isEmpty()) "" else " Study once.")
            if (edge != MiningEdge.DELICATE) pick = result
        }
        for (finish in Finish.entries.filter { it != Finish.LIGHTENED }) {
            val normal = when (finish) {
                Finish.TEMPERED -> "temperandtang:advanced_tempering"
                Finish.PLATED -> "temperandtang:reinforced_plate"
                Finish.KEEN -> "temperandtang:honing"
                Finish.OPTIMIZED -> "temperandtang:optimization"
                Finish.WEIGHTED -> "temperandtang:balancing"
                Finish.CUSHIONED -> "temperandtang:cushioning"
                else -> "temperandtang:" + finish.key
            }
            for (nether in listOf(false, true)) {
                if (nether && finish !in setOf(Finish.TEMPERED, Finish.PLATED, Finish.KEEN, Finish.OPTIMIZED)) continue
                val item = when (finish) {
                    Finish.PLATED -> if (nether) Items.NETHERITE_CHESTPLATE else Items.IRON_CHESTPLATE
                    Finish.OPTIMIZED -> if (nether) Items.NETHERITE_PICKAXE else Items.IRON_PICKAXE
                    Finish.CUSHIONED -> Items.IRON_BOOTS
                    Finish.REFRACTORY_LINING, Finish.SHOCK_PADDING, Finish.ANGLED_PLATING, Finish.SPIKED_PLATING -> Items.IRON_CHESTPLATE
                    Finish.DIVING_APPARATUS, Finish.DIVERS_VISOR -> Items.IRON_HELMET
                    Finish.HYDRODYNAMIC_FINS, Finish.INSULATED_SOLES, Finish.REINFORCED_TREADS -> Items.IRON_BOOTS
                    Finish.REBOUND_HEAD -> Items.MACE
                    Finish.RATCHET_LOCK -> Items.CROSSBOW
                    Finish.SILENT_STITCHING -> Items.IRON_LEGGINGS
                    else -> if (nether) Items.NETHERITE_SWORD else Items.IRON_SWORD
                }
                var base = if (finish == Finish.RATCHET_LOCK) ItemStack(item) else sample(item)
                for (rank in 1..finish.ranks) {
                    val result = WeaponFinishes.preview(base, finish, 1.0, rank)
                    if (rank == finish.ranks || !nether) {
                        val step = FinishStep(finish, rank)
                        val required = listOfNotNull(normal, "temperandtang:nether_forging".takeIf { nether }).filter(TemplateLoot::studyEnabled)
                        val suffix = if (nether) "_netherite" else ""
                        val supply = if (step.gemGrade > 0) Lapidary.finished(finish.supply.removePrefix("cut_"), step.gemGrade).stack()
                            else WeaponFinishes.supply(finish)
                        page("${finish.key}_$rank$suffix", base, supply, result, required,
                            "${Component.translatable("temperandtang.finish_name." + finish.key).string}${step.numeral} / Lv. ${step.level} / ${step.accuracy}%",
                            if (finish == Finish.RATCHET_LOCK) "Bowyer quality ${step.bowQuality}% or better."
                            else if (required.isEmpty()) Component.translatable("temperandtang.study.unlocked").string
                            else "Study " + required.joinToString(" and ") { BlueprintStudies.title(it).string } + ".")
                    }
                    base = result
                }
            }
        }
    }

    fun collect(level:Level):List<WorkshopDisplay> {
        val studies = studyPages()
        val recipes = level.viewerRecipes() ?: return studies
        val out=mutableListOf<WorkshopDisplay>();val registry=level.registryAccess()
        fun id(kind:String,source:ResourceLocation)=TemperAndTang.id("viewer/$kind/"+source.namespace+"/"+source.path)
        fun list(item:Item,count:Int=1)=listOf(ItemStack(item,count))
        out.addAll(studies)
        out.addAll(craftPages())
        for(holder in recipes.recipesOfType(RecipeType.SMELTING)) {
            val recipe=holder.value();val inputs=recipe.workshopIngredient().variants().filter(HearthProcesses::listedRefiningInput)
            if(inputs.isEmpty() || !WorkshopPlans.stock(recipe.workshopResult(registry)))continue
            out+=WorkshopDisplay(id("refining",holder.recipeId()),WorkshopCategory.REFINING,listOf(inputs,list(Items.CHARCOAL,ThermalRules.coalCost(recipe.workshopCookTime()))),recipe.workshopResult(registry).copy(),emptyList(),"Smelt ore normally, then heat the ingots at a hearth.")
        }
        for(holder in recipes.recipesOfType(AlloyRecipes.TYPE)) {
            val recipe=holder.value();val advanced=recipe.requiresAdvanced
            out+=WorkshopDisplay(id("alloying",holder.recipeId()),WorkshopCategory.ALLOYING,listOf(recipe.primary.variants().map {it.copyWithCount(recipe.primaryCount)},recipe.additive.variants().map {it.copyWithCount(recipe.additiveCount)},list(Items.CHARCOAL,ThermalRules.coalCost(recipe.cookingTime))),recipe.result.copy(),listOf(ItemStack(TemperContent.item(if(advanced)"nether_alloy_forge"else"alloy_forge"))),if(advanced)"Requires the Nether Alloy Forge."else"Works in either forge.","Charcoal shown as fuel example; any furnace fuel works. Carbon for steel is separate.")
        }
        for(plan in WorkshopPlans.forming(level)) {
            val result=plan.recipe.workshopResult(registry).copy()
            val steel=plan.id.path.startsWith("steel_core/")
            val shown=plan.core()?.let { WorkshopVariants.core(result, it) } ?: result
            // Ordinary layouts can be shared on paper but never need a separate discovery recipe.
            if (plan.requiresBlueprint || plan.id == TemperAndTang.id("bronze_sword"))
                out+=WorkshopDisplay(id("blueprint",plan.id),WorkshopCategory.BLUEPRINTS,listOf(list(TemperContent.item("blank_blueprint"))),Blueprints.make(plan.id.toString(),shown.hoverName),emptyList(),"Select in book · Insert blank · B","Smithing mastery "+TemperAndTang.config.blueprintMastery.get()+" required. Reusable.")
            if (!plan.polishing && !shown.isEmpty) {
                val water = listOf(ItemStack(Items.WATER_BUCKET), ItemStack(TemperContent.item("water_pail")))
                out += WorkshopDisplay(id("quenching", plan.id), WorkshopCategory.QUENCHING,
                    listOf(listOf(ThermalState.workpiece(shown, registry)), water), shown,
                    listOf(ItemStack(TemperContent.item("smithing_tongs"))),
                    "Offhand tongs · Dip hot gear.", "One water charge per quench. Reheat cold workpieces at the hearth.")
            }
            val inputs=(plan.recipe as ShapingRecipe).workshopIngredients().map {it?.variants().orEmpty().flatMap {item->WorkshopVariants.alternatives(item.copy())}}.toMutableList()
            val base=plan.recipe as ShapingRecipe
            val grid=MutableList<List<ItemStack>>(9){emptyList()};val offset=(3-base.width)/2
            for(y in 0 until base.height)for(x in 0 until base.width)grid[y*3+x+offset]=inputs.getOrElse(y*base.width+x){emptyList()}
            val catalysts=mutableListOf(ItemStack(TemperContent.item("smithing_hammer")))
            if(plan.requiresBlueprint)catalysts+=Blueprints.make(plan.id.toString(),shown.hoverName)
            if(!plan.polishing)grid.add(listOf(ItemStack(Items.WATER_BUCKET), ItemStack(TemperContent.item("water_pail"))))
            out+=WorkshopDisplay(id("forging",plan.id),WorkshopCategory.FORGING,grid,shown,catalysts,if(plan.polishing)"${plan.required()} strikes; ${((plan.recipe as PrecisionRefiningRecipe).minimumAccuracy*100).toInt()}% accuracy."else"Heat → strike → water quench.",if(plan.polishing)(plan.recipe as PrecisionRefiningRecipe).failure.let {"Failure recovers ${it.count} × ${it.hoverName.string}. Alloy ingredients are spent."}else if(steel)"Steel core; original weapon identity."else"Quality is rolled from timing and mastery.",true)
        }
        val supports=BuiltInRegistries.ITEM.map {ItemStack(it)}.filter(GearSupport::supported)+WorkshopVariants.examples()
        for(gear in supports)for(finish in Finish.entries) {
            val preview=WeaponFinishes.preview(gear,finish)
            if(preview.isEmpty)continue
            val supply = WeaponFinishes.supply(finish)
            val step = FinishStep(finish, 1)
            val note = if (step.level == 0) "Strike in time with the hammer."
                else "Forged gear, level ${step.level}, aim for ${step.accuracy}%."
            val name = "finishing_" + finish.key + if (WorkshopVariants.key(gear) == "steel_core") "_steel_core" else ""
            out += WorkshopDisplay(id(name, BuiltInRegistries.ITEM.getKey(gear.item)), WorkshopCategory.FINISHING,
                listOf(listOf(gear), listOf(supply)), preview, listOf(ItemStack(TemperContent.item("smithing_hammer"))),
                note, finish.slot.key.replaceFirstChar { it.uppercaseChar() } + " / See G for ranks and costs.")
        }
        val oil = com.bareminimumstudios.temperandtang.platform.itemById(ResourceLocation.fromNamespaceAndPath("rootandremedy", "pressed_oil"))
        for (gear in supports) {
            val stock = Maintenance.sample(Maintenance.material(gear))
            for (supply in listOf(stock, Items.FLINT, oil)) {
                if (supply == Items.AIR) continue
                val worn = gear.copy().also { it.damageValue = it.maxDamage / if (supply == stock) 2 else 8 }
                val repaired = Maintenance.repair(worn, ItemStack(supply), 1.0)
                if (repaired.isEmpty) continue
                val name = when (supply) { Items.FLINT -> "sharpen"; oil -> "oil"; else -> "mend" }
                out += WorkshopDisplay(id(name + "_" + WorkshopVariants.key(gear), BuiltInRegistries.ITEM.getKey(gear.item)),
                    WorkshopCategory.FINISHING, listOf(listOf(worn), list(supply)), repaired,
                    listOf(ItemStack(TemperContent.item("smithing_hammer"))),
                    when (supply) { Items.FLINT -> "Light edge wear only."; oil -> "Light wear · Restore 5–15%."; else -> "Match the gear material." }, "Accurate strikes restore more durability.")
            }
        }
        val cuts = (1..5).map { grade ->
            Lapidary.Cut("diamond", 0, step = 4, misses = 5 - grade, perfect = if (grade == 5) 4 else 0).stack()
        }
        for(holder in recipes.recipesOfType(RecipeType.SMITHING)) {
            val recipe=holder.value() as? SteelUpgradeRecipe?:continue
            val native=recipe.base
            val bases = native.workshopBase().variants().map { if (GearSupport.steelCore(it)) WorkshopVariants.steel(it) else it }
            out += WorkshopDisplay(id("upgrading", holder.recipeId()), WorkshopCategory.UPGRADING,
                listOf(native.workshopTemplate().variants().toList(), bases, cuts),
                recipe.workshopResult(registry).copy(), emptyList(), "Use a finished Cut Diamond.",
                "Cut grade affects durability and performance.")
        }
        return out
    }
}

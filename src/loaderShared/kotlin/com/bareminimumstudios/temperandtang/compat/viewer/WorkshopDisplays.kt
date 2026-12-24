package com.bareminimumstudios.temperandtang.compat.viewer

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
import net.minecraft.world.item.*
import net.minecraft.world.item.crafting.*
import net.minecraft.world.level.Level

enum class WorkshopCategory(val station:String) { REFINING("minecraft:furnace"),ALLOYING("alloy_forge"),FORGING("shaping_anvil"),FINISHING("finishing_anvil"),UPGRADING("minecraft:smithing_table"),BLUEPRINTS("shaping_anvil");
    val key get()=name.lowercase(Locale.ROOT)
    fun icon()=if(station.contains(':'))ItemStack(if(station=="minecraft:furnace")Items.FURNACE else Items.SMITHING_TABLE)else ItemStack(TemperContent.item(station))
}
data class WorkshopDisplay(val id:ResourceLocation,val category:WorkshopCategory,val inputs:List<List<ItemStack>>,val output:ItemStack,val catalysts:List<ItemStack>,val note:String,val detail:String="",val grid:Boolean=false) {
    fun location(index:Int)=if(grid && index<9)(4+index%3*18) to (18+index/3*18)else (if(grid)76 else 4+index*24) to (if(grid)18+(index-9)*20 else 36)
}
/** Shared, read-only projection of the synchronized server recipe graph; viewers never mint outputs or transfer items. */
object WorkshopDisplays {
    fun collect(level:Level):List<WorkshopDisplay> {
        val recipes = level.viewerRecipes() ?: return emptyList()
        val out=mutableListOf<WorkshopDisplay>();val registry=level.registryAccess()
        fun id(kind:String,source:ResourceLocation)=TemperAndTang.id("viewer/$kind/"+source.namespace+"/"+source.path)
        fun list(item:Item,count:Int=1)=listOf(ItemStack(item,count))
        for(holder in recipes.recipesOfType(RecipeType.SMELTING)) {
            val recipe=holder.value();val inputs=recipe.workshopIngredient().variants().filter(HearthProcesses::refinable)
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
            val shown=if(steel)WorkshopVariants.steel(result)else result
            out+=WorkshopDisplay(id("blueprint",plan.id),WorkshopCategory.BLUEPRINTS,listOf(list(TemperContent.item("blank_blueprint"))),Blueprints.make(plan.id.toString(),shown.hoverName),emptyList(),"Choose pattern; press B to scribe.","Smithing mastery "+TemperAndTang.config.blueprintMastery.get()+" required. Reusable.")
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
                else "Forged gear, level 1, aim for 55%."
            val name = "finishing_" + finish.key + if (WorkshopVariants.key(gear) == "steel_core") "_steel_core" else ""
            out += WorkshopDisplay(id(name, BuiltInRegistries.ITEM.getKey(gear.item)), WorkshopCategory.FINISHING,
                listOf(listOf(gear), listOf(supply)), preview, listOf(ItemStack(TemperContent.item("smithing_hammer"))),
                note, finish.slot.key.replaceFirstChar { it.uppercaseChar() } + " / See G for ranks and costs.")
        }
        for (gear in supports) {
            val stock = Maintenance.sample(Maintenance.material(gear))
            for (supply in listOf(stock, Items.FLINT)) {
                if (supply == Items.AIR) continue
                val worn = gear.copy().also { it.damageValue = it.maxDamage / if (supply == Items.FLINT) 8 else 2 }
                val repaired = Maintenance.repair(worn, ItemStack(supply), 1.0)
                if (repaired.isEmpty) continue
                val name = if (supply == Items.FLINT) "sharpen" else "mend"
                out += WorkshopDisplay(id(name + "_" + WorkshopVariants.key(gear), BuiltInRegistries.ITEM.getKey(gear.item)),
                    WorkshopCategory.FINISHING, listOf(listOf(worn), list(supply)), repaired,
                    listOf(ItemStack(TemperContent.item("smithing_hammer"))),
                    if (supply == Items.FLINT) "Light edge wear only." else "Match the gear material.", "Accurate strikes restore more durability.")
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

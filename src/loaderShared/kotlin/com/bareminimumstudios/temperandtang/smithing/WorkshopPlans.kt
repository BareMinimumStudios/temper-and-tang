package com.bareminimumstudios.temperandtang.smithing

import com.bareminimumstudios.temperandtang.platform.assembleWorkshop
import com.bareminimumstudios.temperandtang.platform.recipeById
import com.bareminimumstudios.temperandtang.platform.recipeId
import com.bareminimumstudios.temperandtang.platform.recipesOfType
import com.bareminimumstudios.temperandtang.platform.serverRecipes
import com.bareminimumstudios.temperandtang.platform.variants
import com.bareminimumstudios.temperandtang.platform.workshopIngredients
import com.bareminimumstudios.temperandtang.platform.workshopResult

import com.bareminimumstudios.temperandtang.TemperAndTang
import net.minecraft.core.RegistryAccess
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.*
import net.minecraft.world.level.Level

object WorkshopPlans {
    private val STOCK=TagKey.create(Registries.ITEM,TemperAndTang.id("heatable_stock"))
    fun stock(stack:ItemStack)=!stack.isEmpty && stack.`is`(STOCK)
    fun metal(stack:ItemStack)=stock(stack) || GearSupport.supported(stack)
    fun basicWeapon(stack:ItemStack)=GearSupport.supported(stack)
    fun heatable(stack:ItemStack)=HearthProcesses.refinable(stack) || stock(stack) || ThermalState.blank(stack) || GearSupport.supported(stack)
    data class Heating(val output:ItemStack,val perItem:Int,val nativeRecipe:RecipeHolder<*>?=null,val additiveCost:Int=0,val process:String="heat",val totalTicks:Int=0,val requiresAdvanced:Boolean=false)
    fun heating(stack:ItemStack,level:Level,additive:ItemStack=ItemStack.EMPTY,advanced:Boolean=false):Heating? {
        if(!additive.isEmpty)return HearthProcesses.alloy(stack,additive,level)?.takeIf {advanced || !it.requiresAdvanced}
        if(HearthProcesses.refinable(stack))return HearthProcesses.refine(stack,level)
        if(!heatable(stack))return null
        // Inspect the saved gear without replacing the workpiece on the grate.
        val gear = if (ThermalState.blank(stack)) ThermalState.quenched(stack, level) else stack
        val material = WorkshopRhythm.material(gear)
        val perItem = ThermalRules.heatPerItem(material, TemperAndTang.config.heatingTicks.get())
        return Heating(stack.copy(), perItem)
    }
    data class Forming(val id:ResourceLocation,val recipe:Recipe<*>,val native:Boolean,val choices:List<List<ItemStack>>,val hits:Int,val polishing:Boolean=false) {
        val ghosts = choices.map { it.firstOrNull()?.copyWithCount(1) ?: ItemStack.EMPTY }
        fun core(): ForgeMaterial? = if (id.namespace == "temperandtang" && "_core/" in id.path)
            ForgeMaterial.parse(id.path.substringBefore("_core/")).takeIf { it in CraftMaterials.swordMetals } else null

        fun preview(registry: RegistryAccess): ItemStack {
            val result = recipe.workshopResult(registry)
            return core()?.let { CraftMaterials.stamp(result, it) } ?: result
        }
        fun bookIngredients() = choices.joinToString(" ", transform = ::bookSlot)

        val requiresBlueprint get()=GearSupport.blueprint(recipe.workshopResult(RegistryAccess.EMPTY))
        @Suppress("UNCHECKED_CAST")
        fun matches(grid:List<ItemStack>,level:Level)=(recipe as CraftingRecipe).matches(CraftingInput.of(3,3,grid),level)
        fun assemble(grid:List<ItemStack>,level:Level):ItemStack {
            val result=(recipe as CraftingRecipe).assembleWorkshop(CraftingInput.of(3,3,grid),level.registryAccess())
            return GearTransfer.inherit(result,grid.filter(GearSupport::supported).singleOrNull())
        }
        fun remainders(grid: List<ItemStack>): List<ItemStack> {
            // Minecraft trims empty borders. Return containers to the original anvil slots.
            val positioned = CraftingInput.ofPositioned(3, 3, grid)
            val input = positioned.input()
            val remaining = (recipe as CraftingRecipe).getRemainingItems(input)
            val slots = MutableList(9) { ItemStack.EMPTY }
            for (y in 0 until input.height()) for (x in 0 until input.width()) {
                slots[(y + positioned.top()) * 3 + x + positioned.left()] = remaining[y * input.width() + x]
            }
            return slots
        }
        fun current(level:Level)=level.serverRecipes().recipeById(id).orElse(null)?.value()===recipe
        fun hot(grid: List<ItemStack>, level: Level): Boolean {
            var foundMetal = false
            for (stack in grid) {
                if (!metal(stack)) continue
                if (!ThermalState.hot(stack, level)) return false
                foundMetal = true
            }
            return foundMetal
        }
        fun required()=maxOf(hits,TemperAndTang.config.shapingStrikes.get()).coerceAtMost(40)
        fun output(grid:List<ItemStack>,level:Level,player:Player,clean:Int,accuracy:Double=clean.toDouble()/required()):ItemStack {
            if(recipe is PrecisionRefiningRecipe)return if(accuracy>=recipe.minimumAccuracy)assemble(grid,level) else recipe.failure.copy()
            val assembled = assemble(grid, level)
            // Use the matched recipe for derived tiers. Auxiliary ingredients can be metal too.
            val base = core()?.takeIf { CraftMaterials.swordBase(assembled) != null }
                ?.let { CraftMaterials.stamp(assembled, it) } ?: assembled
            val gear=Craftsmanship.forge(base,accuracy,player,id.toString(),grid)
            return if(gear.isEmpty)gear else ThermalState.unquenched(gear,level)
        }
    }
    fun forming(level:Level):List<Forming> {
        val result=mutableListOf<Forming>()
        for(holder in level.serverRecipes().recipesOfType(ThermalRecipes.TYPE)) {
            val recipe=holder.value() as? ShapingRecipe ?: continue;val output=recipe.workshopResult(level.registryAccess())
            val refining=recipe is PrecisionRefiningRecipe
            if(!GearSupport.supported(output) && !refining)continue
            val choices=ingredientGrid(recipe.workshopIngredients(),recipe.width,recipe.height)?:continue
            if (choices.none { it.any(::metal) }) continue
            val stock = choices.map { it.firstOrNull() ?: ItemStack.EMPTY }
            val pattern = Forming(holder.recipeId(), recipe, false, choices, 0, refining)
            val hits=TemperAndTang.config.shapingStrikes.get()+(if(GearSupport.armor(output))2 else 0)+
                WorkshopRhythm.profile(pattern.preview(level.registryAccess()),stock).extraStrikes
            result.add(pattern.copy(hits = (recipe as? PrecisionRefiningRecipe)?.strikes ?: hits))
        }
        return result.sortedBy {it.id.toString()}
    }
    // Share the forge book format. Only the anvil outline needs a single representative.
    internal fun bookSlot(options: List<ItemStack>): String =
        if (options.isEmpty()) "-" else options.take(16).joinToString("|") {
            BuiltInRegistries.ITEM.getKey(it.item).toString()
        }

    private fun ingredientGrid(ingredients: List<Ingredient?>, width: Int, height: Int): List<List<ItemStack>>? {
        if (width !in 1..3 || height !in 1..3) return null
        val grid = MutableList<List<ItemStack>>(9) { emptyList() }
        val offset = (3 - width) / 2
        for (y in 0 until height) for (x in 0 until width) {
            val ingredient = ingredients.getOrNull(y * width + x) ?: continue
            val options = ingredient.variants().filterNot { it.isEmpty }.distinctBy { it.item }
            if (options.isEmpty()) return null
            // A tag can list a cold alternative before a heatable one.
            grid[y * 3 + x + offset] = options.sortedByDescending(::metal)
        }
        return grid
    }
}

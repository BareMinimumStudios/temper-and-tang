package com.bareminimumstudios.temperandtang.legacy

import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.TransientCraftingContainer
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

typealias SingleRecipeInput = net.minecraft.world.SimpleContainer
typealias SmithingRecipeInput = net.minecraft.world.Container

internal fun <T:net.minecraft.world.item.crafting.Recipe<*>> T.value() = this

internal object CraftingInput {
    fun of(w:Int, h:Int, grid:List<ItemStack>):TransientCraftingContainer {
        val owner=object:AbstractContainerMenu(null,-1) {
            override fun quickMoveStack(player:Player,index:Int) = ItemStack.EMPTY
            override fun stillValid(player:Player) = false
        }
        return TransientCraftingContainer(owner,w,h).apply {
            grid.forEachIndexed { i,stack -> setItem(i,stack.copy()) }
        }
    }
    // 1.20.1 evaluates the full crafting grid, including its empty borders.
    class Positioned(private val grid:TransientCraftingContainer) {
        fun input()=grid
        fun top()=0
        fun left()=0
    }
    fun ofPositioned(w:Int,h:Int,grid:List<ItemStack>) = Positioned(of(w,h,grid))
}
internal fun TransientCraftingContainer.height() = height
internal fun TransientCraftingContainer.width() = width

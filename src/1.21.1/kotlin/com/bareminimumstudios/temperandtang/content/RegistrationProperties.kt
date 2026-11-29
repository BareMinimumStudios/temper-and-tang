package com.bareminimumstudios.temperandtang.content

import net.minecraft.world.item.Item
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockBehaviour

@Suppress("UNUSED_PARAMETER")
internal fun itemProperties(name: String) = Item.Properties()

@Suppress("UNUSED_PARAMETER")
internal fun blockProperties(name: String, original: Block): BlockBehaviour.Properties =
    BlockBehaviour.Properties.ofFullCopy(original)

internal fun copperBlock(): Block = Blocks.COPPER_BLOCK

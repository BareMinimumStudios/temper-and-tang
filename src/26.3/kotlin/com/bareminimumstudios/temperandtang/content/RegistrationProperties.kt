package com.bareminimumstudios.temperandtang.content

import net.minecraft.world.item.Item
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockBehaviour
import com.bareminimumstudios.temperandtang.TemperAndTang
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey

internal fun itemProperties(name: String) =
    Item.Properties().setId(ResourceKey.create(Registries.ITEM, TemperAndTang.id(name)))

internal fun blockProperties(name: String, original: Block): BlockBehaviour.Properties =
    BlockBehaviour.Properties.ofFullCopy(original).setId(ResourceKey.create(Registries.BLOCK, TemperAndTang.id(name)))

internal fun copperBlock(): Block = Blocks.COPPER_BLOCK.weathering().unaffected()

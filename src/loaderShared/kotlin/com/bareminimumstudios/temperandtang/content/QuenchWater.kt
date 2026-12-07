package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.tags.FluidTags
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.BucketItem
import net.minecraft.world.item.MobBucketItem
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.level.block.LiquidBlock
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.phys.BlockHitResult

object QuenchWater {
    private val milkable = setOf("cow", "mooshroom", "goat")

    fun filled(stack: ItemStack): Boolean = stack.`is`(Items.WATER_BUCKET) || stack.item == TemperContent.item("water_pail")

    fun remainder(stack: ItemStack): ItemStack =
        if (stack.`is`(Items.WATER_BUCKET)) ItemStack(Items.BUCKET) else ItemStack.EMPTY

    fun bucket(stack: ItemStack): BucketItem? {
        if (stack.item == TemperContent.item("water_pail")) return Items.WATER_BUCKET as BucketItem
        val key = stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.stringOrEmpty("pail_bucket") ?: return null
        val id = ResourceLocation.tryParse(key) ?: return null
        val item = BuiltInRegistries.ITEM.getOptional(id).orElse(Items.AIR)
        if (item == Items.LAVA_BUCKET || item == Items.BUCKET || item is MobBucketItem) return null
        return item as? BucketItem
    }

    fun pour(level: Level, player: Player, hit: BlockHitResult, stack: ItemStack): Boolean {
        val bucket = bucket(stack) ?: return false
        val target = hit.blockPos.relative(hit.direction)
        if (!level.mayInteract(player, target) || !player.mayUseItemAt(target, hit.direction, stack)) return false
        return !level.isClientSide && bucket.emptyContents(player, level, target, hit)
    }

    fun milk(level: Level, player: Player, target: LivingEntity, hand: InteractionHand): InteractionResult {
        val type = BuiltInRegistries.ENTITY_TYPE.getKey(target.type)
        if (type.namespace != "minecraft" || type.path !in milkable || target.isBaby) return InteractionResult.PASS
        if (!level.isClientSide) {
            val sound = if (type.path == "goat") SoundEvents.GOAT_MILK else SoundEvents.COW_MILK
            level.playSound(null, target.blockPosition(), sound, SoundSource.NEUTRAL, 1f, 1f)
            player.setItemInHand(hand, ItemStack(TemperContent.item("milk_pail")))
        }
        return InteractionResult.SUCCESS
    }

    fun fill(level: Level, player: Player, hit: BlockHitResult, stack: ItemStack): ItemStack? {
        val pos = hit.blockPos
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.direction, stack)) return null
        if (level.getBlockState(pos).block !is LiquidBlock) return null
        val fluid = level.getFluidState(pos)
        if (!fluid.isSource || fluid.`is`(FluidTags.LAVA)) return null
        val bucket = fluid.type.bucket
        if (bucket !is BucketItem || bucket is MobBucketItem || bucket == Items.BUCKET || bucket == Items.LAVA_BUCKET) return null
        val filled = ItemStack(TemperContent.item(if (bucket == Items.WATER_BUCKET) "water_pail" else "fluid_pail"))
        if (bucket != Items.WATER_BUCKET) {
            val id = BuiltInRegistries.ITEM.getKey(bucket).toString()
            filled.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().also { it.putString("pail_bucket", id) }))
        }
        if (!level.isClientSide) {
            if (!level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())) return null
            level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1f, 1f)
        }
        return filled
    }
}

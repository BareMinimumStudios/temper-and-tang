package com.bareminimumstudios.temperandtang.compat

import com.bareminimumstudios.temperandtang.content.PailWear
import com.bareminimumstudios.temperandtang.content.TemperContent
import net.minecraft.core.NonNullList
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemUtils
import net.minecraft.world.item.Items
import net.minecraft.world.item.MilkBucketItem
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf
import net.minecraft.world.level.block.state.properties.IntegerProperty
import net.minecraft.world.level.gameevent.GameEvent

// Only the 1.21.1 Meadow block entities implement these adapters.
interface MeadowPress {
    fun canAddMilk(level: Level, stack: ItemStack): Boolean
    fun addMilk(stack: ItemStack)
    fun getMilk(): ItemStack
}

interface MeadowPot {
    fun getResult(): ItemStack
    fun getResultContainer(): ItemStack
    fun temperAfterTake(level: Level)
}

object MeadowDairy {
    private const val MILK = "meadow_milk"
    private const val POURS = "temperandtang_pours"
    private fun id(path: String) = ResourceLocation.fromNamespaceAndPath("meadow", path)
    private val buckets = listOf("", "sheep", "goat", "buffalo", "warped", "grain", "amethyst")
        .associateWith { id(if (it.isEmpty()) "wooden_milk_bucket" else "wooden_${it}_milk_bucket") }

    val models = buckets.keys.filter { it.isNotEmpty() }.associateWith {
        ResourceLocation.fromNamespaceAndPath("temperandtang", "meadow/${it}_milk_pail")
    }

    private fun available(milk: String) = buckets[milk]?.let { BuiltInRegistries.ITEM.containsKey(it) } == true

    fun variants() = models.keys.filter(::available).map { filled(it) }

    fun hint(stack: ItemStack): String? {
        val milk = kind(stack)
        if (!available(milk)) return null
        return if (milk.isEmpty()) "tooltip.meadow_plain" else "tooltip.meadow_special"
    }

    fun model(stack: ItemStack) = models[kind(stack)]

    private fun kind(stack: ItemStack) = stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getString(MILK).orEmpty()

    fun name(stack: ItemStack): Component? {
        val milk = kind(stack)
        return if (milk.isNotEmpty() && milk in buckets)
            Component.translatable("item.temperandtang.milk_pail.$milk") else null
    }

    private fun filled(milk: String): ItemStack {
        val full = ItemStack(TemperContent.item("milk_pail"))
        if (milk.isNotEmpty()) CustomData.update(DataComponents.CUSTOM_DATA, full) { it.putString(MILK, milk) }
        return full
    }

    private fun fill(player: Player, hand: InteractionHand, milk: String) {
        val empty = player.getItemInHand(hand)
        val full = PailWear.copy(empty, filled(milk))
        player.setItemInHand(hand, ItemUtils.createFilledResult(empty.copy(), player, full))
    }

    // Null falls through to vanilla cow, goat and mooshroom handling without Meadow.
    fun milk(level: Level, player: Player, target: LivingEntity, hand: InteractionHand): InteractionResult? {
        if (target.isBaby) return null
        val milk = when (BuiltInRegistries.ENTITY_TYPE.getKey(target.type).toString()) {
            "minecraft:goat" -> "goat"
            "minecraft:sheep" -> "sheep"
            "meadow:water_buffalo" -> "buffalo"
            "meadow:wooly_cow" -> {
                // Only the warped variant (Meadow's saved variant 2) gives warped milk.
                val data = CompoundTag()
                target.addAdditionalSaveData(data)
                if (data.getInt("Variant") == 2) "warped" else ""
            }
            else -> return null
        }
        if (!available(milk)) return null
        if (!level.isClientSide) {
            fill(player, hand, milk)
            val sound = if (milk == "goat") SoundEvents.GOAT_MILK else SoundEvents.COW_MILK
            level.playSound(null, target.blockPosition(), sound, SoundSource.NEUTRAL, 1f, 1f)
        }
        return InteractionResult.sidedSuccess(level.isClientSide)
    }

    private fun bucket(stack: ItemStack): ItemStack? {
        val key = buckets[kind(stack)] ?: return null
        return BuiltInRegistries.ITEM.getOptional(key).orElse(null)?.defaultInstance
    }

    private fun plainPail(stack: ItemStack) =
        stack.item is MilkBucketItem && stack.item == TemperContent.item("milk_pail") && kind(stack).isEmpty()

    fun ingredient(input: ItemStack): ItemStack =
        if (plainPail(input)) bucket(input) ?: input else input

    fun ingredients(inputs: List<ItemStack>): List<ItemStack> =
        if (inputs.any(::plainPail)) inputs.map(::ingredient) else inputs

    fun remainders(inputs: List<ItemStack>) =
        inputs.filter(::plainPail).map { it to PailWear.emptyAfterUse(it) }

    fun waterInput(stack: ItemStack): ItemStack =
        if (stack.item == TemperContent.item("water_pail"))
            BuiltInRegistries.ITEM.getOptional(id("wooden_water_bucket")).orElse(null)?.defaultInstance ?: stack
        else stack

    fun waterRemainder(stack: ItemStack, player: Player, original: ItemStack): ItemStack = when {
        stack.item != TemperContent.item("water_pail") -> original
        player.isCreative -> ItemStack.EMPTY
        else -> PailWear.emptyAfterUse(stack)
    }

    // A rejected water pour must not fall through to placing water on the pot.
    fun rejectSpill(ctx: UseOnContext): InteractionResult {
        if (ctx.itemInHand.item != TemperContent.item("water_pail")) return InteractionResult.PASS
        val block = BuiltInRegistries.BLOCK.getKey(ctx.level.getBlockState(ctx.clickedPos).block)
        return if (block == id("cookpot") || block == id("cooking_frame")) InteractionResult.FAIL
        else InteractionResult.PASS
    }

    fun use(ctx: UseOnContext): InteractionResult {
        val player = ctx.player ?: return InteractionResult.PASS
        val level = ctx.level
        val pos = ctx.clickedPos
        val state = level.getBlockState(pos)
        val block = BuiltInRegistries.BLOCK.getKey(state.block)
        if (block.namespace != "meadow") return InteractionResult.PASS
        val stack = ctx.itemInHand
        val empty = stack.item == TemperContent.item("wooden_pail")
        when (block.path) {
            "cheese_form" -> {
                if (empty) return InteractionResult.PASS
                val press = level.getBlockEntity(pos) as? MeadowPress ?: return InteractionResult.PASS
                // Preserve the exact sample in a batch started with a vanilla milk bucket.
                val native = if (kind(stack).isEmpty() && press.getMilk().item == Items.MILK_BUCKET)
                    Items.MILK_BUCKET.defaultInstance else bucket(stack) ?: return InteractionResult.FAIL
                if (!press.canAddMilk(level, native)) return InteractionResult.FAIL
                if (!level.isClientSide) {
                    press.addMilk(native)
                    // Meadow stores one sample per batch, including across saves.
                    CustomData.update(DataComponents.CUSTOM_DATA, press.getMilk()) {
                        it.putInt(POURS, it.getInt(POURS) + 1)
                    }
                }
            }
            "milk_can" -> {
                if (!empty && kind(stack).isNotEmpty()) return InteractionResult.FAIL
                val key = state.block.stateDefinition.getProperty("fill_level") as? IntegerProperty
                    ?: return InteractionResult.PASS
                val next = state.getValue(key) + if (empty) -1 else 1
                if (next !in key.possibleValues) return InteractionResult.FAIL
                if (!level.isClientSide) {
                    if (!level.setBlockAndUpdate(pos, state.setValue(key, next))) return InteractionResult.FAIL
                    if (empty) fill(player, ctx.hand, "")
                }
            }
            "cookpot", "cooking_frame" -> {
                if (!empty) return InteractionResult.PASS
                val upper = state.hasProperty(DOUBLE_BLOCK_HALF) && state.getValue(DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER
                val base = if (upper) pos.below() else pos
                val pot = level.getBlockEntity(base) as? MeadowPot ?: return InteractionResult.PASS
                val result = pot.getResult()
                if (result.isEmpty) return InteractionResult.PASS
                val container = pot.getResultContainer()
                val milk = when (BuiltInRegistries.ITEM.getKey(result.item)) {
                    buckets["grain"] -> "grain"
                    buckets["amethyst"] -> "amethyst"
                    else -> return InteractionResult.PASS
                }
                if (!container.isEmpty && BuiltInRegistries.ITEM.getKey(container.item) != id("wooden_bucket"))
                    return InteractionResult.PASS
                if (!level.isClientSide) {
                    result.shrink(1)
                    pot.temperAfterTake(level)
                    fill(player, ctx.hand, milk)
                }
            }
            else -> return InteractionResult.PASS
        }
        if (!level.isClientSide) {
            if (!empty && !player.isCreative) player.setItemInHand(ctx.hand, PailWear.emptyAfterUse(stack))
            val sound = if (empty) SoundEvents.BUCKET_FILL else SoundEvents.BUCKET_EMPTY
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 1f, 1f)
            level.gameEvent(player, if (empty) GameEvent.FLUID_PICKUP else GameEvent.FLUID_PLACE, pos)
        }
        return InteractionResult.sidedSuccess(level.isClientSide)
    }

    // Breaking an unfinished press must not also refund Meadow buckets for milk
    // that was poured from a pail. Leave the native portion of mixed batches intact.
    fun filterDrops(sample: ItemStack, drops: NonNullList<ItemStack>) {
        var pours = sample.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getInt(POURS) ?: return
        if (pours <= 0) return
        val iterator = drops.iterator()
        while (iterator.hasNext()) {
            val drop = iterator.next()
            if (!ItemStack.isSameItemSameComponents(drop, sample)) continue
            if (pours > 0) {
                iterator.remove()
                pours--
            } else {
                CustomData.update(DataComponents.CUSTOM_DATA, drop) { it.remove(POURS) }
            }
        }
    }
}

package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import com.bareminimumstudios.temperandtang.platform.workshopMessage
import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.level.Level
import net.minecraft.world.phys.BlockHitResult

internal object Lapidary {
    private val stones by lazy { mapOf(
        Items.AMETHYST_SHARD to "amethyst", Items.EMERALD to "emerald",
        Items.LAPIS_LAZULI to "lapis", Items.QUARTZ to "quartz", Items.DIAMOND to "diamond"
    ) }
    private val stages = listOf("chip", "facet", "facet", "polish")

    data class Cut(val stone: String, val seed: Int, val step: Int = 0, val misses: Int = 0) {
        val done get() = step == stages.size
        val target get() = (seed + step * (if (seed < 4) 1 else 3)) % 4
        val grade get() = 5 - misses
        fun tap(section: Int): Cut {
            require(!done && section in 0..3)
            return copy(step = step + 1, misses = misses + if (target == section) 0 else 1)
        }

        fun description(): Component {
            val name = Component.translatable("temperandtang.gem.$stone")
            return if (done) Component.translatable("temperandtang.gem.finished", name, grade)
            else Component.translatable("temperandtang.gem.${stages[step]}", name, target + 1)
        }

        fun stack(): ItemStack {
            val result = ItemStack(TemperContent.item(if (done) "cut_gem" else "rough_gem"))
            result.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
                putString("stone", stone)
                putInt("path", seed)
                putInt("step", step)
                putInt("misses", misses)
            }))
            result.set(DataComponents.ITEM_NAME, description())
            return result
        }
    }

    fun read(stack: ItemStack): Cut? {
        val data = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return null
        val cut = Cut(data.stringOrEmpty("stone"), data.intOrZero("path"),
            data.intOrZero("step"), data.intOrZero("misses"))
        return cut.takeIf { it.stone in stones.values && it.seed in 0..7 &&
            it.step in 0..stages.size && it.misses in 0..it.step &&
            stack.item == TemperContent.item(if (it.done) "cut_gem" else "rough_gem") }
    }

    fun use(level: Level, pos: BlockPos, player: Player, hand: InteractionHand, hit: BlockHitResult): Boolean {
        val stack = player.getItemInHand(hand)
        val stone = stones[stack.item]
        if (stone == null && stack.item != TemperContent.item("rough_gem")) return false
        if (level.isClientSide || player.isSpectator || !level.mayInteract(player, pos)) return true
        if (stack.count != 1 || (stone != null && !ItemStack.isSameItemSameComponents(stack, ItemStack(stack.item)))) {
            player.workshopMessage(Component.translatable("temperandtang.gem.single"), true)
            return true
        }
        val section = (if (hit.location.x - pos.x >= .5) 1 else 0) +
            (if (hit.location.z - pos.z >= .5) 2 else 0)
        val current = if (stone == null) read(stack) ?: return true else null
        val next = current?.tap(section) ?: Cut(requireNotNull(stone), level.random.nextInt(8))
        player.setItemInHand(hand, next.stack())
        player.workshopMessage(next.description(), true)
        val pitch = if (current == null) 1f else if (section == current.target) 1.4f else .6f
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, .65f, pitch)
        return true
    }
}

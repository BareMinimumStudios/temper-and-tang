package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.platform.intOrZero
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import com.bareminimumstudios.temperandtang.platform.workshopMessage
import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.Registries
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.EquipmentSlotGroup
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.item.component.ItemAttributeModifiers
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

    private val silver = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/silver"))

    fun ring(cut: Cut, gold: Boolean): ItemStack {
        require(cut.done)
        val metal = if (gold) "gold" else "silver"
        val result = ItemStack(TemperContent.item("${metal}_ring"))
        val attribute = when (cut.stone) {
            "diamond" -> Attributes.ARMOR
            "emerald" -> Attributes.LUCK
            "lapis" -> Attributes.BLOCK_BREAK_SPEED
            "quartz" -> Attributes.ATTACK_SPEED
            else -> Attributes.KNOCKBACK_RESISTANCE
        }
        val amount = when (cut.stone) {
            "diamond", "emerald" -> .2
            "lapis" -> .02
            else -> .01
        } * cut.grade
        val operation = if (cut.stone == "quartz" || cut.stone == "lapis")
            AttributeModifier.Operation.ADD_MULTIPLIED_BASE else AttributeModifier.Operation.ADD_VALUE
        val mods = ItemAttributeModifiers.builder()
        mods.add(attribute, AttributeModifier(TemperAndTang.id("ring/gem"), amount, operation), EquipmentSlotGroup.OFFHAND)
        val bonus = if (gold) Attributes.LUCK else Attributes.ARMOR
        mods.add(bonus, AttributeModifier(TemperAndTang.id("ring/band"), .5,
            AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.OFFHAND)
        result.set(DataComponents.ATTRIBUTE_MODIFIERS, mods.build())
        result.set(DataComponents.ITEM_NAME, Component.translatable("temperandtang.gem.${metal}_ring",
            Component.translatable("temperandtang.gem.${cut.stone}"), cut.grade))
        return result
    }

    private fun setStone(level: Level, pos: BlockPos, player: Player, gem: ItemStack) {
        val cut = read(gem) ?: return
        val band = player.offhandItem
        val gold = band.item == Items.GOLD_INGOT
        if ((!gold && !band.`is`(silver)) || !ItemStack.isSameItemSameComponents(band, ItemStack(band.item))) {
            player.workshopMessage(Component.translatable("temperandtang.gem.band"), true)
            return
        }
        val result = ring(cut, gold)
        if (!player.isCreative) band.shrink(1)
        player.setItemInHand(InteractionHand.MAIN_HAND, result)
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, .35f, 1.35f)
    }

    fun use(level: Level, pos: BlockPos, player: Player, hand: InteractionHand, hit: BlockHitResult): Boolean {
        val stack = player.getItemInHand(hand)
        if (hand == InteractionHand.MAIN_HAND && stack.item == TemperContent.item("cut_gem")) {
            if (!level.isClientSide && !player.isSpectator && level.mayInteract(player, pos) && stack.count == 1)
                setStone(level, pos, player, stack)
            return true
        }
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

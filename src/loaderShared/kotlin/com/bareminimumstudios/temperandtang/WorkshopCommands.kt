package com.bareminimumstudios.temperandtang

import com.bareminimumstudios.temperandtang.content.*
import com.bareminimumstudios.temperandtang.platform.canVerifyWorkshop
import com.bareminimumstudios.temperandtang.platform.storageItems
import com.bareminimumstudios.temperandtang.smithing.*
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.ItemStack

/** Shared command tree. No recipe, discovery, XP or station state is written by the test commands. */
internal object WorkshopCommands {
    private const val PREFIX = "temperandtang.command."
    private val benchSkills = mapOf("cutting" to "cutting", "jewelry" to "setting", "bowyer" to "bowyer")

    fun attach(root: LiteralArgumentBuilder<CommandSourceStack>): LiteralArgumentBuilder<CommandSourceStack> {
        val mastery = Commands.literal("mastery").executes { report(it.source, null) }
        for (key in listOf("smithing") + Specialty.entries.map { it.name.lowercase() } + benchSkills.keys) {
            mastery.then(Commands.literal(key).executes { report(it.source, key) })
        }
        val technique = Commands.literal("technique").requires(::canEdit)
        for ((key, max) in CreativeWorkshop.techniques()) {
            technique.then(Commands.literal(key)
                .executes { ctx -> change(ctx.source) { CreativeWorkshop.technique(it, key, 1) } }
                .then(Commands.argument("rank", IntegerArgumentType.integer(1, max)).executes { ctx ->
                    change(ctx.source) { CreativeWorkshop.technique(it, key, IntegerArgumentType.getInteger(ctx, "rank")) }
                }))
        }
        val grade = Commands.literal("grade")
        for (value in CraftGrade.entries) {
            grade.then(Commands.literal(value.key).executes { ctx ->
                change(ctx.source) { CreativeWorkshop.grade(it, value, ctx.source.playerOrException.scoreboardName) }
            })
        }
        val trait = Commands.literal("trait")
        for (value in ForgeTrait.entries) {
            trait.then(Commands.literal(value.key).executes { ctx ->
                change(ctx.source) { CreativeWorkshop.trait(it, value) }
            })
        }
        val fitting = Commands.literal("fitting")
        for (value in BowFitting.entries) {
            fitting.then(Commands.literal(value.name.lowercase()).executes { ctx ->
                change(ctx.source) { CreativeWorkshop.fit(it, value) }
            })
        }
        val jewel = Commands.literal("jewel").then(Commands.argument("grade", IntegerArgumentType.integer(1, 5))
            .executes { ctx ->
                val player = ctx.source.playerOrException
                val sample = CreativeWorkshop.jewel(player.mainHandItem, IntegerArgumentType.getInteger(ctx,"grade"), player.scoreboardName)
                if (sample.isEmpty) return@executes fail(ctx.source, "jewel")
                val label = sample.hoverName
                if (player.inventory.storageItems().none { it.isEmpty } || !player.inventory.add(sample)) return@executes fail(ctx.source, "space")
                ctx.source.sendSuccess({ Component.translatable(PREFIX+"sample", label) }, false)
                1
            })
        return root.then(mastery).then(technique).then(Commands.literal("creative").requires(::canEdit)
            .then(grade).then(trait).then(fitting).then(jewel))
    }

    private fun canEdit(source: CommandSourceStack): Boolean {
        val player = source.entity as? ServerPlayer ?: return false
        return !player.isSpectator && (player.isCreative || source.canVerifyWorkshop())
    }

    private fun fail(source: CommandSourceStack, key: String): Int {
        source.sendFailure(Component.translatable(PREFIX + key))
        return 0
    }

    private fun change(source: CommandSourceStack, transform: (ItemStack) -> ItemStack): Int {
        val player = source.playerOrException
        val held = player.mainHandItem
        if (held.isEmpty || held.count != 1 || ThermalState.pending(held)) return fail(source, "hold")
        val result = transform(held.copy())
        if (result.isEmpty) return fail(source, "incompatible")
        player.setItemInHand(InteractionHand.MAIN_HAND, result)
        source.sendSuccess({ Component.translatable(PREFIX+"updated", result.hoverName) }, false)
        return 1
    }

    private fun report(source: CommandSourceStack, selected: String?): Int {
        val player = source.playerOrException
        val data = SmithingProgress.get(source.server)
        fun show(key: String, xp: Long, level: Int, cap: Int = 20) {
            if (selected != null && selected != key) return
            val next = if (cap == 10) level * 10L else CraftRules.nextLevelXp(level)
            val tail = if (level >= cap) Component.translatable(PREFIX+"max")
                else Component.translatable(PREFIX+"remaining", next - xp)
            source.sendSuccess({ Component.translatable(PREFIX+"progress", Component.translatable(PREFIX+key), level, cap, xp, tail) }, false)
        }
        show("smithing", data.xp(player.uuid), data.level(player.uuid))
        for (trade in Specialty.entries) {
            val level = data.specialties.level(player.uuid, trade)
            show(trade.name.lowercase(), data.specialties.xp(player.uuid, trade), level)
            if (selected == trade.name.lowercase() && level in 5..19) {
                source.sendSuccess({ Component.translatable("temperandtang.train.trade", if (level >= 10) 70 else 50) }, false)
            }
        }
        for ((name, key) in benchSkills) {
            val xp = player.workshopPoints(key)
            show(name, xp.toLong(), if (name == "bowyer") BowyerProgress.level(xp) else 1 + xp / 10, 10)
        }
        if (selected != null) {
            val hint = when (selected) {
                "jewelry" -> player.jewelryTraining().let {
                    when (it.level) {
                        in 1..4 -> "first"
                        in 5..7 -> "inlay"
                        in 8..9 -> "pair"
                        else -> null
                    }
                }
                "cutting" -> when (player.workshopPoints("cutting")) {
                    in 0..39 -> "cut_first"
                    in 40..69 -> "cut_mid"
                    in 70..89 -> "cut_late"
                    else -> null
                }
                "bowyer" -> when (player.workshopPoints("bowyer")) {
                    in 0..59 -> "bow"
                    in 60..89 -> "frames"
                    else -> null
                }
                else -> null
            }
            if (hint != null) {
                val training = player.jewelryTraining()
                source.sendSuccess({ Component.translatable("temperandtang.train.$hint", training.rings, training.necklaces) }, false)
            }
        }
        return 1
    }
}

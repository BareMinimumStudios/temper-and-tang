package com.bareminimumstudios.temperandtang

import com.bareminimumstudios.temperandtang.platform.canVerifyWorkshop

import com.bareminimumstudios.temperandtang.platform.itemById
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty

import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.smithing.CraftRules
import com.bareminimumstudios.temperandtang.smithing.Finish
import com.bareminimumstudios.temperandtang.smithing.FinishProfile
import com.bareminimumstudios.temperandtang.smithing.Craftsmanship
import com.bareminimumstudios.temperandtang.smithing.FinishRules
import com.bareminimumstudios.temperandtang.smithing.Specialty
import com.bareminimumstudios.temperandtang.smithing.SmithingProgress
import com.bareminimumstudios.temperandtang.smithing.WeaponFinishes
import com.mojang.brigadier.CommandDispatcher
import com.mojang.serialization.JsonOps
import com.pockyl.diegesis.api.Diegesis
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import net.minecraft.tags.TagKey
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.item.enchantment.Enchantments

object TemperCommands {
    fun register(dispatcher: CommandDispatcher<CommandSourceStack>) {
        dispatcher.register(Commands.literal("temperandtang").requires {it.canVerifyWorkshop()}.then(Commands.literal("verify_progression").executes {context->
            try {ProgressionVerification.run(context.source);context.source.sendSuccess({Component.literal("Progression verification passed.")},false);1}
            catch(failure:Exception){TemperAndTang.logger.error("PROGRESSION_VERIFY_FAILED",failure);context.source.sendFailure(Component.literal("Progression verification failed: "+failure.message));0}
        }))
        dispatcher.register(Commands.literal("temperandtang")
            .then(Commands.literal("mastery").executes { context ->
                val player=context.source.playerOrException
                val data=SmithingProgress.get(context.source.server)
                val level=data.level(player.uuid)
                context.source.sendSuccess({if(level>=20) Component.translatable("temperandtang.craft.mastery_max",level,data.xp(player.uuid)) else Component.translatable("temperandtang.craft.mastery_status",level,data.xp(player.uuid),CraftRules.nextLevelXp(level))},false)
                context.source.sendSuccess({
                    Component.translatable("temperandtang.craft.specialties", *Specialty.entries.map {
                        data.specialties.level(player.uuid, it)
                    }.toTypedArray())
                }, false)
                1
            })
            .then(Commands.literal("verify_workshops").requires {it.canVerifyWorkshop()}.executes {context -> WorkshopVerification.start(context.source);1})
            .then(Commands.literal("verify_refining").requires {it.canVerifyWorkshop()}.executes {context -> CraftVerification.startRefining(context.source);1})
            .then(Commands.literal("verify_metallurgy").requires {it.canVerifyWorkshop()}.executes {context -> CraftVerification.startMetallurgy(context.source);1})
            .then(Commands.literal("verify_thermal").requires {it.canVerifyWorkshop()}.executes { context -> ThermalVerification.start(context.source); 1 })
            .then(Commands.literal("verify_station").requires {it.canVerifyWorkshop()}.executes { context ->
                StationVerification.start(context.source)
                1
            })
            .then(Commands.literal("verify").requires {it.canVerifyWorkshop()}.executes { context ->
                try {
                    verify(context.source)
                    RecipeVerification.verify(context.source)
                    HotHandlingVerification.verify(context.source)
                    CraftVerification.verify(context.source)
                    RangedVerification.run(context.source)
                    context.source.sendSuccess({ Component.literal("Temper & Tang verification passed: station, materials, finishes, preservation and non-stacking.") }, false)
                    TemperAndTang.logger.info("TEMPER_VERIFY_PASSED")
                    1
                } catch (failure: Exception) {
                    context.source.sendFailure(Component.literal("Temper & Tang verification failed: " + failure.message))
                    TemperAndTang.logger.error("TEMPER_VERIFY_FAILED", failure)
                    0
                }
            }))
    }
    private fun verify(source: CommandSourceStack) {
        check(Diegesis.stationType(TemperAndTang.id("finishing_anvil")).isPresent) { "Station not registered" }
        (TemperContent.items.keys + TemperContent.blocks.keys).forEach { check(TemperContent.item(it) != Items.AIR) { "Missing item $it" } }
        val original = ItemStack(Items.IRON_SWORD)
        original.damageValue = 10
        original.enchant(source.server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 2)
        original.set(DataComponents.CUSTOM_NAME, Component.literal("Preserved name"))
        val foreign = CompoundTag().also { it.putString("other_mod", "preserved") }
        original.set(DataComponents.CUSTOM_DATA, CustomData.of(foreign))
        for (finish in Finish.basicFinishes) {
            val result = WeaponFinishes.preview(original, finish)
            check(!result.isEmpty) { "No result for $finish" }
            check(result.damageValue == original.damageValue) { "Finishing repaired damage" }
            check(result.get(DataComponents.CUSTOM_NAME) == original.get(DataComponents.CUSTOM_NAME)) { "Custom name lost" }
            check(result.get(DataComponents.CUSTOM_DATA)?.copyTag()?.stringOrEmpty("other_mod") == "preserved") { "Foreign data lost" }
            check(result.get(DataComponents.ENCHANTMENTS) == original.get(DataComponents.ENCHANTMENTS)) { "Enchantment lost" }
            check(result.get(DataComponents.MAX_DAMAGE) == FinishRules.maximumDurability(original.getOrDefault(DataComponents.MAX_DAMAGE, original.maxDamage), FinishRules.effect(finish, TemperAndTang.config.balance())))
            val ops = source.server.registryAccess().createSerializationContext(JsonOps.INSTANCE)
            val saved = ItemStack.CODEC.encodeStart(ops, result).getOrThrow()
            val restored = ItemStack.CODEC.parse(ops, saved).getOrThrow()
            // Codecs normalize default components; compare the persisted representation.
            val resaved = ItemStack.CODEC.encodeStart(ops, restored).getOrThrow()
            check(saved == resaved) { "Finish failed persistence roundtrip" }
            check(WeaponFinishes.preview(result, finish).isEmpty) { "Same finish applied twice" }
        }
        check(original.get(DataComponents.CUSTOM_DATA)?.copyTag()?.contains("temperandtang") == false) { "Preview changed original" }
        check(original.damageValue == 10)
        val steps = listOf(Finish.KEEN to .6, Finish.TEMPERED to .8, Finish.WEIGHTED to 1.0)
        fun fitted(order: List<Pair<Finish, Double>>) = order.fold(original) { stack, (finish, score) ->
            WeaponFinishes.preview(stack, finish, score).also { check(!it.isEmpty) }
        }
        val full = fitted(steps)
        val reversed = fitted(steps.reversed())
        val profile = FinishProfile.read(Craftsmanship.root(full))
        check(profile.size == 3 && profile == FinishProfile.read(Craftsmanship.root(reversed)))
        check(full.maxDamage == reversed.maxDamage && full.get(DataComponents.ATTRIBUTE_MODIFIERS) == reversed.get(DataComponents.ATTRIBUTE_MODIFIERS))
        check(full.damageValue == 10 && full.enchantments == original.enchantments)
        check(WeaponFinishes.preview(full, Finish.LIGHTENED).isEmpty == !TemperAndTang.config.allowRefinishing.get())
        val legacy = Craftsmanship.root(full).copy().also { it.remove("finishes") }
        check(FinishProfile.read(legacy).single().finish == Finish.WEIGHTED)
        val context = source.server.registryAccess().createSerializationContext(JsonOps.INSTANCE)
        val encoded = ItemStack.CODEC.encodeStart(context, full).getOrThrow()
        check(FinishProfile.read(Craftsmanship.root(ItemStack.CODEC.parse(context, encoded).getOrThrow())) == profile)
        TemperAndTang.logger.info("FINISH_SLOTS_PASSED: legacy, order, precision, conflicts and persistence")
        for (metal in listOf("tin", "bronze")) {
            check(ItemStack(TemperContent.item(metal + "_ingot")).`is`(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/" + metal)))) { "Missing common material tag" }
        }
        if (TemperAndTang.modLoaded("simplyswords") && TemperAndTang.config.simplySwords.get()) {
            val swordId = ResourceLocation.fromNamespaceAndPath("simplyswords", "iron_longsword")
            val sword = ItemStack(itemById(swordId))
            check(WeaponFinishes.accepts(sword)) { "Simply Swords weapon not accepted" }
            TemperAndTang.logger.info("TEMPER_COMPAT_VERIFY_PASSED: Simply Swords acceptance through standalone equipment support")
        }
    }
}

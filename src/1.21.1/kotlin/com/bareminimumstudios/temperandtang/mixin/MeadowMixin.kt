package com.bareminimumstudios.temperandtang.mixin

import com.bareminimumstudios.temperandtang.compat.MeadowDairy
import com.bareminimumstudios.temperandtang.compat.MeadowPot
import com.bareminimumstudios.temperandtang.compat.MeadowPress
import com.llamalad7.mixinextras.injector.ModifyExpressionValue
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import com.llamalad7.mixinextras.sugar.Share
import com.llamalad7.mixinextras.sugar.ref.LocalRef
import java.util.Optional
import net.minecraft.core.NonNullList
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntity
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.Pseudo
import org.spongepowered.asm.mixin.Shadow
import org.spongepowered.asm.mixin.gen.Invoker
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

@Pseudo
@Mixin(targets = ["net.satisfy.meadow.core.block.entity.CheeseFormBlockEntity"], remap = false)
abstract class MeadowPressMixin : MeadowPress {
    @Inject(method = ["drops"], at = [At("RETURN")])
    private fun temperPailDrops(cir: CallbackInfoReturnable<NonNullList<ItemStack>>) {
        MeadowDairy.filterDrops(getMilk(), cir.returnValue)
    }
}

@Pseudo
@Mixin(targets = ["net.satisfy.meadow.core.block.entity.CookingCauldronBlockEntity"], remap = false)
abstract class MeadowPotMixin : MeadowPot {
    @Invoker(value = "afterTake", remap = false)
    abstract override fun temperAfterTake(level: Level)

    // Only compare against the native bucket. The actual pail remains in the
    // ingredient slot, so pulling it back out before cooking costs nothing.
    @WrapOperation(method = ["interact"], at = [At(value = "INVOKE", target = "isIngredient")], remap = false)
    private fun temperPotInput(level: Level, input: ItemStack, original: Operation<Boolean>): Boolean =
        original.call(level, MeadowDairy.ingredient(input))

    @WrapOperation(method = ["interact"], at = [At(value = "INVOKE", target = "findFill")], remap = false)
    private fun temperPotWater(input: ItemStack, original: Operation<Optional<*>>): Optional<*> =
        original.call(MeadowDairy.waterInput(input))

    @ModifyExpressionValue(method = ["interact"], at = [At(value = "INVOKE", target = "remainderStack")], remap = false)
    private fun temperWaterReturn(original: ItemStack, level: Level, player: Player, hand: InteractionHand, stack: ItemStack): ItemStack =
        MeadowDairy.waterRemainder(stack, player, original)

    @Shadow abstract fun getIngredients(): NonNullList<ItemStack>
    @Shadow protected abstract fun popOut(level: Level, stack: ItemStack)

    @Inject(method = ["finish"], at = [At("HEAD")])
    private fun temperBeforeCook(ci: CallbackInfo, @Share("pails") pails: LocalRef<List<Pair<ItemStack, ItemStack>>>) {
        pails.set(MeadowDairy.remainders(getIngredients()))
    }

    @Inject(method = ["finish"], at = [At("RETURN")])
    private fun temperAfterCook(ci: CallbackInfo, @Share("pails") pails: LocalRef<List<Pair<ItemStack, ItemStack>>>) {
        val world = (this as BlockEntity).level ?: return
        for ((source, remainder) in pails.get()) {
            if (source.isEmpty && !remainder.isEmpty) popOut(world, remainder)
        }
    }
}

@Pseudo
@Mixin(targets = ["net.satisfy.meadow.core.recipes.CookingCauldronRecipe"], remap = false)
abstract class MeadowCookingRecipeMixin {
    @WrapMethod(method = ["allocate"], remap = false)
    private fun temperPotMilk(inputs: List<ItemStack>, original: Operation<IntArray?>): IntArray? =
        original.call(MeadowDairy.ingredients(inputs))
}

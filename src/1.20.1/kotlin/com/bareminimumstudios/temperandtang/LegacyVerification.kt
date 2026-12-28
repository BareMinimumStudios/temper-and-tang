package com.bareminimumstudios.temperandtang

import com.bareminimumstudios.temperandtang.smithing.*
import com.bareminimumstudios.temperandtang.compat.TemplateLoot
import com.bareminimumstudios.temperandtang.legacy.legacyFinishes
import com.bareminimumstudios.temperandtang.station.Tiller
import com.bareminimumstudios.temperandtang.platform.workshopModifiers
import com.bareminimumstudios.temperandtang.platform.frameDuration
import net.fabric_extras.ranged_weapon.api.AttributeModifierIDs
import net.minecraft.nbt.CompoundTag
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.station.JewelerStation
import com.bareminimumstudios.temperandtang.platform.jewelryModifiers
import com.bareminimumstudios.temperandtang.platform.storageItems
import com.bareminimumstudios.temperandtang.content.TemperContent
import net.minecraft.core.BlockPos
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.commands.CommandSourceStack
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

internal object LegacyVerification {
    fun run(source: CommandSourceStack) {
        WorkshopChecks.verify(source)
        check("temperandtang:rebound_head" !in TemplateLoot.techniques)
        check("temperandtang:hardened_point" in TemplateLoot.techniques)
        check(Finish.REBOUND_HEAD !in legacyFinishes)
        check(legacyFinishes.none { WeaponFinishes.supply(it).isEmpty })
        // Check loaded loot tables. A correct mining tier alone doesn't guarantee a raw drop.
        val stone = ItemStack(Items.STONE_PICKAXE)
        val tin = ItemStack(TemperContent.item("tin_pickaxe"))
        val bronze = ItemStack(TemperContent.item("bronze_pickaxe"))
        val pick = ItemStack(Items.IRON_PICKAXE)
        for (ore in listOf(Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE)) {
            val state = ore.defaultBlockState()
            check(!stone.isCorrectToolForDrops(state) && !tin.isCorrectToolForDrops(state))
            check(bronze.isCorrectToolForDrops(state) && pick.isCorrectToolForDrops(state))
        }
        check(!bronze.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()))
        val silk = pick.copy().apply { enchant(Enchantments.SILK_TOUCH, 1) }
        for (metal in listOf("tin", "silver")) {
            for (prefix in listOf("", "deepslate_")) {
                val ore = TemperContent.block(prefix + metal + "_ore")
                val state = ore.defaultBlockState()
                check(stone.isCorrectToolForDrops(state) == (metal == "tin"))
                check(bronze.isCorrectToolForDrops(state) == (metal == "tin"))
                check(pick.isCorrectToolForDrops(state))
                fun drop(tool: ItemStack) =
                    Block.getDrops(state, source.level, BlockPos.ZERO, null, null, tool).single().item
                check(drop(pick) == TemperContent.item("raw_" + metal)) { "Missing raw drop for $ore" }
                check(drop(silk) == ore.asItem()) { "Incorrect Silk Touch drop for $ore" }
            }
        }
        for (stone in Lapidary.names) {
            val gem = Lapidary.finished(stone, 5)
            for (kind in listOf("ring", "necklace")) {
                val jewel = Lapidary.jewel(gem, "gold", kind, "masterwork", 10, "SmithFixture")
                val copy = ItemStack.of(jewel.save(CompoundTag()))
                check(ItemStack.matches(jewel, copy) && jewelryModifiers(copy).single().amount() > 0)
                check(jewelryModifiers(Lapidary.jewel(gem, "gold", kind, "inlaid", 10, "SmithFixture")).isEmpty())
            }
        }
        // Use independent sessions and inventories, even when both players are cutting the same gem.
        verifyLoupe(source)
        val first = CraftVerification.Fixture(source, "lapidary_bench")
        val second = CraftVerification.Fixture(source, "lapidary_bench")
        val cut = Lapidary.Cut("diamond", 2, grain = 1468)
        val input = cut.stack()
        val press = CompoundTag().apply { putInt("step", 0); putInt("tilt", 110) }
        for (bench in listOf(first, second)) {
            bench.put(JewelerStation.stone, input)
            bench.press("3", data = press)
            check(bench.state.getControl("pass") > 0f) { "Wheel did not engage" }
            check(!bench.logic.mayTake(bench.context, bench.player, JewelerStation.stone))
            check(!bench.logic.mayPlace(bench.context, bench.player, JewelerStation.stone, input))
        }
        first.close()
        first.close()
        check(first.count(input.item) == 1 && first.state.getControl("pass") == 0f) { "Closed bench: inventory=${first.count(input.item)}, bound=${first.state.isBound("stone")}, stone=${first.state.getItem(JewelerStation.stone)}, pass=${first.state.getControl("pass")}" }
        check(first.player.inventory.storageItems().single { it.item == input.item }.let { Lapidary.read(it) } == cut)
        check(second.state.getControl("pass") > 0f)
        second.put(JewelerStation.stone, ItemStack.EMPTY)
        check(second.state.getControl("pass") == 0f)
        second.close()


        val original = ItemStack(Items.IRON_SWORD)
        original.damageValue = 10
        original.orCreateTag.putString("foreign", "preserved")
        for (finish in Finish.basicFinishes) {
            val result = WeaponFinishes.preview(original, finish)
            val restored = ItemStack.of(result.save(CompoundTag()))
            check(!restored.isEmpty && restored.damageValue == 10 && restored.maxDamage == result.maxDamage)
            check(restored.tag?.getString("foreign") == "preserved")
            check(ItemStack.matches(result, restored))
        }
        for (frame in BowPattern.entries) {
            val weapon = frame.create()
            val baseDamage = weapon.workshopModifiers().modifiers()
                .first { it.modifier().id() == AttributeModifierIDs.WEAPON_DAMAGE_ID }.modifier().amount()
            val cross = frame.crossbow

            val board = Tiller(false, -1, 2, cross, false)
            repeat(12) {
                if (board.stage==Tiller.Stage.DONE) return@repeat
                val op=Tiller.Fit.forStage(board.stage)
                val pull=board.stage==Tiller.Stage.TEST || board.stage==Tiller.Stage.STRING
                for (i in 0..12) {
                    val x=when { op!=null->op.x+op.length*op.dx*i/12;pull->0;else->board.side*(12+(if(cross)41 else 54)*i/12) }
                    val y=when { op!=null->op.y+op.length*op.dy*i/12;pull->12+(Tiller.drawGoal(board.stage)-12)*i/12;else->Tiller.edge(board.stage,x,board.left,board.right,cross) }
                    if(i==0)board.grab(x,y) else board.move(x,y)
                    board.tick()
                    if(i==12)board.release(x,y)
                }
            }
            check(board.stage==Tiller.Stage.DONE && board.quality==100 && board.tension==100)
            BowCraft.finish(weapon,board,10,"Range",frame)
            for (step in BowFitting.entries) if (BowCraft.next(weapon)==step) BowCraft.upgrade(weapon,step,5,100)
            val restored = ItemStack.of(weapon.save(CompoundTag()))
            check(BowCraft.record(restored) != null && BowCraft.next(restored) == null)
            check(frameDuration(restored) != null && ItemStack.matches(weapon, restored))
            val mods = restored.workshopModifiers().modifiers()
            val damage = mods.filter { it.modifier().id() == AttributeModifierIDs.WEAPON_DAMAGE_ID }
            val expected = baseDamage + (if (cross) 1.0 else 0.0) + frame.damageDelta / 100.0 +
                BowFitting.entries.sumOf { it.bonus(100) } / 100.0
            check(damage.isNotEmpty() && kotlin.math.abs(damage.first().modifier().amount() - expected) < .001 && damage.distinctBy { it.slot() }.size == damage.size &&
                damage.map { it.modifier().amount() }.distinct().size == 1) {
                "Missing or duplicated damage for $frame: $mods"
            }
        }
        TemperAndTang.logger.info("LEGACY_VERIFY_PASSED: jeweler session isolation, return on close, jewelry bonuses, finish and frame upgrades, modifiers, wear and NBT")
    }
}

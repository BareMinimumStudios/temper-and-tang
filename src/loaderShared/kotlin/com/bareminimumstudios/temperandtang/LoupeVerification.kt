package com.bareminimumstudios.temperandtang

import com.bareminimumstudios.temperandtang.content.DopRules
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.station.JewelerStation
import net.minecraft.commands.CommandSourceStack
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import com.bareminimumstudios.temperandtang.content.jewelryTraining
import net.minecraft.nbt.CompoundTag
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.component.CustomData

internal fun verifyLoupe(source: CommandSourceStack) {
    fun setting(before: String, style: Int, ring: Boolean, after: String) {
        val bench = CraftVerification.Fixture(source, "lapidary_bench")
        check(bench.player.addTag("temperandtang.setting.$before"))
        bench.put(JewelerStation.stone, Lapidary.finished("diamond", 5).stack())
        bench.put(JewelerStation.ingot, ItemStack(Items.GOLD_INGOT))
        bench.state.setControl("kind", if (ring) 0f else 1f)
        bench.state.setControl("style", style.toFloat())
        bench.press("work")
        check(bench.state.getItem(JewelerStation.stone).isEmpty)
        val actual = bench.player.jewelryTraining().encoded
        check(actual == after) { "Jewelry training $before -> $actual, expected $after" }
        bench.close()
    }
    setting("39", 0, true, "40")
    setting("40", 0, true, "40")
    setting("70", 1, true, "71.1")
    setting("80.10", 1, true, "80.10")
    setting("80.10", 1, false, "81.10")
    setting("89.10", 1, false, "90")
    TemperAndTang.logger.info("TRAINING_VERIFY_PASSED: basic cap, both setting types, final Masterwork unlock")
    for (stone in Lapidary.names) for (seed in 0..7) {
        val precise = DopRules.stone(stone).precise
        val raw = Lapidary.Cut(stone, seed)
        val single = raw.finishPass(0, 0).finishPass(100, 0).finishPass(100, 0).finishPass(100, 0)
        check(single.grade == 3 && checkNotNull(single.accept()).grade == 3)
        val polish = checkNotNull(single.select(raw.target))
        val band = DopRules.band(polish)
        for (failed in listOf(polish.finishPass(precise - 1, 0), polish.finishPass(0, 0),
            polish.finishPass(100, -band - 1), polish.finishPass(100, band + 1))) {
            check(failed.done && failed.grade == 2 && failed.flaws == 1)
            val saved = checkNotNull(Lapidary.read(failed.stack()))
            check(saved.done && saved.grade == 2 && saved.select(raw.target) == null)
        }
        check(polish.finishPass(precise, 0).grade == 4)
        var cut = raw
        repeat(4) {
            check(!cut.reviewing && cut.select(cut.target) == null)
            cut = cut.finishPass(0, 0)
        }
        check(cut.reviewing && !cut.correcting && cut.availableFaces == 15)
        check(runCatching { cut.finishPass(100, 0) }.isFailure)
        for (face in listOf(2, 0, 3, 1)) {
            val selected = checkNotNull(cut.select(face))
            check(Lapidary.read(selected.stack()) == selected && selected.target == face)
            check(selected.select(face) == null && selected.accept() == null)
            val missed = selected.finishPass(precise - 1, 0)
            check(missed.cloudy(face) && !missed.canSelect(face))
            check(missed.grade == (cut.grade - 1).coerceAtLeast(1))
            if (cut.availableFaces == 15) {
                // Missing at the grade floor must not create a hidden penalty.
                var recover = missed
                for (other in 0..3) if (other != face) {
                    recover = checkNotNull(recover.select(other)).finishPass(100, 0)
                }
                check(recover.done && recover.grade == 3 && recover.flaws == 1)
            }
            if (!missed.done) check(Lapidary.read(missed.stack()) == missed)
            cut = selected.finishPass(precise, 0)
            check(!cut.cloudy(face) && !cut.canSelect(face))
        }
        check(cut.done && cut.grade == 4 && cut.flaws == 0)
    }

    val bench = CraftVerification.Fixture(source, "lapidary_bench")
    val pair = Lapidary.Cut("lapis", 0).finishPass(0, 0).finishPass(100, 0)
        .finishPass(0, 0).finishPass(100, 0)
    // An older unfinished stone retained only the first face and the total flaw count.
    val old = pair.stack()
    val legacy = checkNotNull(old.get(DataComponents.CUSTOM_DATA)).copyTag()
    legacy.remove("cloudyFaces")
    legacy.remove("spentFaces")
    legacy.putInt("cloudyFace", 1)
    old.set(DataComponents.CUSTOM_DATA, CustomData.of(legacy))
    val restored = checkNotNull(Lapidary.read(old))
    check(restored.canSelect(0) && restored.flaws == 2 && restored.reviewing)
    check(Lapidary.read(restored.stack()) == restored)
    fun read() = checkNotNull(Lapidary.read(bench.state.getItem(JewelerStation.stone)))
    fun choose(face: Int) = bench.press("select_facet", data = CompoundTag().apply { putInt("face", face) })
    bench.put(JewelerStation.stone, pair.stack())
    val start = CompoundTag().apply { putInt("step", 4); putInt("tilt", 0) }
    bench.press("1", data = start)
    check(bench.state.getControl("pass") == 0f)
    for (invalid in listOf(0, 2, 4, 5)) choose(invalid)
    check(read() == pair)
    choose(3)
    choose(1)
    bench.press("accept_cut")
    check(read().repairFace == 2)
    bench.press("1", data = start)
    check(bench.state.getControl("pass") == 0f)
    bench.press("3", data = start)
    check(bench.state.getControl("pass") > 0f)
    bench.close()
    check((0 until 36).any { Lapidary.read(bench.player.inventory.getItem(it)) == pair.select(2) })
    val failed = checkNotNull(pair.select(2)).finishPass(0, 0)
    check(pair.grade == 2 && failed.grade == 1)
    val resumed = checkNotNull(Lapidary.read(failed.stack()))
    check(resumed == failed && resumed.select(2) == null)
    val mixed = checkNotNull(resumed.select(0)).finishPass(100, 0)
    check(mixed.done && mixed.flaws == 1 && mixed.grade == 2)
    check(checkNotNull(resumed.select(0)).finishPass(0, 0).grade == 1)
    // An older in-progress stone has a spent face but no recorded penalty.
    val previous = failed.stack()
    val tag = checkNotNull(previous.get(DataComponents.CUSTOM_DATA)).copyTag()
    tag.remove("repairPenalty")
    previous.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
    val prior = checkNotNull(Lapidary.read(previous))
    check(prior.grade == 2 && prior.select(2) == null)
    tag.putInt("repairPenalty", -1)
    previous.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
    check(Lapidary.read(previous) == null)
    val next = CraftVerification.Fixture(source, "lapidary_bench")
    next.put(JewelerStation.stone, failed.stack())
    next.press("select_facet", data = CompoundTag().apply { putInt("face", 3) })
    check(Lapidary.read(next.state.getItem(JewelerStation.stone)) == failed)
    next.press("accept_cut")
    next.press("accept_cut")
    val result = checkNotNull(Lapidary.read(next.state.getItem(JewelerStation.stone)))
    check(result.done && result.flaws == 2 && result.grade == failed.grade)
    next.close()
    TemperAndTang.logger.info("LOUPE_VERIFY_PASSED: 10 stones, 8 paths, grade loss, floor, recovery, individual attempts and finalization")
}

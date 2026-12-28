package com.bareminimumstudios.temperandtang

import com.bareminimumstudios.temperandtang.content.DopRules
import com.bareminimumstudios.temperandtang.content.Lapidary
import com.bareminimumstudios.temperandtang.station.JewelerStation
import net.minecraft.commands.CommandSourceStack
import net.minecraft.nbt.CompoundTag
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.component.CustomData

internal fun verifyLoupe(source: CommandSourceStack) {
    for (stone in Lapidary.names) for (seed in 0..7) {
        val precise = DopRules.stone(stone).precise
        var cut = Lapidary.Cut(stone, seed)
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
    val next = CraftVerification.Fixture(source, "lapidary_bench")
    next.put(JewelerStation.stone, failed.stack())
    next.press("select_facet", data = CompoundTag().apply { putInt("face", 3) })
    check(Lapidary.read(next.state.getItem(JewelerStation.stone)) == failed)
    next.press("accept_cut")
    next.press("accept_cut")
    val result = checkNotNull(Lapidary.read(next.state.getItem(JewelerStation.stone)))
    check(result.done && result.flaws == 2 && result.grade == failed.grade)
    next.close()
    TemperAndTang.logger.info("LOUPE_VERIFY_PASSED: 10 stones, 8 paths, selection, individual attempts and finalization")
}

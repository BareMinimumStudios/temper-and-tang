# Minecraft 1.20.1 backport

This is a local development target for Temper & Tang 0.10.2. The existing 1.21.1 and 26.3 build paths stay separate.

## Build

Use the repository's Gradle wrapper with a Java 21 Gradle runtime and a Java 17 toolchain. From the repository root run

```sh
./gradlew -PminecraftTarget=1.20.1 clean assemble test
```

On Windows use `gradlew.bat "-PminecraftTarget=1.20.1" clean assemble test`. Both release-shaped jars go to `build/libs`. Use one matching jar per installation, on both the server and client.

## Tested combinations

| Loader | Dependencies used in testing |
| --- | --- |
| Fabric Loader 0.20.1 | Fabric API 0.92.12, Fabric Language Kotlin 1.14.2, Trinkets 3.7.2 |
| Forge 47.4.20 | Kotlin for Forge 4.13.0, Curios 5.14.1 |

Both use Java 17, Diegesis 1.0.0-beta.35, Fzzy Config 0.7.7 and Ranged Weapon API 2.3.4 for the matching loader and game version.

## Differences from newer releases

- This target uses Forge on the Forge side. Do not install a NeoForge jar.
- Minecraft 1.20.1 has no vanilla mace, wind charge or trial chamber. Rebound Head is unavailable. Hardened Point uses stronghold libraries and treasure bastions.
- Vanilla 1.20.1 has no resin clump. Existing amber items and all ten gem definitions remain available. Cutting amber from raw material needs a provider for `minecraft:resin_clump`.
- Item data uses 1.20.1 NBT and attribute UUIDs. Do not downgrade a newer world. Recipes, advancements and loot tables are converted at build time. External packs must use 1.20.1 formats and plural data directories.

## Verification

Run `temperandtang verify_workshops` from the dedicated server console **in a disposable test world** with default settings. The tests temporarily force chunks, place stations at height 280 and use simulated station users. Allow at least 65 seconds at 20 TPS. Check both `LEGACY_VERIFY_PASSED` and `WORKSHOP_VERIFY_PASSED` in the server log.

The first check covers two independent jeweler sessions, returning a gem on close, ring and necklace bonuses, finishing, all four advanced frames and their fittings, and saved item data. The second exercises 20 timed workshop batches, including leaving and reopening, fuel containers, cancellation, duplicate collection and station placement in four orientations.

Before release, play through the full Survival progression on both loaders. Check mouse input and page turns, equip jewelry in real accessory slots, compare damage and draw timing on the range, and verify optional mod integrations. The automated checks do not cover those end to end.

# Minecraft 1.20.1

Temper & Tang for Minecraft 1.20.1 runs on Fabric and Forge with Java 17.

## Build

Use the repository's Gradle wrapper with a Java 21 Gradle runtime and a Java 17 toolchain. From the repository root run

```sh
./gradlew -PminecraftTarget=1.20.1 clean assemble test
```

On Windows use `gradlew.bat "-PminecraftTarget=1.20.1" clean assemble test`. Gradle puts the jars in `build/libs`. Use one matching jar per installation, on both the server and client.

For full verification and staging, use `./scripts/build.ps1 -Minecraft 1.20.1` or `bash scripts/build.sh -PminecraftTarget=1.20.1`. Both write to `build/release/1.20.1`. See [release preparation](RELEASING.md) for workflow and loader selection.

## Tested combinations

| Loader | Dependencies used in testing |
| --- | --- |
| Fabric Loader 0.20.1 | Fabric API 0.92.12, Fabric Language Kotlin 1.14.2, Trinkets 3.7.2 |
| Forge 47.4.20 | Kotlin for Forge 4.13.0, Curios 5.14.1 |

We tested both loaders with Java 17, Diegesis 1.0.0-beta.36, Fzzy Config 0.7.7 and Ranged Weapon API 2.3.4 for the matching loader and game version.

## Differences from newer releases

- This target uses Forge on the Forge side. Do not install a NeoForge jar.
- Minecraft 1.20.1 has no vanilla mace, wind charge or trial chamber. The Creative tab and finishing recipes omit Rebound Head, leaving 23 blueprint sheets. Hardened Point drops in stronghold libraries (20%) and bastion treasure chests (45%).
- Vanilla 1.20.1 has no resin clump. Existing amber items and all ten gem definitions remain available. Cutting amber from raw material needs a provider for `minecraft:resin_clump`.
- Item data uses 1.20.1 NBT and attribute UUIDs. Do not downgrade a newer world. Recipes, advancements and loot tables are converted at build time. External packs must use 1.20.1 formats and plural data directories.

## Verification

Run `temperandtang verify_workshops` from the dedicated server console **in a disposable test world** with default settings. The tests temporarily force chunks, place stations at height 280 and use simulated station users. Allow at least 65 seconds at 20 TPS. Check both `LEGACY_VERIFY_PASSED` and `WORKSHOP_VERIFY_PASSED` in the server log.

The first check covers the available techniques and their supplies, tool tiers, ordinary and Silk Touch drops from both forms of tin and silver ore, two independent jeweler sessions, returning a gem on close, ring and necklace bonuses, finishing, all four advanced frames and their fittings, and saved item data. The second exercises 20 timed workshop batches, including leaving and reopening, fuel containers, cancellation, duplicate collection and station placement in four orientations.

## Survival verification

Fabric and Forge ran in separate Java 17 server directories. Each run started a new Peaceful Survival world on seed 0 with an empty inventory. A temporary driver located resources, moved a server player, accelerated world ticks and sent timed actions directly to the workstations. Materials came from the world. The driver and tick changes are absent from the clean builds.

| Check | Expected result on each loader |
| --- | --- |
| First tools | Gather oak and cobblestone. Mine tin with stone, smelt the raw tin and copper, then cast 12 bronze ingots in two batches. |
| Mining gate | Make the hammer, hearth, shaping anvil, pail and trough. Heat, shape and quench a bronze pickaxe. Stone cannot harvest iron. Bronze can. |
| Steel and finishing | Smelt 43 raw iron. Cast steel, make a sword and pickaxe, then repair the worn sword with flint at the Finishing Anvil. |
| Jewelry | Mine lapis, cut two gems and set an iron ring and necklace. |
| Archery | Recover string from mineshaft webs, then assemble a bow and crossbow. |
| Diamond | Find an upgrade template in a chest minecart. Reject an uncut diamond, cut one to 5/5 and upgrade the steel pickaxe at a smithing table. |
| Netherite | Mine obsidian, build a portal and return with five ancient debris. Smelt them, build the Nether Alloy Forge and cast one ingot with the remaining four scraps and four gold ingots. |

Both loaders passed the route with the mining fixes in 17be544. Fabric finished at world tick 119,851 and Forge at 121,123. Each run attempted an immediate second collection after all 18 station outputs. All 36 repeat requests returned empty. Separate clean builds passed the loaded ore checks and all 20 timed workshop batches per loader. The shared unit suite passed 51 tests.

The route covers server progression through the first netherite ingot. Before release, check mouse input and page turns, equip jewelry in real accessory slots, compare damage and draw timing on the range, and verify optional mod integrations. The scripted tests do not measure human timing or cover hostile combat.

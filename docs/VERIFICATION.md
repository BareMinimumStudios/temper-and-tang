# Verification

Tests use separate copies for each Minecraft version and loader.

## 0.10.7 finishing and handbook checks

All six builds passed the resource, model and artifact checks. Each Minecraft target passed 61 shared tests. Each packaged JAR was checked against its release manifest and loaded in its own automated client with a disposable world and integrated server.

- All six builds passed checks for the six starter finishes at 44% and 45%, the five rank II blueprint requirements, the single-rank grip and same-rank attempts below, at and above the existing score. The original item stayed intact.
- On both 1.20.1 loaders, an isolated station test checked a blocked upgrade, switching to rework, conceding an unreachable attempt, one material spent, one point of hammer wear and the previous accuracy retained.
- On both loaders for 1.21.1 and 26.3, the in-game station scenarios also checked rework after reopening, clearing progress on a tool change, improved accuracy without mastery, failed mining edges, guest actions and single collection.
- All clients checked handbook selection, rebinding, the book icon and retained anvil contents. A separate NeoForge 1.21.1 test moved the pointer across rendered pages for the Finishing Anvil, Quenching Trough, Jeweler's Bench and Bowyer's Bench using test station views. The selected recipe changed only on deliberate input.

### Dedicated multiplayer

All six builds passed the following checks. Each ran on its own loopback server with two automated Survival clients, a copied test world and separate player data. The server and both clients used the same 0.10.7 JAR, checked against the release manifest. The tests supplied the equipment, honing compound and experience levels.

- Open the handbook at two Finishing Anvils at once. Choose different recipes, rebind G to K on one client and use the book icon on the other. Check that selections stay independent and neither anvil spends materials while browsing.
- Try to open the occupied anvil from the opposite side. Verify that the second player stays outside. Strike six times for Honed Edge I, then close and reopen before collecting. Check for one finished iron sword, one compound spent and six points of hammer wear. Reopen after collection and check that the output stays empty.
- Start with Honed Edge I at 99.9% accuracy. Confirm a player without the unlock cannot strike for rank II. Switch to rework with R, take one strike and let the previous score go out of reach. Disconnect the player, have the other player inspect the same anvil and try to strike, then reconnect the owner. Only the owner resumes the attempt. Conceding with R spends one compound and one point of hammer durability and preserves the original score.

On Fabric 1.20.1, 1.21.1 and 26.3 we also pressed Space and R while reading, moved the selection with the arrow keys and pinned a recipe. The focused book kept those inputs away from the anvil. Reopening restored the bookmark on the client that pinned it and left the other client's bookmarks alone.

### Fabric 26.3 on Windows

The two-player station checks passed with two processors exposed to each client. A separate four-processor run under Windows event tracing also passed, including the reconnect during rework. In earlier four-processor attempts, a client exited during play, before joining or after reconnecting. The dedicated servers stayed up.

To isolate the exits, we ran Fabric Loader 0.19.5 and Java 25 with two automated clients per server on fresh worlds. Resource reloads reproduced `0xC0000005` twice with empty mods folders and `0xC0000409` with only the six dependencies installed. Both codes occurred without Temper & Tang. With 0.10.7 installed and two processors per client, both clients completed six reloads each.

The native exits remain unexplained. The same exit code can have different causes, and the hidden-window and input automation remained in place for the controls. The processor limit was a test setting only.

### New Test upgrade on NeoForge 1.21.1

We used a copied New Test world, an automated Survival player and supplied equipment and experience. The profile had 285 enabled mod JARs, including Diegesis 1.0.0-beta.37. The 0.10.7 JAR matched its release manifest. In the final run all 284 other JARs matched the current pack by SHA-256.

- On 0.10.6, we finished an iron sword with a Lightweight Grip in six strikes. We left it on the anvil, saved and exited. We opened separate copies of that save on 0.10.7 with Root & Remedy 1.1.5 and 1.1.6. The first run kept all other mods at the baseline versions. The second used the updated pack.
- In both runs the complete anvil data matched the saved data before interaction. The sword kept its rank I grip, 100% accuracy, 5% attack speed bonus and 225 maximum durability. Two grips remained and the hammer had six points of wear. Collecting the sword gave one copy. Reopening the anvil showed no output.
- With Origins and the handbook both bound to G, we opened and closed the book with G and reopened it with the icon. We selected two recipes in turn and checked three recipe cells. The second selection held and browsing left the result available.
- With Root & Remedy 1.1.6, we applied Honed Edge I to a Farmer's Delight iron knife. Six strikes spent one honing compound and six points of hammer durability. The finished knife survived reopening and could be collected once.

Both runs detected Simply Swords and Epic Knights, loaded the Jade plugin and registered the workshop recipes with EMI. Both clients saved and shut down cleanly. We checked plugin loading and the interactions above. We did not play through every integration in the pack.

## 0.10.6 handbook checks

All six jars built cleanly and passed resource, model and artifact checks. The shared test suite passed all 59 tests on each Minecraft target.

Each loader ran in a separate automated Survival client with a copy of its 0.10.5 test world and the required dependencies. The tests used the integrated server. Each tested jar matched its release manifest.

- At the Shaping Anvil, open and close the handbook with G. Rebind to K, confirm G no longer opens it, then open and close with K.
- Click the lower-left icon and inspect a screenshot for readable pages beside the anvil. Check both the visible book and the input state. On 1.20.1 the input state alone passed even when the pages were out of view. Both loaders passed the visual check after the camera fix.
- Close and reopen the station, check the hammer and unquenched sword are still present, and reopen the book using K. All six clients saved and exited normally.

### Earlier dedicated server check

All six Gradle builds passed. The in-game check used a separate New Test profile on NeoForge 21.1.267, Minecraft 1.21.1 and Diegesis beta.37. One automated Survival client joined a local dedicated server with Origins still bound to G.

- Open each of the eight workshops, press G, close with G, click the lower-left book and close with Escape. Check the page is visible and the workshop retains focus.
- Repeat with an emerald on the cursor at both benches and the Shaping Anvil. The cursor retains one emerald throughout. Shaping allows browsing and pinning while carrying the stack.
- At the Shaping Anvil, hold G through a key repeat. Rebind to K, verify G no longer opens the book, then use K. Open search with F and press K without dismissing search. Unbind the shortcut and open with the icon.
- During bow assembly, both controls explain why the book is unavailable. End the job and check the shortcut opens the book again.

## 0.10.5 release checks

Each build ran in two separate local dedicated server and Survival client pairs with only the required mods. One pair generated a new world on 0.10.5. The other opened a copy of a world and configuration saved by the matching 0.10.4 release. All six 0.10.4 jars matched their release manifests before setup.

| Minecraft | Loader | Diegesis | Fresh world | Upgrade from 0.10.4 |
| --- | --- | --- | --- | --- |
| 1.20.1 | Fabric | beta.36 | Pass | Pass |
| 1.20.1 | Forge | beta.36 | Pass | Pass |
| 1.21.1 | Fabric | beta.37 | Pass | Pass |
| 1.21.1 | NeoForge | beta.37 | Pass | Pass |
| 26.3 | Fabric | beta.36 | Pass | Pass |
| 26.3 | NeoForge | beta.36 | Pass | Pass |

- Checked a loaded Shaping Anvil and a chest before and after recipe reload. The anvil held two iron ingots, a stick and the hammer. The chest held a steel pickaxe and 13 bronze ingots.
- Confirmed the iron sword pattern, attempted a cold strike and verified zero progress. Cancelling returned two ingots and one stick. Six strikes with hot stock produced one unquenched iron sword. The same result remained ready after closing and reopening.
- Verified the server save and clean client and server exits. Each candidate jar matched the SHA-256 digest from the two-player test below. The resource and model checks also passed.
- These scripted checks used supplied materials, offline test players and small test worlds. The upgrade check covers a normal save and restart on the same loader and Minecraft version. Optional integrations and concurrent players were tested separately below.

## 0.10.5 Shaping Anvil prompts and handoff

All six loader builds passed Gradle and artifact verification. The first in-game check used a dedicated NeoForge 1.21.1 server and two Survival clients in separate New Test copies with Farmer’s Delight 1.3.4, Diegesis beta.37 and Jade 15.11.0. The test supplied the starting items and used scripted client input.

- Place two hot iron ingots above the two sticks. The hoe stays a suggestion. Add the third ingot along the same row to preview a pickaxe. Confirm with Enter. Cancel with X.
- For the iron knife, place a hot iron ingot directly above a stick and fit the Smithing Hammer. Confirm with the mouse. Six Space strikes produce one unquenched weapon. Reopening shows the result. Cold iron shows a heat warning and earns no strikes.
- After two strikes, another player cannot open the occupied anvil. Once the smith steps away, the second player sees a fresh preview. Looking at it and leaving preserves both strikes for the original smith. Disconnecting mid-job also allows a new smith to start at zero with the existing hammer.
- A level-zero smith selecting the Epic Knights steel pike sees the requirement to write the pattern and an alternative using a matching sheet. The level-one player sees the blank blueprint recipe and the B key instead.
- Jade shows an occupied station as in use. A bystander gets no suggestion to resume someone else’s strikes.

The pack logged an error for Small Ships during server shutdown involving `smallships-server.toml`. This also occurred with the previous build. The server reached gameplay and saved the test world.

### Two-player regression on the rebuilt jars

Each row used its own local dedicated server and two Survival clients. The test checked the jar hashes on all three processes, supplied station contents and used scripted input. These were focused integration profiles. The full New Test run is described above.

| Minecraft | Loader | Hot and cold metal test | Epic Knights | Jade |
| --- | --- | --- | --- | --- |
| 1.20.1 | Fabric | Farmer’s Delight Refabricated 2.5.8 iron knife | 10.11 | 11.13.3 |
| 1.20.1 | Forge | Farmer’s Delight 1.3.4 iron knife | 11.0 | 11.13.4 |
| 1.21.1 | Fabric | Farmer’s Delight Refabricated 3.3.6 iron knife | 10.16 | 15.11.1 |
| 1.21.1 | NeoForge | Farmer’s Delight 1.3.4 iron knife | 10.17 | 15.11.0 |
| 26.3 | Fabric | Farmer’s Delight Refabricated 3.6.32 iron knife | 10.19 | 26.3.5 |
| 26.3 | NeoForge | Vanilla iron sword | 10.19 | 26.3.5 |

- Repeated the preview, confirmation, heat, cancellation and two-strike handoff checks above. Both players saw one workpiece after completion. Server data identified the correct weapon.
- Checked the steel pike at Smithing 0 and after earning level 1. Forge 1.20.1 originally offered the iron pike but omitted the steel one. Both legacy loaders now resolve the steel pattern and its blueprint requirement.
- Repeated the full-inventory, worn-hammer and forced-disconnect checks below. The original smith recovered all 66 diamonds and resumed with one strike. The observer received no diamonds and inherited no strikes.
- Jade 26.3.5 rejected the combined data and tooltip provider. Checked that both loaders register the separate providers and show the occupied anvil to the observer.

No compatible NeoForge 26.3 Farmer’s Delight file was listed in the checked Modrinth releases. The sword run covers the station controls only. On Fabric 1.20.1, Epic Knights 11.0 and 10.16 failed during flail model loading in this mod set. The passing run used 10.11. Earlier Fabric 26.3 attempts ended with native Windows exits before the two-player checks. The cause is unconfirmed. NeoForge 26.3 also logged errors in its debug file appender while checking Netty transports unavailable on Windows. The dedicated server and both clients completed the tests.

## 0.10.4 anvil inventory and reconnect checks

Fabric and Forge 1.20.1, Fabric and NeoForge 1.21.1, and Fabric and NeoForge 26.3 used separate copies. Each run used two Survival clients and one local dedicated server with the same mod jar. The test supplied the ingredients and used the station controls to cancel a pattern, strike, pick up items and reopen the anvil.

- With all 36 slots occupied, canceling a sword pattern left the grid intact when only the iron fit. After making room in a stack of sticks, canceling twice returned exactly two ingots and one stick. The hammer stayed on the rest.
- The Shaping Anvil reported a worn hammer with one use left for a six-strike job. A fresh hammer allowed the first strike. The Finishing Anvil also distinguished a worn hammer from a usable one during a flint repair.
- The second player could only open the anvil after the first disconnected. They saw the hammer and zero strikes. The original smith rejoined with one strike saved.
- At disconnect the smith held four diamonds on the cursor with room for two in a stack of 62. The smith recovered 64 in the inventory and the remaining two after freeing a slot. The other player collected none. The test forced a disconnect after saving. Server crash recovery was outside this run.

Before the fix, forced disconnects on Fabric 1.20.1 and 1.21.1 sometimes logged a concurrent modification while Diegesis sent a station update. Item counts still passed, so check the server log as well as the returned stacks. The final runs completed without this error.

Earlier 26.3 clients on both loaders exited with Windows code `0xC0000005` before completing the checks. The cause remains unconfirmed. The Fabric 1.21.1 dedicated test also recorded the same Simply Bows data fixer messages as the baseline.

## 0.10.4 multiplayer station removal

Two Survival clients connected to a separate local server for each build. Fabric and Forge 1.20.1, Fabric and NeoForge 1.21.1, and Fabric and NeoForge 26.3 all passed. The server and both clients used byte-identical mod jars within each run.

- The Shaping Anvil rejected a second operator while occupied. Disconnecting the first smith let the second take over. Breaking and immediately replacing the loaded anvil closed the old view. The server counted one returned ingot, stick and hammer each, with no extra copies after breaking the replacement.
- The Finishing Anvil, trough, hearth, both benches and both forges closed on removal and reopened after replacement. The tests removed a secondary block on multiblock stations. A separate neighbor check on both 1.20.1 builds and NeoForge 1.21.1 left the occupied anvil open when the next anvil was removed.
- The local runs used offline test identities. Earlier Forge 1.20.1 logins timed out and Fabric 26.3 clients exited during startup. The completed runs used staggered launches. These checks do not establish the cause of the earlier client exits.

## 0.10.4 workshop integrations

A scripted client check used an isolated 284-mod New Test profile on NeoForge 1.21.1. The original profile retained its installed jar and Simply More setting.

- Inspected 253 Epic Knights shaping plans and decoded their handbook entries. Each had an ingredient grid and a blueprint requirement. The read-only response blocked selection. Inspected in-game captures of the opening spread at all eight stations and the steel pike search result. Individual recipes were checked as data.
- Confirmed wood-only derivatives stay outside smithing and steel-rimmed shields and chain weapons remain supported. Tested tempering on a steel buckler and steel pike. The buckler accepted Tempered alone. The pike accepted seven finishes, including Weighted and Lightened. Native gilding of an armet retained wear, maker, grade, steel provenance and tempering.
- Confirmed sharpened iron and netherite knives each matched 174 loaded cutting-board tool predicates. Tested Pressed Oil on light and deep wear and compared regular and waxed restringing at equal quality.
- Checked Jade plugin discovery and the trough server data response. Checked EMI’s live registry for cutting (10), jewelry (300), archery (11) and quenching (424). Counts vary with installed recipes.
- A Farmer’s Delight cutting board processed a brown mushroom colony in Survival. The sharpened iron knife lost one durability and kept its smithing data. The earlier carrot and beef probes did not process those inputs in this pack.
- A Root & Remedy coating component with a fixed charge count survived the forging, sharpening, light repair and upgrade transfer functions. This checks component preservation, not combat charge consumption.

### Six-build checks with Jade

- Built and checked Fabric and Forge 1.20.1, Fabric and NeoForge 1.21.1 and Fabric and NeoForge 26.3. Checked the packaged scene, Jade discovery and optional viewer classes. Used Jade 11.13.3/11.13.4, 15.11.1/15.11.0 and 26.3.5 respectively.
- Ran the dedicated workshop checks on each target, including timed batches and cancellation. On 1.21.1 and 26.3 repeated the checks after a data reload. Saved a placed anvil, stopped the server, and verified the block on restart. This does not simulate an unsaved crash.
- Matched the multiplayer jar hashes to the builds. Two Survival clients checked concurrent recipe selection, inventory counts and closing the stations. Forge 1.20.1 passed on a staggered retry after the second client disconnected during login.

## 0.10.4 • Recipe exemptions and config upgrades

Three separate clean builds ran with the Gradle build cache disabled. Each target passed 59 tests with no failures or skips. Resource, model and artifact checks passed for Fabric and Forge 1.20.1 and for Fabric and NeoForge on 1.21.1 and 26.3. The jar hashes in each release manifest matched the copies used by both clients and the server.

### In-game multiplayer

Each loader passed a two-player test on a local dedicated server. Two scripted Minecraft clients joined in Survival with a server-only exemption for `minecraft:iron_hoe`. Both used separate crafting tables at the same time. Each test player started with three iron ingots and two sticks. Both saw the iron hoe result.

- One player took the hoe and kept one ingot. Both sticks were consumed.
- The second player added the third ingot to form a pickaxe. The crafting result cleared. Closing the table returned three ingots and both sticks with no pickaxe.
- Both players opened and closed separate shaping anvils. The server confirmed the inventory counts again, flushed the save and shut down. Both clients exited normally.

On both 1.21.1 loaders, we repeated the two-player scenario with Simply Swords and Epic Knights installed. Both runs passed.

These were targeted crafting and station checks using a temporary client test driver. No test driver is included in the release jars. The tests used offline loopback sessions with supplied materials. They did not measure internet latency or repeat the entire Survival progression.

**Forge 1.20.1 login caveat.** During additional connection checks on Forge 47.4.20, one client sometimes timed out before joining. Reversing launch order changed which client stalled. The same symptom occurred on a copy of the older world without Temper & Tang installed. A new world and a saved copy of the older world both passed the full two-player scenario with Temper & Tang installed. The cause of the intermittent login failure remains unconfirmed. This is separate from the config-related shutdown hang.

### Smithing exemptions

Each loader ran in separate server copies with an empty setting and with the same exemption list. The list included exact iron and diamond hoe IDs, `temperandtang:tin_h*`, `magistuarmory:*` and a malformed entry. The iron, diamond and tin hoes used the crafting table only in the configured run. Iron pickaxes stayed on the shaping anvil and diamond pickaxes kept the steel upgrade path in both runs. The malformed entry logged a warning and did not disable integration. The Forge 1.20.1 check used the loader's native `forge:ingots/iron` recipe.

On 1.21.1 and 26.3 the servers also checked progression and recipe types before and after a datapack reload.

### 1.20.1 server shutdown

On both Fabric and Forge, the original servers saved all dimensions but stayed alive. Thread dumps showed an idle non-daemon Fzzy Config worker after an automatic config write. Temper & Tang now uses Fzzy Config's synchronous save on 1.20.1.

During pre-release testing, each server started with an older config missing `smithingExemptions` and with `traitPower` set to `0.6`. Both added an empty list, kept `0.6`, passed `verify_workshops` and exited normally after `stop` (Fabric 1.75 s, Forge 1.64 s). A restart left each config byte-for-byte unchanged.

Fresh installs and custom lists passed the same workshop checks and shut down in under two seconds on each loader. Separate starts with malformed JSON5 or an unknown key logged warnings, preserved the original files and exited normally.

## 0.10.3 • Workshop, Creative and loupe

Each Minecraft target passed 59 Gradle tests. Both artifacts per target passed resource, model and artifact checks. Each dedicated server ran a separate, checksum-matched copy of its jar. Fabric and Forge 1.20.1 passed `verify_workshops`. Fabric and NeoForge on 1.21.1 and 26.3 passed `verify` before and after a data reload.

### Progression and special traits

The training tests cover basic ring repetition, final ring and necklace credits, recovery of existing XP, grade and stone thresholds, advanced bow builds and trade accuracy. The fastest new Jewelry path takes 20 perfect basic settings, 15 perfect Inlaid settings, then 10 qualifying Inlaid rings and 10 qualifying Inlaid necklaces. The server fixture checks the threshold transitions using gold and cut diamonds. It verifies that a capped ring still consumes materials and gives no extra credit.

The trait test samples 10,000 evenly spaced roll values per family at perfect accuracy. Exactly 800 yield Uncommon, 200 Rare and 25 Exceptional, within 8,000 total traits. Tests cover eligibility immediately below and at each accuracy threshold. Each server also checks that Creative examples remain stable and that all three special rolls on a fresh bow and crossbow survive fitting changes through netherite.

A separate timing simulation used 4,000 stones per profile and stone type, level 5 steering tolerance and four passes per stone. The middle profile used a 140 ms tracking delay, 13% steering overshoot and 65 ms release jitter around a 12 ms late bias. Its 5/5 rate changed from 61.0% to 54.7% on lapis, 35.8% to 20.5% on amethyst and 7.3% to 4.5% on diamond. These estimates describe the input model. They do not measure real player success or network latency.

### Hearth break and pickup

The first 1.20.1 runs reported no item after breaking the east-facing hearth. The original verifier waited a fixed 40 ticks. On a new Forge world the same check missed a forge while its chunk was not ticking. Starting deliberately early on both loaders reproduced the empty query on a hearth. A follow-up query found the hearth and both coal. Verification now waits for the test positions to tick before breaking blocks and reports a distinct timeout if a chunk is unavailable.

Scripted Survival players on Fabric and Forge 1.20.1 placed fueled hearths in all four orientations. They broke the root and bellows with an iron pickaxe, inside one chunk and across a chunk boundary. Each of 16 cases per loader returned one hearth and two coal, with no remaining items or orphaned parts. Bare hands previously recovered a hearth from the bellows alone. After the change both halves returned only the stored fuel in the bare-hand controls. The test players used the server interaction, destruction and pickup methods. The [shutdown regression check](#1201-server-shutdown) covers first launches separately.

### Creative samples and commands

The dedicated server checks populated the Creative catalog and checked six ranged designs through netherite fittings, all 300 jewelry designs at grades 5 and 2, every gear grade, trait compatibility, overlapping slots, repeat applications and rank limits. There are 23 technique examples on 1.20.1 and 24 on newer versions with a mace. The 1.21.1 and 26.3 checks ran before and after a data reload.

Separate 1.20.1 player fixtures on both loaders exercised the registered command dispatcher. They checked all eight individual mastery reports and the overview, denied edits for ordinary Survival players, allowed operator and Creative edits, and checked invalid ranks, conflicting slots, retained items and unchanged player XP. The fixtures are external to the distributed jars.

### Loupe

The loupe checks exercise ten stone definitions and eight cutting paths. They cover out-of-order repairs, rejected clear and spent faces, the Precise threshold, selection saved on exit, legacy unfinished gems and accepting the current grade. Failed repairs lose one grade for low accuracy or an early or late lift. Checks include the 1/5 floor, a successful repair after a miss on a different face, and saving and resuming without another attempt or a second penalty. Previously saved unfinished stones recorded only the first cloudy face. Any additional cloudy faces are assigned consistently from the original cutting path. Finished stones retain their saved grades.

A scripted Fabric 1.21.1 client started with mounted lapis in a separate workshop world. Four passes produced cloudy faces 2 and 4 at grade 2/5. Selecting face 2 under the loupe and polishing at 100% raised the grade to 3/5. A second inspection showed face 2 clear. Enter finalized the gem with one remaining flaw. A separate diamond run scored 48% against the 97% repair threshold. The grade fell from 2/5 to 1/5 and stayed there when finalized. The loupe showed “Attempt used” on face 2, leaving face 4 available.

## 0.10.2 • Build and release checks

Clean PowerShell builds and Bash staging passed for Fabric and Forge on 1.20.1 and for Fabric and NeoForge on 1.21.1 and 26.3. The Gradle test reports contained 51 passing tests per Minecraft target. All six jars passed metadata, resource, Java version and checksum checks. Local dry runs accepted the nine valid loader selections, including `all` on each version, and rejected the three incompatible pairs. All three workflows passed actionlint. This check did not dispatch GitHub Actions or upload releases.

## 0.10.2 • Minecraft 1.20.1

Fabric and Forge both completed the [scripted Survival route](BACKPORT-1.20.1.md#survival-verification) from an empty inventory through the first netherite ingot. The newer versions below use Fabric and NeoForge.

## 0.10.2 • Finishing Anvil • 077310b

Two Survival players worked at separate Finishing Anvils in each fresh world. Each pair used a dedicated server on localhost. The server and both clients loaded the same release JAR, verified against its SHA-256 checksum. A separate server helper drove the tests. We confirmed it was absent from the release JARs.

| Minecraft | Loader | Diegesis | Ranks | After restart | JAR SHA-256 prefix |
| --- | --- | --- | ---: | ---: | --- |
| 1.21.1 | Fabric | beta.32 | 11/11 | 4/4 | `2ea29f5f5184` |
| 1.21.1 | NeoForge | beta.34 | 11/11 | 4/4 | `cbaa96a7f12f` |
| 26.3 | Fabric | beta.31 | 11/11 | 4/4 | `5d002919df57` |
| 26.3 | NeoForge | beta.31 | 11/11 | 4/4 | `0cc3b0cccccf` |

### Technique checks at every rank

- **Insulated Soles I–II** froze water underfoot. **Reinforced Treads I–III** increased movement speed on soul soil. The speed returned to baseline after the effect stopped.
- **Rebound Head I–III** gave the attacker upward velocity on a simulated falling smash. An ordinary hit gave none.
- **Ratchet Lock I–III** reduced the Bowyer crossbow's 1.25-second charge time to 1.10, 0.95 and 0.80 seconds in the game's charge calculation.

### Multiplayer and persistence

- Each smith tried a strike before learning each of their two techniques, then studied the corresponding blueprint twice. Only the first study consumed a sheet. Strikes and collection attempts from the other player failed. A second collection by the smith returned nothing.
- Each rank used one fitting material and wore the hammer by one point per strike. The gear kept its existing damage and gained no vanilla enchantment. Each technique stopped at its maximum rank.
- We put each top-rank item in the other player's inventory, saved, stopped the server and reconnected both clients. Each recipient retained both items, their damage values and their effects. Blueprint knowledge stayed with the original smith.

### Scope

Test Rebound Head after leaving the anvil. In early runs, a launch interrupted smithing and three scripted launches in one tick left a player airborne at save time. That player died from fall damage on reconnect. The final runs used a low ceiling and let both players land before saving. We checked upward motion only.

On 26.3 we cleared the hidden clients' previous stop command before relaunch. Offline test accounts logged failures fetching user properties and Realms flags. All four clients on that version connected twice.

The server helper supplied materials, damaged gear, hammers, levels and smithing skill. It timed the strikes, moved the items between inventories and invoked the effect checks directly. This covers Survival consumption, multiplayer access and orderly restart persistence. It does not measure client input timing, blueprint loot frequency, crash recovery or a fresh progression playthrough.

## 0.10.0 release candidate • c982f25

Each Minecraft target passed 50 unit tests. The four clean builds passed resource, model, artifact, progression, metallurgy, workshop, anvil resume, thermal and recipe reload checks. We compared the JARs loaded by the multiplayer clients and servers against the staged builds. The 1.21.1 servers also loaded Epic Knights and Simply Swords. We tested the 26.3 builds with required libraries.

| Minecraft | Loader | Survival completion tick | Collections | Two clients and restart | 0.9.3 and 0.9.7 saves |
| --- | --- | ---: | ---: | --- | --- |
| 1.21.1 | Fabric | 118,391 | 18 | Pass | Pass |
| 1.21.1 | NeoForge | 121,398 | 18 | Pass | Pass |
| 26.3 | Fabric | 119,220 | 18 | Pass | Pass |
| 26.3 | NeoForge | 123,818 | 18 | Pass | Pass |

- **Survival.** Separate copies included a test driver. Each began with empty inventory in a new Peaceful world on seed 0. Accelerated ticks and scripted navigation covered the route below through a netherite ingot. All 72 immediate repeat collection attempts returned empty. The driver is absent from the release builds.
- **Multiplayer.** Two hidden clients per build used a 20 FPS cap with roughly 100 ms added round-trip delay at a requested 16 ticks per second. Checks included concurrent use, refusing another player's active bench, disconnect recovery, item counts and a stored sword after restart. The 1.21.1 checks also verified a learned blueprint after reconnecting. These were orderly saves and restarts.
- **Upgrade.** For each loader and Minecraft version we created disposable worlds on 0.9.3 and 0.9.7, saved them, swapped the mod and loaded them again. We checked a hearth, shaping anvil, jeweler's bench and a chest with a hammer, seven bronze ingots and three steel ingots. This is a focused migration check, not coverage of every old world or modpack.
- **Controls.** Scripted runs used imperfect steering and delayed corrections. They do not measure human success rates. For hands-on validation, compare four arrow sets with rough then controlled strokes, the last two diamond lifts and the 92% netherite fitting with a mouse.

## Empty-inventory Survival route

Run each loader and Minecraft version in a new game directory with a fresh Overworld, a new player and default progression. Leave the bonus chest off. Check that the inventory is empty and the game mode is Survival before harvesting anything. Count fuel separately from alloy ingredients.

1. Gather logs. Make a crafting table, wooden pick, stone picks and furnace. Mine the tin and copper with stone. Check that a stone pick cannot harvest iron.
2. Smelt eleven copper and three tin. Reserve two copper for the finishing anvil. Collect eight clay balls, craft the Alloy Forge and make tongs. With tongs in the offhand, cast eight bronze ingots and then four more. Spend three on the hammer and three on the shaping anvil.
3. Make the hearth, quenching trough and pail. Fill the pail at a natural source. Leave three bronze ingots to cool, reheat them, shape a pick and quench it. Check the empty pail comes back. Mine iron with the resulting pick.
4. Smelt 38 iron ingots. Use two for steel with two coal plus fuel. Reheat the steel, shape and quench a sword. Use 31 iron to make the anvil for finishing. Wear the sword through use and repair the light wear with flint. Compare its maker, grade and trait before and after.
5. Make a Jeweler’s Bench. Mine lapis, cut two stones and set an iron ring and necklace. Check the cut grade and maker on both. Reserve two iron ingots for the tripwire hook recipe and crossbow.
6. Leave inventory space before mining through to the mineshaft. Use the sword on naturally generated webs. Six string covers the Bowyer’s Bench, a bow and a crossbow. Complete both assemblies, collect once each and check that the player has both weapons.

### 0.10.0 server run on 7426950

Each row started with a new player in a separate generated world on seed 0. The route produced a bronze pickaxe, a repaired steel sword, an iron lapis ring and necklace with 5/5 stones, a bow and a crossbow. All 14 station collections per run rejected a second claim. Both weapons from the Bowyer’s Bench recorded the maker and 100 quality.

| Minecraft | Loader | Diegesis | Final world tick |
| --- | --- | --- | ---: |
| 1.21.1 | Fabric | beta.32 | 75,233 |
| 1.21.1 | NeoForge | beta.32 | 80,663 |
| 26.3 | Fabric | beta.31 | 73,425 |
| 26.3 | NeoForge | beta.31 | 79,551 |

The test used Peaceful Survival and accelerated server ticks. A test-only player used generated block positions to plan routes, mined actual drops, consumed inventory for recipe-manager crafting, and drove station actions through server logic at placed blocks. The test supplied no items, experience or unlocks. It used scripted timing and a test station context. Check client controls, rendering, hostile combat and the late-game upgrades separately.


### Diamond upgrade from generated loot

A second run on each build started empty on the same seed. Gather 43 iron instead of 38. Use three more for a steel pickaxe and two for the smithing table. Take extra stone picks for the approach to the mineshaft so the bronze pick survives for the harvest check.

- In the mineshaft, check that bronze cannot harvest diamond ore. Mine diamond with the steel pick and search the chest minecarts. On this seed, the cart near **−204, −37, −103** contained a Diamond Upgrade Smithing Template in all four worlds.
- Cut the mined diamond at the bench and spend the template at the smithing table. Compare the maker, pattern, craftsmanship and trait before and after the upgrade. Verify that a single pickaxe returns.

All four runs reached a diamond pickaxe with a 5/5 cut, Superior grade, the original maker and the original steel pickaxe pattern. The end ticks were 88,814 and 89,091 on 1.21.1 and 88,127 and 95,687 on 26.3, in Fabric and NeoForge order.


### Earlier Nether Alloy Forge route from mined debris

Repeat the route through the diamond upgrade in another fresh world. Reserve seven more clay balls, coal and a flint and steel. Check that the upgrade recipe rejects an uncut diamond before using the cut stone.

1. Pour the pail onto a lava pool and mine at least ten obsidian with the upgraded pickaxe. Build and light the portal. Travel to the Nether, mine five ancient debris and return through the portal.
2. Mine four raw gold. Smelt the gold and debris. Spend one scrap, seven clay balls and a piece of coal on the Nether Alloy Forge.
3. Place the forge. With tongs in the offhand, load fuel, four gold ingots and the four remaining scraps. Wait for the batch to finish. Collect exactly one netherite ingot and try a second collection.

| Minecraft | Loader | Final world tick | Station collections |
| --- | --- | ---: | ---: |
| 1.21.1 | Fabric | 123,158 | 18 |
| 1.21.1 | NeoForge | 115,878 | 18 |
| 26.3 | Fabric | 115,587 | 18 |
| 26.3 | NeoForge | 121,514 | 18 |

The four completed routes each covered eight station types. The last cast took 1,200 ticks on every build. Across the three routes on all four builds, all 196 immediate second claims returned empty. The diamond and Nether runs used the same automated Peaceful setup as the initial route. These figures count completed worlds only. Some attempts restarted because of test-player navigation, item pickup or simulated portal handling. The route ends at the ingot and leaves the bastion template and netherite equipment upgrade for separate verification.

## Archery and timing regression checks

- Follow the rendered strike cue at 20 FPS. Change side before the beat. Test shaping, reforging, honing and repairs. Record the hit count, score and early or late feedback. Repeat on a remote server with added delay and a lower tick rate. Compare against a local run.
- On the Bowyer's Bench, close after one completed pass and part of the next. Reopen with the same player and use Space. Check the completed count and score, then complete the weapon once. Repeat with different inputs, a different player and a malformed checkpoint. None should inherit the previous progress.
- For each frame, measure full draw and fire 20 shots at each distance and armor condition. Compare damage and time between shots. Check that bronze shortens the actual pull by two ticks, including on advanced frames. Load arrows and firework rockets separately.
- Try improving a weak fitting, replacing a diamond with an equal grade and restringing an undamaged weapon. Check that changes require an improvement, costs apply once, and the original maker survives.
- Check that four precise arrow sets give 17 arrows and a full batch stays at 64. Repeating a target award at the same distance must give no more XP.

## Multiplayer and workstation recovery

Use disposable worlds for the death and recipe tests. Repeat them on each loader and Minecraft version.

1. Have two Survival players open separate jeweler's benches and place one emerald and one diamond. With room in their inventories, have them pick up 17 iron and 11 gold ingots on their respective cursors. Change the first player's dimension and kill the second player with keepInventory off. With about 190 ms of added round-trip delay, verify the traveler has all 17 iron and no loose iron in either world. Expect a total of 11 gold at the death site. Check that both benches retain exactly their original stones after unloading and reloading the chunks.
2. Run a bronze forge with six copper and two tin alongside a hearth refining four raw iron. Unload the chunk mid-batch, confirm it unloaded, then return. Run `/reload` with the same recipes. Heat should continue from the saved progress with the remaining fuel. Expect eight bronze and four iron with no leftover additive.
3. Repeat with two identical forges in separate chunks. Leave only one loaded. Change the bronze recipe's cooking time in a temporary datapack and reload it. Bring the second chunk back. Both forges should stop with their ingredients intact. The unchanged iron batch should continue. Older saves without detailed recipe data can only validate the process and output item on their first restore.
4. Run `/temperandtang verify` in a clear area. Check the gear and trait rebuilds, smithing upgrades, external item data, jewelry slots and ranged tests. Record the equipment mods actually loaded and the number of patterns found.

## Archery update regression checks

Use Diegesis 1.0.0-beta.32 on 1.21.1 and 1.0.0-beta.31 on 26.3 for this test matrix. Keep the same version on both sides. The dependency minimums stay unchanged.

- Repeat the two-player check with immediate respawn and keepInventory enabled. The second player should respawn with 11 gold and leave none on the ground. With keepInventory off, total the gold across every dropped stack and both inventories. Count items, since drops can split. Move the other player out of pickup range. Flush a save while both players hold items, then again after travel and respawn. Expect one `temperandtang:workshop_cursor` entry per player in the first save and none in the second. Reopen both benches and check that no session is locked.
- In a disposable world, save and flush while the forge and hearth are running. Stop the server process without a graceful shutdown, restart and verify the saved batches finish once. Break the loaded jeweler's and bowyer's benches. Recover the exact input and output counts. Separately run 128 bronze batches and check eight bronze and no leftover tin in each forge.
- Add a second ring and necklace slot in the test profile. Equip 5/5 and 4/5 Masterwork diamond rings in both orders. Check actual armor after each change. With a max-level cutter, expect +0.5 for the pair, +1 with matching necklaces. Remove the weaker piece first, then repeat removing the stronger first. Replace one ring with emerald and check luck alongside armor. Removing everything must restore the original stats.
- Save and flush with 17 iron on a workshop cursor and an emerald on the wheel. Disable autosave, return the iron, place a marker block, then forcibly stop the disposable server. Reconnect and verify the marker rolled back, one emerald remains and all 17 iron return exactly once. Save again and check that the player's cursor recovery tag is gone. This tests rollback to a complete checkpoint. Changes since that save can be lost.
- Where refinishing is enabled, advance Keen to III, replace it with Beveled Edge and change another slot. Returning to Keen III must grant no more mastery on that item. Keen IV should grant mastery. Check an older item that only has its current rank recorded.
- Use a precision recipe with a failure result. Miss the accuracy target and verify the fallback output, hammer wear and zero mastery. Meet the target in Survival and check for mastery. Creative practice should give the output without advancing the skill.
- Run `/temperandtang verify` with the loader's accessory mod. Check the saved ring and necklace modifier IDs for each metal, gemstone and cut grade. Try a worn, enchanted bow and a Multishot crossbow. A loaded crossbow should refuse a refit. Grinding away enchantments should leave the refit intact.

## 0.9.3 workshop checks

We checked the smaller hammer in hand and the loaded hearth on all four clients. The server tests check the first tick that each of nine materials becomes hot without pumping the bellows. They also cover two steel ingots together and reheating an unquenched steel workpiece with its gear intact.

All 42 project tests passed on each Minecraft version. Each of the four dedicated servers passed 36 checks, including the 438-entry Creative catalog. The catalog checks cover ten rough stones and five grades per cut. They compare stacks from separate cuts and check that grade, cloudy facets and master-cut status stay distinct. They also check conversion of older saved stones. The advancement layout was tightened after checking the full tree in a separate preview world.

On both loaders and game versions, the smithing hammer opened the Temper & Tang tab. We checked the book at GUI scales 2 and 3, including turning pages in both directions and reading the three quartz ranks on the finishing page. We also cut lapis with the mouse, reopened the bench and checked the model from the front and side.

In isolated Survival worlds on all four builds, we supplied inputs and placed stations with commands. We cut lapis, heated bronze, shaped a sword, quenched it with a wooden pail and tongs, and tempered it. We checked for the four earned milestones and a collected bronze sword. This covers the workstation sequence with prepared supplies. It does not time a fresh start from gathering resources.

We checked the hammer position after leaving each anvil, the closed firebox and pouring spout on both forges, and the rotating vanilla smithing slot icons after inserting a diamond upgrade template.

The tab contents are shared. The loaders put their Creative navigation arrows in different places. Minecraft 26.3 also has vanilla copper equipment, so the shaping book has an extra page in the test profiles.

Each of the four Survival test saves recorded all 54 vanilla recipe unlocks after receiving ingredients. Coal alone did not unlock the charcoal hearth. Giving the player a finished gem and a Masterwork necklace did not award cutting or setting credit. All four players earned the cutting advancement by finishing lapis with the mouse. Fabric 1.21.1 and NeoForge 26.3 also earned Flawless! for 5/5 cuts. A separate preview world used commands to display the full tree.

In a separate Fabric 26.3 world, we reproduced the invisible forge during a steel batch. The outline and chimney smoke remained. We checked both forges on all four builds with the hatch open and closed, after stepping away and after returning. The checks included an incomplete batch, steel casting and repeated exits during a netherite batch. Clicking the closed hatch reopened it with the items still in place.

We also checked the hearth, both anvils, the trough and the jeweler's bench from the front and at an angle after leaving. For the hearth on 1.21.1, we loaded the fuel and iron on the first visit in a separate run because the original test aimed above the grate after the camera pulled back. We checked the bench again after leaving mid-cut. We did not reproduce a missing block on the anvils or trough.

## 0.9.2 workshop checks

Clean builds passed resource, model and JAR verification. All 38 project tests passed on each Minecraft version. Each of the four staged JARs matched the file used by its isolated client and dedicated server.

The four clients displayed forged gear, hot and cold workpieces, supplies, cut stones, jewelry and blueprints. The hot workpiece prompted for tongs until the player equipped them in the offhand. Both 1.21.1 clients also showed a vanilla enchantment alongside the forging details. Separate test builds forced the expanded view to check Shift text without sending keyboard input to the desktop.

Fabric and NeoForge on Minecraft 1.21.1 and 26.3 each passed 35 dedicated-server checks. The hot-metal checks include picking up a dropped hot ingot, removing hot stock and shaped output, and trying to quench without tongs. The bellows check rejects a bystander and verifies a single 12-tick boost under repeated input.

The 1.21.1 mouse checks used button 0. The original 26.3 test sent the same value directly to the mouse handler, bypassing the SDL button mapping. Those 26.3 results did not establish that physical left clicks worked. On both loaders, the unpatched 26.3 bench accepted Space and steering but stayed at step 0 after a left click.

### 26.3 input regression

Use SDL mouse down and up events in the game window on both loaders. SDL sends left as 1, middle as 2 and right as 3. Only the Diegesis overlay and shared workshop code use container numbering. Test both press and release before accepting a pass.

- With Diegesis beta.30, start cutting ordinary lapis with Space. Right and middle clicks must leave the cut at step 0. A short left tap should show the hold prompt.
- Hold left, steer and release for each pass. Both patched clients reached step 4 in Survival and kept the grade after reopening the bench. Creative lapis, Survival emerald and Creative diamond each advanced after a single pass.
- Swing the hammer with the mouse on both anvils. Both clients finished shaping a bronze sword and finishing an iron sword without using Space to strike.
- Turn a recipe page and drag the workpiece into the trough. Both clients turned the page, completed the dip, heated iron on the hearth and accepted iron through both alloy forge hatches.

These checks used isolated worlds. They do not cover every modpack, shader or network condition.

## 0.9.0 release checks (2026-12-24)

Clean builds from `f16826a` ran 38 tests per Minecraft version with the Gradle build cache disabled. Both targets passed all tests, model and resource checks, and JAR verification. The checks below used those same four JARs, verified by SHA-256. The release preparation commit updates documentation and review packaging only.

| Minecraft | Loader | Dedicated server | Client recipe viewers | Save from 0.8.6 |
| --- | --- | --- | --- | --- |
| 1.21.1 | Fabric | 35 passed | JEI and EMI | Passed |
| 1.21.1 | NeoForge | 35 passed | JEI and EMI | Passed |
| 26.3 | Fabric | 35 passed | JEI | Passed |
| 26.3 | NeoForge | 35 passed | JEI | Passed |

- **Workshop progression.** The server tests covered early bronze and iron, fuels, refining, alloys, shaping, quenching, finishing, mining edges, diamond grades and netherite upgrades. Jewelry checks included 300 designs, slot restrictions, mastery bonuses and recovery.
- **Blueprints.** Each server loaded the [swordsmith example](examples/swordsmith). The iron sword required one study before reload and two after adding a second requirement. The tests also covered Creative sheets and blocked netherite upgrades.
- **Clients.** Six separate launches checked recipe viewer registration, opening and turning the handbook, and the Nether Alloy Forge. The 26.3 JEI checks were in singleplayer.
- **Existing worlds.** Each test started on 0.8.6, saved and reopened on 0.9.0. A chest retained a test steel sword with its maker, Superior grade and accuracy, plus bronze ingots. The finishing anvil and trough remained in place.
- **Multiplayer.** Two Fabric 1.21.1 clients on a dedicated server passed 18 checks covering independent unlocks, simultaneous use, ownership, disconnect recovery, single drops and persistence of both a stored weapon and a learned study after restart.
- **Optional equipment.** An additional NeoForge 1.21.1 server with Simply Swords, Epic Knights, Epic Fight and Cataclysm passed 38 checks. These included 28 silver patterns, heavy crossbow behavior and three native Cataclysm upgrades. Epic Fight logged hit particle and weapon data warnings with and without Temper & Tang.

The Fabric 26.3 client started successfully in this pass. Earlier tests saw intermittent native startup exits (`0xC0000005`) with and without the mod. The cause remains unconfirmed. The tests used supplied materials and scripted actions. They do not cover every recipe page, a full survival playthrough or two live players on every loader.

## Diamond upgrade checks

Run `/temperandtang verify_progression` before and after a recipe reload. Each grade goes through steel, diamond and netherite with saved stacks between upgrades. Check the grade against a 3/5 control, repeat the stat calculation and verify the original maker, trait, finish, mining edge, wear, name and enchantments. Ordinary diamonds, unfinished stones, empty cut items and other gemstones must fail.

## Mining edge checks

Run `/temperandtang verify` in a separate test world with default loot tables to check mastery and cut gates, saved tools, vanilla enchantment conflicts, diamond drops at each rank, intact ore, stone and glass, and XP suppression. Run `/temperandtang verify_station` to test the finishing anvil with simulated players, including a missed run, retry, hammer wear, XP, material costs and single collection.

## 0.8.6 release checks (2026-12-21)

Clean builds from `6b3989a` passed 34 automated tests per Minecraft target. Both targets passed the model, translation and packaging checks. The same four JARs ran in separate Windows clients and dedicated servers.

| Minecraft | Loader | Jewelry slots | Recipe viewer | Finished piece |
| --- | --- | --- | --- | --- |
| 1.21.1 | Fabric | Trinkets | EMI | Masterwork diamond ring |
| 1.21.1 | NeoForge | Curios | EMI | Inlaid diamond necklace |
| 26.3 | Fabric | Trinkets Updated | JEI | Masterwork diamond ring |
| 26.3 | NeoForge | Curios | JEI | Inlaid diamond necklace |

All four clients loaded the recipe plugin and completed a scripted bench run with supplied materials. Captures covered magnification, rotation, steering, cutting, setting, the cloth wipe and the result. The NeoForge 26.3 client used two active processors. The checks did not cover every viewer page or a full survival playthrough.

Each dedicated server passed the progression diagnostic before and after recipe reload. Separate finishing runs checked strike scoring, XP recovery, material and tool costs, cancellation, duplicate collection and saving. Jewelry checks covered 150 designs, dedicated slots, bonuses, save and recovery, and simultaneous sessions with simulated players.

An additional NeoForge 1.21.1 server loaded Simply Swords, Epic Knights, Epic Fight and Cataclysm. It verified 366 patterns, including 28 Epic Knights silver patterns, and preserved craftsmanship through three native Cataclysm upgrades. Epic Fight logged weapon data warnings for `magistuarmory:silver_morgenstern` and `minecraft:wooden_sword`. Their cause and effect on combat remain unconfirmed.

## Automated checks

- Run the rule and motion tests for both targets. In an isolated server, `/temperandtang verify` checks all 300 jewelry combinations, decorative and Masterwork thresholds, legacy jewelry, pass timing, save/load, independent station sessions, cancellation, and single collection. The session checks use simulated players. The equipment check puts a ring and necklace on one player, rejects swapped slots, checks that the offhand stays empty and checks the grade and modifier count after a save and reload.
- Text checks cover UTF-8 encoding, duplicate keys, formatting placeholders, item names and jewelry prompts.
- Resource checks cover additive common tags, separate tin/silver categories, recipe counts and serializers, station bindings and the front-facing pattern grid.
- Every registered block has a blockstate and inventory model. The model audit checks parent and texture links, UV bounds, geometry and scene references.
- Distribution checks inspect the actual JARs, dependency declarations, recipe-viewer entrypoints, icon, public API and license packaging.

Run `scripts/build.ps1 -Clean` or `scripts/build.sh` for the reproducible local checks.

## Dedicated servers

Both loaders pass the equipment and progression diagnostics. The nine tin equipment recipes resolve to shaping, retain their material/quality on save, and preserve the bronze mining gate. Silver ore/raw items resolve to silver smelting/refining; iron-tier mining and common silver ingredients are checked. With the supported equipment integration present, 28 native silver patterns resolve and require their matching blueprint.

The timed workshop diagnostic runs batches in parallel for passive heating, raw iron/tin/silver and silver ore refining, ordinary bronze/steel alloys, and advanced netherite alloying. It checks accepted slot inputs, exact material consumption, whole fuel use, carbon alternatives, lava bucket return, cancellation and a single output claim. Expanded stations are checked in all four facings for anchoring, safe occupancy, collision, one drop and no orphaned parts.

Separate standalone checks on both loaders pass with only the required libraries. The optional equipment test sets are restored after those runs.

## NeoForge 0.7.3 compatibility

The packaged build passed the progression diagnostic on a separate NeoForge 1.21.1 server with Epic Fight 21.17.3.1, Cataclysm 3.33, Simply Swords and Epic Knights. Epic Fight's diamond spear had an obtainable steel-core pattern with the test recipe removed. Three native Cataclysm smithing recipes (Ignitium chestplate, Cursium chestplate and Monstrous Helm) retained quality, finish, wear, name and native unbreakability, and picked up the correct armor bonus.

In a separate scripted Epic Fight test, two sword attack animations each dealt 9 damage with an unmodified fixture and 11 with the same fixture carrying a +2 craftsmanship-style damage modifier. This exercises the hit path on a server. Player input timing, attack-speed changes, special moves and custom weapon abilities still need client playtesting.

## Earlier 0.8.6 client checks

In separate Windows clients, NeoForge 1.21.1 and Fabric 26.3 produced a Masterwork diamond ring. NeoForge 26.3 produced an Inlaid diamond necklace on retry. Each scripted run used supplied materials and four cutting passes to reach 5/5. The captures show the steering prompt, loupe rotation, setting, wipe and finished item. The instruction separators rendered correctly. Recorded grinding audio followed wheel contact and faded after release. Separate placement checks confirmed that both halves appeared and the bench opened.

The hidden NeoForge 26.3 client intermittently exited during startup on Windows. Two launches with Temper & Tang exited with `0xC0000005`. With the same dependencies and test harness but without the mod, two of six launches also failed (`0xC0000374` and `0xC0000409`). One stopped during the same resource reload. Both placement runs with `-XX:ActiveProcessorCount=2` passed. The cause is unresolved and these results do not establish a fix for normal clients.

## Windows networking on NeoForge 26.3

On Windows with Java 25, NeoForge 26.3.0.115 logged errors for Netty's `kqueue` and `epoll` native transports even with an empty mods folder. The dedicated server still started, answered `list` and stopped normally. To avoid those log errors on a Windows dedicated server, set `use-native-transport=false` in `server.properties` and restart. This worked in separate tests with and without Temper & Tang. This setting only addresses server networking.

## Minecraft 26.3 dedicated server checks

The staged 0.8.0 JARs loaded in separate Fabric 0.19.5 and NeoForge 26.3.0.115 test worlds with Java 25 and the required libraries. Both runs verified 64 crafting and 15 cooking recipes, the tin and silver mining gates, bronze and steel alloying, direct netherite alloying, heat and fuel costs, timed strikes, quenching, finishing and craftsmanship persistence. They also checked cancellation, reclaiming the lava bucket, one drop per workstation, all four multiblock facings, and 10 diamond and 10 netherite upgrade routes. The progression diagnostic passed again after datapack reload on both loaders.

## In-game checks (26.3)

- Hidden Fabric and NeoForge clients loaded dedicated test copies and opened all six Diegesis workstations. The captures exercised the bellows, pattern search, shaping and finishing strikes, and the tongs and water animation. Hot iron was seeded for the shaping capture so the visual checks could be repeated.
- JEI loaded all six Temper & Tang categories in singleplayer on both loaders. The screens exercised ingredient counts, station icons, workpiece layouts and progress animations. The workshop view uses the integrated server's recipe manager.
- The model reload checks covered the added particle texture references. Visual checks do not cover conversion of a 1.21.1 world.
- The 0.8.1 verification covered unattended forge batches, paused progress after saving and restoring a station, refueling, and pickup without duplicate output. In-game captures also checked the hammer, fuel and water bucket previews on empty slots.

## In-game checks (1.21.1)

The test client captures the game window directly. The 0.8.6 ring and necklace clips use audio recorded from the game through OpenAL. Workshop previews use synchronized effects. The clips start with prepared materials and mastery levels.

- The starter route mines tin and copper with a stone pickaxe, refines both, alloys bronze, shapes a sword, carries the real unquenched workpiece, quenches it and applies a finish.
- The silver route mines ore with an iron pickaxe, refines it, scribes a matching reusable blueprint, forges the native shortsword, shows its workpiece, quenches it and finishes it. The blueprint remains after forging.
- The steel route checks the ordinary forge, actual timed shaping, quenching, finishing, structure-template diamond upgrade, advanced netherite alloy and the final upgrade. Quality and finishing survive both upgrades.
- Additional recordings exercise tin/bronze/steel/iron/gold shaping colors and all four finishing treatments. Finishing preserves craftsmanship and produces only one result.
- The inventory catalog renders tin, bronze and steel armor on the player, swords and all four tools, current resources and workshop supplies. It verifies every owned item has a common or workshop sorting tag.
- World and close-up comparisons cover the six smithing stations. The jeweler’s bench is checked separately for wheel movement, gem cutting and setting. Transparent furnace grates and bellows use cutout world rendering. Both forges share geometry and scale, with the advanced version tinted consistently and fire left separate.

## What these checks cover

Server diagnostics cover recipe handling, persistence and the tested station interactions. Client captures cover the visible workflow and current models. They do not certify arbitrary combat overhauls, custom resource packs, unusual network loads or every possible third-party item implementation. Foreign special abilities and projectiles remain controlled by their owning systems.

Operator diagnostics include `/temperandtang verify`, `verify_progression`, `verify_workshops`, `verify_station`, `verify_thermal` and `verify_metallurgy`. They are intended for disposable verification worlds. For the closed-trough deadline in `verify_thermal`, keep the test chunk ticking. On an empty 26.3 server, use `forceload add -16 -16 16 16` before `execute positioned 0 175 0 run temperandtang verify_thermal` in a fresh world. Remove the test tickets afterward with `forceload remove -16 -16 16 16`. Reopening an unloaded trough checks its saved deadline separately.

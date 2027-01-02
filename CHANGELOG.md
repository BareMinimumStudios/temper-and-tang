# Changelog

Notable changes to Temper & Tang are recorded here. Dates for earlier playtests reflect their development milestones.

This changelog follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and version numbers follow [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.10.7]

### Finishing Anvil

- Start honing, tempering, weighting, fitting a lightweight grip, plating armor or cushioning boots at trade level 0. Aim for 45% accuracy. Study the matching blueprint for higher ranks.
- Press **R** before striking to improve an existing finish. Beat its accuracy to replace it at the same rank. Reworking earns no extra mastery.
- In Survival, a missed finish costs one material and one point of hammer durability. The gear and its previous finish stay safe. Once the target is unreachable, **R** concedes at the same cost. Routine repairs still work at any score.

### Smith's Handbook

- Click a recipe to keep it in focus. Moving the pointer across other recipes leaves the selected page in place.

## [0.10.6]

### Smith's Handbook

- Click the book icon in the lower left of any workshop to browse recipes. Press **G** to open or close the book, or change the shortcut in **Controls**.
- Browse recipes at the Jeweler's Bench and Bowyer's Bench while carrying an item on the cursor. If you need to finish a task first, the workshop tells you why.

### Minecraft 1.20.1

- Fixed an issue on Fabric and Forge where the handbook opened outside the camera view.

## [0.10.5]

### Multiplayer workshops

- Nearby players can see workshop animations while another player works.
- Fixed an issue where a disconnect could interrupt station updates. Breaking and replacing a station now closes the old view before its contents drop.
- When a smith steps away, another player can check the anvil without clearing the original smith’s progress. A new smith starts with zero strikes.

### Shaping and Finishing Anvils

- Keep placing ingredients while the Shaping Anvil previews a pattern. Press **Enter** to confirm or **X** to cancel. Selecting a pattern in the book already confirms it.
- Cancelling can fill matching stacks in a full inventory. If the whole return won’t fit, the ingredients stay on the anvil. Cancelling clears strike progress. A precision refining attempt already underway still costs materials.
- The Shaping Anvil shows which metal needs reheating and how your Smithing level compares with the requirement for writing an Epic Knights blueprint.
- Both anvils show how much durability a worn hammer has left and how much the job needs. The empty hammer rest has a fainter outline.

### Minecraft 1.20.1

- Epic Knights patterns such as the steel pike now recognize matching Temper & Tang ingots.
- Install Ranged Weapon API 2.3.4 for your loader on both the client and server.

### Minecraft 1.21.1

- Install Ranged Weapon API 3.0.0 for your loader on both the client and server.

### Minecraft 26.3

- Fixed missing Jade workshop tooltips on both loaders.
- Install Ranged Weapon API 4.0.0 for your loader on both the client and server.

## [0.10.4]

### Workshop integrations

- Browse patterns in the handbook with G or search with F. Removed the separate anvil arrows and Tab filter.
- Preview recipes before selecting them and see how to make reusable Epic Knights blueprints in the Shaping Anvil book.
- Keep nonmetal Epic Knights equipment and flint knives out of metalworking. Add optional Pressed Oil maintenance and waxed restringing with Root & Remedy.
- Show workstation status in Jade across all six builds and add viewer pages for gem cutting, jewelry, archery and quenching.
- On Minecraft 1.21.1, the Wooden Pail works with [Let's Do] Meadow's Cheese Press, Milk Can and cooking pots. Collect all seven milk types and use the same pail for five pours.
- Fixed the last Wooden Pail disappearing when milking an animal.

### Recipe compatibility

- Keep original recipes for specific items, item families or entire mods with **Integration → Smithing exemptions**. In the config file, use `smithingExemptions`. The list starts empty. For example, enter `minecraft:iron_pickaxe, examplemod:*` and restart the game or server.
- Exemptions match recipe outputs. Ingredients and unlisted equipment follow the usual smithing rules.

### Minecraft 1.20.1

- Fixed a shutdown hang on Fabric and Forge after Temper & Tang created or updated its config. Existing settings carry over automatically.
- Forge now recognizes metal recipes using Forge ingot, plate and nugget tags. Use the exemption list to keep particular tools at the crafting table.

## [0.10.3]

### Practice and equipment traits

- Keep your levels. Train each trade with accurate work, move on to advanced bow frames and earn Masterwork settings by making both rings and necklaces.
- Lift inside a narrower cyan band and move on to harder stones as Cutting improves. Use `/temperandtang mastery` followed by `jewelry`, `cutting` or `bowyer` to check the next goal.
- Discover 15 new traits across weapons, mining tools, armor, shields and Bowyer builds. Exceptional rolls require at least 95% accuracy or build quality and have a 1 in 400 chance.

### Workshop and Creative

- Check all eight skills or a single track with `/temperandtang mastery`. Ordinary players can read their own progress.
- Try finished bows, graded jewelry and fully ranked techniques in the hammer tab. Creative players and operators can apply techniques, grades, traits and bow fittings or sample another jewelry grade.
- Breaking a secondary station part now requires the same tool as its base to recover the station. Stored supplies still drop.
- Workshop verification waits for the test chunks to tick before counting drops.

### Jeweler’s Bench

- Four empty markers on the wheel fill as you complete each pass. Your grade appears separately after the first pass.
- Cloudy facets now need inspection after the fourth pass. Press **I**, turn with **A/D** and press **Space** on a cloudy face to select it. Return to the wheel and earn **Precise** on that face.
- Each cloudy face gets one attempt. A successful polish clears that face and can restore quality. A miss leaves it cloudy and costs one grade, down to 1/5. Press **Enter** at the review prompt to finish as is, or **R** to save the stone for later. Only four original Precise passes earn **5/5**.
- Unfinished stones remember selected and spent facets across sessions. Finished gems keep their grade and stacking rules.

## [0.10.2]

### Minecraft 1.20.1

- Added Fabric and Forge builds with Java 17. Both completed the scripted Survival route through the Nether Alloy Forge.
- Fixed tin and silver ore drops and restored the bronze mining requirement for iron.
- Moved Hardened Point to stronghold libraries and bastion treasure chests. Removed the unavailable Rebound Head entry from the Creative tab and recipe lists.

### Minecraft 1.21.1 and 26.3

- Find four new blueprints in structures. Look for Insulated Soles in snowy village houses, Reinforced Treads in bastion bridges, Rebound Head in ominous trial vaults and Ratchet Lock in pillager outposts.
- Fit boots with packed ice to freeze water underfoot or with soul soil to move faster on soul blocks. Fit a mace with a wind charge to bounce after a falling smash. Fit an unloaded Bowyer crossbow with a tripwire hook to shorten charge time by 12%, 24% or 36%.

### Changed

- The Finishing Anvil book shows which gear fits, what the finish does and the next rank requirements even before you learn a blueprint. Hover over a locked recipe for its source or search by equipment, material or effect.
- The workshop and blueprint guides now explain the discoveries for each version and the trade-offs between finishes.

### Fixed

- Fixed the floating recipe book going dark under directional lighting, including on the Shaping Anvil.
- The Shaping Anvil now shows the clear-pattern shortcut separately from the reforge warning.

## [0.10.1]

### Added

- Forge silver tools and armor for a lighter, faster option below steel.
- With Simply Swords installed, forge tin, bronze, silver and steel versions of supported iron weapons when a native tier is missing.

### Changed

- Press **X** at the Shaping Anvil to clear a pattern and recover loose inputs. Bring offhand tongs for hot metal and leave room in your inventory.
- Quench unfinished gear, reheat it at the Charcoal Hearth, then press **R** on an empty Shaping Anvil to reforge it. Shift-clicking puts gear and Smithing Flux in their own slots.
- Tin, bronze, silver and steel have distinct equipment finishes. The bronze helmet icon follows the worn helmet's nose guard and the silver axe has a continuous grip.

### Fixed

- Copper equipment from Vanilla Backport follows the same smithing rules at startup and after a reload.
- Fixed a gap in the alloy forge fire animation when entering a station. Adjacent forges now flicker independently.
- Simply Swords greathammer heads now show the forged metal while keeping the wooden handle.

## [0.10.0]

### Added

- Build a shortbow, longbow, recurve or arbalest at the Bowyer's Bench. Crossbows now have their own stock, limbs, lock and trigger sequence.
- Earn Bowyer XP through skilled work and first bullseyes at three distances. Fit weapons from copper through netherite, refit loot once, restring worn gear and improve weak fittings.
- See your maker's mark, score and next fitting on the weapon. Match material finishes across the draw, loaded arrow and firework poses. Vanilla crafting remains available.
- Follow the beat, strike count and accuracy at the anvils. Watch pass quality at the wheel and progress at the hearth, trough and forges.

### Changed

- Return to the Bowyer's Bench and press Space to continue from the last completed step with unchanged materials. Cancel during a run to start over.
- Bronze shortens the actual pull. Heavy frames trade speed for impact. A better cut diamond adds the difference in accuracy even after netherite.
- Workshop prompts account for server tick rate and measured network delay. Early, late and wrong-side feedback helps you adjust the next strike.
- Turn on Detailed workshop feedback to see timing offsets and accuracy. On the wheel, prepare to lift at Steady and lift as the pointer crosses cyan.
- Return to either anvil with the same materials to continue a paused job. Completed strikes and mistakes stay with the work.
- Fletching rewards a straight pass and a centered finish. Four sets still make 16 arrows. At 90% quality they make 17. Advanced bows and crossbows reward a steady draw inside the marked band.

### Fixed

- Refits preserve the weapon's name, enchantments and remaining durability percentage. Built-in fittings count once and a weaker rework cannot erase a stronger fitting.
- Hot iron requires offhand tongs. Interrupted work, duplicate collection attempts and spectator access have additional checks.
- The Bowyer’s Bench includes the current stroke in its quality estimate when you reach a valid release point. Waiting at the mark no longer improves a crooked pass.

## [0.9.7]

### Changed

- Both anvils show which side to use. Tap A for left or D for right. When the letter turns green, press Space on the beat or swing the hammer down. You can change sides while holding the hammer.
- Press R at an empty Shaping Anvil to see the reforging layout. Gold corners mark the Smithing Flux slot on the left. Place hot gear in the middle and the hammer on the right.

### Fixed

- Reopening the Shaping Anvil with only flux in place keeps it in reforging mode.
- The flux sits above the anvil surface, and the heading shows the gear you are reforging instead of the default pattern.

## [0.9.6]

### Changed

- The Charcoal Hearth and both Alloy Forges now show your inventory on the right so you can reach the fuel hatch and casting mold.
- A water bucket can top up a half-full trough. Excess water spills out. If the trough is already full, you keep the water.

### Fixed

- Hot bars no longer linger on the hearth after you return and collect the heated metal.
- Both Alloy Forges keep a dim glow behind the grate while the chimney finishes smoking.

## [0.9.5]

### Added

- Eleven Finishing Anvil techniques for weapons and armor. Cut emerald, nacre, coral and prismarine now have uses in the smithy.
- Twenty permanent blueprint unlocks. Search structures by default. Packs can enable crafting, mix sources or waive an unlock by technique.

### Changed

- Learn the matching blueprint before starting a ranked technique. One sheet teaches every rank. Existing finishes stay on your gear.
- Repairs and lightweight grips remain available without a blueprint. The workshop book and recipe displays show the required supplies and grades.

## [0.9.4] - 2026-12-25

### Changed

- Press **R** between cuts to retrieve a stone with its progress intact. Tap **C** to start and lift as an alternative to holding the left mouse button.
- Click the bellows for one full squeeze or drag them down.
- Cast bronze at the Alloy Forge with three copper ingots, one tin ingot and fuel. Bronze Blend is gone from crafting and Creative. You can still smelt any you have left.

### Fixed

- Keep focus on the current station when hovering over another workshop. Refresh its blocks after the camera returns.
- Accept the first cut when the mouse goes down as the dop stick appears.
- Keep the selected shaping pattern while loading materials and outline the hammer position.
- Browse shaping recipes while working or before collecting an item without changing the active pattern. The book uses the configured strike count.
- The Jeweler's Bench remembers the selected design while a cut gem is on the wheel. Reopening a completed piece shows its actual name.
- The Charcoal Hearth and both Alloy Forges now start a valid batch even when you leave immediately after loading it.
- The recipe book counts only cut stones that meet the grade for Precision Cutting, Delicate Extraction and mining speed treatments.
- The Shaping Anvil returns containers to their original slots when a recipe uses only part of the grid.
- Hot equipment on the Finishing Anvil requires offhand tongs to lift. Let it cool in place to start finishing.
- The Shaping Anvil shows the actual workpiece after reopening and tells you when it needs reheating. Reforging ignores any previously selected refining pattern.
- The trough water on Fabric 1.21.1 is transparent again. Workshop items no longer render twice on that loader.
- Quenching finishes even if you leave the trough closed. Breaking it after the dip finishes returns the quenched item.
- Wooden and metal tongs sit in the grip with their jaws facing forward in either hand. Flux, compounds, the balance weight and the lightweight grip use the same hand poses as other supplies.
- Hot metal still cools and wears down your tongs while you hold it on the cursor in an open container. Without tongs, it can still burn you.
- Reopening the trough mid-quench resumes the dip at the right point. Completed quenches keep their full progress.
- Missing the final pass on a gemstone no longer gives a success flash just because the stone kept its grade.
- Both alloy forges show the time left and the finished count. A short metal sound marks completion, and the solid bar stays visible above the mold until collected.
- The forge follows the live batch after you leave. Ingredients sit behind the grate, and moving spare ingredients no longer clears a finished batch.
- Clearing a pattern also clears its ingredient hints.

## [0.9.3] - 2026-12-25

### Added

- Find all ten rough stones and every cut grade from 1/5 to 5/5 in Creative. Finished stones show cloudy facets and master cuts in their tooltips.
- Follow 15 advancements from your first workstation to a flawless cut or a Masterwork setting.
- Discover station, supply and furnace recipes in Minecraft’s recipe book as you collect materials.
- Open the hammer tab in Creative to browse the stations in order, find all five technique blueprints and compare the three jewelry tiers.

### Changed

- Matching finished gems stack to 64. Random cutting paths no longer split stacks.
- Mouse steering follows the wheel through short bursts and settles for the lift. Hammer bursts leave a slower recovery beat.
- Each metal has its own heating time on the Charcoal Hearth. Reheating an unquenched piece uses the metal it was forged from.
- The floating recipe book keeps page details aligned and gives ranks and ingredient counts their own space.
- Cleaned up overlapping surfaces on the jeweler's bench, hearth and alloy forges.

### Fixed

- Restored missing vanilla smithing slot icons for the diamond upgrade template and smoothed out recipe book page turns.
- Fixed the Alloy Forge and Nether Alloy Forge disappearing when you step away during a pour. The Charcoal Hearth and Jeweler's Bench also keep their models visible while Minecraft redraws the area.
- Restored the smaller Smithing Hammer and aligned its handle with either hand, including in the inventory preview.
- Loaded fuel and ingredients stay visible through both forge hatches when you close them.
- Left click works again at the Jeweler's Bench and other hands-on workstations on Minecraft 26.3 for Fabric and NeoForge. You can hold to grind a gem and release to finish the pass.

## [0.9.2] - 2026-12-24

### Changed

- Gear shows craftsmanship, material, trait and finish together. Hold Shift for tradeoffs, strike accuracy and the smith's name.
- Workpieces identify the item inside. Hot pieces show time remaining and cold ones point you to the hearth.
- Check a cut gem for its uses or hold Shift to see the Masterwork bonus. Jewelry tells you when it is decorative.
- Workshop tools, pails, finishing supplies and blueprints explain where to use them.
- Equip tongs in your offhand to pick up hot metal.
- Drag a workpiece into the water to start quenching. You can still use Space from the rim.
- The hearth heats on its own. Each manual squeeze of the bellows adds up to 12 ticks of heating without increasing the total fuel cost.
- Both anvils show the full hammer swing and rebound when you strike with the mouse.

### Fixed

- Closing a workstation could leave its interactive items overlapping the saved items.
- The trough showed metal tongs even with an empty offhand.
- The jeweler's bench now explains when a tap was too short or a stack is still on the cursor.

## [0.9.0] - 2026-12-24

### Added

- Learn five permanent smithing techniques from structure loot. Trade spare sheets or hand them out from Creative in worlds without structures.
- Define blueprint requirements for shaping recipes, finishing ranks and mining edges in datapacks.
- Look up missing techniques and their locations in the floating workshop book. JEI and EMI show the five discoveries and their finishing passes on supported versions.
- Hold the hammer, lift between blows and swing down on green. Space remains available for keyboard play.
- Leave tools, materials and finished work at the station. Break it to pick up the stored items.
- Drag fuel into the hatch of the hearth or either forge. A loaded batch starts on its own and resumes after refueling.
- Pour a pail or bucket into the trough and drag hot metal off the rim with tongs. Space still works.
- Rank up geometry, treatment and fittings independently. Repair worn gear with matching stock or touch up a lightly worn edge with flint.
- Aim left or right during advanced hammer work. The handbook shows your trade level and the next rank.
- New rings and necklaces carry the jeweler’s name. Each stone has its own cutting thresholds and a distinct effect.
- Finish forged mining tools with cut quartz for Precision Cutting I-III or cut amethyst for Delicate Extraction. The handbook shows the Tools level, cut grade and strike accuracy for each step.
- Press G at a workstation to open the Smith's Handbook. Browse ingredients, pin a recipe or drag the spine. F opens pattern search directly at the shaping anvil.
- The hearth and alloy forges show the server's refining and alloy recipes.
- Cut ender pearl, prismarine, nacre, coral and amber at the bench. The handbook lists amber when resin clumps are available. All five support every band, setting and necklace.
- Turn the stone under the lens to read the next pass. The wheel shows your starting angle.
- Reduced workstation motion keeps automatic close-ups off. The option is local to each player.
- Root & Remedy pressed oil can replace clay in tempering compound.

### Changed

- Only a Masterwork setting with a grade 4 or 5 cut grants a jewelry bonus. Existing workshop jewelry follows the same rule. Metal choice is cosmetic.
- Both anvils share a working height. Finishing materials rest directly on the iron face.
- By default, the enchanting table and vanilla anvil reserve nine overlapping enchantments for workshop techniques on supported gear.
- Steel upgrades now need a finished Cut Diamond. Its grade affects durability and damage, armor or mining speed. The same cut carries over to netherite. Existing gear without a cut keeps its stats.
- Retouched the ten cut stones, workshop supplies, blueprints and tin, bronze and steel gear. The creative tab skips unfinished stone placeholders.
- Anvils show the last strike and running accuracy. Finished grades use the same colors as equipment tooltips.
- The hearth and forges identify the current process. The trough reports the remaining quenches and finishing no longer costs XP levels by default.
- A 95% run guarantees at least Superior. Masterwork requires at least 92% accuracy. Better timing earns more experience, especially on new pieces.
- The bellows draw and compress in separate strokes. Ingots turn on the grate, and the crucible tips as molten metal runs into the mould.
- Tongs steady the blank as the hammer draws it out. Watch the shaped metal cool in the trough before the final polish.
- The camera follows the pour, dip and final strokes. It stays still during timed strikes.
- A corrective polish returns to the cloudy facet. A level 10 cutter's bonus travels with a newly cut stone.

### Fixed

- Upgrading a fully finished diamond item now checks Nether Forging before carrying the final rank into netherite. The smithing table keeps the inputs if the technique is missing.
- Anvils, furnaces and the trough reject strikes, starts and output requests from players outside the active session.
- Nine workshop models now supply their missing particle textures on 26.3.
- The jeweler's controls use the correct key codes on Minecraft 26.3.

## [0.8.6] - 2026-12-21

### Added

- Rings and necklaces use dedicated equipment slots. Install Trinkets for Fabric 1.21.1, Trinkets Updated for Fabric 26.3 or Curios API for NeoForge on both the client and server.
- Inspect a stone under the mounted magnifying glass with **I** and rotate it with **A** or **D**. Press **I** again to return.
- Grinding fades in and out with stone contact. Polishing uses a finer scrape. A lower amethyst note signals a missed cut.
- The jeweler secures the stone with four presses on a ring or necklace. Inlaid pieces use a bezel. A cloth wipe finishes the piece. Leaving before the setting is finished returns both materials.
- Set gems in bronze, gold, silver, iron or netherite rings and necklaces. Unlock Inlaid at Jewelry level 5 and Masterwork at 10.
- Steer the dop stick against a continuously spinning wheel. Each stone has its own cutting difficulty. Follow the angle and depth inlays, then polish out a cloudy facet if needed.
- Cut amethyst, lapis, quartz, emeralds and diamonds at the two-block Jeweler's Bench.
- Reforged gear keeps its original maker and records the latest smith in the expanded tooltip.
- Track weapons, armor, tools and precision refining with `/temperandtang mastery`. Every five levels in a gear specialty count as one additional smithing level for matching quality rolls, capped at 20.

### Changed

- Both forges show the charge melting and pouring into the mold. Hearth heat follows the bellows, and the Water Barrel ripples as the metal cools.
- Honing now ends with a whetstone pass from guard to tip. Tempering and lightening use a burnisher.
- The shaping anvil draws hot stock together, follows each hammer blow across the workpiece and turns the finished blank for collection. The camera stays still throughout.
- Short patterns show the shaped blank before collection. Hot workpieces fade back to their material color, and hammer pitch varies by metal.

### Fixed

- Fixed garbled separators in cutting instructions and jewelry levels.
- A successful corrective polish improves a cloudy cut while keeping 5/5 for four precise passes.
- Only the active bench user can work the stone or collect the result.

## [0.8.5]

### Changed

- Search patterns by ingredient, item name or recipe ID. Use the arrow keys to move the gold marker and Enter to choose a pattern.
- The picker now draws only visible results and keeps the end of long searches in view.

## [0.8.4] - 2026-12-14

### Changed

- Added recessed trim and shading to both anvils and restored the metal panels on the Alloy Forge and Nether Alloy Forge.
- Reworked the Charcoal Hearth's grates, glowing coals and leather bellows.
- Aligned the Water Barrel's hoops around the corners, added wood grain inside and darkened the pivot on the quenching tongs.

### Fixed

- Preserve base armor protection when applying craftsmanship and finishing bonuses on Minecraft 1.21.1. [#2](https://github.com/BareMinimumStudios/temper-and-tang/issues/2)

## [0.8.3] - 2026-12-10

### Changed

- Fill the Water Barrel by right-clicking it with water. A wooden pail supplies one quench and a reusable iron bucket supplies two. Removed the container slot from the barrel interface.
- Hot workpieces glow faintly and flash at hammer impact on both anvils.
- Refresh the workshop clips with the current heating, shaping, quenching, and finishing steps.

### Added

- Craft a Wooden Pail before iron, fill it at a water source, and use each fill for one quench. Empty pails stack to 16 and wear out after five uses. Powder snow and common bucket tags are supported. Wooden Pails can also collect milk and bucketable modded liquid sources. Lava is excluded.

### Fixed

- Separate overlapping underside faces on the shaping and finishing anvils.

## [0.8.2] - 2026-12-01

### Changed

- Craft Wooden Tongs with a dark wood-grain texture from three sticks. The quenching animation shows the tongs you are holding.

### Fixed

- Hide the shaping pattern board and quenching tongs when the station interface closes.

## [0.8.1] - 2026-11-29

### Added

- Craft Wooden Tongs from two planks and a stick to handle hot metal before your first bronze alloy.

### Changed

- The Charcoal Hearth and both alloy forges burn one fuel item at a time and keep working with the GUI closed while their chunk is ticking. Refueling resumes paused batches.
- Skip redundant station updates while idle and while the workshop GUI is open.
- Rename the original Smithing Tongs to Metal Tongs.

### Fixed

- Keep fuel and the quenching bucket in their stations when you close the workshop.
- Let cooled ingots and nuggets stack with matching furnace output.
- Stack duplicate smithing blueprints while keeping different patterns separate.
- Show preview items in empty hammer, water bucket and fuel slots.

## [0.8.0] - 2026-11-29

### Added

- Port the full standalone workshop to Minecraft 26.3 on Fabric and NeoForge with Java 25.
- Forge a steel-core vanilla spear and upgrade it to diamond and netherite through the normal template progression.

### Changed

- Select the Minecraft version when building or publishing. Both targets stage separately and keep the same loader-specific version names.
- Fetch the anvil pattern list from the server so the picker works with the recipes loaded in the current world.

### Fixed

- Preserve modern equipment components, crafted material, and finishing through smithing upgrades.
- Update 26.3 tin and silver ore data and keep workshop multiblocks to one drop when broken.
- Keep the pattern list clear of the workstation instructions, show alloying prompts on both forges, and supply missing model particle textures.
- Show each forge once in JEI's alloying station list.

## [0.7.3] - 2026-11-29

### Fixed

- Add a steel-core shaping route for Epic Fight's spear so its diamond upgrade can be completed in survival on NeoForge.
- Rebuild craftsmanship bonuses for Cataclysm's unbreakable armor after native smithing upgrades.

### Changed

- Update the project license to Bare Minimum License v1.1.

## [0.7.2] - 2026-11-27

### Changed

- Reuse shaping-anvil slots between ticks and check the grid for cold metal in one pass.
- Select the highest-priority alloy recipe without sorting the full recipe list.

## [0.7.1] - 2026-11-27

### Added

- Add independent tin and silver generation toggles and concentrate veins at distinct Overworld heights.
- Add the original silver-white tin equipment family and a darker steel palette.
- Add standalone silver resources, ore generation, common tags and Epic Knights silver blueprint integration.
- Add a small supported quench rest and a vertical-first, steeper tong path that clears the barrel.

### Changed

- Use the names Alloy Forge and Nether Alloy Forge and render the Nether palette consistently in the world, inventory and workshop view.
- Animate refining and alloying progress in EMI and JEI, and restore wooden quenching-barrel particles.
- Color shaping blanks from the selected metal palette while sharing their geometry and retaining wooden/leather details. Steel-core native recipes use the actual steel inputs.
- Use the same compact red-topped forge geometry for both furnaces, with a muted Nether tint and untinted fire on the advanced version.
- Preserve supplied animated logs, fire and interior textures and interpolate animation frames.
- Use title case for craftsmanship grade labels.

### Removed

- Remove the blaze-powder control and loose furnace particle effects; place fuel in the firebox and hide its display while burning.

### Fixed

- Align forge collision with the visible basin, body and chimney. Check the complete footprint before placing a station.
- Correct world cutout rendering for transparent furnace grates and bellows.
- Match focused and world models, separate coplanar door faces, and bring the focused camera closer.
- Anchor hearth gusts to the actual bellows nozzle and route them toward the coals through the complete scene transform.
- Correct front-view recipe row/column orientation, ground output displays, and separate the finishing compound from the timing track.

## [0.7.0] - 2026-11-24

### Added

- Add dedicated tin resources, bronze/steel equipment and worn armor textures, plus distinct workshop material and blueprint icons.

### Changed

- Separate hearth heating, ordinary alloying and Nether alloying; use clay/carbon station recipes and direct scrap-plus-gold netherite output.
- Accept ordinary furnace fuels, preserve container remainders and keep steel carbon separate from fuel.
- Give hearths and furnaces full workshop proportions, occupied placement space, shared session anchors and single-drop part cleanup. Safely assemble clear space around older station roots.
- Preserve legacy billet recovery, existing settings, native gear identity and template upgrade progression.

### Removed

- Keep tin as an alloy ingredient and remove the standalone dagger, spear and warhammer families. Extra weapons use installed optional equipment mods.

## [0.6.0] - 2026-11-24

### Added

- Add structure-found diamond templates and route Epic Knights diamond equipment through native steel counterparts.
- Add bronze-before-iron mining and bronze-compatible tongs for a reachable early workshop.
- Add the supplied water barrel and furnace, restore uniform tong thickness, and preserve tool UVs through rotation.
- Add counted high-temperature netherite alloying and data-driven precision refinement with scrap recovery.
- Add optional EMI/JEI workshop recipe categories and a complete model/scene resource audit.

### Changed

- Use five craftsmanship grades, migrate old Exceptional records, and apply quality to handling and mining speed.
- Exclude unique/runic Simply Swords families from forging and reforge acceptance.
- Preserve normal optional weapon identities, including steel-core recipes and template-gated diamond upgrades.
- Preserve workshop inputs through disconnect/reconnect and calibrate bounded rhythm timing from server-measured connection round trips.
- Verify actual two-client custody, cancellation and precision refinement under delayed TCP on both loaders; remaining acceptance stays in progress.

## [0.5.1] - 2026-11-24

### Added

- Add searchable pattern selection with F, automatic layout matching, and restoration of a valid saved pattern.
- Add the Mine Furniture pallet support and matching timber surfaces, with retained creator credit.

### Changed

- Allow pattern selection while holding hot stock; prevent mouse-release clicks from activating nearby stations.
- Center the four workstation cameras and align station collision geometry in every horizontal orientation.
- Adapt the supplied Workshop Six hearth, anvils, hammer, tongs and animated bellows; fit the hearth and bellows inside one block.
- Smooth quenching acceleration and jaw closure, calibrate tool contacts, and synchronize air bursts to actual compression.
- Keep rhythm notes continuous across phrase changes and bound clock corrections so the marker cannot reverse under jitter.
- Reuse bellows leather meshes to reduce allocation during animation.
- Restrict alloy additives to an extendable ingredient tag; retain server-enforced finishing material restrictions.
- Build against Diegesis beta.19 on Fabric and NeoForge.

## [0.5.0] - 2026-11-23

### Added

- Added standalone bronze/steel tools and armor, plus bronze/iron/steel daggers, spears and warhammers (27 owned equipment items total).
- Added counted, data-driven hearth refining and alloying with a separate additive dish, concise yield/fuel guidance and exact input consumption.
- Added steel ingots, nuggets and storage blocks; retained the furnace bronze bootstrap and added bronze tongs crafting.
- Added common tags, vanilla armor trims, appropriate creative tabs and optional Better Combat profiles.
- Added codec, batch, survival-route, cancellation, preservation and actual workstation client checks on both loaders.

### Changed

- Bridged only Epic Knights' unchanged fast steel shortcut into carbon alloying. Removed/custom recipes remain authoritative.
- Preserved native gilding material records and external upgrade components, raw durability adjustments and foreign affixes without quality stacking.

## [0.4.2] - 2026-11-23

### Changed

- Preserved separate bellows compression puffs while smoothing their timing, texture, fade-in and the coals' brightness response.
- Gathered heated ingredients onto the anvil face before the first strike, then retained the existing shaping sequence.
- Recorded accurate bronze, accurate expert diamond triples, missed-note recovery and deliberately poor forging, using actual survival actions and unchanged random quality rolls.

## [0.4.1] - 2026-11-23

### Added

- Added visible, directed air streaks at the bellows nozzle, timed to compression, plus a brief flame and ember response.

### Changed

- Replaced separate phrase lights with incoming gold strike markers on the same timing rail. Every note crosses one fixed green target; upcoming notes keep their spacing as the active strike changes.
- Made the perfect band match its actual time window on a shared track scale. Added full-bright target and note visuals for readability.
- Kept quality based on accuracy: doubles and triples do not grant a separate rarity bonus. Missed notes reduce accuracy as before.

## [0.4.0] - 2026-11-23

### Added

- Added compact stage, action and ingredient guidance, with muted color cues, H for optional help and Shift for detailed equipment tooltips.
- Added recorded material trade-offs, with additive common tags and neutral behavior for unrecognized materials.
- Added one accuracy-influenced, server-rolled equipment trait; material and equipment family influence its pool. Finishing preserves traits and paid reforging replaces them.
- Added distinct intermediate blanks for tools, polearms, shields and all armor slots, scaled to each recipe's required blow count.
- Added practical tool rests and blueprint clips without retiming the hammer, bellows or quenching motions.

### Changed

- Preserved raw durability baselines, wear, names, enchantments, foreign data, material/trait strengths and netherite upgrade behavior.

### Fixed

- Closed the metal-tool filter gap, including low-damage hoes. Verified complete cross-mod pattern routes rather than only their recipe matches.

## [0.3.2] - 2026-11-23

### Added

- Added fitted bench planks, joinery pegs, foot bindings and anvil holdfasts.
- Added soot lining, an ash-pan pull, nozzle collar and braced bellows support to the hearth.
- Added separate trough staves, band rivets and a timber drain plug.

### Changed

- Recessed the anvil tooling holes while preserving both striking surfaces.
- Wrapped the finishing stump with continuous iron bands and added fine end-grain checks.
- Detailed the bellows with lid tacks, handle fittings and leather welts that follow the existing folds.
- Preserved the simpler hammer, strike/dip motions, timing, sounds, particles, recipes and configuration.

## [0.3.1] - 2026-11-23

### Changed

- Matched the inventory and animated hammer, with exact workpiece contact, metallic impact sounds and visible sparks on both anvils.
- Shaping now progresses from ingredients through a billet and blade blank; completed equipment appears after the final blow.
- Tongs grip and dip the workpiece below the water, with steam and a hiss at immersion.
- Refined workstation frames, metal bands and fasteners; separated timing gauge layers and smoothed motion between server updates.
- Preserved recipes, progression, costs and existing configuration settings.

### Fixed

- Added folding leather bellows with a hinged lid, handle, airflow and responsive embers. Corrected overhanging model UVs.
- Kept changing progress captions fully visible instead of restarting their fade on every strike.

## [0.3.0] - 2026-11-23

### Added

- Standalone shaping for supported shaped and shapeless equipment recipes, including metal armor, tools, shields, Simply Swords and Epic Knights.
- Variable hammer timing with scored accuracy, missed-beat penalties, latency tolerance and server-owned random quality rolls.
- Six craftsmanship grades, maker and accuracy records, player smithing mastery and reusable advanced blueprints.
- Heated gear reforging with consumable flux, bounded mastery gains and safeguards against free repair or repeated bonuses.
- Directional workstations, contextual slots, timing gauges, owned tongs animation, water, embers, tiny strike sparks and varied anvil sounds.

### Changed

- Precision finishing complements craftsmanship; names, enchantments, foreign data and damage survive the workflow and netherite upgrades.

## [0.2.1] - 2026-11-22

### Added

- Added owned, craftable and iron-repairable Smithing Tongs with additive common tool tags.
- Added standalone server-side contact burns, bounded tongs wear, cursor protection and inventory cooling.
- Added handling configuration, tooltips, isolated in-game checks and cooldown tests.

### Changed

- Updated the workshop guide around a complete standalone workflow.

## [0.2.0] - 2026-11-22

### Added

- Added Diegesis charcoal hearth, shaping anvil and quenching trough with original block/control geometry.
- Added fuel-paid batch heating, working-heat tooltips, ghost patterns, rhythmic hammer work, native quality limits and water-paid quenching.
- Added standalone shaping recipes and encoded unquenched workpieces to preserve the quenching progression.
- Added thermal operator diagnostics, timing tests and a survival workshop guide.

### Changed

- Preserved native heat/cooling, names, enchantments, damage, quality, batch counts and foreign data.
- Committed results on the final strike, guarded repeated actions, and kept cancellation costs explicit.

## [0.1.2] - 2026-11-22

### Added

- Added a wood-and-copper finishing anvil model with matching collision and no vanilla repair menu.
- Added a compact inventory tray, material effect tooltips, worn-tool guidance and XP feedback.
- Added recipe matching/assembly and station cancellation/restriction diagnostics.

### Changed

- Replaced the red control with a working hammer, swing animation, metallic strikes and a completion sound.
- Expanded common crafting ingredient tags and preserved existing pack recipe overrides.
- Verified packaged NeoForge client interaction, item preservation, native quality, save/reload, cancellation and restrictions; both loader servers passed with and without optional integration mods.

## [0.1.1] - 2026-11-22

### Added

- Added a Space-key strike route with the same server validation as button clicks.
- Added persistent workstation instructions, synchronized strike progress and output guidance.
- Added an operator-only, isolated station-action verification command.

### Changed

- Enlarged the finishing strike control and gave it an explicit hitbox.

## [0.1.0] - 2026-11-22

### Added

- Added Diegesis finishing-anvil logic and scene, validated Fzzy Config settings and survival material content.
- Added optional weapon integration, bounded non-stacking finish rules and server tick-based work validation.
- Added CI, local build scripts, artifact verification and opt-in draft-release staging.
- Material-dependent tempo and precision, fixed-beat double/triple phrases, pulsing targets and note lights.
- Contact-synchronized warm flashes, stronger perfect sparks and faster hammer response.
- Independent difficulty and rhythm configuration switches; ingredient and preservation rules retained.

### Changed

- Established the studio Kotlin/Cloche cross-loader layout and BML license.
- Pinned Gradle 9.9.2 with a verified distribution checksum.

[Unreleased]: https://github.com/BareMinimumStudios/temper-and-tang/compare/v0.9.7%2B26.3...main
[0.9.7]: https://github.com/BareMinimumStudios/temper-and-tang/compare/v0.9.6%2B26.3...v0.9.7%2B26.3
[0.9.6]: https://github.com/BareMinimumStudios/temper-and-tang/compare/v0.9.5%2B26.3...v0.9.6%2B26.3
[0.9.5]: https://github.com/BareMinimumStudios/temper-and-tang/compare/v0.9.4%2B26.3...v0.9.5%2B26.3
[0.9.4]: https://github.com/BareMinimumStudios/temper-and-tang/compare/v0.9.3%2B26.3...v0.9.4%2B26.3
[0.9.3]: https://github.com/BareMinimumStudios/temper-and-tang/compare/v0.9.2%2B26.3...v0.9.3%2B26.3
[0.9.2]: https://github.com/BareMinimumStudios/temper-and-tang/compare/v0.9.0%2B26.3...v0.9.2%2B26.3
[0.9.0]: https://github.com/BareMinimumStudios/temper-and-tang/compare/v0.8.6%2B26.3...v0.9.0%2B26.3
[0.8.6]: https://github.com/BareMinimumStudios/temper-and-tang/compare/v0.8.5%2B26.3...v0.8.6%2B26.3
[0.8.5]: https://github.com/BareMinimumStudios/temper-and-tang/compare/v0.8.4%2B26.3...v0.8.5%2B26.3
[0.8.4]: https://github.com/BareMinimumStudios/temper-and-tang/compare/v0.8.3%2B26.3...v0.8.4%2B26.3
[0.8.3]: https://github.com/BareMinimumStudios/temper-and-tang/compare/v0.8.2%2B26.3...v0.8.3%2B26.3
[0.8.2]: https://github.com/BareMinimumStudios/temper-and-tang/compare/v0.8.1%2B26.3...v0.8.2%2B26.3
[0.8.1]: https://github.com/BareMinimumStudios/temper-and-tang/compare/v0.8.0%2B26.3...v0.8.1%2B26.3
[0.8.0]: https://github.com/BareMinimumStudios/temper-and-tang/compare/v0.7.3...v0.8.0%2B26.3
[0.7.3]: https://github.com/BareMinimumStudios/temper-and-tang/compare/v0.7.2...v0.7.3
[0.7.2]: https://github.com/BareMinimumStudios/temper-and-tang/compare/6353020...v0.7.2
[0.7.1]: https://github.com/BareMinimumStudios/temper-and-tang/compare/c3e08b9...6353020
[0.7.0]: https://github.com/BareMinimumStudios/temper-and-tang/compare/bdf5f37...c3e08b9
[0.6.0]: https://github.com/BareMinimumStudios/temper-and-tang/compare/1c9d0f5...bdf5f37
[0.5.1]: https://github.com/BareMinimumStudios/temper-and-tang/compare/14482d0...1c9d0f5
[0.5.0]: https://github.com/BareMinimumStudios/temper-and-tang/compare/4a801bf...14482d0
[0.4.2]: https://github.com/BareMinimumStudios/temper-and-tang/compare/51dcc71...4a801bf
[0.4.1]: https://github.com/BareMinimumStudios/temper-and-tang/compare/a7e66cf...51dcc71
[0.4.0]: https://github.com/BareMinimumStudios/temper-and-tang/compare/1b4ec58...a7e66cf
[0.3.2]: https://github.com/BareMinimumStudios/temper-and-tang/compare/dc761c0...1b4ec58
[0.3.1]: https://github.com/BareMinimumStudios/temper-and-tang/compare/d52b233...dc761c0
[0.3.0]: https://github.com/BareMinimumStudios/temper-and-tang/compare/b774aad...d52b233
[0.2.1]: https://github.com/BareMinimumStudios/temper-and-tang/compare/c4060c7...b774aad
[0.2.0]: https://github.com/BareMinimumStudios/temper-and-tang/compare/ab56ffa...c4060c7
[0.1.2]: https://github.com/BareMinimumStudios/temper-and-tang/compare/9134f93...ab56ffa
[0.1.1]: https://github.com/BareMinimumStudios/temper-and-tang/compare/3f6cf8b...9134f93
[0.1.0]: https://github.com/BareMinimumStudios/temper-and-tang/commit/3f6cf8b

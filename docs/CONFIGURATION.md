# Make the workshop fit your world

Settings live in `config/temperandtang/config.json5`. Use the supplied configuration screen or edit the file while the game/server is stopped, then restart.

| Setting group | What you can change |
| --- | --- |
| Reduced workstation motion | Local camera preference. Suppresses automatic close-ups. Setting Minecraft FOV effects to zero also turns them off. |
| Compact workshop feedback | Hides the left meter label while keeping timing, accuracy and warnings. |
| Detailed workshop feedback | Shows timing offsets and progress for practice. Leave this off for fewer numbers. |
| Heating | Working heat, reheating and hot-metal contact |
| Striking | Strike count, timing windows, material difficulty and rhythm phrases |
| Craftsmanship | Accuracy, mastery and luck contributions, and overall quality strength |
| Finishing | Experience cost, treatment strength and refinishing |
| Equipment | Recipe routing and optional equipment integrations |
| Bowyer’s Bench | Set `bowyerEnabled` to false to disable bench work or `bowyerArrows` to false to disable just arrow batches. Both default to true. Vanilla recipes remain available. |
| World Generation | Toggle tin and silver ore independently in new Overworld chunks |

Use recipe and item/block tags in datapacks for material costs and accepted ingredients. Reload datapacks after changing recipe integration. A changed setting does not silently rewrite every existing item; recorded workmanship stays with the equipment.

## Smithing exemptions

Open **Integration → Smithing exemptions** in the Temper & Tang config, or edit `smithingExemptions` in `config/temperandtang/config.json5`. Set it in your singleplayer instance or on the server for everyone. Restart the game or server to rebuild the recipe list.

When you upgrade, the new list starts empty. You can leave it that way to keep the existing smithing rules.

For example, this keeps iron pickaxes, vanilla copper equipment and one mod’s items on their original recipes. Replace `examplemod` with the mod ID you want.

```json
{
  "smithingExemptions": "minecraft:iron_pickaxe, minecraft:copper_*, examplemod:*"
}
```

- **One item** · Use the full output ID. For example, `minecraft:iron_pickaxe` keeps the crafting table recipe for an iron pickaxe. Iron swords still need the shaping anvil.
- **One family** · A trailing star matches every output with that prefix. `minecraft:copper_*` covers vanilla copper gear. If another mod supplies the copper gear under its own ID, use its namespace.
- **One mod** · `examplemod:*` matches all outputs in that namespace. A bare star or a wildcard in the middle is invalid. The log reports malformed entries and the rest of the list still works.

Separate entries with commas. Use lowercase **item IDs**, not recipe names, translation keys or ingredient tags. For example, exempting `minecraft:iron_ingot` does not exempt gear made of iron. Use **F3 + H** and hover over an item to see its ID. The default empty string `""` keeps normal Temper & Tang progression.

Exemptions preserve recipes that actually exist. They apply before automatic shaping, diamond and netherite recipe changes, and the Epic Knights steel blasting conversion. For example, `minecraft:diamond_hoe` keeps its original crafting recipe without requiring a steel hoe, template or cut diamond. A removed recipe stays removed. An explicit datapack shaping recipe or native smithing recipe keeps its own station.

You can still reforge and finish supported gear. Optional stamped variants remain available for upgrade paths. Enchantment restrictions use `reserveTechniques` separately. To exclude an item from equipment support more broadly, see [equipment tags](WORKSHOP_COMPAT.md).

## Workshop progression

- `rhythmPhrases` defaults to `true`. Set it to `false` to play single beats on both anvils. You still need to time each strike. This keeps the accuracy targets and material requirements intact.
- `directionalStrikes` defaults to `true`. Hard metals and advanced techniques ask players to aim with A or D before timing each burst. Turn this off for timing alone.
- `allowRefinishing` controls swapping a different technique into an occupied slot. Players can improve the same technique with **R** even when swapping is off. Reworking never awards mastery.
- Starter rank uses 60% of configured honing damage, 8/15 of tempering durability and half the weight damage with 60% of the speed cost. Lightweight grips default to 4% attack speed and zero durability cost. Existing configs keep their own grip values.
- `chargeVanillaLevels` defaults to `false`. Enable it to charge the configured `experienceLevels` for finishing.
- `reserveTechniques` defaults to `true`. On supported equipment, the enchanting table and vanilla anvil reserve Fortune, Silk Touch, Efficiency, Sharpness, Knockback, Protection, Feather Falling, Unbreaking, Mending, Looting, Sweeping Edge, Breach, Fire Protection, Blast Protection, Projectile Protection, Thorns, Respiration, Aqua Affinity, Depth Strider, Swift Sneak, Frost Walker, Soul Speed, Wind Burst and Quick Charge for workshop alternatives. On ordinary wooden crossbows, only Quick Charge is reserved. Existing enchantments remain. Other mods that apply enchantments directly may bypass these menus.

## Blueprint sources

Edit `config/temperandtang/config.json5` on the server or in your singleplayer instance and restart. Structure loot affects newly rolled containers. Already learned techniques stay learned.

| `blueprintSource` | Where sheets come from | Study needed |
| --- | --- | --- |
| `FOUND` (default) | Structures only | Yes |
| `CRAFTED` | Crafting table only | Yes |
| `BOTH` | Structures and crafting | Yes |
| `DISABLED` | Neither | No. Trade, gear and accuracy requirements still apply. |

To change individual sheets, use the IDs in the [blueprint guide](BLUEPRINTS.md). This example keeps the default for most sheets, lets players craft Diving Apparatus, and makes Hydrodynamic Fins available by crafting and in dungeons.

```json
{
  "blueprintSource": "FOUND",
  "blueprintOverrides": "diving_apparatus=CRAFTED,hydrodynamic_fins=BOTH",
  "blueprintChests": "hydrodynamic_fins=simple_dungeon@0.25"
}
```

Merge these fields into the existing file. A chest entry replaces that sheet's default locations. Repeat its ID to add more locations, separated by commas. Use paths relative to `minecraft:chests/` and a probability from 0 to 1. Leave both override strings empty to use the defaults. Operators and Creative players can distribute sheets directly.

## Craftsmanship

The server adds a random adjustment and a training adjustment to shaping accuracy, then limits the result to 0–100%. By default, `qualityLuck` of 0.20 gives a spread of ±10 percentage points. With `qualityMastery` of 0.10, the training adjustment ranges from −8 points for a beginner to +2 at full mastery. Set either value to zero to remove its contribution. With both at zero, a perfect run always produces Masterwork.

A score of 100% can produce Masterwork only when the original accuracy reaches 92%. Raw accuracy of 95% guarantees at least Superior regardless of settings. The grade affects new work. It does not reroll items already in the world. A perfect new piece grants 30 smithing XP and a perfect reforge grants 5 until trade level 5.

**Getting better at the anvil.** Your strikes train Smithing and the relevant trade together. From trade level 5 you need 50% accuracy for XP. At level 10 you need 70%. From trade level 5, qualifying work below 90% gives three quarters of the usual XP, rounded down. Aim for 90% for full credit. Reforging stops giving XP at trade level 5. Repairs and swapping the same fittings back and forth give none.

`traitPower` scales newly rolled traits, including Bowyer traits. The default is 1. Set it to 0 to turn off new rolls. Bowyer bonuses round to whole percentage points. Existing items keep their values. See [trait odds and bonuses](MATERIALS_AND_TRAITS.md).

At the station, H opens help. Shift shows the expanded equipment tooltip. [API and datapack reference](API.md) documents the stable tags and recipe types.

## Reading the beat

Turn on `distinctCues` for stronger visual cues. Use `minimalWorkshopHud` to hide extra labels while keeping warnings. Lower motion with `reducedStationMotion`. For single strikes, disable `rhythmPhrases`. The server still grades each strike and checks the side.

`latencyCompensationTicks` limits the timing correction for a network round trip. A private single-player world needs no network correction. The timing readout uses the world's tick rate.

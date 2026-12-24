# Make the workshop fit your world

Settings live in `config/temperandtang/config.json5`. Use the supplied configuration screen or edit the file while the game/server is stopped, then restart.

| Setting group | What you can change |
| --- | --- |
| Reduced workstation motion | Local camera preference. Suppresses automatic close-ups. Setting Minecraft FOV effects to zero also turns them off. |
| Heating | Working heat, reheating and hot-metal contact |
| Striking | Strike count, timing windows, material difficulty and rhythm phrases |
| Craftsmanship | Accuracy, mastery and luck contributions, and overall quality strength |
| Finishing | Experience cost, treatment strength and refinishing |
| Equipment | Recipe routing and optional equipment integrations |
| World Generation | Toggle tin and silver ore independently in new Overworld chunks |

Use recipe and item/block tags in datapacks for material costs and accepted ingredients. Reload datapacks after changing recipe integration. A changed setting does not silently rewrite every existing item; recorded workmanship stays with the equipment.

## Workshop progression

- `directionalStrikes` defaults to `true`. Hard metals and advanced techniques ask players to aim with A or D before timing each burst. Turn this off for timing alone.
- `chargeVanillaLevels` defaults to `false`. Enable it to charge the configured `experienceLevels` for finishing.
- `reserveTechniques` defaults to `true`. On supported equipment, the enchanting table and vanilla anvil reserve Fortune, Silk Touch, Efficiency, Sharpness, Knockback, Protection, Feather Falling, Unbreaking and Mending for workshop alternatives. Existing enchantments remain. Other mods that apply enchantments directly may bypass these menus.

## Craftsmanship

The server adds a random adjustment and a training adjustment to shaping accuracy, then limits the result to 0–100%. By default, `qualityLuck` of 0.20 gives a spread of ±10 percentage points. With `qualityMastery` of 0.10, the training adjustment ranges from −8 points for a beginner to +2 at full mastery. Set either value to zero to remove its contribution. With both at zero, a perfect run always produces Masterwork.

A score of 100% can produce Masterwork only when the original accuracy reaches 92%. Raw accuracy of 95% guarantees at least Superior regardless of settings. The grade affects new work. It does not reroll items already in the world. A perfect new piece grants 30 smithing XP and a perfect reforge grants 5.

At the station, H opens help. Shift shows the expanded equipment tooltip. [API and datapack reference](API.md) documents the stable tags and recipe types.

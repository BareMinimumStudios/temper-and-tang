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

At the station, H opens help. Shift shows the expanded equipment tooltip. [API and datapack reference](API.md) documents the stable tags and recipe types.

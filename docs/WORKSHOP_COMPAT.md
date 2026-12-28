# Add equipment to Temper & Tang

Use an item tag if you know the item IDs. Use a recipe override if you need to change how players obtain a particular item. Use the Kotlin or Java API if eligibility depends on behavior your mod can identify in code.

## For players and pack makers

To keep an item's normal crafting recipe and still allow optional workshop improvements, use [smithing exemptions](CONFIGURATION.md#smithing-exemptions). Set `smithingExemptions` to a comma-separated list of output item IDs or prefixes. No datapack is needed for this option.

The example below uses the 1.21.1 layout. On 1.20.1, use `pack_format` 15, `tags/items/` for item tags and `recipes/` for recipes. Create a folder in the world's `datapacks` directory with this layout. On a dedicated server, use the server world's `datapacks` directory.

```text
workshop-compat/
  pack.mcmeta
  data/
    temperandtang/
      tags/
        item/
          forgeable_equipment.json
          excluded_equipment.json
```

Put this in `pack.mcmeta`.

```json
{
  "pack": {
    "pack_format": 48,
    "description": "Extra Workshop Equipment"
  }
}
```

Put this in `forgeable_equipment.json` and replace the example ID with the ID of your weapon, tool, armor, or shield. Advanced tooltips (F3+H) show item IDs.

```json
{
  "replace": false,
  "values": [
    { "id": "examplemod:steel_spear", "required": false }
  ]
}
```

For a boss weapon or other special item you want Temper & Tang to skip, put the same JSON structure in `excluded_equipment.json` with the item ID to exclude. Exclusions take precedence. The optional entry lets the pack load when the other mod is absent. Leave out files you don't need.

With recipe integration enabled, eligible shaped and shapeless recipes with recognized metal or gear inputs can be routed to the shaping anvil. The tag makes the item eligible. To supply a missing recipe or use ingredients the automatic route doesn't recognize, author a `temperandtang:shaping` or `temperandtang:shaping_shapeless` recipe under `data/<namespace>/recipe/`. Use the original recipe's namespace and path to override it. Keep any original load conditions when the output belongs to an optional mod. See the [API reference](API.md#thermal-recipes-and-stock) for the recipe types.

Run `/reload` or restart the world. Confirm the pack appears in `/datapack list enabled`, then check the item in the shaping station and in EMI or JEI if installed. If you're routing a crafting recipe, try its original pattern in a crafting table as well. If the viewer still shows the old route, reconnect and compare it with the station.

## For mod authors

You can ship the same tag files in your mod's data resources. Use common material tags such as `c:ingots/steel` in your recipes so multiple providers can supply the ingredient. If you need a code-based check, call `TemperAndTangApi.registerEquipmentPredicate` during common setup. Keep the call in an optional integration entry point and register it on both sides. Predicates must be deterministic and side-effect-free, and the usual eligibility checks still apply. See the [API reference](API.md#code-integrations).

The current item tags do not assign Epic Fight movesets, scale custom ability damage, or configure quality transfer at a third-party upgrade station. Movesets belong in Epic Fight's weapon data. For the other cases, test combat or the native upgrade directly before advertising support.

# Smithing blueprints

Hold a technique blueprint and use it while looking away from a block. You learn it permanently for that world. Survival consumes one copy the first time. Keep extras for another smith. Creative keeps the sheet. A duplicate or a sheet from an unavailable pack costs nothing.

Press **G** at the anvil to see the next step. Finding the recipe in the book or pinning it does not teach it. A pattern you scribed with **B** is still a reusable copy of a layout. You can't scribe a discovery.

## Finding each technique

| Blueprint | Where to find it | What you can make |
| --- | --- | --- |
| Advanced Tempering | Village weaponsmiths and toolsmiths | Tempered II and III with tempering compound |
| Precision Cutting | Abandoned mineshafts | More drops with three successive quartz cuts |
| Delicate Extraction | Ancient cities | Intact blocks with a cut amethyst |
| Reinforced Plate | Stronghold libraries, corridors and crossings | Plated III and IV with steel nuggets |
| Nether Forging | Bastions, especially treasure chests | The last rank of Tempered, Plated, Keen or Optimized on netherite |

Each rank still takes a separate pass at the finishing anvil. Miss the accuracy target and you can retry with the same materials. Check the relevant trade with `/temperandtang mastery`.

| Pass | Material for this pass | Trade level | Accuracy | Minimum equipment grade |
| --- | --- | --- | --- | --- |
| Precision Cutting I / II / III | Quartz cut to 3 / 4 / 5 out of 5 | 2 / 5 / 10 | 65 / 80 / 95% | Any forged tool |
| Delicate Extraction | Amethyst cut to at least 4/5 | 5 | 80% | Any forged tool |
| Tempered II / III | One tempering compound | 5 / 10 | 75 / 95% | Fine / Superior |
| Plated III / IV | One steel nugget | 5 / 10 | 75 / 95% | Fine / Superior |
| Keen V | One honing compound | 10 | 95% | Superior |
| Optimized V | One lapis cut to 5/5 | 10 | 95% | Superior |

Quartz, amethyst and lapis compete for the same slot. Choose one path per tool. Mix a clay ball with coal or charcoal for tempering compound. Mix flint with sand for honing compound. The other fittings use a balance weight (two iron nuggets), a lightweight grip (leather and string) or plain leather for cushioned boots.

On netherite, the last rank of tempering or plating needs **both** the regular technique and Nether Forging. If the diamond gear already has one of these final ranks, study Nether Forging before upgrading it. The smithing table keeps all three inputs until you qualify. Alloying and ordinary upgrades still work without a study.

## Worlds without structures

In Creative, search for **Smithing Blueprint** or open **Ingredients**. Hover over the five sheets to see what each one teaches. You can hand them to Survival players.

Operators can also give a sheet directly. Replace `@s` with a player name or use `@a` for everyone online.

```mcfunction
/loot give @s loot temperandtang:blueprints/advanced_tempering
/loot give @s loot temperandtang:blueprints/precision_cutting
/loot give @s loot temperandtang:blueprints/delicate_extraction
/loot give @s loot temperandtang:blueprints/reinforced_plate
/loot give @s loot temperandtang:blueprints/nether_forging
```

## Add a technique with a datapack

Copy the [swordsmith example](examples/swordsmith) to the world's `datapacks` folder, then run `/reload`. The example changes early progression, so try it in a test world first.

The file `data/example/smithing_blueprint/swordsmith.json` defines `example:swordsmith`. It locks the iron sword shaping recipe and Keen III through V on all eligible weapons.

```json
{
  "patterns": ["minecraft:iron_sword"],
  "finishes": { "keen": 3 }
}
```

Distribute the sheet with a quest, a loot table or this command.

```mcfunction
/give @s temperandtang:smithing_blueprint[minecraft:custom_data={temperandtang_study:"example:swordsmith"}]
```

The five built-ins appear in Creative. Server-only additions use the same item and artwork. Supply a unique ID for each study. Reusing an ID preserves knowledge across reloads and updates, even if a pack is temporarily removed.

| Field | Meaning |
| --- | --- |
| `patterns` | Exact shaping recipe IDs, including their namespace. Use the recipe ID even if the output has another name. |
| `finishes` | Map a finish to its first locked rank. Valid maxima are `tempered` 3, `keen` 5, `weighted` 2, `lightened` 1, `optimized` 5, `plated` 4 and `cushioned` 4. |
| `edges` | Exact steps among `precision_1`, `precision_2`, `precision_3` and `delicate`. |
| `netherite_only` | Set to true for a finishes-only study that applies to netherite. |
| `enabled` | Override a study with `{"enabled":false}` to remove its requirements. |

A study needs at least one target unless disabled. If several studies cover a step, learn all of them. Invalid definitions are logged and skipped. To suppress structure drops as well, override the matching `data/temperandtang/loot_table/blueprints/<name>.json` with `{"pools":[]}`.

For translated text in a resource pack, use `blueprint.example.swordsmith` for the name and append `.tip` and `.source` for its description and location. Replace slashes in nested IDs with dots.

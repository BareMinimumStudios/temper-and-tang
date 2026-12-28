# Smithing blueprints

Hold a technique blueprint and use it while looking away from a block. You learn it permanently for that world. Survival consumes one copy the first time. Keep extras for another smith. Creative keeps the sheet. A duplicate or a sheet from an unavailable pack costs nothing.

Press **G** at the anvil to see the next step. Finding the recipe in the book or pinning it does not teach it. A pattern you scribed with **B** is still a reusable copy of a layout. You can't scribe a discovery.

## Finding each technique

| Blueprint | What it teaches | Look in |
| --- | --- | --- |
| Advanced Tempering | Reinforced Temper I–III with tempering compound | Village smithies |
| Precision Cutting | Extra drops with cut quartz I–III | Mineshafts |
| Delicate Extraction | Intact blocks with cut amethyst | Ancient cities |
| Reinforced Plate | Reinforced Plating I–IV with steel nuggets | Strongholds |
| Nether Forging | Final ranks on netherite | Bastions |
| Honing | Honed Edge I–V with honing compound | Village weaponsmiths |
| Balancing | Weighted Head I–II with balance weights | Pillager outposts |
| Optimization | Optimized Geometry I–V with cut lapis | Abandoned mineshafts |
| Cushioning | Cushioned Soles I–IV with leather | Village tanneries |

| Technique | Gear | Bring each time | What changes | Look in |
| --- | --- | --- | --- | --- |
| Precision Dressing I–III | Melee weapon | Cut emerald | More drops from slain mobs | Woodland mansions |
| Beveled Edge I–III | Sword | Prismarine shard | Stronger sweeping attacks | Village weaponsmiths |
| Hardened Point I–IV | Melee weapon | Netherite scrap | Bypass part of enemy armor | Trial chamber vaults |
| Refractory Lining I–IV | Armor | Magma cream | Reduces fire damage | Nether fortresses |
| Shock Padding I–IV | Armor | White wool | Reduces explosion damage | Desert pyramids |
| Angled Plating I–IV | Armor | Iron bars | Reduces projectile damage | Pillager outposts |
| Spiked Plating I–III | Armor | Iron nugget | Can injure attackers at a cost to armor | Woodland mansions |
| Diving Apparatus I–III | Helmet | Cut nacre | Holds air longer underwater | Shipwreck supply chests |
| Diver's Visor | Helmet | Cut coral | Faster underwater mining | Ocean ruins |
| Hydrodynamic Fins I–III | Boots | Cut prismarine | Faster movement in water | Buried treasure |
| Silent Stitching I–III | Leggings | Rabbit hide | Faster movement while sneaking | Ancient cities |
| Insulated Soles I–II | Boots | Packed ice | Freeze water underfoot and walk on magma | Snowy village houses |
| Reinforced Treads I–III | Boots | Soul soil | Run faster on soul sand and soul soil | Bastion bridges |
| Rebound Head I–III | Mace | Wind charge | Launch upward after a successful smash | Ominous trial vaults |
| Ratchet Lock I–III | Crossbow | Tripwire hook | Shorten reload time by 12% per rank | Pillager outposts |

All four of these upgrades use the fitting slot. On boots, pick one of Insulated Soles, Reinforced Treads, Hydrodynamic Fins or Cushioned Soles. Insulated Soles also conflict with an existing Depth Strider enchantment. Reinforced Treads wear out gradually on soul blocks.

Craft a mace with a Heavy Core above a Breeze Rod. Reheat it, reforge it with smithing flux and quench it before fitting a Rebound Head. Land a falling smash to bounce back up. Ordinary hits do not launch you.

Unload your crossbow first. Build or refit it at the Bowyer's Bench, then take it to the Finishing Anvil. Each Ratchet Lock rank cuts another 12% from the original loading time, up to 36%. A metal crossbow that only has a smithing grade uses the usual three-rank grade requirements.

## Planning each pass

The matching sheet covers every rank. Start with rank I and spend one material per successful pass. Each number below follows rank order. An asterisk means the item can be ungraded. Open the book with **G** and check your trade with `/temperandtang mastery`.

| Technique | Trade level | Accuracy | Minimum gear grade |
| --- | --- | --- | --- |
| Precision Cutting | 2 / 5 / 10 | 65 / 80 / 95% | Any forged mining tool |
| Delicate Extraction | 5 | 80% | Any forged mining tool |
| Reinforced Temper | 0 / 5 / 10 | 0 / 75 / 95% | * / Fine / Superior |
| Honed Edge | 0 / 2 / 5 / 8 / 10 | 0 / 65 / 75 / 85 / 95% | * / Serviceable / Fine / Superior / Superior |
| Weighted Head | 0 / 8 | 0 / 85% | * / Superior |
| Optimized Geometry | 1 / 2 / 5 / 8 / 10 | 55 / 65 / 75 / 85 / 95% | Rough / Serviceable / Fine / Superior / Superior |
| Reinforced Plating and Cushioned Soles | 1 / 2 / 5 / 10 | 55 / 65 / 75 / 95% | Rough / Serviceable / Fine / Superior |
| Diver's Visor | 5 | 80% | Fine |
| Insulated Soles | 5 / 10 | 80 / 95% | Fine / Superior |
| Ratchet Lock on a Bowyer crossbow | 2 / 5 / 10 | 65 / 80 / 95% | 60 / 75 / 90% Bowyer quality |
| Other three-rank specializations | 2 / 5 / 10 | 65 / 80 / 95% | Serviceable / Fine / Superior |
| Four-rank specializations | 2 / 5 / 8 / 10 | 65 / 80 / 85 / 95% | Serviceable / Fine / Superior / Superior |

For Precision Cutting, Precision Dressing, Diving Apparatus and Hydrodynamic Fins, the cuts need at least 3/5, 4/5 and 5/5 respectively as you advance. Bring 4/5 or better for Delicate Extraction or Diver's Visor. For Optimized Geometry, match the lapis grade to the rank. A miss keeps your material.

A tool has room for just one of quartz, amethyst and lapis. Mix clay and coal or charcoal for tempering compound. Honing compound takes flint and sand. Two iron nuggets make a balance weight. Lightweight grips take leather and string. Repairs and grips are free of study requirements.

On netherite, the final rank of Reinforced Temper, Reinforced Plating, Honed Edge or Optimized Geometry also needs **Nether Forging**. Study it before upgrading diamond gear that already holds one of those ranks. Ordinary upgrades still work without a study.

## Optional crafting and loot chances

Structure loot is the default. See [source settings](CONFIGURATION.md#blueprint-sources) to enable crafting for every technique or just a few. Three paper and black dye make two blank blueprints. When crafting is enabled, put **one blank blueprint, one ink sac and both ingredients below** in any order. These ingredients make the sheet. The Finishing Anvil uses the supplies listed above.

| Sheet ID | Structure loot table and chance | Two extra ingredients |
| --- | --- | --- |
| `advanced_tempering` | `village/village_weaponsmith` 35%, `village/village_toolsmith` 35% | clay ball + charcoal |
| `precision_cutting` | `abandoned_mineshaft` 18% | quartz + iron pickaxe |
| `delicate_extraction` | `ancient_city` 22% | amethyst shard + echo shard |
| `reinforced_plate` | `stronghold_corridor` 35%, `stronghold_crossing` 35%, `stronghold_library` 65% | steel ingot + iron nugget |
| `nether_forging` | `bastion_treasure` 80%, `bastion_other` 25% | blackstone + netherite scrap |
| `honing` | `village/village_weaponsmith` 40% | flint + sand |
| `balancing` | `pillager_outpost` 35% | iron nugget + iron nugget |
| `optimization` | `abandoned_mineshaft` 22% | lapis lazuli + redstone |
| `cushioning` | `village/village_tannery` 45% | leather + feather |
| `precision_dressing` | `woodland_mansion` 40% | emerald + rabbit hide |
| `beveled_edge` | `village/village_weaponsmith` 32% | honing compound + steel nugget |
| `hardened_point` | `trial_chambers/reward` 20%, `trial_chambers/reward_ominous` 45% | obsidian + netherite scrap |
| `refractory_lining` | `nether_bridge` 32% | magma cream + bricks |
| `shock_padding` | `desert_pyramid` 26% | white wool + steel nugget |
| `angled_plating` | `pillager_outpost` 42% | iron bars + steel nugget |
| `spiked_plating` | `woodland_mansion` 35% | iron nugget + cactus |
| `diving_apparatus` | `shipwreck_supply` 35% | nautilus shell + glass |
| `divers_visor` | `underwater_ruin_big` 40%, `underwater_ruin_small` 20% | dead fire coral + glass |
| `hydrodynamic_fins` | `buried_treasure` 40% | prismarine shard + kelp |
| `silent_stitching` | `ancient_city` 24% | rabbit hide + sculk |
| `insulated_soles` | `village/village_snowy_house` 22% | packed ice + leather |
| `reinforced_treads` | `bastion_bridge` 35% | soul soil + iron bars |
| `rebound_head` | `trial_chambers/reward_ominous` 35% | wind charge + breeze rod |
| `ratchet_lock` | `pillager_outpost` 35% | tripwire hook + iron ingot |

## Worlds without structures

Open the **Temper & Tang** Creative tab to give out any of the 24 sheets. Operators can substitute any ID above in this command.

```mcfunction
/loot give @s loot temperandtang:blueprints/hydrodynamic_fins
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

All 24 built-ins appear in Creative. Server-only additions use the same item and artwork. Supply a unique ID for each study. Reusing an ID preserves knowledge across reloads and updates, even if a pack is temporarily removed.

| Field | Meaning |
| --- | --- |
| `patterns` | Exact shaping recipe IDs, including their namespace. Use the recipe ID even if the output has another name. |
| `finishes` | Map a finish to its first locked rank. Valid maxima are `tempered` 3, `keen` 5, `weighted` 2, `lightened` 1, `optimized` 5, `plated` 4 and `cushioned` 4. Specialized finishes use the sheet IDs in the table above and the maximum rank shown next to each name. Diver’s Visor has one rank. |
| `edges` | Exact steps among `precision_1`, `precision_2`, `precision_3` and `delicate`. |
| `netherite_only` | Set to true for a finishes-only study that applies to netherite. |
| `enabled` | Override a study with `{"enabled":false}` to remove its requirements. |

A study needs at least one target unless disabled. If several studies cover a step, learn all of them. Invalid definitions are logged and skipped. To suppress structure drops as well, override the matching `data/temperandtang/loot_table/blueprints/<name>.json` with `{"pools":[]}`.

For translated text in a resource pack, use `blueprint.example.swordsmith` for the name and append `.tip` and `.source` for its description and location. Replace slashes in nested IDs with dots.

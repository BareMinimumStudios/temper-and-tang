# Compatibility

Temper & Tang requires Diegesis, Fzzy Config, Ranged Weapon API and the Kotlin runtime for your loader. Fabric needs Fabric API and either Trinkets (1.20.1 and 1.21.1) or Trinkets Updated (26.3). Forge (1.20.1) and NeoForge (1.21.1 and 26.3) use Curios API. Install the matching dependencies on both client and server. See [Installation](INSTALLATION.md) for tested versions.

The [1.20.1 tests](BACKPORT-1.20.1.md#verification) used the required dependencies. Optional mod combinations below still need separate checks on that version.

Supported damageable, non-stackable metal equipment includes weapons, tools, shields and armor. Simply Swords, Simply More and Epic Knights are detected by registry namespace without linking their classes. Each integration has a server configuration switch. Wooden/stone gear, leather and animal armor are excluded by default. Datapack inclusion and exclusion tags and deterministic predicates allow other authors to extend support.

Shaped and shapeless equipment recipes with metal, diamond or supported gear inputs are routed to the standalone shaping type at reload. Original item IDs, authored patterns, ingredients, result components and load conditions remain authoritative. Epic Knights equipment requires a reusable matching blueprint. A modpack that removes a recipe must explicitly restore it if it wants that pattern available; Temper & Tang does not undo recipe blacklists.

Results preserve names, enchantments, damage, repair costs and foreign custom data. Temper & Tang rebuilds only its own attribute modifiers from the original durability baseline. Repeated processing replaces earlier bonuses rather than stacking them. Netherite upgrades rebase onto the upgraded item's original stats while retaining workmanship and finishing. Excessively worn gear is refused instead of silently repaired.

Third-party code that calculates damage outside the normal item attributes may need a separate integration. The native Epic Knights heavy crossbow uses steel forging and craftsmanship: arrow power and loading speed reflect quality, material, trait and finish, while Quick Charge and ammunition effects remain native. Wooden bows stay on their original crafting route. Other projectile systems are unchanged unless they opt in a `CrossbowItem` through `forgeable_equipment`; custom projectiles that are not vanilla arrows require their own integration. Shared ingredient tags permit compatible inputs; they do not merge existing stacks or enforce a pack's canonical output. Almost Unified remains responsible for that policy.

Owned tongs use additive `c:tools/tongs` and `temperandtang:tongs` tags. Compatible hammer tools use the common hammer tag and `smithing_hammers`. Existing optional tag entries do not create a runtime dependency on their owner.

See [the workshop guide](THERMAL_WORKSHOP.md), [API](API.md) and [verification record](VERIFICATION.md).


Material/trait strengths are saved with forged items. Finishing and ordinary netherite upgrades preserve those records; the latter refreshes the material and the raw stat baseline. Default guidance is short, H shows station help and Shift reveals equipment details. No compatibility path enables another mod's loot or implicit abilities, or restores a recipe removed by the pack.

## Workshop integrations

- **Epic Knights** keeps the crafting table for all-wood weapons and cloth or leather pieces. Shields with steel rims and polearms with metal heads keep their Shaping Anvil recipes. Write a [reusable blueprint](BLUEPRINTS.md#epic-knights-weapon-patterns) for each metal pattern or borrow one from another smith. Temper a steel buckler for longer wear. On a steel pike, a balance weight trades attack speed for damage, while a lightweight grip trades durability for speed. Gilding a forged armet preserves its craftsmanship and finish. See the [Shaping Anvil guide](STATION_GUIDE.md#shaping-anvil).
- **Farmer’s Delight** keeps the flint knife at the crafting table. For the iron knife, put one hot iron ingot directly above a stick and confirm the pattern before striking. Shape and quench iron and gold knives, then sharpen with flint for light wear or apply a Keen finish. The knife keeps its original item ID for cutting-board recipes.
- **Root & Remedy** adds two optional maintenance supplies. Put one Pressed Oil in the Finishing Anvil material slot with equipment missing at most one sixth of its durability. Successful strikes restore 5–15% of maximum durability, capped at full. Deep wear still needs matching material. Weapon Oil remains a separate combat treatment.
- At the **Bowyer’s Bench**, put a damaged bench bow or crossbow on the shaft pad, string on the binding pad and optional Beeswax on the point pad. Reach 60% quality to restring. Wax raises the maximum repair from 35% to 45%. Quality and tension still matter.
- **Jade** on all six builds shows heating progress, fuel in reserve, ready batches, trough water and interrupted hammer or bow work. Install Jade on both sides to see when another player is using the anvil. Only the smith who started the job sees the prompt to resume it.
- **EMI** on 1.20.1 and 1.21.1 shows gem cutting, setting, archery and quenching alongside smithing. Examples illustrate the steps. The grade and results depend on your work.

## Catalog and metallurgy

With Simply Swords installed, search the Shaping Anvil book for a weapon such as **Bronze Longsword**. For a missing tin, bronze, silver or steel tier, the anvil uses the installed iron pattern with that metal’s ingots. The weapon keeps its original item ID and attacks. Its name, material stats and 1.21.1 model tint distinguish the forged variant. Only steel qualifies for the cut diamond upgrade. Runic and unique weapons keep their own acquisition rules.

The standalone catalog supplies tin, bronze, silver and steel tools, swords and armor. Extra weapon forms are supplied by optional equipment mods. It uses native tool/armor behavior, repair tags, vanilla trim/enchantment tags and optional Better Combat profiles. Another smithing or weapon mod is not needed.

Epic Knights common steel and nugget tags accept workshop materials. Both loader fixtures matched and assembled 77 native component recipes using those inputs. Its default fast iron-to-steel blast recipe is narrowly bridged into a carbon alloy; pack-authored alternatives and deleted recipes remain untouched. See the API for the explicit opt-out. Native steel armet gilding retains material, trait, workmanship, finish and wear even when the decorated output name does not identify steel.

Forging an upgrade keeps foreign component patches, portable vanilla metadata and foreign attribute additions unless the result explicitly authors that component. The new item's native base stats remain authoritative. Only the external raw durability difference carries forward; previous craftsmanship multipliers are not baked into the next baseline. Recipe-authored custom data wins on conflicts. Finishing and native smithing upgrades retain the original workmanship as before.

Silver resources are supplied directly and tagged under `c:ores/silver`, `c:raw_materials/silver`, `c:ingots/silver`, `c:nuggets/silver` and refined/raw storage categories, with parent item/block tags. Tin and silver categories are deliberately disjoint. Epic Knights silver recipes keep their original IDs/results and resolve the common silver inputs; they require their matching blueprint.

## [Let's Do] Meadow on Minecraft 1.21.1

Meadow is optional. You can use the Temper & Tang **Wooden Pail** for dairy work alongside Meadow's wooden buckets.

- Milk an adult cow, goat, sheep, water buffalo or wooly cow. Warped cows give warped milk. The liquid color and pail name identify the milk. With Meadow installed, you can also find the six specialty milks beside plain milk in the Temper & Tang Creative tab.
- Pour plain milk into a Milk Can or use an empty pail to draw it back out. A can only stores plain milk, so take specialty milk straight to the press.
- Fill a heated Meadow cooking pot with water. For grain milk, add three wheat. For amethyst milk, add plain milk, alpine salt and an amethyst cluster. When the milk is ready, use an empty pail to collect it.
- Pour up to four portions of the same milk into a Cheese Press, add rennet and turn the crank. Meadow handles pressing time and the cheese you get. Breaking a press loses milk already poured from a pail.

Filling a pail is free. Pouring or drinking spends one of its five uses. A full container or mismatched milk costs nothing. When a cooking recipe uses milk as an ingredient, the pot returns the worn pail when cooking finishes. Pull the milk out before it cooks to keep the filled pail. The pail breaks on its fifth use.

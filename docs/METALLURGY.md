# Metals and equipment

The default survival order is **copper + tin → bronze → iron → steel → diamond → netherite**. Tin also supplies a soft equipment alternative below bronze. An iron pickaxe opens an optional silver branch. Silver tools mine quickly and the armor is light, but steel lasts longer and protects better. See [the workshop guide](THERMAL_WORKSHOP.md) for controls, heating, timing, quenching and finishing.

## Getting started

Use a stone pickaxe to mine copper and naturally generated tin in new Overworld chunks. Smelt their raw forms in a normal furnace. Surround coal or charcoal with eight clay balls to craft an Alloy Forge. Make Wooden Tongs from three sticks and equip them in your offhand.

Put three copper ingots in the forge's stock slot and one tin ingot in its additive slot. Add fuel separately to cast four bronze ingots. If you have Bronze Blend from an older world, you can still smelt it.

The Charcoal Hearth needs seven cobblestone and one charcoal; it refines smeltable ore and raw metal, and reheats ingots and equipment. Alloys belong in the alloy forges. Start with Wooden Tongs or craft Metal Tongs with bronze. Prepare the hammer, shaping anvil and pattern before heating your stock.

A bronze pickaxe can mine iron. Stone cannot mine iron under the default progression; bronze cannot mine diamond. Shape ordinary iron equipment from heated iron. To produce steel, alloy iron with coal or charcoal; the additive and the fuel are separate costs.

## Alloys

| Process | Stock | Additive | Output | Default processing time |
| --- | --- | --- | --- | --- |
| Bronze | 3 copper ingots | 1 tin ingot | 4 bronze ingots | 10 seconds |
| Steel | 1 iron ingot | 1 coal or charcoal | 1 steel ingot | 12 seconds |
| Netherite (Nether Alloy Forge only) | 4 netherite scraps | 4 gold ingots | 1 netherite ingot | 60 seconds |

The hearth and forges consume fuel as they run. If the fire dies, add more fuel to resume the batch. Common ingredient tags accept compatible materials without merging existing stacks or changing another mod's canonical output. Small batches still spend whole fuel items. An Alloy Forge costs eight clay balls and one coal or charcoal. A Nether Alloy Forge costs seven clay balls, one coal or charcoal and one netherite scrap. Both accept ordinary furnace fuels at their normal burn durations; fuel and the carbon ingredient for steel are separate. The Nether Alloy Forge also runs every ordinary alloy recipe. Allow two blocks side by side for the hearth. Each forge is one block wide, two blocks deep and two blocks tall.

## Equipment and blueprints

The standalone catalog includes tin, bronze and steel swords, tools and armor. Extra weapon types come only from installed optional equipment mods. Installed normal Simply Swords, Simply More and Epic Knights equipment keeps its original identity and authored ingredient pattern. Patterns removed by a modpack stay removed.

Epic Knights metal gear needs a matching reusable sheet. Open the Shaping Anvil book with **G** or search with **F**. Click an item to preview it and choose **Select**. At Smithing level 1 by default, insert a Blank Blueprint and press **B**. Three paper and black dye make two blanks. Insert a written sheet to recall its pattern. You still need the ingredients.

The steel heavy crossbow uses its original blueprint and recipe. Shaping works its metal prod; the finished item remains the native crossbow. Craftsmanship affects its durability, arrow power and loading speed, preserving Quick Charge and ammunition effects. Wooden longbows retain native crafting.

## Diamond and netherite

Find a **Diamond Upgrade Smithing Template** in structure chests, including desert pyramids and ancient cities. It has no crafting or duplication recipe. At a smithing table, combine the template, matching steel equipment and a finished **Cut Diamond** from the Jeweler's Bench. A 3/5 cut is neutral. Each grade above or below it changes durability by 5% and damage, armor or mining speed by 2.5%. Normal mod-added iron-family gear can retain its native item name when forged with steel; its material tooltip identifies the steel core needed for the diamond upgrade. Existing workmanship, finish, name, enchantments and wear carry over.

For netherite, alloy four scraps and four gold ingots in the **Nether Alloy Forge**, with separate fuel. It directly produces one netherite ingot; there is no billet-refining minigame in this route. Existing legacy billets can be smelted into their paid-for ingot.

Upgrade matching diamond equipment at a smithing table with the normal **Netherite Upgrade Smithing Template** and the refined ingot. The diamond cut carries over and applies once to the netherite stats. EMI and JEI show the alloys, steel-core and blueprint routes.

## Quality and finishing

Craftsmanship has five grades: **Rough, Serviceable, Fine, Superior and Masterwork**. Accuracy has the largest influence, with smaller random and mastery contributions. Poor equipment stays usable; masterwork is not guaranteed by perfect timing. Applicable bonuses affect durability, damage or protection, handling and mining speed. Material and trait trade-offs are described in [materials and traits](MATERIALS_AND_TRAITS.md).

Finishing preserves craftsmanship. Combine one geometry, one treatment and one fitting. Improve each independently as you gain mastery. Repair wear with matching stock or touch up a lightly worn edge with flint. Reforging spends flux and hammer wear to reroll quality. See [finishing techniques](THERMAL_WORKSHOP.md#choose-a-finish).


## Tin and silver

Tin supplies a sword, pickaxe, axe, shovel, hoe and four armor pieces. The original owner-supplied silver-white equipment textures are used without recoloring. Tin tools have 96 base uses and 3.5 mining speed; the pickaxe cannot harvest the iron-stage ores that require bronze or better. Tin gear follows the same heating, shaping, quenching and finishing system.

Silver supplies normal/deepslate ore, raw silver, ingots, nuggets and raw/refined storage blocks. Its cool blue-silver palette differs from original tin and the darker steel ramp. Silver ore generates in new Overworld chunks from Y −16 through 30, with its highest concentration around Y −1 to 15. It has four attempts per chunk and a configured vein size of five. Tin generates from Y 20 through 80, peaking at Y 50, with eight attempts per chunk and a configured vein size of six. Disable either ore in the World Generation section of the config. It requires an iron-tier pickaxe. Existing chunks are not retroactively filled. Datapacks can override the configured and placed features; loader biome integration uses the same placed-feature ID.

Silver ore or raw silver can use an ordinary furnace/blast furnace. The charcoal hearth also refines them from their smelting recipes and returns hot ingots. Existing silver ingots can be reheated. Common `c:ingots/silver` inputs make Epic Knights' normal silver equipment recipes available at the shaping anvil. Its matching reusable blueprint is required, followed by shaping, quenching and optional finishing. The native equipment item and special behavior remain owned by Epic Knights. Silver's material record has no additional base-stat multiplier; craftsmanship and finishing still apply.

For [Epic Knights patterns](BLUEPRINTS.md#epic-knights-weapon-patterns), craft **3 paper + 1 black dye** for two blanks. At **Smithing 1** by default, choose the weapon in the Shaping Anvil book, click **Select**, insert a blank and press **B**. Leave the written sheet in place. Anyone can reuse it. You only need hot metal when you start forging.

The legacy unrefined netherite alloy item remains only for older saves and its one-ingot recovery recipe. It is not part of the current netherite route or creative catalog. An unquenched workpiece is different: it is the actual intermediate returned by shaping and carries the intended equipment, heat and craftsmanship until quenching.

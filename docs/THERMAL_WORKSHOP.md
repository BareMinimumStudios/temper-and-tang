# Your first day at the forge

## The Smith's Handbook

<p align="center">
<img src="images/smiths-handbook.webp" alt="Finding a steel axe, checking the ingots and pinning its pattern" width="864">
</p>

Press **G** at any station to see what you can make there. Hover over an ingredient to check how many you have. **Pin** saves a page for your next visit. Drag the spine to move the book.

At the shaping anvil, **F** goes straight to search. Choose a pattern to lay it out on the board. Recipes that need a blueprint still require the matching one.

## Set up the workshop

Start with copper, tin, cobblestone, wood, clay and charcoal. Smelt copper and tin in an ordinary furnace. Three copper ingots and one tin ingot make four bronze blend; smelt the blend for bronze. Make Wooden Tongs from three sticks so you can handle your first hot batch. Use the bronze for the hammer and shaping anvil.

Use your recipe viewer for the station and material recipes. Faded icons mark empty hammer and fuel slots. Leave room around the blocks: the hearth uses a 2x2 footprint, and the alloy forges also need the space above them. Both alloy forges have the same shape, with darker colors on the Nether version.

| Key | What it does |
| --- | --- |
| G | Open the handbook for this station. Pin one page per station or drag the spine to move the book. |
| F | Find a shaping pattern |
| Space | Work the open station |
| B | Scribe the selected pattern onto a blank blueprint |
| H | Show or hide station help |
| Shift | Expand an equipment tooltip |

## Heat and refine

<p align="center">
<img src="images/charcoal-hearth.webp" alt="Two bronze ingots heat up as the bellows blow across the coals" width="864">
</p>

Put refined ingots or supported raw metal in the charcoal hearth, add furnace fuel and work the bellows with Space. Raw metal uses its smelting recipe and comes out as hot ingots. The hearth accepts raw iron, copper, gold, tin and silver when a matching recipe is available.

Hold tongs in either hand when moving hot metal. Working heat fades with time, and cooled metal can stack with matching furnace output. Choose the shaping pattern before moving your stock if you want more time at the anvil.

## Make an alloy

<p align="center">
<img src="images/alloy-forge.webp" alt="Iron and coal melt in the crucible and pour into a mold for two steel ingots" width="864">
</p>

The regular alloy forge makes bronze and steel. It takes the main metal, a second ingredient and fuel in separate slots. Three copper plus one tin make four bronze; iron plus coal or charcoal makes steel. Carbon is a steel ingredient, separate from the fuel used to run the batch.

The hearth and both forges keep working with the GUI closed while their chunk is ticking. If fuel runs out, the batch pauses and resumes when you add more. Finished work stays in the station for pickup.

<p align="center">
<img src="images/nether-alloy-forge.webp" alt="Gold and netherite scraps melt and the crucible tips to cast a netherite ingot" width="864">
</p>

The Nether alloy forge runs the same ordinary alloys and also combines four scrap with four gold into one netherite ingot. It needs a scrap in its own crafting recipe, so plan for that extra piece. A lava bucket works as fuel and leaves an empty bucket behind.

## Choose the pattern

At the shaping anvil, press F to search by name, ingredient or recipe ID. Use the arrow keys to move the gold marker and Enter to choose a pattern, or click a result. The list shows the required ingredients. Place them as the pattern shows, then add your hammer. Extra equipment patterns may also need a matching blueprint.

To scribe a blueprint, select the pattern, place a blank blueprint in its slot and press B. The default requirement is mastery level 1. The scribed blueprint can select its pattern and remains reusable after forging. Copies of the same pattern stack in your inventory. Ordinary standalone tin, bronze and steel patterns do not require it.

## Shape the metal

<p align="center">
<img src="images/shaping-anvil.webp" alt="Finding the steel sword pattern, laying out the hot ingots and hammering the blade into shape" width="864">
</p>

Keep the cursor empty. Press Space when the moving marker meets the green band. Several strikes can arrive in one phrase; strike once for each marker and keep their spacing. Harder metals have tighter timing.

The metal changes shape as you work. Accuracy, mastery and luck determine its craftsmanship. The final shaping result is an **Unquenched Workpiece**. It already carries the equipment, quality and trait, but cannot be used yet.

The anvil calls out the last blow next to your overall accuracy. The first beat can pass while you get ready. After the first hit, missed beats count against the average. A perfect hit scores 100%, a good one 75%, a glancing one 40% and an off-beat swing 10%.

At 80% accuracy you get at least Fine. At 95% you get at least Superior. Masterwork requires at least 92% and a favorable roll. With the default settings, a perfect run has a 10% chance of Masterwork for a new smith and a 60% chance at full mastery. A miss on a six-blow pattern leaves you at most 6/7, about 86%.

## Quench the workpiece

<p align="center">
<img src="images/quenching-trough.webp" alt="A wooden pail fills the trough halfway, a bucket fills it completely and tongs lower the blade into the water" width="864">
</p>

Take the actual workpiece from the anvil and carry it with tongs. Right-click the Quenching Trough in the world with a filled container, then open it to add the workpiece and press Space. A filled Wooden Pail adds one quench and wears out after five uses. Empty pails with matching wear stack to 16. Before iron, craft it from two wooden slabs and one plank, then right-click a water source. A Water Bucket needs room for two charges and returns an empty bucket immediately. The trough holds up to two charges and spends one each time you quench. Empty pails can also collect milk from adult cows or goats and liquids from compatible bucketable source blocks. Pails can also pick up and place powder snow. Drinking the milk, pouring the contents, or filling the trough spends one use. Lava and animal capture require another container.

If the workpiece has cooled, reheat it at the hearth first. Reheating and quenching do not reroll the quality.

## Choose a finish

<p align="center">
<img src="images/finishing-anvil.webp" alt="A whetstone passes over the steel sword and the tooltip reveals its Keen finish" width="864">
</p>

Use cooled equipment, a hammer and one finishing material at the finishing anvil. Keep the cursor empty and time your strikes. The default cost is two experience levels, paid when the finish completes.

| Material | Finish | Main trade-off at full precision |
| --- | --- | --- |
| Tempering compound | Tempered | +15% durability |
| Honing compound | Keen | +5% damage, -10% durability |
| Balance weight | Weighted | +10% damage, -5% attack speed |
| Lightweight grip | Lightened | +5% weapon attack speed or +1% armor movement per piece, -10% durability |

Lower precision reduces the treatment's strength. If refinishing is enabled, a new finish replaces the previous one. Craftsmanship is separate and has the larger effect on equipment quality.

## Mining edges

Shape and quench a mining tool, then take it to the finishing anvil with a hammer. Put a finished cut stone in the material slot. Rough stones and raw quartz or amethyst will not work. Earn Tools levels by shaping tools. Check your level with `/temperandtang mastery`.

| Edge | Tools level | Minimum cut | Strike accuracy |
| --- | --- | --- | --- |
| Precision Cutting I | 2 | Quartz 3/5 | 65% |
| Precision Cutting II | 5 | Quartz 4/5 | 80% |
| Precision Cutting III | 10 | Quartz 5/5 | 95% |
| Delicate Extraction | 5 | Amethyst 4/5 | 80% |

Work through Precision Cutting in order. Each step improves the chance of extra drops on blocks that support Fortune. Delicate Extraction instead lets you collect blocks that support Silk Touch, without mining XP. You still need the right tool and material tier to harvest a block.

A successful pass costs one cut stone, the usual hammer wear and the configured finishing cost. Miss the target and you can try again with the same materials. The tool keeps its craftsmanship and any existing finish. You can temper it afterward too.

Choose one path per tool. Tools with Fortune or Silk Touch cannot take either edge. If another system adds either enchantment later, the edge becomes inactive until the conflict is gone.

## Make armor

Search for the helmet, chestplate, leggings or boots you want at the shaping anvil. Check the ingredients before heating the metal. Armor takes extra shaping strikes, then returns an unquenched workpiece just like a weapon. Quench it before wearing or finishing it.

Craftsmanship affects durability, armor protection and existing toughness. Armor traits can favor durability, protection or movement, with a trade-off. Hold Shift over the finished piece to read its effects.

Use Tempering Compound for a **Tempered** durability finish, or a Lightweight Grip for **Lightened** movement at a durability cost. Honing Compound and Balance Weight are for weapons. Finishing does not reroll craftsmanship.

Epic Knights armor needs its matching reusable blueprint. Ordinary standalone tin, bronze and steel armor does not. Your existing unprocessed armor is not automatically given a new quality grade when you install the mod.

## Maker’s marks and mastery

Hold Shift over a finished piece to see the original smith and the last person to reforge it. Reforging updates the quality without erasing the original signature.

Use `/temperandtang mastery` to check your general level and specialties. Every five levels in weapons, armor or tools add one effective smithing level on matching work, up to level 20. Shields count toward armor. Precision refining earns metallurgy experience. Older saves retain their general experience and start the new specialties at zero.

## Improve the equipment

<p align="center">
<img src="images/smithing-upgrades.webp" alt="A steel sword becomes diamond, then netherite, with two smithing templates" width="864">
</p>

Mine a diamond and finish all four passes at the Jeweler's Bench. Check the grade before spending your template. At the smithing table, put a Diamond Upgrade Smithing Template from a structure chest on the left, steel gear in the middle and the finished Cut Diamond on the right. Ordinary diamonds and partly cut stones cannot be used.

| Diamond cut | Durability | Damage, armor or mining speed |
| --- | ---: | ---: |
| 1/5 | -10% | -5% |
| 2/5 | -5% | -2.5% |
| 3/5 | Standard | Standard |
| 4/5 | +5% | +2.5% |
| 5/5 | +10% | +5% |

Weapons gain damage, armor gains protection and mining tools gain mining speed. Hold Shift over an upgraded piece to see the exact effect. Each armor piece affects only its own protection.

For netherite, use a Netherite Upgrade Smithing Template, the upgraded diamond gear and a netherite ingot. The same cut applies once to the new material. It stays separate from the smith's craftsmanship. The maker, trait, finish, mining edge, name, wear and enchantments also carry over. Older equipment without a recorded cut keeps its usual stats.

Tin offers a softer, pale equipment set once the workshop is built. Silver is an optional side material mined with an iron-tier pickaxe. Common silver tags make its ingots usable by compatible silver equipment patterns.

Names, enchantments, wear, craftsmanship and finishes follow supported upgrades. An unquenched workpiece and a legacy alloy billet are different items: only the workpiece belongs to the current shaping-to-quenching loop. The old alloy billet remains solely for old-save recovery.

## Jeweler’s Bench

<p align="center">
<img src="images/diamond-loupe.webp" alt="Turn the diamond under the lens to read its grain before the first pass" width="864">
</p>

Place three smooth stone slabs across the top of the crafting grid. Put a crafting table between two planks in the middle row and a plank beneath each leg.

<p align="center">
<img src="images/diamond-cutting.webp" alt="The dop stick tracks four passes on the spinning wheel before the finished 5/5 diamond turns under the lens" width="864">
</p>

Place an amethyst shard, emerald, lapis, quartz, diamond, ender pearl or prismarine shard on the wheel. A nautilus shell yields nacre. Let fire coral dry out first, then cut the dead fire coral. A resin clump yields amber on 26.3 and on 1.21.1 with a backport that registers `minecraft:resin_clump`. No new ore generation is needed. Use **Space** to start a stone, then steer with the mouse while holding the left button. A pass counts when you stay on angle for at least 75% of contact and lift inside the cyan band. Precision takes 95%. You get one corrective polish for a cloudy facet. It takes the same 95% and accurate release. Early and late lifts cannot be repaired.

Press **I** between passes or before setting to slide it under the magnifying glass. Use **A** and **D** to turn it in 45° steps, then **I** to return. You can inspect the finished cut and its grade before setting it. Turn to the indicated facet to see the starting angle and the end of the sweep. Match the starting angle on the wheel before holding the mouse button. A cloudy facet gets one corrective pass on that face. Inspection never counts as a pass.

<p align="center">
<img src="images/diamond-ring.webp" alt="The gold band takes shape, the diamond settles into its prongs and a cloth polishes the Masterwork ring" width="864">
</p>

After cutting, put a bronze, gold, silver, iron or netherite ingot in the tray. Choose a ring with **R** or a necklace with **N**. Use **T** to cycle unlocked settings and **Space** to set the stone. Collect the piece from the leather pad.

<p align="center">
<img src="images/diamond-necklace.webp" alt="A gold chain forms on the pad and four presses secure a diamond in an Inlaid bezel" width="864">
</p>

Wear a ring in the ring slot and a necklace in the necklace slot. Both bonuses work together and your offhand stays free.

| Gem | Bonus per grade |
| --- | --- |
| Diamond | 0.2 armor |
| Emerald | 0.2 luck |
| Lapis | 2% mining speed |
| Quartz | 1% attack speed |
| Amethyst | 1% knockback resistance |
| Ender pearl | 0.2 blocks of safe fall distance |
| Prismarine | 0.05 water movement efficiency |
| Nacre | 0.1 oxygen bonus |
| Coral | 0.2 health |
| Amber | 0.5% movement speed |

Bronze adds 2% mining speed, iron adds 2% knockback resistance, silver adds 0.5 armor, gold adds 0.5 luck and netherite adds 0.5 toughness. At level 10, Gem Cutting increases the gem contribution by 5% and Jewelry increases the metal contribution by 5%. A level 10 cutter leaves that bonus on the stone when the final pass is complete. Solitaire favors the gem (+4%), Inlaid favors the metal (+4%, Jewelry 5) and Masterwork improves both (+2.5% each, Jewelry 10). These percentages multiply the contribution from that part of the piece. A Masterwork setting can hold a stone of any quality.

### Pressed oil

With Root & Remedy installed, you can mix pressed oil with coal or charcoal to make tempering compound. Clay works in the same recipe in every pack.

# Your first day at the forge

[Station guide](STATION_GUIDE.md) · Learn what to watch for, when to act and how to recover from a missed cue.

## The Smith's Handbook

<p align="center">
<img src="images/smiths-handbook.webp" alt="Searching for a steel sword in the floating handbook and selecting its pattern" width="736" loading="lazy" decoding="async">
</p>

At any station, click the **book icon** in the lower left or press **G** to open the Smith's Handbook. To change the shortcut, search for **Smith's Handbook** in **Controls → Key Binds**.

You can browse with an item on your cursor. To select a shaping pattern, put the item down first and reopen the book. If you’re mid-action, the book button tells you what to finish before you can read. Hover over an ingredient to check how many you have. **Pin** saves a page for your next visit. Drag the spine to move the book.

At the shaping anvil, press **F** to search and select a pattern. If a recipe is locked, the book shows which blueprint you need and where to look for it.

## Heating times

A furnace or blast furnace produces cold ingots. The Charcoal Hearth can heat those ingots for shaping or smelt raw metal and give you the ingot hot. Bring a cooled, unquenched piece back to the hearth before dipping it in the trough.

| Material | Time per item without bellows |
| --- | ---: |
| Tin | 2.5 seconds |
| Gold | 3 seconds |
| Silver | 3.5 seconds |
| Copper | 4 seconds |
| Bronze | 4.5 seconds |
| Iron | 5 seconds |
| Steel | 7.5 seconds |
| Diamond | 10 seconds |
| Netherite | 12.5 seconds |

These are the default times. A stack of two steel ingots takes 15 seconds. Reheating a workpiece uses its metal's time. Each squeeze of the bellows can save up to 0.6 seconds without changing how much fuel the job needs.

Pack makers can adjust the iron baseline with `heatingTicks`. The other times scale with it. Stock and gear with no recognized material use the iron time.

Raw materials follow their furnace recipes. The alloy forges have separate timers. A batch of bronze takes 10 seconds, steel takes 12 and netherite takes 60.

## Set up the workshop

Start with copper, tin, cobblestone, wood, clay and charcoal. Smelt copper and tin in an ordinary furnace. Make Wooden Tongs from three sticks. Surround coal or charcoal with eight clay balls to craft the Alloy Forge. Load three copper ingots, one tin ingot and separate fuel to cast four bronze ingots. Use the bronze for the hammer and shaping anvil.

Open the crafting table’s recipe book and turn off **Show Craftable** to see recipes you know but can’t make yet. Each row below runs left to right. A dash means an empty slot.

| Recipe | Pick up | Top | Middle | Bottom |
| --- | --- | --- | --- | --- |
| Wooden Tongs | Stick | Stick / – / Stick | – / Stick / – | – / – / – |
| Wooden Pail | Planks | Slab / – / Slab | – / Planks / – | – / – / – |
| Charcoal Hearth | Charcoal | Cobblestone / – / Cobblestone | Cobblestone / Charcoal / Cobblestone | 3 Cobblestone |
| Alloy Forge | Clay ball | 3 Clay balls | Clay ball / Fuel / Clay ball | 3 Clay balls |
| Shaping Anvil | Bronze ingot | 3 Bronze ingots | – / Smooth stone / – | 3 Planks |
| Smithing Hammer | Bronze ingot | – / Bronze / Bronze | – / Stick / Bronze | Stick / – / – |
| Quenching Trough | Planks | Planks / – / Planks | 3 Planks | Stick / – / Stick |
| Finishing Anvil | Copper ingot | Copper / – / Copper | – / Anvil / – | 3 Planks |
| Bowyer’s Bench | Crafting table | Flint / String / Flint | 3 Planks | Stick / – / Stick |
| Jeweler’s Bench | Crafting table | 3 Smooth stone slabs | Planks / Crafting table / Planks | Planks / – / Planks |
| Nether Alloy Forge | Netherite scrap | Clay ball / Netherite scrap / Clay ball | Clay ball / Fuel / Clay ball | 3 Clay balls |

At either forge, pull the hatch open to change the contents. You can check the slots through the bars with the hatch closed. The solid ingredients disappear when the pour begins.

Both forges accept coal or charcoal in the center. The hearth needs charcoal. Use wooden slabs for the pail and ingots for the metal slots.

Open **Advancements** and choose the hammer tab to track your work. To earn **Flawless!**, land four precise passes on one gem. For **Crown Jewels!**, reach Jewelry level 10 and set a grade 4 or 5 gem in a Masterwork ring or necklace.

Faded icons mark empty hammer and fuel slots. Allow two blocks side by side for the hearth, bowyer’s bench or jeweler’s bench. Each alloy forge is one block wide, two deep and two high. Both alloy forges have the same shape, with darker colors on the Nether version.

| Key | What it does |
| --- | --- |
| Book icon or G (default) | Open the handbook for this station. Pin one page per station or drag the spine to move the book. |
| F | Find a shaping pattern |
| Enter | Load the recipe in the book or confirm a suggested layout on the anvil |
| X | Cancel the pattern and return loose inputs |
| Space | Work the open station |
| B | Scribe the selected pattern onto a blank blueprint |
| H | Show or hide station help |
| Shift | Expand an equipment tooltip |

## Heat and refine

<p align="center">
<img src="images/charcoal-hearth.webp" alt="The fuel hatch opens and the bellows fan the fire under a bronze ingot" width="736" loading="lazy" decoding="async">
</p>

Put ingots or raw metal on the grate. Drag fuel into the hatch to start heating. You can leave items on a workstation and come back for them later. Raw metal uses its smelting recipe and comes out as hot ingots. The hearth accepts raw iron, copper, gold, tin and silver when a matching recipe is available.

Hold tongs in your offhand when moving hot metal. Working heat fades with time, and cooled metal can stack with matching furnace output. Choose the shaping pattern before moving your stock if you want more time at the anvil.

## Make an alloy

<p align="center">
<img src="images/alloy-forge.webp" alt="A batch of steel pours into the mold and solidifies" width="736" loading="lazy" decoding="async">
</p>

The regular alloy forge makes bronze and steel. It takes the main metal, a second ingredient and fuel in separate slots. Three copper plus one tin make four bronze; iron plus coal or charcoal makes steel. Carbon is a steel ingredient, separate from the fuel used to run the batch.

The hearth and both forges keep working with the GUI closed while their chunk is ticking. If fuel runs out, the batch pauses and resumes when you add more. Finished work stays in the station for pickup.

<p align="center">
<img src="images/nether-alloy-forge.webp" alt="A stream of molten netherite fills the mold and cools into an ingot" width="736" loading="lazy" decoding="async">
</p>

The Nether alloy forge runs the same ordinary alloys and also combines four scrap with four gold into one netherite ingot. It needs a scrap in its own crafting recipe, so plan for that extra piece. A lava bucket works as fuel and leaves an empty bucket behind.

## Choose the pattern

At the shaping anvil, press F to search by name, ingredient or recipe ID. Click a result or use the arrow keys to preview it. Press Enter or click Select to load it on the anvil. Browsing leaves the current pattern alone. The list shows the required ingredients. Place them as the pattern shows, then add your hammer. Extra equipment patterns may also need a matching blueprint.

<p align="center">
<img src="images/anvil-patterns.webp" loading="lazy" decoding="async" alt="Adding a third ingot changes the suggested hoe into a pickaxe. Cancel returns the iron and sticks." width="736">
</p>

**Preview only** means you can keep placing items. If two ingots and two sticks suggest a hoe, add the third ingot across the top. Once you see **Iron Pickaxe**, click **Confirm** or press **Enter**. Choosing **Select** in the book or inserting a written pattern already confirms it.

**Wrong pattern?** Click **Cancel** or press **X** to get your loose materials back. Keep tongs in your offhand for hot metal and leave room in your inventory. Cancelling clears your strikes. Once you strike during precision refining, cancelling costs the same materials as a failed attempt.

For [Epic Knights patterns](BLUEPRINTS.md#epic-knights-weapon-patterns), craft **3 paper + 1 black dye** for two blanks. At **Smithing 1** by default, choose the weapon in the Shaping Anvil book, click **Select**, insert a blank and press **B**. Leave the written sheet in place. Anyone can reuse it. You only need hot metal when you start forging.

## Shape the metal

<p align="center">
<img src="images/shaping-anvil.webp" alt="Confirming the steel sword pattern and hammering the hot metal into shape" width="736" loading="lazy" decoding="async">
</p>

**Can’t strike?** Check the card beside the anvil. Blue **Cold metal** tells you which piece to reheat at the Charcoal Hearth. If you need more practice, the card shows the required level in gold and your current level below it. Fit a usable Smithing Hammer on the right and clear your cursor. Look for **Ready to strike!** before swinging.

For keyboard strikes, tap the indicated side first (**A** for left or **D** for right). Release the key, then tap **Space** when the marks meet in green. With the mouse, hold the hammer and swing down on green. Lift between blows without letting go. Harder metals have tighter timing.

For a **Farmer’s Delight iron knife**, place one hot iron ingot directly above a stick. Confirm the knife, fit the hammer on the right, then strike and quench. You can still use the sharpened knife on a cutting board.

The metal changes shape as you work. Accuracy, mastery and luck determine its craftsmanship. The final shaping result is an **Unquenched Workpiece**. It already carries the equipment, quality and trait, but cannot be used yet.

**Getting better at the anvil.** Your strikes train Smithing and the relevant trade together. From trade level 5 you need 50% accuracy for XP. At trade level 10 you need 70%. From level 5 onward, qualifying work below 90% earns three quarters of its usual XP, rounded down. Aim for 90% for full credit. Reforging stops giving XP at trade level 5. Repairs and swapping the same fittings back and forth give none.

**Watch for a colored trait.** A new roll can be **Uncommon** at 75% accuracy (8%), **Rare** at 90% (2%) or **Exceptional** at 95% (1 in 400). Bows use build quality. Each qualifying piece gets one roll. A Peerless sword hits harder and faster, an Earthshaper pick mines faster and an Adamant chestplate adds protection. A paid anvil reforge can replace your trait, so check what you have first.

The anvil calls out the last blow next to your overall accuracy. The first beat can pass while you get ready. After the first hit, missed beats count against the average. A perfect hit scores 100%, a good one 75%, a glancing one 40% and an off-beat swing 10%.

At 80% accuracy you get at least Fine. At 95% you get at least Superior. Masterwork requires at least 92% and a favorable roll. With the default settings, a perfect run has a 10% chance of Masterwork for a new smith and a 60% chance at full mastery. A miss on a six-blow pattern leaves you at most 6/7, about 86%.

## Quench the workpiece

<p align="center">
<img src="images/quenching-trough.webp" alt="Pouring water from a bucket and lowering the hot blade into the trough with wooden tongs" width="736" loading="lazy" decoding="async">
</p>

Equip tongs in your offhand before lifting the hot workpiece. Open the trough and drag a filled container over the center. Set the workpiece on the left rim, then drag it into the water to start the dip. Let go outside the water to cancel. You can also press **Space** with the workpiece on the rim. Hold through **Soak** and release or tap **Space** on **Lift!** for a quicker finish. Missing the cue lets the dip finish automatically at the same grade.

A filled Wooden Pail adds one quench and wears out after five uses. Empty pails with matching wear stack to 16. Before iron, craft it from two wooden slabs and one plank, then right-click a water source. A Water Bucket fills an empty or half-full trough to two charges. You get the empty bucket back and any excess water spills out. A full trough leaves your bucket or pail untouched. The trough holds up to two charges and spends one each time you quench. Empty pails can also collect milk from adult cows or goats and liquids from compatible bucketable source blocks. Pails can also pick up and place powder snow. Drinking the milk, pouring the contents, or filling the trough spends one use. Lava and animal capture require another container.

With [Let's Do Meadow on 1.21.1](COMPATIBILITY.md#lets-do-meadow-on-minecraft-1211), the same pail works for cheese making. Milk Cans hold plain milk. Take goat, sheep, buffalo, warped, grain and amethyst milk to the Cheese Press.

If the workpiece has cooled, reheat it at the hearth first. Reheating and quenching do not reroll the quality.

## Choose a finish

<p align="center">
<img src="images/finishing-anvil.webp" alt="A smith hones a steel sword on the finishing anvil" width="736" loading="lazy" decoding="async">
</p>

Place your cooled gear on the finishing anvil. Add a hammer and one material. Press **G** to check the next rank. Higher ranks require practice in the matching trade, good craftsmanship and accurate strikes. When a side appears, aim with **A** or **D** and strike on green. The wrong side earns at most 25% for that blow.

**First finishes.** Honing, tempering, weighting, fitting a lightweight grip, plating and cushioning need 45% accuracy and no blueprint to start. Higher ranks use the same material and require study.

At perfect accuracy with default settings, honing adds **3% damage**, tempering adds **8% durability** and a balance weight adds **5% damage** at the cost of **3% attack speed**. A lightweight grip adds **4% attack speed** on a weapon or **1% movement speed** on armor. A steel nugget adds **0.25 armor**. Leather lets you fall **one block farther** in boots before taking damage.

**Want a cleaner finish?** Put the gear back with fresh material. If you see **R · Improve the current rank**, press **R** before striking. Beat your old score to improve the bonus. You keep your best work and earn no extra mastery for repeating a rank.

**Missed the target?** In Survival, you spend one material and one point of hammer durability. Your gear and its previous finish stay intact. Once the target is out of reach, **R** ends the attempt at the same cost. Leaving either anvil with the setup in place saves your strikes and misses. Hot metal still cools.

**Finding the rhythm.** Tap **A** for left or **D** for right and let go. Wait for the marker to reach the center, then tap **Space** on each beat. Keep the same side through a burst. Check the next cue before flipping. A side can repeat. Steel takes one more blow on standard jobs, diamond and netherite take two. If you see a side warning, flip before striking. Use the early or late time to adjust the next hit. Misses count after your first blow. For single strikes, turn off `rhythmPhrases` in the [workshop settings](CONFIGURATION.md).

**Which level counts?** Techniques share the trade of the piece you are working on. For example, fitting fins to boots and a diving apparatus to a helmet both use **Armor**. Your **Weapons** and **Tools** levels are separate. Check them with `/temperandtang mastery`. A blueprint teaches you the technique. The rank belongs to the item.

**Playing on 1.20.1?** Look for **Hardened Point** in stronghold libraries or bastion treasure chests. This version has 23 blueprints. The 24th, Rebound Head, requires a mace on 1.21.1 or 26.3.

Each item can hold one technique in each slot. For example, a sword can keep its honed edge when you temper it and fit a grip. Ranking up keeps the other two slots intact. You pay no experience levels by default.

| Slot | Supply | Technique | Effect |
| --- | --- | --- | --- |
| Geometry | Honing Compound | Honed Edge I–V | More damage. Durability cost starts at II. |
| Geometry | Cut lapis | Optimized Geometry I–V | Faster mining at a cost to durability. Cut grade must meet the rank. |
| Geometry | Cut quartz or amethyst | Mining edges | Quartz can increase drops. Amethyst lifts eligible blocks intact. |
| Treatment | Tempering Compound | Reinforced Temper I–III | More durability |
| Treatment | Steel nugget | Reinforced Plating I–IV | More protection on armor |
| Fittings | Balance Weight | Weighted Head I–II | Slower, harder blows and more melee knockback |
| Fittings | Lightweight Grip | Lightweight Grip | Faster attacks or movement with armor |
| Fittings | Leather | Cushioned Soles I–IV | Fall farther safely in boots |

| Technique | Gear | Bring each time | What changes | Look in |
| --- | --- | --- | --- | --- |
| Precision Dressing I–III | Melee weapon | Cut emerald | Melee kills can yield extra loot | Woodland mansions |
| Beveled Edge I–III | Sword | Prismarine shard | Sweeps deal more damage to nearby enemies | Village weaponsmiths |
| Hardened Point I–IV | Melee weapon | Netherite scrap | Hits ignore part of the target’s armor | Trial vaults (1.21.1 and 26.3) |
| Refractory Lining I–IV | Armor | Magma cream | Reduces fire damage | Nether fortresses |
| Shock Padding I–IV | Armor | White wool | Reduces explosion damage | Desert pyramids |
| Angled Plating I–IV | Armor | Iron bars | Reduces projectile damage | Pillager outposts |
| Spiked Plating I–III | Armor | Iron nugget | Can hurt attackers and wear down your armor | Woodland mansions |
| Diving Apparatus I–III | Helmet | Cut nacre | Use air more slowly underwater | Shipwreck supply chests |
| Diver's Visor | Helmet | Cut coral | Mine blocks faster while submerged | Ocean ruins |
| Hydrodynamic Fins I–III | Boots | Cut prismarine | Move faster through water | Buried treasure |
| Silent Stitching I–III | Leggings | Rabbit hide | Walk faster while sneaking | Ancient cities |
| Insulated Soles I–II | Boots | Packed ice | Make a temporary ice path and walk on magma blocks | Snowy village houses |
| Reinforced Treads I–III | Boots | Soul soil | Trade boot durability for speed on soul sand and soul soil | Bastion bridges |
| Rebound Head I–III | Mace | Wind charge | Bounce upward after a falling smash | Ominous vaults (1.21.1 and 26.3) |
| Ratchet Lock I–III | Crossbow | Tripwire hook | Cut charge time by 12%, 24% or 36% | Pillager outposts |

Precision Dressing, Beveled Edge and Hardened Point use geometry. Armor linings, padding and plating use treatment. Helmet, boot and leg upgrades, Rebound Head and Ratchet Lock use fittings. See [every blueprint and rank](BLUEPRINTS.md) before spending a rare material. Specialized techniques require study from rank I.

For repairs, use the matching material to recover 20–40% of maximum durability, depending on accuracy. Flint restores 5–12.5% on a melee weapon or mining tool that has lost at most one sixth of its durability. Repeat with fresh material until fully repaired. No blueprint or minimum score is required. Repairs preserve the smith’s signature, craftsmanship and finishes.

## Learning techniques

Use a [smithing blueprint](BLUEPRINTS.md) to learn a technique permanently in this world. Look in mineshafts for Precision Cutting and ancient cities for Delicate Extraction. Scribed layouts remain reusable. Studying a sheet unlocks the technique for the reader, and every new piece still requires the full sequence of passes.

Press **G** at the **Finishing Anvil** and search by gear, supply or effect. Click a recipe to keep it in focus as you move the pointer. Hover over a locked entry on the right to see which sheet you need and where to find it. Hover over the ingredient to check your stock.

Place your cooled gear, a **Smithing Hammer** and **one** of the listed materials on the anvil. Tap **A** for left or **D** for right when prompted, then **Space** on the beat. A successful upgrade adds one rank to that piece. You only study the sheet once.

### Fitting boots, a mace or a crossbow

Looking for **Frost Walker**, **Soul Speed**, **Wind Burst** or **Quick Charge**? These four fittings fill those roles. A matching enchantment on the item blocks the fitting.

**Insulated Soles** turn water into temporary ice as you walk. Rank II makes a wider path. You can stand on magma blocks, but lava still burns. Use **packed ice**. Rank I needs Fine or better boots, **Armor 5** and **80%** accuracy. Rank II needs Superior boots, **Armor 10** and **95%** accuracy.

**Reinforced Treads** take **soul soil**. You move faster on both soul sand and soul soil, with a chance to wear down your boots. Higher ranks give more speed. Choose one boot fitting per pair. Treads, Insulated Soles, Cushioned Soles and Hydrodynamic Fins share the slot.

**Rebound Head** (1.21.1 and 26.3) takes a **wind charge**. Craft a mace with a Heavy Core directly above a Breeze Rod. Heat it at the Charcoal Hearth, reforge it with smithing flux at the Shaping Anvil, then quench it. Once fitted, hit a target with a falling smash to bounce back up. Higher ranks launch you higher. Grounded hits give no lift.

**Ratchet Lock** takes a **tripwire hook**. Build or refit a crossbow at the Bowyer's Bench and unload it before finishing. Ranks I, II and III cut charge time by **12%, 24% and 36%**. Bowyer quality of **60%, 75% or 90%** replaces the usual gear grade at each rank.

Reinforced Treads use **Armor**. Rebound Head and Ratchet Lock use **Weapons**. Ranks I, II and III require levels **2, 5 and 10** with **65%, 80% and 95%** accuracy. Boots and maces must be at least **Serviceable, Fine and Superior** respectively.

## Mining edges

Shape and quench a mining tool, then take it to the finishing anvil with a hammer. Put a finished cut stone in the material slot. Rough stones and raw quartz or amethyst will not work. Earn Tools levels by shaping tools. Check your level with `/temperandtang mastery`.

| Edge | Tools level | Minimum cut | Strike accuracy |
| --- | --- | --- | --- |
| Precision Cutting I | 2 | Quartz 3/5 | 65% |
| Precision Cutting II | 5 | Quartz 4/5 | 80% |
| Precision Cutting III | 10 | Quartz 5/5 | 95% |
| Delicate Extraction | 5 | Amethyst 4/5 | 80% |

Work through Precision Cutting in order. Each step improves the chance of extra drops on blocks that support Fortune. Delicate Extraction instead lets you collect blocks that support Silk Touch, without mining XP. You still need the right tool and material tier to harvest a block.

A successful pass costs one cut stone, the usual hammer wear and the configured finishing cost. A failed pass also consumes the cut stone and wears the hammer by one point. The tool keeps its craftsmanship and any existing finish. You can temper it afterward too.

Choose one path per tool. Tools with Fortune or Silk Touch cannot take either edge. If another system adds either enchantment later, the edge becomes inactive until the conflict is gone.

## Make armor

Search for the helmet, chestplate, leggings or boots you want at the shaping anvil. Check the ingredients before heating the metal. Armor takes extra shaping strikes, then returns an unquenched workpiece just like a weapon. Quench it before wearing or finishing it.

Craftsmanship affects durability, armor protection and existing toughness. Armor traits can favor durability, protection or movement. [Compare the trait bonuses](MATERIALS_AND_TRAITS.md). Hold Shift over the finished piece to read its effects.

Choose between tempering for durability and plating for protection. On boots, choose between movement speed and safer falls. Finishing preserves the original craftsmanship.

Epic Knights armor needs its matching reusable blueprint. Ordinary standalone tin, bronze and steel armor does not. Your existing unprocessed armor is not automatically given a new quality grade when you install the mod.

## Reforge a piece

<p align="center">
<img src="images/reforging.webp" loading="lazy" decoding="async" alt="Switching to reforging, placing Smithing Flux on the left and changing sides between strikes" width="736">
</p>

Quench an unfinished workpiece first. Reheat the finished gear at a **Charcoal Hearth**. Press **X** to clear a mistaken pattern at the **Shaping Anvil**, then **R** to switch to reforging. Put **Smithing Flux** in the gold corners on the left, the hot gear in the middle and your hammer on the right. Strike on the beat, then quench the piece again. Each attempt costs flux and hammer durability. The grade can change, but the original maker's name stays.

## Maker’s marks and mastery

Hold Shift over a finished piece to see the original smith and the last person to reforge it. Reforging updates the quality without erasing the original signature.

Use `/temperandtang mastery` to check all eight skills or `/temperandtang mastery tools` for a single trade. See [Creative examples and commands](STATION_GUIDE.md#checking-progress-and-trying-gear) to try a technique before spending materials. Every five levels in weapons, armor or tools add one effective smithing level on matching work, up to level 20. Shields count toward armor. Precision refining earns metallurgy experience. Older saves retain their general experience and start the new specialties at zero.

## Improve the equipment

<p align="center">
<img src="images/smithing-upgrades.webp" alt="A steel sword becomes diamond, then netherite, with two smithing templates" width="736" loading="lazy" decoding="async">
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

Carrying a final rank of Tempered, Plated, Keen or Optimized into netherite? Study **Nether Forging** from a bastion first. Ordinary upgrades need no blueprint.

Tin is a soft, early alternative. Once you have an iron pickaxe, you can mine silver and shape it into tools, a sword or armor. Silver trades durability and protection for speed. Steel remains the route to diamond.

Names, enchantments, wear, craftsmanship and finishes follow supported upgrades. An unquenched workpiece and a legacy alloy billet are different items: only the workpiece belongs to the current shaping-to-quenching loop. The old alloy billet remains solely for old-save recovery.

## Reading the workshop

![The hearth, alloy mold, water trough and diamond cutting wheel in use](images/workshop-feedback.webp)

Wait for the bellows to rise before the next pump. At the forge, wait for the bar to set. At the trough, lift in the marked band. At the wheel, keep the angle in the upper band and release when the lower pointer reaches cyan. A pass and a whole job have separate indicators.

## Bowyer’s Bench

Face the green cloth. Pin a recipe with **G** and cycle the outlines with **H**. Put sticks at the back left and string at the front left. The two pads on the right take the materials shown below.

| Frame | Bowyer level | Sticks | String | Back right | Front right | Draw or load |
| --- | --- | --- | --- | --- | --- | --- |
| Bow | 1 | 3 | 3 | — | — | 20 ticks |
| Crossbow | 1 | 3 | 2 | Iron ingot | Tripwire hook | 25 ticks |
| Shortbow | 3 | 3 | 3 | Leather | — | 16 ticks |
| Longbow | 5 | 4 | 3 | Bronze ingot | — | 22 ticks |
| Arbalest | 7 | 4 | 2 | 2 steel ingots | Tripwire hook | 28 ticks |
| Recurve | 8 | 3 | 3 | 2 steel ingots | — | 16 ticks |

Press **Space**, shape the limbs, balance the tips, then pull and release in the marked band. For a crossbow, shape the stock and seat the lock and trigger too.

Each stave bends a little differently. Read the stop on this draw and wait for any hold marks to fill before releasing.

Leaving mid-job keeps the materials and the last completed step. Return to the same bench with the same supplies and press **Space** to resume. Repeat the unfinished stroke. Pressing **Space** during a run cancels it. Changing the supplies clears the saved work.

Watch the gold counter at the bench. Every **10 XP** earns a level, up to level 10. Your level when you craft a weapon determines how much of its potential you can bring out. Balance tightens the spread, string tension adds velocity, and overall quality improves draw speed and durability.

In Survival, aim for **85% quality**. Fletching at least 16 arrows in one batch earns 1 XP until level 3. A refit earns 1 XP until level 5. Both require 85% or better.

- **Bowyer 1–4** · New bows and crossbows earn 1 XP at 60% quality or 2 at 85%. A crossbow at 95% earns 3.
- **Bowyer 5–6** · Aim for 85%. A basic frame earns 1 XP. A shortbow or another named frame earns 2.
- **Bowyer 7–9** · Build a longbow, arbalest or recurve. Earn 1 XP at 85% or 2 at 95%. Basic bows, crossbows and shortbows stop giving build XP.

**Check your new weapon’s tooltip.** A fresh bow or crossbow can roll Trueflight, Quickdraw or Windstring. Hold **Shift** to read its bonuses. Refits, fittings and repairs never roll another trait.

[See fittings, refits, repairs, fletching and target practice](ARCHERY.md).

## Jeweler’s Bench

Place three smooth stone slabs across the top of the crafting grid. Put a crafting table between two planks in the middle row and a plank beneath each leg.

<p align="center">
<img src="images/diamond-cutting.webp" alt="Cutting a diamond through four passes with a separate progress marker for each pass" width="736" loading="lazy" decoding="async">
</p>

Place an amethyst shard, emerald, lapis lazuli, quartz, diamond, ender pearl or prismarine shard on the wheel. A nautilus shell yields nacre. Let fire coral dry out first, then cut the dead fire coral. A resin clump yields amber on 26.3. On 1.20.1 and 1.21.1, cutting amber needs a mod that provides `minecraft:resin_clump`. No new ore generation is needed. Use **Space** to start a stone, then steer with the mouse while holding the left button. Harder gems change pace more sharply. Follow the moving guide and release in the cyan band as the target settles. Aim for the middle of cyan. Lapis gives you the most room. The band narrows on the last two passes unless it’s already at its smallest. The four diamonds on the wheel start empty. Each completed pass fills one, even if you miss. Your grade appears separately after the first pass. Once grinding starts, closing the bench counts as lifting the stone. An early or late release cannot be repaired. For a 5/5 cut, land four precise passes.

**Building your Cutting skill.** Start with a 2/5 or better stone. At Cutting 5, move on from lapis and amber and aim for 3/5 or better. At Cutting 8, use amethyst, coral, prismarine, emerald, ender pearl or diamond and finish at 4/5 or better. A qualifying cut earns 1 XP, a 5/5 earns 2, and a 5/5 on prismarine, emerald, ender pearl or diamond earns 3. Check your next goal with `/temperandtang mastery cutting`.

Press **I** between passes or before setting to slide it under the magnifying glass. Use **A** and **D** to turn it in 45° steps, then **I** to return. You can inspect the finished cut and its grade before setting it. Turn to the indicated facet to see the starting angle and the end of the sweep. Match the starting angle on the wheel before holding the mouse button. Inspection never counts as a pass.

<p align="center">
<img src="images/diamond-loupe.webp" alt="Selecting cloudy facet 2, missing the Precise threshold and seeing Attempt used under the loupe" width="736" loading="lazy" decoding="async">
</p>

**Cloudy facets.** After the fourth pass, press **I** to inspect the stone. Turn one facet at a time with **A/D** until you see **Cloudy**, then press **Space** to select that face. Back at the wheel, follow the green mark and lift in the cyan band with **Precise** accuracy. You get **one attempt per cloudy face**. A Precise polish clears that face and can restore quality. A miss leaves it cloudy and costs one grade, down to **1/5**. You can finish without trying a repair and keep your current grade. In the diamond clip, the repair scored 48% against a 97% target. The grade fell from **2/5 to 1/5**. The loupe marks facet 2 as **Attempt used**. Facet 4 still has its own attempt.

If you see **Attempt used**, that face stays cloudy even if you reopen the bench. You can still try another cloudy face. At the review prompt, **Enter** finishes the stone as is and **R** saves it for later. A finished gem can’t be reopened for repairs. Only four original **Precise** passes earn **5/5**.

<p align="center">
<img src="images/diamond-ring.webp" alt="Tweezers carry a cut diamond to the pad before the jeweler closes the prongs on a Masterwork ring" width="736" loading="lazy" decoding="async">
</p>

After cutting, put a bronze, gold, silver, iron or netherite ingot in the tray. Choose a ring with **R** or a necklace with **N**. Use **T** to cycle unlocked settings and drag the cut stone into the setting or press **Space**. Collect the piece from the leather pad.

<p align="center">
<img src="images/diamond-necklace.webp" alt="The jeweler burnishes the bezel around a diamond and polishes the Inlaid necklace" width="736" loading="lazy" decoding="async">
</p>

Wear a ring and a necklace together in their accessory slots. Each new piece records its jeweler. Solitaire and Inlaid (Jewelry 5) are decorative. Masterwork (Jewelry 10) grants a small effect with a cut of at least 4/5. Metal changes the look. Older pieces keep their names, and the workshop leaves an unknown maker blank.

**How to reach Masterwork.** Cutting and Jewelry level separately. Setting a stone trains Jewelry. Every 10 XP earns a level.

- **Jewelry 1–4** · Set a 2/5 or better stone. Earn 1 XP, or 2 for a 5/5.
- **Jewelry 5–7** · Switch to **Inlaid** with **T**. Use a 3/5 or better stone for the same rewards. Solitaire stops giving XP.
- **Jewelry 8–9** · Set **ten Inlaid rings and ten Inlaid necklaces** with 4/5 or better stones. Each earns 1 XP toward its own ten. Check both counts with `/temperandtang mastery jewelry`. Completing both unlocks **Masterwork** at level 10. Existing levels carry over.

The percentages below measure time on angle. For the full effect, use a 5/5 stone finished by a level 10 cutter. A grade 4 stone gives 75% of the effect. Without the master cut, multiply by 0.95.

| Stone | Clean | Precise | Maximum per piece |
| --- | --- | --- | --- |
| Lapis | 76% | 94% | +0.5 mining efficiency |
| Amber | 78% | 95% | +1% movement speed |
| Quartz | 79% | 95% | +1.5% attack speed |
| Nacre | 81% | 96% | +0.25 oxygen bonus |
| Amethyst | 80% | 96% | +0.025 knockback resistance |
| Coral | 84% | 97% | +0.05 submerged mining speed |
| Prismarine | 82% | 96% | +0.05 water movement efficiency |
| Emerald | 85% | 97% | +0.5 luck |
| Ender pearl | 86% | 97% | +0.5 safe fall distance |
| Diamond | 88% | 97% | +0.5 armor |

### Pressed oil

With Root & Remedy installed, you can mix pressed oil with coal or charcoal to make tempering compound. Clay works in the same recipe in every pack.

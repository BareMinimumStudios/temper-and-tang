<div align="center">

<img src="docs/branding/banner.png" alt="Temper &amp; Tang" width="100%">

![Minecraft 1.21.1 and 26.3](https://img.shields.io/badge/MINECRAFT-1.21.1%20%7C%2026.3-D7B16A?style=for-the-badge&labelColor=252322)
![Fabric and NeoForge](https://img.shields.io/badge/LOADERS-Fabric_%2B_NeoForge-91B7BC?style=for-the-badge&labelColor=252322)
[![License: BML 1.1](https://img.shields.io/badge/LICENSE-BML_1.1-D7B16A?style=for-the-badge&labelColor=252322)](LICENSE)

Client & Server

[Getting started](docs/THERMAL_WORKSHOP.md) · [Metals and progression](docs/METALLURGY.md) · [Configuration](docs/CONFIGURATION.md) · [Report an issue](https://github.com/BareMinimumStudios/temper-and-tang/issues)

</div>

Temper & Tang turns smithing into a hands-on workshop. Heat metal, find a pattern, shape it with timed hammer blows, then quench and finish the workpiece. Accuracy, material and mastery influence the result, from **Rough** to **Masterwork**.

## Your first forge

1. **Craft Wooden Tongs** from three sticks. Hold them in either hand to carry hot metal. Metal Tongs last longer.
2. **Heat or refine** at the Charcoal Hearth. The hearth and both alloy forges keep working with the GUI closed while their chunk is ticking. If a batch runs out of fuel, add more to resume. Finished work stays in the station until you collect it.
3. **Shape a weapon, tool or piece of armor.** Press **F** to find a pattern and see its ingredients. Press **Space** as the marker crosses the green band. Advanced recipes can require a reusable blueprint, and copies of the same pattern stack together.
4. **Quench and finish.** Pour water straight into the Water Barrel with a filled pail or bucket. Open the barrel and use your tongs to quench the hot workpiece. Apply a finishing material at the finishing anvil. Choose a finish that suits the gear, from added durability to quicker handling.

**Heat and shape**

Heat a pair of bronze ingots at the hearth. For a steel sword, collect hot steel from the Alloy Forge, place two ingots above a stick in the middle column and add your hammer.

<p align="center">
<img src="docs/images/heat-and-shape.webp" alt="Heating bronze at the hearth and shaping a steel sword at the anvil" width="864">
</p>

**Quench and finish**

A Wooden Pail supplies one quench. A Water Bucket supplies two. Once the blade has cooled in the barrel, use Tempering Compound at the finishing anvil for extra durability.

<p align="center">
<img src="docs/images/quench-and-finish.webp" alt="Quenching a steel sword and honing the edge at the finishing anvil" width="864">
</p>

<p align="center">
<img src="docs/images/tongs-in-hand.png" alt="First-person comparison of Wooden Tongs and Metal Tongs" width="704">
</p>

## At the Jeweler’s Bench

Start with lapis while you learn the wheel. Diamonds leave less room for error. Place a gem on the wheel and press **Space** to start cutting. Before or between passes, press **I** to inspect it under the magnifying glass. Rotate with **A** or **D** and press **I** again to return.

1. Hold **left click** and move sideways to keep the top pointer in green.
2. Release when the lower pointer reaches cyan. The five diamonds show the stone’s quality. Four precise passes earn **5/5**.
3. Add a bronze, iron, silver, gold or netherite ingot to the tray. Choose **R** for a ring or **N** for a necklace, cycle settings with **T**, then press **Space**. Take the finished piece from the leather pad.

<p align="center">
<img src="docs/images/cut-and-set.webp" alt="Steering a diamond against the wheel and setting it in gold" width="864">
</p>

Wear a ring in the ring slot and a necklace in the necklace slot. Both bonuses work together and your offhand stays free. The gem gives a bonus to armor, luck, mining speed, attack speed or knockback resistance. The metal adds its own bonus. Gem Cutting and Jewelry improve separately. **Inlaid** unlocks at Jewelry level 5 and **Masterwork** at 10.

## Metals and equipment

Tin, bronze and steel each have a sword, four tools and a full armor set. Alloy copper and tin into bronze so you can mine iron. Use iron and coal or charcoal to make steel. Structure-found smithing templates unlock steel-to-diamond upgrades. Combine gold and scraps in the Nether Alloy Forge for the final netherite upgrade. Supported upgrades carry craftsmanship and finishing forward.

<p align="center">
<img src="docs/images/alloy-forges.webp" alt="Pouring steel and netherite in the two alloy forges" width="864">
</p>

Silver is available for compatible recipes. Tin and silver generate in new Overworld chunks and can be toggled independently. See the [metallurgy guide](docs/METALLURGY.md) for mining tiers and recipe details.

## Install and configure

Choose the Fabric or NeoForge build for your Minecraft version. Use **Java 21 with 1.21.1** or **Java 25 with 26.3**. Install Temper & Tang and its required libraries on each client and the server.

| Both loaders | Fabric also needs | NeoForge also needs |
| --- | --- | --- |
| Diegesis and Fzzy Config | Fabric API and Fabric Language Kotlin | Kotlin for Forge |

Fabric 1.21.1 requires [Trinkets](https://modrinth.com/mod/trinkets). Fabric 26.3 requires [Trinkets Updated](https://modrinth.com/mod/trinkets-updated). Both NeoForge builds require [Curios API](https://modrinth.com/mod/curios).

Use the [installation guide](docs/INSTALLATION.md) to find matching dependency versions. EMI and JEI show workshop recipes on 1.21.1. On 26.3, the custom JEI categories use the integrated server in singleplayer. Optional equipment support depends on your loader and Minecraft version. See the [compatibility guide](docs/COMPATIBILITY.md) for supported items and upgrade paths.

Pack makers can adjust timing, mastery and hot-metal handling in the [config](docs/CONFIGURATION.md), and change recipes and material tags through [datapacks](docs/WORKSHOP_COMPAT.md) or the [API](docs/API.md).

**Development version: 0.8.6.** See the [release notes](RELEASE_NOTES.md) and [changelog](CHANGELOG.md).

## Project

[Modrinth](https://modrinth.com/project/temper-and-tang) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/temper-tang) · [Discord community](https://discord.gg/pcRw79hwey) · [Ko-fi](https://ko-fi.com/pokesmells)

[Source](https://github.com/BareMinimumStudios/temper-and-tang) · [Issues](https://github.com/BareMinimumStudios/temper-and-tang/issues) · [Documentation](docs/README.md) · [Development](DEVELOPMENT.md) · [Changelog](CHANGELOG.md)

[Modrinth and CurseForge page copy](docs/MOD_PAGE.md)

The project uses the [Bare Minimum License v1.1](LICENSE). Supplied artwork is credited in [Third-party notices](THIRD_PARTY_NOTICES.txt).

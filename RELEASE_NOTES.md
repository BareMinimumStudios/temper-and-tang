# Temper & Tang 0.10.0

### Added

- Build a shortbow, longbow, recurve or arbalest at the Bowyer's Bench. Crossbows now have their own stock, limbs, lock and trigger sequence.
- Earn Bowyer XP through skilled work and first bullseyes at three distances. Fit weapons from copper through netherite, refit loot once, restring worn gear and improve weak fittings.
- See your maker's mark, score and next fitting on the weapon. Match material finishes across the draw, loaded arrow and firework poses. Vanilla crafting remains available.
- Follow the beat, strike count and accuracy at the anvils. Watch pass quality at the wheel and progress at the hearth, trough and forges.

### Changed

- Return to the Bowyer's Bench and press Space to continue from the last completed step with unchanged materials. Cancel during a run to start over.
- Bronze shortens the actual pull. Heavy frames trade speed for impact. A better cut diamond adds the difference in accuracy even after netherite.
- Workshop prompts account for server tick rate and measured network delay. Early, late and wrong-side feedback helps you adjust the next strike.
- Turn on Detailed workshop feedback to see timing offsets and accuracy. On the wheel, prepare to lift at Steady and lift as the pointer crosses cyan.
- Return to either anvil with the same materials to continue a paused job. Completed strikes and mistakes stay with the work.
- Fletching rewards a straight pass and a centered finish. Four sets still make 16 arrows. At 90% quality they make 17. Advanced bows and crossbows reward a steady draw inside the marked band.

### Fixed

- Refits preserve the weapon's name, enchantments and remaining durability percentage. Built-in fittings count once and a weaker rework cannot erase a stronger fitting.
- Hot iron requires offhand tongs. Interrupted work, duplicate collection attempts and spectator access have additional checks.
- The Bowyer’s Bench includes the current stroke in its quality estimate when you reach a valid release point. Waiting at the mark no longer improves a crooked pass.

### Installation

- Install Ranged Weapon API on the client and server. Use 3.0.0 for Minecraft 1.21.1 or 4.0.0 for 26.3, matching your loader.

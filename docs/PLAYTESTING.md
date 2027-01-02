# Workshop playtest

Use a backed-up test profile and world. Install the matching loader build and the libraries in [Installation](INSTALLATION.md). Keep your existing configuration; the numbers in the guides describe the defaults, which a pack may override.

## Try a complete piece

1. Make Wooden Tongs, then use your first bronze to make a hammer and shaping anvil. Confirm the recipes are visible in your recipe viewer.
2. Choose a sword pattern before heating its metal. Hold the hammer, lift between strikes and swing down on green. Carry the unquenched piece with tongs, pour water into the trough and drag the piece off the rim. Finish it on the second anvil.
3. Repeat with one armor piece. Check its ingredients, extra strikes, protection and durability. Try Tempered or Lightened and read the Shift tooltip.
4. If installed, forge a normal Simply Swords weapon and an Epic Knights armor piece. Scribe the required Epic Knights blueprint and confirm it remains after forging. Unique and legendary weapons are not part of the normal route.
5. Use a cut diamond and the matching template to upgrade steel, then use the netherite template and an ingot. Try a piece with a final finish before and after learning Nether Forging. Check its name, enchantments, wear, craftsmanship and finish afterward.

## Check the feel

Compare a rough piece with a better result from the same material. Poor work should still be usable; high quality should reward practice. Check whether the rhythm is readable, harder materials feel harder, the hammer meets the metal, and station slots are easy to reach. Mention the material and station if anything looks misplaced.

## Check Shaping Anvil patterns with two players

1. Start a shovel layout with a hammer in place. Leave it on **Suggested** for a few beats. No strike, miss or hammer wear should register. Complete an axe head, confirm with **Enter** and check the new target. A pattern selected in the book should stay on the axe throughout.
2. Press **X** with hot metal and no tongs. Check that the warning stays inside the station and the grid stays intact. Repeat with a full inventory. Equip tongs, free space and press **X** twice. Count the returned materials and confirm the hammer remains on the anvil.
3. Have a second player try to use the occupied anvil. Check that only the active smith can select, write, clear or strike. Close and swap roles. Check that both players can also work at separate anvils at the same time.
4. With Epic Knights, try **Steel Pike** with one blank below the required Smithing level. Check both levels in the message and recover the blank. Have a qualified player write the pattern, leave it in the slot, then let the first player reopen the anvil. The written pattern should load without a level check. One sheet should come back when they clear the pattern.

## Check the Finishing Anvil

1. On a fresh character, put a cooled sword, honing compound and a smithing hammer on the anvil. Check for a 45% target. Finish the run and check the accuracy in the expanded tooltip.
2. Click Honed Edge in the book, then move across other icons to the right page. The selection should stay put. Check that rank II calls for Honing, Weapons 2, Serviceable gear and 65% accuracy.
3. Before studying Honing, use fresh compound and press **R** before striking. Beat a nonperfect score. Check that the rank stays at I and mastery stays put. Leave partway through another pass and reopen it with the same setup.
4. In Survival, miss the target or press **R** when it becomes unreachable. Check that one supply and one hammer durability are spent and the earlier score stays on the sword. Check a routine repair separately.

## Check persistence and shared stations

Start heating or alloying, close the GUI and confirm the batch keeps working nearby. Try a small amount of fuel, let it run out, then refuel and confirm progress resumes. Save and reload with a finished item and an unfinished workpiece. Confirm their details remain. In a separate multiplayer test, try two people using the workshop, leaving a station mid-process and reconnecting. Check that inputs, outputs and ownership behave normally and that no item appears twice.

In a disposable world, put one ingot, one stick and a hammer on the Shaping Anvil. Keep it open and have a second player try to use it. Disconnect the first player and check that the second can take over. Break the anvil and replace it in the same tick while the second player is working. The old view should close, the replacement should open empty and each original item should drop once. Break the replacement and check the counts again.

Repeat the replacement check on the other stations. Break a side section of each bench and the hearth, then the upper rear section of both forges. Check that a nearby station of the same type stays usable.

For a bug report, include the loader, mod version, relevant config changes, exact item/pattern, station stage and steps to repeat it. Add the latest log or crash report if it failed to load. A screenshot helps with model or slot problems.

[Verification](VERIFICATION.md) lists the automated and recorded workshop checks.

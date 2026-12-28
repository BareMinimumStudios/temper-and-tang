# Temper & Tang 0.10.4

### Recipe compatibility

- Keep original recipes for specific items, item families or entire mods with **Integration → Smithing exemptions**. In the config file, use `smithingExemptions`. The list starts empty. For example, enter `minecraft:iron_pickaxe, examplemod:*` and restart the game or server.
- Exemptions match recipe outputs. Ingredients and unlisted equipment follow the usual smithing rules.

### Minecraft 1.20.1

- Fixed a shutdown hang on Fabric and Forge after Temper & Tang created or updated its config. Existing settings carry over automatically.
- Forge now recognizes metal recipes using Forge ingot, plate and nugget tags. Use the exemption list to keep particular tools at the crafting table.

### Installation

- Install Ranged Weapon API on the client and server. Use 2.3.4 for 1.20.1, 3.0.0 for 1.21.1 or 4.0.0 for 26.3. Match your loader.

"""Verify actual distributable metadata, API payload and license packaging."""
from pathlib import Path
import json, zipfile, tomllib, re, os
from release_targets import resolve

ROOT = Path(__file__).resolve().parents[1]
MINECRAFT_TARGET = os.environ.get("TEMPER_MINECRAFT_TARGET", "1.21.1")
TARGET_JAVA, LOADERS = resolve(MINECRAFT_TARGET)
LEGACY = MINECRAFT_TARGET == "1.20.1"
ADVANCEMENTS = "advancements" if LEGACY else "advancement"
RECIPES = "recipes" if LEGACY else "recipe"
LOOT = "loot_tables" if LEGACY else "loot_table"
ITEMS = "items" if LEGACY else "item"
MOD_TOML = "META-INF/mods.toml" if LEGACY else "META-INF/neoforge.mods.toml"
EXPECTED_VERSION = os.environ.get("TEMPER_BUILD_VERSION") or re.search(r"^mod_version=(.+)$", (ROOT / "gradle.properties").read_text(), re.M)[1].strip()

def verify_advancements(z, files):
    data = "data/temperandtang/"
    tree = "temperandtang:workshop/"
    language = json.loads(z.read("assets/temperandtang/lang/en_us.json"))
    milestones = {}
    rewards = []
    for path in files:
        if path.startswith(data + f"{ADVANCEMENTS}/workshop/") and path.endswith(".json"):
            entry = json.loads(z.read(path))
            milestones[tree + Path(path).stem] = entry
            for field in ("title", "description"):
                assert language[entry["display"][field]["translate"]].strip(), path
        if path.startswith(data + f"{ADVANCEMENTS}/recipes/") and path.endswith(".json"):
            rewards.extend(json.loads(z.read(path))["rewards"]["recipes"])
    assert len(milestones) == 15 and len(rewards) == len(set(rewards)) == 54
    assert "temperandtang:bowyers_bench" in rewards
    assert "assets/temperandtang/diegesis/scenes/bowyers_bench.json" in files
    for kind in ("bow", "crossbow"):
        for pose in ("", "_pulling_0", "_pulling_1", "_pulling_2"):
            assert f"assets/temperandtang/models/bowyer/{kind}{pose}.json" in files
        if MINECRAFT_TARGET == "26.3":
            assert f"assets/temperandtang/items/bowyer_{kind}.json" in files
    for payload in ("_arrow", "_firework"):
        assert f"assets/temperandtang/models/bowyer/crossbow{payload}.json" in files
    for key in milestones:
        seen = set()
        while key != tree + "root":
            assert key not in seen, key
            seen.add(key)
            key = milestones[key]["parent"]
    background = milestones[tree + "root"]["display"]["background"]
    assert background == ("minecraft:gui/advancements/backgrounds/stone" if MINECRAFT_TARGET == "26.3"
                          else "minecraft:textures/gui/advancements/backgrounds/stone.png")
    for recipe in rewards:
        path = data + f"{RECIPES}/" + recipe.removeprefix("temperandtang:") + ".json"
        assert path in files and json.loads(z.read(path))["type"].startswith("minecraft:"), recipe


def artifacts():
    found = {}
    for expected_loader in LOADERS:
        p = ROOT / "build/libs" / f"TemperAndTang-{EXPECTED_VERSION}-{expected_loader}-{MINECRAFT_TARGET}.jar"
        assert p.is_file(), f"Missing distribution: {p.name}"
        with zipfile.ZipFile(p) as z:
            files = set(z.namelist())
            loader = None
            if "fabric.mod.json" in files:
                m = json.loads(z.read("fabric.mod.json"))
                assert m["id"] == "temperandtang"
                assert m["version"] == EXPECTED_VERSION
                assert f">={MINECRAFT_TARGET} " in m["depends"]["minecraft"]
                assert m["depends"]["java"] == f">={TARGET_JAVA}"
                assert "diegesis" in m["depends"] and "fzzy_config" in m["depends"]
                assert m["icon"] == "assets/temperandtang/icon.png"
                assert m["icon"] in files
                assert m["entrypoints"]["main"] and m["entrypoints"]["client"]
                assert m["entrypoints"]["jei_mod_plugin"]
                assert bool(m["entrypoints"].get("emi")) == (MINECRAFT_TARGET != "26.3")
                assert ("trinkets" if MINECRAFT_TARGET != "26.3" else "trinkets_updated") in m["depends"]
                assert "data/trinkets/entities/temperandtang.json" in files
                assert f"data/trinkets/tags/{ITEMS}/hand/ring.json" in files
                assert f"data/trinkets/tags/{ITEMS}/chest/necklace.json" in files
                loader = "fabric"
            elif MOD_TOML in files:
                m = tomllib.loads(z.read(MOD_TOML).decode())
                assert m["mods"][0]["modId"] == "temperandtang"
                assert m["mods"][0]["version"] == EXPECTED_VERSION
                assert m["mods"][0]["logoFile"] == "assets/temperandtang/icon.png"
                assert m["mods"][0]["logoFile"] in files
                deps = {x["modId"]: x for x in m["dependencies"]["temperandtang"]}
                assert deps["minecraft"]["versionRange"].startswith(f"[{MINECRAFT_TARGET},")
                assert {"diegesis", "fzzy_config", "kotlinforforge"} <= deps.keys()
                if LEGACY:
                    for mod in ("forge", "curios", "kotlinforforge", "diegesis", "fzzy_config", "ranged_weapon_api"):
                        assert deps[mod]["mandatory"] is True, mod
                    assert b"MixinConfigs: temperandtang.mixins.json" in z.read("META-INF/MANIFEST.MF")
                else:
                    assert deps["curios"]["type"] == "required"
                assert "data/temperandtang/curios/entities/player.json" in files
                assert f"data/curios/tags/{ITEMS}/ring.json" in files
                assert f"data/curios/tags/{ITEMS}/necklace.json" in files
                loader = LOADERS[1]
            assert loader == expected_loader, f"Incorrect loader metadata: {p.name}"
            for kind in ("ring", "necklace"):
                ids = json.loads(z.read(f"data/temperandtang/tags/{ITEMS}/{kind}s.json"))["values"]
                assert len(ids) == len(set(ids)) == 150 and all(name.endswith("_" + kind) for name in ids)
            main_class = z.read("com/bareminimumstudios/temperandtang/TemperAndTang.class")
            assert int.from_bytes(main_class[6:8], "big") == TARGET_JAVA + 44, p.name
            assert loader not in found, f"Multiple {loader} distributions: clean the build directory"
            assert "META-INF/licenses/temperandtang-LICENSE" in files
            assert "META-INF/licenses/THIRD_PARTY_NOTICES.txt" in files
            assert "assets/temperandtang/diegesis/scenes/finishing_anvil.json" in files
            assert "com/bareminimumstudios/temperandtang/station/FinishingStation.class" in files
            for station in ("charcoal_hearth", "shaping_anvil", "quenching_trough"):
                assert f"assets/temperandtang/diegesis/scenes/{station}.json" in files
            assert "com/bareminimumstudios/temperandtang/station/ThermalStations.class" in files
            for name in ("AlloyRecipe", "AlloyRecipes", "HearthProcesses"):
                assert f"com/bareminimumstudios/temperandtang/smithing/{name}.class" in files
            assert "com/bareminimumstudios/temperandtang/content/WorkshopCatalog.class" in files
            assert f"data/temperandtang/{RECIPES}/bronze_ingot.json" not in files
            for name in ("bronze_alloy", "steel_alloy", "smithing_tongs_from_bronze", "wooden_tongs"):
                assert f"data/temperandtang/{RECIPES}/{name}.json" in files
            for metal in ("tin", "bronze", "steel"):
                for part in ("pickaxe", "helmet", "sword"):
                    assert f"assets/temperandtang/models/item/{metal}_{part}.json" in files
                    assert f"data/temperandtang/{RECIPES}/{metal}_{part}.json" in files
            assert f"data/minecraft/tags/{ITEMS}/trimmable_armor.json" in files
            assert not any(f"data/temperandtang/{RECIPES}/{m}_{w}.json" in files for m in ("bronze","iron","steel") for w in ("dagger","spear","warhammer"))

            assert "com/bareminimumstudios/temperandtang/smithing/HotMetalHandling.class" in files
            assert "assets/temperandtang/models/item/smithing_tongs.json" in files
            assert "com/bareminimumstudios/temperandtang/smithing/ShapingRecipe.class" in files
            assert "com/bareminimumstudios/temperandtang/client/ThermalClient.class" in files
            for name in ("Craftsmanship", "GearStats", "SmithingProgress", "Blueprints", "ForgeRandom"):
                assert f"com/bareminimumstudios/temperandtang/smithing/{name}.class" in files
            assert "com/bareminimumstudios/temperandtang/client/WorkpieceAppearance.class" in files
            assert "com/bareminimumstudios/temperandtang/mixin/WorkpieceRenderMixin.class" in files
            assert "com/bareminimumstudios/temperandtang/compat/NativeSmithing.class" not in files
            assert "temperandtang.mixins.json" in files
            mixins = json.loads(z.read("temperandtang.mixins.json"))
            for name in ("ArrowQualityMixin", "CrossbowQualityMixin", "PlayerListSaveAccess", "RecipeManagerMixin"):
                assert name in mixins["mixins"]
                assert f"com/bareminimumstudios/temperandtang/mixin/{name}.class" in files
            for name in ("PrecisionRefiningRecipe", "RangedCraftsmanship", "WorkshopRhythm"):
                assert f"com/bareminimumstudios/temperandtang/smithing/{name}.class" in files
            assert "com/bareminimumstudios/temperandtang/station/WorkshopRecovery.class" in files
            assert "assets/temperandtang/models/diegesis/crossbow_blank.json" in files
            assert "assets/temperandtang/models/block/alloy_forge.json" in files
            assert "assets/temperandtang/models/diegesis/alloy_forge_body.json" in files
            assert "assets/temperandtang/models/block/quenching_trough.json" in files
            for atlas in ("wrought1", "wrought2"):
                assert f"assets/temperandtang/textures/block/{atlas}.png" in files
            assert z.read("assets/temperandtang/icon.png") == (ROOT / "docs/branding/icon.png").read_bytes(), "Packaged icon differs from project icon"
            assert not any(n.startswith(("com/pockyl/", "net/minecraft/", "net/sweenus/")) and n.endswith(".class") for n in files)
            assert "com/bareminimumstudios/temperandtang/client/TemperClient.class" in files
            studies = {path.stem for path in (ROOT / "src/main/resources/data/temperandtang/smithing_blueprint").glob("*.json")}
            assert len(studies) == 24
            if LEGACY:
                studies.remove("rebound_head")
                for metal in ("bronze", "tin", "steel", "silver"):
                    stock = json.loads(z.read(f"data/c/tags/items/ingots/{metal}.json"))["values"]
                    for ns, tag in (("forge", f"ingots/{metal}"), ("c", f"{metal}_ingots")):
                        assert {"id": f"#{ns}:{tag}", "required": False} in stock
                        alias = json.loads(z.read(f"data/{ns}/tags/items/{tag}.json"))
                        assert alias["values"] == [f"temperandtang:{metal}_ingot"]
                assert "LegacyBlueprintMixin" in mixins["mixins"]
                assert "com/bareminimumstudios/temperandtang/mixin/LegacyBlueprintMixin.class" in files
            for folder in ("smithing_blueprint", f"{RECIPES}/blueprints", f"{LOOT}/blueprints"):
                shipped = {Path(n).stem for n in files if n.startswith(f"data/temperandtang/{folder}/") and n.endswith(".json")}
                assert shipped == studies, (p.name, folder, shipped ^ studies)
            for study in studies:
                recipe = json.loads(z.read(f"data/temperandtang/{RECIPES}/blueprints/{study}.json"))
                result = recipe["result"]
                assert result["item" if LEGACY else "id"] == "temperandtang:smithing_blueprint"
                assert result["components"]["minecraft:custom_data"]["temperandtang_study"] == f"temperandtang:{study}"
                assert f"data/temperandtang/smithing_blueprint/{study}.json" in files
                table = json.loads(z.read(f"data/temperandtang/{LOOT}/blueprints/{study}.json"))
                entry = table["pools"][0]["entries"][0]
                assert entry["name"] == "temperandtang:smithing_blueprint"
                modern = MINECRAFT_TARGET == "26.3"
                modifier = entry["modifier" if modern else "functions"][0]
                assert modifier["type" if modern else "function"] == ("minecraft:set_nbt" if LEGACY else "minecraft:set_custom_data")
                if LEGACY:
                    assert "'temperandtang:data'" in modifier["tag"]
                assert f'temperandtang_study:"temperandtang:{study}"' in modifier["tag"]
            for name in ("PatternPicker", "WorkshopSixBellows"):
                assert f"com/bareminimumstudios/temperandtang/client/{name}.class" in files
            assert "com/bareminimumstudios/temperandtang/mixin/PatternInputMixin.class" in files
            for name in ("blacksmith_anvil", "blacksmith_bellows", "blacksmith_hearth", "blacksmith_hearth_coals", "blacksmith_tool_board_long", "mine_pallet_stone", "mine_support"):
                assert f"assets/temperandtang/textures/block/workshop_six/{name}.png" in files
            for name in ("charcoal_hearth_body", "workshop_six_bellows_base", "workshop_six_bellows_top"):
                assert f"assets/temperandtang/models/diegesis/{name}.json" in files
            assert "assets/temperandtang/models/diegesis/impact_hammer.json" in files
            assert "assets/temperandtang/models/block/finishing_anvil.json" in files
            assert not any(n.startswith("com/bareminimumstudios/temperandtang/qa/") for n in files)
            assert "HiddenWindowMixin" not in z.read("temperandtang.mixins.json").decode()
            for page in ("recipe_book", "recipe_book_paper"):
                assert f"assets/temperandtang/textures/entity/{page}.png" in files
            assert "META-INF/HandsOnDelight-LICENSE.txt" in files
            dish = json.loads(z.read("assets/temperandtang/models/diegesis/temper_dish.json"))
            if MINECRAFT_TARGET == "26.3":
                assert set(dish["textures"].values()) == {"temperandtang:block/temper_dish"}
                assert z.read("assets/temperandtang/textures/block/temper_dish.png") == z.read(
                    "assets/temperandtang/textures/item/tempering_compound.png")
                for metal in ("tin", "silver"):
                    assert f"data/temperandtang/worldgen/feature/{metal}_ore.json" in files
                for metal in ("tin", "bronze", "steel"):
                    assert f"assets/temperandtang/equipment/{metal}.json" in files
                    assert f"assets/temperandtang/items/{metal}_sword.json" in files
                assert "RecipeRoutingMixin" in mixins["mixins"]
                hearth_loot = json.loads(z.read("data/temperandtang/loot_table/blocks/charcoal_hearth.json"))
                conditions = hearth_loot["pools"][0]["condition"]["terms"]
                assert any(term.get("type") == "minecraft:match_block" and term.get("state") == {"part": "0"}
                           for term in conditions)
            for n in files:
                if n.endswith(".json"): json.loads(z.read(n))
            verify_advancements(z, files)
            found[loader] = p
    assert set(found) == set(LOADERS), f"Expected both loader distributions, found {found}"
    return found
if __name__ == "__main__":
    for loader, path in artifacts().items(): print(f"Verified {loader}: {path.name}")

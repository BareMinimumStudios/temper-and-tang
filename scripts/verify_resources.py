from pathlib import Path
import json
import re
root = Path(__file__).resolve().parents[1] / "src/main/resources"
for path in root.rglob("*.json"):
    data = json.loads(path.read_text(encoding="utf-8"))
    if "/tags/" in path.as_posix():
        assert data.get("replace") is False, path
for registry in ("item", "block"):
    for tag in ("ores/tin", "storage_blocks/tin", "storage_blocks/bronze", "storage_blocks/raw_tin"):
        assert (root / f"data/c/tags/{registry}/{tag}.json").exists(), (registry, tag)
recipes = root / "data/temperandtang/recipe"
alloy = json.loads((recipes / "bronze_alloy.json").read_text(encoding="utf-8"))
assert alloy["type"] == "temperandtang:alloying"
assert alloy["primary"] == {"tag": "c:ingots/copper"} and alloy["primary_count"] == 3
assert alloy["additive"] == {"tag": "c:ingots/tin"} and alloy["additive_count"] == 1
assert alloy["result"] == {"id": "temperandtang:bronze_ingot", "count": 4}
for path in recipes.rglob("*.json"):
    output = json.loads(path.read_text(encoding="utf-8")).get("result", {})
    assert (output.get("id") if isinstance(output, dict) else output) != "temperandtang:bronze_blend", path
scene = json.loads((root / "assets/temperandtang/diegesis/scenes/finishing_anvil.json").read_text(encoding="utf-8"))
def session_nodes(scene):
    session = scene["nodes"][0]
    assert session["id"] == "workshop_session" and session["hidden"] is True
    assert session["pos"] == [0, 0, 0]
    return session["children"]

def node_ids(nodes):
    return {n["id"] for n in nodes} | set().union(*(node_ids(n.get("children", [])) for n in nodes))

for path in (root / "assets/temperandtang/diegesis/scenes").glob("*.json"):
    data = json.loads(path.read_text(encoding="utf-8"))
    assert session_nodes(data), path
    assert len(data["nodes"]) == (2 if path.stem in ("lapidary_bench", "bowyers_bench") else 1), path
    # Diegesis rejects the entire scene if a player's hand targets a missing node.
    player = data["player"]
    missing = set(player.get("grips", {})) - node_ids(session_nodes(data))
    assert not missing, (path, missing)
    x, y, z = player["walk"]["stand"]
    width = 32 if path.stem in ("charcoal_hearth", "lapidary_bench", "bowyers_bench") else 16
    assert 0 < x < width and y == 0 and z < 0, (path, "stand in front of workstation")

assert node_ids(scene["nodes"]) >= {"weapon", "material"}
for station in ("shaping_anvil", "finishing_anvil"):
    anvil = json.loads((root / f"assets/temperandtang/diegesis/scenes/{station}.json").read_text(encoding="utf-8"))
    ids = node_ids(anvil["nodes"])
    assert ids >= {"hammer", "strike_pose", "strike", "result", "timing_rail"}, station
    pose = next(n for n in session_nodes(anvil) if n["id"] == "strike_pose")
    assert {"strike", "hammer_hand"} <= node_ids(pose["children"]), station
print("Verified additive common tags, tag-based alloy inputs, conserved material counts and station scene bindings.")

for name in ("charcoal_hearth", "shaping_anvil", "quenching_trough"):
    scene = json.loads((root / f"assets/temperandtang/diegesis/scenes/{name}.json").read_text(encoding="utf-8"))
    assert (root / f"data/temperandtang/recipe/{name}.json").exists()
    assert (root / f"assets/temperandtang/models/block/{name}.json").exists()
    if name == "shaping_anvil":
        slots = {node["id"]: node for node in session_nodes(scene) if "slot" in node}
        flux, gear = slots["flux"], slots["gear"]
        x, y, z = flux["pos"]
        anvil = json.loads((root / "assets/temperandtang/models/block/shaping_anvil.json").read_text(encoding="utf-8"))
        top = max(e["to"][1] for e in anvil["elements"] if e["from"][0] <= x <= e["to"][0] and e["from"][2] <= z <= e["to"][2])
        assert top < y < top + 0.6 and flux["slot"]["idle_highlight"] > 0
        assert x - gear["pos"][0] > (flux["slot"]["size"] + gear["slot"]["size"]) / 2
        assert {n["slot"]["slot"] for n in session_nodes(scene) if "slot" in n and n["id"].startswith("grid_")} == {f"grid[{i}]" for i in range(9)}
print("Verified thermal workstation recipes, models and all nine distinct grid bindings.")

assert json.loads((root / "data/c/tags/item/tools/tongs.json").read_text(encoding="utf-8"))["values"] == ["temperandtang:smithing_tongs", "temperandtang:wooden_tongs"]
assert json.loads((root / "data/temperandtang/tags/item/tongs.json").read_text(encoding="utf-8"))["values"] == ["#c:tools/tongs"]
assert (root / "data/temperandtang/recipe/smithing_tongs.json").exists()
print("Verified owned tongs recipe and additive common tool tags.")

# Overhanging scene parts require explicit UVs to stay inside the texture atlas.
assets = root / "assets/temperandtang"
for path in (assets / "models").rglob("*.json"):
    model = json.loads(path.read_text(encoding="utf-8"))
    for element in model.get("elements", []):
        if any(v < 0 or v > 16 for v in element["from"] + element["to"]):
            assert all("uv" in face and all(0 <= v <= 16 for v in face["uv"]) for face in element["faces"].values()), path
# Wooden tongs inherit the metal pair's hand poses. Minecraft mirrors the offhand.
def item_model(name):
    return json.loads((assets / f"models/item/{name}.json").read_text(encoding="utf-8"))

wooden = item_model("wooden_tongs")
assert wooden["parent"] == "temperandtang:item/smithing_tongs" and "display" not in wooden
for name in ("smithing_tongs", "balance_weight", "lightweight_grip", "honing_compound",
             "tempering_compound", "smithing_flux"):
    display = item_model(name)["display"]
    for view in ("firstperson", "thirdperson"):
        assert display[view + "_lefthand"] == display[view + "_righthand"], (name, view)
    if name == "smithing_tongs":
        # The handles follow model Y. A diagonal sprite rotation turns them across the wrist.
        assert display["thirdperson_righthand"]["rotation"][2] == 0
        assert display["firstperson_righthand"]["rotation"][2] == 0

hammer = json.loads((assets / "models/item/smithing_hammer.json").read_text(encoding="utf-8"))
assert hammer["parent"] == "temperandtang:diegesis/impact_hammer"
for perspective in ("firstperson", "thirdperson"):
    grip = hammer["display"][perspective + "_righthand"]
    # Minecraft mirrors the left hand. The hammer shaft follows model Z.
    assert hammer["display"][perspective + "_lefthand"] == grip
    assert grip["rotation"][2] == 0 and abs(grip["rotation"][0]) > 45
    assert grip["scale"] == [0.8, 0.8, 0.8]
head = json.loads((assets / "models/diegesis/impact_hammer.json").read_text(encoding="utf-8"))["elements"][-1]
width, height, depth = [b - a for a, b in zip(head["from"], head["to"])]
assert width == depth == 4 and height == 6, "Hammer must strike with its narrow end, not its broad cheek"
assert head["from"] == [6, 2, 10.5] and head["to"] == [10, 8, 14.5], "Recalibrate the hammer contact offset when moving its head"
sounds = json.loads((assets / "sounds.json").read_text(encoding="utf8"))
for entry in sounds["forge_impact"]["sounds"]:
    assert (assets / "sounds" / (entry["name"].split(":")[1] + ".ogg")).is_file()
for sound in (assets / "sounds").rglob("*.ogg"):
    assert sound.read_bytes()[:4] == b"OggS", sound
print("Verified overhanging UV bounds, shared hammer geometry and encoded workshop audio.")

# Check the decoded strings too, including escaped Unicode in language packs.
def unique_strings(pairs):
    result = {}
    for key, value in pairs:
        assert key not in result, f"Duplicate translation: {key}"
        assert isinstance(value, str) and value.strip(), f"Empty translation: {key}"
        assert "%" not in re.sub(r"%(?:[1-9]\d*\$)?s|%%", "", value), f"Invalid placeholder: {key}"
        result[key] = value
    return result


def verify_text(path, text):
    # UTF-8 punctuation and accents misread as Windows-1252, or lost in conversion.
    bad = re.search(r"\ufffd|[\u00c2\u00c3][\u0080-\u00bf]|\u00e2[\u20ac\u2020\u0080\u0086]", text)
    assert bad is None, f"Corrupt text in {path} at character {bad.start()}"


for path in (assets / "lang").glob("*.json"):
    strings = json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=unique_strings)
    for key, value in strings.items():
        verify_text(key, value)
    if path.stem == "en_us":
        translations = strings

for path in (assets / "models/item").glob("*.json"):
    assert any(f"{kind}.temperandtang.{path.stem}" in translations for kind in ("item", "block")), f"Missing item name: {path.stem}"

for path in root.parents[1].rglob("*.kt"):
    source = path.read_text(encoding="utf-8")
    verify_text(path, source)
    for key in re.findall(r'\btranslatable\("((?:\w+\.)*temperandtang\.[\w.]+)"\s*[,)]', source):
        assert key in translations, f"Missing translation in {path.name}: {key}"

for name in ("band chain seat polish burnish prongs result raw begin metal set loupe rotate level "
             "solitaire inlaid masterwork ring necklace chip facet polish_pass correct cut track "
             "early overground cloudy clean precise correction quality clarity").split():
    assert "temperandtang.jewel." + name in translations, f"Missing jewelry caption: {name}"
print(f"Verified {len(translations)} English strings, workshop captions and UTF-8 Kotlin sources.")

client=(root.parents[2] / "src/loaderShared/kotlin/com/bareminimumstudios/temperandtang/client/TemperClient.kt").read_text(encoding="utf-8")
branch = client.split("val key = when {", 1)[1].split("view.showCaption(", 1)[0]
statuses = set(re.findall(r'-> "([a-z_]+)"', branch))
assert {"study", "instructions", "take_result", "insert_hammer"} <= statuses
assert "temperandtang.study.need" in translations
for status in statuses - {"instructions", "study"}:
    key="temperandtang.short.finish_"+status
    assert key in translations, f"Missing finishing caption: {key}"
for problem in ("forged_tool", "conflict", "occupied", "previous", "grade", "mastery"):
    assert "temperandtang.short.finish_edge_" + problem in translations, problem
print("Verified every dynamically composed finishing caption has a readable translation.")

shape=json.loads((assets/'diegesis/scenes/shaping_anvil.json').read_text(encoding="utf-8"))
for node in session_nodes(shape):
    if node['id'].startswith('grid_'):
        index=int(node['id'][5:])
        assert node['pos'][0]==12-4*(index%3) and node['pos'][2]==12-4*(index//3),'Front-view recipe grid reversed'
print('Verified crafting-grid rows and columns follow the front-facing view.')

# Common tags must cover both equipment families on either loader, independently of loader defaults.
for metal in ('tin', 'bronze', 'steel'):
    for tag, parts in {
        'tools': ['sword', 'pickaxe', 'axe', 'shovel', 'hoe'],
        'tools/melee_weapon': ['sword', 'axe'],
        'tools/mining_tool': ['pickaxe'],
        'armors': ['helmet', 'chestplate', 'leggings', 'boots'],
    }.items():
        values=json.loads((root/f'data/c/tags/item/{tag}.json').read_text(encoding="utf-8"))['values']
        assert all(f'temperandtang:{metal}_{part}' in values for part in parts), (metal,tag)
assert json.loads((root/'data/c/tags/block/storage_blocks/steel.json').read_text(encoding="utf-8"))['values']==['temperandtang:steel_block']
print('Verified all three equipment families have common tool, armor and storage-block tags on both loaders.')

for path in (root/'data/temperandtang/recipe').glob('*silver*.json'):
    data=json.loads(path.read_text(encoding="utf-8"))
    assert data['type'] in {'minecraft:crafting_shaped','minecraft:crafting_shapeless','minecraft:smelting','minecraft:blasting'}, path
for registry in ('item','block'):
    for category in ('ores/silver','storage_blocks/silver','storage_blocks/raw_silver'):
        assert (root/f'data/c/tags/{registry}/{category}.json').exists(),(registry,category)
print('Verified silver recipe serializers and common ore/storage categories.')

for path in (root/'data/c/tags').rglob('*.json'):
    if path.stem in ('tin','raw_tin'):
        assert all('silver' not in str(v) for v in json.loads(path.read_text(encoding="utf-8"))['values']),path
    if path.stem in ('silver','raw_silver'):
        assert all('tin_' not in str(v) and 'raw_tin' not in str(v) for v in json.loads(path.read_text(encoding="utf-8"))['values']),path
print('Verified tin and silver material tags remain disjoint.')

content=(root.parents[2]/'src/loaderShared/kotlin/com/bareminimumstudios/temperandtang/content/TemperContent.kt').read_text(encoding="utf-8")
blocks=content.split('val blocks:')[1].split('val items:')[0]
for name in re.findall(r'"([a-z_]+)" to',blocks):
    assert (assets/f'blockstates/{name}.json').exists(),name
    assert (assets/f'models/item/{name}.json').exists(),name
print('Verified every registered block has a blockstate and inventory model.')

# Bindings used by the setting sequence, including both halves of the tweezers.
bench = json.loads((assets / "diegesis/scenes/lapidary_bench.json").read_text(encoding="utf-8"))
assert node_ids(bench["nodes"]) >= {
    "stone", "metal", "result", "bezel", "wheel", "spindle",
    "tweezer0", "tweezer1", "setter", "cloth", "glass", "lens", "glint"
}
shell = bench["nodes"][1]
assert shell["id"] == "bench_shell" and shell["hidden"] and shell["pos"] == [0, 0, 0]
assert {n["id"] for n in shell["children"]} == {"bench_body", "cutting_wheel", "glass", "wheel", "spindle"}
assert all(n["pickable"] is False and "visual" in n for n in shell["children"])
for node in session_nodes(bench) + shell["children"]:
    if "visual" in node:
        model = node["visual"]["model"].removeprefix("temperandtang:")
        assert (assets / f"models/{model}.json").exists(), model

stones = ("amethyst", "lapis", "quartz", "emerald", "diamond", "ender_pearl", "prismarine", "nacre", "coral", "amber")
def check_sprite(name):
    path = assets / "textures/item" / f"{name}.png"
    assert path.read_bytes()[16:24] == (16).to_bytes(4, "big") * 2, path
    model = json.loads((assets / f"models/item/{name}.json").read_text(encoding="utf-8"))
    assert model["textures"]["layer0"] == f"temperandtang:item/{name}", name
    assert "item.temperandtang." + name in translations, name

for gem in stones:
    check_sprite("cut_" + gem)
    assert "temperandtang.gem." + gem in translations
    assert "temperandtang.book.gem." + gem in translations
    assert (assets / f"models/item/rough_{gem}.json").exists()
assert "minecraft:block/dead_fire_coral" in (assets / "models/item/rough_coral.json").read_text(encoding="utf-8")

# The animated band samples the pixels of the same 16x16 item the server grants.
for style in ("solitaire", "inlaid", "masterwork"):
    for metal in ("bronze", "gold", "silver", "iron", "netherite"):
        for gem in stones:
            for kind in ("ring", "necklace"):
                check_sprite(f"{style}_{metal}_{gem}_{kind}")
print("Verified jeweler tools, scene bindings and all 300 jewelry sprite sizes.")

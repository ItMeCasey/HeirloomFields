"""Writes data/: drop tables, recipes, tags, world sources. Run through gen_assets.py."""
import copy
import json
import shutil

from assetlib import ROOT
from species import CROPS, HYBRIDS, MUSHROOMS, TRADER

ID = "heirloomfields"
# "new" is the 26.3 data format; the other names are how older versions read the same things
VERSIONS = {"1.20.1": "1.20.1", "1.21.1": "1.21.1", "26.1.2": "26.1", "26.2": "26.1", "26.3": "new", "26.4": "new"}
FILES = {}
CLIMBERS = [n for n, c in CROPS.items() if "climber" in c[2]]
GIANTS = [n for n, c in CROPS.items() if "giant" in c[2]]
BASE = [n for n, c in CROPS.items() if "hybrid" not in c[2]]
GRAINS = "barley oat rye millet sorghum quinoa buckwheat triticale".split()
HERBS = "basil mint rosemary thyme sage".split()


def write(path, value):
    FILES[path] = value


def ns(name):
    return name if ":" in name else f"{ID}:{name}"


def seed(name):
    return name if ":" in name else f"{ID}:{name}_seeds"


def uniform(low, high):
    return {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}


def entry(name, low=1, high=1):
    out = {"type": "minecraft:item", "name": ns(name)}
    if (low, high) != (1, 1):
        out["modifier"] = uniform(low, high)
    return out


def state(block, **props):
    return {"type": "minecraft:match_block", "blocks": ns(block), "state": {k: str(v) for k, v in props.items()}}


def pool(e, condition=None):
    out = {"rolls": 1, "entries": [e]}
    if condition:
        out["condition"] = condition
    return out


def block_loot(block, *pools):
    write(f"{ID}/loot_table/blocks/{block}.json", {"type": "minecraft:block", "pools": list(pools)})


def self_drop(block):
    block_loot(block, pool(entry(block), {"type": "minecraft:survives_explosion"}))


def not_(condition):
    return {"type": "minecraft:inverted", "term": condition}


def crop_loot(block, name, extra=()):
    ripe = state(block, stage=3)
    block_loot(block,
               pool(entry(name, 1, 2), ripe),
               pool(entry(f"{name}_seeds", 1, 2), ripe),
               pool(entry(f"{name}_seeds"), not_(ripe)),
               *extra)


def loot():
    for name in CROPS:
        crop_loot(f"{name}_crop", name)
    crop_loot("paddy_rice", "rice")
    for name in CLIMBERS:
        crop_loot(f"{name}_trellis", name, [pool(entry("trellis"))])
    for name in MUSHROOMS:
        block = f"{name}_mushroom"
        block_loot(block, pool(entry(name, 2, 3), state(block, stage=2)), pool(entry(name), not_(state(block, stage=2))))
    for name in GIANTS:
        block = f"giant_{name}"
        block_loot(block, pool({"type": "minecraft:alternatives", "children": [
            {**entry(block), "condition": "minecraft:tool/can_silk_touch"}, entry(name, 3, 5)]}))
    for block in ("mushroom_bed", "trellis", "compost_bin", "seed_display_case", "scarecrow", "hand_mill", "threshing_block",
                  "mortar", "irrigation_channel", "greenhouse_glass"):
        self_drop(block)
    block_loot("breeding_bench", pool(entry("breeding_bench"), state("breeding_bench", part="foot")))
    for level in ("poor", "normal", "rich"):
        block_loot(f"{level}_farmland", pool({"type": "minecraft:item", "name": "minecraft:dirt"}, {"type": "minecraft:survives_explosion"}))


def shaped(name, pattern, key, result=None, count=1):
    write(f"{ID}/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "key": key, "pattern": pattern,
                                       "result": {"id": ns(result or name), "count": count}})


def shapeless(name, ingredients, result=None, count=1):
    write(f"{ID}/recipe/{name}.json", {"type": "minecraft:crafting_shapeless", "ingredients": ingredients,
                                       "result": {"id": ns(result or name), "count": count}})


def cooked(name, ingredient, result, count=1):
    for kind, ticks in (("campfire_cooking", 600), ("smoking", 100)):
        write(f"{ID}/recipe/{kind}/{name}.json", {"type": f"minecraft:{kind}", "cookingtime": ticks, "experience": 0.1,
                                                  "ingredient": ingredient, "result": {"id": ns(result), "count": count}})


def station(kind, name, ingredient, result, count=1, byproduct=None):
    value = {"type": f"{ID}:{kind}", "ingredient": ingredient, "result": {"id": ns(result), "count": count}}
    if byproduct:
        value["byproduct"] = {"id": ns(byproduct[0]), "count": byproduct[1]}
    write(f"{ID}/recipe/{kind}/{name}.json", value)


def recipes():
    planks, log, slab = "#minecraft:planks", "#minecraft:logs", "#minecraft:wooden_slabs"
    stick, iron, cobble = "minecraft:stick", "minecraft:iron_ingot", "#minecraft:stone_crafting_materials"
    compost = ns("compost")
    shaped("compost_bin", ["S S", "S S", "PPP"], {"S": slab, "P": planks})
    shaped("trellis", ["SSS", "SSS", "S S"], {"S": stick}, count=4)
    shaped("seed_display_case", ["GGG", "PSP", "PPP"], {"G": "minecraft:glass_pane", "P": planks, "S": "#minecraft:wooden_slabs"})
    shaped("scarecrow", [" P ", "WSW", " S "], {"P": "minecraft:carved_pumpkin", "W": ns("straw"), "S": stick})
    shaped("hand_mill", [" S ", "CCC", "PPP"], {"S": stick, "C": cobble, "P": planks})
    shaped("threshing_block", ["SSS", "LLL"], {"S": slab, "L": log})
    shaped("mortar", ["C C", " C "], {"C": cobble})
    shaped("irrigation_channel", ["B B", "BBB"], {"B": "minecraft:brick"}, count=4)
    shaped("greenhouse_glass", ["GSG", "S S", "GSG"], {"G": "minecraft:glass", "S": stick}, count=4)
    shaped("mushroom_bed", ["DDD", "LLL"], {"D": "minecraft:dirt", "L": log}, count=3)
    shaped("breeding_bench", ["GGG", "IBI", "PPP"], {"G": "minecraft:glass", "I": iron, "B": "minecraft:bone_meal", "P": planks})
    shaped("scythe", ["II ", "  S", " S "], {"I": iron, "S": stick})
    shaped("soil_probe", ["C", "I", "I"], {"C": "minecraft:copper_ingot", "I": iron})
    shaped("watering_can", ["I  ", "III", " I "], {"I": "minecraft:copper_ingot"})
    shaped("threshing_flail", ["  S", " SS", "S  "], {"S": stick})
    shaped("seed_pouch", [" T ", "L L", " L "], {"T": "minecraft:string", "L": "minecraft:leather"})
    shaped("empty_pouch", ["C C", " C "], {"C": [ns("cotton_cloth"), ns("linen_cloth")]}, count=2)
    shaped("empty_sack", ["T T", "C C", "CCC"], {"T": "minecraft:string", "C": [ns("cotton_cloth"), ns("linen_cloth")]})
    shaped("empty_jar", ["G G", "G G", "GGG"], {"G": "minecraft:glass_pane"}, count=4)
    shapeless("fertilizer", [compost, "minecraft:bone_meal"], count=2)
    shapeless("mushroom_spawn_brown", ["minecraft:brown_mushroom", compost], "mushroom_spawn", 2)
    shapeless("mushroom_spawn_red", ["minecraft:red_mushroom", compost], "mushroom_spawn", 2)
    shapeless("straw_from_wheat", ["minecraft:wheat"], "straw", 2)
    shapeless("linen_thread", [ns("flax")], count=1)
    shapeless("cotton_thread", [ns("cotton")], count=2)
    shaped("linen_cloth", ["TT", "TT"], {"T": ns("linen_thread")})
    shaped("cotton_cloth", ["TT", "TT"], {"T": ns("cotton_thread")})
    for herb in HERBS:
        cooked(f"dried_herbs_from_{herb}", ns(herb), "dried_herbs")
    cooked("dried_tea", ns("tea"), "dried_tea")
    cooked("dried_hops", ns("hops"), "dried_hops")
    cooked("dried_saffron", ns("saffron"), "dried_saffron")
    cooked("dried_ginger", ns("ginger"), "dried_ginger")
    cooked("raisins", ns("grape"), "raisins")
    cooked("cured_vanilla", ns("vanilla"), "cured_vanilla")

    for grain in ("barley", "buckwheat", "rye", "millet"):
        station("milling", f"{grain}_flour", ns(grain), f"{grain}_flour")
    station("milling", "triticale_flour", ns("triticale"), "rye_flour", 2)
    station("milling", "rice_flour", ns("white_rice"), "rice_flour")
    station("milling", "cornmeal", ns("corn"), "cornmeal")
    station("milling", "cornmeal_from_glass_gem", ns("glass_gem_corn"), "cornmeal", 2)
    station("milling", "rolled_oats", ns("oat"), "rolled_oats")
    station("milling", "soybean_meal", ns("soybean"), "soybean_meal")
    for grain in GRAINS:
        station("threshing", f"{grain}_seeds", ns(grain), f"{grain}_seeds", 2, ("straw", 1))
    station("threshing", "white_rice", ns("rice"), "white_rice", 1, ("straw", 1))
    station("threshing", "wheat_seeds", "minecraft:wheat", "minecraft:wheat_seeds", 2, ("straw", 2))
    station("threshing", "sunflower_kernels", ns("sunflower"), "sunflower_kernels", 3, ("straw", 1))
    station("threshing", "linen_thread", ns("flax"), "linen_thread", 2, ("flax_seeds", 1))
    station("grinding", "chili_powder", ns("chili"), "chili_powder")
    station("grinding", "chili_powder_from_ghost_pepper", ns("ghost_pepper"), "chili_powder", 3)
    station("grinding", "ground_black_pepper", ns("black_pepper"), "ground_black_pepper")
    station("grinding", "turmeric_powder", ns("turmeric"), "turmeric_powder")

    for result, (first, second) in HYBRIDS.items():
        write(f"{ID}/recipe/breeding/{result}.json", {"type": f"{ID}:breeding", "first": seed(first), "second": seed(second),
                                                     "result": {"id": seed(result), "count": 1}})


def tags():
    def tag(path, values):
        write(f"{path}.json", {"values": values})

    crops = [f"{ID}:{n}_crop" for n in CROPS] + [f"{ID}:{n}_trellis" for n in CLIMBERS] + [f"{ID}:paddy_rice"]
    soils = [f"{ID}:{level}_farmland" for level in ("poor", "normal", "rich")]
    giants = [f"{ID}:giant_{n}" for n in GIANTS]
    tag("minecraft/tags/block/crops", crops)
    tag("minecraft/tags/block/bee_growables", crops)
    # trellises and scarecrows stand in the field without packing the soil under them to dirt
    tag("minecraft/tags/block/maintains_farmland", crops + giants + [f"{ID}:trellis", f"{ID}:scarecrow"])
    for name in ("supports_crops", "grows_crops", "supports_vegetation", "supports_stem_crops"):
        tag(f"minecraft/tags/block/{name}", soils)
    tag("minecraft/tags/block/mineable/shovel", soils + [f"{ID}:mushroom_bed"])
    tag("minecraft/tags/block/mineable/axe", giants + [f"{ID}:{n}" for n in
        ("trellis", "compost_bin", "seed_display_case", "scarecrow", "threshing_block", "breeding_bench")])
    tag("minecraft/tags/block/mineable/pickaxe", [f"{ID}:{n}" for n in ("hand_mill", "mortar", "irrigation_channel")])

    seeds = [seed(n) for n in CROPS]
    tag(f"{ID}/tags/item/seeds", seeds + ["minecraft:wheat_seeds", "minecraft:beetroot_seeds", "minecraft:carrot",
                                          "minecraft:melon_seeds", "minecraft:pumpkin_seeds"])
    tag("c/tags/item/seeds", seeds)
    for name in CROPS:
        tag(f"c/tags/item/seeds/{name}", [seed(name)])
        tag(f"c/tags/item/crops/{name}", [ns(name)])
    tag("c/tags/item/crops", [f"#c:crops/{n}" for n in CROPS])
    tag("c/tags/item/flours", [ns(f"{n}_flour") for n in ("barley", "buckwheat", "millet", "rice", "rye")])
    tag("minecraft/tags/item/chicken_food", seeds)
    tag(f"{ID}/tags/item/compostable", seeds + [ns(n) for n in CROPS] + [ns(n) for n in MUSHROOMS] + [
        ns("straw"), "#minecraft:leaves", "#minecraft:saplings", "#minecraft:flowers", "minecraft:wheat", "minecraft:wheat_seeds",
        "minecraft:short_grass", "minecraft:rotten_flesh", "minecraft:carrot", "minecraft:potato", "minecraft:beetroot",
        "minecraft:apple", "minecraft:melon_slice", "minecraft:pumpkin"])


def from_table(table):
    return {"type": "neoforge:loot_table_id", "loot_table_id": table}


def any_of(terms):
    return terms[0] if len(terms) == 1 else {"type": "minecraft:any_of", "terms": terms}


def chance(value):
    return {"type": "minecraft:random_chance", "chance": value}


def sources():
    """Which seeds grow wild where. Written as loot tables, then added to grass and village chests."""
    groups = {"cold": [], "temperate": [], "warm": [], "tropical": []}
    for name in BASE:
        groups[CROPS[name][1]].append(name)
    biomes = {"cold": "#c:is_cold", "warm": "#c:is_hot", "tropical": "#minecraft:is_jungle"}
    grass_break = []
    for climate, names in groups.items():
        write(f"{ID}/loot_table/gameplay/wild_seeds_{climate}.json", {"pools": [{"rolls": 1, "entries": [entry(f"{n}_seeds") for n in names]}]})
        pools = [{"rolls": 1, "entries": [{"type": "minecraft:loot_table", "value": f"{ID}:gameplay/wild_seeds_{climate}"}]}]
        conditions = [any_of([from_table("minecraft:blocks/short_grass"), from_table("minecraft:blocks/tall_grass")]),
                      chance(0.06 if climate == "temperate" else 0.05), not_("minecraft:tool/can_shear")]
        if climate in biomes:
            conditions.append({"type": "minecraft:location_check", "predicate": {"biomes": biomes[climate]}})
        write(f"{ID}/loot_table/gameplay/grass_{climate}.json", {"pools": pools})
        grass_break.append((climate, conditions[1:]))
        write(f"{ID}/loot_modifiers/grass_{climate}.json", {"type": "neoforge:add_table", "condition": {"type": "minecraft:all_of", "terms": conditions},
                                                          "table": f"{ID}:gameplay/grass_{climate}"})
    write(f"{ID}/loot_table/gameplay/grass_break.json", {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:loot_table", "value": f"{ID}:gameplay/wild_seeds_{climate}"}],
         "condition": {"type": "minecraft:all_of", "terms": terms}} for climate, terms in grass_break]})
    write(f"{ID}/loot_table/gameplay/village_seeds.json", {"pools": [{"rolls": {"type": "minecraft:uniform", "min": 1, "max": 3},
        "entries": [entry(f"{n}_seeds", 1, 3) for n in BASE]}]})
    write(f"{ID}/loot_modifiers/village_seeds.json", {"type": "neoforge:add_table",
        "condition": any_of([from_table(f"minecraft:chests/village/village_{v}_house") for v in ("plains", "taiga", "savanna", "snowy", "desert")]),
        "table": f"{ID}:gameplay/village_seeds"})
    for name in TRADER:
        write(f"{ID}/villager_trade/wandering_trader/{name}_seeds.json", {"gives": {"id": seed(name), "count": 3},
              "max_uses": 6, "reputation_discount": 0.05, "wants": {"id": "minecraft:emerald"}})
    write("minecraft/tags/villager_trade/wandering_trader/uncommon.json", {"values": [f"{ID}:wandering_trader/{n}_seeds" for n in TRADER]})


def old_condition(c):
    """One loot condition in the format of 26.2 and older."""
    if c == "minecraft:tool/can_silk_touch":
        return {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [
            {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
    if c == "minecraft:tool/can_shear":
        return {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}}
    kind = c.pop("type")
    if kind == "minecraft:match_block":
        return {"condition": "minecraft:block_state_property", "block": c["blocks"], "properties": c["state"]}
    out = {"condition": kind, **c}
    if "term" in out:
        out["term"] = old_condition(out["term"])
    if "terms" in out:
        out["terms"] = [old_condition(t) for t in out["terms"]]
    return out


def old_loot(value):
    """condition/modifier become the conditions/functions lists."""
    if isinstance(value, list):
        return [old_loot(v) for v in value]
    if not isinstance(value, dict):
        return value
    out = {k: old_loot(v) for k, v in value.items() if k not in ("condition", "modifier")}
    if "condition" in value:
        out["conditions"] = [old_condition(copy.deepcopy(value["condition"]))]
    if "modifier" in value:
        modifiers = value["modifier"] if isinstance(value["modifier"], list) else [value["modifier"]]
        out["functions"] = [{"function": m["type"], **{k: v for k, v in m.items() if k != "type"}} for m in modifiers]
    return out


def v1201_condition(c):
    """1.20.1 reads other enchantment predicates, and location checks know no biome tags."""
    if c.get("condition") == "minecraft:match_tool" and "predicates" in c["predicate"]:
        c["predicate"] = {"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}
    if c.get("condition") == "minecraft:match_tool" and c["predicate"].get("items") == "minecraft:shears":
        c["predicate"]["items"] = ["minecraft:shears"]
    if c.get("condition") == "minecraft:location_check":
        biomes = BIOMES_1201[c["predicate"]["biomes"]]
        return {"condition": "minecraft:any_of", "terms": [
            {"condition": "minecraft:location_check", "predicate": {"biome": b}} for b in biomes]}
    return c


# 1.20.1 has no biome tags in location checks, so the tags are written out as the vanilla biomes they hold
BIOMES_1201 = {
    "#c:is_cold": ["minecraft:" + b for b in ("taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga", "snowy_taiga",
                                              "snowy_plains", "ice_spikes", "grove", "snowy_slopes", "frozen_peaks",
                                              "jagged_peaks", "snowy_beach", "frozen_river")],
    "#c:is_hot": ["minecraft:" + b for b in ("desert", "savanna", "savanna_plateau", "windswept_savanna", "badlands",
                                             "wooded_badlands", "eroded_badlands", "jungle", "sparse_jungle", "bamboo_jungle")],
    "#minecraft:is_jungle": ["minecraft:jungle", "minecraft:sparse_jungle", "minecraft:bamboo_jungle"],
}


def walk_conditions(value, change):
    if isinstance(value, list):
        return [walk_conditions(v, change) for v in value]
    if not isinstance(value, dict):
        return value
    out = {k: walk_conditions(v, change) for k, v in value.items()}
    return change(out) if "condition" in out and isinstance(out["condition"], str) else out


def old_ingredient(value):
    if isinstance(value, list):
        return [old_ingredient(v) for v in value]
    return {"tag": value[1:]} if value.startswith("#") else {"item": value}


def convert(path, value, style):
    """The path and content of one file for a version, or None when that version has no use for it."""
    kind = path.split("/")[1]
    value = copy.deepcopy(value)
    if style == "new":
        return path, value
    if kind == "loot_modifiers":
        if style == "1.20.1":
            return None  # NeoForge 47 has no add_table; the grass drops come from the code
        return path, old_loot(value)
    if kind == "loot_table":
        value = old_loot(value)
    if style == "26.1":
        return path, value
    # both 1.x versions
    if kind in ("villager_trade",) or path.startswith("minecraft/tags/villager_trade"):
        return None  # wandering trader offers are code there
    if kind == "recipe":
        for key in ("ingredient", "first", "second"):
            if key in value:
                value[key] = old_ingredient(value[key])
        if "ingredients" in value:
            value["ingredients"] = [old_ingredient(v) for v in value["ingredients"]]
        if "key" in value:
            value["key"] = {k: old_ingredient(v) for k, v in value["key"].items()}
    if style == "1.21.1":
        return path, value
    if kind == "loot_table":
        value = walk_conditions(value, v1201_condition)

        def table_name(node):
            if isinstance(node, dict):
                if node.get("type") == "minecraft:loot_table":
                    node["name"] = node.pop("value")
                for child in node.values():
                    table_name(child)
            elif isinstance(node, list):
                for child in node:
                    table_name(child)
        table_name(value)
        path = path.replace("/loot_table/", "/loot_tables/")
    if kind == "recipe":
        path = path.replace("/recipe/", "/recipes/")
        if value["type"] in ("minecraft:crafting_shaped", "minecraft:crafting_shapeless"):
            result = value["result"]
            value["result"] = {"item": result["id"], "count": result["count"]}
        elif value["type"] in ("minecraft:campfire_cooking", "minecraft:smoking"):
            value["result"] = value["result"]["id"]
    path = path.replace("/tags/item/", "/tags/items/").replace("/tags/block/", "/tags/blocks/")
    return path, value


def check_obtainable(items):
    """Every item comes from a recipe, a drop table or (compost, the filled can) the mod's own blocks."""
    found = {f"{ID}:compost", f"{ID}:watering_can_full"}

    def walk(value):
        if isinstance(value, dict):
            if value.get("type") == "minecraft:item":
                found.add(value["name"])
            if "result" in value:
                found.add(value["result"]["id"])
            if "byproduct" in value:
                found.add(value["byproduct"]["id"])
            for child in value.values():
                walk(child)
        elif isinstance(value, list):
            for child in value:
                walk(child)

    for value in FILES.values():
        walk(value)
    missing = sorted(i for i in items if ns(i) not in found)
    assert not missing, f"no survival source for: {missing}"


def generate():
    FILES.clear()
    loot()
    recipes()
    tags()
    sources()
    old = ROOT / "common/src/main/resources/data"
    if old.exists():
        shutil.rmtree(old)
    for version, style in VERSIONS.items():
        data = ROOT / f"version-{version}/src/main/resources/data"
        if data.exists():
            shutil.rmtree(data)
        for path, value in FILES.items():
            made = convert(path, value, style)
            if made:
                target = data / made[0]
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_text(json.dumps(made[1], indent=1) + "\n", encoding="utf-8")

"""Builds Heirloom Fields' resources from art/. Run after changing art: python scripts/gen_assets.py"""
import json

import gen_data
from assetlib import ART, Mod
from species import CLIMATES, CROPS as SPECIES, MUSHROOMS, TRADER

m = Mod("heirloomfields", "Heirloom Fields")
CROPS = [p.name[:-len("_mature.png")] for p in sorted((ART / "plants").glob("*_mature.png"))]
assert sorted(CROPS) == sorted(SPECIES), "species.py and art/plants disagree"
CLIMBERS = [n for n, c in SPECIES.items() if "climber" in c[2]]


def crop(ident, pattern, stages, kind, parent="minecraft:block/cross", slot="cross"):
    models = [m.model(f"{ident}_stage{i}", parent, {slot: m.texture(pattern.format(i), f"block/{ident}_stage{i}")}) for i in range(stages)]
    m.variants(ident, {f"stage={i}": {"model": x} for i, x in enumerate(models)})
    m.block(ident, kind, has_item=False)


for n in CROPS:
    crop(f"{n}_crop", "blocks/crops/" + n + "_stage{}.png", 4, "crop")
    m.item(f"{n}_seeds", f"items/seeds/{n}_seeds.png")
    m.item(n, f"items/produce/{n}.png")
for n in CLIMBERS:
    crop(f"{n}_trellis", "blocks/trellis/" + n + "_stage{}.png", 4, "trellis_crop")
crop("paddy_rice", "blocks/rice/paddy_rice_stage{}.png", 4, "paddy")
for n in MUSHROOMS:
    crop(f"{n}_mushroom", "blocks/mushroom/" + n + "_stage{}.png", 3, "mushroom")


def column(ident, kind, side, top, bottom, **kw):
    model = m.model(ident, "minecraft:block/cube_bottom_top", {"side": side, "top": top, "bottom": bottom})
    m.variants(ident, {"": {"model": model}})
    m.block(ident, kind, model=model, **kw)


for png in sorted((ART / "blocks/giant").glob("*_side.png")):
    n = png.stem[:-len("_side")]
    side = m.texture(f"blocks/giant/{n}_side.png", f"block/giant_{n}")
    top = m.texture(f"blocks/giant/{n}_top.png", f"block/giant_{n}_top")
    column(f"giant_{n}", "giant", side, top, side)
bed_side = m.texture("blocks/mushroom/bed_side.png", "block/mushroom_bed")
column("mushroom_bed", "mushroom_bed", bed_side, m.texture("blocks/mushroom/bed_top.png", "block/mushroom_bed_top"), bed_side)
for level in ("poor", "normal", "rich"):
    ident = f"{level}_farmland"
    models = [m.model(f"{ident}_{wet}", "minecraft:block/template_cube_bottom_top_indented",
                      {"side": "minecraft:block/dirt", "bottom": "minecraft:block/dirt",
                       "top": m.texture(f"blocks/soil/farmland_{level}_{wet}.png", f"block/{level}_{wet}_farmland")}) for wet in ("dry", "wet")]
    m.variants(ident, {f"moisture={i}": {"model": models[i == 7]} for i in range(8)})
    m.block(ident, "farmland", has_item=False)

# the trellis lattice is a thin upright pane
lattice = m.texture("blocks/trellis/trellis.png", "block/trellis")
face = {"uv": [0, 0, 16, 16], "texture": "#t"}
m.write("models/block/trellis.json", {"textures": {"t": lattice, "particle": lattice},
                                       "elements": [{"from": [0, 0, 7.5], "to": [16, 16, 8.5], "faces": {"north": face, "south": face}}]})
m.variants("trellis", {"": {"model": f"{m.id}:block/trellis"}})
m.block("trellis", "trellis", sprite="items/processed/trellis.png")

SHARED = {f"heirloomorchards:block/{n}": m.texture(f"blocks/shared/{n}.png", f"block/{n}")
          for n in ("pomewood_planks", "stripped_pomewood_log", "nutwood_planks")}
for png in sorted((ART / "blocks/station").glob("*.png")):
    SHARED[f"heirloomfields:block/{png.stem}"] = m.texture(f"blocks/station/{png.name}", f"block/{png.stem}")


def station(ident, names, sprite=None, label=None):
    models = []
    for n in names:
        data = json.loads((ART / f"models/{n}.json").read_text(encoding="utf-8"))
        data["textures"] = {k: SHARED.get(v, v) for k, v in data["textures"].items()}
        m.write(f"models/block/{n}.json", data)
        models.append(f"{m.id}:block/{n}")
    m.variants(ident, {(f"stage={i}" if len(models) > 1 else ""): {"model": x} for i, x in enumerate(models)})
    m.block(ident, ident, sprite=sprite, model=models[0], label=label)


station("compost_bin", ["compost_bin_empty", "compost_bin_filling", "compost_bin_ready"], "items/processed/compost_bin.png")
station("seed_display_case", ["seed_case_empty", "seed_case_full"], "items/processed/seed_display_case.png")
station("scarecrow", ["scarecrow"], "items/processed/scarecrow.png")
station("hand_mill", ["hand_mill"], "items/processed/hand_mill.png")
station("threshing_block", ["threshing_block_empty", "threshing_block_loaded"])
station("mortar", ["mortar_empty", "mortar_full"], "items/processed/mortar_and_pestle.png", "Mortar and Pestle")
station("irrigation_channel", ["irrigation_channel_dry", "irrigation_channel_wet"])
station("greenhouse_glass", ["greenhouse_glass"])
# a channel is wet within reach of water; its state counts the channels back to the source (33 means dry)
m.variants("irrigation_channel", {f"distance={i}": {"model": f"{m.id}:block/irrigation_channel_{'dry' if i == 33 else 'wet'}"} for i in range(34)})

# the breeding bench is two wide, placed like a bed; art/scripts/bench.py makes its models
atlas = m.texture("textures/blocks/breeding_bench.png", "block/breeding_bench")
for part in ("foot", "head"):
    m.write(f"models/block/breeding_bench_{part}.json", json.loads((ART / f"models/blocks/breeding_bench_{part}.json").read_text(encoding="utf-8")))
m.variants("breeding_bench", {f"facing={facing},part={part}": {"model": f"{m.id}:block/breeding_bench_{part}", **({"y": y} if y else {})}
                              for y, facing in zip((0, 90, 180, 270), ("north", "east", "south", "west")) for part in ("foot", "head")})
m.block("breeding_bench", "bench", sprite="concepts/breeding_bench_2.png")
taken = {b["id"] for b in m.blocks} | set(m.items) | {"mortar_and_pestle"}
for folder in ("items/processed", "items/empty", "items/filled"):
    for png in sorted((ART / folder).glob("*.png")):
        if png.stem not in taken:
            m.item(png.stem, f"{folder}/{png.name}")
for n, title in (("watering_can_full", "Filled Watering Can"), ("white_rice", "White Rice"), ("lions_mane", "Lion's Mane")):
    m.title("item", n, title)
m.title("block", "lions_mane_mushroom", "Lion's Mane Mushroom")
m.lang.update(json.loads((ART.parent / "scripts/lang_extra.json").read_text(encoding="utf-8")))
m.write("species.json", {"crops": [{"id": n, "days": d, "climate": c, "min": CLIMATES[c][0], "max": CLIMATES[c][1], "flags": f.split() + (["trader"] if n in TRADER else [])}
                                  for n, (d, c, f) in SPECIES.items()], "mushrooms": MUSHROOMS})
m.finish()
gen_data.generate()
gen_data.check_obtainable(m.items + [b["id"] for b in m.blocks if b["item"]])

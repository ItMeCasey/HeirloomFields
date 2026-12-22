"""Builds Heirloom Fields' resources from art/. Run after changing art: python scripts/gen_assets.py"""
import json

from assetlib import ART, Mod

m = Mod("heirloomfields", "Heirloom Fields")
CROPS = [p.name[:-len("_mature.png")] for p in sorted((ART / "plants").glob("*_mature.png"))]
CLIMBERS = "grape peas beans hops cucumber vanilla black_pepper".split()


def crop(ident, pattern, stages, parent="minecraft:block/crop", slot="crop"):
    models = [m.model(f"{ident}_stage{i}", parent, {slot: m.texture(pattern.format(i), f"block/{ident}_stage{i}")}) for i in range(stages)]
    m.variants(ident, {f"stage={i}": {"model": x} for i, x in enumerate(models)})
    m.block(ident, "crop", has_item=False, stages=stages)


for n in CROPS:
    crop(f"{n}_crop", "blocks/crops/" + n + "_stage{}.png", 4, "minecraft:block/cross", "cross")
    m.item(f"{n}_seeds", f"items/seeds/{n}_seeds.png")
    m.item(n, f"items/produce/{n}.png")
for n in CLIMBERS:
    crop(f"{n}_trellis", "blocks/trellis/" + n + "_stage{}.png", 4, "minecraft:block/cross", "cross")
crop("paddy_rice", "blocks/rice/paddy_rice_stage{}.png", 4, "minecraft:block/cross", "cross")
for n in "golden_oyster shiitake lions_mane white_button".split():
    crop(f"{n}_mushroom", "blocks/mushroom/" + n + "_stage{}.png", 3, "minecraft:block/cross", "cross")


def column(ident, side, top, bottom, **kw):
    model = m.model(ident, "minecraft:block/cube_bottom_top", {"side": side, "top": top, "bottom": bottom})
    m.variants(ident, {"": {"model": model}})
    m.block(ident, "cube", model=model, **kw)


for png in sorted((ART / "blocks/giant").glob("*_side.png")):
    n = png.stem[:-len("_side")]
    side = m.texture(f"blocks/giant/{n}_side.png", f"block/giant_{n}")
    top = m.texture(f"blocks/giant/{n}_top.png", f"block/giant_{n}_top")
    column(f"giant_{n}", side, top, side)
bed_side = m.texture("blocks/mushroom/bed_side.png", "block/mushroom_bed")
column("mushroom_bed", bed_side, m.texture("blocks/mushroom/bed_top.png", "block/mushroom_bed_top"), bed_side)
for level in ("poor", "normal", "rich"):
    for wet in ("dry", "wet"):
        ident = f"{level}_{wet}_farmland"
        column(ident, "minecraft:block/dirt", m.texture(f"blocks/soil/farmland_{level}_{wet}.png", f"block/{ident}"), "minecraft:block/dirt")

# the trellis lattice is a thin upright pane
lattice = m.texture("blocks/trellis/trellis.png", "block/trellis")
face = {"uv": [0, 0, 16, 16], "texture": "#t"}
m.write("models/block/trellis.json", {"textures": {"t": lattice, "particle": lattice},
                                       "elements": [{"from": [0, 0, 7.5], "to": [16, 16, 8.5], "faces": {"north": face, "south": face}}]})
m.variants("trellis", {"": {"model": f"{m.id}:block/trellis"}})
m.block("trellis", "staged", sprite="items/processed/trellis.png", stages=1)

SHARED = {f"heirloomorchards:block/{n}": m.texture(f"blocks/shared/{n}.png", f"block/{n}")
          for n in ("pomewood_planks", "stripped_pomewood_log", "nutwood_planks")}
for png in sorted((ART / "blocks/station").glob("*.png")):
    SHARED[f"heirloomfields:block/{png.stem}"] = m.texture(f"blocks/station/{png.name}", f"block/{png.stem}")


def station(ident, names, sprite=None):
    models = []
    for n in names:
        data = json.loads((ART / f"models/{n}.json").read_text(encoding="utf-8"))
        data["textures"] = {k: SHARED.get(v, v) for k, v in data["textures"].items()}
        m.write(f"models/block/{n}.json", data)
        models.append(f"{m.id}:block/{n}")
    m.staged(ident, models, sprite=sprite)


station("compost_bin", ["compost_bin_empty", "compost_bin_filling", "compost_bin_ready"], "items/processed/compost_bin.png")
station("seed_display_case", ["seed_case_empty", "seed_case_full"], "items/processed/seed_display_case.png")
station("scarecrow", ["scarecrow"], "items/processed/scarecrow.png")
station("hand_mill", ["hand_mill"], "items/processed/hand_mill.png")
station("threshing_block", ["threshing_block_empty", "threshing_block_loaded"])
station("mortar", ["mortar_empty", "mortar_full"], "items/processed/mortar_and_pestle.png")
station("irrigation_channel", ["irrigation_channel_dry", "irrigation_channel_wet"])
station("greenhouse_glass", ["greenhouse_glass"])

# the breeding bench is two wide, placed like a bed; art/scripts/bench.py makes its models
atlas = m.texture("textures/blocks/breeding_bench.png", "block/breeding_bench")
for part in ("foot", "head"):
    m.write(f"models/block/breeding_bench_{part}.json", json.loads((ART / f"models/blocks/breeding_bench_{part}.json").read_text(encoding="utf-8")))
m.variants("breeding_bench", {f"facing={facing},part={part}": {"model": f"{m.id}:block/breeding_bench_{part}", **({"y": y} if y else {})}
                              for y, facing in zip((0, 90, 180, 270), ("north", "east", "south", "west")) for part in ("foot", "head")})
m.block("breeding_bench", "bench", sprite="concepts/breeding_bench_2.png")
loot = ART.parent / f"common/src/main/resources/data/{m.id}/loot_table/blocks/breeding_bench.json"
loot.parent.mkdir(parents=True, exist_ok=True)
loot.write_text(json.dumps({"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{m.id}:breeding_bench"}],
    "conditions": [{"condition": "minecraft:block_state_property", "block": f"{m.id}:breeding_bench", "properties": {"part": "foot"}}]}]},
    indent=1) + "\n", encoding="utf-8")

taken = {b["id"] for b in m.blocks} | set(m.items) | {"mortar_and_pestle"}
for folder in ("items/processed", "items/empty", "items/filled"):
    for png in sorted((ART / folder).glob("*.png")):
        if png.stem not in taken:
            m.item(png.stem, f"{folder}/{png.name}")
m.finish()

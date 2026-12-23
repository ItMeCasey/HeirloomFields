"""Builds Heirloom Fields' resources from art/. Run after changing art: python scripts/gen_assets.py"""
import json

import check_zfight
import gen_data
import gen_shapes
from assetlib import ART, Mod
from species import CLIMATES, CROPS as SPECIES, MUSHROOMS, TRADER

m = Mod("heirloomfields", "Heirloom Fields")
CROPS = [p.name[:-len("_mature.png")] for p in sorted((ART / "plants").glob("*_mature.png"))]
assert sorted(CROPS) == sorted(SPECIES), "species.py and art/plants disagree"
CLIMBERS = [n for n, c in SPECIES.items() if "climber" in c[2]]


# Farmland stands 1/16 low. Ground crops drop by that much, as vanilla's do; paddy rice, which also stands in full blocks of
# soil, keeps its height and reaches down by it instead.
def low_cross(name, bottom, top):
    face = {"uv": [0, 0, 16, 16], "texture": "#cross"}
    m.write(f"models/block/{name}.json", {"ambientocclusion": False, "textures": {"particle": "#cross"}, "elements": [
        {"from": start, "to": end, "shade": False, "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True},
         "faces": {side: face for side in sides}}
        for start, end, sides in (([0.8, bottom, 8], [15.2, top, 8], ("north", "south")), ([8, bottom, 0.8], [8, top, 15.2], ("west", "east")))]})
    return f"{m.id}:block/{name}"


CROP_CROSS = low_cross("crop_cross", -1, 15)
PADDY_CROSS = low_cross("paddy_cross", -1, 16)


def crop(ident, pattern, stages, kind, parent=CROP_CROSS, slot="cross"):
    models = [m.model(f"{ident}_stage{i}", parent, {slot: m.texture(pattern.format(i), f"block/{ident}_stage{i}")}) for i in range(stages)]
    m.variants(ident, {f"stage={i}": {"model": x} for i, x in enumerate(models)})
    m.block(ident, kind, has_item=False)


for n in CROPS:
    crop(f"{n}_crop", "blocks/crops/" + n + "_stage{}.png", 4, "crop")
    m.item(f"{n}_seeds", f"items/seeds/{n}_seeds.png")
    m.item(n, f"items/produce/{n}.png")
crop("paddy_rice", "blocks/rice/paddy_rice_stage{}.png", 4, "paddy", parent=PADDY_CROSS)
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
    # in the world it reaches down to the farmland it grew on; the item stays a plain cube
    faces = {f: {"uv": [0, 0, 16, 16], "texture": "#top" if f == "up" else "#side"} for f in ("north", "south", "east", "west", "up", "down")}
    low = f"{m.id}:block/giant_{n}_grown"
    m.write(f"models/block/giant_{n}_grown.json", {"parent": "minecraft:block/block", "textures": {"side": side, "top": top, "particle": side},
                                                   # the part below is set in a hair, so it does not flicker against the side of a full block
                                                   "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces},
                                                                {"from": [0.02, -1, 0.02], "to": [15.98, 0, 15.98], "faces": {f: {**v, "uv": [0, 15, 16, 16]} for f, v in faces.items()}}]})
    m.variants(f"giant_{n}", {"": {"model": low}})
bed_side = m.texture("blocks/mushroom/bed_side.png", "block/mushroom_bed")
column("mushroom_bed", "mushroom_bed", bed_side, m.texture("blocks/mushroom/bed_top.png", "block/mushroom_bed_top"), bed_side)
for level in ("poor", "normal", "rich"):
    ident = f"{level}_farmland"
    models = [m.model(f"{ident}_{wet}", "minecraft:block/template_cube_bottom_top_indented",
                      {"side": "minecraft:block/dirt", "bottom": "minecraft:block/dirt",
                       "top": m.texture(f"blocks/soil/farmland_{level}_{wet}.png", f"block/{level}_{wet}_farmland")}) for wet in ("dry", "wet")]
    m.variants(ident, {f"moisture={i}": {"model": models[i == 7]} for i in range(8)})
    m.block(ident, "farmland", has_item=False)

# trellises are A-frames that join their neighbors. Models run north to south; the blockstates turn them.
post = m.texture("blocks/trellis/post.png", "block/trellis_post")


def box(start, end, texture, lean=0, uv=None):
    """A box, leaning about the ridge when lean is -22.5 (west leg) or 22.5 (east leg)."""
    face = {"texture": texture, **({"uv": uv} if uv else {})}
    out = {"from": start, "to": end, "faces": {f: face for f in ("north", "south", "east", "west", "up", "down")}}
    if lean:
        out["rotation"] = {"origin": [8, 16, 8], "axis": "z", "angle": lean}
    return out


def panels(z0, z1, trim=0):
    """Two lattice panels meeting at the ridge. The lattice's own margin is cut off, so neighbors touch.
    Where a corner or crossing lays two ridges over each other, trim keeps one a hair inside the other."""
    out = []
    for lean in (-22.5, 22.5):
        face = {"uv": [1.5 + z0 * 13 / 16, 1.5, 1.5 + z1 * 13 / 16, 14.5], "texture": "#t"}
        out.append({"from": [7.75, -2.4, z0], "to": [8.25, 16, z1], "rotation": {"origin": [8, 16, 8], "axis": "z", "angle": lean},
                    "faces": {"east": face, "west": face}})
    return out + [box([7, round(15 + trim, 2), z0], [9, round(16.5 - trim, 2), z1], "#p")]


def frame(name, elements, lattice=None):
    textures = {"p": post, "particle": lattice or post, **({"t": lattice} if lattice else {})}
    m.write(f"models/block/{name}.json", {"ambientocclusion": False, "textures": textures, "elements": elements})
    return f"{m.id}:block/{name}"


end_posts = [box([7.3, -2.4, 0.02], [8.7, 16, 1.4], "#p", lean) for lean in (-22.5, 22.5)] + [box([3.6, 5, 0.1], [12.4, 6.2, 1.2], "#p")]
END = frame("trellis_end", end_posts)
# rails under a trellis stacked on top, where its feet stand
TIE = frame("trellis_tie", [box([1, 14.8, 0], [2.4, 16, 16], "#p"), box([13.6, 14.8, 0], [15, 16, 16], "#p"), box([2.4, 14.9, 7.3], [13.6, 15.8, 8.7], "#p")])


def turned(model, y):
    return {"model": model, **({"y": y} if y else {})}


def trellis_parts(full, arm, side_arm, stage=None):
    """Multipart cases: a straight run (or a lone frame) is one A with posts at its open ends; corners and crossings join half frames."""
    def when(*cases):
        if stage is None:
            return {"OR": list(cases)}
        return {"AND": [{"stage": str(stage)}, {"OR": list(cases)}]}

    none = dict(north="false", south="false", east="false", west="false")
    parts = []
    for axis, sides, others, y in (("z", ("north", "south"), ("east", "west"), 0), ("x", ("east", "west"), ("north", "south"), 90)):
        off = {o: "false" for o in others}
        lone = {**none, "axis": axis}
        parts.append({"when": when(*[{**off, s: "true"} for s in sides], lone), "apply": turned(full, y)})
        for side, other, turn in ((sides[0], sides[1], y), (sides[1], sides[0], y + 180)):
            parts.append({"when": when({**off, side: "false", other: "true"}, lone), "apply": turned(END, turn)})
    for y, side in zip((0, 90, 180, 270), ("north", "east", "south", "west")):
        across = ("east", "west") if side in ("north", "south") else ("north", "south")
        half = side_arm if side in ("east", "west") else arm
        parts.append({"when": when(*[{side: "true", a: "true"} for a in across]), "apply": turned(half, y)})
    return parts


def tie_parts():
    return [{"when": {"up": "true", "axis": axis}, "apply": turned(TIE, y)} for axis, y in (("z", 0), ("x", 90))]


def trellis_frames(name, texture):
    return (frame(f"{name}_full", panels(0, 16), texture), frame(f"{name}_arm", panels(0, 8), texture),
            frame(f"{name}_arm_side", panels(0, 8, 0.02), texture))


lattice = m.texture("blocks/trellis/trellis.png", "block/trellis")
m.write("blockstates/trellis.json", {"multipart": trellis_parts(*trellis_frames("trellis", lattice)) + tie_parts()})
# the item is a lone frame with both ends
m.write("models/block/trellis_inventory.json", {"parent": "minecraft:block/block", "textures": {"p": post, "t": lattice, "particle": lattice},
        "elements": panels(0, 16) + end_posts + [box([7.3, -2.4, 14.6], [8.7, 16, 15.98], "#p", lean) for lean in (-22.5, 22.5)]})
m.block("trellis", "trellis", model=f"{m.id}:block/trellis_inventory")
for n in CLIMBERS:
    parts = []
    for i in range(4):
        texture = m.texture(f"blocks/trellis/{n}_stage{i}.png", f"block/{n}_trellis_stage{i}")
        parts += trellis_parts(*trellis_frames(f"{n}_trellis_stage{i}", texture), stage=i)
    m.write(f"blockstates/{n}_trellis.json", {"multipart": parts + tie_parts()})
    m.block(f"{n}_trellis", "trellis_crop", has_item=False)

SHARED = {f"heirloomorchards:block/{n}": m.texture(f"blocks/shared/{n}.png", f"block/{n}")
          for n in ("pomewood_planks", "stripped_pomewood_log", "nutwood_planks")}
for png in sorted((ART / "blocks/station").glob("*.png")):
    SHARED[f"heirloomfields:block/{png.stem}"] = m.texture(f"blocks/station/{png.name}", f"block/{png.stem}")


def station(ident, names, label=None, display=None):
    models = []
    for n in names:
        data = json.loads((ART / f"models/{n}.json").read_text(encoding="utf-8"))
        data["textures"] = {k: SHARED.get(v, v) for k, v in data["textures"].items()}
        # block/block gives the inventory its isometric view
        data = {"parent": "minecraft:block/block", **data, **({"display": display} if display else {})}
        m.write(f"models/block/{n}.json", data)
        models.append(f"{m.id}:block/{n}")
    m.variants(ident, {(f"stage={i}" if len(models) > 1 else ""): {"model": x} for i, x in enumerate(models)})
    m.block(ident, ident, model=models[0], label=label)


station("compost_bin", ["compost_bin_empty", "compost_bin_filling", "compost_bin_ready"])
# the heap of a filling bin rises by quarters; what is in it is drawn on top by the client
heap = json.loads((m.out / "models/block/compost_bin_filling.json").read_text(encoding="utf-8"))
fills = []
for level, top in enumerate((3, 5.5, 8, 10.5), 1):
    scraps = heap["elements"][-1]
    scraps["to"][1] = top
    for side in ("north", "south", "east", "west"):
        scraps["faces"][side]["uv"] = [0, 0, 12, top - 1]
    m.write(f"models/block/compost_bin_filling_{level}.json", heap)
    fills.append(f"{m.id}:block/compost_bin_filling_{level}")
(m.out / "models/block/compost_bin_filling.json").unlink()
m.variants("compost_bin", {"stage=0": {"model": f"{m.id}:block/compost_bin_empty"}, "stage=2": {"model": f"{m.id}:block/compost_bin_ready"},
                           **{f"stage=1,fill={i}": {"model": fills[max(i, 1) - 1]} for i in range(5)}})
# the case opens to the south, so the slot shows it from that side
# what a station or the case holds is drawn by the client, so their models are the empty ones
station("seed_display_case", ["seed_case_empty", "seed_case_empty"], display={"gui": {"rotation": [30, 45, 0], "scale": [0.625, 0.625, 0.625]}})
# taller than a block, so it is drawn smaller in the slot
station("scarecrow", ["scarecrow"], display={"gui": {"rotation": [30, 225, 0], "translation": [0, -2.8, 0], "scale": [0.45, 0.45, 0.45]}})
station("hand_mill", ["hand_mill"])
station("threshing_block", ["threshing_block_empty", "threshing_block_empty"])
station("mortar", ["mortar_empty", "mortar_empty"], "Mortar and Pestle")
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
# the item shows both halves side by side, centered on the slot
both = []
for part, shift in (("foot", 8), ("head", -8)):
    for e in json.loads((ART / f"models/blocks/breeding_bench_{part}.json").read_text(encoding="utf-8"))["elements"]:
        both.append({**e, "from": [e["from"][0] + shift, *e["from"][1:]], "to": [e["to"][0] + shift, *e["to"][1:]]})
m.write("models/block/breeding_bench_inventory.json", {"parent": "minecraft:block/block",
        "textures": {"atlas": atlas, "particle": atlas},
        "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, -1, 0], "scale": [0.39, 0.39, 0.39]}}, "elements": both})
m.block("breeding_bench", "bench", model=f"{m.id}:block/breeding_bench_inventory")
taken = {b["id"] for b in m.blocks} | set(m.items) | {"mortar_and_pestle"}  # flat drawings of blocks are not items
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
# our sound events are Minecraft's own, pitched: (vanilla event, pitch, volume) each, one picked at random
SOUNDS = {
    "hand_mill": ("Hand mill turns", [("block.grindstone.use", 0.65, 0.5)]),
    "mortar": ("Mortar grinds", [("block.stone.hit", 1.4, 0.9), ("block.gravel.step", 1.3, 0.9)]),
    "threshing_flail": ("Flail threshes", [("block.grass.break", 0.75, 0.8), ("block.crop.break", 0.7, 0.8)]),
    "scythe": ("Scythe sweeps", [("entity.player.attack.sweep", 1.25, 0.6)]),
    "watering_can_fill": ("Watering can fills", [("item.bucket.fill", 1.3, 0.7)]),
    "watering_can_pour": ("Watering can pours", [("item.bucket.empty", 1.5, 0.5)]),
    "soil_probe": ("Soil probe pokes", [("block.gravel.place", 1.5, 0.6)]),
    "spread_compost": ("Compost spreads", [("block.rooted_dirt.place", 0.9, 0.9), ("block.composter.fill", 0.8, 0.8)]),
}
m.write("sounds.json", {ident: {"subtitle": f"subtitles.{m.id}.{ident}", "sounds": [
    {"name": f"minecraft:{name}", "type": "event", "pitch": pitch, "volume": volume} for name, pitch, volume in picks]}
    for ident, (_, picks) in SOUNDS.items()})
m.lang.update({f"subtitles.{m.id}.{ident}": subtitle for ident, (subtitle, _) in SOUNDS.items()})
m.finish()
gen_data.generate()
gen_data.check_obtainable(m.items + [b["id"] for b in m.blocks if b["item"]])
gen_shapes.generate(m.blocks)
assert not check_zfight.main(), "models z-fight"

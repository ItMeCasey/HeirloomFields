"""Writes shapes.json: one box for each block model, in whole pixels, which the blocks outline and collide with.

A box is the model's average size, not everything it shows: many boxes on a block, or one stretched to every stray leaf or
handle, cost the game on each collision check. It comes from the model's elements and the opaque part of their textures, so
changing a model changes its shape. Run through gen_assets.py."""
import itertools
import json
import math

from modelgeo import ASSETS, alpha, load, resolve, turn

FLAT = 0.6


def samples(low, high):
    """Points along one side of an element, kept just inside it so a flush face does not spill into the next pixel."""
    if high - low < 0.04:
        return [(low + high) / 2]
    steps = max(1, math.ceil((high - low - 0.02) / 0.24))
    return [low + 0.01 + (high - low - 0.02) * i / steps for i in range(steps + 1)]


def cutout(element, textures, thin):
    """For a flat cutout element, a test for whether a point is between the first and last opaque texel of its row."""
    for side, face in element["faces"].items():
        if side not in (("west", "east"), ("down", "up"), ("north", "south"))[thin] or "uv" not in face:
            continue
        image = alpha(resolve(textures, face["texture"]))
        if image is None or image.getextrema()[0] > 0:
            return None
        # the texture's right and downward directions on each face, as (axis, whether they run toward larger coordinates)
        (ua, up), (va, vp) = {"north": ((0, False), (1, False)), "south": ((0, True), (1, False)),
                              "west": ((2, True), (1, False)), "east": ((2, False), (1, False)),
                              "up": ((0, True), (2, True)), "down": ((0, True), (2, False))}[side]
        u0, v0, u1, v1 = face["uv"]
        width, height = image.size
        rows = {}
        for row in range(height):
            columns = [x for x in range(width) if image.getpixel((x, row)) > 25]
            if columns:
                rows[row] = (columns[0] * 16 / width, (columns[-1] + 1) * 16 / width)

        def seen(point, ua=ua, up=up, va=va, vp=vp):
            lo, hi = element["from"], element["to"]
            s = (point[ua] - lo[ua]) / (hi[ua] - lo[ua])
            t = (point[va] - lo[va]) / (hi[va] - lo[va])
            u = u0 + (u1 - u0) * (s if up else 1 - s)
            v = v0 + (v1 - v0) * (t if vp else 1 - t)
            row = rows.get(min(height - 1, int(v * height / 16)))
            return row is not None and row[0] <= u <= row[1]

        return seen
    return None


def cells(model):
    """The pixels the model shows something in."""
    elements, textures = load(model)
    out = set()
    for e in elements:
        lo, hi = e["from"], e["to"]
        thin = min(range(3), key=lambda i: hi[i] - lo[i])
        seen = cutout(e, textures, thin) if hi[thin] - lo[thin] <= FLAT else None
        for point in itertools.product(*(samples(lo[i], hi[i]) for i in range(3))):
            if seen is None or seen(point):
                out.add(tuple(math.floor(c) for c in turn(list(point), e.get("rotation"))))
    return out


def average(occupied):
    """One box: as tall as what shows, and as wide and deep as its horizontal slices are on average, a fuller slice counting
    for more, so a thin handle or the tip of a leaning leg does not set the size."""
    slices = {}
    for cell in occupied:
        slices.setdefault(cell[1], []).append(cell)

    def mean(edge):
        return round(sum(edge(s) * len(s) for s in slices.values()) / len(occupied))

    return (mean(lambda s: min(c[0] for c in s)), min(slices), mean(lambda s: min(c[2] for c in s)),
            mean(lambda s: max(c[0] for c in s) + 1), max(slices) + 1, mean(lambda s: max(c[2] for c in s) + 1))


def models_of(block):
    data = json.loads((ASSETS / f"blockstates/{block}.json").read_text(encoding="utf-8"))
    applied = data["variants"].values() if "variants" in data else [p["apply"] for p in data["multipart"]]
    return sorted({a["model"] for a in applied})


def generate(content):
    out = {}
    for block in content:
        kind = block["type"]
        if kind in ("farmland", "mushroom_bed", "greenhouse_glass"):
            continue  # vanilla's farmland shape, or a full cube
        # paddy rice and mushrooms stand on full blocks, so what hangs below is buried; the rest hang into farmland's dip
        floor = 0 if kind in ("paddy", "mushroom") else -1
        for model in models_of(block["id"]):
            out[model] = average({c for c in cells(model) if c[1] >= floor})
    lines = ",\n".join(f' "{model}": {json.dumps(b, separators=(",", ":"))}' for model, b in sorted(out.items()))
    (ASSETS / "shapes.json").write_text("{\n" + lines + "\n}\n", encoding="utf-8")
    print(f"shapes: {len(out)} models, one box each")

"""Writes shapes.json: the boxes each block model shows, in whole pixels, which the blocks outline and collide with.

The boxes come from the model's elements and the opaque part of their textures, so changing a model changes its shape.
Run through gen_assets.py."""
import itertools
import json
import math

from modelgeo import ASSETS, alpha, load, resolve, turn

# empty pixels a joined box may hold (or a fifth of it): enough to close the gaps between slats, far too few to fill a bin
SLACK = 40
MOST = 14
FLAT = 0.6
# heights a leaning part is cut at. The lowest band is taller than a step (9.6), so nobody walks up a trellis leg by leg
BANDS = (10, 14)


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
    """The pixels the model shows something in: of its upright parts, and of each leaning part on its own."""
    elements, textures = load(model)
    upright, leaning = set(), []
    for e in elements:
        out = upright
        if e.get("rotation", {}).get("angle") and e["rotation"]["axis"] != "y":
            out = set()
            leaning.append(out)
        lo, hi = e["from"], e["to"]
        thin = min(range(3), key=lambda i: hi[i] - lo[i])
        seen = cutout(e, textures, thin) if hi[thin] - lo[thin] <= FLAT else None
        for point in itertools.product(*(samples(lo[i], hi[i]) for i in range(3))):
            if seen is None or seen(point):
                out.add(tuple(math.floor(c) for c in turn(list(point), e.get("rotation"))))
    return upright, leaning


def span(box):
    return set(itertools.product(*(range(box[i], box[i + 3]) for i in range(3))))


def hull(a, b):
    return tuple(min(a[i], b[i]) for i in range(3)) + tuple(max(a[i], b[i]) for i in range(3, 6))


def boxes(occupied):
    """Cuts the pixels into boxes, then joins boxes as long as that adds little empty space."""
    left, out = set(occupied), []
    for start in sorted(occupied, key=lambda c: (c[1], c[2], c[0])):
        if start not in left:
            continue
        box = [*start, *(c + 1 for c in start)]
        for axis in (0, 2, 1):
            while True:
                grown = [*box]
                grown[axis] = box[axis + 3]
                grown[axis + 3] = box[axis + 3] + 1
                if not span(grown) <= left:
                    break
                box[axis + 3] += 1
        left -= span(box)
        out.append(tuple(box))
    spans = {b: span(b) for b in out}
    covered = set(occupied)
    while len(out) > 1:
        best = None
        for a, b in itertools.combinations(out, 2):
            joined = hull(a, b)
            cells_in = span(joined)
            # how empty the joined box would be, counting what earlier joins already took in
            loose = len(cells_in - occupied) > max(SLACK, len(cells_in) // 5)
            score = (loose, len(cells_in - covered))
            if not best or score < best[0]:
                best = (score, joined)
        (loose, _), joined = best
        if loose and len(out) <= MOST:
            break
        spans[joined] = span(joined)
        covered |= spans[joined]
        out = [b for b in out if not spans[b] <= spans[joined]] + [joined]
    return sorted(out)


def shape(upright, leaning):
    """Upright parts as they are; a leaning part as one box for each band of its height."""
    out = boxes(upright) if upright else []
    for part in leaning:
        for band in {sum(c[1] >= edge for edge in BANDS) for c in part}:
            out += one({c for c in part if sum(c[1] >= edge for edge in BANDS) == band})
    # the two ridges of a frame and the like: boxes of one height and length that overlap across are one box
    while True:
        pair = next(((a, b) for a, b in itertools.combinations(out, 2)
                     if (a[1], a[2], a[4], a[5]) == (b[1], b[2], b[4], b[5]) and a[0] < b[3] and b[0] < a[3]), None)
        if not pair:
            break
        out = [b for b in out if b not in pair] + [hull(*pair)]
    inside = lambda a, b: a != b and hull(a, b) == b
    return sorted({a for a in out if not any(inside(a, b) for b in out)})


def one(occupied):
    """A plant's single box around everything it shows."""
    low = [min(c[i] for c in occupied) for i in range(3)]
    return [tuple(low) + tuple(max(c[i] for c in occupied) + 1 for i in range(3))]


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
        plant = kind in ("crop", "paddy", "mushroom")
        # paddy rice and mushrooms stand on full blocks, so what hangs below is buried; the rest hang into farmland's dip
        floor = 0 if kind in ("paddy", "mushroom") else -1
        for model in models_of(block["id"]):
            upright, leaning = cells(model)
            upright = {c for c in upright if c[1] >= floor}
            leaning = [{c for c in part if c[1] >= floor} for part in leaning]
            out[model] = one(upright.union(*leaning)) if plant else shape(upright, leaning)
    lines = ",\n".join(f' "{model}": {json.dumps(b, separators=(",", ":"))}' for model, b in sorted(out.items()))
    (ASSETS / "shapes.json").write_text("{\n" + lines + "\n}\n", encoding="utf-8")
    print(f"shapes: {len(out)} models, {sum(map(len, out.values()))} boxes")

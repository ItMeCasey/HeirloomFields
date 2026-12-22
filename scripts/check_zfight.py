"""Finds faces that lie in the same plane, face the same way, overlap and can be seen: the cause of z-fighting.

Every blockstate is checked with all the models it draws together, and every item model. python scripts/check_zfight.py
"""
import itertools
import json
import sys

from modelgeo import ASSETS, FACES, load, turn, turn_block

EPS = 0.004


def quads(model, y=0):
    """The faces a model draws, as (label, normal, corners, box index); and its boxes, for telling what is buried."""
    faces, solids = [], []
    for index, e in enumerate(load(model)[0]):
        lo, hi, rotation = e["from"], e["to"], e.get("rotation")

        def world(p, rotation=rotation):
            return turn_block(turn(p, rotation), y)

        if all(hi[i] - lo[i] > 0.5 for i in range(3)):
            solids.append((lo, hi, rotation, y))
        for side in e["faces"]:
            axis, sign = FACES[side]
            plane = hi[axis] if sign > 0 else lo[axis]
            a, b = (axis + 1) % 3, (axis + 2) % 3
            corners = []
            for u, v in ((lo[a], lo[b]), (hi[a], lo[b]), (hi[a], hi[b]), (lo[a], hi[b])):
                p = [0, 0, 0]
                p[axis], p[a], p[b] = plane, u, v
                corners.append(world(p))
            outward = [0, 0, 0]
            outward[axis] = plane + sign
            outward[a], outward[b] = lo[a], lo[b]
            normal = [q - c for q, c in zip(world(outward), corners[0])]
            length = sum(n * n for n in normal) ** 0.5
            faces.append((f"{model.split('/')[-1]}#{index} {side} {lo}-{hi}", [n / length for n in normal], corners, (model, y, index)))
    return faces, solids


def dot(a, b):
    return sum(x * y for x, y in zip(a, b))


def overlap(first, second, normal):
    """The part two coplanar quads share, clipped one by the other, as a polygon in the plane."""
    axis = max(range(3), key=lambda i: abs(normal[i]))
    flat = lambda quad: [(p[(axis + 1) % 3], p[(axis + 2) % 3]) for p in quad]
    area = lambda poly: sum(p[0] * q[1] - q[0] * p[1] for p, q in zip(poly, poly[1:] + poly[:1])) / 2
    subject, clip = flat(first), flat(second)
    if area(clip) < 0:
        clip.reverse()
    for a, b in zip(clip, clip[1:] + clip[:1]):
        inside = lambda p: (b[0] - a[0]) * (p[1] - a[1]) - (b[1] - a[1]) * (p[0] - a[0])
        out = []
        for p, q in zip(subject, subject[1:] + subject[:1]):
            s, t = inside(p), inside(q)
            if s >= 0:
                out.append(p)
            if (s >= 0) != (t >= 0):
                out.append((p[0] + (q[0] - p[0]) * s / (s - t), p[1] + (q[1] - p[1]) * s / (s - t)))
        subject = out
        if not subject:
            return 0, None
    size = abs(area(subject))
    if size < 0.01:
        return 0, None
    u, v = (sum(p[i] for p in subject) / len(subject) for i in range(2))
    point = [0, 0, 0]
    point[(axis + 1) % 3], point[(axis + 2) % 3] = u, v
    point[axis] = first[0][axis] + (dot(normal, first[0]) - dot(normal, [point[0], point[1], point[2]]) - normal[axis] * first[0][axis]) / normal[axis]
    return size, point


def buried(point, normal, solids):
    """Whether something solid sits right in front of this spot, so neither face can be seen."""
    probe = [p + n * 0.01 for p, n in zip(point, normal)]
    for lo, hi, rotation, y in solids:
        p = turn_block(probe, -y % 360)
        if rotation:
            p = turn(p, {**rotation, "angle": -rotation["angle"], "rescale": False})
        if all(lo[i] + EPS < p[i] < hi[i] - EPS for i in range(3)):
            return True
    return False


def check(faces, solids):
    hits = []
    for (name, n, quad, owner), (name2, n2, quad2, owner2) in itertools.combinations(faces, 2):
        if owner == owner2 or dot(n, n2) < 0.999 or abs(dot(n, quad[0]) - dot(n, quad2[0])) > EPS:
            continue
        size, point = overlap(quad, quad2, n)
        # a face flat on the ground is never seen from below
        if size and not buried(point, n, solids) and not (n[1] < -0.999 and point[1] <= 0):
            hits.append((name, name2, size))
    return hits


def drawn():
    """Every set of models that is on screen together: each blockstate state, then each item."""
    for path in sorted((ASSETS / "blockstates").glob("*.json")):
        data = json.loads(path.read_text(encoding="utf-8"))
        if "variants" in data:
            for key, v in data["variants"].items():
                yield f"{path.stem}[{key}]", [(v["model"], v.get("y", 0))]
            continue
        # a multipart block: try every way its parts can be on together
        names = ("north", "east", "south", "west", "up")
        stages = range(4) if "stage" in path.read_text(encoding="utf-8") else (None,)
        for stage, axis, *flags in itertools.product(stages, "xz", *[("false", "true")] * 5):
            state = {"stage": str(stage), "axis": axis, **dict(zip(names, flags))}
            yield (f"{path.stem}{state}", [(p["apply"]["model"], p["apply"].get("y", 0))
                                           for p in data["multipart"] if matches(p.get("when"), state)])
    for path in sorted((ASSETS / "items").glob("*.json")):
        model = json.loads(path.read_text(encoding="utf-8"))["model"]["model"]
        yield f"item {path.stem}", [(model, 0)]


def matches(when, state):
    if when is None:
        return True
    if "OR" in when:
        return any(matches(c, state) for c in when["OR"])
    if "AND" in when:
        return all(matches(c, state) for c in when["AND"])
    return all(state[k] in v.split("|") for k, v in when.items())


def main():
    cache, pairs, states = {}, {}, 0
    for name, models in drawn():
        key = tuple(models)
        states += 1
        if key not in cache:
            faces, solids = [], []
            for model, y in models:
                f, s = quads(model, y)
                faces += f
                solids += s
            cache[key] = check(faces, solids)
        for a, b, size in cache[key]:
            pairs.setdefault((a, b), (name, size))
    for (a, b), (name, size) in list(pairs.items())[:60]:
        print(f"  {name}: {a}  vs  {b}  ({size:.2f})")
    print(f"z-fight check: {states} states and items, {len(pairs)} overlapping pairs of faces")
    return 1 if pairs else 0


if __name__ == "__main__":
    sys.exit(main())

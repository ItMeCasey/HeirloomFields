"""Reads the generated block and item models back as geometry, for the shapes and the z-fight check."""
import json
import math
import zipfile
from functools import lru_cache
from pathlib import Path

from PIL import Image

from assetlib import JAR

ASSETS = Path(__file__).resolve().parent.parent / "common/src/main/resources/assets/heirloomfields"
FACES = {"down": (1, -1), "up": (1, 1), "north": (2, -1), "south": (2, 1), "west": (0, -1), "east": (0, 1)}


@lru_cache(maxsize=None)
def _jar():
    return zipfile.ZipFile(JAR)


def _split(ref):
    return ref.split(":", 1) if ":" in ref else ("minecraft", ref)


@lru_cache(maxsize=None)
def load(ref):
    """(elements, textures) of a model, following its parents."""
    namespace, path = _split(ref)
    if namespace == "heirloomfields":
        data = json.loads((ASSETS / f"models/{path}.json").read_text(encoding="utf-8"))
    else:
        data = json.loads(_jar().read(f"assets/minecraft/models/{path}.json"))
    elements, textures = load(data["parent"]) if "parent" in data and not data["parent"].endswith("generated") else ([], {})
    return data.get("elements", elements), {**textures, **data.get("textures", {})}


@lru_cache(maxsize=None)
def alpha(ref):
    """The alpha channel of one of our textures, or None for vanilla's (all the ones used are solid)."""
    namespace, path = _split(ref)
    if namespace != "heirloomfields":
        return None
    return Image.open(ASSETS / f"textures/{path}.png").convert("RGBA").getchannel("A")


def resolve(textures, key):
    while key.startswith("#"):
        key = textures[key[1:]]
    return key


def turn(point, rotation):
    """A point after an element's own rotation."""
    if not rotation:
        return point
    origin, axis, angle = rotation["origin"], "xyz".index(rotation["axis"]), math.radians(rotation["angle"])
    out = [point[i] - origin[i] for i in range(3)]
    a, b = (axis + 1) % 3, (axis + 2) % 3
    u, v = out[a], out[b]
    out[a], out[b] = u * math.cos(angle) - v * math.sin(angle), u * math.sin(angle) + v * math.cos(angle)
    if rotation.get("rescale"):
        scale = 1 / math.cos(angle)
        out[a] *= scale
        out[b] *= scale
    return [out[i] + origin[i] for i in range(3)]


def turn_block(point, degrees):
    """A point after a blockstate's y rotation: 90 takes north to east."""
    x, y, z = point
    for _ in range((degrees // 90) % 4):
        x, z = 16 - z, x
    return [x, y, z]

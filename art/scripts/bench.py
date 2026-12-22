"""The two-wide breeding bench (art/concepts/breeding_bench_2.png). python art/scripts/bench.py

Reuses the box painter and atlas baker from Heirloom Kitchen. The front faces north; "foot" is the half on the viewer's left."""
import sys
from pathlib import Path

ART = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ART.parent.parent / "HeirloomKitchen/art/scripts"))
import blocks as kit  # noqa: E402

kit.ART = ART
kit.MATERIALS.update({"wood": ((150, 96, 56), "plank"), "leg": ((112, 68, 40), "post"), "drawer": ((176, 120, 70), "plank"),
                      "gap": ((66, 42, 28), "speckle"), "soil": ((86, 58, 38), "cobble"), "leaf": ((112, 180, 62), "speckle"),
                      "paper": ((232, 218, 182), "speckle"), "ink": ((110, 92, 70), "speckle")})


def build():
    """Boxes across both halves, x running 0-32 from the viewer's left."""
    b = kit.box
    out = [b(0, 10.5, 0, 32, 12.5, 16, "wood"), b(2, 1.5, 2, 30, 10.5, 14, "gap"), b(2, 1, 1.6, 30, 1.8, 14.4, "leg")]
    for x in (0.8, 28.2):
        out += [b(x, 0, z, x + 3, 10.5, z + 3, "leg") for z in (0.8, 12.2)]
        out.append(b(x + 0.6, 2.4, 3.8, x + 2.4, 9.6, 12.2, "wood"))  # end panels
    out += [b(3.8, 1.8, 13.8, 28.2, 10.5, 14.6, "wood"), b(15.2, 1.8, 14.6, 16.8, 10.5, 15, "leg")]  # back
    width = (28.2 - 3.8) / 4
    for column in range(4):
        for row in range(3):
            x, y = 3.8 + column * width, 1.8 + row * 2.9
            out += [b(x + 0.25, y + 0.2, 1.2, x + width - 0.25, y + 2.7, 2, "drawer"),
                    b(x + 1.5, y + 1.15, 0.95, x + width - 1.5, y + 2.25, 1.2, "paper"),
                    b(x + 2.1, y + 1.5, 0.85, x + width - 2.1, y + 1.85, 0.95, "ink"),
                    b(x + width / 2 - 0.55, y + 0.45, 0.6, x + width / 2 + 0.55, y + 0.95, 1.2, "brass")]
    # the cloche over its seedling
    out += [b(3, 12.5, 5.5, 13, 13.6, 14.5, "leg"), b(4, 13.6, 6.5, 12, 14.4, 13.5, "soil"),
            b(7.6, 14.4, 9.6, 8.4, 17.6, 10.4, "green"), b(5.6, 16.6, 9.2, 7.6, 17.3, 10.8, "leaf"),
            b(8.4, 17.2, 9.2, 10.4, 17.9, 10.8, "leaf"),
            b(7.2, 22.3, 9.2, 8.8, 23.5, 10.8, "brass")]
    # a round glass bell: eight-sided walls stepping in to a domed top
    for r, k, y0, y1 in ((4, 3, 13.6, 19.6), (3, 2, 19.6, 21.2), (2, 1.2, 21.2, 22.0)):
        out += [b(8 - k, y0, 10 - r, 8 + k, y1, 10 - r + 0.25, "glass"), b(8 - k, y0, 10 + r - 0.25, 8 + k, y1, 10 + r, "glass"),
                b(8 - r, y0, 10 - k, 8 - r + 0.25, y1, 10 + k, "glass"), b(8 + r - 0.25, y0, 10 - k, 8 + r, y1, 10 + k, "glass")]
    out.append(b(6.8, 22.0, 8.8, 9.2, 22.3, 11.2, "glass"))
    # magnifying glass: a round steel rim, its lens and a handle
    out += [b(16.8, 12.5, 3.4, 19.8, 13.4, 4.3, "steel"), b(16.8, 12.5, 8.7, 19.8, 13.4, 9.6, "steel"),
            b(15.2, 12.5, 5, 16.1, 13.4, 8, "steel"), b(20.5, 12.5, 5, 21.4, 13.4, 8, "steel"),
            b(16.1, 12.5, 4.3, 17, 13.4, 5.2, "steel"), b(19.6, 12.5, 4.3, 20.5, 13.4, 5.2, "steel"),
            b(16.1, 12.5, 7.8, 17, 13.4, 8.7, "steel"), b(19.6, 12.5, 7.8, 20.5, 13.4, 8.7, "steel"),
            b(16.1, 12.55, 5, 20.5, 12.9, 8, "glass"), b(17, 12.56, 4.3, 19.6, 12.89, 8.7, "glass"),
            b(20.2, 12.5, 2.6, 21.6, 13.3, 4.2, "leg"), b(21.2, 12.5, 1.4, 22.6, 13.3, 3, "leg")]
    # seed packets with a sprout on each, and the notebook
    for x, z in ((22, 9.5), (26.5, 8)):
        out += [b(x, 12.5, z, x + 3.6, 12.9, z + 4.6, "paper"), b(x + 1.2, 12.9, z + 1.6, x + 2.4, 13.1, z + 2.9, "leaf")]
    out.append(b(23.5, 12.5, 1.5, 30.5, 13.5, 6.5, "paper"))
    out += [b(24.3, 13.5, z, x1, 13.62, z + 0.45, "ink") for z, x1 in ((2.4, 29.6), (3.7, 28.4), (5, 29.2))]
    return out


def half(elements, start):
    """The part between start and start+16, turned into block space (viewer's left is +x)."""
    out = []
    for e in elements:
        x0, x1 = max(e["from"][0], start), min(e["to"][0], start + 16)
        if x1 - x0 > 1e-6:
            out.append(kit.box(start + 16 - x1, e["from"][1], e["from"][2], start + 16 - x0, e["to"][1], e["to"][2], e["material"]))
    return out


def main():
    (ART / "models/blocks").mkdir(parents=True, exist_ok=True)
    elements = build()
    kit.bake("breeding_bench", {f"breeding_bench_{name}": kit.settle(half(elements, start)) for name, start in (("foot", 0), ("head", 16))})
    for model in (ART / "models/blocks").glob("breeding_bench_*.json"):
        model.write_text(model.read_text(encoding="utf-8").replace("heirloomkitchen:block/", "heirloomfields:block/"), encoding="utf-8")


if __name__ == "__main__":
    main()

"""Shiitake's growth stages and the trellis post texture. Run from art/: python scripts/shiitake.py"""
import random
from collections import Counter

from PIL import Image, ImageDraw


def c(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def shiitake(caps):
    """Standing mushrooms, every stem running down to the bottom row so it meets the ground."""
    im = Image.new("RGBA", (32, 32))
    d = ImageDraw.Draw(im)
    for x, top, w, stem in caps:  # center, top of the cap, half width, half stem
        h = max(3, round(w * .95))
        rim = top + h
        d.rectangle([x - stem - 1, rim, x + stem + 1, 31], fill=c("2a160c"))
        d.rectangle([x - stem, rim, x + stem, 31], fill=c("e8d4a8"))
        d.line([(x + stem, rim), (x + stem, 31)], fill=c("b89868"))
        d.chord([x - w, top, x + w, top + 2 * h], 180, 360, fill=c("7a4828"), outline=c("2a160c"))
        d.line([(x - w + 1, rim), (x + w - 1, rim)], fill=c("c8a878"))
        d.line([(x - w + 1, rim + 1), (x + w - 1, rim + 1)], fill=c("2a160c"))
        d.line([(x - w // 2, top + 2), (x + w // 4, top + 1)], fill=c("a86c40"))
        for i, j in ((-w // 2, h // 2 + 1), (w // 3, h // 2), (0, h // 3), (w // 2, h - 2), (-w + 3, h - 1)):
            if w > 3:
                d.point((x + i, top + j), fill=c("d8b888"))
    return im


STAGES = (((10, 24, 3, 1), (20, 26, 3, 0)),
          ((21, 21, 5, 1), (9, 18, 7, 1), (17, 26, 3, 0)),
          ((23, 15, 7, 1), (10, 6, 9, 2), (17, 23, 5, 1)))
for i, caps in enumerate(STAGES):
    shiitake(caps).save(f"blocks/mushroom/shiitake_stage{i}.png")

# the post's wood: the lattice's own colors
lattice = Image.open("blocks/trellis/trellis.png").convert("RGBA")
colors = [color for color, _ in Counter(p for p in lattice.get_flattened_data() if p[3] == 255).most_common(4)]
r = random.Random(5)
post = Image.new("RGBA", (32, 32))
post.putdata([r.choice(colors) for _ in range(32 * 32)])
post.save("blocks/trellis/post.png")

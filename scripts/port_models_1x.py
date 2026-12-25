"""What 1.20.1 to 26.2 draw differently: they have no indented cube template, so farmland uses their farmland model."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MODELS = "assets/heirloomfields/models/block"


def main():
    for version in ("1.20.1", "1.21.1", "26.1.2", "26.2"):
        out = ROOT / f"version-{version}/src/main/resources/{MODELS}"
        out.mkdir(parents=True, exist_ok=True)
        for model in (ROOT / f"common/src/main/resources/{MODELS}").glob("*.json"):
            data = json.loads(model.read_text(encoding="utf-8"))
            if data.get("parent") != "minecraft:block/template_cube_bottom_top_indented":
                continue
            textures = data["textures"]
            flat = {"parent": "minecraft:block/template_farmland",
                    "textures": {"dirt": textures["side"], "top": textures["top"]}}
            (out / model.name).write_text(json.dumps(flat, indent=2) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()

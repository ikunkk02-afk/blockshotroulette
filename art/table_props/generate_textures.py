"""Regenerate tabletop prop atlases from their editable Blockbench UV layouts."""

import argparse
import json
import random
from pathlib import Path

from PIL import Image, ImageDraw


BATCHES = {
    1: ("item_spyglass", "item_milk_bucket"),
    2: ("item_handsaw", "item_chains"),
}
ASSETS = tuple(name for batch in BATCHES.values() for name in batch)
FACES = ("north", "south", "east", "west", "up", "down")
ROOT = Path(__file__).resolve().parents[2]
TEXTURES = ROOT / "src/main/resources/assets/blockshotroulette/textures/item"
PALETTE = {
    "brass": ((153, 116, 65), (180, 108, 58)),
    "copper": ((106, 72, 48), (146, 88, 56)),
    "leather": ((77, 57, 47), (106, 69, 49)),
    "lens": ((46, 101, 104), (76, 143, 139)),
    "rubber": ((50, 51, 49), (74, 65, 54)),
    "steel": ((116, 127, 125), (144, 130, 105)),
    "iron": ((78, 86, 83), (104, 92, 73)),
    "milk": ((224, 215, 185), (235, 223, 193)),
    "label": ((153, 162, 144), (196, 187, 151)),
    "glint": ((233, 229, 186), (255, 244, 205)),
    "netherite": ((78, 67, 84), (111, 85, 98)),
    "tooth": ((151, 140, 150), (188, 149, 146)),
    "crimson": ((116, 58, 68), (154, 74, 79)),
    "shackle": ((133, 143, 140), (163, 151, 121)),
}


def shade(color, amount):
    return tuple(max(0, min(255, channel + amount)) for channel in color)


def paint_face(material, side, width, height, rng):
    base, accent = PALETTE[material]
    face = Image.new("RGB", (width, height))
    data = face.load()
    facing_light = 12 if side == "up" else -10 if side == "down" else 0
    for y in range(height):
        for x in range(width):
            worn = rng.randrange(11) == 0
            jitter = rng.choice((-10, -6, -3, -1, 0, 2, 4, 6))
            if material in ("milk", "glint"):
                jitter //= 2
            edge = 0
            if width >= 3:
                edge += 8 if x == 0 else -7 if x == width - 1 else 0
            if height >= 3:
                edge += 9 if y == 0 else -7 if y == height - 1 else 0
            if material == "leather" and (x + 2 * y) % 7 == 0:
                edge -= 9
            source = accent if worn else base
            data[x, y] = shade(source, facing_light + jitter + edge)

    draw = ImageDraw.Draw(face)
    if material == "lens" and side in ("north", "south") and min(width, height) >= 3:
        draw.rectangle((0, 0, width - 1, height - 1), outline=(35, 76, 80))
        draw.line((1, height - 2, width - 2, height - 2), fill=(57, 121, 121))
        draw.point((1, 1), fill=(174, 217, 195))
        if width > 3:
            draw.point((2, 1), fill=(104, 169, 159))
    if material == "milk" and side == "up" and min(width, height) >= 4:
        draw.line((1, 1, width - 2, 1), fill=(245, 232, 200))
        draw.line((1, height - 2, width - 2, height - 2), fill=(186, 182, 163))
        draw.point((2, 2), fill=(246, 236, 208))
    if material == "label" and side in ("north", "south") and min(width, height) >= 3:
        x = width // 2
        draw.line((x, 0, x, height - 1), fill=(221, 216, 184))
        draw.line((max(0, x - 1), 1, min(width - 1, x + 1), 1), fill=(225, 221, 190))
    if material == "glint":
        draw.point((width // 2, height // 2), fill=(255, 244, 205))
    if material == "netherite" and side in ("east", "west") and width >= 4 and height >= 3:
        draw.line((0, height - 1, width - 1, height - 1), fill=(131, 117, 137))
    if material == "crimson" and height >= 4:
        for y in range(2, height - 1, 2):
            draw.line((0, y, width - 1, y), fill=shade(base, -8))
    return face


def padded_patch(patch):
    w, h = patch.size
    result = Image.new("RGB", (w + 2, h + 2))
    result.paste(patch, (1, 1))
    for y in range(h + 2):
        for x in range(w + 2):
            if x in (0, w + 1) or y in (0, h + 1):
                source = (min(w - 1, max(0, x - 1)), min(h - 1, max(0, y - 1)))
                result.putpixel((x, y), patch.getpixel(source))
    return result


def render_atlas(project):
    size = project["resolution"]["width"], project["resolution"]["height"]
    atlas = Image.new("RGBA", size)
    occupied = Image.new("1", size)
    for index, cube in enumerate(project["elements"]):
        if cube["type"] != "cube":
            continue
        material = cube["name"].split("_", 1)[0]
        for side, face in cube["faces"].items():
            x0, y0, x1, y1 = face["uv"]
            bounds = (x0 - 1, y0 - 1, x1 + 1, y1 + 1)
            assert 0 <= bounds[0] < bounds[2] <= size[0], (cube["name"], side, bounds)
            assert 0 <= bounds[1] < bounds[3] <= size[1], (cube["name"], side, bounds)
            if occupied.crop(bounds).getbbox():
                raise ValueError(f"Overlapping UV gutter on {cube['name']}/{side}")
            occupied.paste(1, bounds)
            rng = random.Random(19073 + index * 151 + FACES.index(side) * 7919)
            patch = paint_face(material, side, x1 - x0, y1 - y0, rng)
            atlas.paste(padded_patch(patch), bounds[:2])
    return atlas


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("asset", choices=ASSETS, nargs="?")
    parser.add_argument("--batch", type=int, choices=BATCHES, default=1)
    parser.add_argument("--output-dir", type=Path, default=TEXTURES)
    args = parser.parse_args()
    args.output_dir.mkdir(parents=True, exist_ok=True)
    for name in (args.asset,) if args.asset else BATCHES[args.batch]:
        project_file = ROOT / "art" / name / f"{name}.bbmodel"
        project = json.loads(project_file.read_text(encoding="utf-8"))
        output = args.output_dir / f"{name}.png"
        render_atlas(project).save(output, optimize=True)
        print(output)


if __name__ == "__main__":
    main()

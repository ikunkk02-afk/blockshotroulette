"""
Generates an authentic Buckshot Roulette 3D General Release of Liability signing unit:
- geo/waiver.geo.json: Heavy industrial steel signing clamp + top green-phosphor digital readout bezel
  + hinged mechanical stamp/punch arm + 3D [CLR] & [ENTER] tactile keys + aged thermal paper sheet
  + blood-red wax/ink confirmation seal.
- textures/item/waiver.png (128x128): Crisp pixel-art aged paper, signature box, digital LCD bezel,
  weathered dark steel clamps, tactile keys, and crimson stamp seal.
- animations/waiver.animation.json: Smooth slide_to_player, subtle signing_idle, visceral mechanical
  stamp_confirm slam, and Dealer slide_to_boss snatch.
"""
import json
import os
import random
from PIL import Image, ImageDraw

OUT_GEO = "src/main/resources/assets/blockshotroulette/geo/waiver.geo.json"
OUT_TEX = "src/main/resources/assets/blockshotroulette/textures/item/waiver.png"
OUT_ANIM = "src/main/resources/assets/blockshotroulette/animations/waiver.animation.json"

TEX_W = 128
TEX_H = 128

# Signature bitmap region inside waiver.png (40 x 14 px -> 560 bits = 140 hex chars, fits <=256 packet limit!)
# Paper top UV spans [4..60, 4..58] (width=56, height=54) for paper size X=[-5.6..5.6] (11.2), Z=[-5.4..5.4] (10.8)
# -> exact 5 texels per model pixel!
# Signature box on paper: model X in [-4.0 .. +4.0] (8.0 px -> 40 texels), model Z in [+1.6 .. +4.4] (2.8 px -> 14 texels)
# u = 4 + (X + 5.6) * 5 -> for X=-4.0: u = 4 + 1.6*5 = 12 .. 52
# v = 4 + (Z + 5.4) * 5 -> for Z=+1.6: v = 4 + 7.0*5 = 39 .. 53
SIG_U = 12
SIG_V = 39
SIG_W = 40
SIG_H = 14


def face_uv(u, v, w, h):
    return {"uv": [u, v], "uv_size": [w, h]}


def box_all(origin, size, uv_side, uv_top=None, uv_bottom=None, uv_front=None, rotation=None, pivot=None):
    if uv_top is None:
        uv_top = uv_side
    if uv_bottom is None:
        uv_bottom = uv_side
    if uv_front is None:
        uv_front = uv_side
    cube = {
        "origin": origin,
        "size": size,
        "uv": {
            "north": face_uv(*uv_front),
            "south": face_uv(*uv_front),
            "east": face_uv(*uv_side),
            "west": face_uv(*uv_side),
            "up": face_uv(uv_top[0] + uv_top[2], uv_top[1] + uv_top[3], -uv_top[2], -uv_top[3]),
            "down": face_uv(uv_bottom[0] + uv_bottom[2], uv_bottom[1] + uv_bottom[3], -uv_bottom[2], -uv_bottom[3]),
        },
    }
    if rotation is not None:
        cube["rotation"] = rotation
    if pivot is not None:
        cube["pivot"] = pivot
    return cube


def build_texture():
    rng = random.Random(1337)
    img = Image.new("RGBA", (TEX_W, TEX_H), (0, 0, 0, 0))
    px = img.load()
    draw = ImageDraw.Draw(img)

    # 1. [4..60, 4..58] Aged yellowed thermal waiver paper (56 x 54)
    for y in range(4, 58):
        for x in range(4, 60):
            dx = (x - 32) / 28.0
            dy = (y - 31) / 27.0
            edge = max(0.84, 1.0 - 0.14 * (dx * dx + dy * dy))
            n = rng.randint(-5, 5)
            r = int(min(242, max(165, (218 + n) * edge)))
            g = int(min(228, max(150, (203 + n) * edge)))
            b = int(min(195, max(118, (168 + n) * edge)))
            px[x, y] = (r, g, b, 255)

    # Outer thin dark ink border on paper
    draw.rectangle([6, 6, 57, 55], outline=(62, 48, 36, 255), width=1)
    # Dark header banner on paper [8..55, 8..15]
    draw.rectangle([8, 8, 55, 15], fill=(32, 25, 21, 255))
    # Subtle printed clause lines [10..53, 18..26]
    for ly, lw in [(19, 42), (22, 38), (25, 44)]:
        draw.line([10, ly, 10 + lw, ly], fill=(92, 76, 58, 180), width=1)
    # Challenger name slot underline [10..53, 34]
    draw.rectangle([9, 29, 54, 35], fill=(204, 190, 156, 255), outline=(112, 92, 70, 255), width=1)

    # Signature pad box [SIG_U-1 .. SIG_U+SIG_W, SIG_V-1 .. SIG_V+SIG_H] = [11..52, 38..53]
    draw.rectangle([SIG_U - 1, SIG_V - 1, SIG_U + SIG_W, SIG_V + SIG_H], fill=(236, 226, 198, 255), outline=(74, 54, 40, 255), width=1)
    # Subtle baseline inside signature box
    draw.line([SIG_U + 5, SIG_V + SIG_H - 3, SIG_U + SIG_W - 2, SIG_V + SIG_H - 3], fill=(150, 128, 102, 255), width=1)
    # Tiny crimson 'x' mark at left of signature line
    px[SIG_U + 2, SIG_V + SIG_H - 5] = (140, 36, 36, 255)
    px[SIG_U + 3, SIG_V + SIG_H - 4] = (140, 36, 36, 255)
    px[SIG_U + 2, SIG_V + SIG_H - 3] = (140, 36, 36, 255)

    # 2. [64..124, 4..52] Heavy dark industrial gunmetal / rusted clipboard base
    for y in range(4, 52):
        for x in range(64, 124):
            n = rng.randint(-6, 6)
            rust = 9 if rng.random() < 0.09 else 0
            r = max(18, min(85, 36 + n + rust))
            g = max(18, min(80, 37 + n + rust // 2))
            b = max(20, min(85, 40 + n))
            px[x, y] = (r, g, b, 255)
    draw.rectangle([64, 4, 123, 51], outline=(18, 20, 22, 255), width=2)
    # Corner rivets
    for rx, ry in [(68, 8), (118, 8), (68, 46), (118, 46)]:
        draw.rectangle([rx, ry, rx + 2, ry + 2], fill=(96, 86, 66, 255))

    # 3. [64..124, 56..76] Glowing green-phosphor digital typewriter LCD screen
    draw.rectangle([64, 56, 123, 75], fill=(16, 22, 18, 255), outline=(8, 12, 10, 255), width=2)
    for y in range(59, 73):
        scan = 0.80 if (y % 2 == 0) else 1.0
        for x in range(67, 121):
            px[x, y] = (int(12 * scan), int(48 * scan), int(24 * scan), 255)
    draw.rectangle([67, 59, 120, 72], outline=(52, 198, 102, 255), width=1)

    # 4. [64..92, 80..98] Tactile [CLR] dark-slate keycap
    draw.rectangle([64, 80, 91, 97], fill=(54, 58, 62, 255), outline=(24, 26, 28, 255), width=2)
    draw.rectangle([67, 83, 88, 94], fill=(68, 72, 76, 255))

    # 5. [96..124, 80..98] Tactile [ENTER / STAMP] industrial blood-red / brass trigger keycap
    draw.rectangle([96, 80, 123, 97], fill=(118, 26, 28, 255), outline=(38, 12, 12, 255), width=2)
    draw.rectangle([99, 83, 120, 94], fill=(156, 38, 38, 255), outline=(198, 152, 82, 255), width=1)

    # 6. [4..36, 64..96] Crimson blood-ink / skull confirmation stamp seal (32 x 32)
    cx, cy = 20, 80
    for y in range(64, 96):
        for x in range(4, 36):
            dx = x - cx
            dy = y - cy
            dist2 = dx * dx + dy * dy
            if 108 <= dist2 <= 165 or 48 <= dist2 <= 68:
                if rng.random() > 0.08:
                    px[x, y] = (152, 22, 26, 235)
            elif dist2 < 40 and (abs(dx) <= 2 or abs(dy) <= 2):
                px[x, y] = (158, 24, 28, 230)

    # 7. [40..60, 64..96] Brass / steel stamp head & clamp metal
    for y in range(64, 96):
        for x in range(40, 60):
            n = rng.randint(-5, 5)
            px[x, y] = (122 + n, 98 + n, 56 + n, 255)
    draw.rectangle([40, 64, 59, 95], outline=(48, 38, 22, 255), width=1)

    os.makedirs(os.path.dirname(OUT_TEX), exist_ok=True)
    img.save(OUT_TEX)


def build_geo():
    uv_paper_top = (4, 4, 56, 54)
    uv_steel = (64, 4, 60, 48)
    uv_lcd = (64, 56, 60, 20)
    uv_key_clr = (64, 80, 28, 18)
    uv_key_enter = (96, 80, 28, 18)
    uv_stamp = (4, 64, 32, 32)
    uv_brass = (40, 64, 20, 32)

    bones = [
        {"name": "root", "pivot": [0, 0, 0]},
        {
            "name": "machine_base",
            "parent": "root",
            "pivot": [0, 0, 0],
            "cubes": [
                # Heavy steel clipboard backing plate (Y=0.02..0.55 avoids felt z-fighting)
                box_all([-7.0, 0.02, -8.5], [14.0, 0.53, 17.0], uv_side=uv_steel),
                # Top digital typewriter readout housing (Z = -8.3 .. -5.6, Y = 0.56..1.50)
                box_all([-6.6, 0.56, -8.3], [13.2, 0.94, 2.7], uv_side=uv_steel, uv_top=uv_lcd, uv_front=uv_steel),
                # Bottom bezel guard rail (Y = 0.56..0.90)
                box_all([-6.8, 0.56, 5.5], [13.6, 0.34, 2.8], uv_side=uv_steel),
            ],
        },
        {
            "name": "clamp_left",
            "parent": "root",
            "pivot": [-6.25, 0.6, 0.0],
            "cubes": [
                box_all([-6.85, 0.56, -4.8], [1.15, 0.50, 9.6], uv_side=uv_brass),
            ],
        },
        {
            "name": "clamp_right",
            "parent": "root",
            "pivot": [6.25, 0.6, 0.0],
            "cubes": [
                box_all([5.70, 0.56, -4.8], [1.15, 0.50, 9.6], uv_side=uv_brass),
            ],
        },
        {
            "name": "paper_sheet",
            "parent": "root",
            "pivot": [0, 0.56, 0],
            "cubes": [
                box_all([-5.6, 0.56, -5.4], [11.2, 0.26, 10.8], uv_side=uv_paper_top, uv_top=uv_paper_top),
            ],
        },
        {
            "name": "key_clear",
            "parent": "root",
            "pivot": [4.1, 0.91, 6.9],
            "cubes": [
                # Strictly above Y=0.90 bezel so zero z-fighting!
                box_all([2.3, 0.91, 5.8], [3.6, 0.44, 2.2], uv_side=uv_key_clr, uv_top=uv_key_clr),
            ],
        },
        {
            "name": "key_enter",
            "parent": "root",
            "pivot": [-2.2, 0.91, 6.9],
            "cubes": [
                box_all([-5.9, 0.91, 5.8], [7.4, 0.49, 2.2], uv_side=uv_key_enter, uv_top=uv_key_enter),
            ],
        },
        {
            "name": "stamp_arm",
            "parent": "root",
            "pivot": [0.0, 1.54, -5.6],
            "cubes": [
                # Twin steel lever arms + brass cylindrical stamp head cleanly above Y=1.50 LCD housing
                box_all([-3.8, 1.52, -5.6], [0.7, 0.50, 4.6], uv_side=uv_steel),
                box_all([3.1, 1.52, -5.6], [0.7, 0.50, 4.6], uv_side=uv_steel),
                box_all([-3.8, 1.48, -1.0], [7.6, 0.62, 1.1], uv_side=uv_brass),
                box_all([-4.4, 1.08, -1.4], [2.4, 0.42, 1.9], uv_side=uv_brass),
            ],
        },
        {
            "name": "stamp_mark",
            "parent": "root",
            "pivot": [-3.2, 0.60, 2.8],
            "cubes": [
                # Hidden inside paper at Y=0.58..0.60 until stamp_confirm raises it +0.25px to Y=0.83..0.85!
                box_all([-4.5, 0.58, 1.5], [2.6, 0.02, 2.6], uv_side=uv_stamp, uv_top=uv_stamp),
            ],
        },
    ]

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": "geometry.waiver",
                    "texture_width": TEX_W,
                    "texture_height": TEX_H,
                    "visible_bounds_width": 4,
                    "visible_bounds_height": 2,
                    "visible_bounds_offset": [0, 0.25, 0],
                },
                "bones": bones,
            }
        ],
    }

    os.makedirs(os.path.dirname(OUT_GEO), exist_ok=True)
    with open(OUT_GEO, "w", encoding="utf-8") as f:
        json.dump(geo, f, indent=2)


def build_anim():
    # Entity spawns at table center (tableX+0.5, tableY+0.95, tableZ+0.5) facing North (YRot=180)
    # Z=-11 is North (Dealer side), Z=+10.4 is right in front of South player!
    anim = {
        "format_version": "1.8.0",
        "animations": {
            "slide_to_player": {
                "loop": "hold_on_last_frame",
                "animation_length": 0.85,
                "bones": {
                    "root": {
                        "position": {
                            "0.0": [0, 0.6, -12.0],
                            "0.15": [-0.3, 0.25, -7.5],
                            "0.42": [-0.15, 0.05, 4.8],
                            "0.68": [0, 0, 10.85],
                            "0.85": [0, 0, 10.4],
                        },
                        "rotation": {
                            "0.0": [-4.0, 5.5, 1.2],
                            "0.25": [-1.5, 2.2, 0.4],
                            "0.68": [0, -0.5, 0],
                            "0.85": [0, 0, 0],
                        },
                    },
                    "stamp_arm": {
                        "rotation": {
                            "0.0": [-38, 0, 0],
                            "0.65": [-42, 0, 0],
                            "0.85": [-35, 0, 0],
                        }
                    },
                    "stamp_mark": {"position": {"0.0": [0, 0, 0], "0.85": [0, 0, 0]}},
                },
                "sound_effects": {"0.08": {"effect": "paper_slide"}},
            },
            "signing_idle": {
                "loop": True,
                "animation_length": 1.6,
                "bones": {
                    "root": {
                        "position": {"0.0": [0, 0, 10.4], "1.6": [0, 0, 10.4]},
                        "rotation": {"0.0": [0, 0, 0], "1.6": [0, 0, 0]},
                    },
                    "stamp_arm": {
                        "rotation": {
                            "0.0": [-35, 0, 0],
                            "0.8": [-33.5, 0, 0],
                            "1.6": [-35, 0, 0],
                        }
                    },
                    "stamp_mark": {"position": {"0.0": [0, 0, 0], "1.6": [0, 0, 0]}},
                },
            },
            "stamp_confirm": {
                "loop": "hold_on_last_frame",
                "animation_length": 0.65,
                "bones": {
                    "root": {
                        "position": {
                            "0.0": [0, 0, 10.4],
                            "0.10": [0, 0, 10.4],
                            "0.14": [0, -0.06, 10.58],
                            "0.22": [0, 0.03, 10.34],
                            "0.35": [0, 0, 10.4],
                            "0.65": [0, 0, 10.4],
                        },
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.14": [0.8, -0.7, 0.3],
                            "0.26": [-0.3, 0.3, 0],
                            "0.40": [0, 0, 0],
                            "0.65": [0, 0, 0],
                        },
                    },
                    "key_enter": {
                        "position": {
                            "0.0": [0, 0, 0],
                            "0.06": [0, -0.32, 0],
                            "0.22": [0, -0.32, 0],
                            "0.36": [0, 0, 0],
                        }
                    },
                    "stamp_arm": {
                        "rotation": {
                            "0.0": [-35, 0, 0],
                            "0.06": [-46, 0, 0],
                            "0.12": [8, 0, 0],
                            "0.24": [8, 0, 0],
                            "0.44": [-40, 0, 0],
                            "0.65": [-35, 0, 0],
                        }
                    },
                    "clamp_left": {
                        "position": {
                            "0.0": [0, 0, 0],
                            "0.42": [0, 0, 0],
                            "0.58": [-0.55, 0.15, 0],
                            "0.65": [-0.55, 0.15, 0],
                        }
                    },
                    "clamp_right": {
                        "position": {
                            "0.0": [0, 0, 0],
                            "0.42": [0, 0, 0],
                            "0.58": [0.55, 0.15, 0],
                            "0.65": [0.55, 0.15, 0],
                        }
                    },
                    "stamp_mark": {
                        "position": {
                            "0.0": [0, 0, 0],
                            "0.11": [0, 0, 0],
                            "0.12": [0, 0.25, 0],
                            "0.65": [0, 0.25, 0],
                        }
                    },
                },
                "sound_effects": {"0.11": {"effect": "waiver_stamp"}},
            },
            "slide_to_boss": {
                "loop": "hold_on_last_frame",
                "animation_length": 0.70,
                "bones": {
                    "root": {
                        "position": {
                            "0.0": [0, 0, 10.4],
                            "0.08": [0, 0.08, 9.8],
                            "0.28": [0.25, 0.20, 1.5],
                            "0.52": [0.15, 0.45, -9.2],
                            "0.70": [0, 0.65, -13.5],
                        },
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.22": [1.8, -2.5, 0.4],
                            "0.52": [-3.5, 4.0, 1.1],
                            "0.70": [-6.0, 5.5, 1.8],
                        },
                    },
                    "stamp_arm": {"rotation": {"0.0": [-35, 0, 0], "0.70": [-35, 0, 0]}},
                    "clamp_left": {"position": {"0.0": [-0.55, 0.15, 0], "0.70": [-0.55, 0.15, 0]}},
                    "clamp_right": {"position": {"0.0": [0.55, 0.15, 0], "0.70": [0.55, 0.15, 0]}},
                    "stamp_mark": {"position": {"0.0": [0, 0.25, 0], "0.70": [0, 0.25, 0]}},
                },
                "sound_effects": {"0.05": {"effect": "paper_slide"}},
            },
        },
    }

    os.makedirs(os.path.dirname(OUT_ANIM), exist_ok=True)
    with open(OUT_ANIM, "w", encoding="utf-8") as f:
        json.dump(anim, f, indent=2)


if __name__ == "__main__":
    build_texture()
    build_geo()
    build_anim()
    print("Generated 3D Buckshot Roulette waiver unit geo, texture & animations successfully.")

"""
Generates the 4 previously missing 3D GeckoLib tabletop prop models, textures, and animations
plus bespoke 16x16 icons for handheld/block items so zero assets fall back to old/vanilla models:
- item_golden_apple (geo + animation + 64x64 texture)
- item_inverter (geo + animation + 64x64 texture)
- item_ender_pearl (geo + animation + 64x64 texture)
- item_mini_totem (geo + animation + 64x64 texture)
- Custom 16x16 item icons: room_builder.png, boss_contract.png, devil_door_item.png, roulette_table_item.png
"""
import json
import os
import random
from PIL import Image, ImageDraw

GEO_DIR = "src/main/resources/assets/blockshotroulette/geo"
ANIM_DIR = "src/main/resources/assets/blockshotroulette/animations"
TEX_DIR = "src/main/resources/assets/blockshotroulette/textures/item"


def face_uv(u, v, w, h):
    return {"uv": [u, v], "uv_size": [w, h]}


def box(origin, size, uv_side, uv_top=None, uv_bottom=None, uv_front=None, uv_back=None, rotation=None, pivot=None):
    if uv_top is None:
        uv_top = uv_side
    if uv_bottom is None:
        uv_bottom = uv_side
    if uv_front is None:
        uv_front = uv_side
    if uv_back is None:
        uv_back = uv_front
    cube = {
        "origin": origin,
        "size": size,
        "uv": {
            "north": face_uv(*uv_front),
            "south": face_uv(*uv_back),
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


def fill_textured_patch(img, x0, y0, w, h, base_rgb, accent_rgb, seed, border_delta=-26, top_highlight=True):
    rng = random.Random(seed)
    px = img.load()
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            c = accent_rgb if rng.random() < 0.16 else base_rgb
            n = rng.randint(-9, 9)
            lx, ly = x - x0, y - y0
            edge = 0
            if lx == 0 or ly == 0:
                edge = 14 if top_highlight else border_delta
            elif lx == w - 1 or ly == h - 1:
                edge = border_delta
            r = max(0, min(255, c[0] + n + edge))
            g = max(0, min(255, c[1] + n + edge))
            b = max(0, min(255, c[2] + n + edge))
            px[x, y] = (r, g, b, 255)


def save_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)


def make_geo(identifier, bones, tex_w=64, tex_h=64):
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": identifier,
                    "texture_width": tex_w,
                    "texture_height": tex_h,
                    "visible_bounds_width": 2,
                    "visible_bounds_height": 2,
                    "visible_bounds_offset": [0, 0.35, 0],
                },
                "bones": bones,
            }
        ],
    }


def make_hover_glint_bone(pivot, uv_glint):
    px, py, pz = pivot
    return {
        "name": "hover_glint",
        "parent": "item_main",
        "pivot": [px, py, pz],
        "cubes": [
            box([px - 0.32, py - 0.08, pz - 0.08], [0.64, 0.16, 0.16], uv_glint),
            box([px - 0.08, py - 0.32, pz - 0.08], [0.16, 0.64, 0.16], uv_glint),
            box([px - 0.08, py - 0.08, pz - 0.32], [0.16, 0.16, 0.64], uv_glint),
        ],
    }


# =============================================================================
# 1. ITEM GOLDEN APPLE (item_golden_apple)
# =============================================================================
def build_golden_apple():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    # [2..24, 2..24] Hammered antique gold apple skin with warm specular highlight
    fill_textured_patch(img, 2, 2, 22, 22, (212, 162, 46), (242, 202, 82), seed=101, border_delta=-30)
    draw.rectangle([5, 5, 9, 8], fill=(255, 242, 175, 255))
    draw.rectangle([6, 9, 8, 12], fill=(248, 220, 120, 255))

    # [28..48, 2..22] Deeper shaded gold crown/base
    fill_textured_patch(img, 28, 2, 20, 20, (176, 126, 32), (206, 156, 48), seed=102, border_delta=-24)

    # [2..16, 28..44] Dark oak stem wood
    fill_textured_patch(img, 2, 28, 14, 16, (92, 62, 36), (118, 82, 48), seed=103, border_delta=-18)

    # [20..38, 28..42] Gilded emerald leaf
    fill_textured_patch(img, 20, 28, 18, 14, (74, 152, 68), (124, 198, 96), seed=104, border_delta=-22)
    draw.line([22, 35, 35, 35], fill=(178, 228, 126, 255), width=1)

    # [42..58, 28..44] Warm healing aura crystal gold
    fill_textured_patch(img, 42, 28, 16, 16, (255, 224, 112), (255, 246, 196), seed=105, border_delta=-10)

    # [50..60, 2..12] Hover glint star
    fill_textured_patch(img, 50, 2, 10, 10, (255, 244, 196), (255, 255, 232), seed=106, border_delta=-6)

    img.save(f"{TEX_DIR}/item_golden_apple.png")

    uv_gold = (2, 2, 22, 22)
    uv_gold_dark = (28, 2, 20, 20)
    uv_stem = (2, 28, 14, 16)
    uv_leaf = (20, 28, 18, 14)
    uv_aura = (42, 28, 16, 16)
    uv_glint = (50, 2, 10, 10)

    bones = [
        {"name": "root", "pivot": [0, 0, 0]},
        {"name": "item_main", "parent": "root", "pivot": [0, 0, 0]},
        {
            "name": "apple_body",
            "parent": "item_main",
            "pivot": [0, 1.8, 0],
            "cubes": [
                # Lower tapered base resting cleanly at Y=0
                box([-1.35, 0.0, -1.35], [2.70, 0.56, 2.70], uv_gold_dark),
                # Core rounded golden apple body
                box([-1.82, 0.56, -1.82], [3.64, 2.42, 3.64], uv_gold),
                # Sculpted 4-side rounded cheeks (non-overlapping with core)
                box([-2.06, 0.92, -1.32], [0.24, 1.72, 2.64], uv_gold),
                box([1.82, 0.92, -1.32], [0.24, 1.72, 2.64], uv_gold),
                box([-1.32, 0.92, -2.06], [2.64, 1.72, 0.24], uv_gold),
                box([-1.32, 0.92, 1.82], [2.64, 1.72, 0.24], uv_gold),
                # Upper shoulder crown
                box([-1.45, 2.98, -1.45], [2.90, 0.54, 2.90], uv_gold, uv_top=uv_gold_dark),
                # Recessed stem socket accent
                box([-0.52, 3.52, -0.52], [1.04, 0.12, 1.04], uv_gold_dark),
            ],
        },
        {
            "name": "apple_stem",
            "parent": "apple_body",
            "pivot": [0, 3.56, 0],
            "cubes": [
                box([-0.22, 3.56, -0.22], [0.44, 1.05, 0.44], uv_stem, rotation=[-10, 0, 12], pivot=[0, 3.56, 0]),
                box([0.16, 4.02, -0.38], [1.32, 0.24, 0.86], uv_leaf, rotation=[-14, 18, -20], pivot=[0.16, 4.12, 0]),
            ],
        },
        {
            "name": "aura_ring",
            "parent": "item_main",
            "pivot": [0, 2.0, 0],
            "cubes": [
                box([-2.55, 1.82, -0.25], [0.42, 0.42, 0.50], uv_aura),
                box([2.13, 1.82, -0.25], [0.42, 0.42, 0.50], uv_aura),
                box([-0.25, 1.82, -2.55], [0.50, 0.42, 0.42], uv_aura),
                box([-0.25, 1.82, 2.13], [0.50, 0.42, 0.42], uv_aura),
            ],
        },
        make_hover_glint_bone([1.15, 3.15, -1.15], uv_glint),
    ]
    save_json(f"{GEO_DIR}/item_golden_apple.geo.json", make_geo("geometry.item_golden_apple", bones))

    anim = {
        "format_version": "1.8.0",
        "animations": {
            "idle": {
                "loop": True,
                "animation_length": 1.0,
                "bones": {
                    "item_main": {"position": {"0": [0, 0, 0], "1": [0, 0, 0]}},
                    "aura_ring": {"scale": {"0": [0, 0, 0], "1": [0, 0, 0]}},
                    "hover_glint": {"scale": {"0": [0, 0, 0], "1": [0, 0, 0]}},
                },
            },
            "hover": {
                "loop": True,
                "animation_length": 1.2,
                "bones": {
                    "item_main": {
                        "position": {"0": [0, 1.05, 0], "0.6": [0, 1.45, 0], "1.2": [0, 1.05, 0]},
                        "rotation": {"0": [0, 0, 0], "0.3": [-2, -6, -2], "0.9": [2, 6, 2], "1.2": [0, 0, 0]},
                    },
                    "aura_ring": {"scale": {"0": [0, 0, 0], "1.2": [0, 0, 0]}},
                    "hover_glint": {
                        "rotation": {"0": [0, 0, -12], "0.6": [0, 0, 22], "1.2": [0, 0, -12]},
                        "scale": {"0": [0.7, 0.7, 0.7], "0.35": [1.05, 1.05, 1.05], "0.8": [0.65, 0.65, 0.65], "1.2": [0.7, 0.7, 0.7]},
                    },
                },
            },
            "use": {
                "loop": False,
                "animation_length": 0.90,
                "bones": {
                    "item_main": {
                        "position": {
                            "0": [0, 0, 0],
                            "0.16": [0, 3.1, 0.85],
                            "0.30": [0, 4.15, 1.55],
                            "0.36": [0, 3.85, 1.75],
                            "0.46": [0, 4.10, 1.50],
                            "0.56": [0, 3.75, 1.65],
                            "0.75": [0, 2.2, 0.6],
                            "0.90": [0, 0.4, 0],
                        },
                        "rotation": {
                            "0": [0, 0, 0],
                            "0.24": [-24, 12, -8],
                            "0.35": [-38, 0, 6],
                            "0.48": [-28, -10, -5],
                            "0.62": [-36, 4, 4],
                            "0.90": [0, 0, 0],
                        },
                    },
                    "apple_body": {
                        "scale": {
                            "0": [1, 1, 1],
                            "0.32": [1, 1, 1],
                            "0.38": [0.82, 0.86, 0.82],
                            "0.56": [0.58, 0.62, 0.58],
                            "0.80": [0.18, 0.18, 0.18],
                            "0.90": [0.0, 0.0, 0.0],
                        }
                    },
                    "aura_ring": {
                        "rotation": {"0": [0, 0, 0], "0.35": [0, 45, 0], "0.90": [0, 360, 0]},
                        "scale": {
                            "0": [0, 0, 0],
                            "0.30": [0, 0, 0],
                            "0.38": [1.15, 1.15, 1.15],
                            "0.68": [1.65, 1.35, 1.65],
                            "0.90": [0, 0, 0],
                        },
                    },
                    "hover_glint": {"scale": {"0": [0, 0, 0], "0.90": [0, 0, 0]}},
                },
                "sound_effects": {"0.35": {"effect": "item_use"}},
            },
        },
    }
    save_json(f"{ANIM_DIR}/item_golden_apple.animation.json", anim)


# =============================================================================
# 2. ITEM INVERTER (item_inverter - Industrial Redstone Polarity Relay!)
# =============================================================================
def build_inverter():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    # [2..26, 2..22] Dark weathered industrial cast-iron housing + hazard stripes
    fill_textured_patch(img, 2, 2, 24, 20, (44, 49, 52), (62, 66, 68), seed=201, border_delta=-18)
    draw.rectangle([4, 4, 23, 19], outline=(24, 27, 29, 255), width=1)
    for hx in range(5, 22, 4):
        draw.line([hx, 18, hx + 2, 18], fill=(192, 148, 42, 255), width=1)

    # [30..50, 2..20] Top panel brushed steel with etched polarity diagram
    fill_textured_patch(img, 30, 2, 20, 18, (64, 70, 72), (82, 86, 86), seed=202, border_delta=-20)
    draw.rectangle([33, 5, 46, 16], outline=(32, 36, 38, 255), width=1)
    draw.line([36, 10, 43, 10], fill=(196, 52, 48, 255), width=2)

    # [2..18, 26..42] Oxidized copper coil / brass terminal
    fill_textured_patch(img, 2, 26, 16, 16, (158, 102, 54), (192, 134, 72), seed=203, border_delta=-24)
    for ry in range(28, 41, 3):
        draw.line([3, ry, 16, ry], fill=(108, 66, 34, 255), width=1)

    # [22..36, 26..40] Glowing redstone crimson core & switch grip
    fill_textured_patch(img, 22, 26, 14, 14, (206, 36, 40), (255, 92, 74), seed=204, border_delta=-32)

    # [40..54, 26..40] Electric cyan-blue polarity bulb
    fill_textured_patch(img, 40, 26, 14, 14, (44, 162, 228), (128, 224, 255), seed=205, border_delta=-28)

    # [2..18, 46..58] Electric spark arc plasma
    fill_textured_patch(img, 2, 46, 16, 12, (255, 196, 88), (255, 248, 210), seed=206, border_delta=-8)

    # [52..62, 2..12] Hover glint
    fill_textured_patch(img, 52, 2, 10, 10, (255, 242, 190), (255, 255, 232), seed=207, border_delta=-6)

    img.save(f"{TEX_DIR}/item_inverter.png")

    uv_iron = (2, 2, 24, 20)
    uv_deck = (30, 2, 20, 18)
    uv_copper = (2, 26, 16, 16)
    uv_red = (22, 26, 14, 14)
    uv_blue = (40, 26, 14, 14)
    uv_spark = (2, 46, 16, 12)
    uv_glint = (52, 2, 10, 10)

    bones = [
        {"name": "root", "pivot": [0, 0, 0]},
        {"name": "item_main", "parent": "root", "pivot": [0, 0, 0]},
        {
            "name": "chassis",
            "parent": "item_main",
            "pivot": [0, 0.9, 0],
            "cubes": [
                # 4 rubber corner feet sitting at Y=0..0.28
                box([-2.10, 0.0, -2.30], [0.65, 0.28, 0.65], uv_iron),
                box([1.45, 0.0, -2.30], [0.65, 0.28, 0.65], uv_iron),
                box([-2.10, 0.0, 1.65], [0.65, 0.28, 0.65], uv_iron),
                box([1.45, 0.0, 1.65], [0.65, 0.28, 0.65], uv_iron),
                # Main cast-iron relay box (Y=0.28..1.76)
                box([-2.10, 0.28, -2.30], [4.20, 1.48, 4.60], uv_iron, uv_top=uv_deck),
                # Copper side heat-sink coils (strictly outside X=+-2.10)
                box([-2.42, 0.56, -1.50], [0.32, 0.96, 3.00], uv_copper),
                box([2.10, 0.56, -1.50], [0.32, 0.96, 3.00], uv_copper),
                # Front brass terminal prongs at North (-Z)
                box([-1.15, 1.76, -1.95], [0.46, 0.82, 0.46], uv_copper),
                box([0.69, 1.76, -1.95], [0.46, 0.82, 0.46], uv_copper),
                # Switch pivot cradle on top deck
                box([-0.75, 1.76, -0.05], [1.50, 0.42, 0.92], uv_iron),
            ],
        },
        {
            "name": "switch_lever",
            "parent": "item_main",
            "pivot": [0, 1.96, 0.40],
            "cubes": [
                # Dual brass knife arms + crimson bakelite T-handle
                box([-0.55, 1.96, 0.24], [0.24, 1.55, 0.32], uv_copper),
                box([0.31, 1.96, 0.24], [0.24, 1.55, 0.32], uv_copper),
                box([-0.98, 3.45, 0.05], [1.96, 0.56, 0.70], uv_red),
            ],
        },
        {
            "name": "coil_core",
            "parent": "item_main",
            "pivot": [0, 2.02, -1.35],
            "cubes": [
                # Twin red/blue polarity bulbs mounted on rotating bridge
                box([-0.68, 1.78, -1.62], [0.62, 0.54, 0.54], uv_red),
                box([0.06, 1.78, -1.62], [0.62, 0.54, 0.54], uv_blue),
            ],
        },
        {
            "name": "spark_arc",
            "parent": "item_main",
            "pivot": [0, 2.48, -1.72],
            "cubes": [
                box([-0.82, 2.34, -1.86], [1.64, 0.28, 0.28], uv_spark),
                box([-0.24, 2.12, -1.92], [0.48, 0.72, 0.40], uv_spark),
            ],
        },
        make_hover_glint_bone([-1.45, 2.65, -1.25], uv_glint),
    ]
    save_json(f"{GEO_DIR}/item_inverter.geo.json", make_geo("geometry.item_inverter", bones))

    anim = {
        "format_version": "1.8.0",
        "animations": {
            "idle": {
                "loop": True,
                "animation_length": 1.0,
                "bones": {
                    "item_main": {"position": {"0": [0, 0, 0], "1": [0, 0, 0]}},
                    "switch_lever": {"rotation": {"0": [34, 0, 0], "1": [34, 0, 0]}},
                    "spark_arc": {"scale": {"0": [0, 0, 0], "1": [0, 0, 0]}},
                    "hover_glint": {"scale": {"0": [0, 0, 0], "1": [0, 0, 0]}},
                },
            },
            "hover": {
                "loop": True,
                "animation_length": 1.2,
                "bones": {
                    "item_main": {
                        "position": {"0": [0, 1.05, 0], "0.6": [0, 1.42, 0], "1.2": [0, 1.05, 0]},
                        "rotation": {"0": [0, 0, 0], "0.3": [-2, -3, -2], "0.9": [2, 3, 2], "1.2": [0, 0, 0]},
                    },
                    "switch_lever": {"rotation": {"0": [34, 0, 0], "0.6": [29, 0, 0], "1.2": [34, 0, 0]}},
                    "spark_arc": {"scale": {"0": [0, 0, 0], "1.2": [0, 0, 0]}},
                    "hover_glint": {
                        "rotation": {"0": [0, 0, -10], "0.6": [0, 0, 18], "1.2": [0, 0, -10]},
                        "scale": {"0": [0.7, 0.7, 0.7], "0.3": [1.0, 1.0, 1.0], "0.75": [0.65, 0.65, 0.65], "1.2": [0.7, 0.7, 0.7]},
                    },
                },
            },
            "use": {
                "loop": False,
                "animation_length": 0.80,
                "bones": {
                    "item_main": {
                        "position": {
                            "0": [0, 0, 0],
                            "0.15": [0, 2.55, 0.65],
                            "0.28": [0, 2.75, 0.75],
                            "0.32": [0, 2.35, 0.90],
                            "0.46": [0, 2.65, 0.72],
                            "0.65": [0, 1.5, 0.3],
                            "0.80": [0, 0, 0],
                        },
                        "rotation": {
                            "0": [0, 0, 0],
                            "0.18": [18, 0, -3],
                            "0.30": [28, 2, 4],
                            "0.42": [20, -2, -2],
                            "0.80": [0, 0, 0],
                        },
                    },
                    "switch_lever": {
                        "rotation": {
                            "0": [34, 0, 0],
                            "0.18": [42, 0, 0],
                            "0.30": [-40, 0, 0],
                            "0.36": [-34, 0, 0],
                            "0.80": [-34, 0, 0],
                        }
                    },
                    "coil_core": {
                        "rotation": {
                            "0": [0, 0, 0],
                            "0.26": [0, 0, 0],
                            "0.44": [0, 180, 0],
                            "0.80": [0, 180, 0],
                        }
                    },
                    "spark_arc": {
                        "scale": {
                            "0": [0, 0, 0],
                            "0.27": [0, 0, 0],
                            "0.31": [1.35, 1.35, 1.35],
                            "0.39": [0.85, 1.15, 0.85],
                            "0.48": [1.25, 0.95, 1.25],
                            "0.56": [0, 0, 0],
                            "0.80": [0, 0, 0],
                        }
                    },
                    "hover_glint": {"scale": {"0": [0, 0, 0], "0.80": [0, 0, 0]}},
                },
                "sound_effects": {"0.30": {"effect": "item_use"}},
            },
        },
    }
    save_json(f"{ANIM_DIR}/item_inverter.animation.json", anim)


# =============================================================================
# 3. ITEM ENDER PEARL (item_ender_pearl - Caged Abyssal Void Orb!)
# =============================================================================
def build_ender_pearl():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    # [2..24, 2..24] Deep abyssal teal-emerald Ender Pearl glossy surface
    fill_textured_patch(img, 2, 2, 22, 22, (16, 78, 76), (34, 134, 118), seed=301, border_delta=-18)
    draw.rectangle([7, 7, 17, 17], fill=(24, 114, 104, 255))
    draw.rectangle([9, 9, 15, 15], fill=(64, 198, 170, 255))
    draw.rectangle([10, 10, 12, 12], fill=(184, 255, 232, 255))

    # [28..48, 2..20] Dark obsidian cradle pedestal
    fill_textured_patch(img, 28, 2, 20, 18, (28, 22, 40), (48, 34, 68), seed=302, border_delta=-14)

    # [2..18, 28..44] Antique brass claws & containment ring
    fill_textured_patch(img, 2, 28, 16, 16, (152, 118, 62), (186, 150, 84), seed=303, border_delta=-24)

    # [22..40, 28..44] Ender void magenta-violet energy ring
    fill_textured_patch(img, 22, 28, 18, 16, (166, 56, 218), (222, 126, 255), seed=304, border_delta=-22)

    # [50..60, 2..12] Hover glint
    fill_textured_patch(img, 50, 2, 10, 10, (206, 255, 240), (255, 255, 255), seed=305, border_delta=-6)

    img.save(f"{TEX_DIR}/item_ender_pearl.png")

    uv_pearl = (2, 2, 22, 22)
    uv_obs = (28, 2, 20, 18)
    uv_brass = (2, 28, 16, 16)
    uv_void = (22, 28, 18, 16)
    uv_glint = (50, 2, 10, 10)

    bones = [
        {"name": "root", "pivot": [0, 0, 0]},
        {"name": "item_main", "parent": "root", "pivot": [0, 0, 0]},
        {
            "name": "cradle_base",
            "parent": "item_main",
            "pivot": [0, 0.4, 0],
            "cubes": [
                # Heavy obsidian pedestal resting at Y=0..0.62
                box([-1.55, 0.0, -1.55], [3.10, 0.62, 3.10], uv_obs),
                box([-1.15, 0.62, -1.15], [2.30, 0.24, 2.30], uv_brass),
                # 4 angled brass retention prongs cradling the floating pearl
                box([-1.65, 0.68, -0.24], [0.34, 1.25, 0.48], uv_brass, rotation=[0, 0, 16], pivot=[-1.45, 0.68, 0]),
                box([1.31, 0.68, -0.24], [0.34, 1.25, 0.48], uv_brass, rotation=[0, 0, -16], pivot=[1.45, 0.68, 0]),
                box([-0.24, 0.68, -1.65], [0.48, 1.25, 0.34], uv_brass, rotation=[-16, 0, 0], pivot=[0, 0.68, -1.45]),
                box([-0.24, 0.68, 1.31], [0.48, 1.25, 0.34], uv_brass, rotation=[16, 0, 0], pivot=[0, 0.68, 1.45]),
            ],
        },
        {
            "name": "pearl_core",
            "parent": "item_main",
            "pivot": [0, 2.45, 0],
            "cubes": [
                # Multi-faceted spherical Ender Pearl (non-overlapping caps)
                box([-1.28, 1.17, -1.28], [2.56, 2.56, 2.56], uv_pearl),
                box([-1.52, 1.53, -0.92], [0.24, 1.84, 1.84], uv_pearl),
                box([1.28, 1.53, -0.92], [0.24, 1.84, 1.84], uv_pearl),
                box([-0.92, 1.53, -1.52], [1.84, 1.84, 0.24], uv_pearl),
                box([-0.92, 1.53, 1.28], [1.84, 1.84, 0.24], uv_pearl),
                box([-0.92, 3.73, -0.92], [1.84, 0.24, 1.84], uv_pearl),
                box([-0.92, 0.93, -0.92], [1.84, 0.24, 1.84], uv_pearl),
            ],
        },
        {
            "name": "orbit_ring",
            "parent": "item_main",
            "pivot": [0, 2.45, 0],
            "cubes": [
                # Floating purple-void containment ring orbiting the pearl
                box([-2.22, 2.33, -2.22], [4.44, 0.24, 0.30], uv_void),
                box([-2.22, 2.33, 1.92], [4.44, 0.24, 0.30], uv_void),
                box([-2.22, 2.33, -1.92], [0.30, 0.24, 3.84], uv_void),
                box([1.92, 2.33, -1.92], [0.30, 0.24, 3.84], uv_void),
            ],
        },
        make_hover_glint_bone([1.1, 3.6, -1.0], uv_glint),
    ]
    save_json(f"{GEO_DIR}/item_ender_pearl.geo.json", make_geo("geometry.item_ender_pearl", bones))

    anim = {
        "format_version": "1.8.0",
        "animations": {
            "idle": {
                "loop": True,
                "animation_length": 1.6,
                "bones": {
                    "item_main": {"position": {"0": [0, 0, 0], "1.6": [0, 0, 0]}},
                    "pearl_core": {"position": {"0": [0, 0, 0], "0.8": [0, 0.18, 0], "1.6": [0, 0, 0]}},
                    "orbit_ring": {"rotation": {"0": [16, 0, -12], "0.8": [-16, 180, 12], "1.6": [16, 360, -12]}},
                    "hover_glint": {"scale": {"0": [0, 0, 0], "1.6": [0, 0, 0]}},
                },
            },
            "hover": {
                "loop": True,
                "animation_length": 1.2,
                "bones": {
                    "item_main": {
                        "position": {"0": [0, 1.05, 0], "0.6": [0, 1.48, 0], "1.2": [0, 1.05, 0]},
                        "rotation": {"0": [0, 0, 0], "0.3": [-2, -5, -2], "0.9": [2, 5, 2], "1.2": [0, 0, 0]},
                    },
                    "orbit_ring": {"rotation": {"0": [24, 0, 15], "1.2": [24, 360, 15]}},
                    "hover_glint": {
                        "rotation": {"0": [0, 0, -10], "0.6": [0, 0, 20], "1.2": [0, 0, -10]},
                        "scale": {"0": [0.7, 0.7, 0.7], "0.35": [1.05, 1.05, 1.05], "0.8": [0.65, 0.65, 0.65], "1.2": [0.7, 0.7, 0.7]},
                    },
                },
            },
            "use": {
                "loop": False,
                "animation_length": 0.90,
                "bones": {
                    "item_main": {
                        "position": {
                            "0": [0, 0, 0],
                            "0.22": [0, 3.4, -0.4],
                            "0.38": [0, 4.1, -1.2],
                            "0.52": [0, 3.8, -0.6],
                            "0.90": [0, 1.0, 0],
                        },
                        "rotation": {"0": [0, 0, 0], "0.40": [-14, 180, 0], "0.90": [0, 360, 0]},
                    },
                    "pearl_core": {
                        "scale": {
                            "0": [1, 1, 1],
                            "0.32": [1.22, 1.22, 1.22],
                            "0.40": [0.25, 0.25, 0.25],
                            "0.48": [1.45, 1.45, 1.45],
                            "0.72": [0.4, 0.4, 0.4],
                            "0.90": [0, 0, 0],
                        }
                    },
                    "orbit_ring": {
                        "rotation": {"0": [18, 0, 0], "0.40": [45, 360, 35], "0.90": [10, 720, 0]},
                        "scale": {"0": [1, 1, 1], "0.42": [1.65, 1.65, 1.65], "0.90": [0, 0, 0]},
                    },
                    "hover_glint": {"scale": {"0": [0, 0, 0], "0.90": [0, 0, 0]}},
                },
                "sound_effects": {"0.40": {"effect": "item_use"}},
            },
        },
    }
    save_json(f"{ANIM_DIR}/item_ender_pearl.animation.json", anim)


# =============================================================================
# 4. ITEM MINI TOTEM (item_mini_totem - Gilded Miniature Totem Idol!)
# =============================================================================
def build_mini_totem():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    # [2..24, 2..24] Carved idol face front (antique gold + recessed emerald eyes + filigree)
    fill_textured_patch(img, 2, 2, 22, 22, (206, 158, 52), (236, 192, 82), seed=401, border_delta=-26)
    # Brow shadow
    draw.rectangle([3, 5, 22, 7], fill=(138, 98, 28, 255))
    # Glowing emerald jewel eyes!
    draw.rectangle([5, 9, 9, 13], fill=(24, 156, 72, 255))
    draw.rectangle([6, 10, 8, 12], fill=(82, 244, 136, 255))
    draw.rectangle([16, 9, 20, 13], fill=(24, 156, 72, 255))
    draw.rectangle([17, 10, 19, 12], fill=(82, 244, 136, 255))
    # Carved mouth recess
    draw.rectangle([9, 18, 16, 20], fill=(116, 80, 24, 255))

    # [28..48, 2..22] Hammered gold idol torso & wings
    fill_textured_patch(img, 28, 2, 20, 20, (194, 146, 46), (228, 184, 76), seed=402, border_delta=-26)
    draw.rectangle([35, 8, 40, 13], fill=(42, 192, 92, 255))
    draw.rectangle([36, 9, 39, 12], fill=(122, 255, 166, 255))

    # [2..20, 28..44] Dark antique bronze altar pedestal & brow trim
    fill_textured_patch(img, 2, 28, 18, 16, (124, 88, 36), (156, 114, 48), seed=403, border_delta=-22)

    # [24..42, 28..44] Bright golden-emerald protection ward halo
    fill_textured_patch(img, 24, 28, 18, 16, (164, 244, 118), (255, 242, 132), seed=404, border_delta=-12)

    # [50..60, 2..12] Hover glint
    fill_textured_patch(img, 50, 2, 10, 10, (255, 246, 188), (255, 255, 232), seed=405, border_delta=-6)

    img.save(f"{TEX_DIR}/item_mini_totem.png")

    uv_face = (2, 2, 22, 22)
    uv_gold = (28, 2, 20, 20)
    uv_bronze = (2, 28, 18, 16)
    uv_halo = (24, 28, 18, 16)
    uv_glint = (50, 2, 10, 10)

    bones = [
        {"name": "root", "pivot": [0, 0, 0]},
        {"name": "item_main", "parent": "root", "pivot": [0, 0, 0]},
        {
            "name": "totem_base",
            "parent": "item_main",
            "pivot": [0, 0.25, 0],
            "cubes": [
                # Engraved bronze pedestal standing at Y=0..0.54
                box([-1.38, 0.0, -1.06], [2.76, 0.54, 2.12], uv_bronze),
            ],
        },
        {
            "name": "totem_torso",
            "parent": "item_main",
            "pivot": [0, 0.54, 0],
            "cubes": [
                # Lower carved golden robe/body
                box([-1.04, 0.54, -0.78], [2.08, 1.96, 1.56], uv_gold),
                # Folded ritual arms across chest (strictly in front of Z=-0.78)
                box([-1.22, 1.44, -1.06], [2.44, 0.72, 0.28], uv_bronze),
                # Idol head with emerald jewel eyes facing North (-Z) and South (+Z)
                box([-1.32, 2.50, -1.04], [2.64, 1.88, 2.08], uv_gold, uv_front=uv_face, uv_back=uv_face),
                # Heavy golden brow crest & crown
                box([-1.42, 4.38, -1.14], [2.84, 0.36, 2.28], uv_bronze),
                # Prominent carved totem nose (front & back so recognizable from both seats!)
                box([-0.34, 2.66, -1.32], [0.68, 0.84, 0.28], uv_bronze),
                box([-0.34, 2.66, 1.04], [0.68, 0.84, 0.28], uv_bronze),
            ],
        },
        {
            "name": "wing_left",
            "parent": "totem_torso",
            "pivot": [-1.04, 2.15, 0.0],
            "cubes": [
                box([-2.24, 1.72, -0.34], [1.20, 0.88, 0.68], uv_gold),
                box([-2.78, 1.94, -0.26], [0.54, 0.66, 0.52], uv_bronze),
            ],
        },
        {
            "name": "wing_right",
            "parent": "totem_torso",
            "pivot": [1.04, 2.15, 0.0],
            "cubes": [
                box([1.04, 1.72, -0.34], [1.20, 0.88, 0.68], uv_gold),
                box([2.24, 1.94, -0.26], [0.54, 0.66, 0.52], uv_bronze),
            ],
        },
        {
            "name": "shield_halo",
            "parent": "item_main",
            "pivot": [0, 2.8, 0],
            "cubes": [
                box([-2.4, 4.9, -0.2], [4.8, 0.34, 0.4], uv_halo),
                box([-2.4, 0.4, -0.2], [4.8, 0.34, 0.4], uv_halo),
                box([-2.74, 0.74, -0.2], [0.34, 4.16, 0.4], uv_halo),
                box([2.40, 0.74, -0.2], [0.34, 4.16, 0.4], uv_halo),
            ],
        },
        make_hover_glint_bone([1.35, 3.85, -1.05], uv_glint),
    ]
    save_json(f"{GEO_DIR}/item_mini_totem.geo.json", make_geo("geometry.item_mini_totem", bones))

    anim = {
        "format_version": "1.8.0",
        "animations": {
            "idle": {
                "loop": True,
                "animation_length": 1.0,
                "bones": {
                    "item_main": {"position": {"0": [0, 0, 0], "1": [0, 0, 0]}},
                    "wing_left": {"rotation": {"0": [0, 0, 10], "1": [0, 0, 10]}},
                    "wing_right": {"rotation": {"0": [0, 0, -10], "1": [0, 0, -10]}},
                    "shield_halo": {"scale": {"0": [0, 0, 0], "1": [0, 0, 0]}},
                    "hover_glint": {"scale": {"0": [0, 0, 0], "1": [0, 0, 0]}},
                },
            },
            "hover": {
                "loop": True,
                "animation_length": 1.2,
                "bones": {
                    "item_main": {
                        "position": {"0": [0, 1.05, 0], "0.6": [0, 1.48, 0], "1.2": [0, 1.05, 0]},
                        "rotation": {"0": [0, 0, 0], "0.3": [-2, -4, -2], "0.9": [2, 4, 2], "1.2": [0, 0, 0]},
                    },
                    "wing_left": {"rotation": {"0": [0, 0, 12], "0.6": [0, 0, -8], "1.2": [0, 0, 12]}},
                    "wing_right": {"rotation": {"0": [0, 0, -12], "0.6": [0, 0, 8], "1.2": [0, 0, -12]}},
                    "shield_halo": {"scale": {"0": [0, 0, 0], "1.2": [0, 0, 0]}},
                    "hover_glint": {
                        "rotation": {"0": [0, 0, -10], "0.6": [0, 0, 20], "1.2": [0, 0, -10]},
                        "scale": {"0": [0.7, 0.7, 0.7], "0.35": [1.05, 1.05, 1.05], "0.8": [0.65, 0.65, 0.65], "1.2": [0.7, 0.7, 0.7]},
                    },
                },
            },
            "use": {
                "loop": False,
                "animation_length": 0.90,
                "bones": {
                    "item_main": {
                        "position": {
                            "0": [0, 0, 0],
                            "0.24": [0, 3.4, 0.4],
                            "0.42": [0, 4.35, 0.6],
                            "0.68": [0, 3.85, 0.4],
                            "0.90": [0, 1.2, 0],
                        },
                        "rotation": {"0": [0, 0, 0], "0.42": [0, 360, 0], "0.90": [0, 720, 0]},
                    },
                    "wing_left": {"rotation": {"0": [0, 0, 10], "0.32": [0, 0, -34], "0.62": [0, 0, -24], "0.90": [0, 0, 10]}},
                    "wing_right": {"rotation": {"0": [0, 0, -10], "0.32": [0, 0, 34], "0.62": [0, 0, 24], "0.90": [0, 0, -10]}},
                    "shield_halo": {
                        "rotation": {"0": [0, 0, 0], "0.40": [0, 0, 90], "0.90": [0, 0, 270]},
                        "scale": {
                            "0": [0, 0, 0],
                            "0.32": [0, 0, 0],
                            "0.42": [1.25, 1.25, 1.25],
                            "0.68": [1.65, 1.65, 1.65],
                            "0.90": [0, 0, 0],
                        },
                    },
                    "hover_glint": {"scale": {"0": [0, 0, 0], "0.90": [0, 0, 0]}},
                },
                "sound_effects": {"0.40": {"effect": "item_use"}},
            },
        },
    }
    save_json(f"{ANIM_DIR}/item_mini_totem.animation.json", anim)


# =============================================================================
# 5. CUSTOM 16x16 HANDHELD & BLOCK ITEM ICONS (zero vanilla placeholders!)
# =============================================================================
def build_custom_item_icons():
    # A. room_builder.png — Industrial blueprint staff with glowing phosphor core
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for i in range(11):
        px[2 + i, 13 - i] = (64, 72, 74, 255)
        if i < 10:
            px[3 + i, 13 - i] = (40, 44, 46, 255)
    # Glowing emerald-phosphor head + brass cage
    for x in range(10, 15):
        for y in range(1, 6):
            if (x == 10 or x == 14) and (y == 1 or y == 5):
                continue
            px[x, y] = (176, 136, 62, 255)
    for x in range(11, 14):
        for y in range(2, 5):
            px[x, y] = (66, 242, 136, 255)
    px[12, 3] = (210, 255, 224, 255)
    img.save(f"{TEX_DIR}/room_builder.png")

    # B. boss_contract.png — Aged parchment scroll with crimson blood wax seal
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    draw.rectangle([3, 1, 12, 14], fill=(214, 194, 150, 255), outline=(66, 48, 34, 255))
    draw.rectangle([2, 1, 13, 3], fill=(124, 88, 48, 255), outline=(52, 36, 22, 255))
    draw.rectangle([2, 12, 13, 14], fill=(124, 88, 48, 255), outline=(52, 36, 22, 255))
    for ly in (5, 7, 9):
        draw.line([5, ly, 10, ly], fill=(78, 56, 42, 255), width=1)
    # Crimson wax seal
    draw.rectangle([8, 8, 11, 11], fill=(182, 26, 32, 255))
    draw.point((9, 9), fill=(242, 86, 82, 255))
    img.save(f"{TEX_DIR}/boss_contract.png")

    # C. devil_door_item.png — Heavy barred industrial steel door icon
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    draw.rectangle([3, 1, 12, 14], fill=(48, 52, 56, 255), outline=(22, 24, 26, 255))
    draw.rectangle([5, 3, 10, 6], fill=(16, 18, 20, 255), outline=(86, 92, 96, 255))
    draw.line([7, 3, 7, 6], fill=(116, 122, 126, 255), width=1)
    draw.line([9, 3, 9, 6], fill=(116, 122, 126, 255), width=1)
    draw.rectangle([10, 8, 11, 10], fill=(196, 152, 68, 255))
    draw.line([5, 12, 10, 12], fill=(82, 86, 88, 255), width=1)
    img.save(f"{TEX_DIR}/devil_door_item.png")

    # D. roulette_table_item.png — Wide green-felt industrial roulette table icon
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    # Legs
    draw.rectangle([2, 10, 3, 14], fill=(48, 52, 56, 255))
    draw.rectangle([12, 10, 13, 14], fill=(48, 52, 56, 255))
    # Table rim & green felt top
    draw.rectangle([1, 4, 14, 10], fill=(56, 60, 64, 255), outline=(22, 24, 26, 255))
    draw.rectangle([2, 5, 13, 9], fill=(32, 76, 48, 255))
    # Painted white grid & red/blue shells + CRT monitor on left
    draw.rectangle([5, 6, 10, 8], outline=(196, 212, 192, 255))
    draw.point((3, 6), fill=(224, 48, 48, 255))
    draw.point((3, 8), fill=(52, 148, 232, 255))
    draw.rectangle([11, 2, 14, 5], fill=(34, 40, 38, 255), outline=(18, 22, 20, 255))
    draw.rectangle([12, 3, 13, 4], fill=(64, 248, 132, 255))
    img.save(f"{TEX_DIR}/roulette_table_item.png")


if __name__ == "__main__":
    os.makedirs(TEX_DIR, exist_ok=True)
    build_golden_apple()
    build_inverter()
    build_ender_pearl()
    build_mini_totem()
    build_custom_item_icons()
    print("Generated all 4 missing 3D tabletop prop models + 4 custom item icons successfully.")

"""
Generates an authentic Buckshot Roulette style 2-player roulette_table.geo.json (GeckoLib 4 / 1.12.0)
and crisp 256x256 pixel-art texture roulette_table.png featuring:
- Heavy rusted/weathered dark steel frame & 4 braced corner legs (44x44x16 px)
- Recessed iconic olive-green industrial felt tabletop with painted white item grids & shotgun zone
- Side-mounted retro green-phosphor CRT life monitor (monitor_screen)
- Retractable southeast gunmetal shell display tray (shell_tray)
- North & South hinged metal supply hatches (item_hatch_north / item_hatch_south)
"""
import json
import os
import random
from PIL import Image, ImageDraw

OUT_GEO = "src/main/resources/assets/blockshotroulette/geo/roulette_table.geo.json"
OUT_TEX = "src/main/resources/assets/blockshotroulette/textures/block/roulette_table.png"

TEX_W = 256
TEX_H = 256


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
    rng = random.Random(4207)
    img = Image.new("RGBA", (TEX_W, TEX_H), (22, 24, 23, 255))
    px = img.load()
    draw = ImageDraw.Draw(img)

    # 1. [0..160, 0..160] Iconic Buckshot Roulette dark-green industrial felt tabletop (56x42 px wide table!)
    for y in range(160):
        for x in range(160):
            # Subtle vignette darkening near edges & natural worn felt grain
            dx = (x - 80) / 80.0
            dy = (y - 80) / 80.0
            vign = max(0.0, 1.0 - 0.25 * (dx * dx + dy * dy))
            noise = rng.randint(-5, 5)
            r = int(max(14, min(72, (32 + noise) * vign)))
            g = int(max(26, min(98, (60 + noise) * vign)))
            b = int(max(18, min(74, (41 + noise) * vign)))
            px[x, y] = (r, g, b, 255)

    # Subtle grime / scuffs on felt
    for _ in range(180):
        sx = rng.randint(8, 152)
        sy = rng.randint(8, 152)
        sw = rng.randint(1, 3)
        for dy in range(sw):
            for dx in range(sw):
                r, g, b, a = px[sx + dx, sy + dy]
                px[sx + dx, sy + dy] = (max(8, r - 6), max(12, g - 8), max(10, b - 6), 255)

    # Helper: convert wide 8-slot model tabletop coords (X in [-32..32], Z in [-27..27]) -> texture [0..160, 0..160]
    def m2t(mx, mz):
        u = int(round((mx + 32.0) / 64.0 * 160.0))
        v = int(round((mz + 27.0) / 54.0 * 160.0))
        return (max(0, min(159, u)), max(0, min(159, v)))

    line_col = (204, 214, 196, 255)
    dim_line = (132, 152, 130, 255)
    slot_fill = (20, 38, 27, 255)
    accent_warn = (182, 148, 72, 255)

    # Outer inner border frame on the green mat
    draw.rectangle([3, 3, 156, 156], outline=dim_line, width=1)
    # Center East-West divider line (Z = 0)
    draw.line([5, 80, 154, 80], fill=dim_line, width=2)

    # Central sideways shotgun resting zone (East-West X = -11.5..11.5, Z = -4.6..4.6)
    gx1, gz1 = m2t(-11.5, -4.6)
    gx2, gz2 = m2t(11.5, 4.6)
    draw.rectangle([gx1, gz1, gx2, gz2], fill=(22, 42, 30, 255), outline=line_col, width=2)
    draw.rectangle([gx1 + 3, gz1 + 3, gx2 - 3, gz2 - 3], outline=dim_line, width=1)
    for cx, cy in [(gx1 + 2, gz1 + 2), (gx2 - 5, gz1 + 2), (gx1 + 2, gz2 - 5), (gx2 - 5, gz2 - 5)]:
        draw.rectangle([cx, cy, cx + 3, cy + 3], fill=accent_warn)

    # 8-Slot Buckshot Item Grids on BOTH South (+Z) and North (-Z):
    # 2 rows x 4 columns per side (total 16 slots):
    # X = -21.0, -7.5, +7.5, +21.0; Z = +-11.2 (inner row 0..3), +-20.2 (outer row 4..7)
    slot_xs = [-21.0, -7.5, 7.5, 21.0]
    for side_sign in [-1.0, 1.0]:
        z_inner = 11.2 * side_sign
        z_outer = 20.2 * side_sign
        z_min = min(z_inner, z_outer) - 4.0
        z_max = max(z_inner, z_outer) + 4.0

        # Twin 2x2 wing outer frames (left 2x2 bay & right 2x2 bay)
        l1x, l1z = m2t(-26.4, z_min)
        l2x, l2z = m2t(-2.1, z_max)
        draw.rectangle([l1x, l1z, l2x, l2z], outline=dim_line, width=1)
        r1x, r1z = m2t(2.1, z_min)
        r2x, r2z = m2t(26.4, z_max)
        draw.rectangle([r1x, r1z, r2x, r2z], outline=dim_line, width=1)

        for sz in [z_inner, z_outer]:
            for sx in slot_xs:
                x1, z1 = m2t(sx - 4.2, sz - 3.2)
                x2, z2 = m2t(sx + 4.2, sz + 3.2)
                draw.rectangle([x1, z1, x2, z2], fill=slot_fill, outline=line_col, width=2)
                px[x1 + 3, z1 + 3] = accent_warn
                px[x2 - 3, z1 + 3] = accent_warn
                px[x1 + 3, z2 - 3] = accent_warn
                px[x2 - 3, z2 - 3] = accent_warn

    # 2. [164..252, 0..64] Heavy weathered dark industrial steel (frame, legs, rim)
    for y in range(64):
        for x in range(164, 252):
            n = rng.randint(-7, 7)
            rust = 8 if rng.random() < 0.08 else 0
            r = max(18, min(92, 42 + n + rust))
            g = max(18, min(88, 44 + n + (rust // 2)))
            b = max(20, min(92, 47 + n))
            px[x, y] = (r, g, b, 255)
    # Rivet rows on steel patch
    for rx in range(168, 248, 10):
        draw.rectangle([rx, 4, rx + 2, 6], fill=(68, 72, 74, 255))
        draw.rectangle([rx, 56, rx + 2, 58], fill=(24, 26, 28, 255))
    draw.rectangle([164, 0, 251, 63], outline=(24, 26, 28, 255), width=2)

    # 3. [164..252, 68..128] Darker riveted gunmetal (hatches, shell tray, gun rest)
    for y in range(68, 128):
        for x in range(164, 252):
            n = rng.randint(-5, 5)
            base = 30 + n
            px[x, y] = (base, base + 2, base + 4, 255)
    # Hatch hazard stripes & metallic recessed lines
    for y in range(74, 122, 6):
        draw.line([168, y, 246, y], fill=(44, 48, 52, 255), width=1)
    draw.rectangle([164, 68, 251, 127], outline=(16, 18, 20, 255), width=2)
    # Brass handle accent in center of hatch texture
    draw.rectangle([200, 92, 216, 100], fill=(138, 114, 68, 255), outline=(42, 34, 20, 255))

    # 4. [0..96, 168..248] Retro CRT Defibrillator Monitor Screen (glowing phosphor green!)
    # Outer CRT dark bezel
    draw.rectangle([0, 168, 95, 247], fill=(26, 30, 28, 255), outline=(14, 16, 15, 255), width=2)
    # Inner glowing phosphor glass [8..87, 176..231]
    for y in range(176, 232):
        scan = 0.82 if (y % 2 == 0) else 1.0
        for x in range(8, 88):
            r = int(10 * scan)
            g = int(42 * scan)
            b = int(20 * scan)
            px[x, y] = (r, g, b, 255)
    # Bright green CRT border & electric charge bars
    draw.rectangle([10, 178, 85, 229], outline=(46, 185, 92, 255), width=1)
    # Top row charge bars (green)
    for i in range(4):
        bx = 16 + i * 16
        draw.rectangle([bx, 186, bx + 11, 198], fill=(64, 255, 132, 255), outline=(22, 92, 48, 255))
    # Middle ECG heartbeat line
    ecg = [(14, 208), (28, 208), (33, 202), (38, 215), (43, 199), (48, 212), (53, 208), (82, 208)]
    draw.line(ecg, fill=(92, 255, 150, 255), width=2)
    # Bottom row charge bars (amber/red)
    for i in range(4):
        bx = 16 + i * 16
        draw.rectangle([bx, 216, bx + 11, 224], fill=(235, 96, 64, 255), outline=(92, 30, 20, 255))
    # Status LEDs on bottom bezel
    draw.rectangle([14, 236, 20, 241], fill=(56, 240, 96, 255))
    draw.rectangle([26, 236, 32, 241], fill=(224, 52, 44, 255))
    draw.rectangle([66, 236, 84, 241], fill=(56, 62, 58, 255))

    # 5. [104..184, 168..248] CRT dark steel housing / vents
    for y in range(168, 248):
        for x in range(104, 184):
            n = rng.randint(-4, 4)
            px[x, y] = (34 + n, 38 + n, 37 + n, 255)
    for vy in range(178, 236, 7):
        draw.rectangle([112, vy, 174, vy + 2], fill=(16, 18, 18, 255))
    draw.rectangle([104, 168, 183, 247], outline=(18, 20, 20, 255), width=2)

    # 6. [192..252, 168..248] Shell Tray gunmetal grooved slots
    for y in range(168, 248):
        for x in range(192, 252):
            n = rng.randint(-4, 4)
            px[x, y] = (38 + n, 40 + n, 44 + n, 255)
    for sx in range(198, 248, 8):
        draw.rectangle([sx, 174, sx + 4, 242], fill=(20, 22, 25, 255), outline=(58, 62, 66, 255))
    draw.rectangle([192, 168, 251, 247], outline=(18, 19, 22, 255), width=2)

    os.makedirs(os.path.dirname(OUT_TEX), exist_ok=True)
    img.save(OUT_TEX)


def build_geo():
    uv_steel = (164, 0, 88, 64)
    uv_dark_metal = (164, 68, 88, 60)
    uv_felt = (0, 0, 160, 160)
    uv_crt_screen = (0, 168, 96, 80)
    uv_crt_case = (104, 168, 80, 80)
    uv_tray = (192, 168, 60, 80)

    table_cubes = [
        # Main recessed green felt tabletop mat (Y = 12.2 .. 15.1, X = -32..+32, Z = -27..+27 => 64x54 px)
        box_all([-32.0, 12.2, -27.0], [64.0, 2.9, 54.0], uv_side=uv_steel, uv_top=uv_felt, uv_bottom=uv_dark_metal),

        # Thick welded dark-steel raised perimeter rim (68x58 px outer, Y = 12.0 .. 16.0, zero corner overlap!)
        box_all([-34.0, 12.0, -29.0], [68.0, 4.0, 2.0], uv_side=uv_steel),   # North rim
        box_all([-34.0, 12.0, 27.0], [68.0, 4.0, 2.0], uv_side=uv_steel),    # South rim
        box_all([-34.0, 12.0, -27.0], [2.0, 4.0, 54.0], uv_side=uv_steel),   # East/West rim
        box_all([32.0, 12.0, -27.0], [2.0, 4.0, 54.0], uv_side=uv_steel),    # West/East rim

        # Under-table structural apron & power housing (strictly below Y=12.2 felt)
        box_all([-30.5, 9.0, -25.5], [61.0, 3.16, 51.0], uv_side=uv_dark_metal),

        # 4 Heavy Bolted Industrial Corner Legs (Y = 1.0 .. 11.98, strictly under Y=12.0 rim)
        box_all([-33.2, 1.0, -28.2], [3.2, 10.98, 3.2], uv_side=uv_steel),
        box_all([30.0, 1.0, -28.2], [3.2, 10.98, 3.2], uv_side=uv_steel),
        box_all([-33.2, 1.0, 25.0], [3.2, 10.98, 3.2], uv_side=uv_steel),
        box_all([30.0, 1.0, 25.0], [3.2, 10.98, 3.2], uv_side=uv_steel),

        # 4 Steel Foot Plates (Y = 0.0 .. 0.98, strictly under Y=1.0 legs)
        box_all([-33.8, 0.0, -28.8], [4.4, 0.98, 4.4], uv_side=uv_dark_metal),
        box_all([29.4, 0.0, -28.8], [4.4, 0.98, 4.4], uv_side=uv_dark_metal),
        box_all([-33.8, 0.0, 24.4], [4.4, 0.98, 4.4], uv_side=uv_dark_metal),
        box_all([29.4, 0.0, 24.4], [4.4, 0.98, 4.4], uv_side=uv_dark_metal),

        # Lower Steel Cross-Braces strictly between inner leg faces (zero clipping with legs!)
        box_all([-29.98, 2.6, -27.3], [59.96, 1.6, 1.4], uv_side=uv_dark_metal),
        box_all([-29.98, 2.6, 25.9], [59.96, 1.6, 1.4], uv_side=uv_dark_metal),
        box_all([-32.3, 2.6, -24.98], [1.4, 1.6, 49.96], uv_side=uv_dark_metal),
        box_all([30.9, 2.6, -24.98], [1.4, 1.6, 49.96], uv_side=uv_dark_metal),
    ]

    gun_rest_cubes = [
        # Subtle low-profile steel rail cradle oriented East-West cleanly above Y=15.10 felt
        box_all([-9.0, 15.12, -2.8], [18.0, 0.30, 0.6], uv_side=uv_dark_metal),
        box_all([-9.0, 15.12, 2.2], [18.0, 0.30, 0.6], uv_side=uv_dark_metal),
    ]

    # Wide North & South supply hatches cleanly outside Z=+-25.5 apron (zero clipping!)
    hatch_north_cubes = [
        box_all([-22.0, 6.2, -26.4], [44.0, 5.2, 0.8], uv_side=uv_dark_metal),
    ]
    hatch_south_cubes = [
        box_all([-22.0, 6.2, 25.6], [44.0, 5.2, 0.8], uv_side=uv_dark_metal),
    ]

    # Expanded 8-shell Retractable shell tray on East center wing (Bedrock X=[-29.0..-13.0] -> World X=[+13.0..+29.0], Z=[-4.6..+4.6])
    # Zero overlap with any of the 16 item slots (|Z| >= 7.8) or the West CRT monitor!
    shell_tray_cubes = [
        box_all([-28.5, 13.0, -4.1], [15.0, 1.4, 8.2], uv_side=uv_dark_metal, uv_top=uv_tray),
        box_all([-29.0, 13.2, -4.6], [16.0, 1.5, 0.5], uv_side=uv_steel),
        box_all([-29.0, 13.2, 4.1], [16.0, 1.5, 0.5], uv_side=uv_steel),
        box_all([-29.0, 13.2, -4.1], [0.5, 1.5, 8.2], uv_side=uv_steel),
        box_all([-13.5, 13.2, -4.1], [0.5, 1.5, 8.2], uv_side=uv_steel),
    ]

    # Iconic Buckshot Roulette Side-Mounted Retro CRT Monitor mounted cleanly on top of West rim (Bedrock X=[+27.8..+33.8], Y=16.02+)
    monitor_cubes = [
        # Pedestal mount bolted strictly on top of Y=16.0 rim (zero clipping with rim/felt!)
        box_all([28.4, 16.02, -4.6], [5.4, 1.0, 9.2], uv_side=uv_dark_metal),
        # Main CRT boxy housing
        {
            "origin": [27.8, 17.04, -5.4],
            "size": [6.0, 6.2, 10.8],
            "uv": {
                "north": face_uv(*uv_crt_case),
                "south": face_uv(*uv_crt_case),
                "east": face_uv(*uv_crt_case),
                "west": face_uv(*uv_crt_screen),  # Glowing CRT glass faces inward toward both players!
                "up": face_uv(uv_crt_case[0] + uv_crt_case[2], uv_crt_case[1] + uv_crt_case[3], -uv_crt_case[2], -uv_crt_case[3]),
                "down": face_uv(uv_crt_case[0] + uv_crt_case[2], uv_crt_case[1] + uv_crt_case[3], -uv_crt_case[2], -uv_crt_case[3]),
            },
        },
        # Top anti-glare CRT visor hood cleanly positioned in front of CRT bezel
        box_all([26.58, 22.64, -5.4], [1.2, 0.6, 10.8], uv_side=uv_steel),
    ]

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": "geometry.roulette_table",
                    "texture_width": TEX_W,
                    "texture_height": TEX_H,
                    "visible_bounds_width": 6,
                    "visible_bounds_height": 3,
                    "visible_bounds_offset": [0, 0.85, 0],
                },
                "bones": [
                    {"name": "root", "pivot": [0, 0, 0]},
                    {"name": "table_body", "parent": "root", "pivot": [0, 0, 0], "cubes": table_cubes},
                    {"name": "gun_rest", "parent": "root", "pivot": [0, 15.12, 0], "cubes": gun_rest_cubes},
                    {"name": "item_hatch_north", "parent": "root", "pivot": [0, 6.2, -26.0], "cubes": hatch_north_cubes},
                    {"name": "item_hatch_south", "parent": "root", "pivot": [0, 6.2, 26.0], "cubes": hatch_south_cubes},
                    {"name": "item_hatch_east", "parent": "root", "pivot": [-30.5, 6.2, 0]},
                    {"name": "item_hatch_west", "parent": "root", "pivot": [30.5, 6.2, 0]},
                    {"name": "shell_tray", "parent": "root", "pivot": [-21.0, 13.0, 0.0], "cubes": shell_tray_cubes},
                    {"name": "monitor_screen", "parent": "root", "pivot": [30.8, 17.0, 0.0], "cubes": monitor_cubes},
                ],
            }
        ],
    }

    os.makedirs(os.path.dirname(OUT_GEO), exist_ok=True)
    with open(OUT_GEO, "w", encoding="utf-8") as f:
        json.dump(geo, f, indent=2)


if __name__ == "__main__":
    build_texture()
    build_geo()
    print("Generated Buckshot Roulette table geo & texture successfully.")

# 《恶魔轮盘》三段式地下夜店与密室场景（原点 ~0 ~0 ~0 为参考基准，南为 +Z，东为 +X）
# 1. 外壳（X=0..14, Y=-4..8, Z=-3..22）
fill ~0 ~-4 ~-3 ~14 ~8 ~22 minecraft:deepslate_bricks
fill ~1 ~1 ~-2 ~13 ~7 ~12 minecraft:air

# 2. 北侧庄家无尽黑暗深渊（Z=-3..3）
fill ~0 ~0 ~-3 ~14 ~8 ~3 minecraft:black_concrete
fill ~2 ~1 ~-2 ~12 ~6 ~3 minecraft:air
fill ~1 ~1 ~3 ~2 ~7 ~3 minecraft:polished_basalt[axis=y]
fill ~12 ~1 ~3 ~13 ~7 ~3 minecraft:polished_basalt[axis=y]
fill ~3 ~6 ~3 ~11 ~7 ~3 minecraft:polished_blackstone_bricks
fill ~3 ~5 ~3 ~11 ~5 ~3 minecraft:waxed_oxidized_cut_copper
fill ~3 ~1 ~2 ~3 ~4 ~2 minecraft:chain[axis=y]
fill ~11 ~1 ~2 ~11 ~4 ~2 minecraft:chain[axis=y]
fill ~3 ~5 ~4 ~3 ~7 ~4 minecraft:chain[axis=y]
fill ~11 ~5 ~4 ~11 ~7 ~4 minecraft:chain[axis=y]
setblock ~3 ~4 ~4 minecraft:soul_lantern[hanging=true]
setblock ~11 ~4 ~4 minecraft:soul_lantern[hanging=true]

# 3. 中央赌局密室：格栅电缆井地板、除颤仪机站、CRT 电子机柜与笼式顶灯（Z=4..12）
fill ~1 ~0 ~4 ~13 ~0 ~12 minecraft:deepslate_tiles
fill ~3 ~-1 ~5 ~11 ~-1 ~10 minecraft:black_concrete
fill ~4 ~0 ~5 ~10 ~0 ~9 minecraft:waxed_oxidized_copper_grate
setblock ~5 ~-1 ~6 minecraft:waxed_oxidized_copper_bulb[lit=true]
setblock ~9 ~-1 ~6 minecraft:waxed_oxidized_copper_bulb[lit=true]
setblock ~5 ~-1 ~8 minecraft:waxed_oxidized_copper_bulb[lit=true]
setblock ~9 ~-1 ~8 minecraft:waxed_oxidized_copper_bulb[lit=true]
fill ~6 ~0 ~6 ~8 ~0 ~8 minecraft:polished_blackstone
setblock ~7 ~0 ~7 minecraft:chiseled_polished_blackstone
setblock ~7 ~0 ~9 minecraft:chiseled_polished_blackstone
setblock ~7 ~0 ~5 minecraft:chiseled_polished_blackstone
fill ~3 ~0 ~4 ~11 ~0 ~4 minecraft:chiseled_tuff_bricks
fill ~3 ~0 ~10 ~11 ~0 ~10 minecraft:chiseled_tuff_bricks
fill ~3 ~0 ~5 ~3 ~0 ~9 minecraft:chiseled_tuff_bricks
fill ~11 ~0 ~5 ~11 ~0 ~9 minecraft:chiseled_tuff_bricks

fill ~2 ~7 ~5 ~12 ~7 ~5 minecraft:polished_basalt[axis=x]
fill ~2 ~7 ~9 ~12 ~7 ~9 minecraft:polished_basalt[axis=x]
fill ~1 ~7 ~7 ~3 ~7 ~7 minecraft:polished_basalt[axis=x]
fill ~11 ~7 ~7 ~13 ~7 ~7 minecraft:polished_basalt[axis=x]
fill ~4 ~7 ~7 ~6 ~7 ~7 minecraft:chain[axis=x]
fill ~8 ~7 ~7 ~10 ~7 ~7 minecraft:chain[axis=x]
setblock ~7 ~7 ~7 minecraft:redstone_block
setblock ~6 ~6 ~7 minecraft:iron_trapdoor[facing=east,half=top,open=false,powered=false,waterlogged=false]
setblock ~8 ~6 ~7 minecraft:iron_trapdoor[facing=west,half=top,open=false,powered=false,waterlogged=false]
setblock ~7 ~6 ~6 minecraft:iron_trapdoor[facing=south,half=top,open=false,powered=false,waterlogged=false]
setblock ~7 ~6 ~8 minecraft:iron_trapdoor[facing=north,half=top,open=false,powered=false,waterlogged=false]
setblock ~7 ~6 ~7 minecraft:redstone_lamp[lit=true]

# 东侧高压医疗除颤仪机柜 & 西侧复古 CRT 电子机架
fill ~12 ~1 ~5 ~12 ~3 ~9 minecraft:chiseled_tuff
setblock ~12 ~2 ~6 minecraft:blast_furnace[facing=west]
setblock ~12 ~2 ~8 minecraft:blast_furnace[facing=west]
setblock ~12 ~2 ~7 minecraft:waxed_weathered_copper_bulb[lit=true]
setblock ~12 ~3 ~7 minecraft:observer[facing=west]
setblock ~12 ~4 ~6 minecraft:lightning_rod[facing=up]
setblock ~12 ~4 ~8 minecraft:lightning_rod[facing=up]
fill ~10 ~1 ~7 ~11 ~1 ~7 minecraft:chain[axis=x]

fill ~2 ~1 ~5 ~2 ~3 ~9 minecraft:chiseled_tuff
setblock ~2 ~2 ~6 minecraft:crafter
setblock ~2 ~2 ~8 minecraft:smoker[facing=east]
setblock ~2 ~2 ~7 minecraft:observer[facing=east]
setblock ~2 ~3 ~7 minecraft:lodestone
fill ~2 ~4 ~6 ~2 ~5 ~8 minecraft:iron_bars
fill ~3 ~1 ~7 ~4 ~1 ~7 minecraft:chain[axis=x]

# 4. 恶魔之门隔断墙（Z=13）与地下夜店深渊悬空铁网走廊（Z=14..17）
fill ~1 ~1 ~13 ~13 ~7 ~13 minecraft:polished_blackstone_bricks
fill ~5 ~1 ~13 ~5 ~4 ~13 minecraft:polished_basalt[axis=y]
fill ~9 ~1 ~13 ~9 ~4 ~13 minecraft:polished_basalt[axis=y]
fill ~5 ~4 ~13 ~9 ~4 ~13 minecraft:waxed_weathered_cut_copper
fill ~6 ~0 ~13 ~8 ~0 ~13 minecraft:waxed_weathered_cut_copper
fill ~6 ~1 ~13 ~8 ~3 ~13 minecraft:air

fill ~1 ~-3 ~14 ~13 ~6 ~17 minecraft:air
fill ~1 ~7 ~14 ~13 ~7 ~17 minecraft:deepslate_tiles
fill ~1 ~-4 ~14 ~13 ~-4 ~17 minecraft:sea_lantern
fill ~1 ~-3 ~14 ~4 ~-3 ~17 minecraft:magenta_stained_glass
fill ~10 ~-3 ~14 ~13 ~-3 ~17 minecraft:cyan_stained_glass
fill ~5 ~-3 ~14 ~9 ~-3 ~17 minecraft:purple_stained_glass
fill ~5 ~0 ~14 ~5 ~0 ~17 minecraft:polished_blackstone_bricks
fill ~9 ~0 ~14 ~9 ~0 ~17 minecraft:polished_blackstone_bricks
fill ~6 ~0 ~14 ~8 ~0 ~17 minecraft:waxed_weathered_copper_grate
fill ~5 ~1 ~14 ~5 ~2 ~17 minecraft:iron_bars
fill ~9 ~1 ~14 ~9 ~2 ~17 minecraft:iron_bars

# 5. 南侧脏旧瓷砖洗手间起点（Z=18..22）
fill ~3 ~0 ~18 ~11 ~5 ~22 minecraft:tuff_bricks
fill ~4 ~1 ~18 ~10 ~4 ~21 minecraft:air
fill ~6 ~1 ~18 ~8 ~3 ~18 minecraft:air
fill ~4 ~0 ~19 ~10 ~0 ~21 minecraft:calcite
setblock ~10 ~1 ~20 minecraft:water_cauldron[level=3]
setblock ~10 ~2 ~20 minecraft:tripwire_hook[facing=west]
fill ~11 ~2 ~19 ~11 ~3 ~21 minecraft:tinted_glass
setblock ~4 ~1 ~19 minecraft:smooth_stone_slab[type=top]
setblock ~4 ~1 ~20 minecraft:smooth_stone_slab[type=top]
setblock ~4 ~2 ~19 minecraft:brewing_stand
setblock ~4 ~2 ~20 minecraft:observer[facing=east]
setblock ~7 ~4 ~20 minecraft:waxed_weathered_copper_bulb[lit=true]

# 6. 明暗对比聚光照明（桌面高亮清晰，四周压暗，北侧深渊全黑）
fill ~6 ~3 ~6 ~8 ~3 ~8 minecraft:light[level=14,waterlogged=false]
fill ~5 ~3 ~5 ~9 ~3 ~9 minecraft:light[level=11,waterlogged=false]
setblock ~7 ~2 ~5 minecraft:light[level=11,waterlogged=false]
setblock ~7 ~3 ~12 minecraft:light[level=9,waterlogged=false]
setblock ~7 ~3 ~15 minecraft:light[level=9,waterlogged=false]
setblock ~7 ~3 ~19 minecraft:light[level=9,waterlogged=false]

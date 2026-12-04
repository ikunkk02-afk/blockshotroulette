# Blockshot Roulette 赌局房间

适用于 Minecraft Java 1.21.1。房间外包围盒为 `15 × 9 × 19`（X、Y、Z），本地原点是西北角的地板方块。`+X` 朝东，`+Z` 朝南。地板方块位于 `Y=0`，其上表面为玩家脚部所在的 `Y=1`。

## 生成

1. 将整个 `roulette_room_datapack` 文件夹放进测试存档的 `datapacks`，使 `pack.mcmeta` 直接位于该文件夹内。在游戏里执行 `/reload`。
2. 选一个空白位置作为西北角原点，并确保整个施工区域所在的区块已加载。把下面的 `100 64 200` 换成你的原点坐标，执行一次即可。

   ```mcfunction
   /execute positioned 100 64 200 run function blockshotroulette:roulette_room
   ```

   函数会清空并重建原点到偏移 `(14,8,18)` 的区域。函数文件中的命令直接以 `fill` 或 `setblock` 开头。
3. 房间外壳封闭。以这里的示例原点为准，执行 `/tp @s 107.5 65 216.5 180 0` 可从前室面朝门洞预览进场路线。

## 关键锚点

| 项目 | 本地坐标或范围 | 几何与朝向 |
| --- | --- | --- |
| 入场起点 | `(7,1,16)` | 朝北 `-Z`，偏航 `180°`。脚部和头部留空 |
| 恶魔之门 | `X=7, Y=1..3, Z=13` | `1 × 3` 的空气门洞。`Y=4` 是铜门楣 |
| 门后走廊 | `X=6..8, Y=1..3, Z=10..12` | 净宽 `3` 格，保持空气。无碰撞补光位于 `Y=4` |
| 恶魔赌桌 | 中心 `(7,1,7)`，预留 `X=6..8, Y=1..2, Z=6..8` | `18` 格空气 |
| 座位 0 · 主挑战者 | `(7,1,9)` | 朝北 `-Z`，偏航 `180°` |
| 座位 1 · Boss / 2P | `(7,1,5)` | 朝南 `+Z`，偏航 `0°` |
| 座位 2 · 3P 左侧 | `(5,1,7)` | 朝东 `+X`，偏航 `-90°` |
| 座位 3 · 4P 右侧 | `(9,1,7)` | 朝西 `-X`，偏航 `90°` |
| Boss 背景区 | `Z=1..4` | 整块地面齐平。`Z=2` 为铁栏，`Z=1` 为背柱，`Z=3..4` 是栏前展示区 |
| 顶部主聚光灯 | `(7,6,7)` | `minecraft:redstone_lamp[lit=false]`。四边为铁活板门，灯底朝下敞开 |

四个座位的 `Y=1..2` 都是空气，正下方为完整地板方块。表中偏航值用于传送或座位初始化。原版方块结构只记录方块状态。

## 建筑方块

下表数量为房间生成完成后的实际方块数。所有 ID 的命名空间均为 `minecraft`。

| 方块 ID | 数量 | 用途 |
| --- | ---: | --- |
| `deepslate_tiles` | 535 | 地板、封顶和入场低顶 |
| `deepslate_bricks` | 470 | 围墙与走廊 |
| `cracked_deepslate_bricks` | 56 | 大厅侧墙及前室后墙 |
| `polished_blackstone` | 87 | 赌桌地面、走廊顶和北侧背景地面 |
| `polished_blackstone_bricks` | 556 | 设备墙、门墙、栏框和地面边缘 |
| `chiseled_polished_blackstone` | 2 | 赌桌南北轴线地面 |
| `polished_basalt` | 52 | 门框、暗柱和灯架横梁 |
| `waxed_oxidized_cut_copper` | 16 | 走廊低顶嵌条、对赌区嵌边和栏框 |
| `waxed_weathered_cut_copper` | 6 | 门楣与门槛嵌条 |
| `iron_bars` | 35 | 审判背景、排风栏和前室格栅 |
| `chain` | 12 | 灯架拉链与背景悬链 |
| `iron_trapdoor` | 4 | 主灯罩边缘 |
| `redstone_lamp` | 1 | 默认熄灭的主聚光灯 |
| `light` | 57 | 原版隐形补光，其中 53 个等级 5，4 个等级 4 |

## 导出 `roulette_room.nbt`

1. 把结构方块放在房间原点西边一格，即本地 `(-1,0,0)`。示例世界坐标为 `(99,64,200)`。在结构方块界面切到「保存」模式。
2. 结构名称填写 `blockshotroulette:roulette_room`。相对位置按 X、Y、Z 填 `1,0,0`，结构大小填 `15,9,19`，关闭「包含实体」。
3. 点击「保存」。文件位于存档的 `generated/blockshotroulette/structures/roulette_room.nbt`。如果要随 1.21.1 模组打包，资源目录使用 `data/blockshotroulette/structure/roulette_room.nbt`。

# Blockshot Roulette 资产接入

各资产的 `.bbmodel` 工程内嵌 PNG 与可编辑动画。运行时资源位于 `src/main/resources/assets/blockshotroulette`。坐标以 16 像素为一格，`-Z` 朝北。尺寸以静态姿态计算，动画可伸出静态包围盒。

| 资产 | 几何文件 | 动画文件 | 贴图路径 |
| --- | --- | --- | --- |
| `devil_door` | `geo/devil_door.geo.json` | `animations/devil_door.animation.json` | `textures/block/devil_door.png` |
| `roulette_table` | `geo/roulette_table.geo.json` | `animations/roulette_table.animation.json` | `textures/block/roulette_table.png` |
| `shotgun` | `geo/shotgun.geo.json` | `animations/shotgun.animation.json` | `textures/item/shotgun.png` |
| `shotgun_shell` | `geo/shotgun_shell.geo.json` | `animations/shotgun_shell.animation.json` | `textures/item/shell_live.png`、`shell_blank.png`、`shell_unknown.png` |
| `waiver` | `geo/waiver.geo.json` | `animations/waiver.animation.json` | `textures/item/waiver.png` |
| `item_spyglass` | `geo/item_spyglass.geo.json` | `animations/item_spyglass.animation.json` | `textures/item/item_spyglass.png` |
| `item_milk_bucket` | `geo/item_milk_bucket.geo.json` | `animations/item_milk_bucket.animation.json` | `textures/item/item_milk_bucket.png` |
| `item_handsaw` | `geo/item_handsaw.geo.json` | `animations/item_handsaw.animation.json` | `textures/item/item_handsaw.png` |
| `item_chains` | `geo/item_chains.geo.json` | `animations/item_chains.animation.json` | `textures/item/item_chains.png` |

表中三份 `shell_*.png` 位于同一个 `textures/item` 目录，共用同一 UV。所有动画以文件中的短名调用，例如 `hatch_open`。

## `roulette_table`

双人桌沿 Z 轴布置，北席为 Boss / 对手，南席为主挑战者。静态外包围盒 `X/Z=-22..22`、`Y=0..16`。中央枪槽沿 Z 轴，南北桌端各有 4 个浅槽和 1 块可弹开的供给盖板。两块盖板全程处在 `48 × 48` px 的占地范围。东北角 `monitor_screen` 为嵌入式 CRT，东南角 `shell_tray` 升起时比收回姿态高 `2.45 px`。

`item_hatch_east` 与 `item_hatch_west` 为兼容现有动画保留为空骨骼。桌面道具位置只使用南北两排槽位。按模型渲染坐标，两排槽位中心的 X 分别为 `-9.375`、`-3.725`、`3.725`、`9.375`，北排 `Z=-16.76`，南排 `Z=16.76`，槽底 `Y=15.07`。

| 动画 | 秒 | 循环方式及事件 |
| --- | ---: | --- |
| `idle` | 1.00 | `true` |
| `hatch_open` | 0.60 | `hold_on_last_frame`，`0.10 s` 音效 `hatch_open` |
| `hatch_close` | 0.50 | `hold_on_last_frame` |
| `tray_present` | 0.60 | `hold_on_last_frame` |
| `tray_hide` | 0.50 | `hold_on_last_frame` |

盖板和托盘各用独立骨骼，可由两个控制器同时保持不同状态。

## `shotgun` 与 `shotgun_shell`

`shotgun` 的静态尺寸为宽 `4 px`、高 `6 px`、长 `26 px`，原点的地面在 `Y=0`，主轴心为 `(0,3,0)`。枪口朝北。隐藏 `barrel_tip` 即移除前段外观。`muzzle_locator` 与 `eject_locator` 是无几何骨骼，抛壳点位于模型右侧。手锯状态若仍使用原 `muzzle_locator` 矩阵，可沿随枪转动的本地 `+Z` 把枪口特效后移约 `6.82 px`，以贴合短枪口。

拿取、瞄准和放回走 `root` 姿态轨道。击发、拉栓和装弹走 `gun_body` 及子骨骼的动作轨道。Java 负责席位的世界偏航。`aim_self` 叠加一次本地 `180°` 翻转。直接从自瞄切到 `put_down` 时，可由姿态控制器从当前角度混合到收枪轨道的首帧。

| 动画 | 秒 | 循环方式及事件 |
| --- | ---: | --- |
| `idle_table` | 1.00 | `true` |
| `pickup` | 0.45 | `hold_on_last_frame`，`0.10 s` 音效 `gun_pickup` |
| `aim_target` | 0.35 | `hold_on_last_frame` |
| `aim_self` | 0.55 | `hold_on_last_frame` |
| `fire_live` | 0.50 | `false`，`0.04 s` 音效 `shot_live` 与 `muzzle_locator` 粒子 `muzzle_flash` |
| `fire_blank` | 0.30 | `false`，`0.04 s` 音效 `shot_blank` |
| `pump_eject` | 0.55 | `false`，`0.15 s` 音效 `pump_back` 与 `eject_locator` 事件 `eject_shell`，`0.35 s` 音效 `pump_forward` |
| `reload_one` | 0.40 | `false`，`0.18 s` 音效 `shell_insert` |
| `put_down` | 0.40 | `hold_on_last_frame` |

`eject_shell` 写在 `particle_effects` 中，Java 可在该回调按 `eject_locator` 生成弹壳模型。弹壳尺寸为 `2 × 2 × 5 px`。`idle` 长 `1.00 s`、循环。`eject_spin` 长 `0.70 s`，翻滚后停在落点并保持末帧。

## `waiver` 签名区

纸尺寸为宽 `10 px`、厚 `0.5 px`、长 `13 px`。纸底 `Y=0.2`，顶面 `Y=0.7`。印章默认藏在纸面以内，`stamp_confirm` 在 `0.10 s` 将红色印章升到纸面上方，`slide_to_boss` 带章收回。

| 签名映射 | 值 |
| --- | --- |
| `waiver.png` 尺寸 | `128 × 128` |
| 顶面整个 UV 岛 | `[4,44) × [4,56)` |
| 可画签名的像素区域 | **`x=[7,41)`，`y=[41,52)`**，即 **34 × 11 px** |
| 归一化 U 和 V | `U=[7/128,41/128)`，`V=[41/128,52/128)` |
| 签名区在静态纸面的模型范围 | `X=-4.25..4.25`，`Z=2.75..5.5`，`Y=0.7` |

像素坐标以 PNG 左上角为原点，右和下边界为开区间。U 向右对应模型 `+X`，V 向下对应模型 `+Z`。

| 动画 | 秒 | 循环方式及事件 |
| --- | ---: | --- |
| `slide_to_player` | 0.75 | `hold_on_last_frame`，`0.10 s` 音效 `paper_slide` |
| `signing_idle` | 1.00 | `true` |
| `stamp_confirm` | 0.45 | `hold_on_last_frame`，`0.10 s` 音效 `waiver_stamp` |
| `slide_to_boss` | 0.65 | `hold_on_last_frame`，`0.05 s` 音效 `paper_slide` |

## 桌面道具 · 望远镜和迷你牛奶桶

两件道具的 `root` 和 `item_main` 轴心都在 `(0,0,0)`，底面为 `Y=0`。将原点放在桌槽底部中心。默认正面朝 `-Z`。`idle` 和 `hover` 循环，周期分别为 `1.00 s` 和 `1.20 s`。`hover` 通过主体上浮 `1.05–1.43 px`、轻微摆动和可见的像素亮点反馈。

| 道具 | 静态宽 × 深 × 高 | `use` 时长 | 音效时刻及动作 |
| --- | --- | ---: | --- |
| `item_spyglass` | `2.44 × 5.06 × 2.61 px` | `0.82 s` | `0.28 s` 触发 `item_use`。举镜，伸出镜筒并拧动对焦环 |
| `item_milk_bucket` | `4.43 × 4.08 × 5.13 px` | `0.94 s` | `0.34 s` 触发 `item_use`。提起并倾桶，提梁回摆，液面下降并倒出像素奶流 |

`use` 的 `loop` 为 `false`。从项目根目录运行下方命令可用 Pillow 重生成两张 PNG。追加道具 ID 可以指定其中一张。

```powershell
python art/table_props/generate_textures.py
```

## 桌面道具 · 下界合金手锯和铁锁链手铐

原点置于桌槽底部中心。两个道具的 `root` 和 `item_main` 轴心均为 `(0,0,0)`，底部为 `Y=0`。`idle` 循环周期为 `1.00 s`。`hover` 循环周期为 `1.20 s`，上浮 `1.05–1.43 px` 并显示像素亮点。

| 道具 | 静态宽 × 深 × 高 | `use` 时长 | 音效时刻及动作 |
| --- | --- | ---: | --- |
| `item_handsaw` | `1.66 × 5.15 × 3.03 px` | `0.88 s` | `0.26 s` 首次向前拉锯时触发 `item_use`，之后完成往复锯切 |
| `item_chains` | `2.28 × 5.08 × 0.76 px` | `0.94 s` | 甩开锁链与两端铐环，`0.46 s` 双铐扣合并触发 `item_use` |

两段 `use` 的 `loop` 均为 `false`。从项目根目录运行下方命令可重生成本批两张 PNG。

```powershell
python art/table_props/generate_textures.py --batch 2
```

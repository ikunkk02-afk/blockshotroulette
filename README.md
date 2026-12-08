<p align="center">
  <img src="art/icon.png" width="180" alt="Blockshot Roulette Logo" />
</p>

<h1 align="center">Blockshot Roulette（恶魔轮盘）</h1>

<p align="center">
  <a href="https://www.minecraft.net/"><img src="https://img.shields.io/badge/Minecraft-1.21.1-62B47A?logo=minecraft&logoColor=white" alt="Minecraft" /></a>
  <a href="https://neoforged.net/"><img src="https://img.shields.io/badge/NeoForge-21.1.268+-D96B27" alt="NeoForge" /></a>
  <a href="https://github.com/bernie-g/geckolib"><img src="https://img.shields.io/badge/GeckoLib-4.7+-4A90E2" alt="GeckoLib" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="License: MIT" /></a>
</p>

将《Buckshot Roulette（恶魔轮盘）》的全 3D 沉浸式桌面心理博弈完整带入 **Minecraft 1.21.1（NeoForge）**！  
你可以随时与 **好友展开 1v1 PvP**，或用恶魔生死契约拉上 **末影龙、凋灵、监守者及任意敌对生物** 坐上恶魔赌桌，在实弹与空包弹之间进行高风险生死博弈。

> **Blockshot Roulette** brings full 3D *Buckshot Roulette* tabletop gameplay into Minecraft 1.21.1 (NeoForge) with GeckoLib 4 animations, 8 tabletop tactical items, 3D waiver signing, Boss contracts, Death Duel stakes, 2-player PvP, and ReplayMod / third-person camera compatibility.

---

## ✨ 核心特性

- **全 3D 沉浸式桌面演出（GeckoLib 4）**
  - 3D 恶魔赌桌（嵌入式 CRT 生命值监视器、弹开式道具供给盒、弹壳托盘）与 6-DOF 运镜镜头；
  - 恶魔之门踹门过场、3D 霰弹枪拿取 / 瞄准对手 / 自瞄 / 击发 / 拉栓退壳动画与完整音效、动态 BGM；
  - **纯 3D 生死状签署台**：无模糊遮罩，支持直接在 3D 热敏纸面上打字输入或鼠标左键手绘签名并按印立契；
  - **回放与自由视角兼容**：原生兼容 ReplayMod / ReforgedPlayMod 录像回放及 F5 第三人称视角，方便录制与二次创作。
- **Boss / 怪物对赌 & 好友 PvP**
  - **一键快速开局**：默认按下 **`F7`**（可在按键绑定中修改）即可对附近的 Boss、敌对生物或好友直接开局；
  - **恶魔生死契约**：右键锁定世界中的末影龙、凋灵、监守者或任意敌对生物，再右键赌桌请其入座；潜行+右键可切换内置预设对手（恶魔庄家 / 末影龙 / 凋灵 / 监守者 / 深渊强敌）；
  - **双人 PvP**：好友右键恶魔赌桌即可入座展开 1v1 心理博弈。
- **普通对赌 & 死亡对决（恶魔兴奋剂）**
  - **普通模式**：玩家获胜后扣除目标 Boss 1/3 最大生命值（完整兼容原版末影龙多部位与死亡阶段）；
  - **死亡对决**：踹门前选择注射或使用 **恶魔兴奋剂** 激活——玩家胜则 Boss 当场击杀，败则玩家当场毙命；
  - 内置安全保护机制：对局中死亡会保留掉落物并在重生后自动归还且传回原位置；中途断线退出也会自动送回原世界坐标。
- **专属维度 & 一键密室**
  - 内置独立维度 `blockshotroulette:roulette_room`，并配备 **恶魔密室蓝图杖** 与 `/roulette buildroom` 指令一键生成 `15 × 9 × 19` 工业夜店风恶魔密室。

---

## 🎲 8 种 3D 桌面道具

| 道具 | 英文名 | 效果 |
| --- | --- | --- |
| **望远镜** | Spyglass | 窥探当前膛内是实弹还是空包弹 |
| **迷你牛奶桶** | Mini Milk Bucket | 拉栓退出当前膛内的一发子弹 |
| **下界合金手锯** | Netherite Handsaw | 锯短枪管，下一发实弹伤害翻倍（2 格） |
| **铁锁链手铐** | Iron Chains | 束缚对手，使其跳过下一回合 |
| **金苹果** | Golden Apple | 恢复 1 格生命值 |
| **红石逆转器** | Redstone Inverter | 悄然翻转当前膛内子弹的实/空属性 |
| **窃取末影珍珠** | Thief Ender Pearl | 偷取对手桌面一件道具并立即发动 |
| **迷你不死图腾** | Mini Totem of Undying | 展开护盾，抵挡下一次致命实弹伤害 |

---

## 📦 安装要求

1. **Minecraft**: `1.21.1`
2. **Mod Loader**: **NeoForge** `21.1.268` 或更高版本
3. **前置模组（必装）**: **GeckoLib 4**（`geckolib-neoforge-1.21.1` `>= 4.7`，测试版本 `4.7.3`）
4. 前往 [Releases](https://github.com/ikunkk02-afk/blockshotroulette/releases) 下载最新版本的 `blockshotroulette-*.jar`，与 GeckoLib 一起放入游戏目录的 `mods/` 文件夹即可。

---

## 🎮 游玩指南

### 1. 快速开始
- **方式 A（随时随地开局）**：靠近任意敌对生物、Boss（如末影龙、凋灵、监守者）或好友，准星对准目标后按下 **`F7`** 即可直接进入恶魔轮盘对决。
- **方式 B（专属密室维度）**：输入 `/roulette room` 进入专属赌局维度密室，结束或想离开时输入 `/roulette return` 返回原世界位置。
- **方式 C（自建密室 & 契约对赌）**：
  1. 从创造模式物品栏 **「恶魔轮盘 · Blockshot Roulette」** 取出 **恶魔密室蓝图杖** 右键使用（或执行 `/roulette buildroom`），一键生成完整密室；
  2. 使用 **恶魔生死契约** 绑定目标 Boss，再右键恶魔赌桌（或直接踢开恶魔之门进入默认庄家对局）；
  3. 在恶魔之门前选择是否注射 **恶魔兴奋剂**（普通模式 / 死亡对决），踹门入座并签署 3D 生死状后正式开局！

### 2. 桌面对局操作
- 轮到你的回合时，直接将准星移到桌面 3D 道具上悬停查看说明，点击即可使用；
- 点击桌面中央的 3D 霰弹枪拿起武器，随后在无遮罩瞄准界面选择射击 **对手** 或 **自己**（向自己发射空包弹可保留回合）。

### 3. 常用指令

| 指令 | 说明 |
| --- | --- |
| `/roulette room` | 传送进入恶魔轮盘专属维度密室 |
| `/roulette return` | 返回进入密室前的原世界坐标 |
| `/roulette buildroom` | 在当前位置一键生成 `15 × 9 × 19` 恶魔轮盘密室 |
| `/roulette start [mode]` | 在附近 20 格内的赌桌直接开局，支持 `dealer` / `pvp` / `ender_dragon` / `wither` / `warden` |
| `/roulette kickdoor` | 触发附近恶魔之门的踹门入场过场 |
| `/roulette waiver` | 触发附近赌桌的 3D 生死状签署仪式 |
| `/roulette stimulant` | 为自己激活下一场的死亡对决状态 |
| `/roulette reset` | 重置附近赌桌的对局状态 |

---

## 🛠️ 从源码构建

需要安装 **JDK 21**。

```bash
git clone https://github.com/ikunkk02-afk/blockshotroulette.git
cd blockshotroulette
./gradlew build
```

Windows PowerShell：

```powershell
.\gradlew.bat build
```

构建完成后，模组 JAR 位于 `build/libs/blockshotroulette-<version>.jar`。

### 仓库结构说明
- `src/` — NeoForge 模组 Java 源码、GeckoLib 模型/动画/贴图、音效与维度数据
- `art/` — Blockbench (`.bbmodel`) 美术源文件、贴图生成脚本与资产接入文档（详见 [art/README.md](art/README.md)）
- `roulette_room_datapack/` — 独立的原版 1.21.1 赌局房间生成数据包（详见 [roulette_room_datapack/README.md](roulette_room_datapack/README.md)）

---

## 📄 开源协议

本项目基于 [MIT License](LICENSE) 开源。  
MDK 模板基础文件沿用 NeoForged MDK 许可说明（详见 [TEMPLATE_LICENSE.txt](TEMPLATE_LICENSE.txt)）。

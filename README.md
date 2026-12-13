# 🏭 Create: Colorful Casing

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-2ea44f?style=flat)]()
[![NeoForge](https://img.shields.io/badge/NeoForge-21.1.x-blue?style=flat)]()
[![License](https://img.shields.io/badge/License-MIT-blue?style=flat)]()

**中文** | [🇬🇧 English](README_EN.md)

为已安装模组中的机壳自动生成玻璃版本，并接入机械动力（Create）的连接纹理与套壳机制。

---

## 📦 关于本模组

本模组为 Minecraft 1.21.1 / NeoForge 的机械动力（Create）附属。它会自动扫描并识别其他模组中添加的机壳，为它们生成精美的玻璃版本，并无缝接入 Create 的渲染与物理机制。

## 🔧 环境要求

| 项目 | 信息 |
|------|------|
| **游戏版本** | Minecraft **1.21.1** |
| **加载器** | NeoForge **21.1.x** |
| **前置模组** | 机械动力 **Create 6.0.x**（必需） |
| **运行环境** | JDK **21** |

## ✨ 主要特性

- **自动发现**：启动时扫描所有模组文件里的 `assets/<ns>/blockstates/*_casing.json`，不依赖加载顺序
- **动态注册**：为每个机壳注册独立的玻璃方块、物品、模型、掉落表
- **逐面采样**：按蒙版采样源机壳贴图，支持 `all` / `end` / `side` 等面组
- **逐面角厚**：每个机壳、每个面组可单独配置四角厚度
- **连接纹理**：接入 Create 的 `CTModel` 与 `CasingConnectivity`
- **套壳变体**：为支持套壳的机壳动态注册 `encased_shaft` / `encased_cogwheel` / `encased_large_cogwheel`
- **创造栏分组**：按来源模组分页，带横幅与标题
- **玻璃特性**：透光、不遮挡、cutout 渲染、不接受红石充能

## 📥 安装方法

1. 安装 NeoForge 21.1.x 与 Create 6.0.x
2. 将 `create_colorful_casing-*.jar` 放入 `mods/` 文件夹
3. 首次启动会自动生成配置文件

## ⚙️ 配置说明

配置文件位于 `config/create_colorful_casing/`：

- `corners.toml`：按源机壳 id 配置四角厚度（tl/tr/bl/br，3–8）
- `hidden_casings.toml`：按源机壳 id 隐藏玻璃版本
- `banners.toml`：覆盖创造栏横幅标题的翻译键

> 💡 修改后按 `F3+T` 重载资源。首次启动会自动写入默认值，无需手动创建。

## 🛠️ 构建说明

```bash
./gradlew build
```

构建产物位于 `build/libs/create_colorful_casing-<version>.jar`。

## 注册 ID 与旧存档

### 附属独立玻璃套壳（实验性）

氧化兼容：玻璃机壳及玻璃包壳管道读取来源的 NeoForge 氧化/涂蜡数据映射，
自然氧化、蜂脾涂蜡、斧头除蜡和刮除氧化层会切换到对应已注册玻璃变体。
操作优先作用于外层源机壳；没有可用机壳转换时作用于内部来源管道，两者分别保留状态。
自然氧化遵守 Patina 1.1.2 的随机氧化配置，管道转换保留连接/轴向/ALT/含水属性。
可选兼容 Patina 1.1.2 铜锈时钟：短按推进外层机壳氧化阶段，长按复用原生阶段/涂蜡选择界面；
时钟仅调整外层机壳，保留内部管道来源，沿用原生网络权限及距离检查。
暂未接入 Patina 的水洗、注液、砂纸等加工配方及批量选择工具。

原版与附属变体现在通过 `EncasingVariants` 统一创建并维护来源目录；管道资源、
所有变体掉落和动力/管道 CT 绑定读取共享目录。类型工厂仍分别负责六向管道、
轴向玻璃管道及动力部件行为，现有注册路径保持不变。规则见 `docs/unified-encasing.md`。

从 `EncasingRegistry` 读取附属的标准套壳关系，为流体管道、齿轮和传动杆注册本模组的独立玻璃方块。
齿轮/传动杆按来源部件和源机壳分别匹配；管道存在标准套壳关系时，可使用已识别的玻璃机壳。
稳定路径包含部件与机壳的完整来源 ID，不再使用附属方块实体上的玻璃外观 NBT。
拆壳、掉落、中键选取和蓝图材料指向来源部件；内部模型读取来源管道或部件。

独立变体使用标准 Create 流体/动力行为，不保证保留附属专属限速、负载、传输或特殊连接规则。
当前动力变体使用普通方块实体渲染后备路径，尚未提供专用 Flywheel visual；特殊内部模型仍需实测。
旧实验外观数据不会自动转换，原附属方块保持原样，可拆壳后重新使用玻璃机壳。
之前的 34/34、101/101 外观 NBT 检查属于已移除方案，不能作为独立变体的验证结果。

开发运行依赖包含 More Cogwheels、Architectury、Creative Cogwheels、Brass Cogwheels、
Gears n' Kinetics、Colorful Pipes 和 Extra Casing。后两者中的部分模型/配方及 Gears n' Kinetics
部分模型存在已观察到的加载问题。没有标准套壳关系的部件不会强行注册玻璃变体。

动态方块和物品的 ID 使用完整来源生成，例如 `create:andesite_casing` 对应
`create_colorful_casing:create/andesite_glass_casing`，不随扫描顺序或其他模组的同名机壳变化。
传动杆、齿轮和管道变体沿用该路径并添加各自后缀。

旧版的短 ID 和带来源前缀的 ID 在归属唯一时自动通过注册表别名迁移。
若多个来源可能对应同一个旧 ID，日志会给出提示，不会猜测归属；此类旧存档需要先备份并人工确认映射。
隐藏机壳仍保留掉落表，避免已放置方块因隐藏配置失去掉落。

## 📄 许可

本项目使用 **MIT License**，详见 [LICENSE](LICENSE)。

套壳模型（`encased_shaft` / `encased_cogwheel` / `encased_large_cogwheel`）衍生自 Create 的模型，Create 同样以 MIT 许可发布。

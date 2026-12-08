# 🏭 Create: Colorful Casing

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-2ea44f?style=flat)]()
[![NeoForge](https://img.shields.io/badge/NeoForge-21.1.x-blue?style=flat)]()
[![License](https://img.shields.io/badge/License-MIT-blue?style=flat)]()

为已安装模组中的机壳自动生成玻璃版本，并接入机械动力（Create）的连接纹理与套壳机制。

Automatically generates glass variants for casings from installed mods, featuring Create's connected textures and encased variants.

---

## 🇨🇳 中文版

### 📦 关于本模组

本模组为 Minecraft 1.21.1 / NeoForge 的机械动力（Create）附属。它会自动扫描并识别其他模组中添加的机壳，为它们生成精美的玻璃版本，并无缝接入 Create 的渲染与物理机制。

### 🔧 环境要求

| 项目 | 信息 |
|------|------|
| **游戏版本** | Minecraft **1.21.1** |
| **加载器** | NeoForge **21.1.x** |
| **前置模组** | 机械动力 **Create 6.0.x**（必需） |
| **运行环境** | JDK **21** |

### ✨ 主要特性

- **自动发现**：启动时扫描所有模组文件里的 `assets/<ns>/blockstates/*_casing.json`，不依赖加载顺序
- **动态注册**：为每个机壳注册独立的玻璃方块、物品、模型、掉落表
- **逐面采样**：按蒙版采样源机壳贴图，支持 `all` / `end` / `side` 等面组
- **逐面角厚**：每个机壳、每个面组可单独配置四角厚度
- **连接纹理**：接入 Create 的 `CTModel` 与 `CasingConnectivity`
- **套壳变体**：为支持套壳的机壳动态注册 `encased_shaft` / `encased_cogwheel` / `encased_large_cogwheel`
- **创造栏分组**：按来源模组分页，带横幅与标题
- **玻璃特性**：透光、不遮挡、cutout 渲染、不接受红石充能

### 📥 安装方法

1. 安装 NeoForge 21.1.x 与 Create 6.0.x
2. 将 `create_colorful_casing-*.jar` 放入 `mods/` 文件夹
3. 首次启动会自动生成配置文件

### ⚙️ 配置说明

配置文件位于 `config/create_colorful_casing/`：

- `corners.toml`：按源机壳 id 配置四角厚度（tl/tr/bl/br，3–8）
- `hidden_casings.toml`：按源机壳 id 隐藏玻璃版本
- `banners.toml`：覆盖创造栏横幅标题的翻译键

> 💡 修改后按 `F3+T` 重载资源。首次启动会自动写入默认值，无需手动创建。

### 🛠️ 构建说明

```bash
./gradlew build
```

构建产物位于 `build/libs/create_colorful_casing-<version>.jar`。

### 📄 许可

本项目使用 **MIT License**，详见 [LICENSE](LICENSE)。

套壳模型（`encased_shaft` / `encased_cogwheel` / `encased_large_cogwheel`）衍生自 Create 的模型，Create 同样以 MIT 许可发布。

---

## 🇬🇧 English

### 📦 About

A Minecraft 1.21.1 / NeoForge addon for Create. It automatically discovers casings added by other mods, generates glass variants for them, and integrates with Create's rendering and mechanical systems.

### 🔧 Requirements

| Item | Info |
|------|------|
| **Minecraft** | **1.21.1** |
| **Loader** | NeoForge **21.1.x** |
| **Dependency** | Create **6.0.x** (required) |
| **Runtime** | JDK **21** |

### ✨ Features

- **Automatic discovery**: scans `assets/<ns>/blockstates/*_casing.json` in every installed mod file, independent of load order
- **Dynamic registration**: registers a separate glass block, item, model and loot table for each casing
- **Per-face sampling**: samples source casing textures through masks, supporting `all` / `end` / `side` face groups
- **Per-face corner thickness**: each casing and face group can be configured independently
- **Connected textures**: integrates Create's `CTModel` and `CasingConnectivity`
- **Encased variants**: dynamically registers `encased_shaft` / `encased_cogwheel` / `encased_large_cogwheel` for supported casings
- **Creative tab grouping**: groups entries by source mod, with banners and titles
- **Glass behavior**: transparent, non-occluding, cutout rendering, not redstone-conductive

### 📥 Installation

1. Install NeoForge 21.1.x and Create 6.0.x
2. Place `create_colorful_casing-*.jar` into the `mods/` folder
3. Configuration files are generated on first launch

### ⚙️ Configuration

Config files are located in `config/create_colorful_casing/`:

- `corners.toml`: per source-casing corner thickness (tl/tr/bl/br, 3–8)
- `hidden_casings.toml`: hide glass variants by source casing id
- `banners.toml`: override creative tab banner translation keys

> 💡 Press `F3+T` after editing. Defaults are written automatically on first launch.

### 🛠️ Building

```bash
./gradlew build
```

The output jar is `build/libs/create_colorful_casing-<version>.jar`.

### 📄 License

This project is licensed under the **MIT License**, see [LICENSE](LICENSE).

The encased models (`encased_shaft` / `encased_cogwheel` / `encased_large_cogwheel`) are derived from Create's models, which are also released under the MIT License.

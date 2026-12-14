# 🏭 Create: Colorful Casing

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-2ea44f?style=flat)]()
[![NeoForge](https://img.shields.io/badge/NeoForge-21.1.x-blue?style=flat)]()
[![License](https://img.shields.io/badge/License-MIT-blue?style=flat)]()

[🇨🇳 中文](README.md) | **English**

Automatically generates glass variants for casings from installed mods, featuring Create's connected textures and encased variants.

---

## 📦 About

A Minecraft 1.21.1 / NeoForge addon for Create. It automatically discovers casings added by other mods, generates glass variants for them, and integrates with Create's rendering and mechanical systems.

## 🔧 Requirements

| Item | Info |
|------|------|
| **Minecraft** | **1.21.1** |
| **Loader** | NeoForge **21.1.x** |
| **Dependency** | Create **6.0.x** (required) |
| **Runtime** | JDK **21** |

## ✨ Features

- **Automatic discovery**: scans `assets/<ns>/blockstates/*_casing.json` in every installed mod file, independent of load order
- **Dynamic registration**: registers a separate glass block, item, model and loot table for each casing
- **Per-face sampling**: samples source casing textures through masks, supporting `all` / `end` / `side` face groups
- **Per-face corner thickness**: each casing and face group can be configured independently
- **Connected textures**: integrates Create's `CTModel` and `CasingConnectivity`
- **Encased variants**: dynamically registers `encased_shaft` / `encased_cogwheel` / `encased_large_cogwheel` for supported casings
- **Creative tab grouping**: groups entries by source mod, with banners and titles
- **Glass behavior**: transparent, non-occluding, cutout rendering, not redstone-conductive

## 📥 Installation

1. Install NeoForge 21.1.x and Create 6.0.x
2. Place `create_colorful_casing-*.jar` into the `mods/` folder
3. Configuration files are generated on first launch

## ⚙️ Configuration

Config files are located in `config/create_colorful_casing/`:

- `corners.toml`: per source-casing corner thickness (tl/tr/bl/br, 3–8)
- `hidden_casings.toml`: hide glass variants by source casing id
- `banners.toml`: override creative tab banner translation keys

> 💡 Press `F3+T` after editing. Defaults are written automatically on first launch.

## 🛠️ Building

```bash
./gradlew build
```

The output jar is `build/libs/create_colorful_casing-<version>.jar`.

Development runs support `-PdevProfile=minimal|patina|all` (default: `all`), with separate runtime
directories. Registration-path unit tests run during the build; game interactions still require
regression checks. See [Development and testing](docs/testing.md) for commands and the checklist.

## Independent addon glass encasing (experimental)

Standard addon encasing relationships are discovered through Create's `EncasingRegistry`.
This mod registers its own independent glass variants for fluid pipes, cogwheels and shafts;
it does not store glass-appearance NBT on addon blocks. Kinetics match the exact source component
and casing relationship. Pipes with a supported standard relationship accept discovered glass casings.
Right-click a supported pipe with a glass casing to encase it; encased pipes are not listed in the creative tab.

Unwrapping, drops, pick block and schematic requirements refer to source components. Internal models
come from the source pipe/component. Variants use standard Create fluid/kinetic behavior and do not
guarantee addon-specific speed, stress, transport or special connection rules. Addon kinetics use a
fallback block-entity renderer without a dedicated Flywheel visual. Legacy experimental appearance
data is not migrated; unwrap the original addon block and reapply a glass casing.

Glass casings and encased pipes read source NeoForge weathering/waxing data maps for natural
weathering, honeycomb waxing and axe scraping/unwaxing. Actions prioritize the outer casing and
fall back to the internal pipe when no outer transition is available. Shared connection, axis,
ALT and waterlogged properties are copied to registered targets. Natural weathering respects
Patina 1.1.2's random-weathering setting.

Optional Patina 1.1.2 clock support advances the outer stage on a short click and reuses the native
stage/wax selection screen on a long hold, preserving internal pipe sources and native network
permission/distance checks. Washing, filling, sandpaper recipes and other bulk-selection tools
are not integrated. With Jade and Patina installed, independent glass-encased pipes display separate
source-pipe and source-casing weathering/wax states. Sources without Patina's state interface do not
receive a guessed state. See [encasing rules](docs/unified-encasing.md) for implementation boundaries
and [the test checklist](docs/testing.md) for validation scope.

## Registry IDs and existing worlds

Generated IDs include the source namespace: `create:andesite_casing` becomes
`create_colorful_casing:create/andesite_glass_casing`. Encased variants append their
suffixes to this path. IDs do not depend on discovery order or other mods' casing names.

Unambiguous legacy short IDs and namespace-prefixed IDs are migrated through registry
aliases. Ambiguous legacy IDs produce a warning and are not guessed; back up these
worlds and confirm their mappings manually before upgrading. Hidden casings retain
their loot tables so existing placed blocks can still drop items.

## 📄 License

This project is licensed under the **MIT License**, see [LICENSE](LICENSE).

The encased models (`encased_shaft` / `encased_cogwheel` / `encased_large_cogwheel`) are derived from Create's models, which are also released under the MIT License.

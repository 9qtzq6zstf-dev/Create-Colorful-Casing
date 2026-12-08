# Create: Colorful Casing

为 Minecraft 1.21.1 / NeoForge 的机械动力（Create）附属模组，自动为已安装模组中的机壳生成玻璃版本，并接入 Create 的连接纹理与套壳机制。

## 环境

- Minecraft 1.21.1
- NeoForge 21.1.x
- Create 6.0.x（必需）
- JDK 21

## 功能

- **自动发现**：启动时扫描所有模组文件里的 `assets/<ns>/blockstates/*_casing.json`，不依赖加载顺序
- **动态注册**：为每个机壳注册独立的玻璃方块、物品、模型、掉落表
- **逐面采样**：按蒙版采样源机壳贴图，支持 `all` / `end` / `side` 等面组
- **逐面角厚**：每个机壳、每个面组可单独配置四角厚度
- **连接纹理**：接入 Create 的 `CTModel` 与 `CasingConnectivity`
- **套壳变体**：为支持套壳的机壳动态注册 `encased_shaft` / `encased_cogwheel` / `encased_large_cogwheel`
- **创造栏分组**：按来源模组分页，带横幅与标题
- **玻璃特性**：透光、不遮挡、cutout 渲染、不接受红石充能

## 安装

1. 安装 NeoForge 21.1.x 与 Create 6.0.x
2. 将 `create_colorful_casing-*.jar` 放入 `mods/`
3. 首次启动会自动生成配置文件

## 配置

`config/create_colorful_casing/`

- `corners.toml`：按源机壳 id 配置四角厚度（tl/tr/bl/br，3–8）
- `hidden_casings.toml`：按源机壳 id 隐藏玻璃版本
- `banners.toml`：覆盖创造栏横幅标题的翻译键

修改后按 `F3+T` 重载资源。首次启动会自动写入默认值，无需手动创建。

## 构建

```bash
./gradlew build
```

产物：`build/libs/create_colorful_casing-<version>.jar`

## 许可

All Rights Reserved，详见 `LICENSE`。

套壳模型基于 Create 的 `encased_*` 模型修改，Create 以 MIT 许可发布；相关衍生模型部分遵循 MIT，详见 `LICENSE` 的说明。

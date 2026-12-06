# Create: Colorful Casing

机械动力（Create）附属模组：为各类机壳（casing）提供多彩变体。

- 游戏版本：Minecraft 1.21.1
- 加载器：NeoForge 21.1.x
- 依赖：Create 6.0.x（必需）

## 环境

- JDK 21
- Gradle 9.2.1（wrapper 自带）

## 常用命令

```bash
./gradlew runClient        # 启动客户端
./gradlew runServer        # 启动服务端
./gradlew runData          # 运行数据生成（输出到 src/generated/resources）
./gradlew runGameTestServer
./gradlew build            # 打包到 build/libs
```

VS Code 里也可以用 `.vscode/launch.json` 的 Client / Data / GameTestServer / Server 配置。

## 数据生成

`src/main/java/com/gallium0202/createcolorfulcasing/datagen/` 下：

- `ModBlockStateProvider`：方块状态与模型
- `ModItemModelProvider`：物品模型
- `ModRecipeProvider`：配方

新增内容后运行 `./gradlew runData`，生成结果在 `src/generated/resources/`。

## 许可

All Rights Reserved，详见 `LICENSE`。

# 开发环境与回归检查 / Development and regression checks

## 运行组合 / Runtime profiles

通过 `-PdevProfile=` 选择开发依赖，发布 jar 不包含这些附属。
Select optional development dependencies with `-PdevProfile=`; they are not bundled in the release jar.

- `minimal`：Create 及必需库 + 本模组，不含 Patina 或 Jade。目录 `run-minimal/`。
  Create, required libraries and this mod only; no Patina or Jade.
- `patina`：最小组合 + Patina 1.1.2 + Jade。目录 `run-patina/`。
  Minimal profile plus Patina 1.1.2 and Jade.
- `all`（默认 / default）：全部固定版本开发附属，沿用 `run/`。
  All pinned development addons, using the existing `run/` directory.

```powershell
.\gradlew.bat build -PdevProfile=minimal
.\gradlew.bat runClient -PdevProfile=patina
.\gradlew.bat runClient -PdevProfile=all '-PquickPlayWorld=新的世界'
.\gradlew.bat runServer -PdevProfile=minimal
```

Linux/macOS 用 `./gradlew` 替换 `.\gradlew.bat`。依赖已缓存时可添加 `--offline`。
Use `./gradlew` on Linux/macOS. Add `--offline` only when the dependencies are cached.
默认 INFO 日志；需要注册表 DEBUG 日志时加 `-PdevDebug=true`。
Logging defaults to INFO; enable registry/DEBUG logging with `-PdevDebug=true`.

不同组合使用独立存档和配置。不要用较少模组的组合打开全附属测试世界；先备份存档。
Profiles use separate worlds and configs. Do not open full-addon worlds with fewer mods; back up first.
服务端首次运行需按提示确认 EULA；本说明不代替用户接受协议。
Accept the EULA yourself before starting a development server.

## 验证分层 / Validation layers

1. `build` / `test` 执行 JUnit 注册路径和管道模型 JSON 结构测试，报告位于
   `build/reports/tests/test/index.html`。不覆盖实际渲染。
   Unit tests protect registration paths and pipe-model JSON structure, not in-game rendering.
2. 开发世界启动运行 `diagnostics/EncasingChecks`，日志包含 `[EncasingIndexTest]` 和
   `[WeatheringCompatTest]`。检查目录索引、可用转换目标和默认状态共有属性。
   Development startup checks validate indexes and available transitions on default states.
3. 以下游戏交互、渲染及服务端检查需人工完成，不因前两项通过而自动通过。
   The interaction, rendering and dedicated-server checks below are manual, not implied by a successful build.

当前没有注册自动 GameTest；`runGameTestServer` 不能作为已通过的回归测试。
No automated GameTests are registered; do not report `runGameTestServer` as passing regression coverage.

## 手动回归清单 / Manual regression checklist

以下是待执行清单，不是通过记录。每轮记录提交、组合、客户端/服务端、测试结果和日志。
This is a checklist, not a record of passing results. Record the commit, profile, side, outcomes and logs.

- [ ] `minimal`：无 Patina 时启动、进世界、存档重载正常，可选 Mixin 不导致加载失败。
  Start, enter and reload a world without Patina; optional Mixins must not fail loading.
- [ ] `minimal`：普通管/玻璃流体管道套壳、拆壳；连接、轴向、ALT、含水及流动保持。
  Encase/unwrap ordinary and glass pipes; check connections, axis, ALT, waterlogging and flow.
- [ ] 同种机壳包裹的管道端接/并排隐藏外壳接触面，内部管身、端环和接头完整；不同机壳不误删。
  Same-casing touching shells are culled, including side-by-side pipes; internal geometry remains intact.
- [ ] 中键、掉落、蓝图材料仍指向来源部件；创造栏只展示预期机壳。
  Pick block, drops and schematic requirements retain source components; verify creative-tab contents.
- [ ] `patina`：自然氧化与配置开关；蜂脾涂蜡、斧头除蜡/刮除，外层优先与内部回退符合规则。
  Natural weathering/config, honeycomb and axe actions follow outer-casing priority and pipe fallback.
- [ ] 时钟短按、长按选择 0–3 阶段及涂蜡状态；只改外壳、保留内部来源与流动，检查耐久。
  Clock short/long actions, all stages/wax states, source preservation, flow continuity and durability.
- [ ] Jade 分别显示外壳与内部管道的 Patina 状态；检查不同氧化阶段、内外独立涂蜡、普通/玻璃管，
  以及不含 Patina 状态的来源不出现错误的“未氧化”。检查设置开关和中英文提示。
  Jade shows independent casing/pipe stages and wax states, omits unsupported sources, and respects its toggle.
- [ ] `all`：彩色普通/玻璃管和附属动力部件套壳、拆壳、翻译、纹理与动力传递。
  Colored/addon pipes and kinetics: encasing, removal, names, textures and power transmission.
- [ ] F3+T 与数据包重载后转换查询、贴图和 CT 正常；存档退出重进后来源和状态保持。
  Resource/data reload and save/reopen preserve queries, textures, CT, sources and states.
- [ ] 独立服务端分别验证无 Patina/有 Patina；双人交互同步及原生时钟权限、距离限制。
  Dedicated servers with/without Patina, two-player synchronization and native clock permission/distance checks.
- [ ] 将构建 jar 放入独立整合环境验证可选 Mixin，不能只测开发映射环境。
  Test the built jar in a separate installation, not just the development mapping environment.

全附属环境已观察到 Extra Casing 的模型/贴图/配方错误以及 Gears n' Kinetics 的模型错误。
归因前先在最小或 Patina 组合复现；保留错误来源，不将它们作为本模组检查通过的证据。
Known full-profile resource errors exist in Extra Casing and Gears n' Kinetics. Reproduce in a smaller
profile before attributing failures; those errors are not evidence that this mod has passed validation.

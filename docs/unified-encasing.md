# 统一套壳规则

原版和附属采用相同的来源描述：来源部件、玻璃机壳、类型、生成方块及稳定注册路径。
在所有来源方块注册后、物品注册期间统一创建变体；不在 common setup 后注册方块。

- 保留所有现有原版和附属变体 ID。
- 管道支持所有已识别玻璃机壳；动力部件按具体来源部件的套壳关系启用。
- 原版动力部件继续使用 Create 方块实体和 Flywheel；附属动力部件使用现有后备策略。
- 玻璃管道用轴向状态策略，普通管道用六方向策略。
- 来源转换、掉落和拆壳不应硬编码为原版，原版来源也通过同一查询获得。
- 资源及 CT 注册在统一变体创建后执行，避免漏掉后注册方块。
- `EncasingVariants.find(source, glass, kind)` 按精确组合查询注册完成后的变体；
  `DynamicCasings.glassForSource(source)` 按来源注册 ID 反查玻璃机壳，隐藏配置不删除索引。
- 通用共有属性复制位于 `util/BlockStateProperties`；管道替换的流动缓存/恢复位于
  `util/PipeStateUpdates`。调用方仍负责服务端判断及六方向连接重算，不在工具内统一推断。

## 氧化职责边界

- `registry/WeatheringCompat` 只读取来源数据映射、查找已注册转换目标及来源氧化阶段，
  不处理工具消耗、事件注册、Patina 反射或开发检查。
- `transition` 优先外层机壳、允许回退内部管道；`transitionCasing` 仅调整外层，供时钟使用。
- `registry/WeatheringInteractions` 适配蜂脾和斧头事件；`WeatheringGlass` 提供自然氧化行为。
- `compat/patina/PatinaClockCompat` 管理时钟目标、阶段选择及应用结果；两个可选 Mixin 仅委托。
  `PatinaConfigCompat` 读取自然氧化配置，不缓存配置值。
- `diagnostics/EncasingChecks` 在开发世界启动时检查索引与转换关系，不代表实际游戏交互验证。
- 来源氧化/涂蜡关系仍实时查询；本次职责拆分没有引入映射缓存或改变除蜡反查顺序。

## 客户端资源职责

`DynamicCasingPack` 仅负责注入资源包，依次调用 `CasingAssetGenerator`、
`PipeAssetGenerator`、`KineticAssetGenerator` 和 `LanguageAssetGenerator`。
各生成器共用 `GeneratedAssets` 的路径/UTF-8 写入规则；`GeneratedClientPack`
只暴露生成后的内存字节。生成顺序、模型路径、JSON 模板及渲染策略保持不变。

## 来源发现与注册职责

`DynamicCasings` 保留注册入口、来源目录及现有公共查询接口。
`CasingDiscovery` 负责模组目录/jar 扫描和候选筛选；`SourceCasingResources`
负责来源静态 JSON、模型链、贴图及透明度检查；`CasingLegacyAliases`
负责旧 ID 的候选归属、歧义警告和别名。发现条件、排序、异常回退与别名注册阶段保持原样，
不引入资源缓存，也不把来源文件查询替换为客户端资源包查询。

原版始终保留已发布的注册项，即使某组合不启用交互；隐藏不删除注册项或掉落表。
原版玻璃管的套壳关系需要显式描述，因为它没有通过标准注册表声明。
附属玻璃管当前按已支持管道的命名空间识别，后续应替换为明确的来源关系描述。

独立变体采用标准 Create 行为，不保证保留附属专属限速/负载/传输规则。
注册 ID 和旧 ID 别名需要持续保持兼容；测试组合和回归边界见 [开发与测试](testing.md)。

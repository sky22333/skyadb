# sky adb 项目文档

本文档基于当前源码实际状态整理，用于说明 sky adb 的功能范围、项目结构、开发规范、维护规范和性能要求。后续开发应在功能或工程结构变化后同步更新本文档。

## 项目定位

sky adb 是一款运行在 Android 手机上的支持简体中文和英文的 ADB 管理工具。它通过 WiFi ADB / Wireless Debugging 或 USB OTG 连接并管理目标 Android 设备，适用于手机、平板、电视、盒子等设备的日常维护。

项目采用多模块结构：`:app` 为主应用，`:fastboot` 为本地 Fastboot 协议库，`:baselineprofile` 负责生成 Baseline Profile 与启动基准测试。

## 当前功能

- 无线调试配对：输入配对 IP、配对端口、配对码后调用 Kadb Pairing。
- 手动连接设备：输入目标设备 IP 和 ADB 端口。
- USB OTG：识别 ADB / Fastboot 接口，授权后连接；Fastboot 设备页提供镜像刷写、临时启动、固件 ZIP 浏览和槽位管理；命令页提供设备摘要、命令查询和结果复制。
- 最近设备：保存 WiFi 设备记录，支持点击回填 IP 和端口；USB 总线地址仅用于当前插入，不持久化。
- 设备详情：点击设备名称查看 Android 信息或 Fastboot 摘要；点击连接状态选择重启到系统、Bootloader、Recovery 或 fastbootd。
- 应用管理：通过目标设备探针获取真实应用名称和图标，支持用户应用、系统应用分类、搜索、启动、停止和卸载；图标按需加载。
- APK 安装：选择本机 APK 并安装到已连接设备。
- 在线下载：从 HTTP / HTTPS 链接下载 APK 或普通文件，支持进度、取消、下载后安装或推送。
- 文件管理：OS4 玻璃顶栏 + 整页录制背景；窄屏用 `GlassSegmentedTabRow` 切换本机/对端单栏列表，宽屏并排显示双栏，点击路径卡片打开路径跳转对话框；文件行以 `CardSegment` 拼成连续卡片，支持上传、下载、新建文件夹、重命名和删除文件。
- 本机应用安装到目标设备：列出本机用户应用，支持单 APK 应用导出并安装到目标设备。
- 截图：调用目标设备 `screencap`，拉取截图到本机缓存并预览，需要时再由用户选择保存位置。
- 系统日志：读取目标设备最近系统日志，支持复制日志内容，便于排查目标设备问题。
- 虚拟遥控器：OS4 玻璃顶栏下采用实体遥控器式布局，提供电源、唤醒、息屏、方向与确认、返回、主页、菜单、音量、静音和媒体控制共 17 个按键。默认字号下紧凑手机也可一屏操作；横屏自动切换双区布局，所有按键触控区域至少 48dp。状态提示固定占位，错误提示可点击查看完整原因，反馈不会推移按键；底部安全区随系统导航栏留白。
- 屏幕镜像：基于官方 `scrcpy-server-v5.0.1`、Kadb `localabstract` 流、`SurfaceView` 和 `MediaCodec` 实现画面预览与远程触控；支持音频转发与中文输入；镜像页支持控制区显示/隐藏，输入键盘默认关闭，可独立显示和关闭；关闭输入区时收起软键盘并释放焦点。画面按远端视频比例居中显示。
- 命令页：ADB 模式执行 Shell 命令，Fastboot 模式发送协议命令；支持粘贴带 `adb` / `adb shell` / `fastboot` 前缀的输入，展示输出和执行状态。
- 局域网发现：优先通过 Android NSD / mDNS 自动发现 ADB 服务，支持 `_adb._tcp.`、`_adb-tls-pairing._tcp.`、`_adb-tls-connect._tcp.`；自动发现无结果时，保留 TCP 网段扫描和 ADB 协议轻握手确认作为兜底。
- AI 助手：配置 OpenAI 兼容接口、密钥和模型，支持获取模型列表、Chat Completions / Responses、流式对话、历史记录和 Markdown 渲染。支持选择文件供工具读取或传输，并向支持多模态的模型发送图片。
- AI 工具：支持已连接或最近设备、多设备 ADB 会话、设备 Shell、界面读取、授权的本机文件与跨设备文件操作、APK 提取和 HTTP / HTTPS 文件下载；可配置工具执行确认或自动执行。
- MCP：配置 Streamable HTTP 服务，发现并调用远端工具，支持 Bearer Token 和连接测试。
- 诊断日志：记录进程内错误和异常，支持复制排查。
- 设置：支持默认端口、连接超时、命令超时、扫描网段、屏幕镜像画质、主题模式配置。
- 自适应与性能：按官方 OS4 壳层在可用宽度 ≥600dp 且（宽度 ≥840dp 或高度 < 宽度×1.2）时切换为浮动玻璃导航栏和固定顶栏；全宽背景与 `page` 录制之上通过 `LocalPageStartPadding` 只偏移内容与顶栏前景，导航栏使用不含自身的独立录制。页面内容在 840dp 内居中，文件管理宽屏双栏、遥控器横屏双区、AI 欢迎页与弹窗按可用高度自适应。可滚动区域只保留一个 overscroll 效果；AI 草稿与流式回答分别用独立 `StateFlow` 订阅，输入不再重组整页；玻璃组件采样遵循同一规则：页内锚定菜单通过根 Scaffold `popupHost` 的 `LocalAppOverlayHost` 绘制在页面录制层之外，弹窗与底部抽屉走根 popup host；位于录制层内的内容按钮不采样页面层，使用官方不透明回退填充，避免采样自身导致面板或按钮过度透明。OS4 阴影视则：阴影只保留给顶栏、导航栏/rail、弹窗、底部抽屉等浮动层；页内动作胶囊、输入框、分段轨道与行内图标按钮均为平面材质，只保留填充、回退描边/发丝边框，不绘制 `GlassShadows`，浅色下不会出现灰色光晕。

## 技术栈

依赖版本统一维护在 `gradle/libs.versions.toml`，Gradle 版本和校验值维护在 `gradle/wrapper/gradle-wrapper.properties`。

| 组件 | 当前版本 |
| --- | --- |
| Gradle Wrapper / Android Gradle Plugin | 9.9.4 / 9.5.3 |
| Kotlin | 2.5.0 |
| Compose BOM / Miuix | 2026.12.00 / 0.9.5-rc08 |
| Activity / AppCompat | 1.13.1 / 1.8.0 |
| Lifecycle / Miuix Navigation | 2.11.1 / 0.9.5-rc08 |
| Coroutines / DataStore Preferences | 1.11.0 / 1.3.0 |
| Kadb / kadb-mdns | 2.2.0 / 2.1.4 |
| scrcpy-server | 5.0.1 |
| OkHttp / Okio | 5.5.1 / 3.19.0 |
| fastboot-kt / Timber | 1.0.3（本地模块） / 5.0.1 |
| Koog OpenAI / MCP | 1.5.0 / 1.5.0-beta |
| Ktor OkHttp / enriched-markdown | 3.6.3 / 0.3.0 |
| JUnit / AndroidX Test Runner / AndroidX Test JUnit | 4.13.2 / 1.7.0 / 1.3.0 |
| Baseline Profile 插件 / Macrobenchmark / ProfileInstaller / UiAutomator | 1.5.0 / 1.5.0 / 1.4.1 / 2.4.1 |

`kadb-mdns` 独立于核心库指定版本，以各模块实际发布的制品为准。

## 运行范围

- 运行 sky adb 的设备：最低 Android 7.0，API 24。
- 编译目标：compileSdk 37（minorApiLevel 2），targetSdk 37。
- Android 17 局域网：targetSdk 37 需声明并运行时申请 `ACCESS_LOCAL_NETWORK`，用于 mDNS 发现、网段扫描和 WiFi ADB 连接。
- 被连接设备：支持 ADB over TCP / Wireless Debugging，或已开启 USB 调试并完成授权。Android 11+ 推荐使用无线调试配对；传统 WiFi ADB 设备通常使用 `5555` 端口。
- 屏幕镜像目标设备：以目标设备是否支持 scrcpy server、视频编码和 ADB socket 转发为准；默认画质使用均衡模式，高负载设备可在设置中切换为流畅模式。

## 项目结构

```text
skyadb/
├── .github/workflows/
│   └── android-ci.yml           # 手动正式发布：测试、Lint、签名构建、Release
├── app/
│   ├── build.gradle.kts         # SDK、版本、签名、依赖和资源收缩
│   ├── proguard-rules.pro       # Release 混淆配置
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── assets/scrcpy/   # 官方 scrcpy server
│       │   ├── java/com/sky22333/skyadb/
│       │   │   ├── adb/         # Kadb 身份、连接、命令、传输和 Fastboot
│       │   │   ├── ai/          # 模型、会话、工具、文件和 MCP
│       │   │   ├── apps/        # 目标设备应用名称、图标与分类信息
│       │   │   ├── data/        # DataStore 设置和最近 WiFi 设备
│       │   │   ├── diagnostics/ # 有界进程内错误日志
│       │   │   ├── discovery/   # kadb-mdns 适配、网段扫描和协议探测
│       │   │   ├── download/    # OkHttp 下载与取消
│       │   │   ├── files/       # 本机文件、缓存和 SAF 复制
│       │   │   ├── i18n/        # 应用语言与资源访问
│       │   │   ├── localapps/   # 本机应用读取、图标和 APK 导出
│       │   │   ├── model/       # 数据、结果与操作状态模型
│       │   │   ├── repository/  # ADB 仓库接口与连接状态整合
│       │   │   ├── scrcpy/      # 会话、协议、异步音视频解码和触控
│       │   │   ├── ui/          # Compose 页面、ViewModel、组件与主题
│       │   │   ├── usb/         # OTG 发现、授权和插拔事件
│       │   │   └── validation/  # 网络、URL、路径和文件名校验
│       │   └── res/             # 多语言资源、主题与平台配置（不内置启动图标，使用系统默认图标）
│       ├── probe/               # 目标设备应用信息探针源码，构建时生成 DEX
│       ├── release/generated/baselineProfiles/ # 采样得到的 baseline-prof.txt 与 startup-prof.txt
│       ├── test/                # JVM 单元测试
│       └── androidTest/         # USB、镜像、解码和界面测试
├── baselineprofile/             # 真机 Baseline Profile 生成器与启动 Macrobenchmark（com.android.test）
│   └── src/main/java/com/sky22333/skyadb/baselineprofile/
│       ├── BaselineProfileGenerator.kt # 启动配置与关键用户旅程采样
│       └── StartupBenchmark.kt        # 冷启动耗时对比（含 / 不含 Baseline Profile）
├── docs/README.md               # 当前实现与开发维护规范
├── docs/img/                    # README 使用的预览图片
├── gradle/libs.versions.toml    # 依赖版本
├── gradle/wrapper/              # 固定版本与 SHA-256 的 Gradle Wrapper
├── build.gradle.kts
├── settings.gradle.kts
└── README.md                    # 产品介绍和使用方式
```

## 架构说明

当前架构采用单 Android App 模块，保持实现直接、边界清晰。

- UI 层：采用 Miuix 0.9.5-rc08 的 OS4 玻璃风格组件（`miuix-glass` / `miuix-blur` / `miuix-material`）：页面顶栏统一由 `AppGlassTopBar` 封装 `GlassTopAppBar`（安全区/刘海内边距、折叠大标题与滚动联动、玻璃图标动作；宽度 ≥ 宽屏阈值时改为固定栏），`AppListPage` 提供「玻璃顶栏 + 单一 `rememberLayerBackdrop` 整页录制 + 居中限宽 `LazyColumn`」的标准结构（内容内边距以委托对象在布局阶段读取 Scaffold 内边距，随顶栏折叠实时同步且不触发整页重组，底部叠加输入法安全区），文件管理、遥控与 AI 页使用同样的顶栏/录制组件自建 `Scaffold`；AI 对话页顶栏为常显材质的紧凑玻璃栏（回复可高于视口，消息滚入顶栏下方时保持渐进模糊），输入区与悬浮导航栏之间以导航栏实际高度 + 系统安全区留白。应用根节点由单个 `Scaffold` 承载 `popupHost` 并托管 `bottomBar`（窄屏 `GlassNavigationBar` 胶囊、宽屏 `GlassNavigationRail`），`LocalPageBackdrop` 提供唯一整页录制供顶栏模糊、对话框与下拉采样，系统三键导航区域以页面底色渐隐遮罩过渡；弹层统一使用 `GlassDialog` / `GlassOverlayDialog`，内容直接放在玻璃表面上（不再嵌套 `GlassCard`），所有盒式输入框（弹层内的 `GlassInputField` 与页面/卡片内的 `TextField`，包括搜索筛选、AI 对话与配置、Shell、在线下载、镜像发送与文件/设置弹窗）统一由 `GlassFieldFrame` 绘制 OS4 玻璃表面：`glassPanel(backdrop = null)` 回退路径提供半透明填充（浅色为 72% 白霜，深色为 28%→20% 白色竖向渐变高光）、与玻璃按钮一致的 bloom 描边与 1dp 细线；不绘制外投影（输入框在滚动抽屉/表单内为满宽，外阴影会被滚动容器裁切成硬边灰带，边缘定义改由描边与细线承担），内部 Miuix 输入框保持透明底、只绘制文字与主色聚焦环（占位/浮动标签按主题取 42%/56% 墨色）；首页手动连接仍为原生 `TextFieldPreference` 行，下拉选择使用 `GlassDropdownPreference`，对话框操作统一 `GlassDialogButton`（主操作为 Primary + SemiBold），顶栏图标动作统一 `GlassIconButton`（禁用/加载态保留同一玻璃材质与 44dp 占位）；列表遵循官方分组规范：12dp 页面边距、`SectionHeader` 16dp 内缩（文字对齐在 28dp）、`AppCard` 默认零内边距，由 `ArrowPreference` / `BasicComponent` 或自定义行自持 16dp 内边距，使按压反馈铺满整张卡片并被 squircle 外轮廓裁切为圆角；行标题统一 `headline1` Medium、辅助信息 `footnote1` 次要色；长列表（应用管理、本机应用、系统日志、诊断日志）使用 `CardSegment` 逐行惰性组合并拼成一张连续卡片（首尾圆角 squircle、中间直角、2px 接缝填充），短分组使用 `AppGroup` / `AppCard`。首页为「状态主卡 + 卡外单一主按钮」：主按钮为 OS4 玻璃胶囊 `GlassActionButton`（复用 `GlassFloatingActionButton` 的主色薄玻璃语言：胶囊轮廓、bloom 描边、柔和阴影与 `glassPress` 按压缩放；未就绪时为中性玻璃底 + 次要文字而非浅主色块，连接中为主色浅底 + 进度，已连接为 tonal 断开），随会话在连接 / 连接中… / 断开连接之间切换；未连接时依次是手动连接（`TextFieldPreference`，键盘 Go 直接发起连接）、其他连接方式（`ArrowPreference` 无线配对 / 发现设备）与 USB OTG（静默 `BasicComponent` 或设备行），已连接时改为显示快捷操作 2×2 磁贴与最近设备。无线配对与局域网发现改为首页上的 `GlassBottomSheet` 玻璃底部抽屉（`PairingSheet` / `DiscoverySheet`：屏幕边缘滑入、拖动把手/点击遮罩/返回键关闭、内容滚动时顶栏渐进模糊，内容使用 `GlassCard` + `GlassInputField` + `GlassActionButton`，发现抽屉标题栏右侧为 `TopBarAction`；离开抽屉即停止 mDNS 与扫描，配对抽屉退出动画结束后重置草稿并取消在途任务）；设备详情页同样以 2×2 快捷操作磁贴（`QuickActionGrid`，应用与安装 / 文件与屏幕 / 调试与日志，Fastboot 会话为刷写与设备磁贴）替代手写行，记录页仅在有历史时出现。磁贴与所有可点 `AppCard`、文件页路径卡使用原生 `showIndication` + `PressFeedbackType.Sink` 下沉反馈；设置页与 AI 配置页使用 `GlassDropdownPreference`；AI 消息的 Markdown 使用随主题实时推导的 `rememberAiMarkdownStyle()`（段落、标题、行内代码、代码块、引用、列表、任务列表、表格、分隔线、高亮与提示块均显式配色，深浅色共用一套结构）。文件管理页窄屏以页面内 `GlassSegmentedTabRow`（未接录制的 `rememberLayerBackdrop()`、`surfaceAlpha = 0f`、`shadow = null`）切换单栏、宽屏保留双栏，路径卡片点击打开跳转对话框，文件行使用 `CardSegment` 拼卡并以勾选图标标示选中；应用筛选、在线下载模式与日志筛选复用同一 `FlatTabRow`（OS4 分段条的静态外观）；遥控页顶栏固定紧凑、保持 32dp 状态位，按键面板与底部系统导航栏安全区对齐；屏幕镜像页为纯黑沉浸画面，不叠加根页面底部渐隐遮罩（避免浅色主题底部出现白色光带），顶栏按钮使用胶囊底衬、底部控制区同时避让系统导航栏与输入法。启用 smooth corners（squircle）并配套 DayNight 启动主题与状态栏图标适配；应用保留原始 `@mipmap/ic_launcher` 启动图标（同时用作圆形图标），启动阶段不展示开屏图标与动画（Android 12+ 将 `windowSplashScreenAnimatedIcon` 指向透明占位 drawable，仅保留窗口背景），并通过 `<profileable android:shell="true"/>` 支持性能采样。

- 组件与交互收口（全面审查后修复）：删除遗留的 `ActionButton`/`Button` 包装与 OS3 `OverlayIconDropdownMenu`，页面主操作统一 `GlassActionButton`（主色 / tonal / pending）、图标内联动作统一 `GlassIconActionButton`（AI 附件、发送、停止与回到底部）、行内文本动作用 `InlineTextAction`，弹窗操作统一 `GlassDialogButton`（含 Destructive）；应用、设备重启与文件页的溢出菜单统一为 `GlassIconDropdownMenu`，菜单宿主提升到整页 `BoxScope`（`glassPopupAnchor` 绑定锚点按钮，展开时隐藏锚点并过渡为玻璃面板），Fastboot 归档条目改为标签式操作弹窗；所有条件渲染的一次性对话框改用 `rememberDialogMounted` 保留最后内容直至 `GlassDialog` 退出动画结束（含 AI 下载/历史/审批/错误、设置编辑、文件操作/详情/重命名/新建/跳转/删除确认、应用待确认操作、设备信息、Fastboot 确认、遥控错误与存储读取错误）；`CardSegment` 使用 `squircleSurface` 同时填充与裁切首尾行，列表行的按压反馈不再溢出圆角；AI 回复的流式文本改由独立 `AiStreamingAnswer` flow 驱动，仅流式气泡重组并重渲染 Markdown，不再每个 token 重组整页；`AppListPage` 的滚动位置随标签页切换由 `SaveableStateHolder` 保留；系统日志改用「行内容哈希 + 同值出现序号」稳定 key，日志复制与诊断复制在 `Dispatchers.Default` 生成文本；AI 下载/历史列表改为 `LazyColumn`；遥控器面板与按键改为 squircle 表面 + 细描边 + 原生 `Card` Sink 反馈，镜像音频错误改为深色胶囊提示；`AppDimens` 补充 `CardInsidePadding`/`FieldGap`/`DialogGap`/`CardRadius`/`SheetRadius` 等节奏 token 并用于表单、设置弹窗与 AI 配置；清理未使用的 `AppSymbols`/`AppIcons`/`AppDimens` 与重复导入，自定义图标仅保留官方 symbol 缺失的 7 个。
- 细节统一与设计预览（第十七轮）：从历史提交恢复原始 `mipmap-*` 应用启动图标并重新声明 `android:icon` / `android:roundIcon`（`docs/README` 同步），Android 12+ 启动屏通过透明 `windowSplashScreenAnimatedIcon` 继续保持无开屏图标、无动画，仅显示窗口背景；首页状态主卡与设备详情主卡删除 48dp 圆角图标底块，图标（已连接设备 / 未连接链接，28dp，主色 / 弱化灰）直接落在卡片行内，两页共用同一图标规则、16dp/14dp 行内边距与标题/说明层级；AI 输入框重做为约 60dp 高的 OS4 玻璃胶囊（`surfaceContainer` 实体填充、26dp 圆角、垂直 18dp 内边距、44dp 附件与发送/停止圆形玻璃按钮、图标槽左右各 8dp 呼吸位），高度与整洁度回到旧版体量；首页连接结果与应用页状态提示统一改为 `AppCard` 包裹的卡片化状态条，不再以裸红字悬在页面中；页面设计预览稿仅作本地对照，不纳入版本库。
- 逐页核对（第十八轮）：按设计预览稿在真机逐页截图核对可达页面并修正实现与文档：`AppListPage` 新增 `bottomBar` 槽位，AI 模型设置页将「取消 / 保存」改为固定页脚（`navigationBarsPadding` + `imePadding`，列表底部内边距同步计入页脚高度），不再被三键系统导航栏遮挡；本机应用页的读取状态由裸文本改为 `AppCard` 卡片状态条；Shell 示例说明增加 16dp 水平内缩与输入框文字对齐，状态提示同样卡片化；设计预览稿按实机更新配对 / 发现抽屉、设置、安装、下载、文件管理、屏幕镜像、截图、Shell、系统日志、诊断日志、模型设置共 11 处线框与结构说明（如文件页无悬浮 FAB、新建文件夹在顶栏更多菜单；镜像页为顶部动作 + 底部控制栏；模型设置含协议 / 执行方式 / 工作区与固定页脚）。
- 连接态界面测试（第十九轮）：测试统一通过 `TestApp.kt` 的 `launchMainActivity` 按运行时 `targetContext.packageName` 启动 `MainActivity`（隔离验证包的 applicationId 后缀不再导致 `am start` 找不到组件）；新增 `DeviceConnectedFlowTest`（`DeviceScreen` + `DeviceViewModel` + 假仓库：设备信息弹窗、重启菜单与仓库重启调用）、`AppsConnectedFlowTest`（`AppsScreen` + `AppsViewModel` + 假仓库：应用操作菜单启动与卸载确认弹窗）、`RemoteControlUiTest` 的按键经仓库下发用例、`SystemLogUiTest` 的日志读取/筛选用例、`FileActionsUiTest` 的重命名 / 删除确认 / 新建文件夹弹窗用例；`CompactActionsUiTest` 的禁用按钮与下载取消按钮断言同步到当前玻璃按钮语义。
- 图标底衬与焦点色统一（第二十六轮）：页内图标改为直接落在父布局，不再叠加圆形/圆角底色——`EmptyState`（应用管理、本机应用、系统日志、诊断日志、文件管理、发现结果空态）由 72dp 主色 10% 圆角底块改为 40dp 主色裸图标；局域网发现抽屉的 mDNS 服务行与扫描结果行由 40dp `tertiaryContainer` 圆底改为 24dp 主色裸图标，与首页/详情/设置偏好行一致；AI 欢迎页主图标改为 44dp（横屏紧凑 28dp）主色裸图标并收紧间距。镜像页悬浮文本输入框的 `borderColor` 设为白色，与白色文字/光标一致；其余输入框聚焦环维持主题 `primary`。
- 后续布局与列表修复：遥控器面板高度铺满可用区域并按 `SpaceEvenly` 均分五组按键（此前竖屏内容列缺 `fillMaxSize`、横屏右列缺 `fillMaxHeight`，导致按键挤在顶部/中部）；短面板（< 480dp，含横屏与分屏）行高降为 48dp，方向圆盘尺寸按剩余高度计算并限制在 144–224dp，保证按键 ≥ 48dp 且组间至少留出间距；局域网发现抽屉的结果与非惰性 `Column` 列表改为 `LazyColumn`（mDNS 端点与扫描结果按 `CardSegment` 拼成连续卡片，带稳定 key 与 contentType，空态仍为单卡片）；首页拆出纯状态入参的 `HomeContent`（`HomeScreen` 仅负责 ViewModel 与配对/发现抽屉），便于不依赖真实 ADB 会话验证已连接/未连接两套布局。
- ViewModel 层：持有页面状态，调用仓库、下载、文件、扫描等服务。
- Repository 层：面向 UI 提供稳定的 ADB 操作接口，隐藏 Kadb 细节。
- KadbManager：集中封装真实 ADB 能力，避免页面层直接拼接和调用底层 API。
- DataStore：保存设置和最近设备，所有读取以 Flow 形式向上游暴露。
- AI：`AiViewModel` 管理会话、流式响应和工具调用；`AiConfigStore` 加密保存配置与历史，模型客户端按需创建；`AgentSessions` 管理额外 ADB 会话，MCP 连接在使用后关闭。
- Apps：应用信息探针在目标设备读取名称和图标，页面按需请求图标并使用有界缓存。
- Discovery：自动发现和扫描逻辑独立于 UI。mDNS 由 `kadb-mdns` 管理 Android NSD 发现、解析和关闭，发现抽屉关闭时停止；配对查找连接端口使用独立短时会话。TCP 扫描支持并发限制、超时、取消和进度节流。
- Download：下载逻辑独立于页面，取消时关闭 OkHttp Call；文件名经过校验，下载落入独立缓存子目录，进度更新节流。
- Diagnostics：错误日志仅保存在进程内，最多 500 条；Debug 构建同时将失败原因写入 logcat，不做永久存储。
- Scrcpy：屏幕镜像逻辑独立于页面，复用当前 WiFi / USB Kadb 连接的独立 ADB 流、官方 server、MediaCodec 硬解码和控制协议封装。
- Validation：输入校验集中维护，避免每个页面重复实现 IP、端口、URL、路径判断。

## 连接、传输与镜像实现

- 应用探针由 `app/src/probe/java` 构建为 DEX；进入应用管理时推送探针和 scrcpy server 至目标设备 `/data/local/tmp/skyadb-app-probe.dex` 与 `/data/local/tmp/skyadb-app-probe.jar`，通过 `app_process` 运行。退出时关闭进程并尝试清理，固定文件名可在下次启动时覆盖；图标缓存上限为 4 MiB。
- USB ADB 由 `KadbUsb.isAdbDevice()` 识别、`KadbUsb.create()` 建立连接。每个设备持有一个 Kadb 实例，视频、音频、控制和其他操作使用该连接上的独立流。
- 连接、断开、设备信息刷新和最近设备状态合并由仓库串行管理；授权等待受超时与取消控制，失败或取消会关闭待连接实例。
- ADB 身份由 `AdbIdentityManager` 配置持久化存储，密钥在 IO 操作时按需加载。
- 远端目录使用 `openSync().list()`，由 Kadb 协商 Sync v1/v2。文件下载写入目标同目录临时文件，成功后原子替换；失败保留已有文件。
- Fastboot 使用本地 fastboot-kt 模块和 USB bulk 传输；会话内串行执行命令，协议异常或取消时关闭连接。镜像从文件流式读取，超过设备下载限制时转换或拆分为 Sparse 分片。
- Fastboot 输出缓存上限为 64 KiB，超出时标记截断并继续排空响应，保留终态。UI 在命令结束后一次更新输出，显示区域限制高度并支持双向滚动；命令结果和设备摘要均可复制。
- 进入 Fastboot 命令页时读取产品型号、序列号、Bootloader 版本、当前槽位和 `is-userspace`，并支持手动刷新；不轮询或持久化摘要。不支持的变量显示“设备未提供”，不根据 `secure` 猜测解锁状态。
- Fastboot 快捷按钮支持重启到系统、Bootloader、Recovery 和 fastbootd，实际可用性取决于设备。仅收到成功终态后显示指令已确认并清理当前连接；设备重新枚举后可从首页或 AI 工具重新连接，不自动重放指令。
- 单 Activity 应用入口使用 `singleTask`，USB 重新接入通过 `onNewIntent` 刷新设备列表，保留当前命令页和导航状态，避免模式切换堆叠 Activity。
- 命令输入由 `CommandInputParser` 统一解析，只去除开头完整的客户端名称（支持 `.exe`），ADB Shell 正文的参数、引号和操作符保留。前缀与当前连接模式不一致时拒绝执行，不自动切换设备。
- Fastboot 命令页使用对应标题和示例。`fastboot getvar product`、`fastboot erase cache`、`fastboot set_active b` 分别转换为 `getvar:product`、`erase:cache`、`set_active:b`；支持 `fastboot reboot` 及带重启目标的写法，原始协议和 OEM 命令可直接输入。
- `devices` 属于主机枚举操作，提示用户到首页查看设备；桌面选设备参数、交互式 Shell 参数和未实现的客户端文件传输流程在发送前提示。命令页不提供完整桌面 adb / fastboot 客户端兼容层；设备页和 AI 均可使用本地镜像执行 Fastboot 刷写。
- `ScrcpySession` 管理官方 server 及视频、音频、控制流；镜像退出只关闭自己的流，不关闭共享的 Kadb 连接。
- `MediaCodecPump` 在独立 HandlerThread 上串行管理解码器，输出不依赖下一次网络输入。输入采用反压，支持设备声明的低延迟解码；音频按实际输出格式创建 AudioTrack，解码 PCM 直接通过 ByteBuffer 写入。
- Surface 重建时保留 scrcpy 会话，重建视频解码器并发送 `RESET_VIDEO`，等待关键帧恢复画面；旧 Surface 的迟到回调与新解码器隔离。
- 镜像启停串行化，延迟清理不关闭后续启动的新会话。触摸 MOVE 按指针合并，保留按下、抬起和其他控制指令的顺序。
- scrcpy 资产为 `app/src/main/assets/scrcpy/scrcpy-server-v5.0.1`，SHA-256 为 `764eb6f79811d5211fe9df341120882ba9994c7a61b897d7bf3fb662e53bc536`；更换资产时同步更新 `ScrcpyConstants` 并核验协议。

## AI 功能与边界

- 模型接入使用 Koog 的 OpenAI 兼容客户端，支持自定义 Base URL、API Key、模型列表、Chat Completions 和 Responses；模型、服务端对工具调用及图片的支持情况取决于提供商。
- 历史对话和草稿加密保存在本机；主动退出后再次进入默认新对话，历史仍可访问。后台返回保留当前会话。
- 图片通过支持多模态的模型接口发送；普通附件由 AI 工具按用户授权读取或传输，文件内容不会因为选择附件就全部自动发送给模型。
- AI 能发现并复用已连接设备或最近的 WiFi 设备，也可管理其他 ADB 会话。AI 可发现并连接 USB ADB 和 Fastboot 设备、查询和执行协议命令，从本地文件、附件或授权目录流式刷写、暂存或启动镜像，并可在设备支持时读取暂存数据或分区。固件 ZIP 支持列出并提取条目到应用下载目录；设备重启后重新发现并连接。本机 Shell 受应用自身 UID 和 Android 权限约束；授权目录使用系统文件选择器，不依赖 Root 或 Shizuku。
- MCP 通过 Streamable HTTP 发现工具。工具执行可选择逐次确认或自动执行；AI 下载复用现有下载服务，提供进度、取消及文件导出。
- 当前没有内置 AI 联网搜索或网页读取；设备连接、模型服务和 MCP 服务可用性由实际环境决定。

## UI 与交互规范

- 界面文案使用资源提供简体中文和英文，品牌名统一写作 `sky adb`；提示使用当前应用语言，精简重复说明，失败时展示具体原因和必要的下一步操作。
- 优先使用 Miuix 默认主题、组件和图标；默认效果不符合语义、布局或交互需求时，只做必要的少量调整，保持整体扁平、清爽且有设计感。
- 同类页面统一边距、圆角、控件高度和视觉节奏；标题、图标、文字、选择器和操作按钮应按布局规则对齐，避免局部拥挤或大面积无意义留白。
- 设置项保持紧凑、平齐，不按用途增加额外分组；文案长度和条目间距应协调。避免不必要的卡片嵌套、灰色底色和过深阴影，检查圆角容器是否裁剪内容，点击反馈与控件形状一致。
- 图标应准确表达实际功能，同类操作使用一致的语义和样式。纯图标按钮保留无障碍描述和足够的触控区域；不常用操作可适当收敛，不能因此降低可发现性。
- 页面切换优先采用现有导航组件和轻量动画，可按实际效果调整速度；正向与返回的动画应自然一致。键盘弹出、收起及系统栏过渡不应造成遮挡、跳动或多层画面叠加。
- AI 对话输入区保持轻量、悬浮且与页面协调，兼容长文本、换行、附件和停止生成；设置弹窗与键盘不应让底层输入框产生重叠或意外聚焦。后台返回保留当前对话、草稿和位置，主动退出后的历史仍可访问。
- 屏幕镜像以画面为主，控制区和输入键盘可独立显示、隐藏；画质在设置页配置。耗时操作展示状态和结果，高风险操作保留必要的确认。
- 按内容规模选择普通布局或惰性列表；避免在页面绘制和滚动中执行阻塞操作，性能和动画流畅度以真机测量为准。

## 性能要求

- 所有 ADB、下载、文件、扫描、本机应用读取等阻塞任务必须放到 `Dispatchers.IO` 执行；仅使用 ViewModel 协程不代表已离开主线程。
- 下载进度和扫描进度必须节流，避免高频状态更新造成 Compose 频繁重组。
- 局域网扫描默认并发为 48，上限为 64，默认超时为 600 ms。
- mDNS 自动发现只在用户打开局域网发现抽屉时启动，关闭抽屉后停止，不做后台常驻监听。
- 默认扫描 `/24` 网段，最多手动配置 6 个网段，避免过大范围导致耗电、卡顿和误扫。
- 扫描只在用户主动触发时执行，不做后台常驻扫描。
- 下载文件和导出的 APK 放在缓存目录，导出前清理旧 APK，避免缓存无限膨胀。
- 大列表优先使用惰性布局，列表项保持稳定 key；小型固定内容按实际需要选择布局。
- ViewModel 中的 Flow 收集和协程任务要跟随 ViewModel 生命周期释放，避免 Activity 泄漏。
- 不在 Compose 页面中直接持有 `Context` 长生命周期引用；需要上下文的服务使用 `applicationContext`。
- 状态模型要小而稳定，避免把大文件内容、图片 Bitmap 或长输出反复塞入全局状态。
- 屏幕镜像默认使用均衡画质，用户可切换流畅、均衡、高清三档；高清模式不作为默认值。
- 屏幕镜像使用 `SurfaceView` 按远端视频比例居中显示，触摸坐标必须与实际画面区域一致。
- 屏幕镜像的触摸、按键、文本发送和 socket 释放必须在 IO 线程执行，不能阻塞主线程。
- 屏幕镜像不因短暂切后台或 Surface 重建而拆除会话；回前台通过重建解码器并发送 `RESET_VIDEO` 恢复画面。用户关闭页面、离开镜像页或视频流异常时释放会话。

## 开发规范

- 开发前先阅读当前源码、已有 docs、相关依赖实际 API 和官方文档。
- 不凭经验猜测 Kadb、Compose、DataStore、OkHttp、Android 平台 API 行为。
- 每次改动保持小范围、可解释、可验证，不做无关重构。
- 所有新增页面和功能必须有加载、空状态、错误态、执行中、成功态的处理。
- 业务逻辑优先放在 ViewModel、Repository、Manager 或 Validator 中，不塞进 Composable。
- 不重复造同类输入校验、状态展示、结果封装。
- 新增 ADB 命令时必须封装在 KadbManager 或 Repository 层，页面只调用语义化方法。
- 新增设置项必须进入 `AppSettingsStore`，并在设置页保持布局紧凑统一。
- 新增持久化数据按当前版本设计，保持必要的读取和错误处理；无需增加尚未发布版本的升级兼容代码。
- 新增网络能力必须考虑超时、取消、错误提示、缓存清理和进度节流。
- 新增 UI 优先使用 Miuix 组件、默认主题和图标，并复用现有尺寸规范；必要的定制应保持整体一致。
- 新增镜像参数必须通过 `MirrorQualityPreset` 或 `ScrcpyOptions` 集中管理，不能在 UI 或启动命令中散落硬编码。

## 验收与维护

- 保持修改范围清晰，优先复用现有组件；替换实现时删除旧代码、旧状态和无用资源。
- 功能应具备必要的执行状态、结果、错误提示、取消或资源释放路径。高风险操作须清楚展示目标及操作内容。
- 测试覆盖有意义的关键路径，不增加重复测试或仅为假设场景堆砌兜底。无需保留未发布版本的数据迁移和升级兼容代码。
- 耗时任务不得阻塞主线程，协程、连接、文件流和缓存应按生命周期释放或限制大小。
- 功能、依赖、协议、CI 或工程结构变化时同步更新文档；不要提交缓存、构建产物、签名证书或临时分析文件。
- 文本默认 UTF-8、LF；Kotlin 缩进 4 空格，Markdown、YAML、JSON 和 XML 缩进 2 空格；Windows 脚本可使用 CRLF。
- 正式发布使用 GitHub Actions 和 PKCS#12 签名，所需 Secrets 为 `SIGNING_KEY_BASE64`、`KEY_ALIAS`、`KEY_STORE_PASSWORD`、`KEY_PASSWORD`。

## 构建与验证

- 使用项目 Gradle Wrapper，安装 Android SDK Platform 37.2 和 Build Tools 37.0.0；编译和 CI 使用 JDK 21 或更高版本。
- `local.properties` 配置本机 `sdk.dir`，或通过 `ANDROID_HOME` 指向 Android SDK。
- Windows 执行以下命令；Linux / macOS 改用 `./gradlew` 调用相同任务。

```powershell
.\gradlew.bat testDebugUnitTest lintRelease assembleDebug assembleRelease
.\gradlew.bat connectedDebugAndroidTest
git diff --check
```

单元测试覆盖输入校验、错误处理、协议编码、状态模型、AI 工具及历史，以及 Fastboot 多包响应、总超时、取消、输出上限和异常关闭。真机测试覆盖单帧解码输出、镜像键盘开关、USB ADB 并发与文件往返、镜像 Surface 重建，以及 Fastboot 摘要、多行响应、失败后的查询和界面复制。USB 测试要求本机作为 OTG 主机连接对应模式下已授权的目标；缺少目标时跳过对应测试。

Instrumentation 界面测试可在真机用 `adb shell am instrument -w -e class <测试类或 #方法> com.sky22333.skyadb.test/androidx.test.runner.AndroidJUnitRunner` 运行（前提：`app-debug-androidTest.apk` 已安装；HyperOS/MIUI 首次安装新测试包需在设备上确认「USB 安装」弹窗）。在该类系统上需注意：运行前结束 `uiautomator` 进程（其占用 UiAutomation 会导致 `UiAutomationService already registered`）；`ActivityScenario`/`createAndroidComposeRule` 的自动启动会被后台启动限制拦截而一直等待，界面测试统一改用 shell `am start` 后通过 `ActivityLifecycleMonitorRegistry` 取得 `MainActivity` 再 `setContent`；真机页面巡检对可能被悬浮底栏覆盖的节点使用语义 `OnClick` 动作而非坐标点击。界面测试通过 `launchMainActivity` 按运行时包名启动界面（可在 `applicationId` 带后缀的隔离验证包上运行），覆盖：`HomeContentTest`（已连接/未连接首页与 2×2 磁贴布局）、`AppsContentMenuTest` / `AppActionMenuUiTest`（整页托管的应用操作菜单、导出与卸载确认）、`AppsConnectedFlowTest`（应用菜单启动与卸载经 `AppsViewModel` + 仓库）、`DeviceHeaderTest`（设备信息弹窗、重启菜单、Fastboot 磁贴与弹窗、槽位选择与归档条目操作）、`DeviceConnectedFlowTest`（设备信息弹窗与重启菜单经 `DeviceViewModel` + 仓库）、`FileActionsUiTest`（长按操作、详情、重命名/删除确认/新建文件夹弹窗）、`RemoteControlUiTest`（多尺寸/横屏/大字体下按键不重叠、组间留白、点击经仓库分发与错误详情弹窗）、`SystemLogUiTest`（日志筛选与经仓库读取）、`AiStreamingVisualTest`（本地 SSE 服务驱动真实 `AiViewModel` + `AiScreen`，长回复、表格与运行中截图）、`PageVisualReviewTest`（真机遍历全部页面并截图到 `Android/data/com.sky22333.skyadb/files/visual-review`，点击统一走语义 `OnClick`，竖屏与横屏/宽屏均可执行）。

`FastbootUiTest` 默认只查询和复制结果。显式传入 instrumentation 参数 `fastbootReboot=bootloader` 或 `fastbootReboot=system` 时额外验证对应重启按钮及会话清理，测试结束后目标设备停留在所选模式。额外传入 `fastbootPrepare=true` 可从已授权的 USB ADB 目标重启到 Bootloader，再执行本轮测试；未显式指定时不会切换目标模式。

Debug 使用本地调试签名；未配置发布签名时，本地 Release APK 为未签名产物。Release 使用 R8 混淆和资源收缩。

Baseline Profile 由 `baselineprofile` 测试模块（`com.android.test` + `androidx.baselineprofile` 1.5.0）在真机上采样：`BaselineProfileGenerator.startup` 采集启动配置，`BaselineProfileGenerator.criticalUserJourney` 采集根标签切换旅程，输出经插件合并后由 AGP 自动打包进 APK；`StartupBenchmark` 用 `StartupTimingMetric` 对比 `Partial(BaselineProfileMode.Require)` 与 `CompilationMode.None()` 的冷启动耗时。`profileinstaller` 负责 Android 12 以下的配置安装。AGP 为该插件派生 `nonMinifiedRelease`（采样用）与 `benchmarkRelease`（基准测试用）变体，二者复用调试签名。生成命令为 `.\gradlew.bat :app:generateBaselineProfile`，产物位于 `app/src/release/generated/baselineProfiles/baseline-prof.txt` 与 `startup-prof.txt`；若宿主机受限无法由 Gradle 启动 adb，可在安装对应变体后直接用 `am instrument` 运行 `BaselineProfileGenerator` 与 `StartupBenchmark`（`-e androidx.benchmark.enabledRules baselineprofile|macrobenchmark`、`-e androidx.benchmark.targetPackageName com.sky22333.skyadb`）。

## 发布规范

- 当前本地默认版本号：`1.0.0`，`versionCode` 为 `10000`。
- 发布由 GitHub Actions 手动触发，工作流固定检出 `dev` 分支，创建 tag 时也固定指向 `dev`。
- 预发布标签不限制格式：去掉前缀 `v` 后作为 APK 的 `versionName`；符合 `主版本.次版本.修订版本` 时沿用数字 `versionCode`，其他标签按 UTC 日期时间（`yyMMddHH`）生成 `versionCode`。
- Release notes 根据上一个 `v*` tag 到 `dev` 分支当前提交之间的 commit message 自动生成。
- Release APK 由 CI 使用 PKCS#12 证书签名后发布为 GitHub 预发布（prerelease）。

## 当前风险与注意事项

- 依赖统一由 `AppServices` 提供，服务使用应用上下文。
- mDNS 自动发现依赖局域网 multicast / DNS-SD 支持，部分路由器、访客网络、热点隔离、跨网段场景可能无法发现服务；此时用户可继续使用网段扫描或在设置中手动配置网段。
- 局域网扫描依赖网络拓扑，手机热点、旁路由、访客网络、跨网段场景需要用户在设置中手动配置网段。
- 本机应用安装到目标设备当前只支持用户应用的单 APK 导出；Split APK / App Bundle 不在当前范围。
- Shell 是单条命令执行，不是交互式终端。Fastboot 不支持完整桌面客户端流程。
- 应用探针依赖目标设备 ADB shell 和 Android 系统 API；目标环境不兼容或连接异常时不能保证获取所有名称和图标。
- AI 图片理解、工具调用及 MCP 功能取决于所选模型、服务端及用户授予的权限；本机 Shell 不具备系统或 Root 权限。
- 设备断线后的主动心跳和自动重连当前未作为常驻功能实现，避免增加耗电和后台复杂度。

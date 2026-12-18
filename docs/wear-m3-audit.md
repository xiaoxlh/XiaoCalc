# XiaoCalc 2.0.5 · Wear Material 3 全页面重构可行性审计

> 审计对象：XiaoCalc 2.0.5（`com.xiaoxlh.xiaocalc`），`D:\Users\xiaox\Desktop\Dev\App\XiaoCalc`
> 审计日期：2026-12-19
> 审计性质：只读分析；本报告是本次审计唯一写入的文件，未修改任何源码、README 或构建文件，未运行 Gradle 构建。
> 快照说明：行号与行数取自 2026-12-19 02:20–02:31 的工作区。审计期间 `ui/GraphScreen.kt`、`ui/components/ExpressionEditor.kt`、`calc/GraphState.kt` 等存在**并行的未提交改动**（非本审计所为）；`GraphScreen.kt` 从 850 行持续增长到 1,095 行（02:31）。涉及该文件的调用点行号会漂移，报告中对它只引用稳定的函数/组件名与"约"行数；其余文件行号稳定。所有"完全 Wear M3"的行数、人日均为估算，不是承诺。

下文路径约定：

- `ui/…`、`design/…`、`adaptive/…`、`calc/…` 相对 `app/src/main/java/com/xiaoxlh/xiaocalc/`
- `test/…` 相对 `app/src/test/java/com/xiaoxlh/xiaocalc/`
- `snapshots/…` 相对 `app/src/test/snapshots/`

---

## 0. 一页结论

1. **组件层对齐是真的，页面层对齐很少。** 主题 `MaterialTheme`（colorScheme / typography / motionScheme）、`Text`、`Icon`、ripple，以及 `SwitchButton`、`Slider`、`SwipeToDismissBox` 已用 `androidx.wear.compose.material3`（下称 Wear M3）。但全项目 **0 个** `AppScaffold` / `ScreenScaffold` / `ScalingLazyColumn`、**0 个** `TimeText`、**0 个** `ScrollIndicator`、**0 个** `Card` / `ListHeader` / `Button` / ToggleButton 家族 / `Picker` / `AlertDialog` / `ConfirmationDialog`。页面骨架、键盘、编辑器、底部 sheet、选择器、时钟、旋转分发全部自研。
2. **任务前提有 5 处需要更正**（详见 §2.5）：键盘实际是 **4 列×4 行×2 页 + 4 槽 ActionBar**，不是 4×5；当前**不存在**自绘"警告/确认对话框"，也**不存在** Toast/Snackbar；`WatchScrollPage` 只被 3 屏使用；README 关于 "Surface 来自 Wear M3" 的表述与代码不符；Wear M3 1.6.2 **没有** Chip 家族、SegmentedButton、PositionIndicator、Snackbar/Toast、可组合 `Surface`。
3. **"完全符合 Wear M3" 不是换组件，而是换尺寸体系。** 设备 480×480 @320dpi = 240×240dp，当前 384du 布局的换算是 **1du = 0.625dp**。标准 Button 高 52dp（=83.2du）、CompactButton/IconButton 48dp（76.8du）、TextToggleButton 52dp、Card 最小 64dp（102.4du）、ListHeader 48dp。现在整个键盘区只有 172du = 107.5dp 高，**最多放 2 行标准 52dp 按钮**；4 行 4 键不可能与标准尺寸共存。现有键高 ≈24.5dp、头部按钮 22.5dp，`SwitchButton` 甚至要靠 `DensityScale 0.68` 才塞得下（`ui/components/SettingRow.kt:150`）。所以标准化的每条路线都绕不开"继续缩尺（套壳）"或"减密度（体验变化）"。
4. **评估口径的"完全 Wear M3"代价：** 约 **30–38 个既有文件 + 2–4 个新文件**，新增/修改 **4,800–7,300 行**（占 UI 相关 ≈8,000 行的 60–90%），**34–51 人日**（含单测/黄金图复核，不含设计评审与发布），**39 张圆屏 PNG + 1 张 GIF + 3 张方屏 PNG 全量重录**。且即便做完，键盘、图表 Canvas、GraphSheet、表达式/参数编辑器、圆屏弧形时钟仍没有对应的 Wear M3 标准件可换。
5. **推荐路线（结构标准、尺寸品牌化）：** P0 + P1，约 **20–26 个文件、1,300–2,100 行、14–21 人日**，保留 384du 密度、弧形 `ClockText`、4×4 弦长键盘、浮动头部与 GraphSheet。**不要做 P2 的"标准尺寸全量套用"**：收益是形式合规，代价是计算器核心体验与全部黄金图；TimeText、Scaffold 并不是 Wear M3 的强制项，Wear M3 也没有"必须使用 TimeText"的合规条款，是否采用是产品/设计规范选择。

---

## 1. 口径与基线

### 1.1 设备与尺寸体系

- 目标设备：小米手表 M2505W1，Android 14，480×480 @320dpi 圆形（`README.md:50`）。
- 预览/金图设备：`roundWatch = GALAXY_WATCH4_CLASSIC_LARGE.copy(screenWidth=480, screenHeight=480, xdpi=320, ydpi=320, density=XHIGH, screenRound=ROUND, softButtons=false)`（`test/ui/WatchScreenshotTest.kt:53-60`）；方屏变体为 480×480、`NOTROUND`（`test/ui/WatchSquareScreenshotTest.kt:20-26`）。
- 设计画布 384×384du（`adaptive/WatchFrame.kt` 以 `sideDp / 384` 求缩放，`scaled()` / `scaledSp()` 见 `WatchFrame.kt:44-47`）。在 480×480@320dpi 上 `scale = 240 / 384 = 0.625`：**1du = 0.625dp**，**384du = 240dp**。
- 因此 `scaledSp(23f)` 实际是 **14.4sp**，`scaledSp(15f)` 是 **9.4sp**，`SectionLabel` 的 19du 是 **11.9sp**。当前排版整体按 0.625 缩小，显著小于 Wear 默认字阶（正文约 14–16sp 量级），这是"标准组件放不下"的根因。

### 1.2 代码量基线（02:20 快照）

| 层 | 文件数 | 行数 | 备注 |
|---|---:|---:|---|
| `ui/components` | 15 | 3,086 | WatchCommon 448、InsertDialog 477、ExpressionEditor 397(→401)、Keypad 283、ActionBar 285、SettingRow 269 等 |
| `ui/*Screen.kt` | 10 | 3,859 | Calculator 328、Currency 411、Diagnostics 256、Equation 647、Graph 850(→1,095)、History 182、Settings 250、Theme 278、Units 306、Welcome 351 |
| `ui/ToolsPanel.kt` + `ui/AppPage.kt` | 2 | 155 | ToolsPanel 150、AppPage 5 |
| `MainActivity.kt` | 1 | 246 | 根容器、时钟、旋转分发、页面 AnimatedContent |
| `design/` | 5 | 248 | Color 66、Type 76、Motion 51、Theme 37、WearTheme 18 |
| `adaptive/` | 3 | 353 | Disc 28、WatchFrame 99、WatchLayout 226 |
| **UI 相关合计** | **36** | **≈7,950** | `main` 全量 63 文件 ≈12,250–12,500 行（含并行改动） |

### 1.3 测试基线

- `test/ui/WatchScreenshotTest.kt`（576 行）：37 个 `@Test`，其中 36 张圆屏 PNG（含 `calculator_theme_green`、`settings_theme_purple` 两个主题变体）+ 1 个 GIF 测试 `animate_keypad_page_switch`。
- `test/ui/WatchSquareScreenshotTest.kt`（80 行）：3 个方屏用例 `calculator_square`、`settings_square`、`diagnostics_square`。
- `snapshots/images` **39 张 PNG**（36 圆 + 3 方），`snapshots/videos` **1 个 GIF**。
- 另有 `test/ui/components/RotaryTest.kt`（48 行）、`test/ui/components/PickerOverlayGeometryTest.kt`（33 行）、`test/adaptive/DiscTest.kt` 与几何/逻辑测试（共 23 个测试文件）。`app/build.gradle.kts:87-89` 把 `verifyPaparazziDebug` 挂到 `check` 上，**黄金图是硬门禁**。

---

## 2. 现状盘点

### 2.1 已经符合 Wear M3 的部分（真实存在）

| 项 | 位置 | 事实 |
|---|---|---|
| `MaterialTheme` + 自定义主题 | `design/WearTheme.kt:10-18`、`design/Theme.kt`、`Color.kt`、`Type.kt`、`Motion.kt` | 显式传入 `colorScheme = colorSchemeFor(theme)`、`typography = XiaoCalcTypography`、`motionScheme = MotionScheme.expressive()`；**未显式传 `shapes`**（使用默认 Shapes） |
| `Text` / `Icon` | 各屏与公共组件 | 均为 `androidx.wear.compose.material3` 的 `Text` / `Icon`；自定义图标以 `ImageVector` 提供（`ui/components/Icons.kt` 104 行） |
| ripple | 键、菜单、行等 | 使用 Wear M3 的 ripple（`MaterialTheme` 默认 indication），没有手机版 Material ripple |
| `SwitchButton` | `ui/components/SettingRow.kt:61` | 标准 Wear M3 `SwitchButton`，整行铺满；但外层用 `DensityScale(factor=0.68)` 做了 0.68 密度压缩（`SettingRow.kt:150`） |
| `Slider` | `ui/components/SettingRow.kt:165,221` | `DragAdjustableSlider` 包裹 Wear M3 `Slider`，叠加拖拽手势/触觉，组件本体是标准件；`SettingsScreen.kt:108`、`ThemeScreen.kt:133,147,161` 使用 |
| `SwipeToDismissBox` | `ui/HistoryScreen.kt:105,107,112` | 使用 Wear M3 `SwipeToDismissBox` + `SwipeToDismissBoxState` + `SwipeToDismissValue.Dismissed`；是全部页面里唯一的标准列表交互组件 |
| 依赖 | `app/build.gradle.kts:104-108` | 仅 `compose-material3:1.6.2`、`compose-foundation:1.6.2`、icons-core；无 phone `androidx.compose.material3` |
| 边到边（窗口层） | `MainActivity.kt:92-95` | `WindowCompat.setDecorFitsSystemWindows(window, false)` + 隐藏 system bars；但内容 insets 由自研 `WatchFrame`（`WatchFrame.kt:73-74` 的 `systemBars` / `displayCutout` padding）和固定 384du 边距消化，未用 `Scaffold` / `PaddingDefaults` |

> 换句话说：**"主题 token + 3 个标准控件（SwitchButton / Slider / SwipeToDismissBox） + ripple" 就是目前全部的可感知 Wear M3 对齐。** 其余是自研。

### 2.2 屏幕逐页盘点

| 屏幕（文件/行数） | 当前结构与自研组件（行号） | 用到的 Wear M3 | 对齐判定 |
|---|---|---|---|
| **CalculatorScreen**（`ui/CalculatorScreen.kt`，328） | 自研 `Box + Column` 绝对分区；`WatchHeader`(122) + `ClockText`(124)、`CalcDisplay`、`Keypad`、`ActionBar`、`ToolsGrid`、`CalculatorMenu`(277)/`MenuItem`(298)、`InsertArgumentDialog`；`RotaryHandler`(93)；显示区手势（滑动切页） | 仅经公共组件间接用 `Text`/`Icon`/`MaterialTheme`/ripple | 骨架自研；无 Scaffold/TimeText/Button/ToggleButton |
| **EquationScreen**（`ui/EquationScreen.kt`，647） | `equationZones`(240) 自研分区；`WatchHeader`(129)+`ClockText`(142)；`InputFields`(259)、`EquationField`(291)、`SymbolStrip`(344)、`ModeSwitch`(388)、`ModeSlot`(433)、`ResultArea`(470)、`StepToggle`(544)；`ExpressionEditor`(206) 浮层；`RotaryHandler`(105) | `Text`/`Icon`/`MaterialTheme`/ripple | 自研输入框/分段切换/符号条；无 TextField（Wear 亦无） |
| **GraphScreen**（`ui/GraphScreen.kt`，审计中 850→1,095） | `WatchHeader`、`ClockText`、`PlotCanvas`（Canvas + 手势 pan/zoom/选点）、`PointLine`、`GraphSheet`、`SheetBar`、`SheetTools`、`SheetTool`、`FunctionList`、`FunctionRow`、`ExpressionEditor` 浮层、`discClip` 圆屏裁剪、`RotaryHandler` | `Text`/`Icon`/`MaterialTheme`/ripple | 绘图、sheet、列表全部自研；无 lazy 列表 / Card / Button |
| **UnitsScreen**（`ui/UnitsScreen.kt`，306） | `WatchHeader`(126)+`ClockText`(139)；`CalcDisplay`、`Keypad`、`ActionBar`；`SelectChip`(259,273)、`UnitChip`(252)、`CategoryDrilldownChip`(272)、`UnitPicker`(286,295)→`PickerOverlay`(206)；`RotaryHandler`(92) | `Text`/`Icon`/`MaterialTheme`/ripple | 选择器/芯片自研；无 Chip（Wear 亦无） |
| **CurrencyScreen**（`ui/CurrencyScreen.kt`，411） | `WatchHeader`(136)+`ClockText`(149)；`CalcDisplay`、`Keypad`；`CurrencyChip`(394)→`SelectChip`(401)、`CurrencyActionBar`(342)（C/退格/刷新三槽，`CalcKeyButton` 自研）、`ConsentPanel`(257)/`WideButton`(314)：自绘全屏同意面板；`PickerOverlay`(217)；`RotaryHandler`(119) | `Text`/`Icon`/`MaterialTheme`/ripple | 同 Units；同意面板非标准 AlertDialog/ConfirmationDialog |
| **SettingsScreen**（`ui/SettingsScreen.kt`，250） | `WatchScrollPage`(72)+`WatchHeader`+`ClockText`(84)+`WatchBackButton`(77)+`PageTitle`(88)；7 处 `SettingRow`(92,99,125,132,139,146,171)→`SwitchButton`；`SliderRow`(108)→`Slider`；`AboutLine`(216)、`DiagnosticsEntry`(230) 自研行；`WatchScrollIndicator`(211)；`RotaryScrollHandler`(71) | **`SwitchButton`、`Slider`**（+Text/Icon/ripple） | 行级控件部分标准；页面壳（滚动/标题/指示）自研 |
| **ThemeScreen**（`ui/ThemeScreen.kt`，278） | `WatchScrollPage`(84)+`WatchHeader`+`ClockText`(96)+`WatchBackButton`(89)+`PageTitle`(100)；`ThemePreview`(193)、`PresetSwatch`(214)、`ResetRow`(250) 自研；`SliderRow`(133,147,161)→`Slider`；`WatchScrollIndicator`(188)；`RotaryScrollHandler`(83) | **`Slider`**（+Text/Icon/ripple） | 预览/色板/重置行自研；无 Card/RadioButton |
| **HistoryScreen**（`ui/HistoryScreen.kt`，182） | `WatchScrollPage`(69)+`WatchHeader`+`ClockText`(81)+`WatchBackButton`(74)+`PageTitle`(98)；清空按钮(87-90，**无确认**)；`HistoryCard`(153) 自研卡片；`SwipeToDismissBox`(112)（state 105，Dismissed 107）；`WatchScrollIndicator`(148)；`RotaryScrollHandler`(68)；列表是普通 `Column` 而非 lazy | **`SwipeToDismissBox`**（+Text/Icon/ripple） | 滑动删除已标准；卡片/标题/滚动容器自研；无撤销、无确认 |
| **DiagnosticsScreen**（`ui/DiagnosticsScreen.kt`，256） | 自排 `Box + Column + verticalScroll`(92-123)（**不用 WatchScrollPage**）；`WatchHeader`(97)+`WatchBackButton`(100)+`ClockText`(107)+`PageTitle`(116)；`DiagRow`(177) 自研键值行；`CopyButton`(204)（`AnimatedContent` 切换"复制/已复制"，248 行内联反馈）；`WatchScrollIndicator`(139)；`RotaryScrollHandler`(91) | `Text`/`Icon`/`MaterialTheme`/ripple | 无 Card/ListHeader/Button；复制反馈是内联而非 Toast/Snackbar（后者 Wear 1.6.2 无 API） |
| **WelcomeScreen**（`ui/WelcomeScreen.kt`，351） | `WatchHeader`(101)+`ClockText`(101)；`AnimatedContent`(103) 切换 `IntroStep`(184)/`PolicyStep`(233)；`StepFooter`(269)、`PageDots`(319) 自研；入场动效 `entrance`(157)/`entranceEffect`(174)；`WatchScrollIndicator`(151)；`RotaryScrollHandler`(95) | `Text`/`Icon`/`MaterialTheme`/ripple | 无 Pager/PageIndicator/Button |
| **ToolsPanel**（`ui/ToolsPanel.kt`，150） | `ToolsGrid`(41)：2×2 自研网格；`ToolTile`(78)：自研可点卡片 + 缩放动效 | `Text`/`Icon`/ripple | 无 Card/List；2×2 网格在 Wear M3 中无标准 grid 组件对应 |

### 2.3 公共组件逐项盘点

| 组件（文件/行数） | 当前实现与准确组件名 | 判定 |
|---|---|---|
| **WatchCommon**（`ui/components/WatchCommon.kt`，448） | 导出 `rememberKeyHaptics`(74)、`WatchHeader`(88)、`WatchScrollPage`(133)、`WatchIconButton`(197)、`WatchBackButton`(244)、`WatchGlyphButton`(269)、`ClockText`(304)、`PageTitle`(418)、`WatchIcons`(429)、`HintText`(439)。`WatchHeader` = 自研 `Box/Row` + 36du 图标按钮 + 中央时钟槽（`WatchCommon.kt` 内）；`WatchScrollPage` = 自研 `Box` + `Column.verticalScroll` + 上下渐隐 scrim + 头部 overlay（133-192）；`ClockText` 圆屏用 Canvas 沿弧逐字旋转 `drawText`（319-379）、方屏用自研圆角胶囊（381-400），并有随滚动的渐隐/上移（314-318）。 | 自研；只用了 `Text`/`Icon`/`MaterialTheme`/ripple。`PageTitle` 是自研 18sp 级别标题，不是 `ListHeader` |
| **WatchLayout**（`adaptive/WatchLayout.kt`，226） | 圆屏/方屏两套 du 常量（73-82：圆屏 header top16 h40、display 60/70、keypad 134/172、action 310/42；方屏 keypad 138/188 等）；`COLUMNS=4`、`ROWS=4`（61-62）、`KEY_GAP=5`、`ACTION_ITEMS=4`、`HEADER_ICON_TOUCH=36`、`DISPLAY_CHIP_WIDTH=74`；`band()` 以弦长 × 0.96 求行宽（`rowSpecs` 204-222）。 | 自研几何；与 Wear 布局无关，是"384du 圆屏密排"的核心资产 |
| **WatchFrame**（`adaptive/WatchFrame.kt`，99） | 预览/真机包装：384du 画布、`scaled`/`scaledSp`(44-47)、`WindowInsets` padding(73-74)。 | 自研；可保留 |
| **Disc**（`adaptive/Disc.kt`，28） | 圆屏裁剪形状 `DiscShape`（`discClip`）。 | 自研；可保留 |
| **ActionBar**（`ui/components/ActionBar.kt`，285） | `ActionBar`(47)：自研 `Row`（4 槽，键宽按行）；`PageToggleChip`(147)：`AnimatedContent` 自研两态胶囊（"123"/"fx"）；`PageChip`(253)：自研小胶囊。用 Wear ripple。 | 自研；不是 `ToggleButton`/`ButtonGroup` |
| **Keypad**（`ui/components/Keypad.kt`，283；键定义 `calc/CalcKey.kt`） | `Keypad`(58)：自研 `Column/Row`、按 `WatchLayout.keyRows` 排布、`AnimatedContent` 切页（87）；`CalcKeyButton`(134)：自研 `Box.clickable` + ripple + 触觉 + `contentDescription`；`keyContainerColor`/`keyContentColor`/`dynamicGlyph`。`CalcKey.kt`：`MainKeypad`(50-55) 16 键、`FunctionKeypad`(57-62) 16 键、`keypadFor`(64)、`EquationKeypad`(69 起)。**4 列×4 行，两页 + ActionBar**。 | 自研；不是 `Button`/`FilledTonalButton` |
| **InsertDialog**（`ui/components/InsertDialog.kt`，477） | `InsertArgumentDialog`(44)：自绘全屏浮层（POWER/LOG 参数录入，含模板行、符号条、自带数字/操作键盘、`NextBar`）；子组件 `DialogHeader`(171)、`TemplateRow`(227)、`TemplateGlyph`(261)、`ContextChip`(275)、`FieldBox`(298)、`SymbolStrip`(351)、`DialogKey`(382)、`NextBar`(405)。 | 自研；非 `AlertDialog`/`Dialog`；带键盘，标准对话框装不下 |
| **ExpressionEditor**（`ui/components/ExpressionEditor.kt`，约 397→401） | `ExpressionEditor`(51)：全屏自研编辑器浮层；`EditorHeader`(142)、`EditorDisplay`(184)、`EditorTokenStrip`(253)、`EditorKeypad`(288)、`EditorKey`(366)。 | 自研；Wear M3 1.6.2 无 `TextField`，无标准编辑器模式 |
| **PickerOverlay**（`ui/components/PickerOverlay.kt`，149） | 泛型 `PickerOverlay`(36)：自绘全屏覆盖 + `Column.verticalScroll` + 列表项勾选；`PickerItem`(110)。被 Units(206,295)、Currency(217) 使用。 | 自研；非 Wear `Picker` |
| **SelectChip**（`ui/components/SelectChip.kt`，70） | `SelectChip`(21)：自研胶囊/圆角选择按钮；`ChipEmphasis`(14)。Units(259,273)、Currency(401) 使用。 | 自研；Wear 1.6.2 **无 Chip**，不能"换 Chip" |
| **SettingRow**（`ui/components/SettingRow.kt`，269） | `SettingRow`(54)=Wear `SwitchButton`(61) + 自研文字；`DensityScale`(89)；`ChoiceRow`(101) 自研可点行/色点；`SectionLabel`(153) 自研 Text；`SliderRow`(165)；`DragAdjustableSlider`(221)=Wear `Slider` + 手势。 | **SwitchButton / Slider 标准**；ChoiceRow/SectionLabel 自研 |
| **Modifiers**（`ui/components/Modifiers.kt`，53） | `overlayBlur`(20)、`overlayScrim`(31)、`discClip`(36)。 | 自研工具；与 M3 无关，保留 |
| **CalcSurface**（`ui/components/CalcSurface.kt`，43） | `CalcSurface`(26)：自研 `Box`（背景/阴影/裁剪/`LocalContentColor`）。 | 自研；Wear M3 1.6.2 **没有可组合 `Surface`**（只有 `Modifier.surface`/`paintBackground`），保留合理 |
| **CalcDisplay**（`ui/components/CalcDisplay.kt`，191） | `CalcDisplay`：自研 `AnimatedContent` + 水平滚动 + 字号自适应（`AutoSizeText` 92 行）+ 错误抖动；颜色走 `onBackground`/`onSurfaceVariant`/`error`。 | 自研；无标准对应物 |
| **Rotary**（`ui/components/Rotary.kt`，144） | `RotaryHub`(53) 状态机、`RotaryHandler`(81)（页面内焦点/选择/键页）、`RotaryScrollHandler`(91)（滚动页，自带平滑补间）、`RotaryProbe`(128)、`rotaryPixels`(32)、`RotaryTarget`(36)。`MainActivity.kt:71-81` `dispatchGenericMotionEvent` 捕获 `AXIS_SCROLL`/`AXIS_VSCROLL`，`:103` 提供 `LocalRotaryHub`。 | 自研；非 Wear foundation `rotaryScrollable` / `RotaryScrollableBehavior` |
| **Toast / Snackbar** | **不存在**。仅 Diagnostics `CopyButton` 内联"已复制/复制"（`DiagnosticsScreen.kt:248`）；清空历史直接执行（`HistoryScreen.kt:87-90`）。Wear M3 1.6.2 也**没有** Snackbar/Toast API。 | 无对应物；不是"自研待替换" |
| **警告/确认对话框** | **不存在**。现有"对话框式自绘"是 `InsertArgumentDialog`（带键盘的参数录入）、`ConsentPanel`（首次汇率免责，全屏面板）、`PickerOverlay`、`GraphSheet`、`CalculatorMenu`。破坏性操作（清空历史、重置主题）没有二次确认。 | 应"新增"标准确认流，而不是替换现有自绘确认框 |

### 2.4 需要更正的前提（源码事实）

1. **键盘不是 4×5。** `WatchLayout.ROWS=4`、`COLUMNS=4`（`adaptive/WatchLayout.kt:61-62`）；`MainKeypad` 7/8/9/÷、4/5/6/×、1/2/3/−、./0/=+ 共 16 键；`FunctionKeypad` 16 键；`EquationKeypad` 16 键（`calc/CalcKey.kt:50-69`）。视觉上"4 行键 + 底部动作行"可叫 4×4+动作行。
2. **没有自绘"警告/确认对话框"，也没有 Toast/Snackbar。** 见 §2.3 最后三行。
3. **`WatchScrollPage` 只被 3 屏使用**：History(69)、Settings(72)、Theme(84)；Diagnostics 自排 `Box+Column+verticalScroll`，Welcome 走 `PolicyStep` 内部滚动。`WatchScrollIndicator` 被 5 屏使用：Diagnostics(139)、History(148)、Settings(211)、Theme(188)、Welcome(151)。
4. **README 的 "Surface 来自 Wear M3" 与代码不符**（`README.md:172-173`）：Wear M3 1.6.2 没有 `Surface` 可组合；实际是自研 `CalcSurface`（`ui/components/CalcSurface.kt:26`）。README 中 "MaterialTheme/Typography/Text/Icon/水波纹" 的说法成立；建议后续统一文档口径（本次不改）。
5. **Wear M3 1.6.2 不存在任务清单里的若干组件**：Chip / ToggleChip / SplitToggleChip / CompactChip、SegmentedButton、PositionIndicator、Snackbar、Toast、可组合 Surface、TextField、ModalBottomSheet 均无。对应的替代是 ToggleButton 家族、`Card`、`Picker`、`AlertDialog`/`ConfirmationDialog`、`SwipeToReveal`、`ScrollIndicator`/`PageIndicator`。详见 §3。

---

## 3. Wear M3 1.6.2 可用组件与逐项对照

### 3.1 核对方法

- 从 Gradle 缓存只读提取 `compose-material3-1.6.2.aar` 的 `classes.jar`（**495 个 class**），用 `javap` 与常量池核对函数名、参数与关键尺寸 token；同一版本 `compose-foundation-1.6.2.aar` 核对 `ScalingLazyColumn`、`TransformingLazyColumn`、`rotaryScrollable` 等。
- 关键结论以**函数所在 `*Kt` 类**为准，而不是只看文件名：例如 `AppCard`、`TitleCard` 位于 `CardKt` 中，按 `AppCardKt` 搜索会误判不存在。
- 未运行 Gradle，未编译任何代码；"1.6.2 不存在"指该版本 495 个 class 中未发现对应公开 composable。

### 3.2 存在性核对结果（1.6.2）

| 类别 | 有（核对到的公开符号，节选） | 无 / 不在 1.6.2 |
|---|---|---|
| 脚手架 | `AppScaffold(modifier, timeText, containerColor, contentColor, content)`；`ScreenScaffold`（多个重载：接受 `ScrollState` / `ScalingLazyListState` / `TransformingLazyColumnState` / `LazyListState` / `ScrollInfoProvider`，参数含 `contentPadding`、`timeText`、`scrollIndicator`、`edgeButton` 等）；`HorizontalPagerScaffold` / `VerticalPagerScaffold` / `AnimatedPage` | 无裸 `Scaffold()`（`ScaffoldKt` 只有 `AnimatedIndicator`、`LocalScaffoldState` 等） |
| 时间 | `TimeText`（含 `CurvedModifier` 变体）、`currentTime(TimeSource, format)` | — |
| 指示器 | `ScrollIndicator`（`ScrollState` / `ScalingLazyListState` / `TransformingLazyColumnState` / `LazyListState` 重载）；`HorizontalPageIndicator`、`VerticalPageIndicator` | 无 `PositionIndicator` |
| Chip | 无；替代：`TextToggleButton`、`IconToggleButton`、`CheckboxButton`、`RadioButton`、`SwitchButton` 及 `SplitCheckboxButton` / `SplitRadioButton` / `SplitSwitchButton`、`ButtonGroup` | 无 `Chip` / `ToggleChip` / `SplitToggleChip` / `CompactChip` / `SegmentedButton` |
| Button | `Button`、`FilledTonalButton`、`OutlinedButton`、`TextButton`、`IconButton` / `FilledIconButton` / `FilledTonalIconButton` / `OutlinedIconButton`、`CompactButton`、`ChildButton`、`RoundButton`；`EdgeButton` 作为 `ScreenScaffold` 的 `edgeButton` 槽 | — |
| Card | `Card`、`AppCard`、`TitleCard`、`OutlinedCard`、`NonClickableCard`（均在 `CardKt`） | — |
| 列表头 | `ListHeader`、`ListSubHeader` | — |
| 对话框 | `AlertDialog`、`AlertDialogContent`；`ConfirmationDialog`、`ConfirmationDialogContent`、`SuccessConfirmationDialog`、`FailureConfirmationDialog`；`Dialog`；`OpenOnPhoneDialog` | — |
| 列表交互 | `SwipeToDismissBox`；`SwipeToReveal`、`ActionButton`、`rememberRevealState`（Wear M3） | — |
| 选择 | `Picker`、`rememberPickerState`、`PickerState`、`PickerGroup` | — |
| 步进/等级 | `Stepper`（float/int 重载）、`LevelIndicator`、`StepperLevelIndicator` | — |
| 进度 | `CircularProgressIndicator`、`LinearProgressIndicator`、`ArcProgressIndicator`、`SegmentedCircularProgressIndicator` | — |
| 其他 | `DatePicker`、`TimePicker`、`Slider`、`SwitchButton`、`CheckboxButton`、`RadioButton`、`MaterialTheme(colorScheme, typography, shapes, motionScheme)`、`ShapeDefaults`、`PaddingDefaults`、`ListHeaderDefaults`、`ScreenScaffoldDefaults`；`Modifier.surface` / `paintBackground`（无 `Surface` 可组合） | 无 `Snackbar`/`Toast`、`TextField`、`ModalBottomSheet`、`NavigationBar` |
| foundation 1.6.2 | `ScalingLazyColumn`、`TransformingLazyColumn`、`HorizontalPager`/`VerticalPager`（带 `RotaryScrollableBehavior` 参数）；`androidx.wear.compose.foundation.rotary` 的 `Modifier.rotaryScrollable(behavior, focusRequester, …)`、`rotaryHandler`、`RotarySnapSensitivityValues` | — |

### 3.3 逐项对照：Wear M3 模式 vs XiaoCalc 现状

| 模式 | 1.6.2 标准 | XiaoCalc 现状 | 标准度 / 判断 |
|---|---|---|---|
| Scaffold / AppScaffold | 有 `AppScaffold`、`ScreenScaffold`、PagerScaffold | **0 处使用**；全部自排 `Box/Column`；根窗口层已边到边（`MainActivity.kt:92`），insets 由 `WatchFrame.kt:73-74` 吸收 | ✗ 未用；`ScreenScaffold` 是 P1 的关键承载体（自带滚动指示/边部按钮/内容边距） |
| TimeText | 有 `TimeText`、`currentTime()`、弧形变体 | 自绘 `ClockText`（`WatchCommon.kt:304`）；时间由 `MainActivity.kt:130-135` 的 `SimpleDateFormat("HH:mm")` 生成，经 `time` 传给 10 屏（`MainActivity.kt:179-235`） | ✗ 未用；**非强制**；替换会丢掉圆屏弧顶品牌时钟。可把 `ClockText` 放进 `AppScaffold` 的 `timeText` 槽 |
| PositionIndicator / ScrollIndicator / PageIndicator | 无 PositionIndicator；有 `ScrollIndicator`、`Horizontal/VerticalPageIndicator` | 自研 `WatchScrollIndicator`（`WatchScrollIndicator.kt:18`，Canvas 弧/线）用于 5 屏；`PageDots`（`WelcomeScreen.kt:319`）自绘 | 部分可替换：ScrollIndicator→P0/P1；PageIndicator→Welcome(P1)；PositionIndicator 无对应 |
| Chip / ToggleChip / SplitToggleChip / CompactChip | **均无**；ToggleButton 家族 + ButtonGroup | `SelectChip`（21）、`ChoiceRow`（101）、`ModeSwitch`（388）、`ContextChip`（InsertDialog:275）、`PageToggleChip`（ActionBar:147） | ✗ 无 Chip 可换；换 ToggleButton 会从 ~30du 变 52dp（83du），视觉/布局翻倍 |
| Button 家族 | `Button`/`FilledTonalButton`/`OutlinedButton`/`TextButton`/`IconButton` 四变体/`CompactButton`/`ChildButton`/`RoundButton`/`EdgeButton` | 仅自研 `CalcKeyButton`（Keypad:134）与自研胶囊（`WideButton` 314、`StepFooter` 269、`PageToggleChip` 147、`ResetRow` 250 等）；无标准 Button | 部分可替换（P0：独立动作）；键盘不建议换 |
| Card / AppCard / TitleCard | 有（`CardKt`） | `HistoryCard`(153)、`ThemePreview`(193)、`ToolTile`(78)、`PolicyStep`(233)、`DiagRow`(177) 均自研 | ✗；P1/P2 |
| ListHeader / ListSubHeader | 有 | `PageTitle`（WatchCommon:418，5 屏）、`SectionLabel`（SettingRow:153）自研 | 可替换（P0/P1），48dp=76.8du 会明显拉高标题区 |
| AlertDialog / ConfirmationDialog | 有全套 + `Dialog` + `OpenOnPhoneDialog` | **0 处使用**；无确认流；自绘浮层是 InsertArgumentDialog / PickerOverlay / ConsentPanel / GraphSheet / CalculatorMenu | 需**新增**确认流（P0）；不能承载带键盘的编辑器；`ConfirmationDialog` 有 `onTimeout` 语义，破坏性确认要避免超时误判 |
| SwipeToDismissBox | 有（Wear M3） | `HistoryScreen.kt:112` 已用；无撤销；`SwipeToReveal` 未用 | ✓ 已标准；可升级为显式操作/确认（P0 可选） |
| Picker | 有 `Picker`/`rememberPickerState`/`PickerGroup` | `PickerOverlay`（自研列表+勾选，Units/Currency 两屏） | ✗；P1 可替换（2 屏） |
| SegmentedButton | **无** | `ModeSwitch`(388)/`ModeSlot`(433)、`PageToggleChip`(147) 自研 | 无标准对应；ToggleButton 对 / ButtonGroup 可近似，但高度 83du |
| Stepper / LevelIndicator | 有 `Stepper`、`LevelIndicator` | 未用；小数位用 Slider（`SettingsScreen.kt:108`、`ThemeScreen.kt:133,147,161`） | N/A；小数位可考虑用 Stepper（非必须） |
| MaterialTheme | `colorScheme` / `typography` / `shapes` / `motionScheme` | 已传 colorScheme、XiaoCalcTypography、`MotionScheme.expressive()`（`design/WearTheme.kt:12-17`）；shapes 用默认 | ✓ 基本达标；可选显式 Shapes |
| 透明度 / 内容边距 / 边到边 | `PaddingDefaults`、`ScreenScaffoldDefaults`、`ListHeaderDefaults` 等 | 窗口层边到边（MainActivity:92-95），insets 由 WatchFrame 处理；屏内是手写 du 边距，没有 `contentPadding`/`PaddingDefaults` | 随 Scaffold/列表迁移补齐（P1） |
| 滚动与列表 | `ScalingLazyColumn` / `TransformingLazyColumn` | 普通 `Column.verticalScroll`（WatchScrollPage:143-159、Diagnostics:118-123、Welcome PolicyStep）；History 是普通 `Column` 全量组合 | ✗；P1/P2 |
| 旋转输入 | foundation `rotaryScrollable` + `RotaryScrollableBehavior`；Picker/滚动容器有内建支持 | 自研 `RotaryHub`/`RotaryHandler`/`RotaryScrollHandler` + MainActivity 事件分发 + `RotaryTarget` 焦点区 | 滚动页可随容器迁移；键盘/显示/页签/选点仍自研（P2 也不可能全部标准） |
| Slider / SwitchButton | 有 | 已用（`SettingRow.kt:61,165,221`）；SwitchButton 被密度 0.68 压缩 | ✓ 组件达标（尺寸是缩小版） |
| ripple | 默认 | 已用 Wear ripple | ✓ |
| Toast / Snackbar | **无 API** | 无；仅内联"已复制"（Diagnostics:248） | N/A；反馈用内联、SwipeToReveal 或对话框 |
| Surface | 无可组合，仅 `Modifier.surface` | 自研 `CalcSurface`（`CalcSurface.kt:26`） | 合理保留；README 表述需修正 |

### 3.4 关键尺寸与"为什么不能就地替换"（AAR 常量池核实）

| Wear M3 1.6.2 组件 | 标准尺寸 | 换算成 du（÷0.625） | 与现布局的冲突 |
|---|---|---:|---|
| `FilledButton`/`Button` | 高 52dp | **83.2du** | 键盘区 172du 仅能放 2 行（166.4du，几无间距），4 行需 333du+；整屏高仅 384du |
| `CompactButton` / `IconButton` | 高 48dp；图标按钮宽 52dp | **76.8du**（宽 83.2du） | 现头部按钮 36du（22.5dp）、键高 39.25du（24.5dp）；48dp 触控目标是最小值的 2 倍 |
| `TextButton` | 默认 52dp；large 60dp；small 48dp | 83.2 / 96 / 76.8du | 独立页脚可放，行内不可 |
| `TextToggleButton` | 默认 52dp；large 60dp | 83.2du | `SelectChip` 现高约 30du；换后 Units/Currency 芯片行会挤占键盘/显示区 |
| `SwitchButton` | 52dp 量级 | — | 已存在但被 `SWITCH_DENSITY_SCALE = 0.68` 压缩（`SettingRow.kt:150`）才能融入行高 |
| `Card`/`AppCard`/`TitleCard` | 最小高 64dp | **102.4du** | 占 240dp 屏高的 27%；2 张卡片 + 标题 + 时间就超一屏；Tools 2×2 卡片需 204.8dp+ |
| `ListHeader` | 高 48dp | **76.8du** | 现 `PageTitle` 约 30du；每个列表页标题会高约 47du |
| `Picker` 行 | 约 52dp | 83.2du | 240dp 屏高只能完整显示约 3 行；长单位/币种名需截断 |
| `Slider`/`Stepper` | 52dp 触控带 | 83.2du | 现有 SliderRow 已用 Wear Slider，改动小 |

> 结论：把标准件原样放进 384du 画布，要么**装不下**，要么**一屏信息量减半**；若把标准件再乘 0.625 密度，则只是"穿着标准皮的缩小版"，触控目标仍不达标，也不等于 Wear 的默认观感。这就是 P2 的本质代价。

---

## 4. 逐页"完全符合 Wear M3"改造方案

> "完全"指：页面使用 Wear M3 的标准容器/组件/模式；在 1.6.2 没有对应物的部分（计算器键盘、图表 Canvas、底部 sheet、带键盘的编辑器、圆屏弧形时钟）只能保留自研，任何"完全"方案都必须为这些留豁免。以下每节给出：目标结构 → 需改组件 → 视觉变化 → 圆屏/384du 可行性与影响。

### 4.1 CalculatorScreen（`ui/CalculatorScreen.kt`，328 行）

- **目标结构（字面标准）**：`AppScaffold(timeText = { TimeText() })` → `Column`：`CalcDisplay`（保留）→ 4 列键盘改用 `Button`/`FilledTonalButton`/`CompactButton`（或 `IconButton`）→ 底部 `TextToggleButton`（"123"/"fx"）或 `ButtonGroup`；`CalculatorMenu` 改 `AlertDialog`/`Dialog` 内的 `TextToggleButton` 行；`InsertArgumentDialog`（带键盘）无法改成标准对话框，保留浮层；`ToolsGrid` 改 `Card` 列表。
- **视觉变化**：黑底 + 主题色容器可保留（Wear 支持深色/纯黑 `colorScheme`）；但键从"贴边的圆角扁键"变成 52dp 高的大圆角胶囊，间距/触感/ripple 都变"标准"；页签从自研滑动的 `PageToggleChip` 变成 83du 高的 ToggleButton；一屏信息量骤减。
- **384du/圆屏可行性**：**不可行（在保留 4×4 的前提下）**。可用高 384du；4 行 × 83.2du = 333du，仅键盘就要 333du，再加显示区（现 70du）、头部（16+40du）、动作行（42du）与间距远超 384du。即使压缩显示与头部，4 行标准 Button 也放不下；圆屏弦长约束同时作废（标准按钮由 Column 自排，边缘键会被裁）。可行路径只有：① 每页 2 行×4 列、至少 2 页（8 键/页，计算器效率显著下降）；② 标准组件再套 `DensityScale` 缩小（等于没标准）；③ 保留自研键盘。**建议 ③**。
- **交互/黄金图影响**：键盘 `AnimatedContent` 页切换 GIF、`RotaryHandler` 的键页/键位选择、显示区手势切页、`CalculatorMenu` 展开态、`InsertArgumentDialog` 都要重新验证；`calculator_idle/result/long_result/function_page/error_state`、`calculator_theme_green`、`calculator_square`、GIF 全变。

### 4.2 EquationScreen（`ui/EquationScreen.kt`，647 行）

- **目标结构**：`AppScaffold` + `ScreenScaffold` + `ScalingLazyColumn`：`ListHeader("方程")` → `EquationField`（Wear 1.6.2 无 `TextField`，只能用 foundation `BasicTextField` 或保留自绘输入）→ 符号行改 `CompactButton`/`ToggleButton`（或保留 `SymbolStrip`）→ 模式切换用两枚 `TextToggleButton`（或 `ButtonGroup`）→ `ResultArea` 用 `Card`/`AppCard` → 步骤开关用 `TextButton`/`CompactButton` → 底部 `Button`（"求解"）。`ExpressionEditor` 与 `InsertArgumentDialog` 保留全屏自研外壳，内部 header/键/符号条逐步换标准 Button。
- **视觉变化**：输入框/符号条/模式切换高度放大 2–3 倍；一屏放不下"字段+符号条+模式+结果+步骤"，需滚动；结果区从贴边文本变 `Card`（64dp+ 最小高）。Wear 的深色主题可保持黑底。
- **可行性**：圆屏可行（`ScalingLazyColumn` 自带边缘渐隐/缩放），但 384du 下可选缩尺；不缩尺时一屏只显示 1–2 个区块，求根/解方程的"输入→看结果"路径变长。符号行 13+ 键改用 `CompactButton`（48dp=76.8du 宽/高）需要横向滚动或两行，代价大。**建议保留符号条/模式条的自研小尺寸，仅换外层容器与结果 Card。**
- **影响**：`ModeSwitch` 动画、模式/焦点/表冠逻辑、`ExpressionEditor` 的 token 条；`equation_quadratic/radical/complex/system`、`expression_editor_equation` 金图。

### 4.3 GraphScreen（`ui/GraphScreen.kt`，850→1,095 行，动态）

- **目标结构**：图表区域**无标准组件**，`PlotCanvas` 保留（Canvas + `pointerInput` 手势 + 圆屏 `discClip`）。外层 `AppScaffold`；`GraphSheet` 保留自研（Wear M3 1.6.2 无 `ModalBottomSheet`/BottomSheet）。sheet 内部：`SheetBar` 文案用 `ListHeader`/`ListSubHeader` 或保留；`SheetTools` 的 4 个工具改 `CompactButton`/`IconButton`；`FunctionList`/`FunctionRow` 改 `Card`（或 `ScalingLazyColumn` + `SwipeToReveal` 删除操作）；读值/坐标用 `Text`；`ExpressionEditor` 复用。
- **视觉变化**：如果外层套 `AppScaffold`/`ScreenScaffold`，绘图区被头部/边距挤压；如果 sheet 内部换 `Card`，折叠面板高度与行高变大；"标准"的替代是取消底部 sheet、改成"图表页 + 函数列表页"两级（体验变化大，不推荐）。黑底/网格主题色可保持。
- **可行性**：绘图手势（pan/zoom/点选）与 `ScalingLazyColumn` 冲突；Wear 无图表标准件，此页的"完全 M3"只能到外壳和按钮。圆屏 `discClip` 与手势命中区保留。**建议：保留 PlotCanvas 与 GraphSheet，最多换 Theme/Text 与工具按钮。**
- **影响**：`graph_editor/parabola/cubic/multi/sine`、`expression_editor_graph`；表冠在"选函数/滚动 sheet/调参"间的焦点切换回归成本最高；并行开发中该文件仍在变动，改造需先冻结。

### 4.4 UnitsScreen（`ui/UnitsScreen.kt`，306 行）

- **目标结构**：`AppScaffold` + `ScreenScaffold`：`TimeText`/`ListHeader("单位换算")` → 输入/结果 `CalcDisplay`（保留，或包 `Card`）→ 单位选择用 `TextToggleButton`/`CompactButton`（1.6.2 无 Chip）→ 4×4 数字键盘（保留自研或标准 52dp）→ 底部动作 `Button`/`EdgeButton`；`UnitPicker` 改为 Wear `Picker`（`rememberPickerState` + `Picker`，可 `PickerGroup` 分组）+ `ScreenScaffold`。删除 `PickerOverlay` 在 Units 的 2 处调用。
- **视觉变化**：单位芯片从 ~30du 变 52dp（83du）高 ToggleButton，两个并排 + 键盘会挤；或保留自研 `SelectChip` 只换选择器。选择器从"全屏列表 + 勾选"变"滚轮，居中高亮 + 上下渐隐"，与 Wear 一致，但与现 UI 差异明显。
- **可行性**：圆屏可行（标准 Picker 为圆屏设计）；但 240dp 屏高只显示约 3 行、长单位名需省略；`Picker` 的表冠/吸附由组件接管，需移除/让位自研 `RotaryHandler` 的对应分支。单位换算页的主要效率来自 4×4 键盘 + 快捷芯片，换标准尺寸会破坏。**建议：换 Picker、换外层容器；键盘/芯片保留。**
- **影响**：`units_length/temperature`、`units_picker`、`units_picker_units`；`PickerOverlayGeometryTest` 随之失效；表冠的"端点/单位/分类"选择路径改变。

### 4.5 CurrencyScreen（`ui/CurrencyScreen.kt`，411 行）

- **目标结构**：同 Units；`CurrencyChip`→`TextToggleButton`/`CompactButton`；`CurrencyActionBar` 三槽（C/退格/刷新）→ `IconButton`×3 或 `CompactButton`；`ConsentPanel`（自绘全屏免责面板）→ `AlertDialog` 或 `ConfirmationDialog`/`Dialog`（注意 `ConfirmationDialog.onTimeout` 不能把"同意"自动确认/关闭成拒绝；免责同意更适合 `AlertDialog`/`Dialog` + `Button`）；`PickerOverlay`→`Picker`；"刷新汇率"→`FilledTonalButton`；离线/缓存提示用内联 `Text` 或 `Card`。
- **视觉变化**：同意面板从自绘全屏排版变标准对话框（卡片居中、底部按钮、标准背景遮罩）；按钮从 40du 变 83du；若同意面板改 `AlertDialog`，信息层级/密度与现稿不同。Picker 同上。
- **可行性**：圆屏可行；免责内容较长，`AlertDialog`/`ConfirmationDialog` 在 240dp 屏上必须精简文案或内部滚动（标准对话框的 content 槽可放 `Column.verticalScroll`，但会失去部分"标准"）。键盘/显示保留自研。**建议：ConsentPanel 改 `Dialog` + 标准 `Button`（P0/P1 折中），Picker 换标准（P1）。**
- **影响**：`currency_with_cache`、`currency_no_cache`、`currency_consent`；表冠操作（端点/动作槽/刷新）与 `RotaryHandler`；缓存失效/同意状态逻辑不变。

### 4.6 SettingsScreen（`ui/SettingsScreen.kt`，250 行）

- **目标结构**：`AppScaffold` + `ScreenScaffold(scrollState = rememberScalingLazyListState())`：`ListHeader("设置")` → `ScalingLazyColumn` 的 item：`Card`/`AppCard` 承载分组，或保持"无卡片分组"；7 个 `SettingRow` 继续用 `SwitchButton`（是否保留 0.68 密度缩放是设计决策）；`SliderRow` 继续用 `Slider`；`DiagnosticsEntry`/`AboutLine` 改 `Card` + `TextButton`/`CompactButton`；删除 `WatchScrollPage`、`WatchScrollIndicator`、`RotaryScrollHandler`，改用 `ScreenScaffold` 自带 `ScrollIndicator` 与 `ScalingLazyColumn` 的表冠支持（需核对并保留现有"平滑补间/焦点"手感）。
- **视觉变化**：标题 48dp（76.8du）、卡片最小 64dp（102.4du）；`SwitchButton` 若去掉 0.68 缩放，行高约 52dp（83du），一屏约 3–4 行；滚动指示变标准弧形/短条，滚动到边缘有标准渐隐/缩放。整体从"紧凑参数列表"变"疏朗卡片列表"，黑底+主题色保留。
- **可行性**：圆屏可行（正是 Wear 列表的标准场景）；384du 下可以保留缩尺，但就不是默认观感。`SettingRow` 内的 23sp/15sp scaled 字号（14.4/9.4sp）可保留也可升到默认字阶（升则更高）。**推荐：此页最适合做标准化的"样板页"。**
- **影响**：`settings`、`settings_decimals_slider`、`settings_theme_purple`、`settings_square`；滚动吸附/表冠手感变化；`SettingRow` 的自研 DensityScale 行为需回归。

### 4.7 ThemeScreen（`ui/ThemeScreen.kt`，278 行）

- **目标结构**：`ScreenScaffold` + `ScalingLazyColumn`：`ListHeader("主题")`；`ThemePreview`→`Card`；`PresetSwatch` 色板 → 标准选择控件（`RadioButton`/`SplitRadioButton` + `Text`，或保留色点 + `TextToggleButton` 选中态）；`SliderRow` 保留；`ResetRow`→`TextButton`/`OutlinedButton`；重置加 `ConfirmationDialog`；主题切换动效继续用 `MotionScheme.expressive()`。
- **视觉变化**：预览卡片更大；色板从自绘小色点变标准单选行（每行 52dp 量级）或 83du 高的 ToggleButton，预设列表更长（约 4–6 项 × 83du → 必须滚动）；重置按钮从自绘行变标准 TextButton。
- **可行性**：圆屏可行；若保留色点小布局只换外层，则"标准度"有限。**建议：外层 + Card + 确认框；色板保留自研（或做 `RadioButton` 行，接受更长滚动）。**
- **影响**：`theme_screen`、`calculator_theme_green`、`settings_theme_purple`；`PresetSwatch` 选中/切主题动效；表冠选择预设需重测。

### 4.8 HistoryScreen（`ui/HistoryScreen.kt`，182 行）

- **目标结构**：`ScreenScaffold` + `ScalingLazyColumn`：`ListHeader("历史记录")`；每个条目 `SwipeToDismissBox`（已标准）+ `Card`/`AppCard`（或保留 `HistoryCard` 自研内层）；清空按钮改 `IconButton`/`CompactButton` 并加 `ConfirmationDialog`；若需撤销：`SwipeToReveal` + `ActionButton`（显式"删除"）或保留 `SwipeToDismissBox` + 确认对话框；空态保留自绘插画/文案；删除 `WatchScrollPage`/`WatchScrollIndicator`/`RotaryScrollHandler`，由 `ScreenScaffold` 接管；`SwipeToDismissBoxState` 的 `remember` 与 lazy item key 需重写。
- **视觉变化**：`HistoryCard`→`Card` 后最小 102.4du 高、圆角/容器色/内边距标准；一屏从约 5 条变约 2 条；标题 76.8du；滚动指示变标准。滑动删除背景若改 `SwipeToReveal`，会从"整行滑出+移除"变"滑出露出操作按钮"。
- **可行性**：圆屏可行（标准列表页）；`SwipeToDismissBox` 在 `ScalingLazyColumn` 内可用，但当前 `Column` 非 lazy，需改 item key；注意与表冠滚动/点击冲突。**推荐：标准容器 + Card + 确认流。**
- **影响**：`history`、`history_empty`；行为由"滑动即删、无确认"变"确认/撤销"（是改进但属行为变更）；表冠滚动由标准容器接管。

### 4.9 DiagnosticsScreen（`ui/DiagnosticsScreen.kt`，256 行）

- **目标结构**：`ScreenScaffold` + `ScalingLazyColumn`：`ListHeader("诊断信息")`；设备信息行由 `DiagRow` 改为 `Card`/`AppCard` 包裹或 `ListHeader` 分组 + 行内 `Text`；`CopyButton`→`CompactButton`/`Button`，复制反馈保留内联"已复制"（Wear 1.6.2 无 Snackbar/Toast；不要为此引入手机版组件）；删除自排 `Column.verticalScroll` 与 `WatchScrollIndicator`；`RotaryScrollHandler` 交给标准容器。
- **视觉变化**：键值行行高/卡片边距标准；复制按钮 76.8–83.2du 高；标题 76.8du；滚动指示标准。信息可能从"一屏全见"变需滚动。
- **可行性**：圆屏可行；`DiagRow` 文本较长（设备/版本/旋转编码器信息），卡片内需处理换行/省略；圆屏左右边距要够。**推荐：标准容器 + Card + CompactButton（性价比高）。**
- **影响**：`diagnostics`、`diagnostics_square`；复制按钮动画/剪贴板逻辑不变；表冠滚动轻量回归。

### 4.10 WelcomeScreen（`ui/WelcomeScreen.kt`，351 行）

- **目标结构**：`HorizontalPager` + `HorizontalPageIndicator`（替换 `AnimatedContent` + `PageDots`），或保留 `AnimatedContent` 仅换 `PageIndicator`；`IntroStep` 用 `Card`/大标题 + Logo；`PolicyStep` 用 `ScalingLazyColumn` 或 `Card` 内滚动文本；`StepFooter`（上一步/下一步/同意并继续）改 `Button`/`OutlinedButton`/`FilledTonalButton`；入场动效可保留（`MotionScheme`）；`TimeText` 或保留 `ClockText`。
- **视觉变化**：页脚按钮高 83du、标准填充/描边样式；分页点变标准 `HorizontalPageIndicator`；政策页变卡片/列表；整体更"Wear 欢迎流"。入场动画的位移/透明度可保留，不冲突。
- **可行性**：圆屏可行（Pager + PageIndicator 是圆屏标准组合）；`HorizontalPager` 需要 `rotaryScrollableBehavior` 或自研表冠翻页，现 `RotaryScrollHandler` 逻辑要迁移；政策长文本在 240dp 内需滚动。**推荐：Pager/指示器 + 按钮；文本容器可保留自绘。**
- **影响**：`welcome_intro`、`welcome_policy`；首启/同意流程的输入法/焦点与表冠翻页回归；无方屏金图但需手工验证方屏。

### 4.11 ToolsPanel（`ui/ToolsPanel.kt`，150 行）

- **目标结构**：Wear M3 没有 grid 组件。全标准做法：改为 `ScreenScaffold` + `ScalingLazyColumn` + 4 个 `Card`/`AppCard`（或 `TitleCard`）行，每项 `Button`/`CompactButton`；或保留在 Calculator 内的 overlay，但用 `Card` 列表。`ToolsGrid` 2×2 → 单列 4 行。
- **视觉变化**：2×2 图标网格 → 单列卡片列表；每卡最小 102.4du 高，4 项需滚动（4×64dp=256dp > 240dp，加上头部/时间更不可能一屏）；点击区域/标题/描述更标准。
- **可行性**：圆屏可行；但"从计算器一键弹工具面板"的快捷性下降（或面板内滚动）。**建议保留 2×2 网格或折中为 2×2 `Card`（若高度允许：2×102.4du=204.8du + 头部 76.8du 超出 384du，仍不可一屏）→ 实际只能改单列滚动列表。**
- **影响**：`tools_panel` 金图；从计算器进入/返回的层级与动画；无其他测试。

### 4.12 公共组件去留建议

| 组件 | 处置 | 说明 |
|---|---|---|
| `WatchHeader` / `ClockText` | **保留**（P1 可挂到 `AppScaffold.timeText`） | 品牌资产；标准 `TimeText` 会丢弧形时钟；全量金图都受影响 |
| `WatchScrollPage` / `WatchScrollIndicator` | P1 删除，由 `ScreenScaffold` + `ScrollIndicator` 取代 | 只涉及 3/5 个滚动页 |
| `WatchLayout` / `WatchFrame` / `Disc` | **保留** | 384du/圆屏弦长/方屏预览的基础；P2 若标准尺寸则需大改 |
| `ActionBar` / `Keypad` | **保留**（P2 也只建议保留键区，页签可换 ToggleButton） | 尺寸与效率约束；Wear 无计算器键盘 |
| `InsertDialog` / `ExpressionEditor` | **保留外壳**，内部独立键可换 `CompactButton` | 1.6.2 无 TextField；AlertDialog 装不下 16 键键盘 |
| `PickerOverlay` | P1 删除，换 Wear `Picker`（2 屏） | 需重写选择与表冠逻辑 |
| `SelectChip` / `ChoiceRow` / `ModeSwitch` | 保留或部分换 `TextToggleButton` | 无 Chip/SegmentedButton；换则尺寸翻倍 |
| `SettingRow` / `SliderRow` / `DragAdjustableSlider` | 保留（SwitchButton/Slider 已标准） | 体积/密度可调；0.68 缩放是产品决策 |
| `CalcSurface` | 保留 | Wear 无可组合 Surface；可用 `Modifier.surface` 微调 |
| `CalcDisplay` / `AutoSizeText` / `Icons` | 保留 | 无标准对应；性能/动效已定制 |
| `Rotary` 核心 | **保留**；滚动页的 `RotaryScrollHandler` 可随标准滚动容器退场 | 标准 `rotaryScrollable` 只覆盖滚动；键/显示/选点仍自研 |
| `GraphSheet`（GraphScreen 内） | 保留 | 无标准 BottomSheet 组件 |

---

## 5. 代价评估

### 5.1 估算口径

- 1 人日 = 熟练 Compose/Wear 开发者约 6–7 小时有效工作（编码 + 自测 + 黄金图更新/复核）；不含设计评审、产品验收、发布流程。
- 行数 = 新增 + 修改行（不含纯删除），含必要注释/预览/小工具；粗估到百行级。
- 人日区间：低值 = 熟悉代码、一次通过、无返工；高值 = 含 20–30% 返工与圆屏真机联调。因不能运行构建，实际可能再上浮 10–20%。

### 5.2 P0 — 低成本组件替换（不改页面骨架，保留 384du 与自研壳）

| 编号 | 工作项 | 文件 | 行数 | 风险 | 人日 |
|---|---|---|---:|---|---:|
| P0-1 | `WearTheme` 显式补 `shapes = ShapeDefaults`（或自定义 Shapes），主题 token 收尾 | `design/WearTheme.kt` | ~15 | 几乎无视觉变化；后续组件统一 | 0.25 |
| P0-2 | 独立动作换标准 Button：`StepFooter`（Welcome:269）→`Button`/`OutlinedButton`；`WideButton`（Currency:314）→`Button`；`CopyButton`（Diagnostics:204）→`CompactButton`；`ResetRow`（Theme:250）→`TextButton`；清空按钮（History:87-90）→`CompactButton`/`IconButton` | WelcomeScreen、CurrencyScreen、DiagnosticsScreen、ThemeScreen、HistoryScreen（5 文件） | 80–140 | 240dp 宽下并排按钮/83du 高按钮挤压页脚与面板；圆屏边缘；6 张金图 | 1.5–2.5 |
| P0-3 | 新增确认流：清空历史、重置主题前弹 `ConfirmationDialog`（或 `AlertDialog`）；`ConfirmationDialog` 有 `onTimeout`，破坏性操作要避免超时误判 | HistoryScreen、ThemeScreen（+0–1 公共 helper） | 60–100 | 低–中；需设计确认文案；新增 2 张金图 | 1.0–1.5 |
| P0-4 | 滚动指示换标准 `ScrollIndicator`，删 `WatchScrollIndicator`（5 屏调用点）；若无法脱离 `Scaffold` 独立定位则此步并入 P1 | WatchScrollIndicator.kt（删）、Diagnostics/History/Settings/Theme/Welcome 5 屏 | 40–70 | `ScrollIndicator` 的定位/渐隐依赖 scaffold 状态；若不成立需回退 | 0.5–1.0 |
| P0-5 | （可选）滑动删除升级：`SwipeToDismissBox`→`SwipeToReveal` + `ActionButton`（显式删除），或保留 dismiss + 确认框 | HistoryScreen | 40–60 | 交互变更；需重测滑动/表冠/点击冲突 | 0.5–1.0 |
| **P0 合计** | | **10–12 文件**（含 1 删除） | **280–450** | 约 8–12 张金图重录/复核 + 2 张新增 | **4–6 人日** |

### 5.3 P1 — 中等结构改造（结构标准、尺寸品牌化；保留 384du 密度与品牌时钟）

| 编号 | 工作项 | 文件 | 行数 | 风险 | 人日 |
|---|---|---|---:|---|---:|
| P1-1 | `AppScaffold` 根容器（`MainActivity` + `WatchCommon` + 10 屏去重时间）；`timeText` 槽放 `ClockText`（推荐）或标准 `TimeText`（不推荐，见 §6） | MainActivity、WatchCommon、10 屏（~12 文件） | 150–250 | 圆屏/方屏 insets、边缘、重复时间、表冠焦点；**39 张圆屏 + 3 方屏金图全部需复核** | 2–3 |
| P1-2 | 5 个滚动页改 `ScreenScaffold` + `ScalingLazyColumn` + 标准 `ScrollIndicator` + `ListHeader` + `Card`/`AppCard`；删 `WatchScrollPage`/`WatchScrollIndicator`；`HistoryCard`→`Card`；`ThemePreview`→`Card`；`DiagRow` 入 Card；`SectionLabel` 保留或 `ListSubHeader` | History、Settings、Theme、Diagnostics、Welcome；WatchCommon；SettingRow（~8–10 文件） | 500–800 | `SwipeToDismissBox` 进 lazy 列表；`ScalingLazyColumn` 表冠吸附/渐隐；卡片 102.4du 高、内容溢出；`SwitchButton` 行高；方屏 | 4–6 |
| P1-3 | Units/Currency 选择器改 Wear `Picker`（`rememberPickerState` + `Picker`，可 `PickerGroup`）；删 `PickerOverlay` 调用与实现；表冠交由 Picker/标准滚动 | UnitsScreen、CurrencyScreen、PickerOverlay.kt（删）、Rotary 相关（3–4 文件） | 150–250 | 240dp 仅约 3 行可见；长名称；选中/返回/表冠行为；`PickerOverlayGeometryTest` 失效 | 2–3 |
| P1-4 | （可选，不推荐）编辑器内符号条/模式切换换 `CompactButton`/`TextToggleButton`：`SymbolStrip`(344)、`ModeSwitch`(388)、Editor token 条、InsertDialog `ContextChip`/`SymbolStrip` | EquationScreen、ExpressionEditor、InsertDialog（3 文件） | 100–180 | 高度×2 挤压结果区；模式动画丢失；约 6–8 张金图 | 1–2 |
| P1-5 | Welcome 改 `HorizontalPager` + `HorizontalPageIndicator`（替换 `PageDots`/`AnimatedContent` 或仅替换指示器）；`StepFooter` 标准按钮（P0-2 已做按钮时只改 Pager） | WelcomeScreen（+0–1 文件） | 80–120 | 表冠翻页与入场动效回归；2 张金图 | 1–1.5 |
| **P1 合计** | | **20–24 文件**（去重后） | **1,000–1,700** | 18–28 张圆屏金图 + 2–3 张方屏需重录/复核 | **10–15 人日**（含可选 P1-4 的 1–2；不含则 9–13.5） |

> P1 中若不做 P1-1（AppScaffold），P1-2 仍成立（`ScreenScaffold` 可单独用于内容区），受影响金图约 14–20 张；但"用了标准 Scaffold"这一项不成立。

### 5.4 P2 — 完全规范化重写（评估口径的"完全 Wear M3"）

前提：放弃"384du 统一缩放 + 品牌尺寸"，全面采用 Wear 默认尺寸/字阶/边距（`Typography` 默认、`PaddingDefaults`、`ScreenScaffoldDefaults.contentPadding`、`TimeText`、`48dp` 触控目标）。保留项仅限 1.6.2 无标准对应物的部分（PlotCanvas、GraphSheet、键盘如坚持自研、CalcDisplay、Rotary 核心）。

| 编号 | 工作项 | 主要文件 | 行数 | 风险 | 人日 |
|---|---|---|---:|---|---:|
| P2-A | 计算器/方程/换算/汇率/图表/ToolsPanel 六个"工作台"按默认尺寸重排 + `ActionBar`/`Keypad` 壳重写（或接受键盘降为每页 8 键） | CalculatorScreen、EquationScreen、UnitsScreen、CurrencyScreen、GraphScreen、ToolsPanel、ActionBar、Keypad、CalcDisplay（9–10 文件） | 2,000–3,000 | **4×4 键盘无法保留**；整屏信息量减半；方程/单位流程变长；Graph 手势与 Sheet 高度；所有工作台金图 | 11–16 |
| P2-B | 编辑器/浮层外壳与公共适配重写：`InsertDialog`、`ExpressionEditor`、`WatchCommon`、`WatchLayout`、`WatchFrame`、`Rotary`、`SelectChip`、`Modifiers`、`AutoSizeText`、`MainActivity`；`SelectChip` 视情况删除 | 9–11 文件 | 1,000–1,700 | 无 TextField/AlertDialog 可承载编辑器；表冠双接管（自研 Hub vs 标准 rotary）；圆屏/方屏适配 | 5–8 |
| P2-C | 主题/时间/字阶/Shapes 与 `TimeText` 全面切换 + 384du 布局改为 Wear 默认 dp 尺寸与边距 + 双形态（圆/方）验证 | design/*、adaptive/*、WatchCommon、MainActivity、全部屏（6–8 文件） | 500–800 | `ClockText` 被 `TimeText` 取代（品牌丢失）；全量金图重录与人工验收；字阶/截断/溢出 | 4–6 |
| **P2 合计（增量）** | | **新触及 10–14 文件；累计 30–38 既有 + 2–4 新文件** | **3,500–5,100** | **39 张 PNG + 1 GIF + 3 张方屏全量重录**；新增 4–8 张新交互金图；`RotaryTest`/`PickerOverlayGeometryTest`/`DiscTest` 视保留项更新 | **20–30 人日** |

### 5.5 总账

| 路线 | 既有文件（约） | 新增/修改行数 | 人日（含测试与返工） | 黄金图 |
|---|---:|---:|---:|---|
| P0 | 10–12 | 280–450 | 4–6 | 8–12 张重录 + 2 新增 |
| P1 | 20–24（去重后） | 1,000–1,700 | 10–15 | 18–28 张圆屏 + 2–3 方屏 |
| **P0+P1（推荐）** | **20–26** | **1,300–2,100** | **14–21** | 22–39 张；若做 P1-1 AppScaffold 则 39 张全需复核 |
| P2 增量（在 P0+P1 基础上） | 累计 30–38 既有 + 2–4 新 | 3,500–5,100（累计 4,800–7,300） | **20–30** | 全量 |
| **P0+P1+P2（评估意义的"完全"）** | **30–38 既有 + 2–4 新** | **4,800–7,300（≈UI 基线 60–90%）** | **34–51** | **39 PNG + 1 GIF + 3 方屏全量重录 + 4–8 新增** |

> 说明：P2 增量只计 P0/P1 未覆盖的工作台重排、外壳重写、字阶/时间/双形态与全量验收（P2-A/B/C 的文件数为累计口径）。若跳过 P0/P1 直接做 P2，因复用少、返工多，约 28–42 人日；按阶段做建议按 **34–51 人日** 排期（单人约 7–10 周；2 人并行约 4–5 周，但视觉验收/金图重录与真机表冠回归不易并行）。

### 5.6 测试与黄金图影响

| 阶段 | 直接受影响的既有金图 | 新增/失效测试 | 人工验收重点 |
|---|---|---|---|
| P0 | `welcome_intro`、`welcome_policy`、`currency_consent`、`diagnostics`、`theme_screen`、`history`、`history_empty`、`settings`（滚动指示）约 8–12 张；主题变体可能连带 | 新增 2 张确认对话框金图；`WatchScreenshotTest` 不变结构 | 83du 按钮是否压住圆屏页脚/边缘；对话框在 240dp 的文案与按钮排布 |
| P1 | `settings`、`settings_decimals_slider`、`settings_theme_purple`、`theme_screen`、`history`、`history_empty`、`diagnostics`、`welcome_intro`、`welcome_policy`、`units_picker`、`units_picker_units` + 主题变体，约 18–28 张；若做 P1-1 则 39 张 + 3 方屏 | `PickerOverlayGeometryTest` 删除/重写；`RotaryTest` 视 `Rotary.kt` 改动更新；建议新增 `Picker` 选择/返回与滑动删除交互的仪器测试 | 表冠在"滚动/选择/翻页"的接管与平滑度；`SwipeToDismissBox` 在 `ScalingLazyColumn` 中；长单位名；`SwitchButton` 行高；方屏 |
| P2 | **39 PNG + 1 GIF + 3 方屏全部重录**；新增 4–8 张 | `RotaryTest`、`DiscTest`、键位/几何测试按保留程度重写或删除；`FunctionAnalysisTest` 等逻辑测试不涉及 UI | 每张金图人工看圆屏裁剪/截断/溢出；真机 M2505W1 上逐页走查表冠、手势、返回、输入；性能/帧率/发热 |

> 机械成本：`recordPaparazziDebug` 重录很快（数分钟级）；真正成本是**逐张人工验收**（39+1+3 张，叠加主题变体/圆屏边缘/文字截断），P2 验收约 3–5 人日，已含在 P2-C 中。

### 5.7 风险清单（按影响排序）

| 风险 | 触发阶段 | 说明 | 缓解 |
|---|---|---|---|
| 视觉回归 / 设计不认 | P0 按钮、P1 列表与 Picker、P2 全部 | 标准尺寸把"信息密集型圆屏"变成"疏朗 Wear 风"；83du 按钮、102.4du 卡片、76.8du 标题与现有设计语言差异明显 | 每阶段先做 1–2 屏 spike + 真机/金图对比，再批量推进；保留 384du 缩放层与 ClockText；把"是否接受密度下降"先交产品确认 |
| 圆屏/方屏布局 | P1-2、P1-3、P2 | 标准容器自带的渐隐/边距与圆屏弦长、`discClip` 叠加可能产生边缘裁切；方屏无 P1/P2 金图（只有 3 张） | 补方屏金图；`ScreenScaffold` 的 `contentPadding` 在圆/方两种 `round` 下分别调；保留 `WatchLayout` 做 384du 适配 |
| 表冠双接管/手感回退 | P1-1、P1-2、P1-3、P1-5 | 自研 `RotaryHub`/`RotaryHandler` 与标准 `rotaryScrollable`/`Picker` 同时收事件会抢事件；`ScalingLazyColumn` 的表冠吸附与当前"减速补间+焦点区"手感不同 | 逐屏迁移时先移除该屏旧 handler；在真机 M2505W1 上验证表冠；保留 `RotaryHub` 给键盘/显示/按键区；必要时只用标准容器但禁用其 rotary，由自研接管（牺牲"标准"） |
| 交互回归 | P1-3、P1-5、P2 | Picker 从列表+勾选变滚轮；Welcome 从 AnimatedContent 变 Pager；键盘翻页/手势切页/Graph 手势 | 交互测试 + 真机走查；保留返回/关闭路径；Graph 手势区与列表区隔离 |
| 黄金图门禁 | 全部 | `check` 依赖 `verifyPaparazziDebug`（`app/build.gradle.kts:87-89`）；每次改共享组件会大面积变图 | 分批提交、分批 record；先改 `WatchCommon` 再逐屏；在 PR 中附关键对比图 |
| 测试失效 | P1-3、P2 | `PickerOverlayGeometryTest`、`RotaryTest`、`DiscTest` 与键位/几何断言绑定自研实现 | 明确保留/删除清单；删除前迁出仍成立的断言（圆屏弦长等若保留键盘则继续有效） |
| 性能/续航 | P1-2、P2 | 当前是手写 `Column`（非 lazy）与自绘轻量指示；标准组件带 ripple/阴影/动画/渐隐层；P2 卡片阴影多、`ScalingLazyColumn` 在低端手表上需实测 | 保留纯黑背景（OLED 省电）；减少阴影/透明层；真机测帧率与发热；`ScalingLazyColumn` 只用于确实需要滚动的页 |
| 无障碍/触控目标 | P0–P2 累计 | 当前键高 24.5dp、头部按钮 22.5dp、说明文字 9.4sp，低于 48dp 触控目标与常规字号；P0/P1 保留 384du 时**不会改善**，只有 P2 才达标（代价是密度） | 若 a11y 是目标，需产品层接受 P2 的密度；否则在文档中记录为已知取舍；至少保留现有 `contentDescription` 与触控反馈 |
| 与并行开发冲突 | 即时 | `GraphScreen.kt`、`ExpressionEditor.kt`、`GraphState.kt` 等在审计期间持续变更（850→1,095 行），改造前需冻结基线 | 先合并/冻结并行改动，再按本报告 P0→P1 推进；行号以冻结提交为准重定位 |

### 5.8 性能

- 现状的 4×4 键盘是一次性组合的静态 `Column/Row`，无 lazy 开销；`AnimatedContent` 只切两页；自绘 Canvas 指示器/时钟和 `WatchScrollIndicator` 都很轻。这是低端手表上流畅的基础。
- P1 引入 `ScalingLazyColumn`/`Picker` 后：标准组件针对手表优化，240dp 屏上一般可接受，但会带来 item 缩放/渐隐图层；`SwipeToDismissBox` 在 lazy 列表中的状态管理、`Picker` 的滚轮 draw 需实测。`ScrollIndicator` 的渐隐动画开销很小。
- P2：若全面使用 `Card` 阴影/`ElevatedCard`、`ripple` 和更多动画，低端手表（M2505W1）上滚动帧率与发热可能退化；纯黑背景 + 少阴影 + 复用 Canvas 是控制手段。Graph 页（手势 + Canvas + 100+ 行 sheet）始终是性能重点，改造不应增加其每帧开销。
- 结论：**性能不是 P0/P1 的阻断项，但 P1 上线前必须在真机跑一遍关键路径（列表滚动、Picker 滚轮、表冠、键页切换 GIF 对应动画）；P2 需要单独的性能验收。**

---

## 6. 结论与建议

### 6.1 值得做

1. **P0（约 4–6 人日，可独立排期）**：标准 Button 替换独立动作（Welcome 页脚、Consent `WideButton`、Diagnostics 复制、Theme 重置、History 清空）；为清空历史/重置主题加 `ConfirmationDialog`；滚动指示换标准 `ScrollIndicator`；主题补 `Shapes`；History 加撤销（`SwipeToReveal`）或确认。收益：可感知的 Wear 一致性、触控面积/标准反馈、补齐破坏性操作确认；风险可控。
2. **P1-2 五个滚动页（Settings/Theme/History/Diagnostics/Welcome）**：`ScreenScaffold` + `ScalingLazyColumn` + `ScrollIndicator` + `ListHeader` + `Card`，这是投入产出比最高的结构改造；同时把 `WatchScrollPage`/`WatchScrollIndicator` 退场。约 4–6 人日。
3. **P1-3 选择器换标准 `Picker`**（Units/Currency）：交互与观感最"Wear"的一处；约 2–3 人日；需重写 `PickerOverlay` 相关测试与表冠路径。
4. **P1-5 Welcome 的 `HorizontalPager` + `PageIndicator`**：小改动、观感提升；约 1–1.5 人日。
5. **P1-1 的折中方案**：用 `AppScaffold`，但 `timeText` 槽放品牌 `ClockText`（不换 `TimeText`）；收益是真正接入标准脚手架/insets 模式，视觉变化可控（时间位置/边距仍会变，39 张金图仍需复核）。可延后到 P1 其他项稳定后再评估。

### 6.2 不该做 / 应保留（"不为了 Wear M3 而 Wear M3"）

1. **不换 `ClockText`→`TimeText`**：弧形时钟是两个形态的品牌记忆点（圆屏 Canvas 弧字 `WatchCommon.kt:319-379`、方屏胶囊 381-400），也是现有设计稿与金图的核心；`TimeText` 只是标准建议，Wear M3 没有强制条款，换成它只会得到"像别的手表"的普通时间显示，并让全部金图失效。若做 `AppScaffold`，把它放进 `timeText` 槽即可。
2. **不把 4×4 键盘换成标准 `Button`**：一屏只能放 2 行标准按钮，4×4 要么消失要么靠再次缩尺（假标准）；弦长键盘 + `ActionBar` 是计算器效率的核心。保留 `Keypad`、`CalcKeyButton`、`ActionBar` 的 `PageToggleChip`（可单独把页签换 `TextToggleButton`，但收益低、高度变 83du，不建议）。
3. **不把 `InsertArgumentDialog`/`ExpressionEditor` 换成 `AlertDialog`/`ConfirmationDialog`**：Wear 1.6.2 无 `TextField`，标准对话框装不下 16 键键盘 + 模板行 + 符号条；保留全屏外壳，内部按钮可逐步标准。
4. **不把 `GraphSheet` 换成标准底部表**：1.6.2 无 `ModalBottomSheet`/BottomSheet 组件；若硬做只能改成"图表/函数列表"两级页面，破坏现有图形探索体验。
5. **不把 `SelectChip` 硬换成 Chip / 不把 `ModeSwitch` 硬换成 SegmentedButton**：1.6.2 没有这些组件；`TextToggleButton` 是 52dp（83du），会让单位/币种选择行与方程模式行高度翻倍，挤爆 384du 布局。保留小尺寸自研选择控件，或仅在"单位/币种改用 Picker"后精简。
6. **不重写 `CalcSurface`/`CalcDisplay`/`AutoSizeText`/`Icons`/`PlotCanvas`/`Rotary` 核心**：Wear M3 没有对应标准件；它们是产品差异与正确性的基础；仅需在 `Modifier.surface`/颜色 token 层面做内部对齐。
7. **不做 P2 全量"默认尺寸"重写**：评估意义下"完全 Wear M3"= 34–51 人日、UI 层 60–90% 重写、全量金图重录，且最终仍要保留键盘/图表/sheet/编辑器/时钟中的多数自研件；换来的主要是"形式合规"和密度下降，投入产出比低。若目标是"像 Wear 官方应用"，先明确哪些页面愿意牺牲信息密度，再局部做 P2，而不是全量。

### 6.3 推荐路线（约 3–4 周，14–21 人日）

1. **第 1 周 — P0**：确认流 + 标准 Button + ScrollIndicator/主题 Shapes；录图、真机验收（4–6 人日）。
2. **第 2–3 周 — P1-2 + P1-3**：先 Settings 做样板（1 页验证 `ScreenScaffold`/`ScalingLazyColumn`/Card/表冠/方屏），再 History、Diagnostics、Theme、Welcome；随后 Units/Currency 的 `Picker`（约 6–9 人日）。
3. **第 3–4 周 — P1-5 + P1-1（折中）**：Welcome Pager；视前两项稳定后决定是否把 `AppScaffold` + `ClockText` 槽落地；全量金图复核、表冠/手势/性能回归（约 4–6 人日）。
4. **P1-4 不做**；P2 只有产品明确接受"信息密度下降 + 全量重做"时才启动，单独立项（20–30 人日增量）。

### 6.4 若必须做到"评估意义上的完全 Wear M3"

- **总改动量**：约 **30–38 个既有 UI 文件 + 2–4 个新文件**；**4,800–7,300 行**新增/修改（UI 基线 ≈7,950 行的 **60–90%**）；删除/重写约 3,000–5,000 行；`WatchScrollPage`/`WatchScrollIndicator`/`PickerOverlay` 退场，`SelectChip`/`ChoiceRow`/`ModeSwitch` 视情况保留或删除。
- **总工期**：**34–51 人日**（单人约 7–10 周；2 人并行约 4–5 周，但视觉验收与真机表冠回归不宜并行）；其中 P0 4–6、P1 10–15、P2 增量 20–30。
- **测试**：39 张圆屏 PNG + 1 张 GIF + 3 张方屏 PNG 全量重录（另新增 4–8 张交互金图）；`PickerOverlayGeometryTest` 删除/重写，`RotaryTest`/`DiscTest` 按保留项更新；`check` 仍会跑 `verifyPaparazziDebug`（`app/build.gradle.kts:87-89`）。
- **仍然无法"完全标准"的部分**：计算器键盘与显示、图表 Canvas、GraphSheet、带键盘的 InsertDialog、ExpressionEditor（无 TextField）、以及（若保留）弧形时钟；若连这些也强制标准，计算器主屏需接受"每页 8 键 + 滚动"或"两行键"的体验降级。**建议对外表述为"评估意义的完全 = 所有可标准化的页面/组件对齐 Wear M3，保留 4 类无标准对应物的自研件"，不要把总工期理解为"全部 UI 变成官方组件"。**

---

## 附录 A · 黄金图清单（`test/ui/WatchScreenshotTest.kt`）

- 圆屏 36 张 PNG（37 个 `@Test` 中 36 张静态 + 1 GIF）：
  `calculator_theme_green`、`settings_theme_purple`、`theme_screen`、`insert_power_dialog`、`insert_log_dialog`、`calculator_idle`、`calculator_result`、`calculator_long_result`、`calculator_function_page`、`calculator_error_state`、`welcome_intro`、`welcome_policy`、`diagnostics`、`history_list`、`history_empty`、`settings`、`units_length`、`units_temperature`、`units_picker`、`units_picker_units`、`equation_quadratic`、`equation_radical`、`equation_complex`、`equation_system`、`graph_editor`、`graph_parabola`、`graph_cubic`、`graph_multi`、`graph_sine`、`settings_decimals_slider`、`tools_panel`、`currency_with_cache`、`currency_no_cache`、`currency_consent`、`expression_editor_equation`、`expression_editor_graph`；GIF：`animate_keypad_page_switch`。
- 方屏 3 张（`test/ui/WatchSquareScreenshotTest.kt`）：`calculator_square`、`settings_square`、`diagnostics_square`。
- 录制方式：Paparazzi `DeviceConfig.GALAXY_WATCH4_CLASSIC_LARGE.copy(...)`（`WatchScreenshotTest.kt:53-60`），主题 `android:style/Theme.Material.NoActionBar`（`:64-67`）；`snapshot()` 辅助（`:95-107`）用 `unsafeUpdateConfig(deviceConfig = device)` 包 `XiaoCalcTheme + WatchFrame`。

## 附录 B · 已核对的 1.6.2 符号（节选）

- 有：`AppScaffold`、`ScreenScaffold`、`PagerScaffold`、`TimeText`、`currentTime`、`ScrollIndicator`、`HorizontalPageIndicator`、`VerticalPageIndicator`、`Card`、`AppCard`、`TitleCard`、`OutlinedCard`、`NonClickableCard`、`ListHeader`、`ListSubHeader`、`Button`、`FilledTonalButton`、`OutlinedButton`、`TextButton`、`IconButton`、`FilledIconButton`、`FilledTonalIconButton`、`OutlinedIconButton`、`CompactButton`、`ChildButton`、`RoundButton`、`TextToggleButton`、`IconToggleButton`、`CheckboxButton`、`RadioButton`、`SwitchButton`、`SplitCheckboxButton`、`SplitRadioButton`、`SplitSwitchButton`、`ButtonGroup`、`Slider`、`Stepper`、`LevelIndicator`、`StepperLevelIndicator`、`AlertDialog`、`ConfirmationDialog`、`SuccessConfirmationDialog`、`FailureConfirmationDialog`、`Dialog`、`OpenOnPhoneDialog`、`Picker`、`rememberPickerState`、`PickerGroup`、`SwipeToDismissBox`、`SwipeToReveal`、`ActionButton`、`rememberRevealState`、`DatePicker`、`TimePicker`、`MaterialTheme`、`ShapeDefaults`、`PaddingDefaults`、`ScreenScaffoldDefaults`、`Modifier.surface`；以及 foundation 的 `ScalingLazyColumn`、`TransformingLazyColumn`、`Modifier.rotaryScrollable`、`RotaryScrollableBehavior`、`rotaryHandler`。
- 无：`Chip`、`ToggleChip`、`SplitToggleChip`、`CompactChip`、`SplitToggleButton`、`SegmentedButton`、`PositionIndicator`、`Snackbar`、`Toast`、`TextField`、`ModalBottomSheet`、`NavigationBar`、可组合 `Surface`、独立 `Scaffold()`。

## 附录 C · 审计方法与证据

- 只读核对 `app/build.gradle.kts`（`:87-89`、`:92`、`:104-108`）、`README.md`（`:50`、`:90-105`、`:113-117`、`:170-174`）、全部 36 个 UI 相关 Kotlin 文件和 23 个测试文件；用 `grep`/逐文件函数清单核对组件使用与行号。
- 从 `%USERPROFILE%\.gradle\caches\modules-2\files-2.1\androidx.wear.compose\compose-material3\1.6.2\...\compose-material3-1.6.2.aar` 只读提取 `classes.jar`（495 个 class），以 `javap` 与常量池核对函数与尺寸；`compose-foundation-1.6.2.aar` 同法核对滚动/旋转 API。提取物仅在工作目录/临时目录，不进入仓库源码。
- 未运行 Gradle、未编译、未改源码；行号以 2026-12-19 02:20–02:31 工作区为准（`GraphScreen.kt` 等并行改动导致的行号漂移已在 §0/§4.3 标注）。
- 所有"完全 Wear M3"的改造量、人日、金图影响均为基于上述事实的工程估算；真机验证（小米手表 M2505W1）与设计评审需在立项后补充。

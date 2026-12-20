package com.xiaoxlh.xiaocalc.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import com.xiaoxlh.xiaocalc.adaptive.scaled
import com.xiaoxlh.xiaocalc.ui.components.SliderRow
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenRound
import com.xiaoxlh.xiaocalc.adaptive.WatchFrame
import com.xiaoxlh.xiaocalc.calc.AngleUnit
import com.xiaoxlh.xiaocalc.calc.CalcKey
import com.xiaoxlh.xiaocalc.calc.CalcSettings
import com.xiaoxlh.xiaocalc.calc.CalculatorState
import com.xiaoxlh.xiaocalc.calc.CurrencyState
import com.xiaoxlh.xiaocalc.calc.EquationMode
import com.xiaoxlh.xiaocalc.calc.EquationState
import com.xiaoxlh.xiaocalc.calc.FunctionAnalysis
import com.xiaoxlh.xiaocalc.calc.GraphState
import com.xiaoxlh.xiaocalc.calc.HistoryEntry
import com.xiaoxlh.xiaocalc.calc.InMemoryHistoryStore
import com.xiaoxlh.xiaocalc.calc.InMemoryRateStore
import com.xiaoxlh.xiaocalc.calc.InMemorySettingsStore
import com.xiaoxlh.xiaocalc.calc.RateCodec
import com.xiaoxlh.xiaocalc.calc.RateTable
import com.xiaoxlh.xiaocalc.calc.ThemeColor
import com.xiaoxlh.xiaocalc.calc.themeSpec
import com.xiaoxlh.xiaocalc.calc.UnitCategory
import com.xiaoxlh.xiaocalc.calc.Units
import java.math.BigDecimal
import com.xiaoxlh.xiaocalc.calc.UnitConverterState
import com.xiaoxlh.xiaocalc.data.RateSource
import com.xiaoxlh.xiaocalc.design.XiaoCalcTheme
import com.xiaoxlh.xiaocalc.ui.components.InsertArgumentDialog
import com.xiaoxlh.xiaocalc.ui.components.InsertKind
import com.xiaoxlh.xiaocalc.ui.components.ExpressionEditor
import com.xiaoxlh.xiaocalc.ui.components.PickerOverlay
import org.junit.Rule
import org.junit.Test

class WatchScreenshotTest {
    private val roundWatch = DeviceConfig.GALAXY_WATCH4_CLASSIC_LARGE.copy(
        screenWidth = 480,
        screenHeight = 480,
        xdpi = 320,
        ydpi = 320,
        density = Density.XHIGH,
        screenRound = ScreenRound.ROUND,
        softButtons = false,
    )

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = roundWatch,
        theme = "android:style/Theme.Material.NoActionBar",
        showSystemUi = false,
    )

    private fun state(
        result: String? = null,
        history: List<HistoryEntry> = emptyList(),
        angleUnit: AngleUnit = AngleUnit.DEG,
    ): CalculatorState {
        val store = InMemorySettingsStore()
        val state = CalculatorState(store, InMemoryHistoryStore(history)) { 1_700_000_000_000L }
        state.updateSettings { it.copy(angleUnit = angleUnit) }
        if (result != null) {
            for (c in result) {
                when (c) {
                    in '0'..'9' -> state.onKey(CalcKey.Digit(c))
                    '+' -> state.onKey(CalcKey.Plus)
                    '×' -> state.onKey(CalcKey.Times)
                    '÷' -> state.onKey(CalcKey.Divide)
                    '^' -> state.onKey(CalcKey.Power)
                    'π' -> state.onKey(CalcKey.Pi)
                    else -> Unit
                }
            }
            state.onKey(CalcKey.Equals)
        }
        return state
    }

    private fun snapshot(
        name: String,
        device: DeviceConfig = roundWatch,
        theme: ThemeColor = ThemeColor.RED,
        content: @Composable () -> Unit,
    ) {
        paparazzi.unsafeUpdateConfig(deviceConfig = device)
        paparazzi.snapshot(name = name) {
            XiaoCalcTheme(themeColor = theme) {
                WatchFrame(modifier = Modifier.fillMaxSize()) { content() }
            }
        }
    }

    @Test
    fun calculator_theme_green() {
        snapshot("calculator_theme_green", theme = ThemeColor.GREEN) {
            CalculatorScreen(
                controller = state(result = "12345×678"),
                time = "10:24",
                onNavigate = {},
            )
        }
    }

    @Test
    fun settings_theme_purple() {
        snapshot("settings_theme_purple", theme = ThemeColor.PURPLE) {
            SettingsScreen(controller = state(), time = "10:24", onNavigate = {})
        }
    }

    @Test
    fun theme_screen() {
        val controller = state()
        controller.updateSettings { it.copy(customAccent = 0xFF9B6BFFL) }
        paparazzi.unsafeUpdateConfig(deviceConfig = roundWatch)
        paparazzi.snapshot(name = "theme_screen") {
            XiaoCalcTheme(theme = controller.settings.themeSpec()) {
                WatchFrame(modifier = Modifier.fillMaxSize()) {
                    ThemeScreen(controller = controller, time = "10:24", onNavigate = {})
                }
            }
        }
    }

    @Test
    fun theme_screen_custom() {
        val controller = state()
        controller.updateSettings { it.copy(customAccent = 0xFF2E7D32L) }
        paparazzi.unsafeUpdateConfig(deviceConfig = roundWatch)
        paparazzi.snapshot(name = "theme_custom") {
            XiaoCalcTheme(theme = controller.settings.themeSpec()) {
                WatchFrame(modifier = Modifier.fillMaxSize()) {
                    ThemeScreen(
                        controller = controller,
                        time = "10:24",
                        onNavigate = {},
                        scroll = rememberScrollState(420),
                    )
                }
            }
        }
    }

    @Test
    fun theme_hex_dialog() {
        snapshot("theme_hex_dialog") {
            Box(Modifier.fillMaxSize()) {
                HexColorDialog(
                    initialDigits = "2E7D32",
                    hapticsEnabled = false,
                    blurEnabled = false,
                    onCancel = {},
                    onConfirm = {},
                )
            }
        }
    }

    @Test
    fun theme_hex_dialog_partial() {
        snapshot("theme_hex_dialog_partial") {
            Box(Modifier.fillMaxSize()) {
                HexColorDialog(
                    initialDigits = "2E7D3",
                    hapticsEnabled = false,
                    blurEnabled = false,
                    onCancel = {},
                    onConfirm = {},
                )
            }
        }
    }

    /** 主题页底部：蓝 B 滑杆的说明「该页面自动保存」+ 恢复默认 */
    @Test
    fun theme_screen_custom_bottom() {
        val controller = state()
        controller.updateSettings { it.copy(customAccent = 0xFF2E7D32L) }
        paparazzi.unsafeUpdateConfig(deviceConfig = roundWatch)
        paparazzi.snapshot(name = "theme_custom_bottom") {
            XiaoCalcTheme(theme = controller.settings.themeSpec()) {
                WatchFrame(modifier = Modifier.fillMaxSize()) {
                    ThemeScreen(
                        controller = controller,
                        time = "10:24",
                        onNavigate = {},
                        scroll = rememberScrollState(9999),
                    )
                }
            }
        }
    }

    /** 设置页「外观 · 主题色」行：自定义配色的行内说明「点击进入调整页面 >」 */
    @Test
    fun settings_theme_row() {
        val controller = state()
        controller.updateSettings { it.copy(customAccent = 0xFF2E7D32L) }
        paparazzi.unsafeUpdateConfig(deviceConfig = roundWatch)
        paparazzi.snapshot(name = "settings_theme_row") {
            XiaoCalcTheme(theme = controller.settings.themeSpec()) {
                WatchFrame(modifier = Modifier.fillMaxSize()) {
                    SettingsScreen(
                        controller = controller,
                        time = "10:24",
                        onNavigate = {},
                        scroll = rememberScrollState(1400),
                    )
                }
            }
        }
    }

    /** 设置页「显示与反馈」里的「表达式字号」滑杆（0.85–1.60×，默认 1.00×）。 */
    @Test
    fun settings_expr_slider() {
        val controller = state()
        controller.updateSettings { it.copy(expressionScale = 1.35f) }
        paparazzi.unsafeUpdateConfig(deviceConfig = roundWatch)
        paparazzi.snapshot(name = "settings_expr_slider") {
            XiaoCalcTheme(theme = controller.settings.themeSpec()) {
                WatchFrame(modifier = Modifier.fillMaxSize()) {
                    SettingsScreen(
                        controller = controller,
                        time = "10:24",
                        onNavigate = {},
                        scroll = rememberScrollState(780),
                    )
                }
            }
        }
    }

    @Test
    fun insert_power_dialog() {
        snapshot("insert_power") {
            InsertArgumentDialog(
                kind = InsertKind.POWER,
                context = "2",
                hapticsEnabled = false,
                onCancel = {},
                onInsert = {},
            )
        }
    }

    @Test
    fun insert_log_dialog() {
        snapshot("insert_log") {
            InsertArgumentDialog(
                kind = InsertKind.LOG,
                context = "",
                hapticsEnabled = false,
                onCancel = {},
                onInsert = {},
            )
        }
    }

    @Test
    fun calculator_idle() {
        snapshot("calculator_idle") {
            CalculatorScreen(controller = state(), time = "10:24", onNavigate = {})
        }
    }

    @Test
    fun calculator_result() {
        snapshot("calculator_result") {
            CalculatorScreen(
                controller = state(result = "12345×678"),
                time = "10:24",
                onNavigate = {},
            )
        }
    }

    @Test
    fun calculator_long_result() {
        snapshot("calculator_long_result") {
            CalculatorScreen(
                controller = state(result = "99999999×99999999"),
                time = "10:24",
                onNavigate = {},
            )
        }
    }

    @Test
    fun calculator_function_page() {
        val controller = state()
        controller.onKey(CalcKey.PageFunctions)
        snapshot("calculator_function_page") {
            CalculatorScreen(controller = controller, time = "10:24", onNavigate = {})
        }
    }

    @Test
    fun calculator_error_state() {
        val controller = state()
        for (c in "50÷0") {
            when (c) {
                in '0'..'9' -> controller.onKey(CalcKey.Digit(c))
                '÷' -> controller.onKey(CalcKey.Divide)
            }
        }
        controller.onKey(CalcKey.Equals)
        snapshot("calculator_error") {
            CalculatorScreen(controller = controller, time = "10:24", onNavigate = {})
        }
    }

    /** 表达式字号系数调大（1.35×）：表达式行变高、结果上限相应变小。 */
    @Test
    fun calculator_expr_scale() {
        val controller = state(result = "12345×678")
        controller.updateSettings { it.copy(expressionScale = 1.35f) }
        snapshot("calculator_expr_scale") {
            CalculatorScreen(controller = controller, time = "10:24", onNavigate = {})
        }
    }

    /** 表达式字号系数调大后出错：错误提示不能超过结果行当前的高度上限。 */
    @Test
    fun calculator_expr_scale_error() {
        val controller = state()
        controller.updateSettings { it.copy(expressionScale = 1.35f) }
        for (c in "50÷0") {
            when (c) {
                in '0'..'9' -> controller.onKey(CalcKey.Digit(c))
                '÷' -> controller.onKey(CalcKey.Divide)
            }
        }
        controller.onKey(CalcKey.Equals)
        snapshot("calculator_expr_scale_error") {
            CalculatorScreen(controller = controller, time = "10:24", onNavigate = {})
        }
    }

    /** 表达式字号系数拉满（1.6×）时的长表达式 + 长结果。 */
    @Test
    fun calculator_expr_scale_max() {
        val controller = state(result = "99999999×99999999")
        controller.updateSettings { it.copy(expressionScale = CalcSettings.EXPRESSION_SCALE_MAX) }
        snapshot("calculator_expr_scale_max") {
            CalculatorScreen(controller = controller, time = "10:24", onNavigate = {})
        }
    }

    @Test
    fun welcome_intro() {
        snapshot("welcome_intro") {
            CompositionLocalProvider(LocalEntranceAnimation provides false) {
                WelcomeScreen(time = "10:24", onComplete = {})
            }
        }
    }

    @Test
    fun welcome_policy() {
        snapshot("welcome_policy") {
            CompositionLocalProvider(LocalEntranceAnimation provides false) {
                WelcomeScreen(time = "10:24", onComplete = {}, startStep = 1)
            }
        }
    }

    /** 欢迎流程第 3 步「使用指南」，以及其中的「页内返回按钮」开关。 */
    @Test
    fun welcome_guide() {
        snapshot("welcome_guide") {
            CompositionLocalProvider(LocalEntranceAnimation provides false) {
                WelcomeScreen(
                    time = "10:24",
                    onComplete = {},
                    startStep = 2,
                    showBackButton = true,
                )
            }
        }
    }

    /** 打开「页内返回按钮」后，设置页顶部左侧恢复返回键。 */
    @Test
    fun settings_back_button() {
        snapshot("settings_back_button") {
            SettingsScreen(
                controller = state(),
                time = "10:24",
                onNavigate = {},
                showBackButton = true,
            )
        }
    }

    /** 打开「页内返回按钮」后，单位换算页顶部左侧恢复返回键。 */
    @Test
    fun units_back_button() {
        val converter = UnitConverterState()
        converter.typeDigits("12.5")
        snapshot("units_back_button") {
            UnitsScreen(
                converter = converter,
                settings = CalcSettings(showBackButton = true),
                time = "10:24",
                hapticsEnabled = false,
                onNavigate = {},
                showBackButton = true,
            )
        }
    }

    @Test
    fun diagnostics() {
        snapshot("diagnostics") {
            DiagnosticsScreen(time = "10:24", hapticsEnabled = false, onNavigate = {})
        }
    }

    @Test
    fun history_list() {
        snapshot("history") {
            HistoryScreen(
                controller = state(
                    history = listOf(
                        HistoryEntry("12345×678", "8,369,910", 1L),
                        HistoryEntry("√8", "2√2", 2L),
                        HistoryEntry("sin(30)+2^10", "1,024.5", 3L),
                    ),
                ),
                time = "10:24",
                onNavigate = {},
            )
        }
    }

    @Test
    fun history_empty() {
        snapshot("history_empty") {
            HistoryScreen(controller = state(), time = "10:24", onNavigate = {})
        }
    }

    private fun historySample(): List<HistoryEntry> = listOf(
        HistoryEntry("12345×678", "8,369,910", 1L),
        HistoryEntry("√8", "2√2", 2L),
        HistoryEntry("sin(30)+2^10", "1,024.5", 3L),
    )

    @Test
    fun history_confirm() {
        val controller = state(history = historySample())
        snapshot("history_confirm") {
            Box(Modifier.fillMaxSize()) {
                HistoryScreen(controller = controller, time = "10:24", onNavigate = {})
                ClearHistoryDialog(
                    count = 3,
                    hapticsEnabled = false,
                    blurEnabled = true,
                    onCancel = {},
                    onConfirm = {},
                )
            }
        }
    }

    @Test
    fun history_undo() {
        val controller = state(history = historySample())
        snapshot("history_undo") {
            Box(Modifier.fillMaxSize()) {
                HistoryScreen(controller = controller, time = "10:24", onNavigate = {})
                UndoPill(
                    onUndo = {},
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = scaled(24f))
                        .width(scaled(192f)),
                )
            }
        }
    }

    @Test
    fun settings() {
        val controller = state()
        controller.updateSettings { it.copy(keepRoot = true) }
        snapshot("settings") {
            SettingsScreen(controller = controller, time = "10:24", onNavigate = {})
        }
    }

    @Test
    fun units_length() {
        val converter = UnitConverterState()
        converter.typeDigits("12.5")
        snapshot("units_length") {
            UnitsScreen(
                converter = converter,
                settings = CalcSettings(),
                time = "10:24",
                hapticsEnabled = false,
                onNavigate = {},
            )
        }
    }

    @Test
    fun units_temperature() {
        val converter = UnitConverterState()
        converter.selectCategory(UnitCategory.TEMPERATURE)
        converter.typeDigits("-40")
        snapshot("units_temperature") {
            UnitsScreen(
                converter = converter,
                settings = CalcSettings(),
                time = "10:24",
                hapticsEnabled = false,
                onNavigate = {},
            )
        }
    }

    @Test
    fun units_picker() {
        snapshot("units_picker") {
            PickerOverlay(
                title = "单位类别",
                options = UnitCategory.entries,
                selected = UnitCategory.LENGTH,
                label = { it.label },
                onSelect = {},
                onDismiss = {},
                scrollState = rememberScrollState(),
            )
        }
    }

    @Test
    fun units_picker_units() {
        snapshot("units_picker_units") {
            UnitPicker(
                title = "起算单位",
                options = Units.catalog.getValue(UnitCategory.LENGTH),
                selected = Units.catalog.getValue(UnitCategory.LENGTH).first(),
                onSelect = {},
                onDismiss = {},
                scrollState = rememberScrollState(),
                categoryAction = { CategoryDrilldownChip(label = "长度", onClick = {}) },
            )
        }
    }

    private fun UnitConverterState.typeDigits(text: String) {
        for (c in text) {
            when {
                c in '0'..'9' -> onKey(CalcKey.Digit(c))
                c == '.' -> onKey(CalcKey.Dot)
                c == '-' -> onKey(CalcKey.Minus)
            }
        }
    }

    private fun equationState(text: String, mode: EquationMode = EquationMode.SINGLE): EquationState {
        val state = EquationState()
        state.selectMode(mode)
        if (mode == EquationMode.SYSTEM) {
            text.split(';').forEachIndexed { index, part -> state.setText(index, part) }
        } else {
            state.setText(0, text)
        }
        return state
    }

    private fun equationSnapshot(name: String, state: EquationState) = snapshot(name) {
        EquationScreen(
            state = state,
            settings = CalcSettings(),
            time = "10:24",
            hapticsEnabled = false,
            onNavigate = {},
        )
    }

    @Test
    fun equation_quadratic() {
        equationSnapshot("equation_quadratic", equationState("x^2-3x+2=0"))
    }

    @Test
    fun equation_radical() {
        equationSnapshot("equation_radical", equationState("x^2-2x-1=0"))
    }

    @Test
    fun equation_complex() {
        equationSnapshot("equation_complex", equationState("x^2+2x+5=0"))
    }

    @Test
    fun equation_system() {
        equationSnapshot("equation_system", equationState("x+y=3;2x-y=0", EquationMode.SYSTEM))
    }

    private fun graphState(vararg texts: String, angleUnit: AngleUnit = AngleUnit.DEG): GraphState {
        val state = GraphState()
        texts.forEachIndexed { index, text ->
            if (index > 0) state.addFunction()
            state.setExpression(text)
        }
        val samples = state.functions
            .filter { it.isDrawable }
            .flatMap { FunctionAnalysis.sample(it.expression, state.xMin, state.xMax, angleUnit) }
        val range = FunctionAnalysis.viewRange(samples)
        state.fitY(range.first, range.second)
        return state
    }

    private fun graphSnapshot(name: String, state: GraphState) = snapshot(name) {
        GraphScreen(
            state = state,
            settings = CalcSettings(),
            time = "10:24",
            hapticsEnabled = false,
            onNavigate = {},
        )
    }

    @Test
    fun graph_editor() {
        graphSnapshot("graph_editor", graphState())
    }

    @Test
    fun graph_parabola() {
        graphSnapshot("graph_parabola", graphState("x^2-2"))
    }

    @Test
    fun graph_cubic() {
        graphSnapshot("graph_cubic", graphState("x^3-3x"))
    }

    @Test
    fun graph_multi() {
        graphSnapshot("graph_multi", graphState("x^2-2", "0.5x+1", "-x^2+4"))
    }

    @Test
    fun graph_sine() {
        paparazzi.unsafeUpdateConfig(deviceConfig = roundWatch)
        paparazzi.snapshot(name = "graph_sine") {
            XiaoCalcTheme {
                WatchFrame(modifier = Modifier.fillMaxSize()) {
                    GraphScreen(
                        state = graphState("sin(x)", angleUnit = AngleUnit.RAD),
                        settings = CalcSettings(angleUnit = AngleUnit.RAD),
                        time = "10:24",
                        hapticsEnabled = false,
                        onNavigate = {},
                    )
                }
            }
        }
    }

    @Test
    fun graph_cursor() {
        val state = graphState("x^2-2")
        state.setCursor(BigDecimal("0.5"))
        graphSnapshot("graph_cursor", state)
    }

    @Test
    fun graph_cursor_revealed() {
        // 输入窗口外的 x：视窗平移到该 x，值域按新窗口重新拟合
        val state = graphState("x^2-2")
        val x = BigDecimal("12.5")
        state.setCursor(x)
        state.revealX(x)
        val samples = FunctionAnalysis.sample("x^2-2", state.xMin, state.xMax, AngleUnit.DEG)
        val range = FunctionAnalysis.viewRange(samples)
        state.fitY(range.first, range.second)
        graphSnapshot("graph_cursor_revealed", state)
    }

    @Test
    fun graph_undefined_cursor() {
        val state = graphState("√(x)")
        state.setCursor(BigDecimal("-1"))
        graphSnapshot("graph_undefined_cursor", state)
    }

    private class OfflineRateSource : RateSource {
        override fun fetch(base: String, quotes: List<String>): RateTable? = null
    }

    private fun currencyState(withCache: Boolean = true): CurrencyState {
        val cached = if (withCache) {
            RateCodec.parse(
                """[{"date":"2026-10-16","base":"CNY","quote":"USD","rate":0.14961},
                    {"date":"2026-10-16","base":"CNY","quote":"JPY","rate":23.655}]""",
            )
        } else {
            null
        }
        val state = CurrencyState(InMemoryRateStore(cached))
        for (c in "100") state.onKey(CalcKey.Digit(c))
        return state
    }

    @Test
    fun settings_decimals_slider() {
        snapshot("settings_decimals_slider") {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = scaled(24f)),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                SliderRow(
                    title = "小数位数",
                    valueLabel = "16",
                    value = CalcSettings.FULL.toFloat(),
                    steps = CalcSettings.FULL - 1,
                    valueRange = 0f..CalcSettings.FULL.toFloat(),
                    onValueChange = {},
                    description = "16 位有效数字",
                )
              }
            }
        }
    }

    @Test
    fun tools_panel() {
        snapshot("tools_panel") {
            CalculatorScreen(
                controller = state(),
                time = "10:24",
                onNavigate = {},
                initialToolsOpen = true,
            )
        }
    }
private fun currencySnapshot(name: String, state: CurrencyState) = snapshot(name) {
        CurrencyScreen(
            state = state,
            source = OfflineRateSource(),
            settings = CalcSettings(),
            time = "10:24",
            hapticsEnabled = false,
            onNavigate = {},
            onAuthorize = {},
        )
    }

    @Test
    fun currency_with_cache() {
        currencySnapshot("currency_cached", currencyState())
    }

    @Test
    fun currency_no_cache() {
        currencySnapshot("currency_empty", currencyState(withCache = false))
    }

    @Test
    fun currency_consent() {
        snapshot("currency_consent") {
            ConsentPanel(onDecline = {}, onAccept = {})
        }
    }

    @Test
    fun animate_keypad_page_switch() {
        val controller = state()
        val view = ComposeView(paparazzi.context).apply {
            setContent {
                XiaoCalcTheme {
                    WatchFrame(modifier = Modifier.fillMaxSize()) {
                        LaunchedEffect(Unit) { controller.onKey(CalcKey.PageFunctions) }
                        CalculatorScreen(controller = controller, time = "10:24", onNavigate = {})
                    }
                }
            }
        }
        paparazzi.gif(view, "keypad_page_switch", 0L, 420L, 20)
    }

    @Test
    fun expression_editor_equation() {
        snapshot("expression_editor_equation") {
            Box(Modifier.fillMaxSize()) {
                ExpressionEditor(
                    title = "编辑方程",
                    initialText = "x^2-3x+2",
                    placeholder = "如 x^2-3x+2=0",
                    tokens = listOf("^", "√", "π", "e"),
                    hapticsEnabled = false,
                    onCancel = {},
                    onDone = {},
                )
            }
        }
    }

    @Test
    fun expression_editor_graph() {
        snapshot("expression_editor_graph") {
            Box(Modifier.fillMaxSize()) {
                ExpressionEditor(
                    title = "编辑 f(x₁)",
                    initialText = "",
                    placeholder = "输入含x的表达式",
                    tokens = listOf("^", "√", "π", "e", "sin(", "cos(", "tan(", "ln(", "log("),
                    hapticsEnabled = false,
                    onCancel = {},
                    onDone = {},
                )
            }
        }
    }

    @Test
    fun expression_editor_query() {
        snapshot("expression_editor_query") {
            Box(Modifier.fillMaxSize()) {
                ExpressionEditor(
                    title = "求 y(x)",
                    initialText = "",
                    placeholder = "输入 x，如 1.5 或 π/2",
                    tokens = listOf("π", "e", "√", "^"),
                    hapticsEnabled = false,
                    allowVariable = false,
                    onCancel = {},
                    onDone = {},
                )
            }
        }
    }

    /** 设置页「历史记录 · 保留条数」滑杆（5..100 + 最右无限；这里设为 30 条）。 */
    @Test
    fun settings_history_slider() {
        val controller = state()
        controller.updateSettings { it.copy(historyLimit = 30) }
        paparazzi.unsafeUpdateConfig(deviceConfig = roundWatch)
        paparazzi.snapshot(name = "settings_history_slider") {
            XiaoCalcTheme(theme = controller.settings.themeSpec()) {
                WatchFrame(modifier = Modifier.fillMaxSize()) {
                    SettingsScreen(
                        controller = controller,
                        time = "10:24",
                        onNavigate = {},
                        scroll = rememberScrollState(960),
                    )
                }
            }
        }
    }

    /** 设置页底部「关于与帮助」三张入口卡片。 */
    @Test
    fun settings_about_cards() {
        paparazzi.unsafeUpdateConfig(deviceConfig = roundWatch)
        paparazzi.snapshot(name = "settings_about_cards") {
            XiaoCalcTheme(themeColor = ThemeColor.RED) {
                WatchFrame(modifier = Modifier.fillMaxSize()) {
                    SettingsScreen(
                        controller = state(),
                        time = "10:24",
                        onNavigate = {},
                        scroll = rememberScrollState(9999),
                    )
                }
            }
        }
    }

    /** 关于页顶部：应用信息 + 隐私说明 + 开源许可开头。 */
    @Test
    fun about_screen() {
        paparazzi.unsafeUpdateConfig(deviceConfig = roundWatch)
        paparazzi.snapshot(name = "about_screen") {
            XiaoCalcTheme(themeColor = ThemeColor.RED) {
                WatchFrame(modifier = Modifier.fillMaxSize()) {
                    AboutScreen(time = "10:24", onNavigate = {}, hapticsEnabled = false)
                }
            }
        }
    }

    /** 关于页中部：开源项目卡片（GitHub 图标 + 地址 + 许可证）。 */
    @Test
    fun about_screen_oss() {
        paparazzi.unsafeUpdateConfig(deviceConfig = roundWatch)
        paparazzi.snapshot(name = "about_screen_oss") {
            XiaoCalcTheme(themeColor = ThemeColor.RED) {
                WatchFrame(modifier = Modifier.fillMaxSize()) {
                    AboutScreen(
                        time = "10:24",
                        onNavigate = {},
                        hapticsEnabled = false,
                        scroll = rememberScrollState(430),
                    )
                }
            }
        }
    }

    /** 关于页底部：最后一个开源项目 + 字体许可。 */
    @Test
    fun about_screen_bottom() {
        paparazzi.unsafeUpdateConfig(deviceConfig = roundWatch)
        paparazzi.snapshot(name = "about_screen_bottom") {
            XiaoCalcTheme(themeColor = ThemeColor.RED) {
                WatchFrame(modifier = Modifier.fillMaxSize()) {
                    AboutScreen(
                        time = "10:24",
                        onNavigate = {},
                        hapticsEnabled = false,
                        scroll = rememberScrollState(9999),
                    )
                }
            }
        }
    }

    /** 反馈与交流页。 */
    @Test
    fun feedback_screen() {
        paparazzi.unsafeUpdateConfig(deviceConfig = roundWatch)
        paparazzi.snapshot(name = "feedback_screen") {
            XiaoCalcTheme(themeColor = ThemeColor.RED) {
                WatchFrame(modifier = Modifier.fillMaxSize()) {
                    FeedbackScreen(time = "10:24", onNavigate = {}, hapticsEnabled = false)
                }
            }
        }
    }

    /** 打开「页内返回按钮」后，关于页顶部左侧显示返回键。 */
    @Test
    fun about_back_button() {
        paparazzi.unsafeUpdateConfig(deviceConfig = roundWatch)
        paparazzi.snapshot(name = "about_back_button") {
            XiaoCalcTheme(themeColor = ThemeColor.RED) {
                WatchFrame(modifier = Modifier.fillMaxSize()) {
                    AboutScreen(
                        time = "10:24",
                        onNavigate = {},
                        hapticsEnabled = false,
                        showBackButton = true,
                    )
                }
            }
        }
    }
}

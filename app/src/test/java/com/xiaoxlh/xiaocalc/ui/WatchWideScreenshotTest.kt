package com.xiaoxlh.xiaocalc.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.android.resources.ScreenRound
import com.xiaoxlh.xiaocalc.adaptive.WatchFrame
import com.xiaoxlh.xiaocalc.calc.CalcKey
import com.xiaoxlh.xiaocalc.calc.CalculatorState
import com.xiaoxlh.xiaocalc.calc.HistoryEntry
import com.xiaoxlh.xiaocalc.calc.InMemoryHistoryStore
import com.xiaoxlh.xiaocalc.calc.InMemorySettingsStore
import com.xiaoxlh.xiaocalc.design.XiaoCalcTheme
import org.junit.Rule
import org.junit.Test

/** 宽窗（WSA 最大化 / 桌面窗口）：左侧 384du 版面 + 右侧常驻历史栏 */
class WatchWideScreenshotTest {
    private val wideWindow = DeviceConfig.WEAR_OS_SQUARE.copy(
        screenWidth = 840,
        screenHeight = 480,
        orientation = ScreenOrientation.LANDSCAPE,
        xdpi = 160,
        ydpi = 160,
        density = Density.MEDIUM,
        screenRound = ScreenRound.NOTROUND,
        softButtons = false,
    )

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = wideWindow,
        theme = "android:style/Theme.Material.NoActionBar",
        showSystemUi = false,
    )

    private val older = listOf(
        HistoryEntry("6400÷173", "36.99421965317…", 1_700_000_003_000L),
        HistoryEntry("√8", "2√2", 1_700_000_002_000L),
        HistoryEntry("sin(30)+2^10", "1,024.5", 1_700_000_001_000L),
    )

    private fun state(
        entries: List<HistoryEntry> = older,
        result: String? = null,
    ): CalculatorState {
        val state = CalculatorState(InMemorySettingsStore(), InMemoryHistoryStore(entries)) { 1_700_000_000_000L }
        if (result != null) {
            for (c in result) {
                when (c) {
                    in '0'..'9' -> state.onKey(CalcKey.Digit(c))
                    '×' -> state.onKey(CalcKey.Times)
                    else -> Unit
                }
            }
            state.onKey(CalcKey.Equals)
        }
        return state
    }

    @Test
    fun calculator_wide() {
        val controller = state(result = "12345×678")
        paparazzi.snapshot(name = "calculator_wide") {
            XiaoCalcTheme {
                WatchFrame(
                    modifier = Modifier.fillMaxSize(),
                    widePanel = { WideSidePanel(controller = controller, onNavigate = {}) },
                ) {
                    CalculatorScreen(controller = controller, time = "10:24", onNavigate = {})
                }
            }
        }
    }

    @Test
    fun calculator_wide_empty() {
        val controller = state(entries = emptyList())
        paparazzi.snapshot(name = "calculator_wide_empty") {
            XiaoCalcTheme {
                WatchFrame(
                    modifier = Modifier.fillMaxSize(),
                    widePanel = { WideSidePanel(controller = controller, onNavigate = {}) },
                ) {
                    CalculatorScreen(controller = controller, time = "10:24", onNavigate = {})
                }
            }
        }
    }

    @Test
    fun settings_wide() {
        val controller = state()
        paparazzi.snapshot(name = "settings_wide") {
            XiaoCalcTheme {
                WatchFrame(
                    modifier = Modifier.fillMaxSize(),
                    widePanel = { WideSidePanel(controller = controller, onNavigate = {}) },
                ) {
                    SettingsScreen(controller = controller, time = "10:24", onNavigate = {})
                }
            }
        }
    }
}

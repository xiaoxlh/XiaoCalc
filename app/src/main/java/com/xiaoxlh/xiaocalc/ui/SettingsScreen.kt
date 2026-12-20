package com.xiaoxlh.xiaocalc.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import com.xiaoxlh.xiaocalc.BuildConfig
import com.xiaoxlh.xiaocalc.adaptive.LocalWatchMetrics
import com.xiaoxlh.xiaocalc.adaptive.scaled
import com.xiaoxlh.xiaocalc.adaptive.scaledSp
import com.xiaoxlh.xiaocalc.calc.CalcSettings
import com.xiaoxlh.xiaocalc.calc.CalculatorState
import com.xiaoxlh.xiaocalc.calc.historyLimitFromSlider
import com.xiaoxlh.xiaocalc.calc.historyLimitLabel
import com.xiaoxlh.xiaocalc.calc.historySliderValue
import com.xiaoxlh.xiaocalc.calc.themeSpec
import com.xiaoxlh.xiaocalc.ui.components.ChoiceRow
import com.xiaoxlh.xiaocalc.ui.components.ClockText
import com.xiaoxlh.xiaocalc.ui.components.curvedItem
import com.xiaoxlh.xiaocalc.ui.components.NavCard
import com.xiaoxlh.xiaocalc.ui.components.PageTitle
import com.xiaoxlh.xiaocalc.ui.components.RotaryScrollHandler
import com.xiaoxlh.xiaocalc.ui.components.SectionLabel
import com.xiaoxlh.xiaocalc.ui.components.WatchBackButton
import com.xiaoxlh.xiaocalc.ui.components.SettingRow
import com.xiaoxlh.xiaocalc.ui.components.SliderRow
import com.xiaoxlh.xiaocalc.ui.components.WatchScrollPage
import com.xiaoxlh.xiaocalc.ui.components.WatchScrollIndicator
import com.xiaoxlh.xiaocalc.ui.components.rememberKeyHaptics
import kotlin.math.roundToInt
import java.util.Locale

@Composable
fun SettingsScreen(
    controller: CalculatorState,
    time: String,
    onNavigate: (AppPage) -> Unit,
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    showBackButton: Boolean = false,
) {
    val layout = LocalWatchMetrics.current.layout
    val haptics = rememberKeyHaptics(controller.settings.haptics)
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val settings = controller.settings

    Box(modifier.fillMaxSize()) {
        RotaryScrollHandler(AppPage.SETTINGS, scroll)
        WatchScrollPage(
            layout = layout,
            scroll = scroll,
            modifier = Modifier.fillMaxSize(),
            leading = {
                if (showBackButton) {
                    WatchBackButton(
                        onClick = {
                            haptics(false)
                            onNavigate(AppPage.CALCULATOR)
                        },
                    )
                }
            },
            center = { ClockText(time, scroll = scroll, zone = layout.header) },
            onViewportChanged = { viewport = it },
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PageTitle("设置")
                Spacer(Modifier.height(scaled(12f)))
                SectionLabel("计算规则", Modifier.fillMaxWidth())
                Spacer(Modifier.height(scaled(6f)))
                SettingRow(
                    title = "保留平方根",
                    description = "不再将平方根以近似值计入结果",
                    checked = settings.keepRoot,
                    onToggle = { value -> controller.updateSettings { it.copy(keepRoot = value) } },
                    modifier = Modifier.curvedItem(),
                )
                Spacer(Modifier.height(scaled(6f)))
                SettingRow(
                    title = "保留常数符号",
                    description = "不再将常数符号以近似值计入结果",
                    checked = settings.keepSymbols,
                    onToggle = { value -> controller.updateSettings { it.copy(keepSymbols = value) } },
                    modifier = Modifier.curvedItem(),
                )
                Spacer(Modifier.height(scaled(14f)))
                SectionLabel("显示与反馈", Modifier.fillMaxWidth())
                Spacer(Modifier.height(scaled(6f)))
                SliderRow(
                    title = "小数位数",
                    valueLabel = "${settings.decimals}",
                    value = settings.decimals.toFloat(),
                    steps = CalcSettings.FULL - 1,
                    valueRange = 0f..CalcSettings.FULL.toFloat(),
                    onValueChange = { raw ->
                        val next = raw.roundToInt().coerceIn(0, CalcSettings.FULL)
                        if (next != settings.decimals) {
                            haptics(false)
                            controller.updateSettings { it.copy(decimals = next) }
                        }
                    },
                    description = if (settings.decimals >= CalcSettings.FULL) "16 位有效数字" else "",
                    modifier = Modifier.curvedItem(),

                )
                Spacer(Modifier.height(scaled(6f)))
                SettingRow(
                    title = "背景模糊",
                    description = "部分页面背景高级效果",
                    checked = settings.blurEnabled,
                    onToggle = { value -> controller.updateSettings { it.copy(blurEnabled = value) } },
                    modifier = Modifier.curvedItem(),
                )
                Spacer(Modifier.height(scaled(6f)))
                SettingRow(
                    title = "科学计数法",
                    description = "以 10ⁿ 的形式显示 ≥10000 的结果",
                    checked = settings.scientific,
                    onToggle = { value -> controller.updateSettings { it.copy(scientific = value) } },
                    modifier = Modifier.curvedItem(),
                )
                Spacer(Modifier.height(scaled(6f)))
                SettingRow(
                    title = "结果分节",
                    description = "在结果中每 3 位数字插入一个逗号",
                    checked = settings.groupDigits,
                    onToggle = { value -> controller.updateSettings { it.copy(groupDigits = value) } },
                    modifier = Modifier.curvedItem(),
                )
                Spacer(Modifier.height(scaled(6f)))
                SliderRow(
                    title = "表达式字号",
                    valueLabel = String.format(Locale.US, "%.2f×", settings.expressionScale),
                    value = settings.expressionScale,
                    steps = EXPRESSION_SCALE_STEPS,
                    valueRange = CalcSettings.EXPRESSION_SCALE_MIN..CalcSettings.EXPRESSION_SCALE_MAX,
                    onValueChange = { raw ->
                        val next = snapExpressionScale(raw)
                        if (next != settings.expressionScale) {
                            haptics(false)
                            controller.updateSettings { it.copy(expressionScale = next) }
                        }
                    },
                    description = "表达式放大时，结果的最大字号相应变小",
                    modifier = Modifier.curvedItem(),
                )
                Spacer(Modifier.height(scaled(14f)))
                SectionLabel("历史记录", Modifier.fillMaxWidth())
                Spacer(Modifier.height(scaled(6f)))
                SliderRow(
                    title = "保留条数",
                    valueLabel = historyLimitLabel(settings.historyLimit),
                    value = historySliderValue(settings.historyLimit),
                    steps = CalcSettings.HISTORY_SLIDER_MAX - 1,
                    valueRange = 0f..CalcSettings.HISTORY_SLIDER_MAX.toFloat(),
                    onValueChange = { raw ->
                        val next = historyLimitFromSlider(raw)
                        if (next != settings.historyLimit) {
                            haptics(false)
                            controller.updateSettings { it.copy(historyLimit = next) }
                        }
                    },
                    description = "历史最多保留的条数；拉到最右端为无限",
                    modifier = Modifier.curvedItem(),
                )
                Spacer(Modifier.height(scaled(6f)))
                SettingRow(
                    title = "按键触感",
                    description = "按键时轻微振动",
                    checked = settings.haptics,
                    onToggle = { value -> controller.updateSettings { it.copy(haptics = value) } },
                    modifier = Modifier.curvedItem(),
                )
                Spacer(Modifier.height(scaled(6f)))
                SettingRow(
                    title = "页内返回按钮",
                    description = "没有系统右滑返回时，在各页面顶部显示返回键",
                    checked = settings.showBackButton,
                    onToggle = { value ->
                        controller.updateSettings { it.copy(showBackButton = value) }
                    },
                    modifier = Modifier.curvedItem(),
                )
                Spacer(Modifier.height(scaled(14f)))
                SectionLabel("外观", Modifier.fillMaxWidth())
                Spacer(Modifier.height(scaled(6f)))
                ChoiceRow(
                    title = "主题色",
                    description = if (settings.customAccent != null) {
                        "自定义 ${settings.themeSpec().label} · 点击进入调整页面 >"
                    } else {
                        "${settings.themeColor.label} · 点击进入调整页面 >"
                    },
                    swatch = Color(settings.themeSpec().accent),
                    onClick = {
                        haptics(false)
                        onNavigate(AppPage.THEME)
                    },
                    modifier = Modifier.curvedItem(),
                )
                Spacer(Modifier.height(scaled(14f)))
                SectionLabel("网络", Modifier.fillMaxWidth())
                Spacer(Modifier.height(scaled(6f)))
                SettingRow(
                    title = "联网获取汇率",
                    description = if (settings.allowNetwork) {
                        "汇率每日自动获取"
                    } else {
                        "使用缓存汇率（如有）"
                    },
                    checked = settings.allowNetwork,
                    onToggle = { value ->
                        controller.updateSettings { it.copy(allowNetwork = value) }
                    },
                    modifier = Modifier.curvedItem(),
                )
                Spacer(Modifier.height(scaled(16f)))
                SectionLabel("关于与帮助", Modifier.fillMaxWidth())
                Spacer(Modifier.height(scaled(6f)))
                NavCard(
                    title = "关于",
                    description = "版本信息 · 隐私说明 · 开源许可",
                    onClick = {
                        haptics(false)
                        onNavigate(AppPage.ABOUT)
                    },
                    modifier = Modifier.curvedItem(),
                )
                Spacer(Modifier.height(scaled(5f)))
                NavCard(
                    title = "反馈与交流",
                    description = "QQ 群 · GitHub · 0o0 社区",
                    onClick = {
                        haptics(false)
                        onNavigate(AppPage.FEEDBACK)
                    },
                    modifier = Modifier.curvedItem(),
                )
                Spacer(Modifier.height(scaled(5f)))
                NavCard(
                    title = "诊断信息",
                    description = "屏幕 · 系统 · 版本等设备信息",
                    onClick = {
                        haptics(false)
                        onNavigate(AppPage.DIAGNOSTICS)
                    },
                    modifier = Modifier.curvedItem(),
                )
                Spacer(Modifier.height(scaled(16f)))
            }
        }
        WatchScrollIndicator(scroll = scroll, viewportPx = viewport.height.toFloat())
    }
}

/** 表达式字号滑块：0.85–1.60×，步进 0.05×（计算 Compose Slider 两端的中间档数）。 */
private val EXPRESSION_SCALE_STEPS: Int =
    ((CalcSettings.EXPRESSION_SCALE_MAX - CalcSettings.EXPRESSION_SCALE_MIN) /
        CalcSettings.EXPRESSION_SCALE_STEP).roundToInt() - 1

/** 把滑块给出的浮点值量化到 0.05× 网格，避免 0.1+0.2 式的累积误差写进设置。 */
private fun snapExpressionScale(raw: Float): Float {
    val step = CalcSettings.EXPRESSION_SCALE_STEP
    val index = (raw / step).roundToInt().coerceIn(
        (CalcSettings.EXPRESSION_SCALE_MIN / step).roundToInt(),
        (CalcSettings.EXPRESSION_SCALE_MAX / step).roundToInt(),
    )
    return index * step
}

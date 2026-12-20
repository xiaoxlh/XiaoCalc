package com.xiaoxlh.xiaocalc.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xiaoxlh.xiaocalc.adaptive.Disc
import com.xiaoxlh.xiaocalc.adaptive.LocalWatchMetrics
import com.xiaoxlh.xiaocalc.adaptive.scaled
import com.xiaoxlh.xiaocalc.adaptive.scaledSp
import com.xiaoxlh.xiaocalc.calc.CalcError
import com.xiaoxlh.xiaocalc.calc.CalcKey
import com.xiaoxlh.xiaocalc.calc.CalculatorState
import com.xiaoxlh.xiaocalc.calc.KeypadPage
import com.xiaoxlh.xiaocalc.design.Motion
import com.xiaoxlh.xiaocalc.ui.components.ActionBar
import com.xiaoxlh.xiaocalc.ui.components.CalcDisplay
import com.xiaoxlh.xiaocalc.ui.components.ClockText
import com.xiaoxlh.xiaocalc.ui.components.InsertArgumentDialog
import com.xiaoxlh.xiaocalc.ui.components.InsertKind
import com.xiaoxlh.xiaocalc.ui.components.Keypad
import com.xiaoxlh.xiaocalc.ui.components.overlayBlur
import com.xiaoxlh.xiaocalc.ui.components.overlayScrim
import com.xiaoxlh.xiaocalc.ui.components.RotaryHandler
import com.xiaoxlh.xiaocalc.ui.components.RotaryTarget
import com.xiaoxlh.xiaocalc.ui.components.WatchHeader
import com.xiaoxlh.xiaocalc.ui.components.WatchIconButton
import com.xiaoxlh.xiaocalc.ui.components.WatchIcons
import com.xiaoxlh.xiaocalc.ui.components.rememberKeyHaptics
import com.xiaoxlh.xiaocalc.ui.components.rotaryTarget
import kotlin.math.abs
import kotlinx.coroutines.launch
import com.xiaoxlh.xiaocalc.ui.components.CalcSurface

@Composable
fun CalculatorScreen(
    controller: CalculatorState,
    time: String,
    onNavigate: (AppPage) -> Unit,
    modifier: Modifier = Modifier,

    initialToolsOpen: Boolean = false,
) {
    val layout = LocalWatchMetrics.current.layout
    val hapticsEnabled = controller.settings.haptics
    val haptics = rememberKeyHaptics(hapticsEnabled)
    var menuOpen by remember { mutableStateOf(false) }
    var toolsOpen by remember { mutableStateOf(initialToolsOpen) }
    var insertKind by remember { mutableStateOf<InsertKind?>(null) }

    val expressionScroll = rememberScrollState()
    val resultScroll = rememberScrollState()
    val rotaryScope = rememberCoroutineScope()
    val rotaryHaptics = rememberKeyHaptics(hapticsEnabled)

    BackHandler(enabled = menuOpen) { menuOpen = false }
    BackHandler(enabled = toolsOpen) { toolsOpen = false }
    BackHandler(enabled = insertKind != null) { insertKind = null }

    RotaryHandler(AppPage.CALCULATOR) { pixels ->
        when (
            rotaryTarget(
                expressionScrollable = expressionScroll.maxValue > 0,
                resultScrollable = resultScroll.maxValue > 0,
            )
        ) {
            RotaryTarget.EXPRESSION -> rotaryScope.launch { expressionScroll.scrollBy(-pixels) }
            RotaryTarget.RESULT -> rotaryScope.launch { resultScroll.scrollBy(-pixels) }
            RotaryTarget.KEYPAD_PAGE -> {
                rotaryHaptics(false)
                controller.onKey(
                    if (pixels > 0f) CalcKey.PageFunctions else CalcKey.PageMain,
                )
            }
        }
    }

    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .overlayBlur(
                    active = menuOpen || insertKind != null,
                    enabled = controller.settings.blurEnabled,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(scaled(layout.header.top)))
            WatchHeader(
                zone = layout.header,
                center = { ClockText(time, zone = layout.header, pill = false) },
                trailing = {
                    WatchIconButton(
                        onClick = {
                            haptics(false)
                            menuOpen = true
                        },
                        icon = WatchIcons.More,
                        contentDescription = "更多",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
            Spacer(Modifier.height(scaled(layout.display.top - layout.header.bottom)))
            CalcDisplay(
                expression = controller.displayExpression,
                result = controller.resultText,
                errorMessage = controller.error?.let(::errorText),
                zone = layout.display,
                expressionScroll = expressionScroll,
                resultScroll = resultScroll,
                expressionScale = controller.settings.expressionScale,
            )
            Spacer(Modifier.height(scaled(layout.keypad.top - layout.display.bottom)))
            if (toolsOpen) {
                ToolsGrid(
                    zone = layout.keypad,
                    onEquation = { toolsOpen = false; onNavigate(AppPage.EQUATION) },
                    onGraph = { toolsOpen = false; onNavigate(AppPage.GRAPH) },
                    onUnits = { toolsOpen = false; onNavigate(AppPage.UNITS) },
                    onCurrency = { toolsOpen = false; onNavigate(AppPage.CURRENCY) },
                    animated = !initialToolsOpen,
                )
            } else {
                Keypad(
                    page = controller.page,
                    rows = layout.keyRows,
                    hapticsEnabled = hapticsEnabled,
                    onKey = { key ->
                        when (key) {
                            CalcKey.Power -> insertKind = InsertKind.POWER
                            CalcKey.Log -> insertKind = InsertKind.LOG
                            else -> controller.onKey(key)
                        }
                    },
                    angleUnit = controller.settings.angleUnit,
                    modifier = Modifier.pointerInput(Unit) {
                        val threshold = 48f * density
                        var accumulated = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { accumulated = 0f },
                            onDragEnd = {
                                if (abs(accumulated) > threshold) {
                                    controller.onKey(
                                        if (accumulated < 0) CalcKey.PageFunctions else CalcKey.PageMain,
                                    )
                                }
                            },
                            onHorizontalDrag = { _, dragAmount -> accumulated += dragAmount },
                        )
                    },
                )
            }
            if (LocalWatchMetrics.current.round) {
                // 圆屏：操作行沿表盘圆弧排布，占满键盘下沿到屏幕底部的剩余高度
                ActionBar(
                    zone = layout.actionRow,
                    page = controller.page,
                    hapticsEnabled = hapticsEnabled,
                    onKey = controller::onKey,
                    onSelectPage = { page ->
                        toolsOpen = false
                        controller.onKey(
                            if (page == KeypadPage.MAIN) CalcKey.PageMain else CalcKey.PageFunctions,
                        )
                    },
                    onTools = {
                        haptics(false)
                        toolsOpen = !toolsOpen
                    },
                    toolsOpen = toolsOpen,
                    arcTopDu = layout.keypad.bottom,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.height(scaled(layout.actionRow.top - layout.keypad.bottom)))
                ActionBar(
                    zone = layout.actionRow,
                    page = controller.page,
                    hapticsEnabled = hapticsEnabled,
                    onKey = controller::onKey,
                    onSelectPage = { page ->
                        toolsOpen = false
                        controller.onKey(
                            if (page == KeypadPage.MAIN) CalcKey.PageMain else CalcKey.PageFunctions,
                        )
                    },
                    onTools = {
                        haptics(false)
                        toolsOpen = !toolsOpen
                    },
                    toolsOpen = toolsOpen,
                )
                Spacer(Modifier.weight(1f))
            }
        }
        AnimatedVisibility(
            visible = menuOpen,
            enter = fadeIn(Motion.enter(Motion.DURATION_SHORT3)),
            exit = fadeOut(Motion.exit(Motion.DURATION_SHORT2)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(overlayScrim(controller.settings.blurEnabled))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { menuOpen = false },
                    ),
            )
        }
        val origin = TransformOrigin(1f, 0f)
        AnimatedVisibility(
            visible = menuOpen,
            enter = fadeIn(Motion.enter(Motion.DURATION_SHORT4)) +
                scaleIn(
                    initialScale = 0.85f,
                    transformOrigin = origin,
                    animationSpec = Motion.enter(Motion.DURATION_MEDIUM1),
                ),
            exit = fadeOut(Motion.exit(Motion.DURATION_SHORT3)) +
                scaleOut(
                    targetScale = 0.9f,
                    transformOrigin = origin,
                    animationSpec = Motion.exit(Motion.DURATION_SHORT3),
                ),
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            CalculatorMenu(
                onHistory = {
                    menuOpen = false
                    onNavigate(AppPage.HISTORY)
                },
                onSettings = {
                    menuOpen = false
                    onNavigate(AppPage.SETTINGS)
                },
                topPadding = scaled(layout.header.bottom - 8f),
                endPadding = scaled((Disc.DESIGN - layout.display.maxWidth) / 2f),
            )
        }
        AnimatedVisibility(
            visible = insertKind != null,
            enter = fadeIn(Motion.enter(Motion.DURATION_SHORT3)),
            exit = fadeOut(Motion.exit(Motion.DURATION_SHORT2)),
        ) {
            val kind = insertKind
            if (kind != null) {
                InsertArgumentDialog(
                    kind = kind,
                    context = controller.trailingOperand,
                    hapticsEnabled = hapticsEnabled,
                    onCancel = { insertKind = null },
                    onInsert = { snippet ->
                        insertKind = null
                        controller.insertSnippet(snippet)
                        controller.onKey(CalcKey.PageMain)
                    },
                    blurEnabled = controller.settings.blurEnabled,
                )
            }
        }
    }
}

@Composable
private fun CalculatorMenu(
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    topPadding: Dp,
    endPadding: Dp,
) {
    CalcSurface(
        modifier = Modifier
            .padding(top = topPadding, end = endPadding)
            .width(scaled(MENU_WIDTH_DU)),
        shape = RoundedCornerShape(scaled(24f)),
        shadowElevation = 6.dp,
    ) {
        Column(Modifier.padding(vertical = scaled(6f))) {
            MenuItem("历史记录", onHistory)
            MenuItem("设置", onSettings)
        }
    }
}

@Composable
private fun MenuItem(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = scaledSp(20f),
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = scaled(18f), vertical = scaled(11f)),
    )
}

private const val MENU_WIDTH_DU = 150f

private const val ROTARY_STEP_PIXELS = 14f

fun errorText(error: CalcError): String = when (error) {
    CalcError.EMPTY -> ""
    CalcError.TOO_LONG -> "表达式过长"
    CalcError.BAD_CHARACTER -> "存在非法符号"
    CalcError.UNEXPECTED_TOKEN -> "表达式顺序错误"
    CalcError.MISSING_OPERAND -> "缺少数字"
    CalcError.UNMATCHED_PAREN -> "括号未闭合"
    CalcError.UNKNOWN_FUNCTION -> "未知函数"
    CalcError.DIVIDE_BY_ZERO -> "表达式无意义"
    CalcError.NEGATIVE_SQRT -> "表达式无意义"
    CalcError.FACTORIAL_DOMAIN -> "阶乘仅支持 0-170 的整数"
    CalcError.NOT_FINITE -> "结果超出范围"
}

package com.xiaoxlh.xiaocalc.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.wear.compose.material3.Icon
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.xiaoxlh.xiaocalc.adaptive.Disc
import com.xiaoxlh.xiaocalc.adaptive.WatchLayout
import com.xiaoxlh.xiaocalc.adaptive.Zone
import com.xiaoxlh.xiaocalc.adaptive.scaled
import com.xiaoxlh.xiaocalc.adaptive.scaledSp
import com.xiaoxlh.xiaocalc.calc.CalcKey
import com.xiaoxlh.xiaocalc.calc.CalcSettings
import com.xiaoxlh.xiaocalc.calc.EquationError
import com.xiaoxlh.xiaocalc.calc.EquationMode
import com.xiaoxlh.xiaocalc.calc.EquationRoot
import com.xiaoxlh.xiaocalc.calc.EquationSolution
import com.xiaoxlh.xiaocalc.calc.EquationSolver
import com.xiaoxlh.xiaocalc.calc.EquationState
import com.xiaoxlh.xiaocalc.calc.EquationSteps
import com.xiaoxlh.xiaocalc.calc.LinearSystemSolver
import com.xiaoxlh.xiaocalc.calc.SystemSolution
import com.xiaoxlh.xiaocalc.design.Motion
import com.xiaoxlh.xiaocalc.design.NumTextStyle
import com.xiaoxlh.xiaocalc.ui.components.CalcKeyButton
import com.xiaoxlh.xiaocalc.ui.components.ClockText
import com.xiaoxlh.xiaocalc.ui.components.ExpressionEditor
import com.xiaoxlh.xiaocalc.ui.components.PageTitle
import com.xiaoxlh.xiaocalc.ui.components.RotaryHandler
import com.xiaoxlh.xiaocalc.ui.components.WatchHeader
import com.xiaoxlh.xiaocalc.ui.components.WatchIcons
import com.xiaoxlh.xiaocalc.ui.components.WatchVectorIcons
import com.xiaoxlh.xiaocalc.ui.components.overlayBlur
import com.xiaoxlh.xiaocalc.ui.components.rememberKeyHaptics
import java.math.BigDecimal
import kotlinx.coroutines.launch

@Composable
fun EquationScreen(
    state: EquationState,
    settings: CalcSettings,
    time: String,
    hapticsEnabled: Boolean,
    onNavigate: (AppPage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberKeyHaptics(hapticsEnabled)
    val resultScroll = rememberScrollState()

    var outcome by remember {
        mutableStateOf(
            if (state.solverInput.isBlank()) {
                null
            } else {
                solveEquation(state.solverInput, state.mode, settings)
            },
        )
    }
    var stepsOpen by remember { mutableStateOf(false) }
    // 内置键盘编辑器是否打开；打开时编辑的是 state.focused 指向的那个方程
    var editorOpen by remember { mutableStateOf(false) }

    val zones = remember { equationZones() }
    val scope = rememberCoroutineScope()

    RotaryHandler(AppPage.EQUATION) { pixels ->
        if (!editorOpen && resultScroll.maxValue > 0) {
            scope.launch { resultScroll.scrollBy(-pixels) }
        } else {
            haptics(false)
        }
    }

    fun solve() {
        haptics(true)
        val result = solveEquation(state.solverInput, state.mode, settings)
        stepsOpen = false
        outcome = result
        scope.launch { resultScroll.scrollTo(0) }
    }

    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .overlayBlur(active = editorOpen, enabled = settings.blurEnabled),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(scaled(zones.header.top)))
            WatchHeader(
                zone = zones.header,
                center = { ClockText(time, zone = zones.header, pill = false) },
            )
            Spacer(Modifier.height(scaled(zones.title.top - zones.header.bottom)))
            Box(
                modifier = Modifier
                    .width(scaled(zones.title.maxWidth))
                    .height(scaled(zones.title.height)),
                contentAlignment = Alignment.Center,
            ) {
                PageTitle("方程求解")
            }
            Spacer(Modifier.height(scaled(zones.form.top - zones.title.bottom)))
            InputFields(
                state = state,
                zone = zones.form,
                onEdit = { index ->
                    haptics(false)
                    state.focus(index)
                    editorOpen = true
                },
            )
            Spacer(Modifier.height(scaled(zones.symbols.top - zones.form.bottom)))
            SymbolStrip(
                zone = zones.symbols,
                hapticsEnabled = hapticsEnabled,
                onInsert = { state.insert(it) },
            )
            Spacer(Modifier.height(scaled(zones.mode.top - zones.symbols.bottom)))
            // 一元 / 二元 segmented 与「求解」按钮同一行：左 2/3 切换模式，右 1/3 主按钮求解
            Row(
                modifier = Modifier
                    .width(scaled(zones.solve.maxWidth))
                    .height(scaled(zones.solve.height)),
                horizontalArrangement = Arrangement.spacedBy(scaled(WatchLayout.KEY_GAP)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ModeSwitch(
                    mode = state.mode,
                    widthDu = (zones.solve.maxWidth - WatchLayout.KEY_GAP) * (2f / 3f),
                    heightDu = zones.solve.height,
                    hapticsEnabled = hapticsEnabled,
                    onSelect = {
                        editorOpen = false
                        outcome = null
                        state.selectMode(it)
                    },
                    modifier = Modifier.weight(2f),
                )
                CalcKeyButton(
                    key = CalcKey.Equals,
                    widthDu = (zones.solve.maxWidth - WatchLayout.KEY_GAP) * (1f / 3f),
                    heightDu = zones.solve.height,
                    hapticsEnabled = hapticsEnabled,
                    onKey = { solve() },
                    icon = WatchVectorIcons.ArrowForward,
                    description = "求解",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(scaled(zones.result.top - zones.solve.bottom)))
            ResultArea(
                zone = zones.result,
                outcome = outcome,
                stepsOpen = stepsOpen,
                onToggleSteps = { stepsOpen = !stepsOpen },
                scrollState = resultScroll,
            )
            Spacer(Modifier.weight(1f))
        }
        AnimatedVisibility(
            visible = editorOpen,
            enter = fadeIn(Motion.enter(Motion.DURATION_SHORT3)),
            exit = fadeOut(Motion.exit(Motion.DURATION_SHORT2)),
        ) {
            val system = state.mode == EquationMode.SYSTEM
            val index = state.focused.coerceIn(0, if (system) 1 else 0)
            val current = if (system) state.systemTexts[index] else state.singleText
            ExpressionEditor(
                title = if (system) "编辑方程 ${index + 1}" else "编辑方程",
                initialText = current,
                placeholder = if (system) {
                    if (index == 0) "如 2x+y=5" else "如 x-y=1"
                } else {
                    "如 x^2-3x+2=0"
                },
                tokens = if (system) EQUATION_TOKENS + "y" else EQUATION_TOKENS,
                hapticsEnabled = hapticsEnabled,
                onCancel = { editorOpen = false },
                onDone = { text ->
                    if (text != current) {
                        outcome = null
                        stepsOpen = false
                    }
                    state.setText(index, text)
                    editorOpen = false
                },
                blurEnabled = settings.blurEnabled,
            )
        }
    }
}

private data class EquationZones(
    val header: Zone,
    val title: Zone,
    val form: Zone,
    val symbols: Zone,
    val mode: Zone,
    val solve: Zone,
    val result: Zone,
)

private fun equationZones(): EquationZones {
    fun zone(top: Float, height: Float) =
        Zone(top, height, Disc.chordInBand(top, top + height) * WatchLayout.BAND_SAFETY)

    return EquationZones(
        header = zone(16f, 40f),
        title = zone(58f, 36f),
        form = zone(98f, 86f),
        symbols = zone(190f, 30f),
        mode = zone(226f, 42f),
        solve = zone(226f, 42f),
        result = zone(274f, 78f),
    )
}

private val EQUATION_TOKENS = listOf("^", "√", "π", "e")

@Composable
private fun InputFields(
    state: EquationState,
    zone: Zone,
    onEdit: (Int) -> Unit,
) {
    val system = state.mode == EquationMode.SYSTEM
    val fieldHeight = if (system) (zone.height - FIELD_GAP_DU) / 2f else 56f
    val texts = if (system) state.systemTexts else listOf(state.singleText)

    Column(
        modifier = Modifier
            .width(scaled(zone.maxWidth))
            .height(scaled(zone.height)),
        verticalArrangement = Arrangement.Center,
    ) {
        texts.forEachIndexed { index, text ->
            if (index > 0) Spacer(Modifier.height(scaled(FIELD_GAP_DU)))
            EquationField(
                text = text,
                placeholder = if (system) {
                    if (index == 0) "第一个方程，如 2x+y=5" else "第二个方程，如 x-y=1"
                } else {
                    "如 x^2-3x+2=0"
                },
                heightDu = fieldHeight,
                onClick = { onEdit(index) },
            )
        }
    }
}

@Composable
private fun EquationField(
    text: String,
    placeholder: String,
    heightDu: Float,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(scaled(heightDu))
            .clip(RoundedCornerShape(scaled(16f)))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(role = Role.Button, onClickLabel = "编辑方程", onClick = onClick)
            .padding(start = scaled(14f), end = scaled(10f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (text.isEmpty()) {
            Text(
                text = placeholder,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = scaledSp(17f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        } else {
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = scaledSp(21f),
                fontWeight = FontWeight.Medium,
                style = NumTextStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Icon(
            imageVector = WatchVectorIcons.Edit,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(start = scaled(6f))
                .size(scaled(16f)),
        )
    }
}

private const val FIELD_GAP_DU = 8f

private val SYMBOLS = listOf("^", "(", ")", "=", "x", "+", "−", "×", "÷", "√", "π", ".")

@Composable
private fun SymbolStrip(
    zone: Zone,
    hapticsEnabled: Boolean,
    onInsert: (String) -> Unit,
) {
    val haptics = rememberKeyHaptics(hapticsEnabled)
    val gap = WatchLayout.KEY_GAP
    val chipWidth = 40f
    val stripScroll = rememberScrollState()
    Box(
        modifier = Modifier
            .width(scaled(zone.maxWidth))
            .height(scaled(zone.height)),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(stripScroll),
            horizontalArrangement = Arrangement.spacedBy(scaled(gap)),
        ) {
            for (symbol in SYMBOLS) {
                CalcKeyButton(
                    key = CalcKey.PageMain,
                    widthDu = chipWidth,
                    heightDu = zone.height,
                    hapticsEnabled = hapticsEnabled,
                    onKey = {
                        haptics(false)
                        onInsert(if (symbol == "−") "-" else if (symbol == "×") "*" else if (symbol == "÷") "/" else symbol)
                    },
                    glyphOverride = symbol,
                    fontSizeOverride = scaledSp(18f),
                    fontWeightOverride = FontWeight.Bold,
                    shape = RoundedCornerShape(percent = 32),
                    containerOverride = MaterialTheme.colorScheme.surfaceContainer,
                    contentOverride = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun ModeSwitch(
    mode: EquationMode,
    widthDu: Float,
    heightDu: Float,
    hapticsEnabled: Boolean,
    onSelect: (EquationMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    // tonal segmented：surfaceContainerHigh 轨道，选中段用 secondaryContainer + 勾选
    Box(
        modifier = modifier
            .width(scaled(widthDu))
            .height(scaled(heightDu))
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(scaled(3f)),
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            EquationMode.entries.forEach { entry ->
                ModeSlot(
                    label = entry.label,
                    selected = mode == entry,
                    hapticsEnabled = hapticsEnabled,
                    onClick = { onSelect(entry) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ModeSlot(
    label: String,
    selected: Boolean,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberKeyHaptics(hapticsEnabled)
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(percent = 50))
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
            )
            .clickable(
                role = Role.Tab,
                onClickLabel = label,
                onClick = {
                    haptics(false)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selected) {
                Icon(
                    imageVector = WatchIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .padding(end = scaled(2f))
                        .size(scaled(14f)),
                )
            }
            Text(
                text = label,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontSize = scaledSp(if (selected) 19f else 18f),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ResultArea(
    zone: Zone,
    outcome: EquationOutcome?,
    stepsOpen: Boolean,
    onToggleSteps: () -> Unit,
    scrollState: androidx.compose.foundation.ScrollState,
) {
    Column(
        modifier = Modifier
            .width(scaled(zone.maxWidth))
            .height(scaled(zone.height))
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (outcome == null) {
            Text(
                text = "点击「→」以继续",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = scaledSp(16f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = scaled(10f)),
            )
            return@Column
        }
        val error = outcome.errorText
        if (error != null) {
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                fontSize = scaledSp(19f),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                style = NumTextStyle,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Text(
                text = outcome.text,
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = scaledSp(21f),
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                style = NumTextStyle,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (outcome.steps.isNotEmpty()) {
            Spacer(Modifier.height(scaled(6f)))
            StepToggle(open = stepsOpen, onClick = onToggleSteps)
            AnimatedVisibility(
                visible = stepsOpen,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = scaled(4f)),
                    horizontalAlignment = Alignment.Start,
                ) {
                    outcome.steps.forEach { line ->
                        Text(
                            text = line,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = scaledSp(15f),
                            style = NumTextStyle,
                            modifier = Modifier.padding(vertical = scaled(1f)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepToggle(open: Boolean, onClick: () -> Unit) {
    val haptics = rememberKeyHaptics(true)
    val rotation by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = com.xiaoxlh.xiaocalc.design.Motion.enter(
            com.xiaoxlh.xiaocalc.design.Motion.DURATION_SHORT3,
        ),
        label = "stepChevron",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .clickable(role = Role.Button, onClickLabel = "过程", onClick = {
                haptics(false)
                onClick()
            })
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = scaled(12f), vertical = scaled(4f)),
    ) {
        Text(
            text = "过程",
            color = MaterialTheme.colorScheme.primary,
            fontSize = scaledSp(15f),
            fontWeight = FontWeight.Bold,
        )
        Icon(
            imageVector = WatchVectorIcons.ChevronDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(start = scaled(3f))
                .size(scaled(14f))
                .graphicsLayer { rotationZ = rotation },
        )
    }
}

private data class EquationOutcome(
    val text: String,
    val errorText: String?,
    val steps: List<String> = emptyList(),
)

private fun solveEquation(
    input: String,
    mode: EquationMode,
    settings: CalcSettings,
): EquationOutcome {
    if (input.isBlank()) {
        return EquationOutcome("", "尚未输入方程")
    }
    return when (mode) {
        EquationMode.SINGLE -> when (
            val solution = EquationSolver.solve(input, settings.angleUnit)
        ) {
            is EquationSolution.Solved -> EquationOutcome(
                text = rootsText(solution.roots),
                errorText = null,
                steps = EquationSteps.build(input, settings.angleUnit),
            )
            is EquationSolution.Failed -> EquationOutcome("", equationErrorText(solution.error))
        }
        EquationMode.SYSTEM -> when (
            val solution = LinearSystemSolver.solve(input, settings.angleUnit)
        ) {
            is SystemSolution.Unique -> {
                val x = solution.xExact ?: solution.xDisplay
                val y = solution.yExact ?: solution.yDisplay
                EquationOutcome("x = $x, y = $y", null)
            }
            SystemSolution.Infinite -> EquationOutcome("", "有无穷多组解")
            SystemSolution.NoSolution -> EquationOutcome("", "无解")
            is SystemSolution.Failed -> EquationOutcome("", equationErrorText(solution.error))
        }
    }
}

private fun rootsText(roots: List<EquationRoot>): String {
    val ordered = roots.sortedWith(compareBy({ rootReal(it) }, { rootImaginary(it) }))
    return "x = " + ordered.joinToString(", ") { it.exact ?: it.display }
}

private fun rootReal(root: EquationRoot): BigDecimal = when (root) {
    is EquationRoot.Real -> root.value
    is EquationRoot.Complex -> root.real
}

private fun rootImaginary(root: EquationRoot): BigDecimal = when (root) {
    is EquationRoot.Real -> BigDecimal.ZERO
    is EquationRoot.Complex -> root.imaginary
}

private fun equationErrorText(error: EquationError): String = when (error) {
    EquationError.EMPTY -> ""
    EquationError.NO_EQUALS -> "需要等号，例如 x^2-1=0"
    EquationError.MULTIPLE_EQUALS -> "等号太多"
    EquationError.NOT_POLYNOMIAL -> "无法解析为多项式方程"
    EquationError.DEGREE_TOO_HIGH -> "方程次数过高"
    EquationError.NOT_CONVERGED -> "求根未收敛"
    EquationError.EQUATION_COUNT -> "需要两个方程"
    EquationError.IDENTITY -> "这是恒等式"
    EquationError.NO_SOLUTION -> "无解"
}

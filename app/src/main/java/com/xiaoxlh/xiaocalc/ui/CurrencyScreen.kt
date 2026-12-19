package com.xiaoxlh.xiaocalc.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.xiaoxlh.xiaocalc.adaptive.ArcBar
import com.xiaoxlh.xiaocalc.adaptive.LocalWatchMetrics
import com.xiaoxlh.xiaocalc.adaptive.WatchLayout
import com.xiaoxlh.xiaocalc.adaptive.Zone
import com.xiaoxlh.xiaocalc.adaptive.scaled
import com.xiaoxlh.xiaocalc.adaptive.scaledSp
import com.xiaoxlh.xiaocalc.calc.CalcKey
import com.xiaoxlh.xiaocalc.calc.CalcSettings
import com.xiaoxlh.xiaocalc.calc.Currencies
import com.xiaoxlh.xiaocalc.calc.Currency
import com.xiaoxlh.xiaocalc.calc.CurrencyState
import com.xiaoxlh.xiaocalc.calc.KeypadPage
import com.xiaoxlh.xiaocalc.calc.MainKeypad
import com.xiaoxlh.xiaocalc.calc.RateStatus
import com.xiaoxlh.xiaocalc.data.RateSource
import com.xiaoxlh.xiaocalc.design.Motion
import com.xiaoxlh.xiaocalc.ui.components.ArcDockTrack
import com.xiaoxlh.xiaocalc.ui.components.CalcDisplay
import com.xiaoxlh.xiaocalc.ui.components.CalcKeyButton
import com.xiaoxlh.xiaocalc.ui.components.ChipEmphasis
import com.xiaoxlh.xiaocalc.ui.components.ClockText
import com.xiaoxlh.xiaocalc.ui.components.DisplayTag
import com.xiaoxlh.xiaocalc.ui.components.KEYPAD_ICON_OVERRIDES
import com.xiaoxlh.xiaocalc.ui.components.Keypad
import com.xiaoxlh.xiaocalc.ui.components.PageTitle
import com.xiaoxlh.xiaocalc.ui.components.PickerOverlay
import com.xiaoxlh.xiaocalc.ui.components.RotaryHandler
import com.xiaoxlh.xiaocalc.ui.components.SelectChip
import com.xiaoxlh.xiaocalc.ui.components.overlayBlur
import com.xiaoxlh.xiaocalc.ui.components.overlayScrim
import com.xiaoxlh.xiaocalc.ui.components.WatchHeader
import com.xiaoxlh.xiaocalc.ui.components.WatchVectorIcons
import com.xiaoxlh.xiaocalc.ui.components.rememberKeyHaptics
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.xiaoxlh.xiaocalc.design.surfaceContainerHighest
import com.xiaoxlh.xiaocalc.ui.components.CalcSurface

private enum class CurrencyPicker { FROM, TO }

@Composable
fun CurrencyScreen(
    state: CurrencyState,
    source: RateSource,
    settings: CalcSettings,
    time: String,
    hapticsEnabled: Boolean,
    onNavigate: (AppPage) -> Unit,
    onAuthorize: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val metrics = LocalWatchMetrics.current
    val layout = remember(metrics.layout.round) { WatchLayout.units(metrics.layout.round) }
    val haptics = rememberKeyHaptics(hapticsEnabled)

    var picker by remember { mutableStateOf<CurrencyPicker?>(null) }
    var pickerOpen by remember { mutableStateOf(false) }
    var consentOpen by remember { mutableStateOf(false) }
    var keypadPage by rememberSaveable { mutableStateOf(KeypadPage.MAIN) }
    var refreshTick by remember { mutableStateOf(0) }

    val pickerScroll = rememberScrollState()
    val expressionScroll = rememberScrollState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(refreshTick, settings.allowNetwork) {
        if (refreshTick == 0) return@LaunchedEffect
        if (!state.beginRefresh(settings.allowNetwork)) {
            consentOpen = true
            return@LaunchedEffect
        }
        val fetched = withContext(Dispatchers.IO) {
            source.fetch(Currencies.BASE, Currencies.quoteCodes)
        }
        state.applyResult(fetched, "网络错误")
    }

    LaunchedEffect(Unit) {
        if (settings.allowNetwork && state.needsAutoRenew(LocalDate.now())) {
            refreshTick++
        }
    }

    RotaryHandler(AppPage.CURRENCY) { pixels ->
        if (pickerOpen) {
            scope.launch { pickerScroll.scrollBy(-pixels) }
        } else {
            haptics(false)
            keypadPage = if (pixels > 0f) KeypadPage.FUNCTIONS else KeypadPage.MAIN
        }
    }

    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .overlayBlur(active = pickerOpen || consentOpen, enabled = settings.blurEnabled),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(scaled(layout.header.top)))
            WatchHeader(
                zone = layout.header,
                center = { ClockText(time, zone = layout.header, pill = false) },
            )
            val converted = state.convertedText(settings)
            val errorText = state.inputError(settings)
                ?: (state.status as? RateStatus.Failed)?.reason
            val rowHeight = layout.display.height / 2f
            val chipHeight = rowHeight - WatchLayout.DISPLAY_CHIP_INSET
            // 标题占顶栏与读数区之间的空档（units 布局已为此预留 ~30du）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(scaled(layout.display.top - layout.header.bottom)),
                contentAlignment = Alignment.Center,
            ) {
                PageTitle("汇率换算", fontSizeDu = 24f)
            }
            CalcDisplay(
                expression = state.input,
                result = converted ?: if (errorText == null) hintText(state) else "",
                errorMessage = errorText,
                zone = layout.display,
                expressionScroll = expressionScroll,
                resultScroll = expressionScroll,
                resultPrefix = "",
                expressionRowDu = rowHeight,
                expressionMaxFontDu = 24f,
                expressionLeading = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DisplayTag("起算")
                        Spacer(Modifier.width(scaled(4f)))
                        CurrencyChip(
                            code = state.from.code,
                            description = "起算货币，${state.from.display}",
                            heightDu = chipHeight,
                            hapticsEnabled = hapticsEnabled,
                            onClick = {
                                picker = CurrencyPicker.FROM
                                pickerOpen = true
                            },
                        )
                    }
                },
                resultLeading = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DisplayTag("结果")
                        Spacer(Modifier.width(scaled(4f)))
                        CurrencyChip(
                            code = state.to.code,
                            description = "目标货币，${state.to.display}",
                            heightDu = chipHeight,
                            hapticsEnabled = hapticsEnabled,
                            onClick = {
                                picker = CurrencyPicker.TO
                                pickerOpen = true
                            },
                        )
                    }
                },
            )
            Spacer(Modifier.height(scaled(layout.keypad.top - layout.display.bottom)))
            Keypad(
                page = keypadPage,
                rows = layout.keyRows,
                hapticsEnabled = hapticsEnabled,
                onKey = { if (it == CalcKey.Equals) state.swap() else state.onKey(it) },
                angleUnit = settings.angleUnit,
                keysOverride = if (keypadPage == KeypadPage.MAIN) MainKeypad else null,
                iconOverrides = KEYPAD_ICON_OVERRIDES,
            )
            if (metrics.round) {
                CurrencyArcBar(
                    zone = layout.actionRow,
                    hapticsEnabled = hapticsEnabled,
                    onClear = state::clear,
                    onBackspace = state::backspace,
                    onRefresh = { refreshTick++ },
                    arcTopDu = layout.keypad.bottom,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.height(scaled(layout.actionRow.top - layout.keypad.bottom)))
                CurrencyActionBar(
                    zone = layout.actionRow,
                    hapticsEnabled = hapticsEnabled,
                    onClear = state::clear,
                    onBackspace = state::backspace,
                    onRefresh = { refreshTick++ },
                )
                Spacer(Modifier.weight(1f))
            }
        }
        AnimatedVisibility(
            visible = pickerOpen,
            enter = fadeIn(Motion.enter(Motion.DURATION_SHORT3)),
            exit = fadeOut(Motion.exit(Motion.DURATION_SHORT2)),
        ) {
            PickerOverlay(
                title = if (picker == CurrencyPicker.FROM) "从哪种货币" else "换成哪种货币",
                options = Currencies.catalog,
                selected = if (picker == CurrencyPicker.FROM) state.from else state.to,
                label = { it.display },
                onSelect = { currency ->
                    if (picker == CurrencyPicker.FROM) state.selectFrom(currency) else state.selectTo(currency)
                    pickerOpen = false
                },
                onDismiss = { pickerOpen = false },
                scrollState = pickerScroll,
                blurEnabled = settings.blurEnabled,
            )
        }
        AnimatedVisibility(
            visible = consentOpen,
            enter = fadeIn(Motion.enter(Motion.DURATION_SHORT3)),
            exit = fadeOut(Motion.exit(Motion.DURATION_SHORT2)),
        ) {
            ConsentPanel(
                onDecline = { consentOpen = false },
                blurEnabled = settings.blurEnabled,
                onAccept = {
                    consentOpen = false
                    onAuthorize()
                    refreshTick++
                },
            )
        }
    }
}

private fun hintText(state: CurrencyState): String = when (state.status) {
    RateStatus.NotAuthorized -> "未授权联网 · 使用缓存汇率"
    is RateStatus.Loading -> "正在获取…"
    RateStatus.Idle, is RateStatus.Updated, is RateStatus.Failed ->
        if (state.table == null) "暂无汇率 · 点击下方更新" else ""
}

@Composable
internal fun ConsentPanel(
    onDecline: () -> Unit,
    onAccept: () -> Unit,
    blurEnabled: Boolean = false,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(overlayScrim(blurEnabled)),
        contentAlignment = Alignment.Center,
    ) {
        CalcSurface(
            modifier = Modifier.width(scaled(300f)),
            shape = RoundedCornerShape(scaled(26f)),
            shadowElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(scaled(20f)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "联网获取汇率",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = scaledSp(22f),
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(scaled(10f)))
                Text(
                    text = "仅在需要时向 api.frankfurter.dev（欧洲央行等官方数据源）请求汇率，" +
                        "仅包含货币代码，不含任何设备或用户信息。\n" +
                        "授权后，当本地缓存并非当日汇率时将自动更新一次，也可随时手动刷新。" +
                        "可随时在设置中撤销。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = scaledSp(15f),
                    textAlign = TextAlign.Start,
                )
                Spacer(Modifier.height(scaled(16f)))
                Row(horizontalArrangement = Arrangement.spacedBy(scaled(10f))) {
                    WideButton(
                        label = "拒绝",
                        width = 130f,
                        onClick = onDecline,
                        accent = false,
                    )
                    WideButton(
                        label = "同意",
                        width = 130f,
                        onClick = onAccept,
                        accent = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun WideButton(label: String, width: Float, onClick: () -> Unit, accent: Boolean) {
    val haptics = rememberKeyHaptics(true)
    CalcKeyButton(
        key = CalcKey.PageMain,
        widthDu = width,
        heightDu = 40f,
        hapticsEnabled = true,
        onKey = {
            haptics(accent)
            onClick()
        },
        glyphOverride = label,
        fontSizeOverride = scaledSp(18f),
        fontWeightOverride = FontWeight.Bold,
        containerOverride = if (accent) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        contentOverride = if (accent) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    )
}

/**
 * 圆屏专用的弧形操作带（3 个等宽控件）：清空 / 退格 / 更新汇率，沿表盘圆弧排布。
 */
@Composable
private fun CurrencyArcBar(
    zone: Zone,
    hapticsEnabled: Boolean,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onRefresh: () -> Unit,
    arcTopDu: Float,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberKeyHaptics(hapticsEnabled)
    val widths = remember { ArcBar.widths(3) }
    val slots = remember { ArcBar.slots(widths) }
    Box(modifier = modifier.fillMaxWidth()) {
        // 与主计算器 / 单位页同一条弧形底轨
        ArcDockTrack(
            arcTopDu = arcTopDu,
            halfSweepDeg = ArcBar.TRACK_HALF_SWEEP_THREE_DEG,
            modifier = Modifier.fillMaxSize(),
        )
        slots.forEachIndexed { index, slot ->
            Box(
                modifier = Modifier
                    .offset(
                        x = scaled(slot.centerX - slot.widthDu / 2f),
                        y = scaled(slot.centerY - zone.height / 2f - arcTopDu),
                    )
                    .graphicsLayer { rotationZ = slot.rotationDeg },
            ) {
                when (index) {
                    0 -> CalcKeyButton(
                        key = CalcKey.Clear,
                        widthDu = slot.widthDu,
                        heightDu = zone.height,
                        hapticsEnabled = hapticsEnabled,
                        onKey = { haptics(false); onClear() },
                        glyphOverride = "C",
                        containerOverride = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentOverride = MaterialTheme.colorScheme.onSurface,
                        fontWeightOverride = FontWeight.Bold,
                    )
                    1 -> CalcKeyButton(
                        key = CalcKey.Backspace,
                        widthDu = slot.widthDu,
                        heightDu = zone.height,
                        hapticsEnabled = hapticsEnabled,
                        onKey = { haptics(false); onBackspace() },
                        icon = WatchVectorIcons.Backspace,
                        // 落在弧形底轨上：与 C 同用高一档的容器色才看得出来
                        containerOverride = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                    else -> CalcKeyButton(
                        key = CalcKey.PageMain,
                        widthDu = slot.widthDu,
                        heightDu = zone.height,
                        hapticsEnabled = hapticsEnabled,
                        onKey = { haptics(true); onRefresh() },
                        icon = WatchVectorIcons.Refresh,
                        description = "更新汇率",
                        containerOverride = MaterialTheme.colorScheme.primary,
                        contentOverride = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun CurrencyActionBar(
    zone: Zone,
    hapticsEnabled: Boolean,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onRefresh: () -> Unit,
) {
    val haptics = rememberKeyHaptics(hapticsEnabled)
    val gap = WatchLayout.KEY_GAP
    val slot = (zone.maxWidth - 2 * gap) / 3f
    Box(
        modifier = Modifier
            .width(scaled(zone.maxWidth))
            .height(scaled(zone.height)),
        contentAlignment = Alignment.Center,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(scaled(gap))) {
            CalcKeyButton(
                key = CalcKey.Clear,
                widthDu = slot,
                heightDu = zone.height,
                hapticsEnabled = hapticsEnabled,
                onKey = { haptics(false); onClear() },
                glyphOverride = "C",
                // 清空是低频操作：中性容器色（与主键盘 C 一致）
                containerOverride = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentOverride = MaterialTheme.colorScheme.onSurface,
                fontWeightOverride = FontWeight.Bold,
            )
            CalcKeyButton(
                key = CalcKey.Backspace,
                widthDu = slot,
                heightDu = zone.height,
                hapticsEnabled = hapticsEnabled,
                onKey = { haptics(false); onBackspace() },
                icon = WatchVectorIcons.Backspace,
            )
            CalcKeyButton(
                key = CalcKey.PageMain,
                widthDu = slot,
                heightDu = zone.height,
                hapticsEnabled = hapticsEnabled,
                onKey = { haptics(true); onRefresh() },
                icon = WatchVectorIcons.Refresh,
                description = "更新汇率",
                containerOverride = MaterialTheme.colorScheme.primary,
                contentOverride = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun CurrencyChip(
    code: String,
    description: String,
    heightDu: Float,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
) {
    SelectChip(
        label = code,
        description = description,
        widthDu = WatchLayout.DISPLAY_CHIP_WIDTH,
        heightDu = heightDu,
        emphasis = ChipEmphasis.PRIMARY,
        hapticsEnabled = hapticsEnabled,
        onClick = onClick,
        showChevron = true,
    )
}

package com.xiaoxlh.xiaocalc.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.xiaoxlh.xiaocalc.adaptive.LocalWatchMetrics
import com.xiaoxlh.xiaocalc.adaptive.scaled
import com.xiaoxlh.xiaocalc.adaptive.scaledSp
import com.xiaoxlh.xiaocalc.calc.CalculatorState
import com.xiaoxlh.xiaocalc.calc.HEX_DIGITS
import com.xiaoxlh.xiaocalc.calc.Rgb
import com.xiaoxlh.xiaocalc.calc.ThemeColor
import com.xiaoxlh.xiaocalc.calc.ThemeSpec
import com.xiaoxlh.xiaocalc.calc.themeSpec
import com.xiaoxlh.xiaocalc.design.NumTextStyle
import com.xiaoxlh.xiaocalc.design.surfaceContainerHighest
import com.xiaoxlh.xiaocalc.ui.components.CalcSurface
import com.xiaoxlh.xiaocalc.ui.components.ClockText
import com.xiaoxlh.xiaocalc.ui.components.curvedItem
import com.xiaoxlh.xiaocalc.ui.components.PageTitle
import com.xiaoxlh.xiaocalc.ui.components.RotaryScrollHandler
import com.xiaoxlh.xiaocalc.ui.components.SectionLabel
import com.xiaoxlh.xiaocalc.ui.components.SliderRow
import com.xiaoxlh.xiaocalc.ui.components.WatchScrollIndicator
import com.xiaoxlh.xiaocalc.ui.components.WatchScrollPage
import com.xiaoxlh.xiaocalc.ui.components.WatchBackButton
import com.xiaoxlh.xiaocalc.ui.components.WatchVectorIcons
import com.xiaoxlh.xiaocalc.ui.components.overlayScrim
import com.xiaoxlh.xiaocalc.ui.components.rememberKeyHaptics
import kotlin.math.roundToInt

@Composable
fun ThemeScreen(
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
    val spec = settings.themeSpec()
    var rgb by remember { mutableStateOf(Rgb.fromArgb(spec.seed)) }
    var hexEditing by remember { mutableStateOf(false) }

    fun apply(next: Rgb) {
        rgb = next
        controller.updateSettings { it.copy(customAccent = next.argb) }
    }

    BackHandler(enabled = hexEditing) { hexEditing = false }

    Box(modifier.fillMaxSize()) {
        RotaryScrollHandler(AppPage.THEME, scroll)
        WatchScrollPage(
            layout = layout,
            scroll = scroll,
            modifier = Modifier.fillMaxSize(),
            leading = {
                if (showBackButton) {
                    WatchBackButton(
                        onClick = {
                            haptics(false)
                            onNavigate(AppPage.SETTINGS)
                        },
                    )
                }
            },
            center = { ClockText(time, scroll = scroll, zone = layout.header) },
            onViewportChanged = { viewport = it },
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PageTitle("主题色")
                Spacer(Modifier.height(scaled(8f)))
                ThemePreview(spec = spec)
                Spacer(Modifier.height(scaled(10f)))
                SectionLabel("预设", Modifier.fillMaxWidth())
                Spacer(Modifier.height(scaled(8f)))
                ThemeColor.entries.chunked(PRESET_COLUMNS).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(
                            scaled(PRESET_GAP_DU),
                            Alignment.CenterHorizontally,
                        ),
                    ) {
                        row.forEach { preset ->
                            PresetSwatch(
                                preset = preset,
                                selected = settings.customAccent == null && settings.themeColor == preset,
                                onClick = {
                                    haptics(false)
                                    rgb = Rgb.fromArgb(preset.seed)
                                    controller.updateSettings {
                                        it.copy(themeColor = preset, customAccent = null)
                                    }
                                },
                            )
                        }
                    }
                    Spacer(Modifier.height(scaled(8f)))
                }
                Spacer(Modifier.height(scaled(6f)))
                SectionLabel("自定义", Modifier.fillMaxWidth())
                Spacer(Modifier.height(scaled(6f)))
                HexRow(
                    hex = rgb.hex,
                    onClick = {
                        haptics(false)
                        hexEditing = true
                    },
                    modifier = Modifier.curvedItem(),
                )
                Spacer(Modifier.height(scaled(2f)))
                SliderRow(
                    title = "红 R",
                    valueLabel = "${rgb.r}",
                    value = rgb.r.toFloat(),
                    steps = CHANNEL_STEPS,
                    valueRange = 0f..255f,
                    modifier = Modifier.curvedItem(),
                    onValueChange = { raw ->
                        val next = raw.roundToInt().coerceIn(0, 255)
                        if (next != rgb.r) {
                            haptics(false)
                            apply(rgb.copy(r = next))
                        }
                    },
                )
                Spacer(Modifier.height(scaled(6f)))
                SliderRow(
                    title = "绿 G",
                    valueLabel = "${rgb.g}",
                    value = rgb.g.toFloat(),
                    steps = CHANNEL_STEPS,
                    valueRange = 0f..255f,
                    modifier = Modifier.curvedItem(),
                    onValueChange = { raw ->
                        val next = raw.roundToInt().coerceIn(0, 255)
                        if (next != rgb.g) {
                            haptics(false)
                            apply(rgb.copy(g = next))
                        }
                    },
                )
                Spacer(Modifier.height(scaled(6f)))
                SliderRow(
                    title = "蓝 B",
                    valueLabel = "${rgb.b}",
                    value = rgb.b.toFloat(),
                    steps = CHANNEL_STEPS,
                    valueRange = 0f..255f,
                    modifier = Modifier.curvedItem(),
                    onValueChange = { raw ->
                        val next = raw.roundToInt().coerceIn(0, 255)
                        if (next != rgb.b) {
                            haptics(false)
                            apply(rgb.copy(b = next))
                        }
                    },
                    description = "该页面自动保存",
                )
                Spacer(Modifier.height(scaled(10f)))
                ResetRow(
                    onClick = {
                        haptics(false)
                        rgb = Rgb.fromArgb(ThemeColor.RED.seed)
                        controller.updateSettings {
                            it.copy(themeColor = ThemeColor.RED, customAccent = null)
                        }
                    },
                )
                Spacer(Modifier.height(scaled(16f)))
            }
        }
        WatchScrollIndicator(scroll = scroll, viewportPx = viewport.height.toFloat())
        if (hexEditing) {
            HexColorDialog(
                initialDigits = rgb.digits,
                hapticsEnabled = controller.settings.haptics,
                blurEnabled = controller.settings.blurEnabled,
                onCancel = { hexEditing = false },
                onConfirm = { next ->
                    hexEditing = false
                    apply(next)
                },
            )
        }
    }
}

/** 点击 HEX 行弹出的输入框：4×4 的 0–9 / A–F 键盘，输满 6 位后「完成」才可用 */
@Composable
internal fun HexColorDialog(
    initialDigits: String,
    hapticsEnabled: Boolean,
    blurEnabled: Boolean,
    onCancel: () -> Unit,
    onConfirm: (Rgb) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberKeyHaptics(hapticsEnabled)
    var digits by remember {
        mutableStateOf(initialDigits.filter { it in HEX_DIGITS }.uppercase().take(HEX_LENGTH))
    }
    val parsed = Rgb.parseHex(digits)

    fun press(key: String) {
        if (digits.length >= HEX_LENGTH) return
        haptics(false)
        digits += key
    }

    fun backspace() {
        if (digits.isEmpty()) return
        haptics(false)
        digits = digits.dropLast(1)
    }

    fun confirm() {
        val next = parsed ?: return
        haptics(false)
        onConfirm(next)
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .background(overlayScrim(blurEnabled))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCancel,
                ),
        )
        CalcSurface(
            modifier = Modifier.width(scaled(HEX_PANEL_WIDTH_DU)),
            shape = RoundedCornerShape(scaled(26f)),
            shadowElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(
                    start = scaled(12f),
                    end = scaled(12f),
                    top = scaled(8f),
                    bottom = scaled(10f),
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "取消",
                        modifier = Modifier
                            .clip(RoundedCornerShape(scaled(14f)))
                            .clickable(role = Role.Button, onClickLabel = "取消", onClick = onCancel)
                            .padding(horizontal = scaled(6f), vertical = scaled(2f)),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = scaledSp(15f),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Text(
                        text = "输入 HEX",
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = scaledSp(17f),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                    Text(
                        text = "完成",
                        modifier = Modifier
                            .clip(RoundedCornerShape(scaled(14f)))
                            .background(
                                if (parsed != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                            )
                            .clickable(
                                enabled = parsed != null,
                                role = Role.Button,
                                onClickLabel = "完成",
                                onClick = ::confirm,
                            )
                            .padding(horizontal = scaled(10f), vertical = scaled(2f)),
                        color = if (parsed != null) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontSize = scaledSp(15f),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(scaled(5f)))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(scaled(HEX_FIELD_HEIGHT_DU))
                        .clip(RoundedCornerShape(scaled(12f)))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = scaled(12f)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(scaled(16f))
                            .clip(CircleShape)
                            .background(if (parsed != null) Color(parsed.argb) else Color.Transparent)
                            .border(scaled(1f), MaterialTheme.colorScheme.outline, CircleShape),
                    )
                    Spacer(Modifier.width(scaled(10f)))
                    Text(
                        text = "#" + digits,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = scaledSp(21f),
                        fontWeight = FontWeight.Bold,
                        style = NumTextStyle,
                        maxLines = 1,
                    )
                    if (digits.length < HEX_LENGTH) {
                        Text(
                            text = "_".repeat(HEX_LENGTH - digits.length),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = scaledSp(21f),
                            fontWeight = FontWeight.Bold,
                            style = NumTextStyle,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(scaled(HEX_KEY_GAP_DU)))
                HEX_KEY_ROWS.forEachIndexed { index, row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(scaled(HEX_KEY_GAP_DU))) {
                        row.forEach { key ->
                            HexKey(key = key, onClick = { press(key) })
                        }
                    }
                    if (index != HEX_KEY_ROWS.lastIndex) Spacer(Modifier.height(scaled(HEX_KEY_GAP_DU)))
                }
                Spacer(Modifier.height(scaled(HEX_KEY_GAP_DU)))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(scaled(HEX_KEY_GAP_DU)),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(scaled(HEX_BAR_HEIGHT_DU))
                            .clip(RoundedCornerShape(scaled(14f)))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(role = Role.Button, onClickLabel = "退格", onClick = ::backspace),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = WatchVectorIcons.Backspace,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(scaled(18f)),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1.5f)
                            .height(scaled(HEX_BAR_HEIGHT_DU))
                            .clip(RoundedCornerShape(scaled(14f)))
                            .background(
                                if (parsed != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                            )
                            .clickable(
                                enabled = parsed != null,
                                role = Role.Button,
                                onClickLabel = "完成",
                                onClick = ::confirm,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "完成 ✓",
                            color = if (parsed != null) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontSize = scaledSp(15f),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HexKey(key: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(scaled(HEX_KEY_WIDTH_DU))
            .height(scaled(HEX_KEY_HEIGHT_DU))
            .clip(RoundedCornerShape(scaled(14f)))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(role = Role.Button, onClickLabel = key, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = key,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = scaledSp(19f),
            fontWeight = FontWeight.Bold,
            style = NumTextStyle,
            maxLines = 1,
        )
    }
}

@Composable
private fun ThemePreview(spec: ThemeSpec) {
    Box(
        modifier = Modifier
            .size(scaled(PREVIEW_SIZE_DU))
            .clip(CircleShape)
            .background(Color(spec.accent))
            .border(scaled(1.5f), MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Aa",
            color = Color(spec.onAccent),
            fontSize = scaledSp(30f),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

/** 自定义区的 HEX 读数：显示当前种子色，和下面三条 RGB 滑杆是同一个值；点它可以直接输入 HEX */
@Composable
private fun HexRow(hex: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(percent = 32))
            .clickable(role = Role.Button, onClickLabel = "输入 HEX 颜色", onClick = onClick)
            .padding(horizontal = scaled(18f), vertical = scaled(4f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "HEX",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = scaledSp(23f),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = hex,
            color = MaterialTheme.colorScheme.primary,
            fontSize = scaledSp(21f),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Icon(
            imageVector = WatchVectorIcons.Edit,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(start = scaled(6f))
                .size(scaled(15f)),
        )
    }
}

@Composable
private fun PresetSwatch(preset: ThemeColor, selected: Boolean, onClick: () -> Unit) {
    val presetSpec = preset.spec()
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(scaled(PRESET_SIZE_DU))
            .clip(CircleShape)
            .background(Color(presetSpec.accent))
            .then(
                if (selected) {
                    Modifier.border(scaled(2.5f), Color.White, CircleShape)
                } else {
                    Modifier.border(scaled(1f), MaterialTheme.colorScheme.outlineVariant, CircleShape)
                },
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                role = Role.Button,
                onClickLabel = "${preset.label}色",
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
                Text(
                    text = preset.label,
                    color = Color(presetSpec.onAccent),
                fontSize = scaledSp(15f),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ResetRow(onClick: () -> Unit) {
    Text(
        text = "恢复默认（红）",
        modifier = Modifier
            .fillMaxWidth()
            .curvedItem()
            .clip(RoundedCornerShape(percent = 32))
            .clickable(role = Role.Button, onClickLabel = "恢复默认主题色", onClick = onClick)
            .padding(vertical = scaled(8f), horizontal = scaled(4f)),
        color = MaterialTheme.colorScheme.primary,
        fontSize = scaledSp(17f),
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Start,
        maxLines = 1,
    )
}

/** 9 个预设 → 3 列 × 3 行 */
private const val PRESET_COLUMNS = 3

private const val PRESET_GAP_DU = 14f

private const val PRESET_SIZE_DU = 52f

private const val PREVIEW_SIZE_DU = 68f

/** 0..255 的每个整数一个刻度：Wear Slider 的 values = steps + 2 → 256 个值 */
private const val CHANNEL_STEPS = 254

// HEX 输入弹窗：面板 214du 宽、内容 190du，4 列键 → 键宽 (190 - 3×5) / 4 = 43.75du
private const val HEX_PANEL_WIDTH_DU = 214f

private const val HEX_LENGTH = 6

private const val HEX_KEY_WIDTH_DU = 43.75f

private const val HEX_KEY_HEIGHT_DU = 34f

private const val HEX_KEY_GAP_DU = 5f

private const val HEX_FIELD_HEIGHT_DU = 38f

private const val HEX_BAR_HEIGHT_DU = 28f

private val HEX_KEY_ROWS = listOf(
    listOf("0", "1", "2", "3"),
    listOf("4", "5", "6", "7"),
    listOf("8", "9", "A", "B"),
    listOf("C", "D", "E", "F"),
)

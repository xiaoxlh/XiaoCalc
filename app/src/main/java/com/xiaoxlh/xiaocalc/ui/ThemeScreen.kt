package com.xiaoxlh.xiaocalc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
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
import com.xiaoxlh.xiaocalc.adaptive.LocalWatchMetrics
import com.xiaoxlh.xiaocalc.adaptive.scaled
import com.xiaoxlh.xiaocalc.adaptive.scaledSp
import com.xiaoxlh.xiaocalc.calc.CalculatorState
import com.xiaoxlh.xiaocalc.calc.Hsl
import com.xiaoxlh.xiaocalc.calc.ThemeColor
import com.xiaoxlh.xiaocalc.calc.ThemeSpec
import com.xiaoxlh.xiaocalc.calc.argbOf
import com.xiaoxlh.xiaocalc.calc.hslOf
import com.xiaoxlh.xiaocalc.calc.themeSpec
import com.xiaoxlh.xiaocalc.ui.components.ClockText
import com.xiaoxlh.xiaocalc.ui.components.PageTitle
import com.xiaoxlh.xiaocalc.ui.components.RotaryScrollHandler
import com.xiaoxlh.xiaocalc.ui.components.SectionLabel
import com.xiaoxlh.xiaocalc.ui.components.SliderRow
import com.xiaoxlh.xiaocalc.ui.components.WatchHeader
import com.xiaoxlh.xiaocalc.ui.components.WatchIconButton
import com.xiaoxlh.xiaocalc.ui.components.WatchIcons
import com.xiaoxlh.xiaocalc.ui.components.WatchScrollIndicator
import com.xiaoxlh.xiaocalc.ui.components.WatchScrollPage
import com.xiaoxlh.xiaocalc.ui.components.rememberKeyHaptics
import kotlin.math.roundToInt

@Composable
fun ThemeScreen(
    controller: CalculatorState,
    time: String,
    onNavigate: (AppPage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val layout = LocalWatchMetrics.current.layout
    val haptics = rememberKeyHaptics(controller.settings.haptics)
    val scroll = rememberScrollState()
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val settings = controller.settings
    val spec = settings.themeSpec()
    var hsl by remember { mutableStateOf(hslOf(spec.accent)) }

    fun apply(next: Hsl) {
        hsl = next
        controller.updateSettings { it.copy(customAccent = argbOf(next)) }
    }

    Box(modifier.fillMaxSize()) {
        RotaryScrollHandler(AppPage.THEME, scroll)
        WatchScrollPage(
            layout = layout,
            scroll = scroll,
            modifier = Modifier.fillMaxSize(),
            leading = {
                Box(Modifier.offset(x = scaled(-16f), y = scaled(20f))) {
                    WatchIconButton(
                        onClick = {
                            haptics(false)
                            onNavigate(AppPage.SETTINGS)
                        },
                        icon = WatchIcons.Back,
                        contentDescription = "返回",
                        tint = MaterialTheme.colorScheme.onSurface,
                        pill = true,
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
                                    hsl = hslOf(preset.accent)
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
                SliderRow(
                    title = "色相",
                    valueLabel = "${hsl.h.roundToInt()}°",
                    value = hsl.h,
                    steps = HUE_STEPS,
                    valueRange = 0f..360f,
                    onValueChange = { raw ->
                        if (raw.roundToInt() != hsl.h.roundToInt()) {
                            haptics(false)
                            apply(hsl.copy(h = raw))
                        }
                    },
                )
                Spacer(Modifier.height(scaled(6f)))
                SliderRow(
                    title = "饱和度",
                    valueLabel = "${(hsl.s * 100).roundToInt()}%",
                    value = hsl.s,
                    steps = SATURATION_STEPS,
                    valueRange = 0.3f..1f,
                    onValueChange = { raw ->
                        if ((raw * 100).roundToInt() != (hsl.s * 100).roundToInt()) {
                            haptics(false)
                            apply(hsl.copy(s = raw))
                        }
                    },
                )
                Spacer(Modifier.height(scaled(6f)))
                SliderRow(
                    title = "明度",
                    valueLabel = "${(hsl.l * 100).roundToInt()}%",
                    value = hsl.l,
                    steps = LIGHTNESS_STEPS,
                    valueRange = 0.45f..0.8f,
                    onValueChange = { raw ->
                        if ((raw * 100).roundToInt() != (hsl.l * 100).roundToInt()) {
                            haptics(false)
                            apply(hsl.copy(l = raw))
                        }
                    },
                    description = "拖动滑杆即时生效，结果会记住",
                )
                Spacer(Modifier.height(scaled(10f)))
                ResetRow(
                    onClick = {
                        haptics(false)
                        hsl = hslOf(ThemeColor.RED.accent)
                        controller.updateSettings {
                            it.copy(themeColor = ThemeColor.RED, customAccent = null)
                        }
                    },
                )
                Spacer(Modifier.height(scaled(16f)))
            }
        }
        WatchScrollIndicator(scroll = scroll, viewportPx = viewport.height.toFloat())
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

@Composable
private fun PresetSwatch(preset: ThemeColor, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(scaled(PRESET_SIZE_DU))
            .clip(CircleShape)
            .background(Color(preset.accent))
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
                color = Color(preset.onAccent),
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

private const val PRESET_COLUMNS = 4

private const val PRESET_GAP_DU = 12f

private const val PRESET_SIZE_DU = 44f

private const val PREVIEW_SIZE_DU = 68f

private const val HUE_STEPS = 71

private const val SATURATION_STEPS = 13

private const val LIGHTNESS_STEPS = 13

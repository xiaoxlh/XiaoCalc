package com.xiaoxlh.xiaocalc.design

import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.ColorScheme
import com.xiaoxlh.xiaocalc.calc.ThemeSpec
import kotlin.math.pow

/** Primary/secondary/tertiary all derive from the theme accent; only lightness separates them. */
fun colorSchemeFor(theme: ThemeSpec): ColorScheme = ColorScheme().copy(
    primary = Color(theme.accent),
    onPrimary = Color(theme.onAccent),
    primaryContainer = Color(theme.container),
    onPrimaryContainer = Color(theme.onContainer),
    primaryDim = Color(theme.container),

    secondary = Color(theme.accent),
    onSecondary = Color(theme.onAccent),
    secondaryContainer = Color(theme.container),
    onSecondaryContainer = Color(theme.onContainer),
    secondaryDim = Color(theme.container),

    tertiary = Color(theme.onContainer),
    onTertiary = Color(theme.container),
    tertiaryContainer = Color(theme.container),
    onTertiaryContainer = Color(0xFFC4E7FF),
    tertiaryDim = Color(0xFF004C69),

    background = Color.Black,
    onBackground = Color.White,
    surfaceContainerLow = Color(0xFF121212),
    surfaceContainer = Color(0xFF1B1B1B),
    surfaceContainerHigh = Color(0xFF252525),
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFB9B9B9),

    outline = Color(0xFF5C5C5C),
    outlineVariant = Color(0xFF333333),

    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFFFDAD6),
    errorDim = Color(0xFF8C1D18),
)

/**
 * Wear M3 的 [ColorScheme] 没有 phone M3 的 surfaceContainerHighest / scrim 槽位。
 * 这两个值在 XiaoCalc 的调色板里不随主题色变化，直接按本站色板补齐。
 */
val ColorScheme.surfaceContainerHighest: Color get() = Color(0xFF303030)
val ColorScheme.scrim: Color get() = Color(0xCC000000)

/**
 * 运算符键专用配色。
 *
 * M3 的 secondaryContainer 压在 20% 明度，放在纯黑背景上偏暗（对比度只有 1.6–2.6:1），
 * 这里把容器色向强调色抬一档（最多 [OPERATOR_LIFT]），保留色相、在黑底上更明确；
 * 抬亮会压缩文字的对比度，所以必要时把文字换成白色，仍不足则减小抬升量，保证 ≥ 4.5:1。
 */
private const val OPERATOR_LIFT = 0.28f
private const val OPERATOR_MIN_CONTRAST = 4.5

private fun mixColor(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = a.alpha + (b.alpha - a.alpha) * t,
)

private fun channelLuminance(raw: Float): Double {
    val v = raw.toDouble()
    return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
}

fun relativeLuminance(color: Color): Double =
    0.2126 * channelLuminance(color.red) + 0.7152 * channelLuminance(color.green) + 0.0722 * channelLuminance(color.blue)

fun contrastRatio(a: Color, b: Color): Double {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    val hi = maxOf(la, lb)
    val lo = minOf(la, lb)
    return (hi + 0.05) / (lo + 0.05)
}

private fun readableOn(background: Color, preferred: Color): Boolean =
    contrastRatio(preferred, background) >= OPERATOR_MIN_CONTRAST ||
        contrastRatio(Color.White, background) >= OPERATOR_MIN_CONTRAST

/** 在文字仍可读的前提下，把容器色向强调色尽量抬高（不超过 [OPERATOR_LIFT]）。 */
private fun lifted(container: Color, accent: Color, text: Color): Color {
    val full = mixColor(container, accent, OPERATOR_LIFT)
    if (readableOn(full, text)) return full
    var low = 0f
    var high = OPERATOR_LIFT
    repeat(12) {
        val mid = (low + high) / 2f
        if (readableOn(mixColor(container, accent, mid), text)) low = mid else high = mid
    }
    return mixColor(container, accent, low)
}

/** 运算符键的底：比主题容器色亮一档，色相仍来自主题。 */
val ColorScheme.operatorContainer: Color
    get() = lifted(secondaryContainer, primary, onSecondaryContainer)

/** 运算符键上的文字：原 onContainer 仍够清晰就沿用，否则改用白色。 */
val ColorScheme.onOperator: Color
    get() {
        val bg = operatorContainer
        return if (contrastRatio(onSecondaryContainer, bg) >= OPERATOR_MIN_CONTRAST) {
            onSecondaryContainer
        } else {
            Color.White
        }
    }

val CurvePalette: List<Color> = listOf(
    Color(0xFF4FC3F7),
    Color(0xFF9CCC65),
    Color(0xFFFFD54F),
    Color(0xFFBA68C8),
    Color(0xFF4DD0E1),
    Color(0xFFFF8A65),
    Color(0xFFF06292),
    Color(0xFFB0BEC5),
)

fun curveColors(primary: Color): List<Color> = buildList {
    add(primary)
    addAll(CurvePalette)
}

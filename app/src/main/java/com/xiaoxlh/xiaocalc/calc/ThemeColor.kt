package com.xiaoxlh.xiaocalc.calc

import androidx.compose.runtime.Immutable

/** 一套主题配色：强调色、其上的文字色、容器色、容器上的文字色 */
@Immutable
data class ThemeSpec(
    val accent: Long,
    val onAccent: Long,
    val container: Long,
    val onContainer: Long,
) {
    val label: String get() = "#" + (accent and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')
}

enum class ThemeColor(
    val label: String,
    val accent: Long,
    val onAccent: Long,
    val accentContainer: Long,
    val onAccentContainer: Long,
) {
    RED("红", 0xFFFF5454, 0xFFFFFFFF, 0xFF6B1D1D, 0xFFFFB4B4),
    ORANGE("橙", 0xFFFF9E45, 0xFF3A1B00, 0xFF6B3200, 0xFFFFD8B0),
    AMBER("琥珀", 0xFFFFC53D, 0xFF3A2A00, 0xFF6B4A00, 0xFFFFE9A8),
    GREEN("绿", 0xFF4ADE80, 0xFF04331A, 0xFF12532F, 0xFFA7F3C8),
    CYAN("青", 0xFF38D9E8, 0xFF05343B, 0xFF0C4A52, 0xFFA5EEF7),
    BLUE("蓝", 0xFF5AA9FF, 0xFF04203F, 0xFF123A66, 0xFFBBD9FF),
    PURPLE("紫", 0xFFA78BFA, 0xFF1E0F45, 0xFF35226B, 0xFFDDD0FF),
    PINK("粉", 0xFFF472B6, 0xFF3F0A22, 0xFF5C1B3A, 0xFFFBCFE8),
    ;

    fun next(): ThemeColor = entries[(ordinal + 1) % entries.size]

    fun spec(): ThemeSpec = ThemeSpec(accent, onAccent, accentContainer, onAccentContainer)

    companion object {
        fun fromName(name: String?): ThemeColor =
            entries.firstOrNull { it.name == name } ?: RED
    }
}

/** 色相 0..360、饱和度 0..1、明度 0..1 */
@Immutable
data class Hsl(val h: Float, val s: Float, val l: Float)

fun hslOf(argb: Long): Hsl {
    val r = ((argb shr 16) and 0xFF).toFloat() / 255f
    val g = ((argb shr 8) and 0xFF).toFloat() / 255f
    val b = (argb and 0xFF).toFloat() / 255f
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val lightness = (max + min) / 2f
    if (delta < 1e-4f) return Hsl(0f, 0f, lightness)
    val saturation = if (lightness > 0.5f) {
        delta / (2f - max - min)
    } else {
        delta / (max + min)
    }
    val hue = when (max) {
        r -> 60f * (((g - b) / delta) % 6f)
        g -> 60f * ((b - r) / delta + 2f)
        else -> 60f * ((r - g) / delta + 4f)
    }
    return Hsl(((hue % 360f) + 360f) % 360f, saturation.coerceIn(0f, 1f), lightness)
}

fun argbOf(hsl: Hsl): Long {
    val h = ((hsl.h % 360f) + 360f) % 360f
    val s = hsl.s.coerceIn(0f, 1f)
    val l = hsl.l.coerceIn(0f, 1f)
    val c = (1f - kotlin.math.abs(2f * l - 1f)) * s
    val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    fun channel(value: Float): Long = ((value + m) * 255f).toLong().coerceIn(0L, 255L)
    return 0xFF000000L or (channel(r1) shl 16) or (channel(g1) shl 8) or channel(b1)
}

private fun relativeLuminance(argb: Long): Double {
    fun channel(shift: Int): Double {
        val raw = ((argb shr shift) and 0xFF).toDouble() / 255.0
        return if (raw <= 0.03928) raw / 12.92 else Math.pow((raw + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
}

/**
 * 自定义强调色推导出的完整配色。
 *
 * 容器压到 24% 明度、容器文字抬到 80%，与预设主题保持同样的"深底浅字"层次；
 * 强调色本身偏亮时改用深色文字，保证按钮上的字看得清。
 */
fun customThemeSpec(accent: Long): ThemeSpec {
    val hsl = hslOf(accent)
    val saturation = hsl.s.coerceAtLeast(0.35f)
    val container = argbOf(Hsl(hsl.h, saturation, 0.20f))
    val onContainer = argbOf(Hsl(hsl.h, (saturation * 0.75f).coerceIn(0.3f, 1f), 0.84f))
    val onAccent = if (relativeLuminance(accent) > 0.28) 0xFF201A0AL else 0xFFFFFFFF
    return ThemeSpec(accent, onAccent, container, onContainer)
}

/** 主题页三个滑杆的缺省值：选一个好看的中间色 */
val DefaultCustomHsl: Hsl = Hsl(h = 210f, s = 0.85f, l = 0.62f)

fun CalcSettings.themeSpec(): ThemeSpec =
    customAccent?.let(::customThemeSpec) ?: themeColor.spec()

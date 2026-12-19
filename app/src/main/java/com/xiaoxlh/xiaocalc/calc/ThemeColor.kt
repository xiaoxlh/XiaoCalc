package com.xiaoxlh.xiaocalc.calc

import androidx.compose.runtime.Immutable
import me.tatarka.google.material.hct.Hct
import me.tatarka.google.material.scheme.SchemeTonalSpot

/**
 * 一套主题配色。
 *
 * 全部由种子色 [seed] 交给 Material Color Utilities 的深色 TonalSpot scheme 生成：
 * - [accent] / [onAccent] = primary / onPrimary（强调填充上的文字）
 * - [container] / [onContainer] = primaryContainer / onPrimaryContainer
 * - [secondary]… / [tertiary]… 用来填满 Wear M3 的 ColorScheme 对应槽位
 *
 * 中性色（背景、表面、描边）不在这里：XiaoCalc 固定用纯黑灰阶，见 `design/Color.kt`。
 */
@Immutable
data class ThemeSpec(
    val seed: Long,
    val accent: Long,
    val onAccent: Long,
    val container: Long,
    val onContainer: Long,
    val secondary: Long,
    val onSecondary: Long,
    val secondaryContainer: Long,
    val onSecondaryContainer: Long,
    val tertiary: Long,
    val onTertiary: Long,
    val tertiaryContainer: Long,
    val onTertiaryContainer: Long,
) {
    val label: String get() = Rgb.fromArgb(seed).hex
}

/** RGB 三个通道，主题页的自定义滑杆直接改它；[argb] 就是新的种子色 */
@Immutable
data class Rgb(val r: Int, val g: Int, val b: Int) {
    val argb: Long get() = 0xFF000000L or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()

    val hex: String
        get() = "#" + r.toString(16).uppercase().padStart(2, '0') +
            g.toString(16).uppercase().padStart(2, '0') +
            b.toString(16).uppercase().padStart(2, '0')

    /** 不带 "#" 的 6 位 HEX，HEX 输入框里编辑的就是它 */
    val digits: String get() = hex.substring(1)

    companion object {
        fun fromArgb(argb: Long): Rgb = Rgb(
            r = ((argb shr 16) and 0xFF).toInt(),
            g = ((argb shr 8) and 0xFF).toInt(),
            b = (argb and 0xFF).toInt(),
        )

        /** 解析 6 位 HEX（可带 "#"）；长度不对或含非十六进制字符时返回 null */
        fun parseHex(text: String): Rgb? {
            val clean = text.trim().removePrefix("#").uppercase()
            if (clean.length != 6 || clean.any { it !in HEX_DIGITS }) return null
            val value = clean.toLong(16)
            return Rgb(
                r = ((value shr 16) and 0xFF).toInt(),
                g = ((value shr 8) and 0xFF).toInt(),
                b = (value and 0xFF).toInt(),
            )
        }
    }
}

/** HEX 输入框可用的字符（大写） */
val HEX_DIGITS = "0123456789ABCDEF"

private const val SPEC_CACHE_LIMIT = 64

/** 拖动 RGB 滑杆时会连续产生很多 seed，缓存住最近算过的，避免每帧重建 scheme */
private val specCache = HashMap<Long, ThemeSpec>()

/**
 * 按种子色生成一套配色。
 *
 * 用 Material 官方 TonalSpot（默认的 "tonal spot" 方案）：primary 取 tone 80、onPrimary 取 tone 20、
 * primaryContainer 取 tone 30、onPrimaryContainer 取 tone 90；secondary 同色相降 chroma 到 16，
 * tertiary 色相偏移 +60°、chroma 24。这样所有 "强调色 ↔ 其上文字" 的对比度由 Material 保证。
 */
fun themeSpecFor(seed: Long): ThemeSpec {
    val normalized = (seed and 0xFFFFFFL) or 0xFF000000L
    synchronized(specCache) { specCache[normalized] }?.let { return it }
    val built = buildThemeSpec(normalized)
    synchronized(specCache) {
        if (specCache.size >= SPEC_CACHE_LIMIT) specCache.clear()
        specCache[normalized] = built
    }
    return built
}

private fun buildThemeSpec(seed: Long): ThemeSpec {
    val scheme = SchemeTonalSpot(Hct.fromInt(seed.toInt()), true, 0.0)
    return ThemeSpec(
        seed = seed,
        accent = scheme.primary.argbLong(),
        onAccent = scheme.onPrimary.argbLong(),
        container = scheme.primaryContainer.argbLong(),
        onContainer = scheme.onPrimaryContainer.argbLong(),
        secondary = scheme.secondary.argbLong(),
        onSecondary = scheme.onSecondary.argbLong(),
        secondaryContainer = scheme.secondaryContainer.argbLong(),
        onSecondaryContainer = scheme.onSecondaryContainer.argbLong(),
        tertiary = scheme.tertiary.argbLong(),
        onTertiary = scheme.onTertiary.argbLong(),
        tertiaryContainer = scheme.tertiaryContainer.argbLong(),
        onTertiaryContainer = scheme.onTertiaryContainer.argbLong(),
    )
}

private fun Int.argbLong(): Long = toLong() and 0xFFFFFFFFL

/**
 * 改版前的「手调红」：整套槽位按改成 Material 生成之前的样子原样保留，
 * 给默认的 [ThemeColor.RED] 用——强调色就是 #FF5454（白字），容器 #6B1D1D，容器上的字 #FFB4B4。
 * 不参与 [themeSpecFor] 生成，所以它和 CORAL（同种子 #FF5454、Material 生成）是两套不同的红。
 */
private val LEGACY_RED = ThemeSpec(
    seed = 0xFFFF5454,
    accent = 0xFFFF5454,
    onAccent = 0xFFFFFFFF,
    container = 0xFF6B1D1D,
    onContainer = 0xFFFFB4B4,
    secondary = 0xFFFF5454,
    onSecondary = 0xFFFFFFFF,
    secondaryContainer = 0xFF6B1D1D,
    onSecondaryContainer = 0xFFFFB4B4,
    tertiary = 0xFFFFB4B4,
    onTertiary = 0xFF6B1D1D,
    tertiaryContainer = 0xFF6B1D1D,
    onTertiaryContainer = 0xFFC4E7FF,
)

/**
 * 预设主题。
 *
 * - [RED] 是原版手调红，整套颜色写死在 [LEGACY_RED] 里，保留老用户熟悉的那个红；
 * - 其余预设存的是**种子色**，实际配色由 [themeSpecFor] 生成：比如 CORAL 的种子也是 #FF5454，
 *   生成的 primary 是柔和的 #FFB3AE（Material TonalSpot）。
 */
enum class ThemeColor(val label: String, val seed: Long, private val fixed: ThemeSpec? = null) {
    RED("红", 0xFFFF5454, LEGACY_RED),
    CORAL("珊瑚", 0xFFFF5454),
    ORANGE("橙", 0xFFFF9E45),
    AMBER("琥珀", 0xFFFFC53D),
    GREEN("绿", 0xFF4ADE80),
    CYAN("青", 0xFF38D9E8),
    BLUE("蓝", 0xFF5AA9FF),
    PURPLE("紫", 0xFFA78BFA),
    PINK("粉", 0xFFF472B6),
    ;

    private val generated: ThemeSpec by lazy { fixed ?: themeSpecFor(seed) }

    /** 原版手调色（不走 Material 生成）；预设里只有 [RED] 是 */
    val isHandTuned: Boolean get() = fixed != null

    fun next(): ThemeColor = entries[(ordinal + 1) % entries.size]

    fun spec(): ThemeSpec = generated

    companion object {
        fun fromName(name: String?): ThemeColor =
            entries.firstOrNull { it.name == name } ?: RED
    }
}

fun CalcSettings.themeSpec(): ThemeSpec =
    customAccent?.let(::themeSpecFor) ?: themeColor.spec()

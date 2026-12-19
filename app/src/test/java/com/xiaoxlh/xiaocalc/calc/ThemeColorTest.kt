package com.xiaoxlh.xiaocalc.calc

import androidx.compose.ui.graphics.Color
import com.xiaoxlh.xiaocalc.design.colorSchemeFor
import com.xiaoxlh.xiaocalc.design.contrastRatio
import com.xiaoxlh.xiaocalc.design.onOperator
import com.xiaoxlh.xiaocalc.design.operatorContainer
import com.xiaoxlh.xiaocalc.design.relativeLuminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class ThemeColorTest {
    private fun luminance(argb: Long): Double {
        fun channel(shift: Int): Double {
            val raw = ((argb shr shift) and 0xFF).toDouble() / 255.0
            return if (raw <= 0.03928) raw / 12.92 else ((raw + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    private fun contrast(a: Long, b: Long): Double {
        val la = luminance(a)
        val lb = luminance(b)
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return (lighter + 0.05) / (darker + 0.05)
    }

    @Test
    fun `默认主题与旧版配色逐值相同`() {
        val legacy = ThemeColor.RED
        assertEquals("强调填充", 0xFFFF5454, legacy.accent)
        assertEquals("强调填充上的文字", 0xFFFFFFFF, legacy.onAccent)
        assertEquals("运算符键容器", 0xFF6B1D1D, legacy.accentContainer)
        assertEquals("运算符键文字", 0xFFFFB4B4, legacy.onAccentContainer)
    }

    @Test
    fun `强调填充上的文字都有足够对比度`() {
        for (theme in ThemeColor.entries) {
            val ratio = contrast(theme.accent, theme.onAccent)
            assertTrue(
                "${theme.label}：${theme.accent.toString(16)} 上的文字对比度只有" +
                    " ${"%.2f".format(ratio)}:1，低于 3:1",
                ratio >= 3.0,
            )
        }
    }

    @Test
    fun `运算符键的底色与文字对比度不低于四点五`() {
        for (theme in ThemeColor.entries) {
            val ratio = contrast(theme.accentContainer, theme.onAccentContainer)
            assertTrue(
                "${theme.label}：容器 ${theme.accentContainer.toString(16)} 上的文字对比度只有" +
                    " ${"%.2f".format(ratio)}:1，低于 4.5:1",
                ratio >= 4.5,
            )
        }
    }

    @Test
    fun `运算符键提亮一档后仍然可读且比原容器色更亮`() {
        val specs = ThemeColor.entries.map { it.spec() } +
            (0 until 360 step 15).map { customThemeSpec(argbOf(Hsl(it.toFloat(), 0.85f, 0.62f))) }
        for (spec in specs) {
            val scheme = colorSchemeFor(spec)
            val bg = scheme.operatorContainer
            val fg = scheme.onOperator
            val ratio = contrastRatio(fg, bg)
            assertTrue(
                "${spec.label}：运算符键文字对比度 ${"%.2f".format(ratio)}:1，低于 4.5:1",
                ratio >= 4.5,
            )
            assertTrue(
                "${spec.label}：提亮后的运算符底应当比主题容器更亮",
                relativeLuminance(bg) > relativeLuminance(Color(spec.container)),
            )
            assertTrue(
                "${spec.label}：运算符底仍应比强调色暗，不能抢过「=」",
                relativeLuminance(bg) < relativeLuminance(Color(spec.accent)),
            )
        }
    }

    @Test
    fun `循环切换会遍历全部主题并回到起点`() {
        var theme = ThemeColor.RED
        val seen = mutableListOf(theme)
        repeat(ThemeColor.entries.size - 1) {
            theme = theme.next()
            seen += theme
        }
        assertEquals("循环应当不重复地覆盖全部主题", ThemeColor.entries.size, seen.distinct().size)
        assertEquals("再切一次应当回到起点", ThemeColor.RED, theme.next())
    }

    @Test
    fun `按名字解析未知值会回落到默认`() {
        assertEquals(ThemeColor.RED, ThemeColor.fromName(null))
        assertEquals(ThemeColor.RED, ThemeColor.fromName("NOT_A_THEME"))
        assertEquals(ThemeColor.GREEN, ThemeColor.fromName("GREEN"))
    }

    @Test
    fun `设置里改了主题会持久化`() {
        val store = InMemorySettingsStore()
        val state = CalculatorState(store, InMemoryHistoryStore())
        assertEquals(ThemeColor.RED, state.settings.themeColor)
        state.updateSettings { it.copy(themeColor = ThemeColor.PURPLE) }
        assertEquals(ThemeColor.PURPLE, store.load().themeColor)
        val reloaded = CalculatorState(store, InMemoryHistoryStore())
        assertEquals(ThemeColor.PURPLE, reloaded.settings.themeColor)
    }

    @Test
    fun `自定义强调色自己推导出可读的前景与容器`() {
        for (hue in 0 until 360 step 15) {
            val accent = argbOf(Hsl(hue.toFloat(), 0.85f, 0.62f))
            val spec = customThemeSpec(accent)
            assertEquals("强调色本身不该被改写", accent, spec.accent)
            val onAccent = contrast(spec.accent, spec.onAccent)
            assertTrue(
                "色相 $hue：强调色上的文字对比度只有 ${"%.2f".format(onAccent)}:1",
                onAccent >= 3.0,
            )
            val onContainer = contrast(spec.container, spec.onContainer)
            assertTrue(
                "色相 $hue：容器上的文字对比度只有 ${"%.2f".format(onContainer)}:1",
                onContainer >= 4.5,
            )
            assertTrue("色相 $hue：容器应当比强调色暗", relativeLum(spec.container) < relativeLum(spec.accent))
        }
    }

    @Test
    fun `HSL 往返转换不丢失色相`() {
        for (hue in 0 until 360 step 20) {
            val back = hslOf(argbOf(Hsl(hue.toFloat(), 0.9f, 0.6f)))
            val diff = kotlin.math.abs(back.h - hue).let { minOf(it, 360f - it) }
            assertTrue("色相 $hue 往返后变成 ${back.h}", diff <= 2f)
        }
    }

    @Test
    fun `选了自定义色就压过预设主题`() {
        val custom = argbOf(Hsl(140f, 0.9f, 0.6f))
        val settings = CalcSettings(themeColor = ThemeColor.BLUE, customAccent = custom)
        assertEquals("应当用自定义色", custom, settings.themeSpec().accent)
        assertEquals(
            "清空自定义色后回到预设主题",
            ThemeColor.BLUE.accent,
            settings.copy(customAccent = null).themeSpec().accent,
        )
    }

    @Test
    fun `自定义色会随设置一起持久化`() {
        val store = InMemorySettingsStore()
        val state = CalculatorState(store, InMemoryHistoryStore())
        val custom = argbOf(Hsl(300f, 0.8f, 0.65f))
        state.updateSettings { it.copy(customAccent = custom) }
        assertEquals(custom, store.load().customAccent)
        assertEquals(custom, CalculatorState(store, InMemoryHistoryStore()).settings.themeSpec().accent)
    }

    private fun relativeLum(argb: Long): Double = luminance(argb)
}

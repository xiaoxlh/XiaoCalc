package com.xiaoxlh.xiaocalc.calc

import androidx.compose.ui.graphics.Color
import com.xiaoxlh.xiaocalc.design.colorSchemeFor
import com.xiaoxlh.xiaocalc.design.contrastRatio
import com.xiaoxlh.xiaocalc.design.onOperator
import com.xiaoxlh.xiaocalc.design.operatorContainer
import com.xiaoxlh.xiaocalc.design.relativeLuminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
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

    /** 一批有代表性的种子色：饱和 / 灰 / 黑白都覆盖到 */
    private fun gridSeeds(): List<Long> = buildList {
        for (r in 0..255 step 51) {
            for (g in 0..255 step 51) {
                for (b in 0..255 step 51) add(0xFF000000L or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong())
            }
        }
    }

    @Test
    fun `默认的 RED 保留原版手调红`() {
        val red = ThemeColor.RED.spec()
        assertTrue("RED 是原版手调色，不走 Material 生成", ThemeColor.RED.isHandTuned)
        assertEquals("强调色就是原来的 #FF5454", 0xFFFF5454, red.accent)
        assertEquals("强调色上的白字", 0xFFFFFFFF, red.onAccent)
        assertEquals("原来的容器色", 0xFF6B1D1D, red.container)
        assertEquals("原来的容器上的字", 0xFFFFB4B4, red.onContainer)
        assertEquals("secondary 沿用原映射", red.accent, red.secondary)
        assertEquals("secondaryContainer 沿用原映射", red.container, red.secondaryContainer)
        assertEquals("tertiary 沿用旧 colorScheme 映射", red.onContainer, red.tertiary)
        assertEquals("onTertiary 沿用旧映射", red.container, red.onTertiary)
        assertEquals("onTertiaryContainer 沿用旧映射", 0xFFC4E7FF, red.onTertiaryContainer)
        assertEquals("种子色仍按强调色记", 0xFFFF5454, red.seed)
    }

    @Test
    fun `除原版红外其余预设由 Material TonalSpot 生成`() {
        assertTrue("CORAL 不是手调色", !ThemeColor.CORAL.isHandTuned)
        val coral = ThemeColor.CORAL.spec()
        assertEquals("种子色 #FF5454", 0xFFFF5454, coral.seed)
        assertEquals("primary = tone 80", 0xFFFFB3AE, coral.accent)
        assertEquals("onPrimary = tone 20", 0xFF571D1C, coral.onAccent)
        assertEquals("primaryContainer = tone 30", 0xFF733331, coral.container)
        assertEquals("onPrimaryContainer = tone 90", 0xFFFFDAD7, coral.onContainer)
        assertEquals("secondary 同色相降 chroma", 0xFFE7BDB9, coral.secondary)
        assertEquals("secondaryContainer", 0xFF5D3F3D, coral.secondaryContainer)
        assertEquals("tertiary 色相 +60°", 0xFFE2C28C, coral.tertiary)
        // 同一个种子：手调红和生成红是两套不同的红
        assertNotEquals(ThemeColor.RED.spec().accent, coral.accent)
    }

    @Test
    fun `强调填充上的文字都有足够对比度`() {
        for (theme in ThemeColor.entries) {
            // 原版红是改版前的手调色（白字配 #FF5454，约 3.2:1），原样保留，不纳入 4.5:1 断言
            if (theme.isHandTuned) continue
            val spec = theme.spec()
            val ratio = contrast(spec.accent, spec.onAccent)
            assertTrue(
                "${theme.label}：${spec.accent.toString(16)} 上的文字对比度只有" +
                    " ${"%.2f".format(ratio)}:1，低于 4.5:1",
                ratio >= 4.5,
            )
        }
    }

    @Test
    fun `容器上的文字对比度不低于四点五`() {
        for (theme in ThemeColor.entries) {
            val spec = theme.spec()
            val ratio = contrast(spec.container, spec.onContainer)
            assertTrue(
                "${theme.label}：容器 ${spec.container.toString(16)} 上的文字对比度只有" +
                    " ${"%.2f".format(ratio)}:1，低于 4.5:1",
                ratio >= 4.5,
            )
        }
    }

    @Test
    fun `生成的预设不再把种子色直接当强调色`() {
        // 原版红是唯一的手调预设；其余预设的种子只用于生成，实际 primary 由算法算
        assertEquals(listOf(ThemeColor.RED), ThemeColor.entries.filter { it.isHandTuned })
        assertEquals(9, ThemeColor.entries.size)
        for (theme in ThemeColor.entries.filterNot { it.isHandTuned }) {
            assertNotEquals("${theme.label} 的种子不该直接当强调色", theme.seed, theme.spec().accent)
        }
    }

    @Test
    fun `用户拉 RGB 得到的任意种子色也能生成可读且成套的配色`() {
        for (seed in gridSeeds()) {
            val spec = themeSpecFor(seed)
            assertEquals("种子色不该被改写", seed, spec.seed)
            val onAccent = contrast(spec.accent, spec.onAccent)
            assertTrue(
                "种子 ${Rgb.fromArgb(seed).hex}：强调色上的文字对比度只有 ${"%.2f".format(onAccent)}:1",
                onAccent >= 4.5,
            )
            val onContainer = contrast(spec.container, spec.onContainer)
            assertTrue(
                "种子 ${Rgb.fromArgb(seed).hex}：容器上的文字对比度只有 ${"%.2f".format(onContainer)}:1",
                onContainer >= 4.5,
            )
            assertTrue(
                "种子 ${Rgb.fromArgb(seed).hex}：容器应当比强调色暗",
                relativeLum(spec.container) < relativeLum(spec.accent),
            )
            // secondary / tertiary 也要成套（同一 seed 的结果稳定可复现）
            assertEquals(spec, themeSpecFor(seed))
        }
    }

    @Test
    fun `运算符键提亮一档后仍然可读且比原容器色更亮`() {
        val specs = ThemeColor.entries.map { it.spec() } +
            gridSeeds().map { themeSpecFor(it) }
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
    fun `RGB 与 ARGB 互转并给出 HEX`() {
        val rgb = Rgb(10, 27, 44)
        assertEquals(0xFF0A1B2CL, rgb.argb)
        assertEquals("#0A1B2C", rgb.hex)
        assertEquals(rgb, Rgb.fromArgb(rgb.argb))
        assertEquals("#FF5454", Rgb.fromArgb(0xFFFF5454).hex)
        assertEquals(Rgb(255, 84, 84), Rgb.fromArgb(0xFFFF5454))
    }

    @Test
    fun `HEX 输入能解析六位十六进制并拒绝残缺输入`() {
        val green = Rgb(46, 125, 50)
        assertEquals("2E7D32", green.digits)
        assertEquals(green, Rgb.parseHex("2E7D32"))
        assertEquals(green, Rgb.parseHex("#2e7d32"))
        assertEquals(green, Rgb.parseHex(" #2E7D32 "))
        assertNull("少于 6 位不能确认", Rgb.parseHex("2E7D3"))
        assertNull("多于 6 位", Rgb.parseHex("2E7D320"))
        assertNull("非法字符", Rgb.parseHex("2E7D3G"))
        assertNull("空输入", Rgb.parseHex(""))
        // 输入后的种子照样生成整套可读配色
        val spec = themeSpecFor(Rgb.parseHex("2E7D32")!!.argb)
        assertEquals("#2E7D32", spec.label)
        assertTrue(contrast(spec.accent, spec.onAccent) >= 4.5)
    }

    @Test
    fun `选了自定义色就压过预设主题`() {
        val custom = 0xFFFF8C00L
        val settings = CalcSettings(themeColor = ThemeColor.BLUE, customAccent = custom)
        assertEquals("应当用自定义色生成的强调色", themeSpecFor(custom).accent, settings.themeSpec().accent)
        assertEquals("HEX 读数就是自定义种子色", "#FF8C00", settings.themeSpec().label)
        assertEquals(
            "清空自定义色后回到预设主题",
            ThemeColor.BLUE.spec().accent,
            settings.copy(customAccent = null).themeSpec().accent,
        )
    }

    @Test
    fun `自定义色会随设置一起持久化`() {
        val store = InMemorySettingsStore()
        val state = CalculatorState(store, InMemoryHistoryStore())
        val custom = Rgb(46, 125, 50).argb
        state.updateSettings { it.copy(customAccent = custom) }
        assertEquals(custom, store.load().customAccent)
        assertEquals(custom, CalculatorState(store, InMemoryHistoryStore()).settings.themeSpec().seed)
    }

    private fun relativeLum(argb: Long): Double = luminance(argb)
}

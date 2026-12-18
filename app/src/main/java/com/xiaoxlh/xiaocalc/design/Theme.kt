package com.xiaoxlh.xiaocalc.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.xiaoxlh.xiaocalc.calc.ThemeColor
import com.xiaoxlh.xiaocalc.calc.ThemeSpec

const val MAX_FONT_SCALE = 1.15f

/**
 * 全站唯一主题：Wear Material 3。
 * 之前同时套了 phone Material3 与 Wear Material3 两套 MaterialTheme，
 * 现在统一由 [WearTheme] 提供 ColorScheme / Typography / MotionScheme。
 */
@Composable
fun XiaoCalcTheme(
    themeColor: ThemeColor = ThemeColor.RED,
    content: @Composable () -> Unit,
) = XiaoCalcTheme(theme = themeColor.spec(), content = content)

@Composable
fun XiaoCalcTheme(
    theme: ThemeSpec,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val clamped = Density(
        density = density.density,
        fontScale = density.fontScale.coerceIn(0.85f, MAX_FONT_SCALE),
    )

    CompositionLocalProvider(LocalDensity provides clamped) {
        WearTheme(theme, content)
    }
}

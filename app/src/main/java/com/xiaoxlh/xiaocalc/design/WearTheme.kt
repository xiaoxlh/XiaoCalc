package com.xiaoxlh.xiaocalc.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.MotionScheme
import com.xiaoxlh.xiaocalc.calc.ThemeSpec

@Composable
internal fun WearTheme(theme: ThemeSpec, content: @Composable () -> Unit) {
    val scheme = remember(theme) { colorSchemeFor(theme) }
    MaterialTheme(
        colorScheme = scheme,
        typography = XiaoCalcTypography,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}

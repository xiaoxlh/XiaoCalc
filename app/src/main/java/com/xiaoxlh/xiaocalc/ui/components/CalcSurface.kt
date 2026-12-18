package com.xiaoxlh.xiaocalc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.LocalContentColor
import androidx.wear.compose.material3.MaterialTheme

/**
 * 浮层容器（菜单、对话框面板、选择器）。
 *
 * 原先用 phone Material3 的 Surface；统一到 Wear M3 后 Wear 没有同名 Surface 组件，
 * 这里用等价的 clip + background + shadow 实现，颜色仍取自 Wear M3 的 colorScheme，
 * 观感（圆角、阴影、surfaceContainerHigh 底色）与之前一致。
 */
@Composable
internal fun CalcSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    color: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shadowElevation: Dp = 8.dp,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Box(
            modifier = modifier
                .shadow(shadowElevation, shape, clip = false)
                .clip(shape)
                .background(color),
        ) {
            content()
        }
    }
}

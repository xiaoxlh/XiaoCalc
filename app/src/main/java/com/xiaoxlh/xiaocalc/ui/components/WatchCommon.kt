package com.xiaoxlh.xiaocalc.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xiaoxlh.xiaocalc.adaptive.Zone
import com.xiaoxlh.xiaocalc.adaptive.WatchLayout
import com.xiaoxlh.xiaocalc.adaptive.scaled
import com.xiaoxlh.xiaocalc.adaptive.scaledSp
import com.xiaoxlh.xiaocalc.design.NumTextStyle

@Composable
fun rememberKeyHaptics(enabled: Boolean): (Boolean) -> Unit {
    val haptic = LocalHapticFeedback.current
    return remember(haptic, enabled) {
        { strong: Boolean ->
            if (enabled) {
                haptic.performHapticFeedback(
                    if (strong) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
                )
            }
        }
    }
}

@Composable
fun WatchHeader(
    zone: Zone,
    modifier: Modifier = Modifier,
    leading: @Composable RowScope.() -> Unit = {},
    center: @Composable BoxScope.() -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(scaled(zone.height)),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.width(scaled(zone.maxWidth)).fillMaxHeight()) {
            Row(
                modifier = Modifier.align(Alignment.CenterStart).fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(scaled(4f)),
                content = leading,
            )
            Box(Modifier.align(Alignment.Center), content = center)
            Row(
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(scaled(4f)),
                content = trailing,
            )
        }
    }
}

/**
 * 悬浮头部 + 从头滚过的内容。
 *
 * 头部不占布局高度：内容区从 `header.top` 起就可见，滚动时从时钟下方穿过，
 * 同一屏因此多显示约 40du。头部背后压一层"上实下透明"的渐变，
 * 让时钟与返回键在文字滚过时仍然清楚，同时下方的栅格是透的。
 */
@Composable
fun WatchScrollPage(
    layout: WatchLayout,
    scroll: ScrollState,
    modifier: Modifier = Modifier,
    leading: @Composable RowScope.() -> Unit = {},
    center: @Composable BoxScope.() -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
    onViewportChanged: (IntSize) -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val overlap = layout.content.top - layout.header.top
    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = scaled(layout.header.top))
                .width(scaled(layout.content.maxWidth))
                .height(scaled(layout.content.height + overlap))
                .onSizeChanged(onViewportChanged)
                .verticalScroll(scroll)
                .padding(top = scaled(overlap)),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(scaled(layout.header.bottom + 6f))
                .background(
                    Brush.verticalGradient(
                        0f to MaterialTheme.colorScheme.background,
                        0.58f to MaterialTheme.colorScheme.background,
                        1f to Color.Transparent,
                    ),
                ),
        )
        Column(
            Modifier.align(Alignment.TopCenter).fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(scaled(layout.header.top)))
            WatchHeader(zone = layout.header, leading = leading, center = center, trailing = trailing)
        }
    }
}

@Composable
fun WatchIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    touchSize: Dp = scaled(WatchLayout.HEADER_ICON_TOUCH),
    glyphSize: Dp = scaled(22f),
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    container: Color = Color.Transparent,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(touchSize)
            .clip(CircleShape)
            .background(container)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                enabled = enabled,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(glyphSize),
        )
    }
}

@Composable
fun WatchGlyphButton(
    glyph: String,
    contentDescription: String,
    onClick: () -> Unit,
    touchSize: Dp = scaled(WatchLayout.HEADER_ICON_TOUCH),
    glyphSize: androidx.compose.ui.unit.TextUnit = scaledSp(21f),
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(touchSize)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            color = tint,
            fontSize = glyphSize,
            fontWeight = FontWeight.Bold,
            style = NumTextStyle,
            maxLines = 1,
        )
    }
}

@Composable
fun ClockText(
    time: String,
    modifier: Modifier = Modifier,
    scroll: ScrollState? = null,
    pill: Boolean = true,
) {
    val scrollValue = scroll?.value ?: 0
    val pillModifier = if (pill) {
        Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = scaled(16f), vertical = scaled(1f))
    } else {
        Modifier
    }
    Box(
        modifier = modifier.graphicsLayer {
            val hidden = (scrollValue / CLOCK_HIDE_DISTANCE.toPx()).coerceIn(0f, 1f)
            alpha = 1f - hidden
            translationY = -hidden * CLOCK_LIFT.toPx()
        },
    ) {
        Text(
            text = time,
            modifier = pillModifier,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = scaledSp(24f),
            fontWeight = FontWeight.Medium,
            style = NumTextStyle,
            maxLines = 1,
        )
    }
}

/** 滚动多远之后时钟完全让位 */
private val CLOCK_HIDE_DISTANCE = 24.dp

/** 让位时上移的距离 */
private val CLOCK_LIFT = 10.dp

@Composable
fun PageTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        color = MaterialTheme.colorScheme.onBackground,
        fontSize = scaledSp(30f),
        fontWeight = FontWeight.Bold,
        maxLines = 1,
    )
}

object WatchIcons {
    val Back: ImageVector = Icons.AutoMirrored.Filled.ArrowBack
    val More: ImageVector = Icons.Filled.MoreVert
    val Clear: ImageVector = Icons.Filled.Clear
    val Delete: ImageVector = Icons.Filled.Delete
    val Close: ImageVector = Icons.Filled.Close
    val Check: ImageVector = Icons.Filled.Check
}

@Composable
fun HintText(text: String, modifier: Modifier = Modifier, color: Color? = null) {
    Text(
        text = text,
        modifier = modifier,
        color = color ?: MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = scaledSp(20f),
        fontWeight = FontWeight.Medium,
        maxLines = 2,
    )
}

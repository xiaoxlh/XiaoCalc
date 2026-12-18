package com.xiaoxlh.xiaocalc.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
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
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import com.xiaoxlh.xiaocalc.adaptive.Disc
import com.xiaoxlh.xiaocalc.adaptive.LocalWatchMetrics
import kotlin.math.cos
import kotlin.math.sin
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
            // 圆屏上时钟被抬到了 CLOCK_CENTER_Y，两侧图标跟着对齐，否则会显得一高一低
            val iconShift = if (LocalWatchMetrics.current.round) {
                scaled(CLOCK_CENTER_Y - (zone.top + zone.height / 2f))
            } else {
                0.dp
            }
            Row(
                modifier = Modifier.align(Alignment.CenterStart).fillMaxHeight().offset(y = iconShift),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(scaled(4f)),
                content = leading,
            )
            Box(Modifier.align(Alignment.Center), content = center)
            Row(
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().offset(y = iconShift),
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
        ) {
            content()
            // 末尾留白：没有它最后一项会被视口底边切成半截
            Spacer(Modifier.height(scaled(30f)))
        }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = scaled(layout.content.top + layout.content.height - 26f))
                .fillMaxWidth()
                .height(scaled(26f))
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to MaterialTheme.colorScheme.background,
                    ),
                ),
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
    pill: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = if (pill) RoundedCornerShape(percent = 50) else CircleShape
    val pillFill = if (pill) MaterialTheme.colorScheme.surfaceContainer else container
    Box(
        modifier = modifier
            .size(touchSize)
            .clip(shape)
            .background(pillFill)
            .then(
                if (pill) Modifier.border(1.dp, MaterialTheme.colorScheme.outline, shape) else Modifier,
            )
            .clickable(
                interactionSource = interaction,
                indication = androidx.wear.compose.material3.ripple(),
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

/**
 * 二级页返回键：圆屏上时钟被抬到 CLOCK_CENTER_Y，返回键要跟着往左下让一让；
 * 方屏没有圆弧收边，直接贴在头部左侧即可。
 */
@Composable
fun WatchBackButton(
    onClick: () -> Unit,
    contentDescription: String = "返回",
    modifier: Modifier = Modifier,
) {
    val round = LocalWatchMetrics.current.round
    Box(
        modifier = if (round) {
            Modifier.offset(x = scaled(-16f), y = scaled(20f))
        } else {
            Modifier
        },
    ) {
        WatchIconButton(
            onClick = onClick,
            icon = WatchIcons.Back,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            pill = true,
            modifier = modifier,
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
                indication = androidx.wear.compose.material3.ripple(),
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
    zone: Zone? = null,
    shiftDu: Float = 0f,
) {
    val metrics = LocalWatchMetrics.current
    val scrollValue = scroll?.value ?: 0
    val fade = Modifier.graphicsLayer {
        val hidden = (scrollValue / CLOCK_HIDE_DISTANCE.toPx()).coerceIn(0f, 1f)
        alpha = 1f - hidden
        translationY = -hidden * CLOCK_LIFT.toPx()
    }
    if (metrics.round && zone != null) {
        // 圆屏：文字沿表盘弧线排布，胶囊底也画成同一条弧带
        val measurer = rememberTextMeasurer()
        val style = TextStyle(
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = scaledSp(20f),
            fontWeight = FontWeight.Medium,
        )
        val band = MaterialTheme.colorScheme.surfaceContainer
        val border = MaterialTheme.colorScheme.outline
        val heightDu = zone.height
        val widthDu = zone.maxWidth
        Canvas(modifier.width(scaled(widthDu)).height(scaled(heightDu)).then(fade)) {
            val pxPerDu = size.width / widthDu
            // 胶囊尽量贴近屏幕边缘：圆心距表盘中心 CLOCK_ARC_RADIUS du
            val radius = (Disc.CENTER - CLOCK_CENTER_Y) * pxPerDu
            if (radius <= 0f) return@Canvas
            // Canvas 只有顶栏那么大，弧心在它下方（即表盘圆心）
            val arcCx = size.width / 2f
            val arcCy = (Disc.CENTER - zone.top) * pxPerDu
            val chars = time.map { measurer.measure(it.toString(), style) }
            val total = chars.sumOf { it.size.width }
            val totalDeg = Math.toDegrees((total / radius).toDouble()).toFloat()
            val startDeg = -90f - totalDeg / 2f
            // 弧带底：比文字略宽，两端圆头
            // 先画一圈描边，再用底色盖住内侧，得到有边框的胶囊
            if (pill) drawArc(
                color = border,
                startAngle = startDeg - 4f,
                sweepAngle = totalDeg + 8f,
                useCenter = false,
                topLeft = Offset(arcCx - radius, arcCy - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = (CLOCK_BAND_DU + 2f * CLOCK_BORDER_DU) * pxPerDu, cap = StrokeCap.Round),
            )
            if (pill) drawArc(
                color = band,
                startAngle = startDeg - 4f,
                sweepAngle = totalDeg + 8f,
                useCenter = false,
                topLeft = Offset(arcCx - radius, arcCy - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = CLOCK_BAND_DU * pxPerDu, cap = StrokeCap.Round),
            )
            var travelled = 0f
            chars.forEach { layout ->
                val center = travelled + layout.size.width / 2f
                travelled += layout.size.width
                val deg = startDeg + Math.toDegrees((center / radius).toDouble()).toFloat()
                val rad = Math.toRadians(deg.toDouble())
                val cx = arcCx + radius * cos(rad).toFloat()
                val cy = arcCy + radius * sin(rad).toFloat()
                rotate(degrees = deg + 90f, pivot = Offset(cx, cy)) {
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(cx - layout.size.width / 2f, cy - layout.size.height / 2f),
                    )
                }
            }
        }
        return
    }
    val pillModifier = if (pill) {
        Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(percent = 50))
            .padding(horizontal = scaled(16f), vertical = scaled(1f))
    } else {
        Modifier
    }
    Box(modifier = modifier.then(fade)) {
        Text(
            text = time,
            modifier = pillModifier,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = scaledSp(24f),
            fontWeight = FontWeight.Medium,
            style = NumTextStyle,
            maxLines = 1,
        )
    }
}

/** 胶囊中心距屏幕顶端的设计单位：越小越贴边 */
private const val CLOCK_CENTER_Y = 24f

/** 胶囊条带粗细 */
private const val CLOCK_BAND_DU = 22f

/** 描边粗细 */
private const val CLOCK_BORDER_DU = 1f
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

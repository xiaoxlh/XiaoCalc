package com.xiaoxlh.xiaocalc.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import com.xiaoxlh.xiaocalc.adaptive.Disc
import com.xiaoxlh.xiaocalc.adaptive.LocalWatchMetrics
import com.xiaoxlh.xiaocalc.adaptive.scaled
import kotlin.math.abs

/** 圆屏滚动页里条目最大宽度（du）：屏幕正中那一条就是最宽的这一档。 */
const val CURVED_ITEM_MAX_WIDTH_DU = 336f

/** 条目从屏幕中心往上下走多远（du）缩到最小。 */
private const val CURVED_FADE_DISTANCE_DU = 150f

/** 屏幕上下边缘处的缩放比例：中间 1.0 → 边缘 0.86。 */
private const val CURVED_MIN_SCALE = 0.86f

/**
 * 圆屏滚动页专用：条目离屏幕中心越远、整体等比缩得越小（中间最宽，上下收窄）。
 *
 * 用 graphicsLayer 缩放而不是真的改宽度：文字不会随滚动重排，滚动时也不触发重新测量。
 * 缩放同时作用于命中测试，触摸热区会跟着条目一起缩小。
 * 缩放曲线用 smoothstep 缓入缓出：正中附近基本是满宽，靠近上下屏幕边缘才明显收窄，
 * 避免相邻两条卡片一大一小显得跳。
 * 非圆屏不做任何处理。
 */
@Composable
fun Modifier.curvedItem(): Modifier {
    if (!LocalWatchMetrics.current.round) return this
    val centerY = remember { mutableFloatStateOf(-1f) }
    val density = LocalDensity.current
    val screenCenterPx = with(density) { scaled(Disc.CENTER).toPx() }
    val fadePx = with(density) { scaled(CURVED_FADE_DISTANCE_DU).toPx() }
    return this
        .onGloballyPositioned { coords ->
            centerY.floatValue = coords.positionInRoot().y + coords.size.height / 2f
        }
        .graphicsLayer {
            val y = centerY.floatValue
            if (y >= 0f && fadePx > 0f) {
                val t = (abs(y - screenCenterPx) / fadePx).coerceIn(0f, 1f)
                val eased = t * t * (3f - 2f * t)
                val scale = 1f - (1f - CURVED_MIN_SCALE) * eased
                scaleX = scale
                scaleY = scale
            }
        }
}

package com.xiaoxlh.xiaocalc.adaptive

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.sqrt

/**
 * 圆屏底部操作带的弧形几何。
 *
 * 圆屏底部是圆弧收窄的，四个控件排成一条直线会在下方两侧留下很宽的空白。
 * 这里把控件中心放到以表盘圆心为圆心、半径 [RADIUS_DU] 的圆上：
 * 中间的控件最低，越靠两侧抬得越高，同时绕自身中心按该点的切线方向倾斜，
 * 倾角封顶 [MAX_ROTATION_DEG] 度（全切向会让两端按钮过于歪斜）。
 *
 * 坐标一律用 384du 设计方格（表盘圆心 = (192,192)），与 [Disc] / [WatchLayout] 一致。
 * 方屏 / 宽窗不用这套几何，仍保持直线排布。
 */
object ArcBar {
    /** 控件中心到表盘圆心的距离。 */
    const val RADIUS_DU = 156f

    /** 控件绕自身中心旋转的角度上限。 */
    const val MAX_ROTATION_DEG = 20f

    /** 相邻控件在水平投影上的间隙。 */
    const val GAP_DU = 4.5f

    /** 主计算器 / 单位页的弧带总宽（弧带两端点之间的水平距离，含间隙）。 */
    const val SPAN_FOUR_DU = 202f

    /** 汇率页（3 个等宽控件）的弧带总宽。 */
    const val SPAN_THREE_DU = 196f

    data class Slot(
        /** 控件中心（384du 方格坐标）。 */
        val centerX: Float,
        val centerY: Float,
        /** 绕自身中心的旋转角，正值 = 顺时针（右侧控件向右下压，左侧向左下压）。 */
        val rotationDeg: Float,
        val widthDu: Float,
    )

    /** 按权重把 [spanDu]（含间隙）分给 [weights] 个控件，返回各自宽度。 */
    fun widths(weights: List<Float>, spanDu: Float, gapDu: Float = GAP_DU): List<Float> {
        require(weights.isNotEmpty()) { "weights must not be empty" }
        val unit = (spanDu - gapDu * (weights.size - 1)) / weights.sum()
        return weights.map { it * unit }
    }

    /** 计算每个槽位的中心与倾角；[widths] 为控件宽度，按从左到右的顺序给出。 */
    fun slots(widths: List<Float>, gapDu: Float = GAP_DU): List<Slot> {
        require(widths.isNotEmpty()) { "widths must not be empty" }
        val total = widths.sum() + gapDu * (widths.size - 1)
        var cursor = Disc.CENTER - total / 2f
        return widths.map { width ->
            val centerX = cursor + width / 2f
            cursor += width + gapDu
            val dx = centerX - Disc.CENTER
            val centerY = Disc.CENTER + sqrt(RADIUS_DU * RADIUS_DU - dx * dx)
            val rotation = (asin(dx / RADIUS_DU) * 180f / PI.toFloat())
                .coerceIn(-MAX_ROTATION_DEG, MAX_ROTATION_DEG)
            Slot(centerX = centerX, centerY = centerY, rotationDeg = rotation, widthDu = width)
        }
    }
}

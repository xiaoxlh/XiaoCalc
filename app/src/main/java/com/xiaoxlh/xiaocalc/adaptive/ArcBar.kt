package com.xiaoxlh.xiaocalc.adaptive

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.sqrt

/**
 * 圆屏底部弧形操作带（dock）的几何。
 *
 * 圆屏底部是圆弧收窄的，直排操作行会在两侧留下空白。这里把整排控件当作一条贴着表盘下沿的
 * 弧形带：每个控件都等宽等高、沿以表盘圆心为圆心、半径 [RADIUS_DU] 的圆弧排开，
 * 并绕自身中心按该点的**真实切线方向**倾斜（不再封顶角度）——
 * 所有控件共用同一个圆心与同一个半径，整排读起来是一条连续的带子，而不是各自乱歪的扇子。
 *
 * 坐标一律用 384du 设计方格（表盘圆心 = (192,192)），与 [Disc] / [WatchLayout] 一致。
 * 方屏 / 宽窗不用这套几何，仍保持直线排布。
 */
object ArcBar {
    /** 控件中心到表盘圆心的距离。 */
    const val RADIUS_DU = 156f

    /** 相邻控件之间的间隙。 */
    const val GAP_DU = 6f

    /** 4 键（C / ⌫ / 123·fx / 工具）时每键的宽度（等宽）。 */
    const val WIDTH_FOUR_DU = 48f

    /** 3 键（单位页：C / ⌫ / 123·fx；汇率页：C / ⌫ / 刷新）时每键的宽度（等宽）。 */
    const val WIDTH_THREE_DU = 54f

    /** 弧形底轨（dock）的厚度：包住旋转后键的四个角，并留出一点边。 */
    const val TRACK_THICKNESS_DU = 56f

    /** 弧形底轨两端（相对正下方）的角度：4 键时向外多包一点。 */
    const val TRACK_HALF_SWEEP_FOUR_DEG = 31.5f
    const val TRACK_HALF_SWEEP_THREE_DEG = 24.5f

    data class Slot(
        /** 控件中心（384du 方格坐标）。 */
        val centerX: Float,
        val centerY: Float,
        /** 绕自身中心的旋转角，正值 = 顺时针（右侧控件向右下压，左侧向左下压）。 */
        val rotationDeg: Float,
        val widthDu: Float,
    )

    /** [count] 个等宽槽位的宽度：4 键用 [WIDTH_FOUR_DU]，其余（3 键）用 [WIDTH_THREE_DU]。 */
    fun widths(count: Int): List<Float> {
        require(count > 0) { "count must be positive" }
        val width = if (count >= 4) WIDTH_FOUR_DU else WIDTH_THREE_DU
        return List(count) { width }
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
            // 真切向：sin(θ) = dx / R，不封顶——每个键都与所在圆的半径垂直
            val rotation = asin(dx / RADIUS_DU) * 180f / PI.toFloat()
            Slot(centerX = centerX, centerY = centerY, rotationDeg = rotation, widthDu = width)
        }
    }
}

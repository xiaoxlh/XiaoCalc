package com.xiaoxlh.xiaocalc.adaptive

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sqrt
import kotlin.math.sin

/**
 * 圆屏底部弧形操作带的几何：每个控件是一枚**环形扇段**（上下两边是同心圆弧、左右两边沿半径方向），
 * 所有扇段共用表盘圆心，因此按钮的上下边与屏幕边缘平行——整排读起来就是一条弯的按钮带，
 * 而不是把矩形键歪着摆。
 *
 * 角度一律以正下方为 0°、向右为正、单位为度；坐标一律用 384du 设计方格（圆心 = (192,192)）。
 * 方屏 / 宽窗不用这套几何，仍保持直线排布。
 */
object ArcBar {
    /** 弧带内半径（du，相对表盘圆心）。 */
    const val INNER_RADIUS_DU = 148f

    /** 弧带外半径（du）：离屏幕边缘留约 5du 的呼吸边。 */
    const val OUTER_RADIUS_DU = 187f

    /** 扇段四角的圆角半径（du）。 */
    const val CORNER_RADIUS_DU = 13f

    /** 相邻扇段在中径处的间隙（du）。 */
    const val GAP_DU = 5f

    /**
     * 整条弧带相对正下方的半张角。主计算器（C / ⌫ / 工具，123·fx 挪进月牙缝）与
     * 单位页 / 汇率页（C / ⌫ / 123·fx）都统一成三格、同样宽度。
     */
    const val HALF_SWEEP_DEG = 41f

    /** 主计算器「123 · fx」月牙形分段开关（填在键盘下沿与弧带内边之间的缝里）。 */
    const val GAP_TOP_INSET_DU = 5.0f
    const val GAP_BOTTOM_INSET_DU = 4.0f
    const val GAP_THUMB_INSET_DU = 2.2f
    const val GAP_CUT_GAP_DU = 1.4f
    const val GAP_CORNER_DU = 18f
    const val GAP_CUT_CORNER_DU = 14f

    /** 分段开关滑块：相对扇段两端的内缩角（度）、两半之间的缝（度）、相对内外边的径向内缩（du）。 */
    const val THUMB_INSET_DEG = 1.15f
    const val THUMB_GAP_DEG = 1.7f
    const val THUMB_RADIAL_INSET_DU = 3f

    /** 中径（du）：内容与滑块排布用的基准半径。 */
    const val MID_RADIUS_DU = (INNER_RADIUS_DU + OUTER_RADIUS_DU) / 2f

    data class Sector(val startDeg: Float, val endDeg: Float) {
        val sweepDeg: Float get() = endDeg - startDeg
        val midDeg: Float get() = (startDeg + endDeg) / 2f
    }

    data class Bounds(val left: Float, val top: Float, val right: Float, val bottom: Float) {
        val width: Float get() = right - left
        val height: Float get() = bottom - top
    }

    private fun rad(deg: Float): Float = deg * (PI.toFloat() / 180f)

    /** 极坐标（以正下方 0°、向右为正）→ 384du 方格坐标。 */
    fun xAt(angleDeg: Float, radiusDu: Float): Float = Disc.CENTER + radiusDu * sin(rad(angleDeg))

    fun yAt(angleDeg: Float, radiusDu: Float): Float = Disc.CENTER + radiusDu * cos(rad(angleDeg))

    /**
     * [count] 个等角扇段，从正下方对称摊开（角度从小到大 = 从左到右）。
     * 间隙按中径处的弧长 [gapDu] 折算成角度，保证视觉缝宽一致。
     */
    fun sectors(count: Int, gapDu: Float = GAP_DU): List<Sector> {
        require(count > 0) { "count must be positive" }
        val half = HALF_SWEEP_DEG
        val gapDeg = (gapDu / MID_RADIUS_DU) * (180f / PI.toFloat())
        val each = (half * 2f - gapDeg * (count - 1)) / count
        return List(count) { i ->
            val start = -half + i * (each + gapDeg)
            Sector(startDeg = start, endDeg = start + each)
        }
    }

    /** 月牙形分段开关（圆弧段）的几何：上边是水平弦 y = [topDu]，下边是半径 [radiusDu] 的同心弧。 */
    data class Gap(val topDu: Float, val radiusDu: Float, val halfWidthDu: Float) {
        val leftDu: Float get() = Disc.CENTER - halfWidthDu
        val rightDu: Float get() = Disc.CENTER + halfWidthDu
        val bottomDu: Float get() = Disc.CENTER + radiusDu
        val widthDu: Float get() = halfWidthDu * 2f
        val heightDu: Float get() = bottomDu - topDu
    }

    /** 月牙轨道的几何：上边离键盘下沿 [GAP_TOP_INSET_DU]，下边在弧带内半径内收 [GAP_BOTTOM_INSET_DU]。 */
    fun gap(keypadBottomDu: Float): Gap {
        val top = keypadBottomDu + GAP_TOP_INSET_DU
        val r = INNER_RADIUS_DU - GAP_BOTTOM_INSET_DU
        val dy = top - Disc.CENTER
        return Gap(topDu = top, radiusDu = r, halfWidthDu = sqrt(r * r - dy * dy))
    }

    /** 选中半片（滑块）的几何：相对轨道再内缩 [GAP_THUMB_INSET_DU]。 */
    fun gapThumb(keypadBottomDu: Float): Gap {
        val top = keypadBottomDu + GAP_TOP_INSET_DU + GAP_THUMB_INSET_DU
        val r = INNER_RADIUS_DU - GAP_BOTTOM_INSET_DU - GAP_THUMB_INSET_DU
        val dy = top - Disc.CENTER
        return Gap(topDu = top, radiusDu = r, halfWidthDu = sqrt(r * r - dy * dy))
    }

    /** 月牙轨道左半 / 右半的包围盒（中缝处竖直切到 x = CENTER ∓ GAP_CUT_GAP_DU）。 */
    fun gapHalfBounds(gap: Gap, main: Boolean): Bounds {
        val cut = if (main) Disc.CENTER - GAP_CUT_GAP_DU else Disc.CENTER + GAP_CUT_GAP_DU
        val dy = cut - Disc.CENTER
        val bottom = Disc.CENTER + sqrt(gap.radiusDu * gap.radiusDu - dy * dy)
        return if (main) {
            Bounds(left = Disc.CENTER - gap.halfWidthDu, top = gap.topDu, right = cut, bottom = bottom)
        } else {
            Bounds(left = cut, top = gap.topDu, right = Disc.CENTER + gap.halfWidthDu, bottom = bottom)
        }
    }

    /** 半片（左 / 右）的面积质心：滑块与标签的视觉中心（du 方格坐标）。数值积分，随几何自动更新。 */
    fun gapHalfCenter(gap: Gap, main: Boolean): Pair<Float, Float> {
        val h = gap.halfWidthDu
        val n = 256
        var area = 0.0
        var mx = 0.0
        var my = 0.0
        val dx = (h - GAP_CUT_GAP_DU) / n
        for (i in 0 until n) {
            val u = (i + 0.5) * dx
            val yb = Disc.CENTER + sqrt(gap.radiusDu * gap.radiusDu - u * u)
            val height = (yb - gap.topDu).toDouble()
            area += height * dx
            mx += height * dx * u
            my += height * dx * (gap.topDu + yb) / 2.0
        }
        val x = if (main) Disc.CENTER - (mx / area).toFloat() else Disc.CENTER + (mx / area).toFloat()
        return x to (my / area).toFloat()
    }

    /** 月牙两端圆角沿弦方向的退让量（du）：取圆角半径，但不超过半宽的 30%。 */
    fun gapCornerReachDu(topDu: Float, radiusDu: Float, cornerDu: Float): Float {
        val h = sqrt(radiusDu * radiusDu - (topDu - Disc.CENTER) * (topDu - Disc.CENTER))
        return minOf(cornerDu, h * 0.3f)
    }

    /** 端点处（弦与弧相交）相对正下方的角（弧度）。 */
    fun gapTipAngleRad(halfWidthDu: Float, radiusDu: Float): Float = asin(halfWidthDu / radiusDu)

    /** 扇段在圆角之前的包围盒（du）。角度范围限定在 (−90°, 90°) 内。 */
    fun bounds(
        sector: Sector,
        innerDu: Float = INNER_RADIUS_DU,
        outerDu: Float = OUTER_RADIUS_DU,
    ): Bounds {
        val a0 = sector.startDeg
        val a1 = sector.endDeg
        require(a0 > -90f && a1 < 90f) { "sector must stay within the bottom half" }
        // x 随角度单调递增：起点在左、终点在右；负角用外径取更左/更右，正角反之。
        val left = if (a0 < 0f) xAt(a0, outerDu) else xAt(a0, innerDu)
        val right = if (a1 > 0f) xAt(a1, outerDu) else xAt(a1, innerDu)
        // 顶边取离正下方最近的角（cos 最大），底边取离正下方最远的角。
        val top = when {
            a0 <= 0f && a1 >= 0f -> minOf(yAt(a0, innerDu), yAt(a1, innerDu))
            a0 > 0f -> yAt(a1, innerDu)
            else -> yAt(a0, innerDu)
        }
        // 底边：离正下方最近的角（|角度| 最小 → cos 最大）在外径处最低；跨 0° 时取 0°。
        val bottom = when {
            a0 <= 0f && a1 >= 0f -> yAt(0f, outerDu)
            abs(a0) >= abs(a1) -> yAt(a1, outerDu)
            else -> yAt(a0, outerDu)
        }
        return Bounds(left = left, top = top, right = right, bottom = bottom)
    }

    /** 扇段内容（文字 / 图标）的视觉中心：中径 × 角平分线（du 方格坐标）。 */
    fun contentCenter(
        sector: Sector,
        radiusDu: Float = MID_RADIUS_DU,
    ): Pair<Float, Float> = xAt(sector.midDeg, radiusDu) to yAt(sector.midDeg, radiusDu)

    /** 扇段内容中心相对其包围盒中心的偏移（du）：在包围盒里居中后再补这个偏移。 */
    fun contentOffset(
        sector: Sector,
        radiusDu: Float = MID_RADIUS_DU,
    ): Pair<Float, Float> {
        val b = bounds(sector)
        val c = contentCenter(sector, radiusDu)
        return (c.first - (b.left + b.right) / 2f) to (c.second - (b.top + b.bottom) / 2f)
    }

    /** 分段开关的滑块扇段：[main] 为 true 取左半（123 页），否则取右半（fx 页）。 */
    fun thumbSector(sector: Sector, main: Boolean): Sector {
        val mid = sector.midDeg
        return if (main) {
            Sector(sector.startDeg + THUMB_INSET_DEG, mid - THUMB_GAP_DEG / 2f)
        } else {
            Sector(mid + THUMB_GAP_DEG / 2f, sector.endDeg - THUMB_INSET_DEG)
        }
    }

    /** 分段开关两半各自的内容中心（滑块扇段的中点，du 方格坐标）。 */
    fun halfCenter(sector: Sector, main: Boolean): Pair<Float, Float> =
        contentCenter(thumbSector(sector, main))

    /** 某一半径处的弧长（du）。 */
    fun arcLength(radiusDu: Float, sweepDeg: Float): Float = radiusDu * rad(sweepDeg)
}

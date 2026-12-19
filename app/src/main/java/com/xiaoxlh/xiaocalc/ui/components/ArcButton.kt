package com.xiaoxlh.xiaocalc.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.ripple
import com.xiaoxlh.xiaocalc.adaptive.ArcBar
import com.xiaoxlh.xiaocalc.adaptive.Disc
import com.xiaoxlh.xiaocalc.adaptive.scaled
import com.xiaoxlh.xiaocalc.adaptive.scaledSp
import com.xiaoxlh.xiaocalc.calc.KeypadPage
import com.xiaoxlh.xiaocalc.design.Motion
import com.xiaoxlh.xiaocalc.design.NumTextStyle
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 环形扇段形状：上下两边是与表盘同心的圆弧、左右两边沿半径方向，四角用小圆角（二次贝塞尔）过渡。
 * 形状坐标系就是 [ArcBar] 的 384du 方格；放进 Box 时按扇段包围盒平移到 Box 局部坐标。
 */
internal class ArcSectorShape(
    private val sector: ArcBar.Sector,
    private val innerDu: Float = ArcBar.INNER_RADIUS_DU,
    private val outerDu: Float = ArcBar.OUTER_RADIUS_DU,
    private val cornerDu: Float = ArcBar.CORNER_RADIUS_DU,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val b = ArcBar.bounds(sector, innerDu, outerDu)
        // 均匀缩放（Box 尺寸本来就按包围盒的 du 比例给定，sx / sy 的差异只是浮点误差）
        val s = size.width / b.width
        val path = sectorPath(sector, innerDu, outerDu, cornerDu, s) { x, y ->
            Offset((x - b.left) * s, (y - b.top) * s)
        }
        return Outline.Generic(path)
    }
}

/**
 * 生成圆角环形扇段的 [Path]。
 * [scale] 为 du→px 的均匀缩放（用于画圆弧的包围矩形），[map] 把 384du 方格坐标映射到目标像素坐标。
 */
internal fun sectorPath(
    sector: ArcBar.Sector,
    innerDu: Float,
    outerDu: Float,
    cornerDu: Float,
    scale: Float,
    map: (Float, Float) -> Offset,
): Path {
    val c = Disc.CENTER
    fun rad(deg: Float): Float = deg * (PI.toFloat() / 180f)
    // 极坐标点：正下方为 0°、向右为正
    fun px(a: Float, r: Float): Float = c + r * sin(rad(a))
    fun py(a: Float, r: Float): Float = c + r * cos(rad(a))

    val a0 = sector.startDeg
    val a1 = sector.endDeg
    val rc = minOf(cornerDu, (outerDu - innerDu) / 2f - 0.25f)
    val s0 = sin(rad(a0)); val c0 = cos(rad(a0))
    val s1 = sin(rad(a1)); val c1 = cos(rad(a1))

    // 四个角顶点：外弧起止（左右）+ 内弧起止（左右）
    val vo0x = px(a0, outerDu); val vo0y = py(a0, outerDu)
    val vo1x = px(a1, outerDu); val vo1y = py(a1, outerDu)
    val vi1x = px(a1, innerDu); val vi1y = py(a1, innerDu)
    val vi0x = px(a0, innerDu); val vi0y = py(a0, innerDu)

    // 每个角沿两条边各退 rc 得到切点（四条边两两垂直，切线长恒为 rc）。
    // 外弧起点（a0）：入射 = 向外径向 (s0,c0)；出射 = 沿外弧向 a1 (c0,−s0)
    val osT1x = vo0x - s0 * rc; val osT1y = vo0y - c0 * rc
    val osT2x = vo0x + c0 * rc; val osT2y = vo0y - s0 * rc
    // 外弧终点（a1）：入射 = 沿外弧向 a1 (c1,−s1)；出射 = 向内径向 (−s1,−c1)
    val oeT1x = vo1x - c1 * rc; val oeT1y = vo1y + s1 * rc
    val oeT2x = vo1x - s1 * rc; val oeT2y = vo1y - c1 * rc
    // 内弧终点（a1）：入射 = 向内径向 (−s1,−c1)；出射 = 沿内弧向 a0 (−c1,s1)
    val ieT1x = vi1x + s1 * rc; val ieT1y = vi1y + c1 * rc
    val ieT2x = vi1x - c1 * rc; val ieT2y = vi1y + s1 * rc
    // 内弧起点（a0）：入射 = 沿内弧向 a0 (−c0,s0)；出射 = 向外径向 (s0,c0)
    val isT1x = vi0x + c0 * rc; val isT1y = vi0y - s0 * rc
    val isT2x = vi0x + s0 * rc; val isT2y = vi0y + c0 * rc

    fun angleDeg(x: Float, y: Float): Float =
        Math.toDegrees(atan2((y - c).toDouble(), (x - c).toDouble())).toFloat()

    val p = Path()
    map(osT2x, osT2y).let { p.moveTo(it.x, it.y) }

    // 外弧：osT2 → oeT1（屏幕角度减小）
    run {
        val start = angleDeg(osT2x, osT2y)
        val end = angleDeg(oeT1x, oeT1y)
        var sweep = end - start
        if (sweep > 0f) sweep -= 360f
        val cm = map(c, c)
        val r = outerDu * scale
        p.arcTo(Rect(cm.x - r, cm.y - r, cm.x + r, cm.y + r), start, sweep, forceMoveTo = false)
    }

    // 外弧终点圆角：控制点 vo1 → oeT2
    run {
        val ctl = map(vo1x, vo1y); val e = map(oeT2x, oeT2y)
        p.quadraticBezierTo(ctl.x, ctl.y, e.x, e.y)
    }
    // 右侧径向边：oeT2 → ieT1
    map(ieT1x, ieT1y).let { p.lineTo(it.x, it.y) }
    // 内弧终点圆角：控制点 vi1 → ieT2
    run {
        val ctl = map(vi1x, vi1y); val e = map(ieT2x, ieT2y)
        p.quadraticBezierTo(ctl.x, ctl.y, e.x, e.y)
    }
    // 内弧：ieT2 → isT1（屏幕角度增大）
    run {
        val start = angleDeg(ieT2x, ieT2y)
        val end = angleDeg(isT1x, isT1y)
        var sweep = end - start
        if (sweep < 0f) sweep += 360f
        val cm = map(c, c)
        val r = innerDu * scale
        p.arcTo(Rect(cm.x - r, cm.y - r, cm.x + r, cm.y + r), start, sweep, forceMoveTo = false)
    }
    // 内弧起点圆角：控制点 vi0 → isT2
    run {
        val ctl = map(vi0x, vi0y); val e = map(isT2x, isT2y)
        p.quadraticBezierTo(ctl.x, ctl.y, e.x, e.y)
    }
    // 左侧径向边：isT2 → osT1
    map(osT1x, osT1y).let { p.lineTo(it.x, it.y) }
    // 外弧起点圆角：控制点 vo0 → osT2
    run {
        val ctl = map(vo0x, vo0y); val e = map(osT2x, osT2y)
        p.quadraticBezierTo(ctl.x, ctl.y, e.x, e.y)
    }
    p.close()
    return p
}

/**
 * 圆屏底部弧形操作带上的一个键：整键就是一枚环形扇段（[sector]），内容水平正立地放在
 * 扇段视觉中心（中径 × 角平分线）。调用方保证父容器原点在屏幕 y = [arcTopDu] 处。
 */
@Composable
internal fun ArcKeyButton(
    sector: ArcBar.Sector,
    arcTopDu: Float,
    containerColor: Color,
    contentColor: Color,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    onClickLabel: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val haptics = rememberKeyHaptics(hapticsEnabled)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = Motion.press(),
        label = "arcKeyScale",
    )
    val animatedContainer by animateColorAsState(
        targetValue = if (pressed) lerp(containerColor, Color.White, 0.18f) else containerColor,
        animationSpec = Motion.standard(Motion.DURATION_SHORT2),
        label = "arcKeyContainer",
    )
    val b = remember(sector) { ArcBar.bounds(sector) }
    val shift = remember(sector) { ArcBar.contentOffset(sector) }
    Box(
        modifier = modifier
            .offset(x = scaled(b.left), y = scaled(b.top - arcTopDu))
            .size(scaled(b.width), scaled(b.height))
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(ArcSectorShape(sector))
            .background(animatedContainer)
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                role = Role.Button,
                onClickLabel = onClickLabel,
                onClick = {
                    haptics(false)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.offset(x = scaled(shift.first), y = scaled(shift.second)),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

/**
 * 弧形操作带上的「数字页 / 函数页」分段开关：整枚扇段是开关的轨道，当前页的那一半是
 * 内缩的扇段滑块（强调色），两半各自可点。两半的标签分别放在各自半扇段的视觉中心。
 */
@Composable
internal fun ArcPageSwitch(
    sector: ArcBar.Sector,
    arcTopDu: Float,
    page: KeypadPage,
    hapticsEnabled: Boolean,
    onSelectPage: (KeypadPage) -> Unit,
    modifier: Modifier = Modifier,
    labelFontSp: Float = 11f,
) {
    val onMain = page == KeypadPage.MAIN
    val b = remember(sector) { ArcBar.bounds(sector) }
    val mainThumb = remember(sector) { ArcBar.thumbSector(sector, main = true) }
    val fxThumb = remember(sector) { ArcBar.thumbSector(sector, main = false) }
    val thumb = if (onMain) mainThumb else fxThumb
    val inner = ArcBar.INNER_RADIUS_DU + ArcBar.THUMB_RADIAL_INSET_DU
    val outer = ArcBar.OUTER_RADIUS_DU - ArcBar.THUMB_RADIAL_INSET_DU
    val thumbBounds = remember(sector, onMain) { ArcBar.bounds(thumb, inner, outer) }
    Box(
        modifier = modifier
            .offset(x = scaled(b.left), y = scaled(b.top - arcTopDu))
            .size(scaled(b.width), scaled(b.height))
            .clip(ArcSectorShape(sector))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        // 当前页滑块：内缩一档的扇段，与轨道留出边距
        Box(
            modifier = Modifier
                .offset(
                    x = scaled(thumbBounds.left - b.left),
                    y = scaled(thumbBounds.top - b.top),
                )
                .size(scaled(thumbBounds.width), scaled(thumbBounds.height))
                .clip(ArcSectorShape(thumb, inner, outer, cornerDu = ArcBar.CORNER_RADIUS_DU * 0.58f))
                .background(MaterialTheme.colorScheme.primary),
        )
        val halfWidth = b.width / 2f
        ArcSwitchHalf(
            label = "123",
            selected = onMain,
            halfWidthDu = halfWidth,
            bounds = b,
            labelCenter = ArcBar.halfCenter(sector, main = true),
            hapticsEnabled = hapticsEnabled,
            labelFontSp = labelFontSp,
            onClick = { onSelectPage(KeypadPage.MAIN) },
        )
        ArcSwitchHalf(
            label = "fx",
            selected = !onMain,
            halfWidthDu = halfWidth,
            bounds = b,
            labelCenter = ArcBar.halfCenter(sector, main = false),
            hapticsEnabled = hapticsEnabled,
            labelFontSp = labelFontSp,
            onClick = { onSelectPage(KeypadPage.FUNCTIONS) },
            right = true,
        )
    }
}

@Composable
private fun ArcSwitchHalf(
    label: String,
    selected: Boolean,
    halfWidthDu: Float,
    bounds: ArcBar.Bounds,
    labelCenter: Pair<Float, Float>,
    hapticsEnabled: Boolean,
    labelFontSp: Float,
    onClick: () -> Unit,
    right: Boolean = false,
) {
    val haptics = rememberKeyHaptics(hapticsEnabled)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = Motion.press(),
        label = "arcSwitchScale",
    )
    val color by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(Motion.DURATION_SHORT3),
        label = "arcSwitchColor",
    )
    // 命中区用包围盒的左右两半（与角度中分线只差 1du 左右，足够贴手）
    val boxCenterX = bounds.left + if (right) bounds.width * 0.75f else bounds.width * 0.25f
    val boxCenterY = (bounds.top + bounds.bottom) / 2f
    Box(
        modifier = Modifier
            .offset(x = scaled(if (right) halfWidthDu else 0f), y = scaled(0f))
            .size(scaled(halfWidthDu), scaled(bounds.height))
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = ripple(),
                role = Role.Tab,
                onClick = {
                    if (!selected) {
                        haptics(false)
                        onClick()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = color,
            fontSize = scaledSp(labelFontSp),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            style = NumTextStyle,
            maxLines = 1,
            modifier = Modifier
                .offset(
                    x = scaled(labelCenter.first - boxCenterX),
                    y = scaled(labelCenter.second - boxCenterY),
                )
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                },
        )
    }
}

/**
 * 月牙形分段开关的「轨道」形状：上边是水平弦、下边是与表盘同心的圆弧，两端以小圆角收尾。
 * 形状坐标系是 384du 方格，放进 Box 时按 [ArcBar.Gap] 的包围盒平移到 Box 局部坐标。
 */
internal class GapCrescentShape(
    private val gap: ArcBar.Gap,
    private val cornerDu: Float = ArcBar.GAP_CORNER_DU,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val b = ArcBar.Bounds(gap.leftDu, gap.topDu, gap.rightDu, gap.bottomDu)
        val s = size.width / b.width
        val path = gapCrescentPath(gap, cornerDu, s) { x, y -> Offset((x - b.left) * s, (y - b.top) * s) }
        return Outline.Generic(path)
    }
}

/**
 * 月牙形分段开关「选中半片」的形状：相对轨道内缩一圈的月牙，在中缝一侧竖直切开并倒圆角。
 * [main] 为 true 时取左半（123），否则取右半（fx）。
 */
internal class GapHalfShape(
    private val gap: ArcBar.Gap,
    private val main: Boolean,
    private val cornerDu: Float = ArcBar.GAP_CORNER_DU,
    private val cutCornerDu: Float = ArcBar.GAP_CUT_CORNER_DU,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val b = ArcBar.gapHalfBounds(gap, main)
        val s = size.width / b.width
        val path = gapHalfPath(gap, main, cornerDu, cutCornerDu, s) { x, y ->
            Offset((x - b.left) * s, (y - b.top) * s)
        }
        return Outline.Generic(path)
    }
}

/** 完整月牙（弦 + 同心弧，两端圆角）的 [Path]。 */
internal fun gapCrescentPath(
    gap: ArcBar.Gap,
    cornerDu: Float,
    scale: Float,
    map: (Float, Float) -> Offset,
): Path {
    val c = Disc.CENTER
    val top = gap.topDu
    val r = gap.radiusDu
    val h = gap.halfWidthDu
    val reach = ArcBar.gapCornerReachDu(top, r, cornerDu)
    val theta = ArcBar.gapTipAngleRad(h, r) - reach / r
    fun deg(x: Float, y: Float): Float =
        Math.toDegrees(atan2((y - c).toDouble(), (x - c).toDouble())).toFloat()

    val arcRx = c + r * sin(theta)
    val arcRy = c + r * cos(theta)
    val p = Path()
    map(c - h + reach, top).let { p.moveTo(it.x, it.y) }
    map(c + h - reach, top).let { p.lineTo(it.x, it.y) }
    run {
        val ctl = map(c + h, top)
        val end = map(arcRx, arcRy)
        p.quadraticBezierTo(ctl.x, ctl.y, end.x, end.y)
    }
    run {
        val start = deg(arcRx, arcRy)
        val end = deg(c - r * sin(theta), c + r * cos(theta))
        val cm = map(c, c)
        val rr = r * scale
        p.arcTo(Rect(cm.x - rr, cm.y - rr, cm.x + rr, cm.y + rr), start, end - start, forceMoveTo = false)
    }
    run {
        val ctl = map(c - h, top)
        val end = map(c - h + reach, top)
        p.quadraticBezierTo(ctl.x, ctl.y, end.x, end.y)
    }
    p.close()
    return p
}

/** 月牙半片（左 / 右）的 [Path]：外端圆角同 [gapCrescentPath]，中缝一侧竖直切开并倒圆角。 */
internal fun gapHalfPath(
    gap: ArcBar.Gap,
    main: Boolean,
    cornerDu: Float,
    cutCornerDu: Float,
    scale: Float,
    map: (Float, Float) -> Offset,
): Path {
    val c = Disc.CENTER
    val top = gap.topDu
    val r = gap.radiusDu
    val h = gap.halfWidthDu
    val reach = ArcBar.gapCornerReachDu(top, r, cornerDu)
    val theta = ArcBar.gapTipAngleRad(h, r) - reach / r
    val cut = if (main) c - ArcBar.GAP_CUT_GAP_DU else c + ArcBar.GAP_CUT_GAP_DU
    val cutDy = cut - c
    val yCut = c + sqrt(r * r - cutDy * cutDy)
    val cr = cutCornerDu
    // 中缝底部圆角接到弧线上的点：沿弧向中缝外侧退一小段
    val e = cr * 0.85f
    val a2x = if (main) cut - e else cut + e
    val a2y = c + sqrt(r * r - (a2x - c) * (a2x - c))
    val tipArcX = if (main) c - r * sin(theta) else c + r * sin(theta)
    val tipArcY = c + r * cos(theta)
    fun deg(x: Float, y: Float): Float =
        Math.toDegrees(atan2((y - c).toDouble(), (x - c).toDouble())).toFloat()

    val tipChordX = if (main) c - h + reach else c + h - reach
    val cutChordX = if (main) cut - cr else cut + cr
    val p = Path()
    map(tipChordX, top).let { p.moveTo(it.x, it.y) }
    map(cutChordX, top).let { p.lineTo(it.x, it.y) }
    run {
        val ctl = map(cut, top)
        val end = map(cut, top + cr)
        p.quadraticBezierTo(ctl.x, ctl.y, end.x, end.y)
    }
    map(cut, yCut - cr).let { p.lineTo(it.x, it.y) }
    run {
        val ctl = map(cut, yCut)
        val end = map(a2x, a2y)
        p.quadraticBezierTo(ctl.x, ctl.y, end.x, end.y)
    }
    run {
        val start = deg(a2x, a2y)
        val end = deg(tipArcX, tipArcY)
        val cm = map(c, c)
        val rr = r * scale
        p.arcTo(Rect(cm.x - rr, cm.y - rr, cm.x + rr, cm.y + rr), start, end - start, forceMoveTo = false)
    }
    run {
        val tipX = if (main) c - h else c + h
        val ctl = map(tipX, top)
        val end = map(tipChordX, top)
        p.quadraticBezierTo(ctl.x, ctl.y, end.x, end.y)
    }
    p.close()
    return p
}

/**
 * 主计算器专用：「123 · fx」分段开关做成月牙形，恰好填进键盘下沿与弧形操作带之间的缝
 * （上边是水平弦、下边是与表盘同心的弧）。选中一半填充强调色；两半各自可点。
 * [arcTopDu] 是父容器原点（= 键盘下沿）的 y 坐标，用于把 384du 绝对坐标换算成 Box 内偏移。
 */
@Composable
internal fun ArcGapSwitch(
    keypadBottomDu: Float,
    arcTopDu: Float,
    page: KeypadPage,
    hapticsEnabled: Boolean,
    onSelectPage: (KeypadPage) -> Unit,
    modifier: Modifier = Modifier,
    labelFontSp: Float = 12.5f,
) {
    val onMain = page == KeypadPage.MAIN
    val gap = remember(keypadBottomDu) { ArcBar.gap(keypadBottomDu) }
    val thumb = remember(keypadBottomDu) { ArcBar.gapThumb(keypadBottomDu) }
    val trackBounds = remember(gap) { ArcBar.Bounds(gap.leftDu, gap.topDu, gap.rightDu, gap.bottomDu) }
    val leftBounds = remember(gap) { ArcBar.gapHalfBounds(gap, main = true) }
    val rightBounds = remember(gap) { ArcBar.gapHalfBounds(gap, main = false) }
    val leftCenter = remember(thumb) { ArcBar.gapHalfCenter(thumb, main = true) }
    val rightCenter = remember(thumb) { ArcBar.gapHalfCenter(thumb, main = false) }
    val thumbBounds = if (onMain) leftBounds else rightBounds
    Box(
        modifier = modifier
            .offset(x = scaled(gap.leftDu), y = scaled(gap.topDu - arcTopDu))
            .size(scaled(gap.widthDu), scaled(gap.heightDu))
            .clip(GapCrescentShape(gap))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Box(
            modifier = Modifier
                .offset(
                    x = scaled(thumbBounds.left - gap.leftDu),
                    y = scaled(thumbBounds.top - gap.topDu),
                )
                .size(scaled(thumbBounds.width), scaled(thumbBounds.height))
                .clip(GapHalfShape(thumb, main = onMain))
                .background(MaterialTheme.colorScheme.primary),
        )
        ArcGapHalf(
            label = "123",
            selected = onMain,
            halfBounds = leftBounds,
            trackBounds = trackBounds,
            labelCenter = leftCenter,
            hapticsEnabled = hapticsEnabled,
            labelFontSp = labelFontSp,
            onClick = { onSelectPage(KeypadPage.MAIN) },
        )
        ArcGapHalf(
            label = "fx",
            selected = !onMain,
            halfBounds = rightBounds,
            trackBounds = trackBounds,
            labelCenter = rightCenter,
            hapticsEnabled = hapticsEnabled,
            labelFontSp = labelFontSp,
            onClick = { onSelectPage(KeypadPage.FUNCTIONS) },
        )
    }
}

@Composable
private fun ArcGapHalf(
    label: String,
    selected: Boolean,
    halfBounds: ArcBar.Bounds,
    trackBounds: ArcBar.Bounds,
    labelCenter: Pair<Float, Float>,
    hapticsEnabled: Boolean,
    labelFontSp: Float,
    onClick: () -> Unit,
) {
    val haptics = rememberKeyHaptics(hapticsEnabled)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = Motion.press(),
        label = "arcGapScale",
    )
    val color by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(Motion.DURATION_SHORT3),
        label = "arcGapColor",
    )
    val boxCenterX = (halfBounds.left + halfBounds.right) / 2f
    val boxCenterY = (halfBounds.top + halfBounds.bottom) / 2f
    Box(
        modifier = Modifier
            .offset(
                x = scaled(halfBounds.left - trackBounds.left),
                y = scaled(halfBounds.top - trackBounds.top),
            )
            .size(scaled(halfBounds.width), scaled(halfBounds.height))
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = ripple(),
                role = Role.Tab,
                onClick = {
                    if (!selected) {
                        haptics(false)
                        onClick()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = color,
            fontSize = scaledSp(labelFontSp),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            style = NumTextStyle,
            maxLines = 1,
            modifier = Modifier
                .offset(
                    x = scaled(labelCenter.first - boxCenterX),
                    y = scaled(labelCenter.second - boxCenterY),
                )
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                },
        )
    }
}

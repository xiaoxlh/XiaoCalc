package com.xiaoxlh.xiaocalc.adaptive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.atan2

class ArcBarTest {
    @Test
    fun `三键弧段等角、对称、从左到右排列且互不重叠`() {
        val sectors = ArcBar.sectors(3)
        assertEquals(3, sectors.size)
        assertEquals(ArcBar.HALF_SWEEP_DEG, -sectors.first().startDeg, 1e-3f)
        assertEquals(ArcBar.HALF_SWEEP_DEG, sectors.last().endDeg, 1e-3f)
        assertEquals(0f, sectors[1].midDeg, 1e-3f)
        for (i in sectors.indices) {
            assertEquals("第 $i 段张角应一致", sectors[0].sweepDeg, sectors[i].sweepDeg, 1e-3f)
            if (i > 0) {
                assertTrue("弧段 $i 与上一段重叠", sectors[i].startDeg > sectors[i - 1].endDeg)
                assertEquals(
                    "相邻弧段的角间隙应一致",
                    sectors[1].startDeg - sectors[0].endDeg,
                    sectors[i].startDeg - sectors[i - 1].endDeg,
                    1e-3f,
                )
            }
        }
        // 中径处的间隙宽度 = GAP_DU
        val gapDu = ArcBar.arcLength(ArcBar.MID_RADIUS_DU, sectors[1].startDeg - sectors[0].endDeg)
        assertEquals(ArcBar.GAP_DU, gapDu, 0.05f)
        // 三格统一：单键在中径处约 76du 宽（旧四键约 53du、旧三键约 53du）
        val widthDu = ArcBar.arcLength(ArcBar.MID_RADIUS_DU, sectors[0].sweepDeg)
        assertTrue("单键弧长 $widthDu 应在 70~82du", widthDu in 70f..82f)
    }

    @Test
    fun `包围盒包住整枚扇段、贴合紧凑且扇段全部在表盘内`() {
        for (sector in ArcBar.sectors(3)) {
            val b = ArcBar.bounds(sector)
            var minX = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            var a = sector.startDeg
            while (a <= sector.endDeg + 1e-3f) {
                for (r in listOf(ArcBar.INNER_RADIUS_DU, ArcBar.MID_RADIUS_DU, ArcBar.OUTER_RADIUS_DU)) {
                    val x = ArcBar.xAt(a, r)
                    val y = ArcBar.yAt(a, r)
                    minX = minOf(minX, x); maxX = maxOf(maxX, x)
                    minY = minOf(minY, y); maxY = maxOf(maxY, y)
                    val d = Math.hypot((x - Disc.CENTER).toDouble(), (y - Disc.CENTER).toDouble())
                    assertTrue("点 ($x,$y) 距圆心 ${d}du 超出表盘", d <= Disc.RADIUS + 1e-3)
                }
                a += 0.25f
            }
            assertTrue("left ${b.left} > minX $minX", b.left <= minX + 0.2f)
            assertTrue("right ${b.right} < maxX $maxX", b.right >= maxX - 0.2f)
            assertTrue("top ${b.top} > minY $minY", b.top <= minY + 0.2f)
            assertTrue("bottom ${b.bottom} < maxY $maxY", b.bottom >= maxY - 0.2f)
            // 外沿与屏幕边至少留 4du
            assertTrue("外沿贴边太近", Disc.RADIUS - ArcBar.OUTER_RADIUS_DU >= 4f)
        }
    }

    @Test
    fun `弧段包围盒不侵入键盘区（圆屏主计算器与单位页一致）`() {
        val keypadBottom = WatchLayout.of(true).keypad.bottom
        val unitsBottom = WatchLayout.units(true).keypad.bottom
        // 单位页键盘下移后应与主计算器键盘下沿一致
        assertEquals(keypadBottom, unitsBottom, 1e-3f)
        for (sector in ArcBar.sectors(3)) {
            val b = ArcBar.bounds(sector)
            assertTrue("弧段顶边 ${b.top} 高于键盘下沿 $keypadBottom", b.top >= keypadBottom + 2f)
        }
    }

    @Test
    fun `内容中心落在中径上且位于包围盒内部`() {
        for (sector in ArcBar.sectors(3)) {
            val b = ArcBar.bounds(sector)
            val (cx, cy) = ArcBar.contentCenter(sector)
            val r = Math.hypot((cx - Disc.CENTER).toDouble(), (cy - Disc.CENTER).toDouble())
            assertEquals(ArcBar.MID_RADIUS_DU.toDouble(), r, 1e-2)
            assertTrue("内容中心 x=$cx 不在 [${b.left}, ${b.right}]", cx > b.left && cx < b.right)
            assertTrue("内容中心 y=$cy 不在 [${b.top}, ${b.bottom}]", cy > b.top && cy < b.bottom)
            val (dx, dy) = ArcBar.contentOffset(sector)
            assertEquals(cx - (b.left + b.right) / 2f, dx, 1e-3f)
            assertEquals(cy - (b.top + b.bottom) / 2f, dy, 1e-3f)
            assertTrue("内容偏移过大 dx=$dx dy=$dy", abs(dx) < 6f && abs(dy) < 6f)
        }
    }

    @Test
    fun `单位页与汇率页的分段开关滑块仍落在所在半段内`() {
        for (sector in ArcBar.sectors(3)) {
            val main = ArcBar.thumbSector(sector, main = true)
            val fx = ArcBar.thumbSector(sector, main = false)
            assertEquals(sector.midDeg, (main.startDeg + fx.endDeg) / 2f, 1e-3f)
            assertEquals(sector.midDeg, (main.endDeg + fx.startDeg) / 2f, 1e-3f)
            assertEquals(main.midDeg, 2f * sector.midDeg - fx.midDeg, 1e-3f)
            assertTrue(main.startDeg >= sector.startDeg)
            assertTrue(main.endDeg < fx.startDeg)
            assertTrue(fx.endDeg <= sector.endDeg)
            assertTrue(main.sweepDeg > 5f)
            assertTrue(fx.sweepDeg > 5f)
            assertEquals(main.sweepDeg, fx.sweepDeg, 1e-3f)
            for (mainSide in listOf(true, false)) {
                val (x, y) = ArcBar.halfCenter(sector, mainSide)
                val angle = Math.toDegrees(
                    atan2((x - Disc.CENTER).toDouble(), (y - Disc.CENTER).toDouble()),
                ).toFloat()
                val t = if (mainSide) main else fx
                assertTrue("标签角 $angle 不在滑块 [${t.startDeg}, ${t.endDeg}]", angle in t.startDeg..t.endDeg)
                val r = Math.hypot((x - Disc.CENTER).toDouble(), (y - Disc.CENTER).toDouble())
                assertEquals(ArcBar.MID_RADIUS_DU.toDouble(), r, 1e-2)
                val tb = ArcBar.bounds(
                    t,
                    ArcBar.INNER_RADIUS_DU + ArcBar.THUMB_RADIAL_INSET_DU,
                    ArcBar.OUTER_RADIUS_DU - ArcBar.THUMB_RADIAL_INSET_DU,
                )
                assertTrue(x > tb.left && x < tb.right && y > tb.top && y < tb.bottom)
            }
        }
    }

    // ---- 主计算器「123 · fx」月牙形分段开关 ----

    @Test
    fun `月牙缝几何贴合键盘下沿与弧带内边且完全落在两者之间`() {
        val kb = WatchLayout.of(true).keypad.bottom
        val gap = ArcBar.gap(kb)
        val band = ArcBar.bounds(ArcBar.Sector(-ArcBar.HALF_SWEEP_DEG, 0f))
        // 顶边离键盘下沿只有 GAP_TOP_INSET_DU 的呼吸缝，不压键盘
        assertEquals(kb + ArcBar.GAP_TOP_INSET_DU, gap.topDu, 1e-3f)
        assertTrue(gap.topDu > kb)
        // 底边 = 弧带内半径内收 GAP_BOTTOM_INSET_DU；整条月牙都在弧带内边之上（不侵入弧带）
        assertEquals(Disc.CENTER + ArcBar.INNER_RADIUS_DU - ArcBar.GAP_BOTTOM_INSET_DU, gap.bottomDu, 1e-3f)
        assertTrue(gap.bottomDu < Disc.CENTER + ArcBar.INNER_RADIUS_DU)
        assertTrue(gap.bottomDu <= band.top + 0.01f || gap.bottomDu < Disc.CENTER + ArcBar.INNER_RADIUS_DU)
        // 水平方向恰好顶到弦与弧的交点：弦长 2h = 2·sqrt(r² − (top − c)²)
        assertEquals(2f * gap.halfWidthDu, gap.widthDu, 1e-3f)
        val dy = gap.topDu - Disc.CENTER
        assertEquals(gap.widthDu, 2f * kotlin.math.sqrt(gap.radiusDu * gap.radiusDu - dy * dy), 0.01f)
        // 占据键盘下方的大部分缝宽（约 196du 宽、38du 高）
        assertTrue("月牙宽度 ${gap.widthDu} 过窄", gap.widthDu in 180f..215f)
        assertTrue("月牙中心高度 ${gap.heightDu} 过小", gap.heightDu in 30f..45f)
        // 弧上每一点都在表盘内、且位于弧带内边（r=148）以内
        var a = -60f
        while (a <= 60f) {
            val x = ArcBar.xAt(a, gap.radiusDu)
            val y = ArcBar.yAt(a, gap.radiusDu)
            val d = Math.hypot((x - Disc.CENTER).toDouble(), (y - Disc.CENTER).toDouble())
            assertTrue(d <= ArcBar.INNER_RADIUS_DU)
            a += 1f
        }
    }

    @Test
    fun `月牙滑块相对轨道内缩一圈且半片包围盒、居中点自洽`() {
        val kb = WatchLayout.of(true).keypad.bottom
        val gap = ArcBar.gap(kb)
        val thumb = ArcBar.gapThumb(kb)
        assertTrue(thumb.topDu > gap.topDu)
        assertTrue(thumb.radiusDu < gap.radiusDu)
        assertTrue(thumb.halfWidthDu < gap.halfWidthDu)

        val left = ArcBar.gapHalfBounds(gap, main = true)
        val right = ArcBar.gapHalfBounds(gap, main = false)
        // 两半关于中线对称，中间留 2×GAP_CUT_GAP_DU 的缝
        assertEquals(Disc.CENTER - ArcBar.GAP_CUT_GAP_DU, left.right, 1e-3f)
        assertEquals(Disc.CENTER + ArcBar.GAP_CUT_GAP_DU, right.left, 1e-3f)
        assertEquals(-(left.left - Disc.CENTER), right.right - Disc.CENTER, 1e-3f)
        assertEquals(left.top, right.top, 1e-3f)
        assertEquals(left.bottom, right.bottom, 1e-3f)
        assertTrue(left.left >= gap.leftDu - 1e-3f)
        assertTrue(right.right <= gap.rightDu + 1e-3f)
        // 中缝处的包围盒底边就是该 x 处的弧高
        val dy = left.right - Disc.CENTER
        assertEquals(Disc.CENTER + kotlin.math.sqrt(gap.radiusDu * gap.radiusDu - dy * dy), left.bottom, 1e-3f)

        // 居中点（标签位置）落在各自半片内部、左右镜像对称
        val (lx, ly) = ArcBar.gapHalfCenter(thumb, main = true)
        val (rx, ry) = ArcBar.gapHalfCenter(thumb, main = false)
        assertEquals(2f * Disc.CENTER, lx + rx, 1e-2f)
        assertEquals(ly, ry, 1e-2f)
        assertTrue("左半居中点 x=$lx 不在 [${left.left}, ${left.right}]", lx > left.left && lx < left.right)
        assertTrue("左半居中点 y=$ly 不在 [${left.top}, ${left.bottom}]", ly > left.top && ly < left.bottom)
        // 居中点处月牙厚度足够放下 12.5sp 的标签（≥ 22du）
        val thickness = Disc.CENTER + kotlin.math.sqrt(thumb.radiusDu * thumb.radiusDu - (lx - Disc.CENTER) * (lx - Disc.CENTER)) - thumb.topDu
        assertTrue("标签处月牙厚度 $thickness 不足", thickness >= 22f)
    }
}

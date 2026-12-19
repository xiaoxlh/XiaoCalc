package com.xiaoxlh.xiaocalc.adaptive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.atan2

class ArcBarTest {
    @Test
    fun `四键弧段等角、对称、从左到右排列且互不重叠`() {
        val sectors = ArcBar.sectors(4)
        assertEquals(4, sectors.size)
        assertEquals(ArcBar.HALF_SWEEP_FOUR_DEG, -sectors.first().startDeg, 1e-3f)
        assertEquals(ArcBar.HALF_SWEEP_FOUR_DEG, sectors.last().endDeg, 1e-3f)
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
        // 4 键单键在中径处约 53du 宽
        val widthDu = ArcBar.arcLength(ArcBar.MID_RADIUS_DU, sectors[0].sweepDeg)
        assertTrue("单键弧长 $widthDu 应在 50~58du", widthDu in 50f..58f)
    }

    @Test
    fun `三键弧段居中且比四键收得更窄`() {
        val three = ArcBar.sectors(3)
        assertEquals(3, three.size)
        assertEquals(ArcBar.HALF_SWEEP_THREE_DEG, -three.first().startDeg, 1e-3f)
        assertEquals(ArcBar.HALF_SWEEP_THREE_DEG, three.last().endDeg, 1e-3f)
        assertEquals(0f, (three.first().startDeg + three.last().endDeg) / 2f, 1e-3f)
        for (s in three) assertEquals("三键张角应一致", three[0].sweepDeg, s.sweepDeg, 1e-3f)
        // 中间一段关于正下方对称
        assertEquals(0f, three[1].midDeg, 1e-3f)
        assertTrue(three[0].startDeg > ArcBar.sectors(4).first().startDeg)
    }

    @Test
    fun `包围盒包住整枚扇段、贴合紧凑且扇段全部在表盘内`() {
        for (count in listOf(3, 4)) {
            for (sector in ArcBar.sectors(count)) {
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
                        assertTrue("count=$count 点 ($x,$y) 距圆心 ${d}du 超出表盘", d <= Disc.RADIUS + 1e-3)
                    }
                    a += 0.25f
                }
                // 包围盒必须包住整枚扇段，且四边贴合（误差 < 0.2du）
                assertTrue("count=$count left ${b.left} > minX $minX", b.left <= minX + 0.2f)
                assertTrue("count=$count right ${b.right} < maxX $maxX", b.right >= maxX - 0.2f)
                assertTrue("count=$count top ${b.top} > minY $minY", b.top <= minY + 0.2f)
                assertTrue("count=$count bottom ${b.bottom} < maxY $maxY", b.bottom >= maxY - 0.2f)
                // 外沿与屏幕边至少留 4du
                assertTrue("count=$count 外沿贴边太近", Disc.RADIUS - ArcBar.OUTER_RADIUS_DU >= 4f)
            }
        }
    }

    @Test
    fun `弧段包围盒不侵入键盘区（圆屏布局）`() {
        val keypadBottom = WatchLayout.of(true).keypad.bottom
        for (sector in ArcBar.sectors(4)) {
            val b = ArcBar.bounds(sector)
            assertTrue("4 键弧段顶边 ${b.top} 高于键盘下沿 $keypadBottom", b.top >= keypadBottom + 2f)
        }
        val unitsBottom = WatchLayout.units(true).keypad.bottom
        for (sector in ArcBar.sectors(3)) {
            val b = ArcBar.bounds(sector)
            assertTrue("3 键弧段顶边 ${b.top} 高于键盘下沿 $unitsBottom", b.top >= unitsBottom + 2f)
        }
    }

    @Test
    fun `内容中心落在中径上且位于包围盒内部`() {
        for (count in listOf(3, 4)) {
            for (sector in ArcBar.sectors(count)) {
                val b = ArcBar.bounds(sector)
                val (cx, cy) = ArcBar.contentCenter(sector)
                val r = Math.hypot((cx - Disc.CENTER).toDouble(), (cy - Disc.CENTER).toDouble())
                assertEquals(ArcBar.MID_RADIUS_DU.toDouble(), r, 1e-2)
                assertTrue("count=$count 内容中心 x=$cx 不在 [${b.left}, ${b.right}]", cx > b.left && cx < b.right)
                assertTrue("count=$count 内容中心 y=$cy 不在 [${b.top}, ${b.bottom}]", cy > b.top && cy < b.bottom)
                val (dx, dy) = ArcBar.contentOffset(sector)
                assertEquals(cx - (b.left + b.right) / 2f, dx, 1e-3f)
                assertEquals(cy - (b.top + b.bottom) / 2f, dy, 1e-3f)
                // 包围盒中心出来的偏移不应离谱（小于 4du）
                assertTrue("count=$count 内容偏移过大 dx=$dx dy=$dy", abs(dx) < 4f && abs(dy) < 4f)
            }
        }
    }

    @Test
    fun `分段开关滑块分别落在所在半段内`() {
        for (count in listOf(3, 4)) {
            for (sector in ArcBar.sectors(count)) {
                val main = ArcBar.thumbSector(sector, main = true)
                val fx = ArcBar.thumbSector(sector, main = false)
                // 两滑块关于扇段中线对称
                assertEquals(sector.midDeg, (main.startDeg + fx.endDeg) / 2f, 1e-3f)
                assertEquals(sector.midDeg, (main.endDeg + fx.startDeg) / 2f, 1e-3f)
                assertEquals(main.midDeg, 2f * sector.midDeg - fx.midDeg, 1e-3f)
                assertTrue(main.startDeg >= sector.startDeg)
                assertTrue(main.endDeg < fx.startDeg)
                assertTrue(fx.endDeg <= sector.endDeg)
                assertTrue(main.sweepDeg > 5f)
                assertTrue(fx.sweepDeg > 5f)
                assertEquals(main.sweepDeg, fx.sweepDeg, 1e-3f)
                // 半段中心（标签位置）的极角落在对应滑块扇段内、半径为中径
                for (mainSide in listOf(true, false)) {
                    val (x, y) = ArcBar.halfCenter(sector, mainSide)
                    val angle = Math.toDegrees(
                        atan2((x - Disc.CENTER).toDouble(), (y - Disc.CENTER).toDouble()),
                    ).toFloat()
                    val t = if (mainSide) main else fx
                    assertTrue("count=$count 标签角 $angle 不在滑块 [${t.startDeg}, ${t.endDeg}]", angle in t.startDeg..t.endDeg)
                    val r = Math.hypot((x - Disc.CENTER).toDouble(), (y - Disc.CENTER).toDouble())
                    assertEquals(ArcBar.MID_RADIUS_DU.toDouble(), r, 1e-2)
                    // 标签点也在滑块包围盒内（[ArcSwitchHalf] 按包围盒做命中区）
                    val tb = ArcBar.bounds(t, ArcBar.INNER_RADIUS_DU + ArcBar.THUMB_RADIAL_INSET_DU, ArcBar.OUTER_RADIUS_DU - ArcBar.THUMB_RADIAL_INSET_DU)
                    assertTrue(x > tb.left && x < tb.right && y > tb.top && y < tb.bottom)
                }
            }
        }
    }
}

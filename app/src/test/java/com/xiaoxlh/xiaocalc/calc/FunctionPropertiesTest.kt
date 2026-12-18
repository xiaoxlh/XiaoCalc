package com.xiaoxlh.xiaocalc.calc

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class FunctionPropertiesTest {

    private fun facts(
        expression: String,
        angleUnit: AngleUnit = AngleUnit.DEG,
        xMin: String = "-10",
        xMax: String = "10",
    ): FunctionFacts {
        val min = BigDecimal(xMin)
        val max = BigDecimal(xMax)
        val analysis = FunctionAnalysis.analyze(expression, min, max, angleUnit)
        return FunctionProperties.describe(expression, min, max, angleUnit, analysis.samples, analysis.points)
    }

    @Test
    fun polynomial() {
        assertEquals(FunctionFacts("ℝ", "[-2, +∞)"), facts("x^2-2"))
        assertEquals(FunctionFacts("ℝ", "ℝ"), facts("x^3-3x"))
        assertEquals(FunctionFacts("ℝ", "[0, +∞)"), facts("x^2"))
    }

    @Test
    fun trig() {
        assertEquals(FunctionFacts("ℝ", "[-1, 1]"), facts("sin(x)", AngleUnit.RAD))
        // tan 的极点 ±π/2, ±3π/2, ±5π/2 在视窗 ±10 内
        val tan = facts("tan(x)", AngleUnit.RAD)
        assertEquals("ℝ", tan.range)
        assertEquals("x ≠ ±1.5708, ±4.7124, ±7.854", tan.domain)
    }

    @Test
    fun squareRoot() {
        assertEquals(FunctionFacts("x ≥ 0", "[0, +∞)"), facts("√(x)"))
        // 窗口内只有一段定义：√(9-x²) → [-3, 3]
        assertEquals(FunctionFacts("-3 ≤ x ≤ 3", "[0, 3]"), facts("√(9-x^2)"))
    }

    @Test
    fun logarithm() {
        assertEquals(FunctionFacts("x > 0", "ℝ"), facts("ln(x)"))
        // 窗口不覆盖定义域边界时仍会向外探到边界 0，因此值域是 ln 的全局值域 ℝ
        assertEquals(FunctionFacts("x > 0", "ℝ"), facts("ln(x)", xMin = "0.25", xMax = "10"))
    }

    @Test
    fun reciprocal() {
        assertEquals(FunctionFacts("x ≠ 0", "ℝ"), facts("1/x"))
        assertEquals(FunctionFacts("x ≠ 0", "(0, +∞)"), facts("1/x^2"))
    }

    @Test
    fun exponential() {
        assertEquals(FunctionFacts("ℝ", "(0, +∞)"), facts("e^x"))
    }

    @Test
    fun reciprocalQuadratic() {
        // 1/(1+x²)：1 → 0
        assertEquals(FunctionFacts("ℝ", "(0, 1]"), facts("1/(1+x^2)"))
    }

    @Test
    fun blank() {
        assertEquals(FunctionFacts("—", "—"), facts(""))
    }

    @Test
    fun sqrtOfNegative() {
        // 窗口内恒无定义
        val f = facts("√(x)-√(x)", xMin = "-10", xMax = "-1")
        assertEquals(FunctionFacts("窗口内无定义", "—"), f)
    }
}

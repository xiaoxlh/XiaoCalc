package com.xiaoxlh.xiaocalc.calc

import java.math.BigDecimal
import java.math.RoundingMode

/** 函数图像页显示的「定义域 / 值域」文字 */
data class FunctionFacts(
    val domain: String,
    val range: String,
)

/**
 * 数值估计函数的定义域与值域（按当前视窗附近看到的行为描述）。
 *
 * 定义域：以视窗内的采样为骨架；无定义段与极点用二分法定位边界，视窗两端再向外推几倍
 * 判断是否真的延伸到 ±∞；相邻两段的公共断点（如 1/x 的 0、tan 的 π/2+kπ）合并成一个排除值。
 * 值域：取采样值、极值点、闭边界值，以及开边界 / 无穷远的极限（0 或 ±∞）。
 */
object FunctionProperties {
    private val ZERO: BigDecimal = BigDecimal.ZERO
    private val ONE: BigDecimal = BigDecimal.ONE
    private val HALF: BigDecimal = BigDecimal("0.5")
    private val TWO: BigDecimal = BigDecimal("2")
    private val NEG_ONE: BigDecimal = BigDecimal("-1")
    private val BIG: BigDecimal = BigDecimal("1E12")
    private val TOO_BIG: BigDecimal = BigDecimal("1E2000")
    private val WIDE: BigDecimal = BigDecimal("1E7")
    private val TINY: BigDecimal = BigDecimal("1E-4")
    private val PROBE_STEPS = listOf("0.25", "1", "4", "16", "64", "256").map { BigDecimal(it) }
    private val EPS_STEPS = listOf("1E-5", "1E-7", "1E-9", "1E-11").map { BigDecimal(it) }
    private val SUPERSCRIPTS = mapOf(
        '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
        '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹', '-' to '⁻',
    )

    private class Edge(val value: BigDecimal, val closed: Boolean)

    private class Run(
        val start: Int,
        val end: Int,
        val lo: Edge?,
        val hi: Edge?,
        val holes: List<BigDecimal> = emptyList(),
    )

    private class LimitInfo {
        var plusInf = false
        var minusInf = false
        var zeroSign = 0
        val values = ArrayList<BigDecimal>()
    }

    fun describe(
        expression: String,
        xMin: BigDecimal,
        xMax: BigDecimal,
        angleUnit: AngleUnit,
        samples: List<Sample>,
        points: List<NotablePoint>,
    ): FunctionFacts {
        if (expression.isBlank()) return FunctionFacts("—", "—")
        val span = Dec.sub(xMax, xMin)
        if (span.signum() <= 0 || samples.size < 3) return FunctionFacts("—", "—")
        val runs = buildRuns(expression, angleUnit, span, samples)
        if (runs.isEmpty()) return FunctionFacts("窗口内无定义", "—")
        val extended = runs.map { run ->
            extendEdges(
                expression = expression,
                xMin = xMin,
                xMax = xMax,
                span = span,
                angleUnit = angleUnit,
                run = run,
                lastIndex = samples.lastIndex,
            )
        }
        val merged = mergeRuns(extended, span)
        return FunctionFacts(
            domain = domainText(merged, span),
            range = rangeText(expression, xMin, xMax, span, angleUnit, samples, points, merged),
        )
    }

    // ---------------------------------------------------------------- 定义域

    private fun buildRuns(
        expression: String,
        angleUnit: AngleUnit,
        span: BigDecimal,
        samples: List<Sample>,
    ): List<Run> {
        val n = samples.size
        val runs = mutableListOf<Run>()
        var lo: Edge? = null
        var i = 0
        while (i < n) {
            if (samples[i].y == null) {
                i++
                continue
            }
            // 前一个采样无定义：这里是一个定义段的起点，二分定位它的左边界
            if (i > 0 && samples[i - 1].y == null) {
                lo = boundaryBetween(expression, samples[i].x, samples[i - 1].x, angleUnit, span)
            }
            var end = i
            var hi: Edge? = null
            while (end + 1 < n) {
                val next = samples[end + 1]
                if (next.y == null) {
                    hi = boundaryBetween(expression, samples[end].x, next.x, angleUnit, span)
                    break
                }
                val pole = poleBetween(expression, samples[end], next, angleUnit, span)
                if (pole != null) {
                    hi = Edge(pole, closed = false)
                    break
                }
                end++
            }
            runs += Run(i, end, lo, hi)
            lo = hi
            i = end + 1
        }
        return runs
    }

    /** 一侧有定义（definedX）、另一侧无定义（undefinedX）时，二分定位边界 */
    private fun boundaryBetween(
        expression: String,
        definedX: BigDecimal,
        undefinedX: BigDecimal,
        angleUnit: AngleUnit,
        span: BigDecimal,
    ): Edge {
        var defined = definedX
        var undefined = undefinedX
        repeat(80) {
            val mid = Dec.div(Dec.add(defined, undefined), TWO)
            if (raw(expression, mid, angleUnit) != null) defined = mid else undefined = mid
        }
        val dir = if (defined > undefined) ONE else NEG_ONE
        return Edge(defined, boundaryClosed(expression, defined, dir, angleUnit, span))
    }

    /** 边界点本身是否包含在定义域里：从域内靠近边界，看极限是否有限且收敛 */
    private fun boundaryClosed(
        expression: String,
        boundary: BigDecimal,
        dir: BigDecimal,
        angleUnit: AngleUnit,
        span: BigDecimal,
    ): Boolean {
        val far = raw(
            expression,
            Dec.add(boundary, Dec.mul(span, BigDecimal("1E-5")).multiply(dir)),
            angleUnit,
        ) ?: return false
        val near = raw(
            expression,
            Dec.add(boundary, Dec.mul(span, BigDecimal("1E-9")).multiply(dir)),
            angleUnit,
        ) ?: return false
        if (far.abs() > BIG || near.abs() > BIG) return false
        val diff = Dec.sub(near, far).abs()
        return diff <= Dec.mul(far.abs().max(ONE), HALF)
    }

    /**
     * 相邻两个采样点之间是否夹着一个极点（值变号且 1/f 过零、两侧 |f| 很大）。
     * 普通的变号（零点）返回 null。
     */
    private fun poleBetween(
        expression: String,
        left: Sample,
        right: Sample,
        angleUnit: AngleUnit,
        span: BigDecimal,
    ): BigDecimal? {
        val yl = left.y ?: return null
        val yr = right.y ?: return null
        if (yl.signum() * yr.signum() >= 0) return null
        var lo = left.x
        var hi = right.x
        var loSign = yl.signum()
        repeat(90) {
            val mid = Dec.div(Dec.add(lo, hi), TWO)
            val value = raw(expression, mid, angleUnit) ?: return mid
            val sign = value.signum()
            if (sign == 0) return null
            if (sign != loSign) hi = mid else {
                lo = mid
                loSign = sign
            }
        }
        val root = Dec.div(Dec.add(lo, hi), TWO)
        val eps = Dec.mul(span, BigDecimal("1E-7"))
        val before = raw(expression, Dec.sub(root, eps), angleUnit) ?: return root
        val after = raw(expression, Dec.add(root, eps), angleUnit) ?: return root
        return if (maxOf(before.abs(), after.abs()) > BigDecimal("100")) root else null
    }

    /** 视窗边缘的那一段是否真的延伸到 −∞ / +∞；若边缘外很快无定义则定位其边界 */
    private fun extendEdges(
        expression: String,
        xMin: BigDecimal,
        xMax: BigDecimal,
        span: BigDecimal,
        angleUnit: AngleUnit,
        run: Run,
        lastIndex: Int,
    ): Run {
        var lo = run.lo
        var hi = run.hi
        if (run.start == 0 && lo == null) lo = probeOutward(expression, xMin, span, angleUnit, towardNegative = true)
        if (run.end == lastIndex && hi == null) hi = probeOutward(expression, xMax, span, angleUnit, towardNegative = false)
        return Run(run.start, run.end, lo, hi, run.holes)
    }

    private fun probeOutward(
        expression: String,
        edge: BigDecimal,
        span: BigDecimal,
        angleUnit: AngleUnit,
        towardNegative: Boolean,
    ): Edge? {
        var lastDefined: BigDecimal? = null
        for (step in PROBE_STEPS) {
            val delta = Dec.mul(span, step)
            val x = if (towardNegative) Dec.sub(edge, delta) else Dec.add(edge, delta)
            if (raw(expression, x, angleUnit) != null) {
                lastDefined = x
            } else {
                return boundaryBetween(expression, lastDefined ?: edge, x, angleUnit, span)
            }
        }
        return null
    }

    /** 把被同一断点隔开的两段合并成一个带「排除点」的区间（如 x ≠ 0） */
    private fun mergeRuns(runs: List<Run>, span: BigDecimal): List<Run> {
        val out = mutableListOf<Run>()
        val tol = Dec.mul(span, BigDecimal("1E-6"))
        for (run in runs) {
            val last = out.lastOrNull()
            if (last != null && last.hi != null && run.lo != null &&
                !last.hi.closed && !run.lo.closed &&
                Dec.sub(run.lo.value, last.hi.value).abs() <= tol
            ) {
                val hole = Dec.div(Dec.add(last.hi.value, run.lo.value), TWO)
                out[out.lastIndex] = Run(last.start, run.end, last.lo, run.hi, last.holes + hole + run.holes)
            } else {
                out += run
            }
        }
        return out
    }

    private fun domainText(runs: List<Run>, span: BigDecimal): String {
        if (runs.size == 1) return runText(runs[0], span)
        val parts = runs.map { runText(it, span) }
        val joiner = if (parts.all { it.startsWith("x") }) " 或 " else " ∪ "
        return parts.joinToString(joiner)
    }

    private fun runText(run: Run, span: BigDecimal): String {
        val lo = run.lo
        val hi = run.hi
        if (lo == null && hi == null) {
            return if (run.holes.isEmpty()) "ℝ" else "x ≠ " + holesText(run.holes, span)
        }
        if (lo != null && hi != null) {
            return num(lo.value) + (if (lo.closed) " ≤ " else " < ") + "x" +
                (if (hi.closed) " ≤ " else " < ") + num(hi.value)
        }
        if (lo != null) return "x " + (if (lo.closed) "≥ " else "> ") + num(lo.value)
        return "x " + (if (hi!!.closed) "≤ " else "< ") + num(hi.value)
    }

    private fun holesText(holes: List<BigDecimal>, span: BigDecimal): String {
        val sorted = holes.sortedBy { it.abs() }
        val used = BooleanArray(sorted.size)
        val tol = Dec.mul(span, BigDecimal("1E-6"))
        val parts = mutableListOf<String>()
        for (i in sorted.indices) {
            if (used[i]) continue
            used[i] = true
            val hole = sorted[i]
            if (hole.signum() == 0) {
                parts += "0"
                continue
            }
            var paired = false
            for (j in i + 1 until sorted.size) {
                if (used[j]) continue
                if (Dec.sub(sorted[j], hole.negate()).abs() <= tol) {
                    used[j] = true
                    parts += "±" + num(hole.abs())
                    paired = true
                    break
                }
            }
            if (!paired) parts += num(hole)
        }
        return if (parts.size <= 3) parts.joinToString(", ") else parts.take(3).joinToString(", ") + " 等"
    }

    // ---------------------------------------------------------------- 值域

    private fun rangeText(
        expression: String,
        xMin: BigDecimal,
        xMax: BigDecimal,
        span: BigDecimal,
        angleUnit: AngleUnit,
        samples: List<Sample>,
        points: List<NotablePoint>,
        runs: List<Run>,
    ): String {
        val candidates = ArrayList<BigDecimal>()
        samples.forEach { it.y?.let { y -> candidates += y } }
        points.forEach { candidates += it.y }
        for (run in runs) {
            run.lo?.takeIf { it.closed }?.let { edge ->
                raw(expression, edge.value, angleUnit)?.let { candidates += it }
            }
            run.hi?.takeIf { it.closed }?.let { edge ->
                raw(expression, edge.value, angleUnit)?.let { candidates += it }
            }
        }
        if (candidates.isEmpty()) return "—"

        var plusInf = false
        var minusInf = false
        var zeroSign = 0

        // 开边界 / 极点两侧：看函数是否发散
        fun probeOpen(boundary: BigDecimal, dir: BigDecimal) {
            var first: BigDecimal? = null
            var last: BigDecimal? = null
            for (step in EPS_STEPS) {
                val x = Dec.add(boundary, Dec.mul(span, step).multiply(dir))
                val value = raw(expression, x, angleUnit) ?: continue
                if (first == null) first = value
                last = value
            }
            val f = first ?: return
            val l = last ?: return
            val growth = l.abs() > f.abs() + BigDecimal("5")
            if (l.abs() > BIG || growth) {
                if (l.signum() > 0) plusInf = true else minusInf = true
            }
        }
        for (run in runs) {
            run.lo?.takeIf { !it.closed }?.let { probeOpen(it.value, ONE) }
            run.hi?.takeIf { !it.closed }?.let { probeOpen(it.value, NEG_ONE) }
            run.holes.forEach { hole ->
                probeOpen(hole, ONE)
                probeOpen(hole, NEG_ONE)
            }
        }

        val windowScale = candidates.maxOf { it.abs() }.max(ONE)

        // 视窗两端：向 ±∞ 方向探测
        for (run in runs) {
            if (run.lo == null) {
                val xs = (1..4).map { Dec.sub(xMin, Dec.mul(span, BigDecimal(1 shl (it - 1)))) }
                val info = probeLimit(expression, xs, angleUnit, windowScale)
                if (info.plusInf) plusInf = true
                if (info.minusInf) minusInf = true
                if (info.zeroSign != 0) zeroSign = info.zeroSign
                candidates += info.values
            }
            if (run.hi == null) {
                val xs = (1..4).map { Dec.add(xMax, Dec.mul(span, BigDecimal(1 shl (it - 1)))) }
                val info = probeLimit(expression, xs, angleUnit, windowScale)
                if (info.plusInf) plusInf = true
                if (info.minusInf) minusInf = true
                if (info.zeroSign != 0) zeroSign = info.zeroSign
                candidates += info.values
            }
        }

        var low = candidates.minOrNull()!!
        var high = candidates.maxOrNull()!!
        if (plusInf && minusInf) return "ℝ"
        if (plusInf) {
            if (zeroSign > 0 && low.signum() > 0) return "(0, +∞)"
            return "[${num(low)}, +∞)"
        }
        if (minusInf) {
            if (zeroSign < 0 && high.signum() < 0) return "(-∞, 0)"
            return "(-∞, ${num(high)}]"
        }
        var lowClosed = true
        var highClosed = true
        if (zeroSign > 0 && low.signum() > 0) {
            low = ZERO
            lowClosed = false
        }
        if (zeroSign < 0 && high.signum() < 0) {
            high = ZERO
            highClosed = false
        }
        return (if (lowClosed) "[" else "(") + num(low) + ", " + num(high) + (if (highClosed) "]" else ")")
    }

    private fun probeLimit(
        expression: String,
        xs: List<BigDecimal>,
        angleUnit: AngleUnit,
        windowScale: BigDecimal,
    ): LimitInfo {
        val info = LimitInfo()
        val defined = xs.map { raw(expression, it, angleUnit) }
            .takeWhile { it != null }
            .filterNotNull()
        if (defined.isEmpty()) return info
        info.values += defined
        val first = defined.first()
        if (first.abs() > windowScale.multiply(BigDecimal("5")) && first.abs() > BigDecimal("50")) {
            if (first.signum() > 0) info.plusInf = true else info.minusInf = true
            return info
        }
        if (defined.size < 3) return info
        val increasing = (0 until defined.size - 1).all { defined[it + 1] > defined[it] }
        val decreasing = (0 until defined.size - 1).all { defined[it + 1] < defined[it] }
        val lastAbs = defined.last().abs()
        val firstAbs = defined.first().abs()
        val approachingZero = lastAbs <= firstAbs.multiply(BigDecimal("0.2")) || lastAbs < BigDecimal("1E-6")
        if (increasing) {
            val lastStep = Dec.sub(defined.last(), defined[defined.size - 2])
            val firstStep = Dec.sub(defined[1], defined[0])
            if (lastStep > Dec.mul(firstStep, HALF) && lastStep > BigDecimal("1E-9")) info.plusInf = true
            if (approachingZero) info.zeroSign = -1
        } else if (decreasing) {
            val lastStep = Dec.sub(defined[defined.size - 2], defined.last())
            val firstStep = Dec.sub(defined[0], defined[1])
            if (lastStep > Dec.mul(firstStep, HALF) && lastStep > BigDecimal("1E-9") && lastAbs > BigDecimal("1E-3")) {
                info.minusInf = true
            }
            if (approachingZero) info.zeroSign = 1
        }
        return info
    }

    // ---------------------------------------------------------------- 求值

    /**
     * 与 [FunctionAnalysis] 不同，这里不把 |y| > 1e30 当作无定义：
     * 趋近极点/无穷时的大值正是判断发散所需的信号，只把超出 BigDecimal 合理范围的极端值截断。
     */
    private fun raw(expression: String, x: BigDecimal, angleUnit: AngleUnit): BigDecimal? {
        val value = try {
            ExpressionEvaluator(expression, angleUnit, mapOf("x" to x)).evaluate()
        } catch (_: CalcException) {
            return null
        } catch (_: ArithmeticException) {
            return null
        }
        if (value.abs() > TOO_BIG) return if (value.signum() > 0) TOO_BIG else TOO_BIG.negate()
        return value
    }

    // ---------------------------------------------------------------- 数字格式

    private fun num(value: BigDecimal): String {
        val abs = value.abs()
        if (abs.signum() == 0) return "0"
        if (abs >= WIDE) return sci(value)
        val rounded = value.setScale(4, RoundingMode.HALF_UP).stripTrailingZeros()
        if (rounded.signum() == 0) return "0"
        if (rounded.abs() < TINY) return sci(value)
        var text = rounded.toPlainString()
        if (text.contains('.')) text = text.trimEnd('0').trimEnd('.')
        return text
    }

    private fun sci(value: BigDecimal): String {
        val stripped = value.stripTrailingZeros()
        val exponent = stripped.precision() - stripped.scale() - 1
        val mantissa = stripped.movePointLeft(exponent).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros()
        return mantissa.toPlainString() + "×10" + exponent.toString().map { SUPERSCRIPTS[it] ?: it }.joinToString("")
    }
}

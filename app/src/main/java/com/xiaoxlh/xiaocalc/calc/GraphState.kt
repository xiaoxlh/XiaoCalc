package com.xiaoxlh.xiaocalc.calc

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.math.BigDecimal

data class GraphFunction(val expression: String) {
    val isDrawable: Boolean get() = expression.isNotBlank()
}

class GraphState {
    var functions: List<GraphFunction> by mutableStateOf(listOf(GraphFunction("")))
        private set

    var editing: Int by mutableStateOf(0)
        private set

    var xMin: BigDecimal by mutableStateOf(BigDecimal("-10"))
        private set
    var xMax: BigDecimal by mutableStateOf(BigDecimal("10"))
        private set

    var yMin: BigDecimal by mutableStateOf(BigDecimal("-10"))
        private set
    var yMax: BigDecimal by mutableStateOf(BigDecimal("10"))
        private set

    var selected: Int by mutableStateOf(0)
        private set

    /**
     * 点按图表 / 「求 y(x)」选中的横坐标，与 [selected] 互斥。
     * 为 null 表示图上没有光标，读数区显示 [selected] 对应的可标注点。
     */
    var cursorX: BigDecimal? by mutableStateOf(null)
        private set

    /** false once the user pans or zooms; resetView() turns it back on */
    var autoFit: Boolean by mutableStateOf(true)
        private set

    val span: BigDecimal get() = Dec.sub(xMax, xMin)
    val ySpan: BigDecimal get() = Dec.sub(yMax, yMin)

    val input: String get() = functions.getOrNull(editing)?.expression.orEmpty()

    val drawable: List<GraphFunction> get() = functions.filter { it.isDrawable }

    val activeCurve: Int
        get() = if (functions.getOrNull(editing)?.isDrawable == true) {
            functions.take(editing).count { it.isDrawable }
        } else {
            -1
        }

    fun clear() {
        setExpression("")
        selected = 0
        cursorX = null
    }

    fun setExpression(text: String) {
        update(editing, text)
    }

    fun update(index: Int, text: String) {
        if (index !in functions.indices) return
        if (functions[index].expression != text) {
            functions = functions.toMutableList().also { it[index] = GraphFunction(text) }
        }
        editing = index
        selected = 0
        cursorX = null
    }

    fun selectFunction(index: Int) {
        editing = index.coerceIn(0, functions.lastIndex)
        selected = 0
        cursorX = null
    }

    fun addFunction(): Boolean {
        // reuse a trailing blank row instead of stacking empty ones
        if (functions.size >= MAX_FUNCTIONS) return false
        if (functions.last().isDrawable) {
            functions = functions + GraphFunction("")
        }
        editing = functions.lastIndex
        selected = 0
        cursorX = null
        return true
    }

    fun removeFunction(index: Int) {
        if (functions.size <= 1) {
            if (index == editing.coerceIn(0, functions.lastIndex)) clear()
            return
        }
        if (index !in functions.indices) return
        functions = functions.toMutableList().also { it.removeAt(index) }
        editing = editing.coerceIn(0, functions.lastIndex)
        selected = 0
        cursorX = null
    }

    /** 点中可标注点：高亮它，并收起点选的光标 */
    fun selectPoint(index: Int) {
        if (index < 0) return
        selected = index
        cursorX = null
    }

    /** 在图上放置 / 更新光标（由点按采样点或「求 y(x)」得到） */
    fun setCursor(x: BigDecimal) {
        cursorX = x
        selected = 0
    }

    fun clearCursor() {
        cursorX = null
    }

    /** 查询得到的 x 在视野外时，把视图平移到以它为中心，纵向按新窗口重新拟合 */
    fun revealX(x: BigDecimal) {
        if (x >= xMin && x <= xMax) return
        val half = Dec.div(span, BigDecimal("2"))
        xMin = Dec.sub(x, half)
        xMax = Dec.add(x, half)
        autoFit = true
    }

    fun panBy(xFraction: Float, yFraction: Float) {
        if (xFraction == 0f && yFraction == 0f) return
        if (xFraction.isNaN() || yFraction.isNaN()) return
        val dx = Dec.mul(span, fraction(xFraction))
        val dy = Dec.mul(ySpan, fraction(yFraction))
        xMin = Dec.sub(xMin, dx)
        xMax = Dec.sub(xMax, dx)
        yMin = Dec.add(yMin, dy)
        yMax = Dec.add(yMax, dy)
        autoFit = false
        selected = 0
    }

    fun zoomAt(factor: Float, xFraction: Float = 0.5f, yFraction: Float = 0.5f) {
        if (!factor.isFinite() || factor <= 0f || factor == 1f) return
        // capture the ratio before xMin/xMax change: span is a computed property
        val ratio = Dec.div(ySpan, span)
        val next = Dec.mul(span, fraction(1f / factor)).max(MIN_SPAN).min(MAX_SPAN)
        val ax = Dec.add(xMin, Dec.mul(span, fraction(xFraction)))
        val ay = Dec.add(yMin, Dec.mul(ySpan, fraction(yFraction)))
        xMin = Dec.sub(ax, Dec.mul(next, fraction(xFraction)))
        xMax = Dec.add(xMin, next)
        val nextY = Dec.mul(next, ratio)
        yMin = Dec.sub(ay, Dec.mul(nextY, fraction(yFraction)))
        yMax = Dec.add(yMin, nextY)
        autoFit = false
        selected = 0
    }

    fun zoom(factor: Int) {
        if (factor == 0 || factor == 1 || factor == -1) return
        zoomAt(if (factor > 0) factor.toFloat() else 1f / (-factor).toFloat())
    }

    fun fitY(low: BigDecimal, high: BigDecimal) {
        if (low >= high) return
        yMin = low
        yMax = high
        selected = 0
    }

    fun resetView() {
        xMin = DEFAULT_X_MIN
        xMax = DEFAULT_X_MAX
        yMin = BigDecimal("-10")
        yMax = BigDecimal("10")
        autoFit = true
        selected = 0
        cursorX = null
    }

    fun selectNext(count: Int) {
        if (count <= 0) return
        selected = (selected + 1) % count
        cursorX = null
    }

    fun selectPrevious(count: Int) {
        if (count <= 0) return
        selected = (selected - 1 + count) % count
        cursorX = null
    }

    fun clampSelection(count: Int): Int = selected.coerceIn(0, (count - 1).coerceAtLeast(0))

    private fun fraction(value: Float): BigDecimal =
        if (!value.isFinite()) Dec.ZERO else BigDecimal.valueOf(value.toDouble())

    companion object {
        const val MAX_FUNCTIONS = 9
        val DEFAULT_X_MIN: BigDecimal = BigDecimal("-10")
        val DEFAULT_X_MAX: BigDecimal = BigDecimal("10")
        private val MIN_SPAN: BigDecimal = BigDecimal("0.002")
        private val MAX_SPAN: BigDecimal = BigDecimal("2000000")
    }
}

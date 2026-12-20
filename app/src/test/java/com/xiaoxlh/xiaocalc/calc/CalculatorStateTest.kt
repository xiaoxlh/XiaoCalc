package com.xiaoxlh.xiaocalc.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorStateTest {
    private val settingsStore = InMemorySettingsStore()
    private val historyStore = InMemoryHistoryStore()
    private var clock = 1_000L

    private fun state(): CalculatorState = CalculatorState(settingsStore, historyStore) { clock++ }

    private fun CalculatorState.type(text: String) {
        for (c in text) {
            when (c) {
                in '0'..'9' -> onKey(CalcKey.Digit(c))
                '.' -> onKey(CalcKey.Dot)
                '+' -> onKey(CalcKey.Plus)
                '-' -> onKey(CalcKey.Minus)
                '×' -> onKey(CalcKey.Times)
                '÷' -> onKey(CalcKey.Divide)
                '^' -> onKey(CalcKey.Power)
                '%' -> onKey(CalcKey.Percent)
                '!' -> onKey(CalcKey.Factorial)
                '(' -> onKey(CalcKey.LParen)
                ')' -> onKey(CalcKey.RParen)
                '√' -> onKey(CalcKey.SquareRoot)
                'π' -> onKey(CalcKey.Pi)
                'e' -> onKey(CalcKey.Euler)
                else -> error("测试不支持键入 $c")
            }
        }
    }

    @Test
    fun `前导零被替换而不是叠加`() {
        val s = state()
        s.type("05")
        assertEquals("5", s.expression)
    }

    @Test
    fun `小数点不会重复且自动补零`() {
        val s = state()
        s.type("1..5")
        assertEquals("1.5", s.expression)
        val t = state()
        t.type(".5")
        assertEquals("0.5", t.expression)
    }

    @Test
    fun `连续按运算符会替换而不是静默吞掉`() {
        val s = state()
        s.type("5×÷")
        assertEquals("5÷", s.expression)
    }

    @Test
    fun `只允许负号作为开头`() {
        val s = state()
        s.onKey(CalcKey.Plus)
        assertEquals("", s.expression)
        s.onKey(CalcKey.Minus)
        assertEquals("-", s.expression)
    }

    @Test
    fun `后缀运算符前必须有操作数`() {
        val s = state()
        s.type("5+")
        s.onKey(CalcKey.Percent)
        assertEquals("5+", s.expression)
        s.type("20")
        s.onKey(CalcKey.Percent)
        assertEquals("5+20%", s.expression)
    }

    @Test
    fun `右括号需要匹配左括号且不能紧跟运算符`() {
        val s = state()
        s.onKey(CalcKey.RParen)
        assertEquals("", s.expression)
        s.type("(2+")
        s.onKey(CalcKey.RParen)
        assertEquals("(2+", s.expression)
        s.type("3)")
        assertEquals("(2+3)", s.expression)
    }

    @Test
    fun `退格整体删除函数名`() {
        val s = state()
        s.onKey(CalcKey.Fn("sin"))
        assertEquals("sin(", s.expression)
        s.onKey(CalcKey.Backspace)
        assertEquals("", s.expression)
    }

    @Test
    fun `长度上限生效`() {
        val s = state()
        repeat(200) { s.onKey(CalcKey.Digit('9')) }
        assertTrue(s.expression.length <= CalcEngine.MAX_LENGTH)
    }

    @Test
    fun `基本求值`() {
        val s = state()
        s.type("12+3")
        s.onKey(CalcKey.Equals)
        assertEquals("15", s.resultText)
        assertNull(s.error)
        assertTrue(s.justEvaluated)
    }

    @Test
    fun `求值后按运算符用数值续算`() {
        val s = state()
        s.type("2+3")
        s.onKey(CalcKey.Equals)
        s.onKey(CalcKey.Times)
        assertEquals("5×", s.expression)
        s.type("4")
        s.onKey(CalcKey.Equals)
        assertEquals("20", s.resultText)
    }

    @Test
    fun `千分位结果续算不会污染解析器`() {
        val s = state()
        s.type("1234567+0")
        s.onKey(CalcKey.Equals)
        assertEquals("1,234,567", s.resultText)
        s.onKey(CalcKey.Plus)
        s.type("1")
        s.onKey(CalcKey.Equals)
        assertEquals("1,234,568", s.resultText)
    }

    @Test
    fun `保留根号时按键流程能化简根式`() {
        val s = state()
        s.updateSettings { it.copy(keepRoot = true) }
        s.type("√8")
        s.onKey(CalcKey.Equals)
        assertEquals("2√2", s.resultText)
    }

    @Test
    fun `保留根号时完全平方数直接开出整数`() {
        val s = state()
        s.updateSettings { it.copy(keepRoot = true) }
        s.type("√9")
        s.onKey(CalcKey.Equals)
        assertEquals("3", s.resultText)
    }

    @Test
    fun `保留根号时带系数的根式`() {
        val s = state()
        s.updateSettings { it.copy(keepRoot = true) }
        s.type("2×√18")
        s.onKey(CalcKey.Equals)
        assertEquals("6√2", s.resultText)
    }

    @Test
    fun `符号化结果续算使用数值而不是显示串`() {
        val s = state()
        s.updateSettings { it.copy(keepSymbols = true) }
        s.type("2×π")
        s.onKey(CalcKey.Equals)
        assertEquals("2π", s.resultText)
        s.onKey(CalcKey.Divide)
        s.type("2")
        s.onKey(CalcKey.Equals)
        assertEquals("3.141592653589793", s.resultText)
    }

    @Test
    fun `求值后按数字开始新算式`() {
        val s = state()
        s.type("2+3")
        s.onKey(CalcKey.Equals)
        s.onKey(CalcKey.Digit('7'))
        assertEquals("7", s.expression)
        assertEquals("", s.resultText)
    }

    @Test
    fun `角度单位设置影响三角函数`() {
        val s = state()
        s.updateSettings { it.copy(angleUnit = AngleUnit.RAD) }
        s.onKey(CalcKey.Fn("sin"))
        s.type("π÷2")
        s.onKey(CalcKey.Equals)
        assertEquals("1", s.resultText)
    }

    @Test
    fun `除以零报错且不写入结果`() {
        val s = state()
        s.type("5÷0")
        s.onKey(CalcKey.Equals)
        assertEquals(CalcError.DIVIDE_BY_ZERO, s.error)
        assertEquals("", s.resultText)
        assertTrue(s.history.isEmpty())
    }

    @Test
    fun `报错后仍可退格修正`() {
        val s = state()
        s.type("5÷0")
        s.onKey(CalcKey.Equals)
        assertNotNull(s.error)
        s.onKey(CalcKey.Backspace)
        assertEquals("5÷", s.expression)
        s.type("2")
        s.onKey(CalcKey.Equals)
        assertEquals("2.5", s.resultText)
        assertNull(s.error)
    }

    @Test
    fun `按任意键清除上一次错误`() {
        val s = state()
        s.type("5÷0")
        s.onKey(CalcKey.Equals)
        s.onKey(CalcKey.Digit('1'))
        assertNull(s.error)
    }

    @Test
    fun `历史结构化并持久化`() {
        val s = state()
        s.type("1+1")
        s.onKey(CalcKey.Equals)
        s.type("2×3")
        s.onKey(CalcKey.Equals)
        assertEquals(2, s.history.size)
        assertEquals("2×3", s.history[0].expression)
        assertEquals("6", s.history[0].result)
        val restored = CalculatorState(settingsStore, historyStore) { clock++ }
        assertEquals(2, restored.history.size)
        assertEquals("1+1", restored.history[1].expression)
    }

    @Test
    fun `历史回填表达式`() {
        val s = state()
        s.type("2^10")
        s.onKey(CalcKey.Equals)
        val entry = s.history.first()
        s.clearAll()
        s.reuse(entry)
        assertEquals("2^10", s.expression)
    }

    @Test
    fun `删除单条历史只删那一条并落盘`() {
        val s = state()
        s.type("1+1")
        s.onKey(CalcKey.Equals)
        s.type("2×3")
        s.onKey(CalcKey.Equals)
        s.type("3+3")
        s.onKey(CalcKey.Equals)
        assertEquals(3, s.history.size)
        val middle = s.history[1]
        s.removeHistory(middle)
        assertEquals(2, s.history.size)
        assertEquals("3+3", s.history[0].expression)
        assertEquals("1+1", s.history[1].expression)
        assertEquals(2, historyStore.loadEntries().size)
        assertTrue(historyStore.loadEntries().none { it == middle })
    }

    @Test
    fun `删除不存在的历史不会改动任何东西`() {
        val s = state()
        s.type("1+1")
        s.onKey(CalcKey.Equals)
        s.removeHistory(HistoryEntry("不存在的", "0", 999L))
        assertEquals(1, s.history.size)
        assertEquals(1, historyStore.loadEntries().size)
    }

    @Test
    fun `清空历史会落盘`() {
        val s = state()
        s.type("1+1")
        s.onKey(CalcKey.Equals)
        s.clearHistory()
        assertTrue(s.history.isEmpty())
        assertTrue(historyStore.loadEntries().isEmpty())
    }

    @Test
    fun `撤销删除会按原位置插回并落盘`() {
        val s = state()
        s.type("1+1")
        s.onKey(CalcKey.Equals)
        s.type("2×3")
        s.onKey(CalcKey.Equals)
        s.type("3+3")
        s.onKey(CalcKey.Equals)
        val middle = s.history[1]
        s.removeHistory(middle)
        assertEquals(2, s.history.size)
        s.restoreHistory(middle, 1)
        assertEquals(3, s.history.size)
        assertEquals("3+3", s.history[0].expression)
        assertEquals("2×3", s.history[1].expression)
        assertEquals("1+1", s.history[2].expression)
        val saved = historyStore.loadEntries()
        assertEquals(3, saved.size)
        assertEquals("2×3", saved[1].expression)
    }

    @Test
    fun `撤销删除时越界索引收拢到末尾`() {
        val s = state()
        s.type("1+1")
        s.onKey(CalcKey.Equals)
        val only = s.history.first()
        s.removeHistory(only)
        s.restoreHistory(only, 99)
        assertEquals(listOf(only), s.history.toList())
        assertEquals(listOf(only), historyStore.loadEntries())
    }

    @Test
    fun `撤销已恢复的条目不会重复插入`() {
        val s = state()
        s.type("1+1")
        s.onKey(CalcKey.Equals)
        val entry = s.history.first()
        s.removeHistory(entry)
        s.restoreHistory(entry, -3)
        s.restoreHistory(entry, 0)
        assertEquals(1, s.history.size)
        assertEquals(entry, s.history.first())
        assertEquals(1, historyStore.loadEntries().size)
    }

    @Test
    fun `设置变更会持久化`() {
        val s = state()
        s.updateSettings { it.copy(keepRoot = true, haptics = false) }
        val reloaded = settingsStore.load()
        assertTrue(reloaded.keepRoot)
        assertTrue(!reloaded.haptics)
    }

    @Test
    fun `角度单位可在键盘上切换`() {
        val s = state()
        assertEquals(AngleUnit.DEG, s.settings.angleUnit)
        s.onKey(CalcKey.AngleUnit)
        assertEquals(AngleUnit.RAD, s.settings.angleUnit)
        s.onKey(CalcKey.AngleUnit)
        assertEquals(AngleUnit.DEG, s.settings.angleUnit)
    }

    @Test
    fun `键盘分页切换`() {
        val s = state()
        assertEquals(KeypadPage.MAIN, s.page)
        s.onKey(CalcKey.PageFunctions)
        assertEquals(KeypadPage.FUNCTIONS, s.page)
        s.onKey(CalcKey.PageMain)
        assertEquals(KeypadPage.MAIN, s.page)
    }

    @Test
    fun `函数页插入记号后自动回到主键盘`() {
        val s = state()
        s.onKey(CalcKey.PageFunctions)
        s.onKey(CalcKey.Fn("sin"))
        assertEquals("sin(", s.expression)
        assertEquals(KeypadPage.MAIN, s.page)
    }

    @Test
    fun `切换角度单位的键不会把用户踢回主键盘`() {
        val s = state()
        s.onKey(CalcKey.PageFunctions)
        s.onKey(CalcKey.AngleUnit)
        assertEquals(AngleUnit.RAD, s.settings.angleUnit)
        assertEquals(KeypadPage.FUNCTIONS, s.page)
        s.onKey(CalcKey.Pi)
        assertEquals("π", s.expression)
        assertEquals(KeypadPage.MAIN, s.page)
    }

    @Test
    fun `显示表达式把幂转成上标`() {
        val s = state()
        s.type("2^10")
        assertEquals("2¹⁰", s.displayExpression)
    }

    @Test
    fun `键盘布局完整性`() {
        assertEquals(16, MainKeypad.size)
        assertEquals(16, FunctionKeypad.size)
        assertTrue("函数页不能超过 4×4 的格位", FunctionKeypad.size <= 16)
        assertTrue("`x²` 应当已被删除（与 ^2 等价）", FunctionKeypad.none { it.label == "x²" })
        assertTrue(MainKeypad.any { it.label == "=" })
        assertTrue(FunctionKeypad.any { it is CalcKey.Fn })
    }

    @Test
    fun `角度单位只在用到三角函数时显示`() {
        val s = state()
        s.type("2+3")
        assertEquals("2+3", s.displayExpression)
        val trig = state()
        trig.updateSettings { it.copy(angleUnit = AngleUnit.DEG) }
        trig.onKey(CalcKey.Fn("sin"))
        trig.type("30")
        assertEquals("deg sin(30", trig.displayExpression)
        trig.updateSettings { it.copy(angleUnit = AngleUnit.RAD) }
        assertEquals("rad sin(30", trig.displayExpression)
        val log = state()
        log.updateSettings { it.copy(angleUnit = AngleUnit.DEG) }
        log.onKey(CalcKey.Ln)
        log.type("2")
        assertEquals("ln(2", log.displayExpression)
    }

    @Test
    fun `弹窗插入的幂与对数片段直接进入表达式`() {
        val power = state()
        power.type("8")
        power.insertSnippet("^(2)")
        assertEquals("8^(2)", power.expression)
        power.onKey(CalcKey.Equals)
        assertEquals("64", power.resultText)

        val log = state()
        log.insertSnippet("log(8,2)")
        log.onKey(CalcKey.Equals)
        assertEquals("3", log.resultText)
    }

    @Test
    fun `求值后插入以运算符开头的片段会接续结果`() {
        val s = state()
        s.type("2+3")
        s.onKey(CalcKey.Equals)
        s.insertSnippet("^(2)")
        assertEquals("5^(2)", s.expression)
    }

    // ---- 历史记录保留条数（默认无限；5..100；滑条最右端 = 无限）----

    @Test
    fun `默认不限制历史条数`() {
        assertEquals(0, settingsStore.load().historyLimit)
        val saved = (1..120).map { HistoryEntry("$it+0", "$it", it.toLong()) }
        historyStore.saveEntries(saved)
        val s = state()
        assertEquals(120, s.history.size)
        s.type("1+1")
        s.onKey(CalcKey.Equals)
        assertEquals(121, s.history.size)
    }

    @Test
    fun `设置保留条数后只保留最新若干条并落盘`() {
        val s = state()
        s.updateSettings { it.copy(historyLimit = 5) }
        for (i in 1..8) {
            s.type("$i+0")
            s.onKey(CalcKey.Equals)
        }
        assertEquals(5, s.history.size)
        assertEquals("8+0", s.history[0].expression)
        assertEquals("4+0", s.history[4].expression)
        assertEquals(5, historyStore.loadEntries().size)
    }

    @Test
    fun `调小保留条数时立刻裁剪已有历史并落盘`() {
        val s = state()
        for (i in 1..8) {
            s.type("$i+0")
            s.onKey(CalcKey.Equals)
        }
        assertEquals(8, s.history.size)
        s.updateSettings { it.copy(historyLimit = 5) }
        assertEquals(5, s.history.size)
        assertEquals("8+0", s.history[0].expression)
        assertEquals("4+0", s.history[4].expression)
        assertEquals(5, historyStore.loadEntries().size)

        // 调回无限不会把已裁掉的记录找回来，但之后不再限制
        s.updateSettings { it.copy(historyLimit = 0) }
        s.type("9+0")
        s.onKey(CalcKey.Equals)
        assertEquals(6, s.history.size)
    }

    @Test
    fun `启动时按已保存的保留条数裁剪旧历史`() {
        // 历史按「新→旧」保存
        historyStore.saveEntries((12 downTo 1).map { HistoryEntry("$it+0", "$it", it.toLong()) })
        settingsStore.save(CalcSettings(historyLimit = 5))
        val s = state()
        assertEquals(5, s.history.size)
        assertEquals("12+0", s.history[0].expression)
    }

    @Test
    fun `撤销删除也不会超过保留条数`() {
        val s = state()
        s.updateSettings { it.copy(historyLimit = 5) }
        for (i in 1..5) {
            s.type("$i+0")
            s.onKey(CalcKey.Equals)
        }
        val oldest = s.history.last()
        s.removeHistory(oldest)
        s.restoreHistory(oldest, 99)
        assertEquals(5, s.history.size)
    }

    @Test
    fun `历史保留条数滑条映射到 5 到 100 与无限`() {
        assertEquals("无限", historyLimitLabel(0))
        assertEquals("5 条", historyLimitLabel(5))
        assertEquals("100 条", historyLimitLabel(100))

        assertEquals(0f, historySliderValue(5))
        assertEquals(95f, historySliderValue(100))
        assertEquals(CalcSettings.HISTORY_SLIDER_MAX.toFloat(), historySliderValue(0))

        assertEquals(5, historyLimitFromSlider(0f))
        assertEquals(100, historyLimitFromSlider(95f))
        assertEquals(0, historyLimitFromSlider(CalcSettings.HISTORY_SLIDER_MAX.toFloat()))
        // 越界值收拢
        assertEquals(0, historyLimitFromSlider(999f))
        assertEquals(5, historyLimitFromSlider(-10f))
    }
}

private fun CalculatorState.clearAll() {
    onKey(CalcKey.Clear)
}

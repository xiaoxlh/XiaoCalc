package com.xiaoxlh.xiaocalc.calc

import androidx.compose.runtime.Immutable
import com.xiaoxlh.xiaocalc.calc.CalcSettings.Companion.HISTORY_LIMIT_MAX
import com.xiaoxlh.xiaocalc.calc.CalcSettings.Companion.HISTORY_LIMIT_MIN
import com.xiaoxlh.xiaocalc.calc.CalcSettings.Companion.HISTORY_LIMIT_UNLIMITED
import com.xiaoxlh.xiaocalc.calc.CalcSettings.Companion.HISTORY_SLIDER_MAX
import kotlin.math.roundToInt

@Immutable
data class CalcSettings(
    val keepRoot: Boolean = false,

    val scientific: Boolean = false,

    val keepSymbols: Boolean = false,

    val angleUnit: AngleUnit = AngleUnit.DEG,

    val groupDigits: Boolean = true,

    val haptics: Boolean = true,

    val themeColor: ThemeColor = ThemeColor.RED,

    /** 非空时压过 [themeColor]，表示用户在主题页自己调出来的强调色 */
    val customAccent: Long? = null,

    val allowNetwork: Boolean = false,

    val decimals: Int = FULL,

    val blurEnabled: Boolean = true,

    /** 是否在各二级页页头显示页内返回按钮（OPPO 等没有系统级右滑返回的手表） */
    val showBackButton: Boolean = false,

    /**
     * 主计算器表达式字号系数：1.0 = 默认比例（表达式 24du 行 / 结果 50du 行）。
     * 调大时表达式行变高、结果字号上限相应变小；显示区总高不变。
     */
    val expressionScale: Float = 1f,

    /**
     * 历史记录最多保留条数；[HISTORY_LIMIT_UNLIMITED]（0）表示无限。
     * 有效值为 5..100 或 0（无限）；滑条最右端对应无限。
     */
    val historyLimit: Int = HISTORY_LIMIT_UNLIMITED,
) {
    companion object {
        const val FULL = 16
        const val EXPRESSION_SCALE_MIN = 0.85f
        const val EXPRESSION_SCALE_MAX = 1.6f
        const val EXPRESSION_SCALE_STEP = 0.05f
        const val HISTORY_LIMIT_UNLIMITED = 0
        const val HISTORY_LIMIT_MIN = 5
        const val HISTORY_LIMIT_MAX = 100

        /** 滑条档位总量：5..100 共 96 个有限档 + 最右端「无限」一档 = 97 个取值（0..96）。 */
        const val HISTORY_SLIDER_MAX = HISTORY_LIMIT_MAX - HISTORY_LIMIT_MIN + 1
        const val KEY_ROOT = "root"
        const val KEY_SCIENTIFIC = "scientific"
        const val KEY_SYMBOLS = "symbols"
        const val KEY_ANGLE = "angle_unit"
        const val KEY_GROUP = "group_digits"
        const val KEY_HAPTICS = "haptics"
        const val KEY_THEME = "theme_color"
        const val KEY_CUSTOM_THEME = "custom_accent"
        const val KEY_NETWORK = "allow_network"
        const val KEY_DECIMALS = "decimals"
        const val KEY_BLUR = "blur_enabled"
        const val KEY_BACK_BUTTON = "show_back_button"
        const val KEY_EXPRESSION_SCALE = "expression_scale"
        const val KEY_HISTORY_LIMIT = "history_limit"
    }
}

/** 历史记录保留条数的显示文案：0 → 「无限」，其余 → 「N 条」。 */
fun historyLimitLabel(limit: Int): String =
    if (limit <= HISTORY_LIMIT_UNLIMITED) "无限" else "$limit 条"

/** 设置项 [historyLimit] → 滑条位置（0..HISTORY_SLIDER_MAX，最右为无限）。 */
fun historySliderValue(limit: Int): Float =
    if (limit <= HISTORY_LIMIT_UNLIMITED) {
        HISTORY_SLIDER_MAX.toFloat()
    } else {
        (limit.coerceIn(HISTORY_LIMIT_MIN, HISTORY_LIMIT_MAX) - HISTORY_LIMIT_MIN).toFloat()
    }

/** 滑条位置 → 设置项 [historyLimit]（最右档 = 无限 = 0）。 */
fun historyLimitFromSlider(value: Float): Int {
    val index = value.roundToInt().coerceIn(0, HISTORY_SLIDER_MAX)
    return if (index >= HISTORY_SLIDER_MAX) HISTORY_LIMIT_UNLIMITED else HISTORY_LIMIT_MIN + index
}

/** 把任意读到的值收拢到合法取值：0 或 5..100。 */
fun normalizeHistoryLimit(limit: Int): Int = when {
    limit <= HISTORY_LIMIT_UNLIMITED -> HISTORY_LIMIT_UNLIMITED
    limit < HISTORY_LIMIT_MIN -> HISTORY_LIMIT_MIN
    limit > HISTORY_LIMIT_MAX -> HISTORY_LIMIT_MAX
    else -> limit
}

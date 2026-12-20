package com.xiaoxlh.xiaocalc.calc

import androidx.compose.runtime.Immutable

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
) {
    companion object {
        const val FULL = 16
        const val EXPRESSION_SCALE_MIN = 0.85f
        const val EXPRESSION_SCALE_MAX = 1.6f
        const val EXPRESSION_SCALE_STEP = 0.05f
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
    }
}

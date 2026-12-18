package com.xiaoxlh.xiaocalc.design

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Typography
import com.xiaoxlh.xiaocalc.R

// 整体上移一档：Regular 的位置直接给 Medium，正文在手表上更立得住，
// 原先 Medium 的按键与原先 Bold 的标题一起变粗，全站观感统一
val XiaoCalcFontFamily = FontFamily(
    Font(R.font.misans_medium, weight = FontWeight.Normal, style = FontStyle.Normal),
    Font(R.font.misans_bold, weight = FontWeight.Medium, style = FontStyle.Normal),
    Font(R.font.misans_heavy, weight = FontWeight.Bold, style = FontStyle.Normal),
    Font(R.font.misans_heavy, weight = FontWeight.Black, style = FontStyle.Normal),
)

const val MISANS_LINE_HEIGHT_RATIO = 1.326f

/** tnum 让数字等宽不跳动；ss01 用 MiSans 的数字语境标点（数字专用逗号等） */
const val NUM_FEATURES = "\"tnum\" 1, \"ss01\" 1"

val NumTextStyle = TextStyle(fontFeatureSettings = NUM_FEATURES)

private fun TextStyle.misans() = copy(
    fontFamily = XiaoCalcFontFamily,
    lineHeight = TextUnit.Unspecified,
    letterSpacing = TextUnit.Unspecified,
)

private fun misansSlot(size: TextUnit, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = XiaoCalcFontFamily,
    fontWeight = weight,
    fontSize = size,
    lineHeight = TextUnit.Unspecified,
    letterSpacing = TextUnit.Unspecified,
)

/**
 * 全站只用 Wear M3 的 [Typography]（原先的 phone Material3 Typography 已移除）。
 * 各槽位按原 phone 版字号 + MiSans 填好，保证默认文本观感不变；
 * 现有的 Text 调用都显式给了字号，这里的槽位主要给 Wear 组件（Button/Card 等）兜底。
 */
val XiaoCalcTypography: Typography = Typography().let { base ->
    base.copy(
        displayLarge = misansSlot(57.sp),
        displayMedium = misansSlot(45.sp),
        displaySmall = misansSlot(36.sp),
        titleLarge = misansSlot(22.sp),
        titleMedium = misansSlot(16.sp, FontWeight.Medium),
        titleSmall = misansSlot(14.sp, FontWeight.Medium),
        bodyLarge = misansSlot(16.sp),
        bodyMedium = misansSlot(14.sp),
        bodySmall = misansSlot(12.sp),
        bodyExtraSmall = misansSlot(11.sp),
        labelLarge = misansSlot(14.sp, FontWeight.Medium),
        labelMedium = misansSlot(12.sp, FontWeight.Medium),
        labelSmall = misansSlot(11.sp, FontWeight.Medium),
        numeralExtraLarge = misansSlot(57.sp),
        numeralLarge = misansSlot(45.sp),
        numeralMedium = misansSlot(36.sp),
        numeralSmall = misansSlot(24.sp),
        numeralExtraSmall = misansSlot(16.sp),
    )
}

val ClockTextStyle = TextStyle(
    fontFamily = XiaoCalcFontFamily,
    fontWeight = FontWeight.Medium,
    fontFeatureSettings = NUM_FEATURES,
    fontSize = 14.sp,
)

package com.xiaoxlh.xiaocalc.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.ripple
import com.xiaoxlh.xiaocalc.adaptive.ArcBar
import com.xiaoxlh.xiaocalc.adaptive.LocalWatchMetrics
import com.xiaoxlh.xiaocalc.adaptive.WatchLayout
import com.xiaoxlh.xiaocalc.adaptive.Zone
import com.xiaoxlh.xiaocalc.adaptive.scaled
import com.xiaoxlh.xiaocalc.adaptive.scaledSp
import com.xiaoxlh.xiaocalc.calc.CalcKey
import com.xiaoxlh.xiaocalc.calc.KeypadPage
import com.xiaoxlh.xiaocalc.design.Motion
import com.xiaoxlh.xiaocalc.design.NumTextStyle
import com.xiaoxlh.xiaocalc.ui.components.WatchVectorIcons.Backspace

// 底部操作行的宽度权重：C 与退格最常用给满权重，分段开关要放下两个标签略宽，
// 工具是纯图标键可以窄一点。
private const val WEIGHT_CLEAR = 1.1f
private const val WEIGHT_BACKSPACE = 1.1f
private const val WEIGHT_SWITCH = 1.45f
private const val WEIGHT_TOOLS = 0.9f

@Composable
fun ActionBar(
    zone: Zone,
    page: KeypadPage,
    hapticsEnabled: Boolean,
    onKey: (CalcKey) -> Unit,
    onSelectPage: (KeypadPage) -> Unit,
    modifier: Modifier = Modifier,

    onTools: (() -> Unit)? = null,

    toolsOpen: Boolean = false,

    /** 圆屏弧形布局里这块区域的起始 y（= 键盘下沿）；方屏 / 宽窗忽略。 */
    arcTopDu: Float = 0f,
) {
    if (LocalWatchMetrics.current.round) {
        ArcActionBar(
            page = page,
            hapticsEnabled = hapticsEnabled,
            onKey = onKey,
            onSelectPage = onSelectPage,
            onTools = onTools,
            toolsOpen = toolsOpen,
            arcTopDu = arcTopDu,
            modifier = modifier,
        )
        return
    }
    val hasTools = onTools != null
    val gap = scaled(WatchLayout.KEY_GAP)
    val weightSum = WEIGHT_CLEAR + WEIGHT_BACKSPACE + WEIGHT_SWITCH + if (hasTools) WEIGHT_TOOLS else 0f
    val slots = if (hasTools) 4 else 3
    val unit = (zone.maxWidth - (slots - 1) * WatchLayout.KEY_GAP) / weightSum
    val clearWidth = unit * WEIGHT_CLEAR
    val backspaceWidth = unit * WEIGHT_BACKSPACE
    val switchWidth = unit * WEIGHT_SWITCH
    val toolsWidth = unit * WEIGHT_TOOLS
    val toolsHaptics = rememberKeyHaptics(hapticsEnabled)

    Box(
        modifier = modifier
            .width(scaled(zone.maxWidth))
            .height(scaled(zone.height)),
        contentAlignment = Alignment.Center,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKeyButton(
                key = CalcKey.Clear,
                widthDu = clearWidth,
                heightDu = zone.height,
                hapticsEnabled = hapticsEnabled,
                onKey = onKey,
                glyphOverride = "C",
                // 清空是低频操作：用中性容器色，红色只留给「=」这个主操作
                containerOverride = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentOverride = MaterialTheme.colorScheme.onSurface,
                fontWeightOverride = FontWeight.Bold,
            )
            CalcKeyButton(
                key = CalcKey.Backspace,
                widthDu = backspaceWidth,
                heightDu = zone.height,
                hapticsEnabled = hapticsEnabled,
                onKey = onKey,
                icon = Backspace,
            )
            PageSwitch(
                page = page,
                widthDu = switchWidth,
                heightDu = zone.height,
                hapticsEnabled = hapticsEnabled,
                onSelectPage = onSelectPage,
            )
            if (onTools != null) {
                CalcKeyButton(
                    key = CalcKey.PageMain,
                    widthDu = toolsWidth,
                    heightDu = zone.height,
                    hapticsEnabled = hapticsEnabled,
                    onKey = {
                        toolsHaptics(false)
                        onTools()
                    },
                    icon = WatchVectorIcons.Apps,
                    description = if (toolsOpen) "收起工具" else "工具",
                    shape = RoundedCornerShape(percent = CHIP_CORNER_PERCENT),
                    containerOverride = if (toolsOpen) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentOverride = if (toolsOpen) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }
    }
}

/**
 * 数字页 / 函数页的分段开关：外框是一枚胶囊，滑动的滑块标出当前所在页，
 * 两个标签同时可见——不再需要一个压在角落的小角标来提示「另一页」。
 */
@Composable
private fun PageSwitch(
    page: KeypadPage,
    widthDu: Float,
    heightDu: Float,
    hapticsEnabled: Boolean,
    onSelectPage: (KeypadPage) -> Unit,
    /** 标签字号；圆屏弧带上的槽位较窄（48du），字号略收一点给滑块留边距。 */
    labelFontSp: Float = 11.5f,
) {
    val haptics = rememberKeyHaptics(hapticsEnabled)
    val onMain = page == KeypadPage.MAIN
    val inset = 2f
    val thumbWidth = (widthDu - inset * 2f) / 2f
    // 轨道与 C/⌫/工具 同色，读起来是同一排按钮；滑块用强调色标出当前页。
    val fraction by animateFloatAsState(
        targetValue = if (onMain) 0f else 1f,
        animationSpec = tween(Motion.DURATION_SHORT4, easing = Motion.StandardDecelerate),
        label = "pageSwitchThumb",
    )

    Box(
        modifier = Modifier
            .width(scaled(widthDu))
            .height(scaled(heightDu))
            .clip(RoundedCornerShape(percent = CHIP_CORNER_PERCENT))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Box(
            modifier = Modifier
                .offset(x = scaled(inset + thumbWidth * fraction), y = scaled(inset))
                .width(scaled(thumbWidth))
                .height(scaled(heightDu - inset * 2f))
                .clip(RoundedCornerShape(percent = CHIP_CORNER_PERCENT))
                .background(MaterialTheme.colorScheme.primary),
        )
        Row(modifier = Modifier.fillMaxSize()) {
            PageSwitchSegment(
                label = "123",
                selected = onMain,
                hapticsEnabled = hapticsEnabled,
                onClick = { onSelectPage(KeypadPage.MAIN) },
                modifier = Modifier.weight(1f),
                labelFontSp = labelFontSp,
            )
            PageSwitchSegment(
                label = "fx",
                selected = !onMain,
                hapticsEnabled = hapticsEnabled,
                onClick = { onSelectPage(KeypadPage.FUNCTIONS) },
                modifier = Modifier.weight(1f),
                labelFontSp = labelFontSp,
            )
        }
    }
}

@Composable
private fun PageSwitchSegment(
    label: String,
    selected: Boolean,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    labelFontSp: Float = 11.5f,
) {
    val haptics = rememberKeyHaptics(hapticsEnabled)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = Motion.press(),
        label = "pageSwitchSegmentScale",
    )
    val color by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(Motion.DURATION_SHORT3),
        label = "pageSwitchSegmentColor",
    )
    Box(
        modifier = modifier
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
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
        )
    }
}


/**
 * 圆屏专用的弧形操作带：每个控件本身就是一枚环形扇段键（上下边为同心圆弧、与屏幕边缘平行），
 * 整排读起来是一条弯的按钮带（几何见 [ArcBar]）。
 * 调用方用 weight 让这个 Box 占满「键盘下沿 → 屏幕底部」的剩余高度，[arcTopDu] 是这块区域
 * 起始的 y 坐标（= 键盘下沿）。
 */
@Composable
private fun ArcActionBar(
    page: KeypadPage,
    hapticsEnabled: Boolean,
    onKey: (CalcKey) -> Unit,
    onSelectPage: (KeypadPage) -> Unit,
    onTools: (() -> Unit)?,
    toolsOpen: Boolean,
    arcTopDu: Float,
    modifier: Modifier = Modifier,
) {
    // 圆屏统一三格：主计算器是 C / ⌫ / 工具（123·fx 挪进上方月牙缝），
    // 单位页 / 汇率页是 C / ⌫ / 123·fx。三格都按 HALF_SWEEP_DEG 摊满整条弧带。
    val sectors = remember { ArcBar.sectors(3) }
    val haptics = rememberKeyHaptics(hapticsEnabled)
    val container = MaterialTheme.colorScheme.surfaceContainerHigh
    val content = MaterialTheme.colorScheme.onSurface
    Box(modifier = modifier.fillMaxWidth()) {
        ArcKeyButton(
            sector = sectors[0],
            arcTopDu = arcTopDu,
            containerColor = container,
            contentColor = content,
            hapticsEnabled = hapticsEnabled,
            onClick = { onKey(CalcKey.Clear) },
            onClickLabel = "清空",
        ) {
            Text(
                text = "C",
                color = content,
                fontSize = scaledSp(24f),
                fontWeight = FontWeight.Bold,
                style = NumTextStyle,
                maxLines = 1,
            )
        }
        ArcKeyButton(
            sector = sectors[1],
            arcTopDu = arcTopDu,
            containerColor = container,
            contentColor = content,
            hapticsEnabled = hapticsEnabled,
            onClick = { onKey(CalcKey.Backspace) },
            onClickLabel = "退格",
        ) {
            Icon(
                imageVector = Backspace,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(scaled(19f)),
            )
        }
        if (onTools != null) {
            // 123·fx 分段开关做成月牙形，恰好填进键盘下沿与弧带内边之间的缝
            ArcGapSwitch(
                keypadBottomDu = arcTopDu,
                arcTopDu = arcTopDu,
                page = page,
                hapticsEnabled = hapticsEnabled,
                onSelectPage = onSelectPage,
            )
            val toolsContainer = if (toolsOpen) MaterialTheme.colorScheme.primary else container
            val toolsContent = if (toolsOpen) MaterialTheme.colorScheme.onPrimary else content
            ArcKeyButton(
                sector = sectors[2],
                arcTopDu = arcTopDu,
                containerColor = toolsContainer,
                contentColor = toolsContent,
                hapticsEnabled = hapticsEnabled,
                onClick = {
                    haptics(false)
                    onTools()
                },
                onClickLabel = if (toolsOpen) "收起工具" else "工具",
            ) {
                Icon(
                    imageVector = WatchVectorIcons.Apps,
                    contentDescription = null,
                    tint = toolsContent,
                    modifier = Modifier.size(scaled(19f)),
                )
            }
        } else {
            ArcPageSwitch(
                sector = sectors[2],
                arcTopDu = arcTopDu,
                page = page,
                hapticsEnabled = hapticsEnabled,
                onSelectPage = onSelectPage,
            )
        }
    }
}

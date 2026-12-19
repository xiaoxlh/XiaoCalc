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
            zone = zone,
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
            )
            PageSwitchSegment(
                label = "fx",
                selected = !onMain,
                hapticsEnabled = hapticsEnabled,
                onClick = { onSelectPage(KeypadPage.FUNCTIONS) },
                modifier = Modifier.weight(1f),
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
            fontSize = scaledSp(11.5f),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            style = NumTextStyle,
            maxLines = 1,
        )
    }
}


/**
 * 圆屏专用的弧形操作带：控件沿表盘圆弧排布、各自按切线方向倾斜（见 [ArcBar]）。
 * 调用方用 weight 让这个 Box 占满「键盘下沿 → 屏幕底部」的剩余高度，
 * [arcTopDu] 就是这块区域起始的 y 坐标。
 */
@Composable
private fun ArcActionBar(
    zone: Zone,
    page: KeypadPage,
    hapticsEnabled: Boolean,
    onKey: (CalcKey) -> Unit,
    onSelectPage: (KeypadPage) -> Unit,
    onTools: (() -> Unit)?,
    toolsOpen: Boolean,
    arcTopDu: Float,
    modifier: Modifier = Modifier,
) {
    val hasTools = onTools != null
    val widths = remember(hasTools) {
        if (hasTools) {
            ArcBar.widths(
                listOf(WEIGHT_CLEAR, WEIGHT_BACKSPACE, WEIGHT_SWITCH, WEIGHT_TOOLS),
                ArcBar.SPAN_FOUR_DU,
            )
        } else {
            // 单位页没有工具键：3 个等宽控件铺满 3 槽弧带
            ArcBar.widths(List(3) { 1f }, ArcBar.SPAN_THREE_DU)
        }
    }
    val slots = remember(hasTools) { ArcBar.slots(widths) }
    val haptics = rememberKeyHaptics(hapticsEnabled)
    Box(modifier = modifier.fillMaxWidth()) {
        slots.forEachIndexed { index, slot ->
            Box(
                modifier = Modifier
                    .offset(
                        x = scaled(slot.centerX - slot.widthDu / 2f),
                        y = scaled(slot.centerY - zone.height / 2f - arcTopDu),
                    )
                    .graphicsLayer { rotationZ = slot.rotationDeg },
            ) {
                when (index) {
                    0 -> CalcKeyButton(
                        key = CalcKey.Clear,
                        widthDu = slot.widthDu,
                        heightDu = zone.height,
                        hapticsEnabled = hapticsEnabled,
                        onKey = onKey,
                        glyphOverride = "C",
                        // 清空是低频操作：用中性容器色，红色只留给「=」这个主操作
                        containerOverride = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentOverride = MaterialTheme.colorScheme.onSurface,
                        fontWeightOverride = FontWeight.Bold,
                    )
                    1 -> CalcKeyButton(
                        key = CalcKey.Backspace,
                        widthDu = slot.widthDu,
                        heightDu = zone.height,
                        hapticsEnabled = hapticsEnabled,
                        onKey = onKey,
                        icon = Backspace,
                    )
                    2 -> PageSwitch(
                        page = page,
                        widthDu = slot.widthDu,
                        heightDu = zone.height,
                        hapticsEnabled = hapticsEnabled,
                        onSelectPage = onSelectPage,
                    )
                    else -> if (onTools != null) {
                        CalcKeyButton(
                            key = CalcKey.PageMain,
                            widthDu = slot.widthDu,
                            heightDu = zone.height,
                            hapticsEnabled = hapticsEnabled,
                            onKey = {
                                haptics(false)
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
    }
}

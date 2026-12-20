package com.xiaoxlh.xiaocalc.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.SwipeToDismissBoxState
import androidx.wear.compose.foundation.SwipeToDismissValue
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.material3.Text
import com.xiaoxlh.xiaocalc.adaptive.LocalWatchMetrics
import com.xiaoxlh.xiaocalc.adaptive.scaled
import com.xiaoxlh.xiaocalc.adaptive.scaledSp
import com.xiaoxlh.xiaocalc.calc.CalcKey
import com.xiaoxlh.xiaocalc.calc.CalculatorState
import com.xiaoxlh.xiaocalc.calc.HistoryEntry
import com.xiaoxlh.xiaocalc.design.Motion
import com.xiaoxlh.xiaocalc.design.NumTextStyle
import com.xiaoxlh.xiaocalc.design.surfaceContainerHighest
import com.xiaoxlh.xiaocalc.ui.components.CalcKeyButton
import com.xiaoxlh.xiaocalc.ui.components.CalcSurface
import com.xiaoxlh.xiaocalc.ui.components.ClockText
import com.xiaoxlh.xiaocalc.ui.components.HintText
import com.xiaoxlh.xiaocalc.ui.components.PageTitle
import com.xiaoxlh.xiaocalc.ui.components.RotaryScrollHandler
import com.xiaoxlh.xiaocalc.ui.components.curvedItem
import com.xiaoxlh.xiaocalc.ui.components.WatchScrollIndicator
import com.xiaoxlh.xiaocalc.ui.components.WatchScrollPage
import com.xiaoxlh.xiaocalc.ui.components.WatchBackButton
import com.xiaoxlh.xiaocalc.ui.components.overlayBlur
import com.xiaoxlh.xiaocalc.ui.components.overlayScrim
import com.xiaoxlh.xiaocalc.ui.components.rememberKeyHaptics
import kotlinx.coroutines.delay

/** 撤销一次删除需要的信息：被删掉的条目，以及它删之前在列表里的位置。 */
private data class UndoEntry(val entry: HistoryEntry, val index: Int)

@Composable
fun HistoryScreen(
    controller: CalculatorState,
    time: String,
    onNavigate: (AppPage) -> Unit,
    modifier: Modifier = Modifier,
    showBackButton: Boolean = false,
) {
    val layout = LocalWatchMetrics.current.layout
    val haptics = rememberKeyHaptics(controller.settings.haptics)
    val scroll = rememberScrollState()
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val entries = controller.history

    // 「清空全部历史」的二次确认是否打开
    var confirmOpen by remember { mutableStateOf(false) }
    // 最近一次滑动删除的条目，用于「撤销」；新一轮删除会直接覆盖它
    var undo by remember { mutableStateOf<UndoEntry?>(null) }
    // 淡出动画播放时 undo 已经被置空，用最近一次记录撑住药丸内容，避免闪成空白
    var lastUndo by remember { mutableStateOf<UndoEntry?>(null) }
    // 每次撤销都 +1：撤销的条目会回到原位，必须让它拿到一个干净的 SwipeToDismissBoxState，
    // 否则极短窗口内「移除 → 撤销」可能还没重组，那个仍处于 Dismissed 的状态会被复用，
    // 卡片回到列表却停在屏幕外（占位但不可见）。
    var restoreTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(undo) {
        val current = undo ?: return@LaunchedEffect
        lastUndo = current
        delay(UNDO_VISIBLE_MS)
        undo = null
    }

    // 系统返回键优先关闭确认弹窗，而不是直接退回计算器页
    BackHandler(enabled = confirmOpen) { confirmOpen = false }

    Box(modifier.fillMaxSize()) {
        // 弹窗打开时停掉表冠滚动，避免被遮住的列表在后台跟着滚
        if (!confirmOpen) {
            RotaryScrollHandler(AppPage.HISTORY, scroll)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .overlayBlur(active = confirmOpen, enabled = controller.settings.blurEnabled),
        ) {
            WatchScrollPage(
                layout = layout,
                scroll = scroll,
                modifier = Modifier.fillMaxSize(),
                leading = {
                    if (showBackButton) {
                        WatchBackButton(
                            onClick = {
                                haptics(false)
                                onNavigate(AppPage.CALCULATOR)
                            },
                        )
                    }
                },
                center = { ClockText(time, scroll = scroll, zone = layout.header) },
                onViewportChanged = { viewport = it },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // 清空历史的入口放在标题右侧（强调色胶囊），不再占用页头图标位
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PageTitle("历史记录")
                        if (entries.isNotEmpty()) {
                            Spacer(Modifier.width(scaled(12f)))
                            ClearHistoryButton(
                                onClick = {
                                    haptics(false)
                                    // 既然准备清空全部，之前单条删除的「撤销」就作废了
                                    undo = null
                                    confirmOpen = true
                                },
                            )
                        }
                    }
                    Spacer(Modifier.height(scaled(10f)))
                    if (entries.isEmpty()) {
                        Spacer(Modifier.height(scaled(20f)))
                        HintText(
                            "暂无历史记录\n完成一次计算后会显示在这里",
                            Modifier.fillMaxWidth().curvedItem(),
                        )
                    } else {
                        entries.forEach { entry ->
                            key(entry, restoreTick) {
                                val dismissState = remember { SwipeToDismissBoxState() }
                                LaunchedEffect(dismissState.currentValue) {
                                    if (dismissState.currentValue == SwipeToDismissValue.Dismissed) {
                                        // 先记下原位置再移除，撤销时才能插回原处
                                        val index = entries.indexOf(entry)
                                        haptics(true)
                                        controller.removeHistory(entry)
                                        if (index >= 0) undo = UndoEntry(entry, index)
                                    }
                                }
                                SwipeToDismissBox(
                                    state = dismissState,
                                    modifier = Modifier.fillMaxWidth().curvedItem(),
                                ) { isBackground ->
                                    if (isBackground) {
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .clip(RoundedCornerShape(scaled(18f)))
                                                .background(MaterialTheme.colorScheme.errorContainer),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "删除",
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                fontSize = scaledSp(20f),
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    } else {
                                        HistoryCard(
                                            entry = entry,
                                            onClick = {
                                                haptics(false)
                                                controller.reuse(entry)
                                                onNavigate(AppPage.CALCULATOR)
                                            },
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(scaled(8f)))
                        }
                    }
                    Spacer(Modifier.height(scaled(12f)))
                }
            }
            WatchScrollIndicator(scroll = scroll, viewportPx = viewport.height.toFloat())
            // 撤销药丸：叠在列表之上，只有药丸自身接收触摸，其余区域照常滚动 / 滑动删除
            AnimatedVisibility(
                visible = undo != null,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = fadeIn(Motion.enter(Motion.DURATION_SHORT3)),
                exit = fadeOut(Motion.exit(Motion.DURATION_SHORT2)),
            ) {
                val pending = undo ?: lastUndo
                if (pending != null) {
                    UndoPill(
                        modifier = if (layout.round) {
                            // 圆屏底部弦长短：收窄药丸并稍微抬高，保证两个下角都落在圆内
                            Modifier
                                .padding(bottom = scaled(24f))
                                .width(scaled(UNDO_PILL_WIDTH_DU))
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = scaled(24f),
                                    end = scaled(24f),
                                    bottom = scaled(18f),
                                )
                        },
                        onUndo = {
                            haptics(false)
                            controller.restoreHistory(pending.entry, pending.index)
                            undo = null
                            restoreTick++
                        },
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = confirmOpen,
            enter = fadeIn(Motion.enter(Motion.DURATION_SHORT3)),
            exit = fadeOut(Motion.exit(Motion.DURATION_SHORT2)),
        ) {
            ClearHistoryDialog(
                count = entries.size,
                hapticsEnabled = controller.settings.haptics,
                blurEnabled = controller.settings.blurEnabled,
                onCancel = { confirmOpen = false },
                onConfirm = {
                    undo = null
                    controller.clearHistory()
                    confirmOpen = false
                },
            )
        }
    }
}

/** 单条删除后的「已删除 · 撤销」药丸，整颗可点。 */
@Composable
internal fun UndoPill(
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(scaled(1f), MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(role = Role.Button, onClickLabel = "撤销删除", onClick = onUndo)
            .padding(horizontal = scaled(18f), vertical = scaled(10f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "已删除",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = scaledSp(16f),
            fontWeight = FontWeight.Medium,
            style = NumTextStyle,
            maxLines = 1,
        )
        Text(
            text = " · ",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = scaledSp(16f),
            fontWeight = FontWeight.Medium,
            style = NumTextStyle,
            maxLines = 1,
        )
        Text(
            text = "撤销",
            color = MaterialTheme.colorScheme.primary,
            fontSize = scaledSp(16f),
            fontWeight = FontWeight.Bold,
            style = NumTextStyle,
            maxLines = 1,
        )
    }
}

/** 标题右侧的「清空」胶囊按钮：强调色底 + onPrimary 文字，一眼能认出来是操作入口。 */
@Composable
private fun ClearHistoryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier = modifier
            .height(scaled(32f))
            .clip(shape)
            .background(MaterialTheme.colorScheme.primary)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = androidx.wear.compose.material3.ripple(),
                role = Role.Button,
                onClickLabel = "清空历史",
                onClick = onClick,
            )
            .padding(horizontal = scaled(13f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "清空",
            color = MaterialTheme.colorScheme.onPrimary,
            fontSize = scaledSp(15f),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/** 清空全部历史前的确认面板，样式对齐 CurrencyScreen 的 ConsentPanel。 */
@Composable
internal fun ClearHistoryDialog(
    count: Int,
    hapticsEnabled: Boolean,
    blurEnabled: Boolean,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    // 计数在打开弹窗的那一刻定格：点「清空」后列表立刻变空，退出淡出期间不能闪成「共 0 条」
    val shownCount = remember { count }
    // 按钮的触感在这里统一处理：取消是轻触，清空是重触（CalcKeyButton 自身不再重复触发）
    val haptics = rememberKeyHaptics(hapticsEnabled)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(overlayScrim(blurEnabled)),
        contentAlignment = Alignment.Center,
    ) {
        // 点遮罩等于取消，同时拦住落在底层列表上的触摸
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCancel,
                ),
        )
        CalcSurface(
            modifier = Modifier
                .width(scaled(DIALOG_WIDTH_DU))
                // 面板自己吞掉点击，避免点在标题/正文上时穿透到遮罩被当成「取消」
                .pointerInput(Unit) { detectTapGestures { } },
            shape = RoundedCornerShape(scaled(26f)),
            shadowElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(scaled(20f)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "清空全部历史？",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = scaledSp(22f),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(scaled(10f)))
                Text(
                    text = "共 $shownCount 条记录，清空后无法恢复。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = scaledSp(15f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(scaled(16f)))
                Row(horizontalArrangement = Arrangement.spacedBy(scaled(10f))) {
                    DialogButton(
                        label = "取消",
                        accent = false,
                        onClick = {
                            haptics(false)
                            onCancel()
                        },
                    )
                    DialogButton(
                        label = "清空",
                        accent = true,
                        onClick = {
                            haptics(true)
                            onConfirm()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogButton(
    label: String,
    accent: Boolean,
    onClick: () -> Unit,
) {
    CalcKeyButton(
        key = CalcKey.PageMain,
        widthDu = DIALOG_BUTTON_WIDTH_DU,
        heightDu = 40f,
        // 触感由 ClearHistoryDialog 统一给，这里不再让 CalcKeyButton 重复触发
        hapticsEnabled = false,
        onKey = { onClick() },
        glyphOverride = label,
        description = label,
        fontSizeOverride = scaledSp(18f),
        fontWeightOverride = FontWeight.Bold,
        containerOverride = if (accent) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        contentOverride = if (accent) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
    )
}

@Composable
private fun HistoryCard(entry: HistoryEntry, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(scaled(18f)))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = scaled(14f), vertical = scaled(9f)),
        verticalArrangement = Arrangement.spacedBy(scaled(2f)),
    ) {
        Text(
            text = entry.expression,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = scaledSp(16f),
            fontWeight = FontWeight.Normal,
            style = NumTextStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "= ${entry.result}",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = scaledSp(22f),
            fontWeight = FontWeight.Bold,
            style = NumTextStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 撤销药丸的停留时长（毫秒）。 */
private const val UNDO_VISIBLE_MS = 4000L

/** 圆屏上药丸的宽度（du）：底部弦长短，不能按全宽铺。 */
private const val UNDO_PILL_WIDTH_DU = 192f

private const val DIALOG_WIDTH_DU = 280f

private const val DIALOG_BUTTON_WIDTH_DU = 112f

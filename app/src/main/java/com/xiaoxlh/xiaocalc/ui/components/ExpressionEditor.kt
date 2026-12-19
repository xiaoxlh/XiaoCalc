package com.xiaoxlh.xiaocalc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xiaoxlh.xiaocalc.adaptive.scaled
import com.xiaoxlh.xiaocalc.adaptive.scaledSp
import com.xiaoxlh.xiaocalc.design.NumTextStyle
import com.xiaoxlh.xiaocalc.design.onOperator
import com.xiaoxlh.xiaocalc.design.operatorContainer
import com.xiaoxlh.xiaocalc.design.surfaceContainerHighest

/**
 * 方程页 / 函数页共用的表达式编辑器。
 *
 * 完全使用应用内置键盘：不创建任何可聚焦的文本输入控件，因此不会调起系统输入法。
 * 编辑过程只改动本地副本，点「完成」才回调 [onDone]；点「取消」或点空白处则丢弃改动。
 */
@Composable
fun ExpressionEditor(
    title: String,
    initialText: String,
    placeholder: String,
    tokens: List<String>,
    hapticsEnabled: Boolean,
    onCancel: () -> Unit,
    onDone: (String) -> Unit,
    modifier: Modifier = Modifier,
    blurEnabled: Boolean = false,
    /** false 时不提供 x 键（改为 %），用于只需要数值的输入，如「求 y(x)」 */
    allowVariable: Boolean = true,
) {
    val haptics = rememberKeyHaptics(hapticsEnabled)
    var text by remember { mutableStateOf(initialText) }

    fun insert(raw: String) {
        haptics(false)
        text += raw
    }

    fun backspace() {
        if (text.isEmpty()) return
        haptics(false)
        val tail = FUNCTION_TAILS.firstOrNull { text.endsWith(it) }
        text = if (tail != null) text.dropLast(tail.length) else text.dropLast(1)
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .background(overlayScrim(blurEnabled))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCancel,
                ),
        )
        CalcSurface(
            modifier = Modifier.width(scaled(EDITOR_WIDTH_DU)),
            shape = RoundedCornerShape(scaled(26f)),
            shadowElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(
                    start = scaled(12f),
                    end = scaled(12f),
                    top = scaled(7f),
                    bottom = scaled(9f),
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                EditorHeader(title = title, onCancel = onCancel, onDone = { onDone(text) })
                Spacer(Modifier.height(scaled(4f)))
                EditorDisplay(
                    text = text,
                    placeholder = placeholder,
                    onClear = {
                        if (text.isNotEmpty()) {
                            haptics(false)
                            text = ""
                        }
                    },
                )
                Spacer(Modifier.height(scaled(4f)))
                EditorTokenStrip(tokens = tokens, onInsert = ::insert)
                Spacer(Modifier.height(scaled(4f)))
                EditorKeypad(onInsert = ::insert, onBackspace = ::backspace, allowVariable = allowVariable)
            }
        }
    }
}

private const val EDITOR_WIDTH_DU = 240f
private const val KEY_GAP_DU = 4f
private const val KEY_HEIGHT_DU = 38f
private const val KEY_WIDTH_DU = 40f
private const val DISPLAY_HEIGHT_DU = 44f
private const val STRIP_HEIGHT_DU = 24f

private val FUNCTION_TAILS = listOf("sin(", "cos(", "tan(", "ln(", "log(", "√(")

private val KEYPAD_ROWS = listOf(
    listOf("7", "8", "9", "⌫", "÷"),
    listOf("4", "5", "6", "(", "×"),
    listOf("1", "2", "3", ")", "−"),
    listOf(".", "0", "x", "=", "+"),
)

@Composable
private fun EditorHeader(title: String, onCancel: () -> Unit, onDone: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "取消",
            modifier = Modifier
                .clip(RoundedCornerShape(scaled(14f)))
                .clickable(role = Role.Button, onClickLabel = "取消", onClick = onCancel)
                .padding(horizontal = scaled(6f), vertical = scaled(2f)),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = scaledSp(15f),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = scaledSp(17f),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "完成",
            modifier = Modifier
                .clip(RoundedCornerShape(scaled(14f)))
                .background(MaterialTheme.colorScheme.primary)
                .clickable(role = Role.Button, onClickLabel = "完成", onClick = onDone)
                .padding(horizontal = scaled(10f), vertical = scaled(2f)),
            color = MaterialTheme.colorScheme.onPrimary,
            fontSize = scaledSp(15f),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun EditorDisplay(text: String, placeholder: String, onClear: () -> Unit) {
    val shape = RoundedCornerShape(scaled(12f))
    val scroll = rememberScrollState()
    // 文本变化后滚到末尾，光标始终可见
    LaunchedEffect(text, scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(scaled(DISPLAY_HEIGHT_DU))
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(scaled(1f), MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(start = scaled(10f), end = scaled(6f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scroll),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (text.isEmpty()) {
                Text(
                    text = placeholder,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = scaledSp(15f),
                    maxLines = 1,
                    softWrap = false,
                )
            } else {
                Text(
                    text = text,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = scaledSp(20f),
                    fontWeight = FontWeight.Bold,
                    style = NumTextStyle,
                    maxLines = 1,
                    softWrap = false,
                )
                Box(
                    Modifier
                        .padding(start = scaled(1f))
                        .width(scaled(2f))
                        .height(scaled(20f))
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(scaled(1f))),
                )
            }
        }
        if (text.isNotEmpty()) {
            Spacer(Modifier.width(scaled(4f)))
            Box(
                modifier = Modifier
                    .size(scaled(24f))
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = "清空", onClick = onClear),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = WatchVectorIcons.Close,
                    contentDescription = "清空",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(scaled(13f)),
                )
            }
        }
    }
}

@Composable
private fun EditorTokenStrip(tokens: List<String>, onInsert: (String) -> Unit) {
    val scroll = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(scaled(STRIP_HEIGHT_DU))
            .horizontalScroll(scroll),
        horizontalArrangement = Arrangement.spacedBy(scaled(KEY_GAP_DU)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (token in tokens) {
            Box(
                modifier = Modifier
                    .height(scaled(STRIP_HEIGHT_DU))
                    .clip(RoundedCornerShape(percent = 50))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable(role = Role.Button, onClickLabel = "插入 $token") { onInsert(token) }
                    .padding(horizontal = scaled(9f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = token,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = scaledSp(14f),
                    fontWeight = FontWeight.Bold,
                    style = NumTextStyle,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun EditorKeypad(onInsert: (String) -> Unit, onBackspace: () -> Unit, allowVariable: Boolean = true) {
    val rows = if (allowVariable) KEYPAD_ROWS else KEYPAD_ROWS.map { row -> row.map { if (it == "x") "%" else it } }
    Column(verticalArrangement = Arrangement.spacedBy(scaled(KEY_GAP_DU))) {
        for (row in rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(scaled(KEY_GAP_DU))) {
                for (label in row) {
                    when (label) {
                        "⌫" -> EditorKey(
                            label = label,
                            role = "删除",
                            isIcon = true,
                            container = MaterialTheme.colorScheme.surfaceContainer,
                            content = MaterialTheme.colorScheme.onSurface,
                            onClick = onBackspace,
                        )
                        "=" -> EditorKey(
                            label = label,
                            role = "等号",
                            container = MaterialTheme.colorScheme.primary,
                            content = MaterialTheme.colorScheme.onPrimary,
                            onClick = { onInsert("=") },
                        )
                        "÷" -> EditorKey(
                            label = label,
                            role = "除",
                            container = MaterialTheme.colorScheme.operatorContainer,
                            content = MaterialTheme.colorScheme.onOperator,
                            onClick = { onInsert("/") },
                        )
                        "×" -> EditorKey(
                            label = label,
                            role = "乘",
                            container = MaterialTheme.colorScheme.operatorContainer,
                            content = MaterialTheme.colorScheme.onOperator,
                            onClick = { onInsert("*") },
                        )
                        "−" -> EditorKey(
                            label = label,
                            role = "减",
                            container = MaterialTheme.colorScheme.operatorContainer,
                            content = MaterialTheme.colorScheme.onOperator,
                            onClick = { onInsert("-") },
                        )
                        "+" -> EditorKey(
                            label = label,
                            role = "加",
                            container = MaterialTheme.colorScheme.operatorContainer,
                            content = MaterialTheme.colorScheme.onOperator,
                            onClick = { onInsert("+") },
                        )
                        "(", ")", "x", ".", "%" -> EditorKey(
                            label = label,
                            role = when (label) {
                                "(" -> "左括号"
                                ")" -> "右括号"
                                "x" -> "未知数 x"
                                "%" -> "百分号"
                                else -> "小数点"
                            },
                            container = MaterialTheme.colorScheme.surfaceContainerHighest,
                            content = MaterialTheme.colorScheme.onSurface,
                            onClick = { onInsert(label) },
                        )
                        else -> EditorKey(
                            label = label,
                            role = label,
                            container = MaterialTheme.colorScheme.surfaceContainerHigh,
                            content = MaterialTheme.colorScheme.onSurface,
                            onClick = { onInsert(label) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorKey(
    label: String,
    role: String,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    isIcon: Boolean = false,
) {
    Box(
        modifier = Modifier
            .width(scaled(KEY_WIDTH_DU))
            .height(scaled(KEY_HEIGHT_DU))
            .clip(RoundedCornerShape(scaled(13f)))
            .background(container)
            .clickable(role = Role.Button, onClickLabel = role, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isIcon) {
            Icon(
                imageVector = WatchVectorIcons.Backspace,
                contentDescription = role,
                tint = content,
                modifier = Modifier.size(scaled(19f)),
            )
        } else {
            Text(
                text = label,
                color = content,
                fontSize = scaledSp(18f),
                fontWeight = FontWeight.Bold,
                style = NumTextStyle,
                maxLines = 1,
            )
        }
    }
}

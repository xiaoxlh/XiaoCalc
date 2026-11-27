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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

/** 幂运算（填次数）与对数（填真数、底数）共用一个输入弹窗 */
enum class InsertKind { POWER, LOG }

@Composable
fun InsertArgumentDialog(
    kind: InsertKind,
    context: String,
    hapticsEnabled: Boolean,
    onCancel: () -> Unit,
    onInsert: (String) -> Unit,
    modifier: Modifier = Modifier,
    blurEnabled: Boolean = false,
) {
    val haptics = rememberKeyHaptics(hapticsEnabled)
    val labels = if (kind == InsertKind.POWER) listOf("次数") else listOf("真数", "底数")
    // 对数默认按常用对数预填 10，清空后插入 log(x)，仍按 10 计算
    var values by remember(kind) {
        mutableStateOf(if (kind == InsertKind.LOG) listOf("", "10") else listOf(""))
    }
    var active by remember(kind) { mutableStateOf(0) }

    fun edit(key: String) {
        val current = values[active]
        val next = when (key) {
            BACKSPACE_GLYPH -> current.dropLast(1)
            "." -> if (current.contains('.')) current else current + "."
            else -> current + key
        }
        if (next == current) return
        values = values.toMutableList().also { it[active] = next }
    }

    val typed = values.map { it.numericLiteral() }
    val argument = typed[0]
    val base = typed.getOrElse(1) { "" }
    val canInsert = argument.isNotEmpty() &&
        (kind == InsertKind.LOG || context.isNotEmpty())

    fun confirm() {
        if (!canInsert) return
        haptics(false)
        onInsert(
            when (kind) {
                InsertKind.POWER -> "^" + argument.exponentBody()
                InsertKind.LOG -> if (base.isEmpty()) "log($argument)" else "log($argument,$base)"
            },
        )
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
        Surface(
            modifier = Modifier.width(scaled(PANEL_WIDTH_DU)),
            shape = RoundedCornerShape(scaled(26f)),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 3.dp,
            shadowElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(
                    start = scaled(12f),
                    end = scaled(12f),
                    top = scaled(8f),
                    bottom = scaled(10f),
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DialogHeader(
                    title = if (kind == InsertKind.POWER) "幂运算" else "对数",
                    canInsert = canInsert,
                    onCancel = onCancel,
                    onInsert = ::confirm,
                )
                Spacer(Modifier.height(scaled(5f)))
                TemplateRow(
                    kind = kind,
                    context = context,
                    labels = labels,
                    values = values,
                    active = active,
                    onSelect = { index ->
                        haptics(false)
                        active = index
                    },
                )
                Spacer(Modifier.height(scaled(5f)))
                SymbolStrip { symbol ->
                    haptics(false)
                    edit(symbol)
                }
                Spacer(Modifier.height(scaled(5f)))
                KEY_ROWS.forEachIndexed { index, row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(scaled(KEY_GAP_DU))) {
                        row.forEach { key ->
                            DialogKey(
                                text = key,
                                onClick = {
                                    haptics(false)
                                    edit(key)
                                },
                            )
                        }
                    }
                    if (index != KEY_ROWS.lastIndex) Spacer(Modifier.height(scaled(KEY_GAP_DU)))
                }
                // 多框时这一行始终存在：非最后一框是"下一项"，最后一框变成"插入"，
                // 高度不随焦点跳动；单框（幂运算）不需要这一行
                if (values.size > 1) {
                    Spacer(Modifier.height(scaled(5f)))
                    NextBar(
                        isLast = active == values.lastIndex,
                        enabled = canInsert,
                        onClick = {
                            haptics(false)
                            if (active == values.lastIndex) confirm() else active += 1
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogHeader(
    title: String,
    canInsert: Boolean,
    onCancel: () -> Unit,
    onInsert: () -> Unit,
) {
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
        )
        Text(
            text = "插入",
            modifier = Modifier
                .clip(RoundedCornerShape(scaled(14f)))
                .background(
                    if (canInsert) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                )
                .clickable(enabled = canInsert, role = Role.Button, onClickLabel = "插入", onClick = onInsert)
                .padding(horizontal = scaled(10f), vertical = scaled(2f)),
            color = if (canInsert) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontSize = scaledSp(15f),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun TemplateRow(
    kind: InsertKind,
    context: String,
    labels: List<String>,
    values: List<String>,
    active: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (kind == InsertKind.POWER) {
            ContextChip(context.ifEmpty { "—" })
            TemplateGlyph("^")
            FieldBox(
                label = labels[0],
                value = values[0],
                selected = active == 0,
                onClick = { onSelect(0) },
            )
            return@Row
        }
        TemplateGlyph("log", wide = true)
        TemplateGlyph("(")
        FieldBox(labels[0], values[0], active == 0) { onSelect(0) }
        TemplateGlyph(",")
        FieldBox(labels[1], values[1], active == 1) { onSelect(1) }
        TemplateGlyph(")")
    }
}

@Composable
private fun TemplateGlyph(text: String, wide: Boolean = false) {
    Text(
        text = text,
        modifier = Modifier.width(scaled(if (wide) 28f else 10f)),
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = scaledSp(19f),
        fontWeight = FontWeight.Bold,
        style = NumTextStyle,
        textAlign = TextAlign.Center,
        maxLines = 1,
    )
}

@Composable
private fun ContextChip(text: String) {
    Box(
        modifier = Modifier
            .height(scaled(FIELD_HEIGHT_DU))
            .width(scaled(54f))
            .clip(RoundedCornerShape(scaled(12f)))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = scaled(4f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = scaledSp(15f),
            fontWeight = FontWeight.Bold,
            style = NumTextStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FieldBox(
    label: String,
    value: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(scaled(12f))
    Column(
        modifier = Modifier
            .height(scaled(FIELD_HEIGHT_DU))
            .width(scaled(62f))
            .clip(shape)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
            )
            .border(
                width = if (selected) scaled(1.5f) else scaled(1f),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = shape,
            )
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(horizontal = scaled(4f)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = scaledSp(10f),
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
        Text(
            text = value.ifEmpty { "·" },
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = scaledSp(15f),
            fontWeight = FontWeight.Bold,
            style = NumTextStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SymbolStrip(onSymbol: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(scaled(4f)),
    ) {
        SYMBOLS.forEach { symbol ->
            Box(
                modifier = Modifier
                    .width(scaled(SYMBOL_WIDTH_DU))
                    .height(scaled(SYMBOL_HEIGHT_DU))
                    .clip(RoundedCornerShape(scaled(8f)))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable(role = Role.Button, onClickLabel = symbol, onClick = { onSymbol(symbol) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = symbol,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = scaledSp(15f),
                    fontWeight = FontWeight.Bold,
                    style = NumTextStyle,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DialogKey(text: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(scaled(14f))
    Box(
        modifier = Modifier
            .width(scaled(KEY_WIDTH_DU))
            .height(scaled(KEY_HEIGHT_DU))
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(role = Role.Button, onClickLabel = text, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = scaledSp(19f),
            fontWeight = FontWeight.Bold,
            style = NumTextStyle,
            maxLines = 1,
        )
    }
}

@Composable
private fun NextBar(isLast: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(scaled(NEXT_BAR_DU))
            .clip(RoundedCornerShape(scaled(14f)))
            .background(
                if (isLast && enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
            )
            .clickable(
                enabled = !isLast || enabled,
                role = Role.Button,
                onClickLabel = if (isLast) "插入" else "下一项",
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (isLast) "插入 ✓" else "下一项 ›",
            color = if (isLast && enabled) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            fontSize = scaledSp(15f),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/** "." 开头补 0，避免插入 "^( .5)" 这类算式 */
private fun String.numericLiteral(): String = when {
    isEmpty() -> ""
    this == "." -> ""
    startsWith(".") -> "0$this"
    else -> this
}

/** 指数里带运算符时补括号，保证 "^1+2" 不会被读成 "(x^1)+2" */
private fun String.exponentBody(): String =
    if (any { it in "+-−×÷()" }) "($this)" else this

private const val BACKSPACE_GLYPH = "⌫"

private val KEY_ROWS = listOf(
    listOf("7", "8", "9"),
    listOf("4", "5", "6"),
    listOf("1", "2", "3"),
    listOf(".", "0", BACKSPACE_GLYPH),
)

private val SYMBOLS = listOf("√", "π", "e", "(", ")", "+", "-", "×", "÷", "%", "^")

private const val PANEL_WIDTH_DU = 214f

private const val KEY_GAP_DU = 5f

private const val KEY_WIDTH_DU = 60f

private const val KEY_HEIGHT_DU = 34f

private const val FIELD_HEIGHT_DU = 34f

private const val SYMBOL_WIDTH_DU = 26f

private const val SYMBOL_HEIGHT_DU = 22f

private const val NEXT_BAR_DU = 24f

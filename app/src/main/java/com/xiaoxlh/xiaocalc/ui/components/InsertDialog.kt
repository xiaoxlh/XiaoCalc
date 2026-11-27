package com.xiaoxlh.xiaocalc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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

/** 幂运算（只填次数）与对数（真数、底数）共用一个输入弹窗 */
enum class InsertKind { POWER, LOG }

@Composable
fun InsertArgumentDialog(
    kind: InsertKind,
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
    val canInsert = argument.isNotEmpty() && (kind == InsertKind.POWER || base.isNotEmpty())

    fun confirm() {
        if (!canInsert) return
        haptics(false)
        onInsert(
            when (kind) {
                InsertKind.POWER -> "^" + argument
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
                    top = scaled(10f),
                    bottom = scaled(10f),
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (kind == InsertKind.POWER) "幂运算" else "对数",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = scaledSp(17f),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Spacer(Modifier.height(scaled(7f)))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(scaled(6f)),
                ) {
                    labels.forEachIndexed { index, label ->
                        FieldChip(
                            label = label,
                            value = values[index],
                            selected = index == active,
                            onClick = {
                                haptics(false)
                                active = index
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(scaled(8f)))
                KEY_ROWS.forEach { row ->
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
                    Spacer(Modifier.height(scaled(KEY_GAP_DU)))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(scaled(8f)),
                ) {
                    DialogButton(
                        text = "取消",
                        onClick = onCancel,
                        container = MaterialTheme.colorScheme.surfaceContainerHighest,
                        content = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    DialogButton(
                        text = "插入",
                        onClick = ::confirm,
                        container = if (canInsert) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        content = if (canInsert) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        enabled = canInsert,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun FieldChip(
    label: String,
    value: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(scaled(14f))
    Column(
        modifier = modifier
            .height(scaled(FIELD_HEIGHT_DU))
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
            .padding(horizontal = scaled(6f)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = if (selected) "$label ·" else label,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontSize = scaledSp(12f),
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
        Text(
            text = value.ifEmpty { "—" },
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            fontSize = scaledSp(19f),
            fontWeight = FontWeight.Bold,
            style = NumTextStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
private fun DialogButton(
    text: String,
    onClick: () -> Unit,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .height(scaled(FIELD_HEIGHT_DU))
            .clip(RoundedCornerShape(scaled(16f)))
            .background(container)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = content,
            fontSize = scaledSp(17f),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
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

private const val BACKSPACE_GLYPH = "⌫"

private val KEY_ROWS = listOf(
    listOf("7", "8", "9"),
    listOf("4", "5", "6"),
    listOf("1", "2", "3"),
    listOf(".", "0", BACKSPACE_GLYPH),
)

private const val PANEL_WIDTH_DU = 224f

private const val KEY_GAP_DU = 6f

private const val KEY_WIDTH_DU = 64f

private const val KEY_HEIGHT_DU = 34f

private const val FIELD_HEIGHT_DU = 36f

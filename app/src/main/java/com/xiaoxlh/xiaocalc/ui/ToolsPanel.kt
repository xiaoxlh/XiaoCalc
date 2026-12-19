package com.xiaoxlh.xiaocalc.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.xiaoxlh.xiaocalc.adaptive.WatchLayout
import com.xiaoxlh.xiaocalc.adaptive.Zone
import com.xiaoxlh.xiaocalc.adaptive.scaled
import com.xiaoxlh.xiaocalc.adaptive.scaledSp
import com.xiaoxlh.xiaocalc.design.Motion
import com.xiaoxlh.xiaocalc.ui.components.WatchVectorIcons
import com.xiaoxlh.xiaocalc.ui.components.rememberKeyHaptics

@Composable
fun ToolsGrid(
    zone: Zone,
    onEquation: () -> Unit,
    onGraph: () -> Unit,
    onUnits: () -> Unit,
    onCurrency: () -> Unit,
    modifier: Modifier = Modifier,

    animated: Boolean = true,
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }

    val gap = WatchLayout.KEY_GAP
    val tileWidth = (zone.maxWidth - gap) / 2f
    // 「工具」小标题占位后，2×2 网格在剩余高度里平分
    val labelHeight = 20f
    val labelGap = 6f
    val tileHeight = (zone.height - labelHeight - labelGap - gap) / 2f

    Box(
        modifier = modifier
            .width(scaled(zone.maxWidth))
            .height(scaled(zone.height)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.height(scaled(labelHeight)), contentAlignment = Alignment.Center) {
                Text(
                    text = "工具",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = scaledSp(15f),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(scaled(labelGap)))
            Column(verticalArrangement = Arrangement.spacedBy(scaled(gap))) {
                Row(horizontalArrangement = Arrangement.spacedBy(scaled(gap))) {
                    ToolTile(
                        title = "方程求解",
                        subtitle = "一元、二元方程",
                        icon = WatchVectorIcons.Functions,
                        order = 0,
                        widthDu = tileWidth,
                        heightDu = tileHeight,
                        shown = shown,
                        animated = animated,
                        onClick = onEquation,
                    )
                    ToolTile(
                        title = "函数绘制",
                        subtitle = "绘制函数图像与函数工具",
                        icon = WatchVectorIcons.ShowChart,
                        order = 1,
                        widthDu = tileWidth,
                        heightDu = tileHeight,
                        shown = shown,
                        animated = animated,
                        onClick = onGraph,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(scaled(gap))) {
                    ToolTile(
                        title = "单位换算",
                        subtitle = "长度、质量、温度等",
                        icon = WatchVectorIcons.Straighten,
                        order = 2,
                        widthDu = tileWidth,
                        heightDu = tileHeight,
                        shown = shown,
                        animated = animated,
                        onClick = onUnits,
                    )
                    ToolTile(
                        title = "汇率换算",
                        subtitle = "常用货币汇率",
                        icon = WatchVectorIcons.CurrencyExchange,
                        order = 3,
                        widthDu = tileWidth,
                        heightDu = tileHeight,
                        shown = shown,
                        animated = animated,
                        onClick = onCurrency,
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    order: Int,
    widthDu: Float,
    heightDu: Float,
    shown: Boolean,
    animated: Boolean,
    onClick: () -> Unit,
) {
    val haptics = rememberKeyHaptics(true)
    val progress by animateFloatAsState(
        targetValue = if (!animated || shown) 1f else 0f,
        animationSpec = tween(
            durationMillis = Motion.DURATION_MEDIUM1,
            delayMillis = order * STAGGER_MS,
            easing = Motion.EmphasizedDecelerate,
        ),
        label = "toolTile$order",
    )
    Box(
        modifier = Modifier
            .width(scaled(widthDu))
            .height(scaled(heightDu))
            .graphicsLayer {
                alpha = progress
                val s = 0.88f + 0.12f * progress
                scaleX = s
                scaleY = s
            }
            .clip(RoundedCornerShape(scaled(22f)))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(
                role = Role.Button,
                onClickLabel = title,
                onClick = {
                    haptics(false)
                    onClick()
                },
            )
            .padding(horizontal = scaled(5f), vertical = scaled(3f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(scaled(22f))
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(scaled(14f)),
                )
            }
            Spacer(Modifier.height(scaled(1f)))
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = scaledSp(18f),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = scaledSp(10.5f),
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private const val STAGGER_MS = 45

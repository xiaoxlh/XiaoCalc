package com.xiaoxlh.xiaocalc.ui.components

import androidx.wear.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.xiaoxlh.xiaocalc.design.scrim

fun Modifier.overlayBlur(active: Boolean, enabled: Boolean): Modifier =
    if (active && enabled) this.blur(radius = 24.dp) else this

/**
 * 遮罩底色。
 *
 * 深色遮罩（scrim，80% 黑）会把身后的页面压成一片纯黑，模糊就白做了——
 * 这才是“开了背景模糊反而更黑”的原因。开着模糊时改用浅遮罩，
 * 让模糊后的页面仍能透出来；关掉模糊时维持原来的深遮罩。
 */
@Composable
fun overlayScrim(blurEnabled: Boolean): Color =
    if (blurEnabled) MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)
    else MaterialTheme.colorScheme.scrim

/** Clip content to the round screen (no-op on square displays). */
fun Modifier.discClip(round: Boolean): Modifier = if (round) clip(DiscShape) else this

private val DiscShape: Shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val diameter = minOf(size.width, size.height)
        val radius = diameter / 2f
        return Outline.Generic(
            Path().apply {
                addOval(
                    Rect(
                        offset = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f),
                        size = Size(diameter, diameter),
                    ),
                )
            },
        )
    }
}

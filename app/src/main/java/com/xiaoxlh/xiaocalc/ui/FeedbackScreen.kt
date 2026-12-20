package com.xiaoxlh.xiaocalc.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.xiaoxlh.xiaocalc.adaptive.LocalWatchMetrics
import com.xiaoxlh.xiaocalc.adaptive.scaled
import com.xiaoxlh.xiaocalc.adaptive.scaledSp
import com.xiaoxlh.xiaocalc.ui.components.ClockText
import com.xiaoxlh.xiaocalc.ui.components.PageTitle
import com.xiaoxlh.xiaocalc.ui.components.RotaryScrollHandler
import com.xiaoxlh.xiaocalc.ui.components.SectionLabel
import com.xiaoxlh.xiaocalc.ui.components.WatchBackButton
import com.xiaoxlh.xiaocalc.ui.components.WatchScrollIndicator
import com.xiaoxlh.xiaocalc.ui.components.WatchScrollPage
import com.xiaoxlh.xiaocalc.ui.components.curvedItem
import com.xiaoxlh.xiaocalc.ui.components.rememberKeyHaptics

@Composable
fun FeedbackScreen(
    time: String,
    onNavigate: (AppPage) -> Unit,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true,
    scroll: ScrollState = rememberScrollState(),
    showBackButton: Boolean = false,
) {
    val layout = LocalWatchMetrics.current.layout
    val haptics = rememberKeyHaptics(hapticsEnabled)
    var viewport by remember { mutableStateOf(IntSize.Zero) }

    Box(modifier.fillMaxSize()) {
        RotaryScrollHandler(AppPage.FEEDBACK, scroll)
        WatchScrollPage(
            layout = layout,
            scroll = scroll,
            modifier = Modifier.fillMaxSize(),
            leading = {
                if (showBackButton) {
                    WatchBackButton(
                        onClick = {
                            haptics(false)
                            onNavigate(AppPage.SETTINGS)
                        },
                    )
                }
            },
            center = { ClockText(time, scroll = scroll, zone = layout.header) },
            onViewportChanged = { viewport = it },
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PageTitle("反馈与交流")
                Spacer(Modifier.height(scaled(8f)))
                Text(
                    text = "遇到问题、想要新功能，或只是想聊聊，都欢迎通过下面的方式找到我。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = scaledSp(14f),
                    lineHeight = scaledSp(19f),
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .curvedItem()
                        .padding(horizontal = scaled(4f)),
                )
                Spacer(Modifier.height(scaled(12f)))
                SectionLabel("联系方式", Modifier.fillMaxWidth())
                Spacer(Modifier.height(scaled(6f)))
                FeedbackCard(
                    label = "QQ 群",
                    value = "1135630350",
                    description = "在 QQ 中搜索群号，加入「体验报告」群聊",
                )
                Spacer(Modifier.height(scaled(6f)))
                FeedbackCard(
                    label = "GitHub / 0o0 社区",
                    value = "@xiaoxlh",
                    description = "在 GitHub 或 0o0.site 社区留言、提 Issue",
                )
                Spacer(Modifier.height(scaled(6f)))
                FeedbackCard(
                    label = "在线反馈",
                    value = "0o0.site",
                    description = "登录 0o0.site 或 GitHub 提交反馈",
                )
                Spacer(Modifier.height(scaled(16f)))
            }
        }
        WatchScrollIndicator(scroll = scroll, viewportPx = viewport.height.toFloat())
    }
}

@Composable
private fun FeedbackCard(
    label: String,
    value: String,
    description: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .curvedItem()
            .clip(RoundedCornerShape(scaled(22f)))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = scaled(16f), vertical = scaled(10f)),
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = scaledSp(12.5f),
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
        Spacer(Modifier.height(scaled(1f)))
        Text(
            text = value,
            color = MaterialTheme.colorScheme.primary,
            fontSize = scaledSp(22f),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Spacer(Modifier.height(scaled(2f)))
        Text(
            text = description,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = scaledSp(13f),
            lineHeight = scaledSp(17f),
            fontWeight = FontWeight.Normal,
            maxLines = 2,
        )
    }
}

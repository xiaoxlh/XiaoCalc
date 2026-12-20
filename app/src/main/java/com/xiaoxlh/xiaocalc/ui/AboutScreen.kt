package com.xiaoxlh.xiaocalc.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.xiaoxlh.xiaocalc.BuildConfig
import com.xiaoxlh.xiaocalc.R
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
import com.xiaoxlh.xiaocalc.ui.components.WatchVectorIcons
import com.xiaoxlh.xiaocalc.ui.components.curvedItem
import com.xiaoxlh.xiaocalc.ui.components.rememberKeyHaptics

/** 关于页里的一个开源项目：名称 / 用来做什么 / 许可证 / 源码地址。 */
private data class OssProject(
    val name: String,
    val usage: String,
    val license: String,
    val url: String,
)

private val OSS_PROJECTS = listOf(
    OssProject(
        name = "Jetpack Compose",
        usage = "界面构建 · Material 图标",
        license = "Apache-2.0",
        url = "github.com/androidx/androidx",
    ),
    OssProject(
        name = "Wear Compose",
        usage = "手表 Material 3 组件与基座",
        license = "Apache-2.0",
        url = "github.com/androidx/androidx",
    ),
    OssProject(
        name = "Kotlin",
        usage = "开发语言 · 协程运行时",
        license = "Apache-2.0",
        url = "github.com/JetBrains/kotlin",
    ),
    OssProject(
        name = "AndroidX 基础库",
        usage = "核心适配 · 启动画面",
        license = "Apache-2.0",
        url = "github.com/androidx/androidx",
    ),
    OssProject(
        name = "Material Color Utilities",
        usage = "主题配色生成",
        license = "Apache-2.0",
        url = "github.com/google/material-color-utilities",
    ),
    OssProject(
        name = "CN Wear Overlay",
        usage = "国产手表表冠与触觉适配",
        license = "Apache-2.0",
        url = "github.com/Star-ZER0/cnwearoverlay",
    ),
)

@Composable
fun AboutScreen(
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
        RotaryScrollHandler(AppPage.ABOUT, scroll)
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
                PageTitle("关于")
                Spacer(Modifier.height(scaled(12f)))

                // 应用信息：图标 + 名称 + 版本
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .curvedItem()
                        .clip(RoundedCornerShape(scaled(24f)))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = scaled(16f), vertical = scaled(12f)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_xiaocalc_logo),
                        contentDescription = null,
                        modifier = Modifier.size(scaled(52f)),
                    )
                    Spacer(Modifier.width(scaled(12f)))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "XiaoCalc 小计算",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = scaledSp(21f),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(scaled(3f)))
                        Text(
                            text = "版本 ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = scaledSp(14f),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(scaled(2f)))
                        Text(
                            text = "抬手即算 · 简单好用",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = scaledSp(13.5f),
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(scaled(8f)))

                // 隐私与版权
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .curvedItem()
                        .clip(RoundedCornerShape(scaled(24f)))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = scaled(16f), vertical = scaled(10f)),
                    verticalArrangement = Arrangement.spacedBy(scaled(6f)),
                ) {
                    InfoLine("默认离线 · 不收集数据")
                    InfoLine("仅货币汇率需联网，且默认关闭")
                    InfoLine("© Xiaoxiao 2026")
                }
                Spacer(Modifier.height(scaled(14f)))

                SectionLabel("开源许可", Modifier.fillMaxWidth())
                Spacer(Modifier.height(scaled(3f)))
                Text(
                    text = "感谢以下开源项目，以下均以 Apache License 2.0 授权",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = scaledSp(12.5f),
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .curvedItem()
                        .padding(horizontal = scaled(4f)),
                )
                Spacer(Modifier.height(scaled(6f)))
                OSS_PROJECTS.forEachIndexed { index, project ->
                    OssCard(project)
                    if (index != OSS_PROJECTS.lastIndex) Spacer(Modifier.height(scaled(5f)))
                }
                Spacer(Modifier.height(scaled(12f)))

                // 字体不是开源项目，单独一行说明许可
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .curvedItem()
                        .clip(RoundedCornerShape(scaled(20f)))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = scaled(16f), vertical = scaled(9f)),
                ) {
                    Text(
                        text = "字体 · MiSans",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = scaledSp(15f),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(scaled(2f)))
                    Text(
                        text = "© Xiaomi · MiSans 字体知识产权许可协议 · hyperos.mi.com/font",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = scaledSp(11.5f),
                        fontWeight = FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(scaled(16f)))
            }
        }
        WatchScrollIndicator(scroll = scroll, viewportPx = viewport.height.toFloat())
    }
}

@Composable
private fun InfoLine(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = scaledSp(14f),
        fontWeight = FontWeight.Normal,
        maxLines = 1,
    )
}

@Composable
private fun OssCard(project: OssProject) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .curvedItem()
            .clip(RoundedCornerShape(scaled(20f)))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = scaled(14f), vertical = scaled(8f)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = project.name,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = scaledSp(16f),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(scaled(6f)))
            LicenseChip(project.license)
        }
        Spacer(Modifier.height(scaled(1f)))
        Text(
            text = project.usage,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = scaledSp(13f),
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(scaled(3f)))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = WatchVectorIcons.GitHub,
                contentDescription = "GitHub",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(scaled(12f)),
            )
            Spacer(Modifier.width(scaled(4f)))
            Text(
                text = project.url,
                color = MaterialTheme.colorScheme.primary,
                fontSize = scaledSp(12.5f),
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LicenseChip(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        fontSize = scaledSp(11.5f),
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = scaled(7f), vertical = scaled(2f)),
    )
}

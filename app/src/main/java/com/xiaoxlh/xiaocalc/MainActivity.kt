package com.xiaoxlh.xiaocalc

import android.os.Bundle
import android.util.Log
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.xiaoxlh.xiaocalc.adaptive.WatchFrame
import com.xiaoxlh.xiaocalc.adaptive.LocalWatchMetrics
import com.xiaoxlh.xiaocalc.calc.CalculatorState
import com.xiaoxlh.xiaocalc.calc.CurrencyState
import com.xiaoxlh.xiaocalc.calc.EquationState
import com.xiaoxlh.xiaocalc.calc.GraphState
import com.xiaoxlh.xiaocalc.calc.SharedPreferencesStores
import com.xiaoxlh.xiaocalc.calc.Stores
import com.xiaoxlh.xiaocalc.calc.UnitConverterState
import com.xiaoxlh.xiaocalc.calc.themeSpec
import com.xiaoxlh.xiaocalc.design.Motion
import com.xiaoxlh.xiaocalc.design.XiaoCalcTheme
import com.xiaoxlh.xiaocalc.ui.AppPage
import com.xiaoxlh.xiaocalc.ui.AboutScreen
import com.xiaoxlh.xiaocalc.ui.CalculatorScreen
import com.xiaoxlh.xiaocalc.data.FrankfurterRateSource
import com.xiaoxlh.xiaocalc.ui.CurrencyScreen
import com.xiaoxlh.xiaocalc.ui.DiagnosticsScreen
import com.xiaoxlh.xiaocalc.ui.EquationScreen
import com.xiaoxlh.xiaocalc.ui.FeedbackScreen
import com.xiaoxlh.xiaocalc.ui.GraphScreen
import com.xiaoxlh.xiaocalc.ui.HistoryScreen
import com.xiaoxlh.xiaocalc.ui.SettingsScreen
import com.xiaoxlh.xiaocalc.ui.ThemeScreen
import com.xiaoxlh.xiaocalc.ui.UnitsScreen
import com.xiaoxlh.xiaocalc.ui.WelcomeScreen
import com.xiaoxlh.xiaocalc.ui.WideSidePanel
import com.xiaoxlh.xiaocalc.ui.components.LocalRotaryHub
import com.xiaoxlh.xiaocalc.ui.components.RotaryHub
import com.xiaoxlh.xiaocalc.ui.components.RotaryProbe
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlinx.coroutines.delay

private const val ROTARY_TAG = "XiaoCalcRotary"

class MainActivity : ComponentActivity() {
    private val rotaryHub = RotaryHub()

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        if (ev.action == MotionEvent.ACTION_SCROLL && ev.isScrollSource()) {
            val delta = ev.getAxisValue(MotionEvent.AXIS_SCROLL)
                .takeIf { it != 0f }
                ?: ev.getAxisValue(MotionEvent.AXIS_VSCROLL)
            if (delta != 0f) {
                rotaryHub.dispatch(delta)
                return true
            }
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    private fun MotionEvent.isScrollSource(): Boolean =
        isFromSource(InputDevice.SOURCE_ROTARY_ENCODER) ||
            isFromSource(InputDevice.SOURCE_MOUSE) ||
            isFromSource(InputDevice.SOURCE_TRACKBALL)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        val stores = SharedPreferencesStores(this)
        if (BuildConfig.DEBUG) {
            RotaryProbe.init(this)
            RotaryProbe.reset()
        }
        setContent {
            CompositionLocalProvider(LocalRotaryHub provides rotaryHub) {
                XiaoCalcApp(
                    stores = stores,
                    welcomeCompleted = remember { stores.isWelcomeCompleted() },
                )
            }
        }
    }
}

@Composable
private fun XiaoCalcApp(stores: Stores, welcomeCompleted: Boolean) {
    val controller = remember(stores) { CalculatorState(stores, stores) }

    val converter = remember { UnitConverterState() }

    val equation = remember { EquationState() }

    val graph = remember { GraphState() }

    val rateSource = remember { FrankfurterRateSource() }
    val currency = remember(stores) { CurrencyState(stores) }

    var page by rememberSaveable {
        mutableStateOf(if (welcomeCompleted) AppPage.CALCULATOR else AppPage.WELCOME)
    }

    val clock = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    var time by remember { mutableStateOf(clock.format(Date())) }
    LaunchedEffect(clock) {
        while (true) {
            val now = Date()
            time = clock.format(now)
            delay(60_000L - now.time % 60_000L)
        }
    }

    BackHandler(enabled = page != AppPage.CALCULATOR && page != AppPage.WELCOME) {
        page = backTarget(page)
    }

    val rotaryHub = LocalRotaryHub.current
    SideEffect { rotaryHub.currentPage = page }

    // 宽窗（WSA 最大化 / 桌面窗口）才用得到的右侧常驻栏；欢迎页与历史页不显示
    val widePanel: (@Composable () -> Unit)? = if (page != AppPage.WELCOME && page != AppPage.HISTORY) {
        { WideSidePanel(controller = controller, onNavigate = { page = it }) }
    } else {
        null
    }

    XiaoCalcTheme(theme = controller.settings.themeSpec()) {
        WatchFrame(widePanel = widePanel) {
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    val forward = targetState != AppPage.CALCULATOR
                    val direction = if (forward) 1 else -1
                    (
                        slideInHorizontally(Motion.enter(Motion.DURATION_MEDIUM2)) {
                            it * direction
                        } +
                            fadeIn(tween(Motion.DURATION_SHORT4, easing = Motion.EmphasizedDecelerate)) +
                            scaleIn(
                                initialScale = 0.96f,
                                animationSpec = Motion.enter(Motion.DURATION_MEDIUM1),
                            )
                        ).togetherWith(
                        slideOutHorizontally(Motion.exit(Motion.DURATION_SHORT4)) {
                            -it * direction
                        } +
                            fadeOut(tween(Motion.DURATION_SHORT3, easing = Motion.EmphasizedAccelerate)) +
                            scaleOut(
                                targetScale = 0.96f,
                                animationSpec = Motion.exit(Motion.DURATION_SHORT4),
                            ),
                    )
                },
                modifier = Modifier
                    .clipToBounds()
                    .edgeSwipeBack(
                        enabled = page != AppPage.CALCULATOR && page != AppPage.WELCOME,
                        round = LocalWatchMetrics.current.round,
                        onBack = { page = backTarget(page) },
                    ),
                label = "page",
            ) { target ->
                when (target) {
                    AppPage.WELCOME -> WelcomeScreen(
                        time = time,
                        onComplete = {
                            stores.markWelcomeCompleted()
                            page = AppPage.CALCULATOR
                        },
                        showBackButton = controller.settings.showBackButton,
                        onShowBackButtonChange = { value ->
                            controller.updateSettings { it.copy(showBackButton = value) }
                        },
                    )
                    AppPage.CALCULATOR -> CalculatorScreen(
                        controller = controller,
                        time = time,
                        onNavigate = { page = it },
                    )
                    AppPage.HISTORY -> HistoryScreen(
                        controller = controller,
                        time = time,
                        onNavigate = { page = it },
                        showBackButton = controller.settings.showBackButton,
                    )
                    AppPage.SETTINGS -> SettingsScreen(
                        controller = controller,
                        time = time,
                        onNavigate = { page = it },
                        showBackButton = controller.settings.showBackButton,
                    )
                    AppPage.THEME -> ThemeScreen(
                        controller = controller,
                        time = time,
                        onNavigate = { page = it },
                        showBackButton = controller.settings.showBackButton,
                    )
                    AppPage.DIAGNOSTICS -> DiagnosticsScreen(
                        time = time,
                        hapticsEnabled = controller.settings.haptics,
                        onNavigate = { page = it },
                        showBackButton = controller.settings.showBackButton,
                    )
                    AppPage.ABOUT -> AboutScreen(
                        time = time,
                        hapticsEnabled = controller.settings.haptics,
                        onNavigate = { page = it },
                        showBackButton = controller.settings.showBackButton,
                    )
                    AppPage.FEEDBACK -> FeedbackScreen(
                        time = time,
                        hapticsEnabled = controller.settings.haptics,
                        onNavigate = { page = it },
                        showBackButton = controller.settings.showBackButton,
                    )
                    AppPage.UNITS -> UnitsScreen(
                        converter = converter,
                        settings = controller.settings,
                        time = time,
                        hapticsEnabled = controller.settings.haptics,
                        onNavigate = { page = it },
                        showBackButton = controller.settings.showBackButton,
                    )
                    AppPage.EQUATION -> EquationScreen(
                        state = equation,
                        settings = controller.settings,
                        time = time,
                        hapticsEnabled = controller.settings.haptics,
                        onNavigate = { page = it },
                        showBackButton = controller.settings.showBackButton,
                    )
                    AppPage.GRAPH -> GraphScreen(
                        state = graph,
                        settings = controller.settings,
                        time = time,
                        hapticsEnabled = controller.settings.haptics,
                        onNavigate = { page = it },
                        showBackButton = controller.settings.showBackButton,
                    )
                    AppPage.CURRENCY -> CurrencyScreen(
                        state = currency,
                        source = rateSource,
                        settings = controller.settings,
                        time = time,
                        hapticsEnabled = controller.settings.haptics,
                        onNavigate = { page = it },
                        onAuthorize = {
                            controller.updateSettings { it.copy(allowNetwork = true) }
                        },
                        showBackButton = controller.settings.showBackButton,
                    )
                }
            }
        }
    }
}

private fun backTarget(page: AppPage): AppPage = when (page) {
    AppPage.THEME, AppPage.DIAGNOSTICS, AppPage.ABOUT, AppPage.FEEDBACK -> AppPage.SETTINGS
    else -> AppPage.CALCULATOR
}

/**
 * 从屏幕左缘向右滑动返回上一级。
 *
 * 圆屏只有贴着圆周的一圈可用，所以起点判据是「在左半圆且距边缘 band 以内」；方屏 / 宽窗则
 * 直接看左边缘一条竖带。子组件（滑块、图表拖动、历史滑动删除等）一旦消费事件就立即放弃，
 * 不抢它们的横向手势；竖直方向的滑动也放行给列表。
 */
private fun Modifier.edgeSwipeBack(
    enabled: Boolean,
    round: Boolean,
    onBack: () -> Unit,
): Modifier = if (!enabled) {
    this
} else {
    pointerInput(round) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val width = size.width.toFloat()
            val height = size.height.toFloat()
            val edge = if (round) width * 0.075f else width * 0.10f
            val start = down.position
            val fromEdge = if (round) {
                val dx = start.x - width / 2f
                val dy = start.y - height / 2f
                dx < 0f && hypot(dx, dy) >= width / 2f - edge
            } else {
                start.x <= edge
            }
            if (!fromEdge) return@awaitEachGesture

            var claimed = false
            var tracking = true
            while (tracking) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed || change.isConsumed) break
                val dx = change.position.x - start.x
                val dy = change.position.y - start.y
                if (!claimed) {
                    when {
                        dx > viewConfiguration.touchSlop && dx > abs(dy) * 1.5f -> claimed = true
                        abs(dy) > viewConfiguration.touchSlop -> tracking = false
                    }
                }
                if (claimed) {
                    change.consume()
                    if (dx >= width * 0.22f) {
                        onBack()
                        tracking = false
                    }
                }
            }
        }
    }
}

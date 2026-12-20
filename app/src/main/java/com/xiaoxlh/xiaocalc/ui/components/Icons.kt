package com.xiaoxlh.xiaocalc.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

object WatchVectorIcons {
    private const val BACKSPACE_PATH =
        "M22 3H7c-.69 0-1.23.35-1.59.88L0 12l5.41 8.11c.36.53.9.89 1.59.89h15c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2z" +
            "M19 15.59L17.59 17 14 13.41 10.41 17 9 15.59 12.59 12 9 8.41 10.41 7 14 10.59 17.59 7 19 8.41 15.41 12z"

    val Backspace: ImageVector by lazy {
        vector(BACKSPACE_PATH)
    }

    private const val COPY_PATH =
        "M16 1H4c-1.1 0-2 .9-2 2v14h2V3h12V1z" +
            "M19 5H8c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h11c1.1 0 2-.9 2-2V7c0-1.1-.9-2-2-2z" +
            "M19 21H8V7h11v14z"

    val Copy: ImageVector by lazy {
        vector(COPY_PATH)
    }

    private const val SWAP_PATH =
        "M6.99 11L3 15l3.99 4v-3H14v-2H6.99v-3z" +
            "M21 9l-3.99-4v3H10v2h7.01v3L21 9z"

    val Swap: ImageVector by lazy {
        vector(SWAP_PATH)
    }

    private const val CHEVRON_DOWN_PATH = "M7 10l5 5 5-5z"

    val ChevronDown: ImageVector by lazy {
        vector(CHEVRON_DOWN_PATH)
    }

    private const val REFRESH_PATH =
        "M17.65 6.35C16.2 4.9 14.21 4 12 4c-4.42 0-7.99 3.58-8 8s3.57 8 8 8" +
            "c3.73 0 6.84-2.55 7.73-6h-2.08c-.82 2.33-3.04 4-5.65 4-3.31 0-6-2.69-6-6" +
            "s2.69-6 6-6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z"

    val Refresh: ImageVector by lazy {
        vector(REFRESH_PATH)
    }

    private const val APPS_PATH =
        "M4 8h4V4H4v4zm6 12h4v-4h-4v4zm-6 0h4v-4H4v4zm0-6h4v-4H4v4z" +
            "m6 0h4v-4h-4v4zm6-10v4h4V4h-4zm-6 4h4V4h-4v4zm6 6h4v-4h-4v4zm0 6h4v-4h-4v4z"

    val Apps: ImageVector by lazy {
        vector(APPS_PATH)
    }

    private const val ARROW_FORWARD_PATH = "M12 4l-1.41 1.41L16.17 11H4v2h12.17l-5.58 5.59L12 20l8-8z"

    val ArrowForward: ImageVector by lazy {
        vector(ARROW_FORWARD_PATH)
    }

    private const val PLUS_PATH = "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z"

    val Plus: ImageVector by lazy {
        vector(PLUS_PATH)
    }

    private const val REMOVE_PATH = "M19 13H5v-2h14v2z"

    val Remove: ImageVector by lazy {
        vector(REMOVE_PATH)
    }

    private const val CLOSE_PATH =
        "M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z"

    val Close: ImageVector by lazy {
        vector(CLOSE_PATH)
    }

    private const val EDIT_PATH =
        "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25z" +
            "M20.71 7.04c.39-.39.39-1.02 0-1.41l-2.34-2.34a.9959.9959 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z"

    val Edit: ImageVector by lazy {
        vector(EDIT_PATH)
    }

    private const val FUNCTIONS_PATH = "M18 4H6v2l6.5 6L6 18v2h12v-3h-7l5-5-5-5h7V4z"

    /** 解方程：Σ */
    val Functions: ImageVector by lazy {
        vector(FUNCTIONS_PATH)
    }

    private const val SHOW_CHART_PATH =
        "M3.5 18.49l6-6.01 4 4L22 6.92l-1.41-1.41-7.09 7.97-4-4L2 16.99z"

    /** 函数图像：折线图 */
    val ShowChart: ImageVector by lazy {
        vector(SHOW_CHART_PATH)
    }

    private const val STRAIGHTEN_PATH =
        "M21 6H3c-1.1 0-2 .9-2 2v8c0 1.1.9 2 2 2h18c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2zm0 10H3V8h2v4h2V8h2v4h2V8h2v4h2V8h2v4h2V8h2v8z"

    /** 单位换算：刻度尺 */
    val Straighten: ImageVector by lazy {
        vector(STRAIGHTEN_PATH)
    }

    private const val CURRENCY_EXCHANGE_PATH =
        "M12.89,11.1c-1.78-0.59-2.64-0.96-2.64-1.9c0-1.02,1.11-1.39,1.81-1.39c1.31,0,1.79,0.99,1.9,1.34l1.58-0.67" +
            "C15.39,8.03,14.72,6.56,13,6.24V5h-2v1.26C8.52,6.82,8.51,9.12,8.51,9.22c0,2.27,2.25,2.91,3.35,3.31" +
            "c1.58,0.56,2.28,1.07,2.28,2.03c0,1.13-1.05,1.61-1.98,1.61c-1.82,0-2.34-1.87-2.4-2.09L8.1,14.75" +
            "c0.63,2.19,2.28,2.78,2.9,2.96V19h2v-1.24c0.4-0.09,2.9-0.59,2.9-3.22C15.9,13.15,15.29,11.93,12.89,11.1z" +
            "M3,21H1v-6h6v2l-2.48,0c1.61,2.41,4.36,4,7.48,4c4.97,0,9-4.03,9-9h2c0,6.08-4.92,11-11,11c-3.72,0-7.01-1.85-9-4.67L3,21z" +
            "M1,12C1,5.92,5.92,1,12,1c3.72,0,7.01,1.85,9,4.67L21,3h2v6h-6V7l2.48,0C17.87,4.59,15.12,3,12,3c-4.97,0-9,4.03-9,9H1z"

    /** 货币换算：货币符号 + 环形箭头 */
    val CurrencyExchange: ImageVector by lazy {
        vector(CURRENCY_EXCHANGE_PATH)
    }

    /** GitHub 标志（octicons mark-github，16×16 视图）。 */
    private const val GITHUB_PATH =
        "M8 0C3.58 0 0 3.58 0 8c0 3.54 2.29 6.53 5.47 7.59.4.07.55-.17.55-.38 0-.19-.01-.82-.01-1.49" +
            "-2.01.37-2.53-.49-2.69-.94-.09-.23-.48-.94-.82-1.13-.28-.15-.68-.52-.01-.53.63-.01 1.08.58 1.23.82" +
            ".72 1.21 1.87.87 2.33.66.07-.52.28-.87.51-1.07-1.78-.2-3.64-.89-3.64-3.95 0-.87.31-1.59.82-2.15" +
            "-.08-.2-.36-1.02.08-2.12 0 0 .67-.21 2.2.82.64-.18 1.32-.27 2-.27s1.36.09 2 .27c1.53-1.04 2.2-.82 2.2-.82" +
            ".44 1.1.16 1.92.08 2.12.51.56.82 1.27.82 2.15 0 3.07-1.87 3.75-3.65 3.95.29.25.54.73.54 1.48 " +
            "0 1.07-.01 1.93-.01 2.2 0 .21.15.46.55.38A8.01 8.01 0 0 0 16 8c0-4.42-3.58-8-8-8z"

    val GitHub: ImageVector by lazy {
        ImageVector.Builder(
            name = "WatchIcon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 16f,
            viewportHeight = 16f,
        ).apply {
            addPath(
                pathData = PathParser().parsePathString(GITHUB_PATH).toNodes(),
                fill = SolidColor(Color.Black),
            )
        }.build()
    }

    private fun vector(path: String): ImageVector =
        ImageVector.Builder(
            name = "WatchIcon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            addPath(
                pathData = PathParser().parsePathString(path).toNodes(),
                fill = SolidColor(Color.Black),
            )
        }.build()
}

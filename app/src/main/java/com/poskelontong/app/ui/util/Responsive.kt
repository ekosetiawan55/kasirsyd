package com.poskelontong.app.ui.util

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize

/**
 * Klasifikasi ruang aplikasi yang sebenarnya (bukan jenis perangkat).
 * Memakai WindowSizeClass dari Material 3 yang membaca ukuran kontainer
 * jendela — sehingga benar pada multi-window / split screen.
 */
enum class WindowWidth { Compact, Medium, Expanded }

val WindowWidth.isCompact: Boolean get() = this == WindowWidth.Compact
val WindowWidth.isExpanded: Boolean get() = this == WindowWidth.Expanded
val WindowWidth.supportsTwoPane: Boolean get() = this != WindowWidth.Compact

data class AdaptiveLayout(
    val width: WindowWidth,
    val isCompactHeight: Boolean,
    val showSideNavigation: Boolean,
    val twoPane: Boolean
) {
    val isCompact get() = width.isCompact
    val isExpanded get() = width.isExpanded
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun rememberAdaptiveLayout(): AdaptiveLayout {
    // LocalWindowInfo mengikuti ukuran kontainer jendela (termasuk multi-window).
    val containerSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val sizeClass = remember(containerSize, density) {
        with(density) {
            WindowSizeClass.calculateFromSize(
                DpSize(containerSize.width.toDp(), containerSize.height.toDp())
            )
        }
    }
    return remember(sizeClass) {
        val width = when (sizeClass.widthSizeClass) {
            WindowWidthSizeClass.Compact -> WindowWidth.Compact
            WindowWidthSizeClass.Medium -> WindowWidth.Medium
            else -> WindowWidth.Expanded
        }
        AdaptiveLayout(
            width = width,
            isCompactHeight = sizeClass.heightSizeClass == WindowHeightSizeClass.Compact,
            showSideNavigation = width != WindowWidth.Compact,
            twoPane = width != WindowWidth.Compact
        )
    }
}

/** Kompatibel dengan pemanggil lama; sekarang mengikuti ukuran jendela nyata. */
@Composable
fun rememberWindowWidth(): WindowWidth = rememberAdaptiveLayout().width

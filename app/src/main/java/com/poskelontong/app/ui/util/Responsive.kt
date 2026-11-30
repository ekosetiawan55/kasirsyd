package com.poskelontong.app.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Klasifikasi lebar layar (mirip WindowSizeClass sederhana).
 * Dipakai agar UI nyaman baik di HP portrait maupun tablet landscape,
 * berdasarkan lebar aktual, bukan jenis perangkat.
 */
enum class WindowWidth { Compact, Medium, Expanded }

val WindowWidth.isCompact: Boolean get() = this == WindowWidth.Compact
val WindowWidth.isExpanded: Boolean get() = this == WindowWidth.Expanded

/** True bila layar cukup lebar untuk layout 2 panel berdampingan. */
val WindowWidth.supportsTwoPane: Boolean get() = this != WindowWidth.Compact

@Composable
fun rememberWindowWidth(): WindowWidth {
    val width: Dp = LocalConfiguration.current.screenWidthDp.dp
    return remember(width) {
        when {
            width < 600.dp -> WindowWidth.Compact
            width < 840.dp -> WindowWidth.Medium
            else -> WindowWidth.Expanded
        }
    }
}
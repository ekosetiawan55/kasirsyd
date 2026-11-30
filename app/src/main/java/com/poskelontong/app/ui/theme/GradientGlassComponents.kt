package com.poskelontong.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Latar Gradient Glass: gradien lembut dengan beberapa "blob" warna.
 * Murni Compose, aman di minSdk 24 (tanpa RenderEffect / library tambahan).
 */
@Composable
fun GradientGlassBackdrop(content: @Composable () -> Unit) {
    val dark = LocalAppDarkTheme.current
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(
            modifier = Modifier.fillMaxSize().drawBehind {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = if (dark) {
                            listOf(
                                Color(0xFF070B18),
                                Color(0xFF111A35),
                                Color(0xFF070B18)
                            )
                        } else {
                            listOf(
                                Color(0xFFF5F9FF),
                                Color(0xFFE8F1FF),
                                Color(0xFFFDF5FA)
                            )
                        }
                    )
                )

                val w = size.width
                val h = size.height
                val blobRadius = maxOf(w, h) * 0.62f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = if (dark) {
                            listOf(Color(0x664A7BFF), Color(0x004A7BFF))
                        } else {
                            listOf(Color(0x4D7FB6FF), Color(0x007FB6FF))
                        },
                        center = Offset(w * 0.16f, h * 0.12f),
                        radius = blobRadius
                    ),
                    radius = blobRadius,
                    center = Offset(w * 0.16f, h * 0.12f)
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = if (dark) {
                            listOf(Color(0x4D8A5CFF), Color(0x008A5CFF))
                        } else {
                            listOf(Color(0x3DFFB3D1), Color(0x00FFB3D1))
                        },
                        center = Offset(w * 0.9f, h * 0.68f),
                        radius = blobRadius * 0.8f
                    ),
                    radius = blobRadius * 0.8f,
                    center = Offset(w * 0.9f, h * 0.68f)
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = if (dark) {
                            listOf(Color(0x4DB388FF), Color(0x00B388FF))
                        } else {
                            listOf(Color(0x33B388FF), Color(0x00B388FF))
                        },
                        center = Offset(w * 0.45f, h * 1.02f),
                        radius = blobRadius * 0.7f
                    ),
                    radius = blobRadius * 0.7f,
                    center = Offset(w * 0.45f, h * 1.02f)
                )
            }
        )
        content()
    }
}

/** Panel kaca transparan dengan highlight tepi dan shadow lembut. */
@Composable
fun GradientGlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = LocalAppDarkTheme.current

    val fill = Brush.linearGradient(
        colors = if (dark) {
            listOf(Color(0x40263347), Color(0x2A1B2540))
        } else {
            listOf(Color(0xE6FFFFFF), Color(0xB3EAF2FF))
        }
    )
    val edge = Brush.linearGradient(
        colors = if (dark) {
            listOf(Color(0x99FFFFFF), Color(0x33FFFFFF), Color(0x66A9C8FF))
        } else {
            listOf(Color(0xFFFFFFFF), Color(0x80FFFFFF), Color(0x66B7D8FF))
        }
    )

    val clickableModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Column(
        modifier = modifier
            .shadow(
                elevation = if (dark) 16.dp else 8.dp,
                shape = shape,
                ambientColor = if (dark) Color(0x80000000) else Color(0x1A3A5A80),
                spotColor = if (dark) Color(0x99000000) else Color(0x263A5A80)
            )
            .clip(shape)
            .drawBehind {
                drawRect(brush = fill)
                drawRect(brush = edge, style = Stroke(width = 1.5.dp.toPx()))
            }
            .then(clickableModifier)
            .padding(16.dp),
        content = content
    )
}

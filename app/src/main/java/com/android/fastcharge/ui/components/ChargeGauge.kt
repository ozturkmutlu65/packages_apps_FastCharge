/*
 * SPDX-FileCopyrightText: 2026 Mutlu
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.fastcharge.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The ring is open at the bottom */
private const val START = 135f
private const val SWEEP = 270f
private const val DOTS = 5

/**
 * Battery level ring. While charging, dots run along it towards the level.
 */
@Composable
fun ChargeGauge(
    percent: Int,
    charging: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 264.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val level by animateFloatAsState(
        targetValue = percent / 100f,
        animationSpec = tween(900),
        label = "level",
    )
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val color = when {
        !charging && percent <= 15 -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    val dot = MaterialTheme.colorScheme.onPrimary

    Box(contentAlignment = Alignment.Center, modifier = modifier.size(size)) {
        Canvas(Modifier.fillMaxSize()) {
            ring(track, 1f)
            if (level > 0f) ring(color, level)
        }
        // Its own composable: the animation only runs (and redraws) while charging
        if (charging) RunningDots(level, dot)
        content()
    }
}

@Composable
private fun RunningDots(level: Float, color: Color) {
    val transition = rememberInfiniteTransition(label = "dots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "phase",
    )
    Canvas(Modifier.fillMaxSize()) {
        val radius = (size.minDimension - ringWidth()) / 2
        repeat(DOTS) { index ->
            val position = (phase + index.toFloat() / DOTS) % 1f
            val angle = (START + SWEEP * level * position) * PI.toFloat() / 180f
            // Fade in at the start and out at the end of the run
            val alpha = sin(position * PI.toFloat())
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = 2.5.dp.toPx(),
                center = Offset(
                    center.x + radius * cos(angle),
                    center.y + radius * sin(angle),
                ),
            )
        }
    }
}

private fun DrawScope.ringWidth() = 16.dp.toPx()

private fun DrawScope.ring(color: Color, part: Float) {
    val width = ringWidth()
    drawArc(
        color = color,
        startAngle = START,
        sweepAngle = SWEEP * part,
        useCenter = false,
        topLeft = Offset(width / 2, width / 2),
        size = Size(size.width - width, size.height - width),
        style = Stroke(width = width, cap = StrokeCap.Round),
    )
}

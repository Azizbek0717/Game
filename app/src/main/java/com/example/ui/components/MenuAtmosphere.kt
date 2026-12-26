package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.IceCyan
import com.example.ui.theme.IceWhite
import kotlin.math.sin
import kotlin.random.Random

private data class FrostFlake(
    val xFrac: Float,
    val yOffset: Float,
    val speed: Float,
    val radius: Float,
    val alpha: Float,
    val drift: Float
)

@Composable
fun MenuAtmosphere(
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "menu_atmosphere")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snow_phase"
    )
    val beamPhase by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beam_phase"
    )

    val flakes = remember {
        val rng = Random(2026)
        List(36) {
            FrostFlake(
                xFrac = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = 0.6f + rng.nextFloat() * 1.4f,
                radius = 1.4f + rng.nextFloat() * 3.0f,
                alpha = 0.14f + rng.nextFloat() * 0.42f,
                drift = (rng.nextFloat() * 2f - 1f) * 28f
            )
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Left sweeping cyan arena spotlight
        val leftBeamX = w * (0.28f + beamPhase * 0.12f)
        val leftPath = Path().apply {
            moveTo(w * 0.08f, 0f)
            lineTo(w * 0.24f, 0f)
            lineTo(leftBeamX + w * 0.24f, h * 0.85f)
            lineTo(leftBeamX - w * 0.18f, h * 0.85f)
            close()
        }
        drawPath(
            path = leftPath,
            brush = Brush.verticalGradient(
                colors = listOf(IceCyan.copy(alpha = 0.14f), Color.Transparent),
                startY = 0f,
                endY = h * 0.82f
            )
        )

        // Right sweeping amber stadium spotlight
        val rightBeamX = w * (0.72f - beamPhase * 0.10f)
        val rightPath = Path().apply {
            moveTo(w * 0.76f, 0f)
            lineTo(w * 0.92f, 0f)
            lineTo(rightBeamX + w * 0.18f, h * 0.82f)
            lineTo(rightBeamX - w * 0.22f, h * 0.82f)
            close()
        }
        drawPath(
            path = rightPath,
            brush = Brush.verticalGradient(
                colors = listOf(BlazeOrange.copy(alpha = 0.11f), Color.Transparent),
                startY = 0f,
                endY = h * 0.80f
            )
        )

        // Drifting shimmering frost particles
        flakes.forEach { f ->
            val progress = (f.yOffset + phase * f.speed) % 1f
            val x = (f.xFrac * w + sin((progress + f.yOffset) * 6.28318f) * f.drift + w) % w
            val y = progress * h
            drawCircle(
                color = IceWhite.copy(alpha = f.alpha * (1f - progress * 0.35f)),
                radius = f.radius,
                center = Offset(x, y)
            )
        }
    }
}

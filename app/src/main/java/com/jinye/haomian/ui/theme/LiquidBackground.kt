package com.jinye.haomian.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Soft animated night-light gradient. It is recorded as the backdrop layer that all glass
 * surfaces sample from, so cards blur and refract whatever moves behind them.
 */
@Composable
fun LiquidBackground(
    backdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    val transition = rememberInfiniteTransition(label = "liquid_background")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 28000, easing = LinearEasing)),
        label = "phase",
    )
    Box(modifier = modifier.fillMaxSize()) {
        // Only the gradient lives inside the recorded backdrop layer; the glass content sits
        // beside it, otherwise the cards would draw the backdrop layer they are recorded into.
        Box(modifier = Modifier.matchParentSize().layerBackdrop(backdrop)) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawRect(color = palette.background)
                val w = size.width
                val h = size.height
                val p = phase.value

                val warmAlpha = if (palette.isDark) 0.50f else 0.85f
                val coolAlpha = if (palette.isDark) 0.45f else 0.75f
                val creamAlpha = if (palette.isDark) 0.40f else 0.80f

                drawBlob(
                    center = Offset(w * (0.20f + 0.10f * sin(p)), h * (0.14f + 0.05f * cos(p * 0.8f))),
                    radius = w * 0.80f,
                    color = palette.blobWarm,
                    alpha = warmAlpha,
                )
                drawBlob(
                    center = Offset(w * (0.88f + 0.08f * cos(p * 1.1f)), h * (0.34f + 0.07f * sin(p * 0.9f))),
                    radius = w * 0.74f,
                    color = palette.blobCool,
                    alpha = coolAlpha,
                )
                drawBlob(
                    center = Offset(w * (0.34f + 0.14f * sin(p * 0.7f + 1.2f)), h * (0.86f + 0.05f * cos(p * 1.2f))),
                    radius = w * 0.94f,
                    color = palette.blobCream,
                    alpha = creamAlpha,
                )
            }
        }
        content()
    }
}

private fun DrawScope.drawBlob(center: Offset, radius: Float, color: Color, alpha: Float) {
    val brush = Brush.radialGradient(
        colors = listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.45f), color.copy(alpha = 0f)),
        center = center,
        radius = radius,
    )
    drawCircle(brush = brush, radius = radius, center = center)
}

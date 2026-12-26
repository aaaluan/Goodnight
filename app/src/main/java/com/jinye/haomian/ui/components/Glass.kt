package com.jinye.haomian.ui.components

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jinye.haomian.ui.theme.LocalGoodnightPalette
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

/**
 * On devices without RenderEffect (API < 31) the backdrop is not blurred, so the surface
 * tint switches to a nearly opaque fallback to keep text readable.
 */
@Composable
fun glassTintColor(): Color {
    val palette = LocalGoodnightPalette.current
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) palette.glassTint else palette.glassTintOpaque
}

fun Modifier.glassSurface(
    backdrop: Backdrop,
    shape: Shape,
    tint: Color,
    borderColor: Color,
    blurRadius: Dp = 18.dp,
    refractionHeight: Dp = 0.dp,
    refractionAmount: Dp = 0.dp,
    overlay: Color = Color.Transparent,
): Modifier =
    this
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(blurRadius.toPx())
                if (refractionHeight > 0.dp && refractionAmount > 0.dp) {
                    lens(refractionHeight.toPx(), refractionAmount.toPx())
                }
            },
            onDrawSurface = {
                drawRect(tint)
                if (overlay.alpha > 0f) drawRect(overlay)
            },
        )
        .border(width = 1.dp, color = borderColor, shape = shape)

@Composable
fun GlassCard(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    tint: Color = glassTintColor(),
    overlay: Color = Color.Transparent,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    blurRadius: Dp = 18.dp,
    refractionHeight: Dp = 8.dp,
    refractionAmount: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    var columnModifier = modifier.glassSurface(
        backdrop = backdrop,
        shape = shape,
        tint = tint,
        borderColor = palette.glassBorder,
        blurRadius = blurRadius,
        refractionHeight = refractionHeight,
        refractionAmount = refractionAmount,
        overlay = overlay,
    )
    if (onClick != null) {
        columnModifier = columnModifier.clip(shape).clickable(onClick = onClick)
    }
    Column(modifier = columnModifier.padding(contentPadding), content = content)
}

package com.jinye.haomian.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jinye.haomian.domain.Poem
import com.jinye.haomian.ui.components.GlassCard
import com.jinye.haomian.ui.theme.LocalGoodnightPalette
import com.kyant.backdrop.Backdrop
import kotlin.math.min

private val PoemBaseSp = 17.sp
private val PoemColGap = 8.dp
private val SealRed = Color(0xFFA83A2A)
private val SealCream = Color(0xFFFBF0DA)

/**
 * Today's poem on the Home page, kept in the same vertical right-to-left layout as the launch
 * animation so the poem just seen on the splash stays on the page.
 */
@Composable
fun DailyPoemCard(poem: Poem, backdrop: Backdrop, modifier: Modifier = Modifier) {
    val palette = LocalGoodnightPalette.current
    GlassCard(
        backdrop = backdrop,
        modifier = modifier.fillMaxWidth(),
        overlay = palette.tertiary.copy(alpha = 0.12f),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "今日诗词",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
                letterSpacing = 2.sp,
            )
            Spacer(Modifier.weight(1f))
            MiniSeal()
        }
        Spacer(Modifier.height(14.dp))
        PoemColumns(poem = poem)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "${poem.dynasty}·${poem.author}《${poem.title}》",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            fontFamily = FontFamily.Serif,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MiniSeal() {
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = Modifier
            .size(width = 24.dp, height = 34.dp)
            .background(SealRed, shape)
            .border(1.dp, SealCream.copy(alpha = 0.85f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "好\n眠",
            color = SealCream,
            fontSize = 9.sp,
            lineHeight = 10.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PoemColumns(poem: Poem, modifier: Modifier = Modifier) {
    val palette = LocalGoodnightPalette.current
    val density = LocalDensity.current
    val lines = poem.lines
    val cols = lines.size
    val basePx = with(density) { PoemBaseSp.toPx() }
    val gapPx = with(density) { PoemColGap.toPx() }
    BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val naturalW = cols * basePx * 1.08f + (cols - 1) * gapPx
        val scale = min(1f, constraints.maxWidth / naturalW)
        val font = with(density) { (basePx * scale).toSp() }
        val gap = PoemColGap * scale
        Row(
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = "${poem.title}，${poem.authorLine}，${lines.joinToString("，")}"
            },
            verticalAlignment = Alignment.Top,
        ) {
            for (lineIdx in cols - 1 downTo 0) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    lines[lineIdx].forEach { ch ->
                        Text(
                            text = ch.toString(),
                            color = palette.textPrimary,
                            fontSize = font,
                            lineHeight = font * 1.34f,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                if (lineIdx > 0) Spacer(Modifier.width(gap))
            }
        }
    }
}

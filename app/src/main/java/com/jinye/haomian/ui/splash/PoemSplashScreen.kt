package com.jinye.haomian.ui.splash

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.jinye.haomian.domain.Poem
import com.jinye.haomian.ui.theme.LocalGoodnightPalette
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val REVEAL_PER_CHAR_MS = 150L
private const val MIN_REVEAL_MS = 3200L
private const val MAX_REVEAL_MS = 5600L
private const val SEAL_MS = 420
// After the whole poem and seal are visible the page lingers for HOLD_MS so it can be read
// before dissolving; reveal is 3.2–5.6 s, so the full run lasts roughly 7–9.3 s.
private const val HOLD_MS = 2400L
private const val EXIT_MS = 900
private const val EXIT_SKIP_MS = 240
private const val CHAR_OVERLAP = 2.4f

private val BASE_MAIN_SP = 27.sp
private val BASE_SMALL_SP = 15.sp
private val BASE_COL_GAP = 12.dp
private val BASE_GROUP_GAP = 22.dp
private val BASE_TINY_GAP = 8.dp
private val BASE_SEAL_GAP = 12.dp

private val PaperTop = Color(0xFFF8F0E0)
private val PaperMid = Color(0xFFF1E4C8)
private val PaperBottom = Color(0xFFE6D3AE)
private val InkColor = Color(0xFF2E2721)
private val InkSoft = Color(0xFF4A3F35)
private val InkFaint = Color(0xFF6E5F50)
private val SealRed = Color(0xFFA83A2A)
private val SealCream = Color(0xFFFBF0DA)
private val FiberInk = Color(0xFF7A6648)
private val MoonGlow = Color(0xFFFFEFC4)
private val MoonFace = Color(0xFFFFF7E3)
private val StarColor = Color(0xFFA8894F)
private val FarInk = Color(0xFF5E6870)
private val MidInk = Color(0xFF4C565E)
private val NearInk = Color(0xFF3B4248)
private val Vignette = Color(0xFF8A6E48)
private val HintInk = Color(0xFF6F6050)

/**
 * Launch animation: a daily poem is written top-to-bottom, column by column from right to left
 * on an antique paper scroll, followed by the signature and a red seal; the whole page then
 * dissolves into the home screen. Tapping anywhere or pressing Back skips it.
 */
@Composable
fun PoemSplashScreen(
    poem: Poem?,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reveal = remember { Animatable(0f) }
    val seal = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    var skipped by remember { mutableStateOf(false) }
    val latestOnFinished by rememberUpdatedState(onFinished)

    val view = LocalView.current
    val palette = LocalGoodnightPalette.current
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = true
        controller?.isAppearanceLightNavigationBars = true
        onDispose {
            controller?.isAppearanceLightStatusBars = !palette.isDark
            controller?.isAppearanceLightNavigationBars = !palette.isDark
        }
    }

    BackHandler { skipped = true }

    LaunchedEffect(poem, skipped) {
        val current = poem ?: return@LaunchedEffect
        if (skipped) {
            reveal.snapTo(1f)
            seal.snapTo(1f)
            exit.animateTo(1f, tween(EXIT_SKIP_MS, easing = LinearOutSlowInEasing))
            latestOnFinished()
            return@LaunchedEffect
        }
        val revealMs = (current.charCount * REVEAL_PER_CHAR_MS).coerceIn(MIN_REVEAL_MS, MAX_REVEAL_MS)
        reveal.animateTo(1f, tween(revealMs.toInt(), easing = LinearEasing))
        seal.animateTo(1f, tween(SEAL_MS, easing = FastOutSlowInEasing))
        delay(HOLD_MS)
        exit.animateTo(1f, tween(EXIT_MS, easing = FastOutSlowInEasing))
        latestOnFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - exit.value }
            .pointerInput(Unit) { detectTapGestures { skipped = true } },
    ) {
        AncientPaperCanvas(reveal = reveal, modifier = Modifier.matchParentSize())
        if (poem != null) {
            PoemLayout(
                poem = poem,
                reveal = reveal,
                seal = seal,
                exit = exit,
                modifier = Modifier.fillMaxSize(),
            )
        }
        SkipHint(
            reveal = reveal,
            exit = exit,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 32.dp),
        )
    }
}

@Composable
private fun SkipHint(
    reveal: Animatable<Float, AnimationVector1D>,
    exit: Animatable<Float, AnimationVector1D>,
    modifier: Modifier = Modifier,
) {
    Text(
        text = "轻触任意处跳过",
        color = HintInk,
        fontSize = 12.sp,
        letterSpacing = 2.sp,
        fontFamily = FontFamily.Serif,
        modifier = modifier.graphicsLayer {
            val fadeIn = ((reveal.value - 0.10f) / 0.12f).coerceIn(0f, 1f)
            alpha = fadeIn * 0.6f * (1f - exit.value)
        },
    )
}

@Composable
private fun PoemLayout(
    poem: Poem,
    reveal: Animatable<Float, AnimationVector1D>,
    seal: Animatable<Float, AnimationVector1D>,
    exit: Animatable<Float, AnimationVector1D>,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(horizontal = 22.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val mainCols = poem.lines.size
        val maxChars = poem.lines.maxOf { it.length }
        val baseMainPx = with(density) { BASE_MAIN_SP.toPx() }
        val baseSmallPx = with(density) { BASE_SMALL_SP.toPx() }
        val baseColGapPx = with(density) { BASE_COL_GAP.toPx() }
        val baseGroupGapPx = with(density) { BASE_GROUP_GAP.toPx() }
        val naturalW = mainCols * baseMainPx * 1.08f +
            (mainCols - 1) * baseColGapPx +
            baseGroupGapPx +
            baseSmallPx * 1.08f
        val naturalH = maxChars * baseMainPx * 1.30f
        val availW = constraints.maxWidth * 0.96f
        val availH = constraints.maxHeight * 0.80f
        val scale = min(1f, min(availW / naturalW, availH / naturalH))

        val mainFont = with(density) { (baseMainPx * scale).toSp() }
        val smallFont = with(density) { (baseSmallPx * scale).toSp() }
        val colGap = BASE_COL_GAP * scale
        val groupGap = BASE_GROUP_GAP * scale
        val tinyGap = BASE_TINY_GAP * scale
        val sealGap = BASE_SEAL_GAP * scale
        val sealW = 30.dp * scale
        val sealH = 44.dp * scale

        val prefix = remember(poem) {
            IntArray(mainCols).also { arr ->
                var acc = 0
                for (i in 0 until mainCols) {
                    arr[i] = acc
                    acc += poem.lines[i].length
                }
            }
        }
        val total = poem.charCount

        Row(
            modifier = Modifier.graphicsLayer { translationY = -12.dp.toPx() * exit.value },
            verticalAlignment = Alignment.Top,
        ) {
            SignatureColumn(
                poem = poem,
                seal = seal,
                smallFont = smallFont,
                sealW = sealW,
                sealH = sealH,
                tinyGap = tinyGap,
                sealGap = sealGap,
            )
            Spacer(Modifier.width(groupGap))
            for (lineIdx in mainCols - 1 downTo 0) {
                PoemColumn(
                    line = poem.lines[lineIdx],
                    baseIndex = prefix[lineIdx],
                    total = total,
                    reveal = reveal,
                    fontSize = mainFont,
                )
                if (lineIdx > 0) Spacer(Modifier.width(colGap))
            }
        }
    }
}

@Composable
private fun PoemColumn(
    line: String,
    baseIndex: Int,
    total: Int,
    reveal: Animatable<Float, AnimationVector1D>,
    fontSize: TextUnit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        line.forEachIndexed { j, ch ->
            Text(
                text = ch.toString(),
                color = InkColor,
                fontSize = fontSize,
                lineHeight = fontSize * 1.30f,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    val e = easeOutCubic(charProgress(reveal.value, baseIndex + j, total))
                    alpha = e
                    val s = 0.80f + 0.20f * e
                    scaleX = s
                    scaleY = s
                    translationY = (1f - e) * 5.dp.toPx()
                },
            )
        }
    }
}

@Composable
private fun SignatureColumn(
    poem: Poem,
    seal: Animatable<Float, AnimationVector1D>,
    smallFont: TextUnit,
    sealW: Dp,
    sealH: Dp,
    tinyGap: Dp,
    sealGap: Dp,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier.graphicsLayer { alpha = seal.value.coerceIn(0f, 1f) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            poem.title.forEach { ch ->
                Text(
                    text = ch.toString(),
                    color = InkSoft,
                    fontSize = smallFont,
                    lineHeight = smallFont * 1.16f,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Medium,
                )
            }
            Spacer(Modifier.height(tinyGap))
            poem.authorLine.forEach { ch ->
                Text(
                    text = ch.toString(),
                    color = InkFaint,
                    fontSize = smallFont,
                    lineHeight = smallFont * 1.16f,
                    fontFamily = FontFamily.Serif,
                )
            }
        }
        Spacer(Modifier.height(sealGap))
        SealStamp(seal = seal, width = sealW, height = sealH, fontSize = smallFont * 0.92f)
    }
}

@Composable
private fun SealStamp(
    seal: Animatable<Float, AnimationVector1D>,
    width: Dp,
    height: Dp,
    fontSize: TextUnit,
) {
    val shape = RoundedCornerShape(width * 0.16f)
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .graphicsLayer {
                val raw = seal.value.coerceIn(0f, 1f)
                alpha = raw
                val e = easeOutCubic(raw)
                val s = 1.55f - 0.55f * e
                scaleX = s
                scaleY = s
                rotationZ = -9f * (1f - e)
            }
            .background(SealRed, shape)
            .border(width * 0.045f, SealCream.copy(alpha = 0.82f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "好\n眠",
            color = SealCream,
            fontSize = fontSize,
            lineHeight = fontSize * 1.2f,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AncientPaperCanvas(
    reveal: Animatable<Float, AnimationVector1D>,
    modifier: Modifier = Modifier,
) {
    val fibers = remember { buildFibers() }
    val stars = remember { buildStars() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val decor = (reveal.value * 2.4f).coerceIn(0f, 1f)

        drawRect(
            brush = Brush.verticalGradient(
                0f to PaperTop,
                0.52f to PaperMid,
                1f to PaperBottom,
            ),
        )

        fibers.forEach { f ->
            drawLine(
                color = FiberInk.copy(alpha = f.alpha * decor),
                start = Offset(f.x0 * w, f.y0 * h),
                end = Offset(f.x1 * w, f.y1 * h),
                strokeWidth = f.width.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        stars.forEach { s ->
            drawCircle(
                color = StarColor.copy(alpha = s.alpha * decor),
                radius = s.radius.dp.toPx(),
                center = Offset(s.x * w, s.y * h),
            )
        }

        val moonCenter = Offset(w * 0.21f, h * 0.145f)
        val moonRadius = w * 0.082f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    MoonGlow.copy(alpha = 0.42f * decor),
                    MoonGlow.copy(alpha = 0.15f * decor),
                    Color.Transparent,
                ),
                center = moonCenter,
                radius = moonRadius * 3.6f,
            ),
            radius = moonRadius * 3.6f,
            center = moonCenter,
        )
        drawCircle(color = MoonFace.copy(alpha = 0.92f * decor), radius = moonRadius, center = moonCenter)

        drawPath(buildFarRidge(w, h), FarInk.copy(alpha = 0.085f * decor))
        drawPath(buildMidRidge(w, h), MidInk.copy(alpha = 0.14f * decor))
        drawPath(buildNearRidge(w, h), NearInk.copy(alpha = 0.20f * decor))

        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                1f to PaperBottom.copy(alpha = 0.85f * decor),
                startY = h * 0.84f,
                endY = h,
            ),
            topLeft = Offset(0f, h * 0.84f),
            size = Size(w, h * 0.16f),
        )

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Vignette.copy(alpha = 0.10f * decor)),
                center = Offset(w * 0.5f, h * 0.46f),
                radius = maxOf(w, h) * 0.72f,
            ),
        )
    }
}

private fun buildFarRidge(w: Float, h: Float): Path = Path().apply {
    moveTo(0f, h * 0.80f)
    cubicTo(w * 0.12f, h * 0.74f, w * 0.20f, h * 0.77f, w * 0.32f, h * 0.72f)
    cubicTo(w * 0.42f, h * 0.68f, w * 0.50f, h * 0.75f, w * 0.62f, h * 0.77f)
    cubicTo(w * 0.74f, h * 0.79f, w * 0.84f, h * 0.72f, w * 0.94f, h * 0.74f)
    cubicTo(w * 0.97f, h * 0.745f, w * 0.99f, h * 0.75f, w, h * 0.75f)
    lineTo(w, h)
    lineTo(0f, h)
    close()
}

private fun buildMidRidge(w: Float, h: Float): Path = Path().apply {
    moveTo(0f, h * 0.86f)
    cubicTo(w * 0.14f, h * 0.80f, w * 0.26f, h * 0.86f, w * 0.40f, h * 0.83f)
    cubicTo(w * 0.54f, h * 0.80f, w * 0.64f, h * 0.88f, w * 0.78f, h * 0.85f)
    cubicTo(w * 0.88f, h * 0.83f, w * 0.95f, h * 0.86f, w, h * 0.85f)
    lineTo(w, h)
    lineTo(0f, h)
    close()
}

private fun buildNearRidge(w: Float, h: Float): Path = Path().apply {
    moveTo(0f, h * 0.93f)
    cubicTo(w * 0.18f, h * 0.89f, w * 0.30f, h * 0.95f, w * 0.48f, h * 0.92f)
    cubicTo(w * 0.66f, h * 0.89f, w * 0.80f, h * 0.95f, w, h * 0.91f)
    lineTo(w, h)
    lineTo(0f, h)
    close()
}

private data class Fiber(
    val x0: Float,
    val y0: Float,
    val x1: Float,
    val y1: Float,
    val alpha: Float,
    val width: Float,
)

private data class Star(
    val x: Float,
    val y: Float,
    val radius: Float,
    val alpha: Float,
)

private fun buildFibers(): List<Fiber> {
    val rnd = Random(20261229)
    return List(120) {
        val x = rnd.nextFloat()
        val y = rnd.nextFloat()
        val len = 0.03f + rnd.nextFloat() * 0.10f
        val angle = (rnd.nextFloat() - 0.5f) * 1.1f
        Fiber(
            x0 = x,
            y0 = y,
            x1 = (x + len * cos(angle)).coerceIn(0f, 1f),
            y1 = (y + len * sin(angle) * 0.4f).coerceIn(0f, 1f),
            alpha = 0.018f + rnd.nextFloat() * 0.032f,
            width = 0.6f + rnd.nextFloat() * 1.0f,
        )
    }
}

private fun buildStars(): List<Star> {
    val rnd = Random(424242)
    return List(14) {
        Star(
            x = 0.34f + rnd.nextFloat() * 0.58f,
            y = 0.05f + rnd.nextFloat() * 0.32f,
            radius = 0.6f + rnd.nextFloat() * 1.1f,
            alpha = 0.14f + rnd.nextFloat() * 0.22f,
        )
    }
}

private fun charProgress(p: Float, index: Int, total: Int): Float {
    if (total <= 0) return 1f
    val raw = (p * (total + CHAR_OVERLAP) - index) / CHAR_OVERLAP
    return raw.coerceIn(0f, 1f)
}

private fun easeOutCubic(t: Float): Float {
    val inv = 1f - t
    return 1f - inv * inv * inv
}

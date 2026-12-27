package com.jinye.haomian.ui.reminder

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.viewinterop.AndroidView
import com.jinye.haomian.R
import com.jinye.haomian.data.prefs.ReminderContent
import com.jinye.haomian.reminders.ReminderType
import com.jinye.haomian.ui.theme.LocalGoodnightPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

private val CollapsedHeight = 38.dp
private val CollapsedCorner = 19.dp
private val ExpandedCorner = 34.dp
private val DragTravel = 72.dp
private const val IslandMaxWidthDp = 420

// iOS Dynamic Island feel: opening softly overshoots ("liquid" pop), closing retracts without bounce.
private val ExpandSpring = spring<Float>(dampingRatio = 0.70f, stiffness = 300f, visibilityThreshold = 0.001f)
private val CollapseSpring = spring<Float>(dampingRatio = 0.95f, stiffness = 480f, visibilityThreshold = 0.001f)
private val ReturnSpring = spring<Float>(dampingRatio = 0.78f, stiffness = 380f, visibilityThreshold = 0.001f)

private val IslandBodyBrush = Brush.verticalGradient(listOf(Color(0xFF292D40), Color(0xFF11131F)))
private val IslandBorderBrush = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.06f)),
)

/**
 * Dynamic-Island style reminder card: a compact pill at the top of the screen that morphs into a
 * dark glass card showing the custom text plus optional audio and looping video. The pill opens
 * on tap or pull-down and the card collapses back into the pill on swipe-up; both states share a
 * single morphing shell driven by spring physics. Rendered both as a system overlay (over other
 * apps) and inside [com.jinye.haomian.reminders.ReminderIslandActivity].
 */
@Composable
fun ReminderIsland(
    type: ReminderType,
    text: String,
    content: ReminderContent,
    timeLabel: String,
    isPreview: Boolean,
    onCheckIn: () -> Unit,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGoodnightPalette.current
    val density = LocalDensity.current
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val expandedWidth = (screenWidth - 28.dp).coerceAtMost(IslandMaxWidthDp.dp)
    val expandedWidthPx = with(density) { expandedWidth.roundToPx() }
    val audioFile = remember(content.audioPath) {
        content.audioPath?.let(::File)?.takeIf { it.isFile && it.length() > 0 }
    }
    val videoFile = remember(content.videoPath) {
        content.videoPath?.let(::File)?.takeIf { it.isFile && it.length() > 0 }
    }

    var expanded by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val appear = remember { Animatable(0f) }
    val morph = remember { Animatable(0f) }
    val exit by animateFloatAsState(
        targetValue = if (closing) 0f else 1f,
        animationSpec = tween(durationMillis = if (closing) 180 else 220),
        label = "island_exit",
    )

    LaunchedEffect(Unit) {
        appear.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow))
    }

    fun finish(after: () -> Unit) {
        if (closing) return
        closing = true
        scope.launch {
            delay(200)
            after()
        }
    }

    fun expand(velocity: Float = morph.velocity) {
        if (closing) return
        expanded = true
        scope.launch { morph.animateTo(1f, ExpandSpring, initialVelocity = velocity) }
    }

    fun collapse(velocity: Float = morph.velocity) {
        if (closing) return
        expanded = false
        if (morph.value <= 0.02f) {
            scope.launch { morph.snapTo(0f) }
        } else {
            scope.launch { morph.animateTo(0f, CollapseSpring, initialVelocity = velocity) }
        }
    }

    val travelPx = with(density) { DragTravel.toPx() }
    val expandFlingPx = with(density) { 520.dp.toPx() }
    val collapseFlingPx = with(density) { 900.dp.toPx() }
    val dragState = rememberDraggableState { delta ->
        val pullsOpen = !expanded && delta > 0f
        val pullsClosed = expanded && delta < 0f
        if (pullsOpen || pullsClosed) {
            val next = (morph.value + delta / travelPx).coerceIn(0f, 1f)
            scope.launch { morph.snapTo(next) }
        }
    }
    val onDragStopped: suspend CoroutineScope.(Float) -> Unit = { velocity ->
        val v = velocity / travelPx
        if (expanded) {
            if (morph.value <= 0.67f || velocity <= -collapseFlingPx) {
                collapse(v)
            } else {
                scope.launch { morph.animateTo(1f, ReturnSpring, initialVelocity = v) }
            }
        } else {
            if (morph.value >= 0.30f || velocity >= expandFlingPx) {
                expand(v)
            } else {
                scope.launch { morph.animateTo(0f, CollapseSpring, initialVelocity = v) }
            }
        }
    }

    // A TextureView ignores Compose clipping, so the video only enters composition once the
    // morphing shell is wide enough to fully contain it.
    val videoActive by remember { derivedStateOf { morph.value > 0.88f } }

    if (!closing && expanded && audioFile != null) {
        IslandAudioPlayer(audioFile)
    }

    Box(
        modifier = modifier
            .padding(top = 8.dp)
            .graphicsLayer {
                val scale = (0.76f + 0.24f * appear.value) * (0.88f + 0.12f * exit)
                alpha = appear.value.coerceIn(0f, 1f) * exit
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f, 0f)
                translationY = -(1f - exit) * 18.dp.toPx()
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        MorphingIsland(
            morph = morph,
            glow = palette.primary,
            expandedWidthPx = expandedWidthPx,
            dragEnabled = !closing,
            dragState = dragState,
            onDragStopped = onDragStopped,
            pillEnabled = !expanded && !closing,
            onPillClick = { expand() },
            pill = { CollapsedPill(type) },
            card = {
                ExpandedCard(
                    type = type,
                    text = text,
                    content = content,
                    audioFile = audioFile,
                    videoFile = videoFile,
                    videoActive = videoActive,
                    timeLabel = timeLabel,
                    isPreview = isPreview,
                    onClose = { finish(onDismiss) },
                    onPrimary = { finish(if (isPreview) onDismiss else onCheckIn) },
                    onSnooze = { finish(onSnooze) },
                )
            },
        )
    }
}

/**
 * One glass shell whose width, height and corner radius all interpolate with [morph] (0 = pill,
 * 1 = card, values slightly above 1 come from the expand spring's overshoot). Pill and card
 * content are laid out once and cross-faded from the same progress, so the transition is a
 * continuous shape morph instead of two views swapping.
 */
@Composable
private fun MorphingIsland(
    morph: Animatable<Float, AnimationVector1D>,
    glow: Color,
    expandedWidthPx: Int,
    dragEnabled: Boolean,
    dragState: DraggableState,
    onDragStopped: suspend CoroutineScope.(Float) -> Unit,
    pillEnabled: Boolean,
    onPillClick: () -> Unit,
    pill: @Composable () -> Unit,
    card: @Composable () -> Unit,
) {
    val pillInteraction = remember { MutableInteractionSource() }
    val pillPressed by pillInteraction.collectIsPressedAsState()
    val pillPressScale by animateFloatAsState(
        targetValue = if (pillPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "island_pill_press",
    )
    Layout(
        modifier = Modifier
            .graphicsLayer {
                val m = morph.value.coerceIn(0f, 1f)
                val cornerPx = lerp(CollapsedCorner.toPx(), ExpandedCorner.toPx(), m)
                shape = RoundedCornerShape(cornerPx.toDp())
                clip = true
                shadowElevation = 18.dp.toPx()
                ambientShadowColor = Color.Black.copy(alpha = 0.30f)
                spotShadowColor = Color.Black.copy(alpha = 0.42f)
            }
            .drawBehind {
                val m = morph.value.coerceIn(0f, 1f)
                val radius = CornerRadius(lerp(CollapsedCorner.toPx(), ExpandedCorner.toPx(), m))
                drawRoundRect(brush = IslandBodyBrush, cornerRadius = radius)
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(glow.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.86f, 0f),
                        radius = size.width * 0.9f,
                    ),
                    cornerRadius = radius,
                )
            }
            .drawWithContent {
                drawContent()
                val m = morph.value.coerceIn(0f, 1f)
                val cornerPx = lerp(CollapsedCorner.toPx(), ExpandedCorner.toPx(), m)
                val stroke = 1.dp.toPx()
                drawRoundRect(
                    brush = IslandBorderBrush,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius((cornerPx - stroke / 2f).coerceAtLeast(0f)),
                    style = Stroke(stroke),
                )
            }
            .draggable(
                state = dragState,
                orientation = Orientation.Vertical,
                enabled = dragEnabled,
                onDragStopped = onDragStopped,
            ),
        content = {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val v = morph.value
                        alpha = ((0.55f - v) / 0.35f).coerceIn(0f, 1f)
                        val shrink = (v / 0.55f).coerceIn(0f, 1f)
                        val scale = pillPressScale * (1f - 0.12f * shrink)
                        scaleX = scale
                        scaleY = scale
                    }
                    .clickable(
                        enabled = pillEnabled,
                        interactionSource = pillInteraction,
                        indication = null,
                        onClickLabel = "展开提醒",
                        onClick = onPillClick,
                    ),
            ) {
                pill()
            }
            Box(
                modifier = Modifier.graphicsLayer {
                    val visibility = ((morph.value - 0.45f) / 0.4f).coerceIn(0f, 1f)
                    alpha = visibility
                    val scale = 0.93f + 0.07f * visibility
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                },
            ) {
                card()
            }
        },
    ) { measurables, constraints ->
        val pillPlaceable = measurables[0].measure(Constraints())
        val cardPlaceable = measurables[1].measure(
            Constraints(maxWidth = constraints.constrainWidth(expandedWidthPx)),
        )
        val m = morph.value.coerceAtLeast(0f)
        val width = lerp(pillPlaceable.width.toFloat(), cardPlaceable.width.toFloat(), m)
            .roundToInt().coerceAtLeast(1)
        val height = lerp(pillPlaceable.height.toFloat(), cardPlaceable.height.toFloat(), m)
            .roundToInt().coerceAtLeast(1)
        layout(width, height) {
            pillPlaceable.place((width - pillPlaceable.width) / 2, (height - pillPlaceable.height) / 2)
            cardPlaceable.place((width - cardPlaceable.width) / 2, 0)
        }
    }
}

@Composable
private fun CollapsedPill(type: ReminderType) {
    val palette = LocalGoodnightPalette.current
    val context = LocalContext.current
    Row(
        modifier = Modifier.height(CollapsedHeight).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = type.icon(),
            contentDescription = null,
            tint = palette.primary,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = type.title(context),
            style = MaterialTheme.typography.labelMedium,
            color = palette.textPrimary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "点按或下拉展开",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            maxLines = 1,
        )
        Spacer(Modifier.width(6.dp))
        PulsingDot(palette.primary)
    }
}

@Composable
private fun ExpandedCard(
    type: ReminderType,
    text: String,
    content: ReminderContent,
    audioFile: File?,
    videoFile: File?,
    videoActive: Boolean,
    timeLabel: String,
    isPreview: Boolean,
    onClose: () -> Unit,
    onPrimary: () -> Unit,
    onSnooze: () -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.24f)),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(listOf(palette.primary, palette.tertiary))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = type.icon(),
                    contentDescription = null,
                    tint = palette.onPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = type.title(context),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = if (isPreview) "预览效果 · 每天 $timeLabel" else "每天 $timeLabel · 灵动岛提醒",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = context.getString(R.string.island_close),
                    tint = palette.textSecondary,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        if (videoFile != null) {
            Spacer(Modifier.height(12.dp))
            val videoModifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Black)
            if (videoActive) {
                IslandVideoPlayer(file = videoFile, muted = audioFile != null, modifier = videoModifier)
            } else {
                Box(videoModifier)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge,
            color = palette.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
        )
        if (audioFile != null && videoFile == null) {
            Spacer(Modifier.height(10.dp))
            AudioBadge(name = content.audioName ?: "自定义音频")
        }
        Spacer(Modifier.height(16.dp))
        IslandPrimaryButton(
            label = if (isPreview) context.getString(R.string.island_preview_done) else type.checkInLabel(context),
            onClick = onPrimary,
        )
        if (!isPreview) {
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = context.getString(R.string.island_snooze),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onSnooze)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun PulsingDot(color: Color) {
    val transition = rememberInfiniteTransition(label = "island_dot")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "island_dot_alpha",
    )
    Box(
        modifier = Modifier
            .size(6.dp)
            .graphicsLayer { this.alpha = alpha }
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
private fun AudioBadge(name: String) {
    val palette = LocalGoodnightPalette.current
    val transition = rememberInfiniteTransition(label = "island_wave")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(4) { index ->
            val barHeight by transition.animateFloat(
                initialValue = 5f + (index % 2) * 2f,
                targetValue = 15f - (index % 2) * 3f,
                animationSpec = infiniteRepeatable(
                    tween(durationMillis = 420 + index * 90, easing = FastOutSlowInEasing),
                    RepeatMode.Reverse,
                ),
                label = "wave_$index",
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 1.5.dp)
                    .width(3.dp)
                    .height(barHeight.dp)
                    .clip(RoundedCornerShape(50))
                    .background(palette.primary.copy(alpha = 0.9f)),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "正在播放：$name",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun IslandPrimaryButton(label: String, onClick: () -> Unit) {
    val palette = LocalGoodnightPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "island_btn_press",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(palette.primary, palette.tertiary)))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = palette.onPrimary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = palette.onPrimary,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun IslandAudioPlayer(file: File) {
    DisposableEffect(file.absolutePath) {
        var player: MediaPlayer? = null
        try {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                setDataSource(file.absolutePath)
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) {
            runCatching { player?.release() }
            player = null
        }
        onDispose {
            runCatching { player?.stop() }
            runCatching { player?.release() }
        }
    }
}

@Composable
private fun IslandVideoPlayer(file: File, muted: Boolean, modifier: Modifier = Modifier) {
    val mutedState by rememberUpdatedState(muted)
    AndroidView(
        modifier = modifier,
        factory = { context ->
            val holder = arrayOfNulls<MediaPlayer>(1)
            TextureView(context).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        runCatching {
                            val mp = MediaPlayer()
                            holder[0] = mp
                            mp.setSurface(Surface(surface))
                            mp.setDataSource(file.absolutePath)
                            mp.isLooping = true
                            if (mutedState) mp.setVolume(0f, 0f)
                            mp.setOnVideoSizeChangedListener { _, videoWidth, videoHeight ->
                                applyCenterCrop(this@apply, videoWidth, videoHeight)
                            }
                            mp.prepare()
                            mp.start()
                            applyCenterCrop(this@apply, mp.videoWidth, mp.videoHeight)
                        }.onFailure {
                            runCatching { holder[0]?.release() }
                            holder[0] = null
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                        val mp = holder[0] ?: return
                        applyCenterCrop(this@apply, mp.videoWidth, mp.videoHeight)
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        runCatching { holder[0]?.stop() }
                        runCatching { holder[0]?.release() }
                        holder[0] = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                }
            }
        },
    )
}

private fun applyCenterCrop(view: TextureView, videoWidth: Int, videoHeight: Int) {
    if (videoWidth <= 0 || videoHeight <= 0) return
    val viewWidth = view.width.toFloat()
    val viewHeight = view.height.toFloat()
    if (viewWidth <= 0f || viewHeight <= 0f) return
    val videoRatio = videoWidth.toFloat() / videoHeight
    val viewRatio = viewWidth / viewHeight
    val scaleX: Float
    val scaleY: Float
    if (videoRatio > viewRatio) {
        scaleX = videoRatio / viewRatio
        scaleY = 1f
    } else {
        scaleX = 1f
        scaleY = viewRatio / videoRatio
    }
    val matrix = Matrix()
    matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
    view.setTransform(matrix)
}

private fun ReminderType.icon(): ImageVector = when (this) {
    ReminderType.BED -> Icons.Outlined.Bedtime
    ReminderType.PHONE_DOWN -> Icons.Outlined.PhoneAndroid
}

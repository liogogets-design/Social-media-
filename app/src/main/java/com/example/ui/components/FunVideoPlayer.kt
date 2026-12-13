package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.data.model.VideoFilterStyle
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FunVideoPlayer(
    title: String,
    mediaLocalUri: String,
    videoStyle: VideoFilterStyle,
    videoMood: String,
    videoSpeed: Double,
    accentHex: String,
    kineticSlides: List<String>,
    stickers: List<String>,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val hasPlayableLocalFile = remember(mediaLocalUri) {
        if (mediaLocalUri.isBlank()) false
        else if (mediaLocalUri.startsWith("http://") || mediaLocalUri.startsWith("https://")) true
        else File(mediaLocalUri).exists()
    }

    val accentColor = parseHexColor(accentHex, MaterialTheme.colorScheme.primary)
    val filterOverlay = parseHexColor(videoStyle.overlayHex, Color.Black)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0B0D13))
            .clickable { onTogglePlay() }
    ) {
        if (hasPlayableLocalFile) {
            val exoPlayer = remember(mediaLocalUri) {
                val uri = if (mediaLocalUri.startsWith("/")) {
                    Uri.fromFile(File(mediaLocalUri))
                } else {
                    Uri.parse(mediaLocalUri)
                }
                ExoPlayer.Builder(context).build().apply {
                    setMediaItem(MediaItem.fromUri(uri))
                    repeatMode = Player.REPEAT_MODE_ALL
                    prepare()
                }
            }

            LaunchedEffect(isPlaying, videoSpeed) {
                exoPlayer.playbackParameters = PlaybackParameters(videoSpeed.toFloat().coerceIn(0.25f, 4f))
                exoPlayer.playWhenReady = isPlaying
            }

            DisposableEffect(exoPlayer) {
                onDispose {
                    exoPlayer.release()
                }
            }

            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        player = exoPlayer
                    }
                },
                update = { it.player = exoPlayer },
                modifier = Modifier.fillMaxSize()
            )

            // Apply studio filter tint over real ExoPlayer surface
            if (videoStyle != VideoFilterStyle.CLEAN) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(filterOverlay.copy(alpha = 0.22f))
                )
            }
        } else {
            // Kinetic Story Reel Engine (animated Canvas + dynamic slides + beat bars)
            KineticStoryReelCanvas(
                title = title,
                slides = kineticSlides,
                videoStyle = videoStyle,
                accentColor = accentColor,
                videoSpeed = videoSpeed,
                isPlaying = isPlaying,
                modifier = Modifier.fillMaxSize()
            )
        }

        // VHS Scanline overlay for VHS_RETRO & CYBER_GLITCH
        if (videoStyle == VideoFilterStyle.VHS_RETRO || videoStyle == VideoFilterStyle.CYBER_GLITCH) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 10.dp.toPx()
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.06f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    y += step
                }
            }
        }

        // Top badges: Filter Style, Speed, Audio Mood
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VideoChip(text = videoStyle.label)
                if (videoSpeed != 1.0) {
                    VideoChip(text = "${videoSpeed}x", icon = Icons.Rounded.Speed)
                }
            }
            if (videoMood.isNotBlank()) {
                VideoChip(text = videoMood, icon = Icons.Rounded.GraphicEq)
            }
        }

        // Floating stickers row
        if (stickers.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 58.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                stickers.take(4).forEach { sticker ->
                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = sticker,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Play / Pause control button & beat visualizer
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f))
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause video" else "Play video",
                    tint = Color.White
                )
            }
            if (isPlaying) {
                BeatEqualizerBars(accentColor = accentColor)
            } else {
                Text(
                    text = "TAP TO PLAY",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun KineticStoryReelCanvas(
    title: String,
    slides: List<String>,
    videoStyle: VideoFilterStyle,
    accentColor: Color,
    videoSpeed: Double,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val activeSlides = remember(slides, title) {
        slides.ifEmpty { listOf(title.ifBlank { "PulsePress Fun Reel" }) }
    }
    var slideIndex by remember(activeSlides) { mutableIntStateOf(0) }

    LaunchedEffect(isPlaying, activeSlides, videoSpeed) {
        if (!isPlaying || activeSlides.size <= 1) return@LaunchedEffect
        val intervalMs = (2600L / videoSpeed.coerceIn(0.5, 2.5)).toLong()
        while (true) {
            delay(intervalMs)
            slideIndex = (slideIndex + 1) % activeSlides.size
        }
    }

    val transition = rememberInfiniteTransition(label = "kinetic_reel")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (4200 / videoSpeed.coerceIn(0.5, 2.5)).toInt(),
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val styleSecondary = parseHexColor(videoStyle.overlayHex, MaterialTheme.colorScheme.tertiary)
        .let { if (it == Color.Black) MaterialTheme.colorScheme.tertiary else it }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF10131C),
                        accentColor.copy(alpha = 0.55f),
                        styleSecondary.copy(alpha = 0.45f)
                    )
                )
            )
            val effectivePhase = if (isPlaying) phase else 0.8f
            val cx1 = size.width * (0.3f + 0.2f * cos(effectivePhase))
            val cy1 = size.height * (0.35f + 0.15f * sin(effectivePhase))
            drawCircle(
                color = accentColor.copy(alpha = 0.35f),
                radius = size.minDimension * 0.42f,
                center = Offset(cx1, cy1)
            )
            val cx2 = size.width * (0.72f + 0.16f * sin(effectivePhase))
            val cy2 = size.height * (0.68f + 0.12f * cos(effectivePhase))
            drawCircle(
                color = styleSecondary.copy(alpha = 0.32f),
                radius = size.minDimension * 0.35f,
                center = Offset(cx2, cy2)
            )
        }

        // Slide progress bars
        if (activeSlides.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                activeSlides.indices.forEach { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx == slideIndex) Color.White else Color.White.copy(alpha = 0.3f)
                            )
                    )
                }
            }
        }

        // Animated Slide Caption
        AnimatedContent(
            targetState = activeSlides[slideIndex],
            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 20.dp),
            label = "slide_text"
        ) { slideText ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    color = Color.Black.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text(
                        text = slideText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BeatEqualizerBars(accentColor: Color) {
    val transition = rememberInfiniteTransition(label = "eq")
    val anim by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(420),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(20.dp)
    ) {
        listOf(0.6f, 1.0f, 0.45f, 0.85f).forEachIndexed { idx, weight ->
            val factor = if (idx % 2 == 0) anim else (1.25f - anim)
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = (18f * weight * factor).coerceIn(4f, 20f).dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }
    }
}

@Composable
private fun VideoChip(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        color = Color.Black.copy(alpha = 0.55f),
        shape = CircleShape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.theme.CrtVoid
import com.example.ui.theme.NixieAmber
import com.example.ui.theme.PhosphorMint
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun AnimatedSceneBackdrop(
    backdropId: String,
    crtIntensity: Float,
    modifier: Modifier = Modifier,
    contentDescription: String = "Escena atmosférica del páramo"
) {
    val resId = remember(backdropId) {
        when (backdropId) {
            "title" -> R.drawable.img_scene_title
            "bunker" -> R.drawable.img_scene_bunker
            "crawler" -> R.drawable.img_scene_crawler_bay
            else -> R.drawable.img_scene_wasteland
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "ken_burns")
    val panX by infiniteTransition.animateFloat(
        initialValue = -16f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pan_x"
    )
    val zoom by infiniteTransition.animateFloat(
        initialValue = 1.06f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "zoom"
    )
    val particleClock by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ash_clock"
    )

    val ashSeeds = remember {
        List(26) {
            Triple(Random.nextFloat(), Random.nextFloat(), 1.5f + Random.nextFloat() * 2.5f)
        }
    }

    Box(modifier = modifier.background(CrtVoid)) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = panX
                }
        )

        // Subtle dark atmospheric gradient so foreground text always pops
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to CrtVoid.copy(alpha = 0.25f),
                        0.55f to CrtVoid.copy(alpha = 0.12f),
                        1f to CrtVoid.copy(alpha = 0.92f)
                    )
                )
        )

        // Drifting fallout ash / phosphor dust particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            ashSeeds.forEachIndexed { idx, (sx, sy, radius) ->
                val y = ((sy + particleClock * (0.4f + (idx % 3) * 0.2f)) % 1f) * size.height
                val x = (sx * size.width + sin(particleClock * 6.28f + idx) * 18f) % size.width
                val tint = if (idx % 5 == 0) PhosphorMint else NixieAmber
                drawCircle(
                    color = tint.copy(alpha = 0.18f + (idx % 3) * 0.08f),
                    radius = radius,
                    center = Offset(if (x < 0) x + size.width else x, y)
                )
            }
        }

        if (crtIntensity > 0.05f) {
            CrtScanlineOverlay(intensity = crtIntensity, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun CrtScanlineOverlay(
    intensity: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val alpha = (0.04f + intensity * 0.11f).coerceIn(0f, 0.22f)
        val step = 6f
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = Color.Black.copy(alpha = alpha),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 2f
            )
            y += step
        }
    }
}

@Composable
fun TypewriterText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    stepDelayMs: Long = 10L
) {
    var visibleCount by remember(text) { mutableIntStateOf(0) }
    LaunchedEffect(text) {
        visibleCount = 0
        val chunk = (text.length / 65).coerceAtLeast(2)
        while (visibleCount < text.length) {
            visibleCount = (visibleCount + chunk).coerceAtMost(text.length)
            delay(stepDelayMs)
        }
    }
    Text(
        text = text.take(visibleCount),
        style = MaterialTheme.typography.bodyLarge,
        color = color,
        modifier = modifier
    )
}

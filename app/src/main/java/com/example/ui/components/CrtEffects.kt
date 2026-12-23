package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CrtBorder
import com.example.ui.theme.CrtVoid
import com.example.ui.theme.ParchmentText

/**
 * Atmospheric static fixed-bunker retropunk backdrop with soft vignette.
 */
@Composable
fun StaticBunkerBackdrop(
    useBunkerArt: Boolean = true,
    @DrawableRes customResId: Int? = null,
    artAlpha: Float = 0.42f,
    modifier: Modifier = Modifier,
    contentDescription: String = "Escena retropunk de Frecuencia Cero 1986"
) {
    val resId = customResId ?: if (useBunkerArt) R.drawable.img_scene_title else R.drawable.img_scene_wasteland
    Box(modifier = modifier.background(CrtVoid)) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            alpha = artAlpha,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to CrtVoid.copy(alpha = 0.45f),
                        0.45f to CrtVoid.copy(alpha = 0.72f),
                        1f to CrtVoid.copy(alpha = 0.96f)
                    )
                )
        )
    }
}

/**
 * Compact illustrated scene header banner used in the live console & expedition cards.
 */
@Composable
fun SceneHeaderBanner(
    @DrawableRes imageResId: Int,
    badge: String,
    title: String,
    subtitle: String,
    accentColor: Color,
    height: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
    ) {
        Image(
            painter = painterResource(id = imageResId),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to CrtVoid.copy(alpha = 0.92f),
                        0.58f to CrtVoid.copy(alpha = 0.62f),
                        1f to CrtVoid.copy(alpha = 0.25f)
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = ParchmentText,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = ParchmentText.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
